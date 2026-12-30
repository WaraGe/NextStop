// SPDX-License-Identifier: GPL-3.0-only
// NextStop — iPhone 단축어용 로컬 HTTP 트리거 서버(순수 Java, Android 의존 없음).
// 포그라운드 서비스 안에서 이 서버를 돌리며, iPhone 단축어가 "특정 장소 도착 → URL 내용 가져오기"로
// http://<ip>:<port>/alight?token=<토큰>&label=<이름> 을 호출하면 하차 알림을 발생시킨다.
package dev.warage.nextstop;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 로컬 HTTP 트리거 서버.
 *
 * <ul>
 *   <li>{@code GET /ping} — 토큰 없이 200 {"ok":true,...} (연결 확인용)
 *   <li>{@code GET|POST /alight?token=…&label=…[&pre=1|&preMin=3]} — 토큰 일치 시 200 + 콜백,
 *       토큰이 없거나 다르면 401, 경로가 다르면 404, 메서드가 다르면 405.
 * </ul>
 *
 * <p>v0.0.4: 토큰은 쿼리({@code token=})·POST 본문에 더해 HTTP 헤더
 * {@code X-NextStop-Token} 또는 {@code Authorization: Bearer <토큰>}으로도 받는다(대소문자 무시).
 * {@code pre}/{@code preMin}은 숫자 범위(1~9 / 1~60)만 받아 알림 문구에 임의 문자·줄바꿈이
 * 섞이지 않게 한다. 서로 다른 {@code Content-Length} 헤더가 두 번 오면 요청 밀수를 막기 위해 400이다.
 *
 * <p>요청 처리는 {@link #respond}로 분리해 소켓 없이도 검증한다. {@link #stop()}은 서버 소켓을 닫고
 * 스레드를 정리해 포트와 자원을 누수 없이 반납한다.
 */
public final class TriggerServer {
  /** 하차 트리거 콜백. 서버 스레드에서 호출된다(호출자가 메인 스레드로 넘긴다). */
  public interface Callback {
    void onTrigger(String label, String source, String remote);
  }

  /** HTTP 응답. */
  public static final class Response {
    public final int status;
    public final String body;
    public final String reason;

    Response(int status, String reason, String body) {
      this.status = status;
      this.reason = reason;
      this.body = body;
    }
  }

  /** 요청 한 건을 처리한 결과(응답 + 콜백 정보). */
  public static final class Result {
    public final Response response;
    public final String triggerLabel; // null이면 콜백 없음
    public final String source;

    Result(Response response, String triggerLabel, String source) {
      this.response = response;
      this.triggerLabel = triggerLabel;
      this.source = source;
    }
  }

  /**
   * v0.1.35 audit: listen backlog of the server socket. 8 was too small for a burst of simultaneous
   * shortcut calls (e.g. 28 clients at once): the kernel dropped SYNs beyond the backlog and a
   * client could see its connect() time out instead of a 200/503 answer.
   */
  public static final int LISTEN_BACKLOG = 128;
  /** v0.1.35: how long a rejected connection may take to deliver its request line before the 503. */
  public static final int REJECT_LINE_WAIT_MS = 500;
  public static final int MAX_HEADER_BYTES = 16 * 1024;
  public static final int MAX_BODY_BYTES = 4096;
  /** v0.0.2: 동시에 처리할 연결 수 상한(로컬 네트워크용). v0.0.3: 초과하면 503으로 정중히 거절한다. */
  public static final int MAX_CONNECTIONS = 16;
  /**
   * v0.1.3: 요청 한 건(요청 줄 · 헤더 · 본문)을 다 읽는 전체 기한(5초). soTimeout(3초)은 read() 한 번에만
   * 적용되므로, 1바이트를 2.9초 간격으로 보내는 slowloris 클라이언트는 예전에는 16슬롯을 몇 시간이고
   * 붙잡을 수 있었다. 이제 연결 시작부터 5초가 지나면 다음 읽기에서 408로 끝난다.
   */
  public static final int REQUEST_DEADLINE_MS = 5000;
  /** v0.1.3: 503 거절 응답을 보내는 작업 스레드 상한(넘으면 곧바로 닫는다). */
  private static final int MAX_REJECT_WORKERS = MAX_CONNECTIONS;
  /**
   * v0.1.4: 응답 뒤 남은 요청 바이트를 흘려 버리는 드레인의 <b>전체</b> 예산(150ms)과 최대 바이트(64KB).
   * v0.1.2~0.1.3은 read 한 번에만 soTimeout(150ms)을 걸어, 응답(408·413·403·503) 뒤에도 1바이트씩 100ms
   * 간격으로 계속 보내는 클라이언트가 핸들러(16슬롯)를 64KB×100ms ≈ 1.8시간 붙잡을 수 있었다.
   */
  public static final int DRAIN_DEADLINE_MS = 150;
  public static final int DRAIN_MAX_BYTES = 64 * 1024;

  private final int requestedPort;
  private final String token;
  private final Callback callback;
  private final AtomicBoolean running = new AtomicBoolean(false);
  private final AtomicInteger activeConnections = new AtomicInteger(0);
  private final AtomicInteger rejectWorkers = new AtomicInteger(0);
  /** v0.0.4: 처리 중인 연결 소켓들 — stopAsync가 같이 닫아 포트 반납을 막지 않게 한다. */
  private final Set<Socket> connections =
      Collections.newSetFromMap(new ConcurrentHashMap<Socket, Boolean>());
  private volatile ServerSocket serverSocket;
  private volatile Thread thread;
  private volatile int boundPort = -1;

  public TriggerServer(int port, String token, Callback callback) {
    if (token == null || token.length() < 8) {
      throw new IllegalArgumentException("token required");
    }
    this.requestedPort = port;
    this.token = token;
    this.callback = callback;
  }

  public String token() { return token; }

  public boolean isRunning() {
    return running.get() && serverSocket != null && !serverSocket.isClosed();
  }

  /** 실제로 바인딩된 포트(시작 전 -1). port=0이면 OS가 고른 포트. */
  public int port() {
    return boundPort;
  }

  /** 서버를 시작하고 실제 포트를 돌려준다. 이미 실행 중이면 현재 포트. */
  public synchronized int start() throws IOException {
    if (isRunning()) return boundPort;
    // v0.0.7: 잘못된 포트(음수·65535 초과)는 InetSocketAddress 생성 중 IllegalArgumentException으로
    // 새 ServerSocket을 닫지 못한 채 빠져나갔다. 여기서 IOException으로 거절해 소켓을 만들지 않는다.
    if (requestedPort < 0 || requestedPort > 65535) {
      throw new IOException("invalid port " + requestedPort);
    }
    // v0.0.4: 직전 stopAsync가 닫은 연결이 아직 포트를 잡고 있는 순간이 있어(CLOSE_WAIT/FIN_WAIT)
    // 같은 포트로의 재바인딩이 간헐적으로 BindException으로 실패했었다(토큰·포트 변경 재시작 경로).
    // 지정 포트일 때만 짧게 몇 번 재시도한다(진짜 다른 앱이 쓰는 포트면 120ms 뒤 같은 오류).
    IOException last = null;
    int attempts = requestedPort == 0 ? 1 : 4;
    for (int attempt = 0; attempt < attempts; attempt++) {
      ServerSocket ss = new ServerSocket();
      ss.setReuseAddress(true);
      try {
        ss.bind(new InetSocketAddress(InetAddress.getByName("0.0.0.0"), requestedPort), LISTEN_BACKLOG);
      } catch (IOException e) {
        try {
          ss.close();
        } catch (IOException ignored) {
        }
        last = e;
        if (attempt < attempts - 1) {
          try {
            Thread.sleep(40L);
          } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw e;
          }
          continue;
        }
        throw e;
      }
      serverSocket = ss;
      boundPort = ss.getLocalPort();
      running.set(true);
      // v0.0.5: accept 스레드는 이 ServerSocket 인스턴스에 묶는다. 예전에는 스레드가 필드의 새
      // serverSocket을 다시 읽어, stopAsync 뒤 start()로 재시작하면 옛 스레드가 새 소켓에서 함께
      // accept()하는 경합이 있었다.
      Thread t = new Thread(() -> acceptLoop(ss), "NextStopTriggerServer");
      t.setDaemon(true);
      thread = t;
      t.start();
      return boundPort;
    }
    throw last == null ? new IOException("bind failed") : last;
  }

  /**
   * 서버를 멈추고 포트를 닫는다. 여러 번 불러도 안전하다.
   *
   * <p>v0.0.2: 리스닝 소켓을 먼저 닫고({@link #stopAsync()}) accept 스레드를 잠시 기다린다. 다른 앱에
   * 맡긴 호출(테스트 등)은 이 버전을 쓰고, Android 서비스의 메인 스레드는 기다리지 않는
   * {@link #stopAsync()}를 쓴다(메인 스레드 ANR 방지).
   */
  public void stop() {
    Thread t;
    synchronized (this) {
      t = thread;
      stopAsync();
    }
    // v0.0.5: join은 잠금 밖에서 한다. accept 스레드가 새 연결을 synchronized(this)로 등록하려는
    // 순간 stop()이 잠금을 쥔 채 join하면 1.5초를 헛되이 기다렸다.
    if (t != null && t != Thread.currentThread()) {
      try {
        t.join(1500L);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
  }

  /**
   * v0.0.2: 리스닝 소켓을 닫고 중지 상태로 표시만 한다(스레드를 기다리지 않음). 포트를 바꾸거나
   * 토큰을 새로 만들 때 서비스 메인 스레드에서 옛 서버를 내리고 곧바로 새 서버를 바인딩할 수 있게
   * 한다. accept 스레드는 데몬이라 닫힌 소켓에서 깨어나 곧바로 끝난다.
   */
  public synchronized void stopAsync() {
    running.set(false);
    ServerSocket ss = serverSocket;
    serverSocket = null;
    if (ss != null) {
      try {
        ss.close();
      } catch (IOException ignored) {
      }
    }
    // v0.0.4: 처리 중인 연결도 닫는다. 예전에는 리스닝 소켓만 닫아, 느린 클라이언트 연결이
    // 남아 있으면 같은 포트로 곧바로 다시 바인딩할 때 BindException이 났다(재시작 실패).
    for (Socket c : new ArrayList<>(connections)) {
      try {
        c.close();
      } catch (IOException | RuntimeException ignored) {
      }
    }
    connections.clear();
    thread = null;
    boundPort = -1;
  }

  private void acceptLoop(ServerSocket ss) {
    while (running.get() && serverSocket == ss && !ss.isClosed()) {
      Socket socket = null;
      try {
        socket = ss.accept();
      } catch (IOException e) {
        if (!running.get() || serverSocket != ss) break;
        continue;
      }
      // v0.0.2: 연결마다 데몬 스레드로 처리한다. 예전에는 accept 스레드가 요청 하나를 끝까지
      // 읽느라(느린 클라이언트는 최대 3초) 그동안 다른 단말의 /ping·/alight 요청을 받지 못했다.
      final Socket conn = socket;
      boolean accepted;
      boolean rejecting = false;
      synchronized (this) {
        // v0.0.5: stopAsync와 같은 잠금으로 등록·중지 경합을 막는다. 중지 뒤에는 새 연결을 남기지 않는다.
        accepted = running.get() && serverSocket == ss && activeConnections.get() < MAX_CONNECTIONS;
        if (accepted) {
          connections.add(conn);
          activeConnections.incrementAndGet();
        } else if (running.get() && serverSocket == ss) {
          // v0.1.4: 503으로 거절 중인 연결도 connections에 넣어 stopAsync가 곧바로 닫게 한다
          // (슬롯(activeConnections)에는 세지 않는다).
          connections.add(conn);
          rejecting = true;
        }
      }
      if (!accepted) {
        if (rejecting) {
          // v0.0.3: 연결을 그냥 끊지 않고 503 JSON으로 거절한다(단축어가 실패 원인을 알 수 있게).
          // v0.1.3: 503 쓰기·드레인을 accept 스레드에서 하면 그 동안 새 연결이 못 들어온다(대기열 정체) —
          // 상한 있는 작업 스레드로 넘기고, 상한을 넘으면 곧바로 닫는다.
          rejectBusyAsync(conn);
        } else {
          closeQuietly(conn);
        }
        continue;
      }
      Thread handler = new Thread(() -> {
        try {
          handleConnection(conn);
        } finally {
          connections.remove(conn);
          activeConnections.decrementAndGet();
        }
      }, "NextStopTriggerConn");
      handler.setDaemon(true);
      try {
        handler.start();
      } catch (RuntimeException | Error e) {
        // v0.1.36 감사: 스레드를 시작하지 못하면 슬롯과 연결을 반드시 되돌린다 — 예전에는
        // activeConnections가 영원히 남아 16슬롯이 서서히 고갈되고 503만 돌려주었다.
        connections.remove(conn);
        activeConnections.decrementAndGet();
        closeQuietly(conn);
      }
    }
  }

  /** v0.1.3: 거절 응답을 accept 스레드 밖에서 보낸다(작업 스레드 상한 MAX_REJECT_WORKERS, 초과 시 즉시 닫기). */
  private void rejectBusyAsync(final Socket conn) {
    if (rejectWorkers.incrementAndGet() > MAX_REJECT_WORKERS) {
      rejectWorkers.decrementAndGet();
      connections.remove(conn);
      closeQuietly(conn);
      return;
    }
    Thread t = new Thread(() -> {
      try {
        rejectBusy(conn);
      } finally {
        connections.remove(conn);
        rejectWorkers.decrementAndGet();
      }
    }, "NextStopTriggerReject");
    t.setDaemon(true);
    try {
      t.start();
    } catch (RuntimeException | Error e) {
      rejectWorkers.decrementAndGet();
      connections.remove(conn);
      closeQuietly(conn);
    }
  }

  private static void closeQuietly(Socket s) {
    try {
      s.close();
    } catch (IOException | RuntimeException ignored) {
    }
  }

  /**
   * v0.0.3: 16개 연결이 모두 느린 클라이언트로 차 있을 때 새 연결에 503을 보내고 닫는다.
   * v0.1.35 audit: a rejected HEAD request used to receive the 503 JSON body (RFC 9110: a HEAD
   * response must never carry a body). The request line is read first (bounded wait) so a HEAD is
   * answered with headers only; any other method, or no line at all, keeps the JSON body.
   */
  private static void rejectBusy(Socket socket) {
    try {
      socket.setSoTimeout(500);
      boolean head = rejectIsHead(socket);
      writeResponse(
          socket.getOutputStream(),
          new Response(503, "Service Unavailable",
              "{\"ok\":false,\"error\":\"too_many_connections\"}"),
          !head);
    } catch (IOException | RuntimeException ignored) {
    } finally {
      InputStream in = null;
      try {
        in = socket.getInputStream();
      } catch (IOException | RuntimeException ignored) {
      }
      finishConnection(socket, in);
    }
  }

  /**
   * v0.1.35 audit: reads the first request line of a connection that will be rejected (bounded
   * by {@link #REJECT_LINE_WAIT_MS}) and tells whether it is a HEAD request. Consumed bytes are
   * never parsed as a request — only the method word is looked at; the rest is drained as usual.
   */
  private static boolean rejectIsHead(Socket socket) {
    try {
      InputStream in = socket.getInputStream();
      final long deadlineNanos = System.nanoTime() + REJECT_LINE_WAIT_MS * 1_000_000L;
      StringBuilder line = new StringBuilder();
      while (line.length() <= 8) {
        long leftMs = (deadlineNanos - System.nanoTime()) / 1_000_000L;
        if (leftMs <= 0L) break;
        socket.setSoTimeout((int) Math.max(1L, Math.min(REJECT_LINE_WAIT_MS, leftMs)));
        int b = in.read();
        if (b < 0) break;
        if (b == '\n') break;
        if (b != '\r') line.append((char) b);
        if (line.length() >= 5) break;
      }
      return line.length() == 5 && line.toString().equalsIgnoreCase("HEAD ");
    } catch (IOException | RuntimeException e) {
      return false;
    }
  }

  /**
   * v0.1.2: 응답을 다 보낸 뒤 연결을 닫는 공통 마무리.
   *
   * <p>모든 응답은 {@code Connection: close}를 달고 한 요청만 처리한다. 413(본문 과대)·431(헤더 과대)·
   * 400(밀수 의심)·403(Host/Origin 차단)·408(시간 초과)처럼 <b>요청 본문을 다 읽지 않고</b> 응답한
   * 경우, 수신 버퍼에 남은 요청 바이트를 그대로 둔 채 {@code close()}하면 TCP가 RST를 보내 단축어가
   * 응답 대신 '연결 끊김'을 볼 수 있고, 남은 바이트가 다음 요청인 척 섞일 여지도 있다. 여기서는
   * 반쪽 닫기({@code shutdownOutput})로 응답의 끝(FIN)을 먼저 알리고, 남은 바이트를 정해진 상한
   * (64KB · 전체 150ms)까지만 흘려 버린 뒤 닫는다. 흘려 버린 바이트는 절대 다시 해석하지 않는다
   * (요청 밀수 차단).
   *
   * <p>v0.1.4: 예산은 <b>드레인 전체의 기한</b>({@link #DRAIN_DEADLINE_MS})이다. v0.1.3까지는 read 한
   * 번에만 150ms를 걸어서, 응답 뒤 1바이트씩 100ms 간격으로 계속 보내는 클라이언트가 슬롯을 오래
   * 붙잡을 수 있었다. 이제 매 read 전에 남은 시간으로 soTimeout을 다시 걸고, 기한이 지나면 곧바로 닫는다.
   */
  private static void finishConnection(Socket socket, InputStream in) {
    try {
      socket.shutdownOutput();
    } catch (IOException | RuntimeException ignored) {
    }
    if (in != null) {
      try {
        long deadlineNanos = System.nanoTime() + DRAIN_DEADLINE_MS * 1_000_000L;
        byte[] sink = new byte[4096];
        int drained = 0;
        while (drained < DRAIN_MAX_BYTES) {
          long leftMs = (deadlineNanos - System.nanoTime()) / 1_000_000L;
          if (leftMs <= 0L) break;
          socket.setSoTimeout((int) Math.min((long) DRAIN_DEADLINE_MS, leftMs));
          int n = in.read(sink);
          if (n < 0) break;
          drained += n;
        }
      } catch (IOException | RuntimeException ignored) {
      }
    }
    try {
      socket.close();
    } catch (IOException ignored) {
    }
  }

  private void handleConnection(Socket socket) {
    boolean head = false;
    // v0.1.36 감사: 요청 줄을 읽다가 전체 기한(408)에 걸린 HEAD 요청도 본문 없는 408을 받도록
    // readLine이 지금까지 읽은 바이트를 이 버퍼에 남긴다.
    final StringBuilder requestLineSeen = new StringBuilder();
    InputStream in = null;
    try {
      socket.setSoTimeout(3000);
      // v0.1.3: 연결 시작부터 요청 전체를 읽는 기한. 매 read 전에 남은 시간으로 soTimeout을 다시 건다.
      final long deadlineNanos = System.nanoTime() + REQUEST_DEADLINE_MS * 1_000_000L;
      String remote = "";
      try {
        remote = socket.getInetAddress() == null ? "" : socket.getInetAddress().getHostAddress();
      } catch (RuntimeException ignored) {
      }
      in = socket.getInputStream();
      String rawRequestLine =
          readLine(in, MAX_HEADER_BYTES, socket, deadlineNanos, requestLineSeen);
      if (rawRequestLine == null || rawRequestLine.isEmpty()) return;
      if (rawRequestLine.length() > MAX_HEADER_BYTES) {
        // v0.0.7: 요청 줄이 너무 길 때 HEAD만 본문을 생략하고, GET에는 431 JSON 본문을 보낸다
        // (Content-Length는 본문 길이인데 GET 응답에서 본문을 빼던 결함).
        boolean headLine = rawRequestLine.regionMatches(true, 0, "HEAD ", 0, 5);
        writeResponse(socket.getOutputStream(), new Response(431, "Request Header Fields Too Large",
            "{\"ok\":false,\"error\":\"header_too_large\"}"), !headLine);
        return;
      }
      // v0.0.6: readLine은 바이트를 1:1 문자로 읽는다. 비ASCII 바이트(예: 인코딩 없이 보낸 한글 label)는
      // UTF-8로 다시 풀어야 쿼리가 깨지지 않는다. 유효한 UTF-8이 아니면 예전처럼 바이트를 그대로 둔다.
      String requestLine = utf8Line(rawRequestLine);
      head = requestLine.regionMatches(true, 0, "HEAD ", 0, 5);
      int headerBytes = rawRequestLine.length();
      int contentLength = 0;
      boolean contentLengthTooLarge = false;
      String contentType = "";
      Map<String, String> headers = new LinkedHashMap<>();
      while (true) {
        String rawHeader = readLine(in, MAX_HEADER_BYTES, socket, deadlineNanos);
        if (rawHeader == null || rawHeader.isEmpty()) break;
        headerBytes += rawHeader.length() + 2;
        if (headerBytes > MAX_HEADER_BYTES) {
          writeResponse(socket.getOutputStream(), new Response(431, "Request Header Fields Too Large",
              "{\"ok\":false,\"error\":\"header_too_large\"}"), !head);
          return;
        }
        String h = utf8Line(rawHeader);
        int colon = h.indexOf(':');
        if (colon > 0) {
          String name = h.substring(0, colon).trim().toLowerCase(Locale.ROOT);
          String value = h.substring(colon + 1).trim();
          if (name.isEmpty()) continue;
          if (headers.containsKey(name)) {
            // v0.0.4: 같은 Content-Length가 서로 다른 값으로 두 번 오면 요청 밀수(앞뒀다 뒤에
            // 다른 길이의 본문을 붙이는 수법)를 막기 위해 400으로 거절한다. 같은 값의 중복은 무시.
            // v0.1.2: 서로 다른 Host 헤더 두 개도 같은 이유로 400이다.
            boolean differs = !headers.get(name).equals(value);
            if (differs && (name.equals("content-length") || name.equals("host"))) {
              writeResponse(socket.getOutputStream(), new Response(400, "Bad Request",
                  "{\"ok\":false,\"error\":\"bad_request\"}"), !head);
              return;
            }
            continue;
          }
          headers.put(name, value);
          if (name.equals("content-length")) {
            // v0.0.5: Content-Length는 0~9 ASCII 숫자만 허용한다. 예전에는 "abc"·"-5"·거대한 숫자가
            // 조용히 0으로 바뀌어 본문이 무시됐다(깨진 요청을 정상 요청처럼 처리).
            // v0.0.6: 자릿수 상한(30) 때문에 31자리 이상 숫자가 400으로 보이던 것을, 숫자이면 모두
            // 본문 상한 초과(413)로 처리해 21자리와 같은 규칙으로 맞춘다.
            if (!isAsciiDigits(value)) {
              writeResponse(socket.getOutputStream(), new Response(400, "Bad Request",
                  "{\"ok\":false,\"error\":\"bad_request\"}"), !head);
              return;
            }
            long parsed;
            try {
              parsed = Long.parseLong(value);
            } catch (NumberFormatException overflow) {
              parsed = (long) MAX_BODY_BYTES + 1L;
            }
            if (parsed > (long) MAX_BODY_BYTES) {
              contentLengthTooLarge = true;
            } else {
              contentLength = (int) parsed;
            }
          } else if (name.equals("content-type")) {
            contentType = value.toLowerCase(Locale.ROOT);
          }
        }
      }
      // v0.1.2: 요청 밀수 차단 — Transfer-Encoding과 Content-Length를 함께 보내거나, 이 서버가
      // 본문 경계를 해석하지 않는 Transfer-Encoding(chunked 등)을 보내면 서버와 클라이언트가 본문의
      // 끝을 다르게 볼 수 있다. 본문을 다 읽지 않고 곧바로 Connection: close 응답을 보낸다.
      String transferEncoding = headers.get("transfer-encoding");
      if (transferEncoding != null) {
        String code = headers.containsKey("content-length") ? "bad_request" : "unsupported_transfer_encoding";
        writeResponse(socket.getOutputStream(), new Response(400, "Bad Request",
            "{\"ok\":false,\"error\":\"" + code + "\"}"), !head);
        return;
      }
      String body = "";
      if (contentLengthTooLarge || contentLength > MAX_BODY_BYTES) {
        writeResponse(socket.getOutputStream(), new Response(413, "Payload Too Large",
            "{\"ok\":false,\"error\":\"body_too_large\"}"), !head);
        return;
      }
      if (contentLength > 0) {
        byte[] buf = new byte[contentLength];
        int read = 0;
        while (read < contentLength) {
          // v0.1.3: 본문을 한 바이트씩 늦게 보내도 전체 기한을 넘기면 408(SocketTimeoutException)로 끝난다.
          armDeadline(socket, deadlineNanos);
          int n = in.read(buf, read, contentLength - read);
          if (n < 0) break;
          read += n;
        }
        if (read < contentLength) {
          // v0.0.5: Content-Length보다 짧은 본문(잘린 요청)은 400으로 거절한다.
          writeResponse(socket.getOutputStream(), new Response(400, "Bad Request",
              "{\"ok\":false,\"error\":\"bad_request\"}"), !head);
          return;
        }
        body = new String(buf, 0, read, StandardCharsets.UTF_8);
      }
      String[] parts = requestLine.split(" ");
      if (parts.length < 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
        writeResponse(socket.getOutputStream(), new Response(400, "Bad Request",
            "{\"ok\":false,\"error\":\"bad_request\"}"), !head);
        return;
      }
      Result result = respond(parts[0], parts[1], body, contentType, token, headers);
      writeResponse(socket.getOutputStream(), result.response, !head);
      if (result.triggerLabel != null && callback != null) {
        try {
          callback.onTrigger(result.triggerLabel, result.source, remote);
        } catch (RuntimeException ignored) {
        }
      }
    } catch (SocketTimeoutException timedOut) {
      // v0.0.5: 느린 클라이언트가 요청 줄/헤더를 3초 안에 끝내지 못하면 말없이 끊지 않고 408을 보낸다.
      // v0.1.36 감사: 요청 줄을 읽는 도중 기한이 지난 요청이 HEAD로 보이면 408에도 본문을 보내지
      // 않는다(RFC 9110 — 예전에는 head가 아직 false여서 HEAD 408에 JSON 본문이 붙었다).
      boolean headReply = head || isPartialHeadLine(requestLineSeen);
      try {
        writeResponse(socket.getOutputStream(), new Response(408, "Request Timeout",
            "{\"ok\":false,\"error\":\"timeout\"}"), !headReply);
      } catch (IOException | RuntimeException ignored) {
      }
    } catch (IOException ignored) {
    } finally {
      finishConnection(socket, in);
    }
  }

  /**
   * readLine이 1:1로 읽은 바이트 문자를 UTF-8로 다시 푼다. 전부 ASCII면 그대로, 유효한 UTF-8이 아니면 원문 유지.
   * v0.0.7: 디코딩 결과에 U+FFFD가 있다는 이유로 원문으로 되돌리던 것을, 엄격한 UTF-8 디코더(REPORT)로
   * 바꿨다. 정상 UTF-8이 실제 U+FFFD(U+FFFD = EF BF BD)를 담고 있어도 이제 깨진 글자로 취급하지 않는다.
   */
  static String utf8Line(String raw) {
    if (raw == null) return null;
    boolean ascii = true;
    for (int i = 0; i < raw.length(); i++) {
      if (raw.charAt(i) > 0x7F) {
        ascii = false;
        break;
      }
    }
    if (ascii) return raw;
    try {
      CharsetDecoder decoder =
          StandardCharsets.UTF_8
              .newDecoder()
              .onMalformedInput(CodingErrorAction.REPORT)
              .onUnmappableCharacter(CodingErrorAction.REPORT);
      return decoder.decode(ByteBuffer.wrap(raw.getBytes(StandardCharsets.ISO_8859_1))).toString();
    } catch (CharacterCodingException | RuntimeException e) {
      return raw; // 유효한 UTF-8이 아니면 예전처럼 바이트 그대로
    }
  }

  /**
   * v0.1.3: 요청 읽기의 전체 기한을 매 read마다 다시 걸어 준다(남은 시간이 0 이하면 SocketTimeoutException).
   * soTimeout은 read() 호출 한 번에만 적용되므로 이 재설정이 없으면 한 바이트씩 늦게 보내는 클라이언트가
   * 기한을 넘겨 계속 붙잡을 수 있다.
   */
  private static void armDeadline(Socket socket, long deadlineNanos) throws IOException {
    long leftMs = (deadlineNanos - System.nanoTime()) / 1_000_000L;
    if (leftMs <= 0L) throw new SocketTimeoutException("request deadline exceeded");
    socket.setSoTimeout((int) Math.min(3000L, leftMs));
  }

  /** v0.1.36: 부분 요청 줄이 HEAD 메서드로 시작하는지(기한 초과 408 응답의 본문 생략 판단). */
  private static boolean isPartialHeadLine(CharSequence line) {
    if (line == null || line.length() < 4) return false;
    if (!line.subSequence(0, 4).toString().equalsIgnoreCase("HEAD")) return false;
    return line.length() == 4 || line.charAt(4) == ' ';
  }

  /** 한 줄(\r\n 또는 \n)을 최대 {@code max} 바이트까지 읽는다. EOF면 null. v0.1.3: 전체 기한(deadlineNanos) 포함. */
  private static String readLine(InputStream in, int max, Socket socket, long deadlineNanos) throws IOException {
    return readLine(in, max, socket, deadlineNanos, null);
  }

  /**
   * v0.1.36: 같은 한 줄 읽기, 그리고 {@code seen}이 있으면 지금까지 읽은 글자를 그 버퍼에 남긴다
   * (기한 초과로 SocketTimeoutException이 던져진 뒤에도 호출부가 부분 요청 줄을 볼 수 있게).
   */
  private static String readLine(
      InputStream in, int max, Socket socket, long deadlineNanos, StringBuilder seen) throws IOException {
    StringBuilder sb = new StringBuilder();
    if (seen != null) seen.setLength(0);
    int b;
    while (true) {
      armDeadline(socket, deadlineNanos);
      b = in.read();
      if (b < 0) break;
      if (b == '\n') break;
      if (b != '\r') {
        sb.append((char) b);
        if (seen != null) seen.append((char) b);
      }
      if (sb.length() > max) return sb.toString();
    }
    if (b < 0 && sb.length() == 0) return null;
    return sb.toString();
  }

  private static void writeResponse(OutputStream out, Response r) throws IOException {
    writeResponse(out, r, true);
  }

  /** v0.0.6: HEAD 요청에는 본문을 보내지 않는다(Content-Length는 본문 길이 그대로). */
  private static void writeResponse(OutputStream out, Response r, boolean includeBody) throws IOException {
    byte[] bytes = r.body.getBytes(StandardCharsets.UTF_8);
    String head = "HTTP/1.1 " + r.status + " " + r.reason + "\r\n"
        + "Content-Type: application/json; charset=utf-8\r\n"
        + "Content-Length: " + bytes.length + "\r\n"
        + "Cache-Control: no-store\r\n"
        + "Connection: close\r\n\r\n";
    out.write(head.getBytes(StandardCharsets.ISO_8859_1));
    if (includeBody) out.write(bytes);
    out.flush();
  }

  /** 요청을 판정한다(소켓 없이도 호출 가능). 헤더 없이 쿼리·본문 토큰만 본다. */
  public static Result respond(String method, String target, String body, String contentType, String token) {
    return respond(method, target, body, contentType, token, null);
  }

  /**
   * v0.0.4: HTTP 헤더까지 보고 판정한다. 헤더 이름은 소문자, 값은 트림된 상태여야 한다(소켓 경로의
   * {@code handleConnection}이 그렇게 만든다). 토큰은 쿼리 → 본문 → {@code X-NextStop-Token} →
   * {@code Authorization: Bearer} 순서로 찾는다.
   */
  public static Result respond(
      String method,
      String target,
      String body,
      String contentType,
      String token,
      Map<String, String> headers) {
    String m = method == null ? "" : method.trim().toUpperCase(Locale.ROOT);
    String path = target == null ? "/" : target;
    // v0.1.2: Host/Origin 경계 — 로컬 서버를 노린 DNS 리바인딩·다른 웹페이지의 교차 출처 요청을 403으로 막는다.
    if (headers != null) {
      String hostHeader = headerValue(headers, "host");
      if (hostHeader != null && !isAllowedHost(hostHeader)) {
        return new Result(new Response(403, "Forbidden", "{\"ok\":false,\"error\":\"forbidden_host\"}"), null, null);
      }
      String origin = headerValue(headers, "origin");
      if (origin != null && !originSameAsHost(origin, hostHeader)) {
        return new Result(new Response(403, "Forbidden", "{\"ok\":false,\"error\":\"forbidden_origin\"}"), null, null);
      }
      String site = headerValue(headers, "sec-fetch-site");
      if (site != null && site.trim().equalsIgnoreCase("cross-site")) {
        return new Result(new Response(403, "Forbidden", "{\"ok\":false,\"error\":\"forbidden_origin\"}"), null, null);
      }
    }
    String query = "";
    int q = path.indexOf('?');
    if (q >= 0) {
      query = path.substring(q + 1);
      path = path.substring(0, q);
    }
    Map<String, String> params = UrlBuilder.parseQuery(query);
    // v0.1.20 감사(ponytail): 양쪽 가지가 똑같던 삼항 연산과 미사용 지역 변수를 제거했다(동작 동일 — 본문은 항상 파싱).
    Map<String, String> bodyParams = UrlBuilder.parseQuery(body);

    if (path.equals("/ping")) {
      if (!m.equals("GET") && !m.equals("HEAD")) {
        return new Result(new Response(405, "Method Not Allowed", "{\"ok\":false,\"error\":\"method_not_allowed\"}"), null, null);
      }
      return new Result(new Response(200, "OK",
          "{\"ok\":true,\"app\":\"NextStop\",\"version\":\"" + AppUpdater.VERSION + "\"}"), null, null);
    }

    if (!path.equals("/alight")) {
      return new Result(new Response(404, "Not Found", "{\"ok\":false,\"error\":\"not_found\"}"), null, null);
    }

    if (!m.equals("GET") && !m.equals("POST")) {
      return new Result(new Response(405, "Method Not Allowed", "{\"ok\":false,\"error\":\"method_not_allowed\"}"), null, null);
    }

    String supplied = params.get("token");
    if (supplied == null || supplied.isEmpty()) supplied = bodyParams.get("token");
    if (supplied == null || supplied.isEmpty()) supplied = headerToken(headers);
    if (!constantTimeEquals(token, supplied)) {
      return new Result(new Response(401, "Unauthorized",
          "{\"ok\":false,\"error\":\"unauthorized\"}"), null, null);
    }

    String label = params.get("label");
    if (label == null || label.trim().isEmpty()) label = bodyParams.get("label");
    if (label == null || label.trim().isEmpty()) label = "하차 지점";
    label = sanitizeLabel(label);

    String pre = params.get("pre");
    if (pre == null) pre = bodyParams.get("pre");
    String preMin = params.get("preMin");
    if (preMin == null) preMin = bodyParams.get("preMin");
    String source = "iPhone 단축어";
    // v0.0.4: pre/preMin은 1~9 / 1~60 숫자만 받는다. URL 인코딩된 줄바꿈·임의 문자열이
    // 알림 제목·본문(source)으로 들어가던 문제를 막는다.
    Integer preStops = parseSmallInt(pre, 1, 9);
    if (preStops != null) source += " · " + preStops + "정거장 전";
    Integer preMinutes = parseSmallInt(preMin, 1, 60);
    if (preMinutes != null) source += " · " + preMinutes + "분 전";

    String json = "{\"ok\":true,\"label\":\"" + jsonEscape(label) + "\",\"message\":\"alight alert triggered\"}";
    return new Result(new Response(200, "OK", json), label, source);
  }

  /**
   * v0.0.4: 쿼리·본문에 토큰이 없을 때 HTTP 헤더에서 토큰을 찾는다.
   * v0.0.5: 헤더 이름은 대소문자를 가리지 않고(직접 만든 맵도 허용), Authorization의 스킴 뒤에는
   * 공백·탭을 여러 개 써도 Bearer로 인정한다.
   */
  private static String headerToken(Map<String, String> headers) {
    if (headers == null || headers.isEmpty()) return null;
    String direct = headerValue(headers, "x-nextstop-token");
    if (direct != null && !direct.isEmpty()) return direct;
    String auth = headerValue(headers, "authorization");
    if (auth != null) {
      String a = auth.trim();
      if (a.length() > 6 && a.regionMatches(true, 0, "Bearer", 0, 6)) {
        char c = a.charAt(6);
        if (c == ' ' || c == '\t') {
          String t = a.substring(6).trim();
          if (!t.isEmpty()) return t;
        }
      }
    }
    return null;
  }

  /** 헤더 맵에서 이름을 대소문자·앞뒤 공백 무시로 찾아 값을 trim해 돌려준다. */
  private static String headerValue(Map<String, String> headers, String lowerName) {
    for (Map.Entry<String, String> e : headers.entrySet()) {
      String k = e.getKey();
      if (k == null || e.getValue() == null) continue;
      if (k.trim().toLowerCase(Locale.ROOT).equals(lowerName)) {
        String v = e.getValue().trim();
        if (!v.isEmpty()) return v;
      }
    }
    return null;
  }

  /**
   * v0.1.2: Host 헤더 경계. iPhone 단축어는 {@code http://<LAN IP>:<port>}처럼 IP 리터럴(또는
   * localhost · 점 없는 기기 이름)로 접속한다. 공격 웹페이지가 DNS 리바인딩으로 이 로컬 서버에
   * 닿는 것을 막기 위해 점이 있는 일반 도메인 이름(예: evil.example · 127.0.0.1.nip.io)은 거절한다.
   * 허용: IPv4/IPv6 리터럴 · localhost · 점 없는 이름 · .local/.localhost/.lan/.home.arpa 로 끝나는
   * 로컬 이름. 포트({@code :8765})는 형식만 맞으면 된다.
   */
  public static boolean isAllowedHost(String hostHeader) {
    if (hostHeader == null) return false;
    String h = hostHeader.trim();
    if (h.isEmpty() || h.length() > 255) return false;
    for (int i = 0; i < h.length(); i++) {
      char ch = h.charAt(i);
      if (ch <= 0x20 || ch == '/' || ch == '\\' || ch == '@' || ch == '?' || ch == '#') return false;
    }
    if (h.charAt(0) == '[') {
      int close = h.indexOf(']');
      if (close < 0) return false;
      String rest = h.substring(close + 1);
      if (!rest.isEmpty()
          && !(rest.length() > 1 && rest.charAt(0) == ':' && isAsciiDigits(rest.substring(1)))) {
        return false;
      }
      return isIpv6Literal(h.substring(1, close));
    }
    String name = h;
    int colon = h.indexOf(':');
    if (colon >= 0) {
      if (h.indexOf(':', colon + 1) >= 0) return isIpv6Literal(h); // 대괄호 없는 IPv6 리터럴
      String port = h.substring(colon + 1);
      if (!isAsciiDigits(port)) return false;
      name = h.substring(0, colon);
    }
    if (name.isEmpty()) return false;
    if (isIpv4Literal(name) || isIpv6Literal(name)) return true;
    String lower = name.toLowerCase(Locale.ROOT);
    if (lower.equals("localhost") || lower.equals("localhost.")) return true;
    if (lower.endsWith(".localhost") || lower.endsWith(".local") || lower.endsWith(".lan")
        || lower.endsWith(".home.arpa")) {
      return true;
    }
    return lower.indexOf('.') < 0; // 점 없는 이름만 허용 — 점이 있는 도메인은 DNS 리바인딩 방지로 거절
  }

  /**
   * v0.1.2: Origin 헤더 경계. 이 서버는 웹 화면을 제공하지 않으므로, 브라우저가 보낸 Origin은
   * 같은 출처({@code http://<Host 헤더와 같은 authority>})일 때만 허용한다. 다른 웹페이지
   * ({@code https://evil…} 또는 {@code null})에서 보낸 요청은 403이다. Origin 헤더가 없으면
   * (iPhone 단축어 · 앱의 [테스트] 연결) 검사하지 않는다.
   */
  public static boolean originSameAsHost(String origin, String hostHeader) {
    if (origin == null || hostHeader == null) return false;
    String o = origin.trim().toLowerCase(Locale.ROOT);
    String h = hostHeader.trim().toLowerCase(Locale.ROOT);
    if (!o.startsWith("http://")) return false;
    String authority = o.substring("http://".length());
    int slash = authority.indexOf('/');
    if (slash >= 0) authority = authority.substring(0, slash);
    if (authority.isEmpty()) return false;
    if (h.endsWith(":80")) h = h.substring(0, h.length() - 3);
    if (authority.endsWith(":80")) authority = authority.substring(0, authority.length() - 3);
    return authority.equals(h);
  }

  private static boolean isIpv4Literal(String s) {
    if (s == null) return false;
    int dots = 0;
    int part = 0;
    int digits = 0;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '.') {
        if (digits == 0 || part > 255) return false;
        dots++;
        part = 0;
        digits = 0;
      } else if (c >= '0' && c <= '9') {
        if (++digits > 3) return false;
        part = part * 10 + (c - '0');
      } else {
        return false;
      }
    }
    return dots == 3 && digits > 0 && part <= 255;
  }

  private static boolean isIpv6Literal(String s) {
    if (s == null || s.length() < 3 || s.indexOf(':') < 0) return false;
    int pct = s.indexOf('%');
    int end = pct < 0 ? s.length() : pct;
    for (int i = 0; i < end; i++) {
      char c = s.charAt(i);
      boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F')
          || c == ':' || c == '.';
      if (!hex) return false;
    }
    if (pct >= 0) {
      if (pct == s.length() - 1) return false;
      for (int i = pct + 1; i < s.length(); i++) {
        char c = s.charAt(i);
        boolean zone = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
            || c == '_' || c == '-' || c == '.' || c == '%';
        if (!zone) return false;
      }
    }
    return true;
  }

  /** 비어 있지 않은 0~9 ASCII 숫자 문자열인지. 자릿수 제한은 헤더 줄 길이 상한이 맡는다(넘침은 413). */
  private static boolean isAsciiDigits(String s) {
    if (s == null || s.isEmpty() || s.length() > MAX_HEADER_BYTES) return false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return false;
    }
    return true;
  }

  /** 0~9 ASCII 숫자로만 된 짧은 정수이고 lo~hi 범위일 때만 돌려준다. 아니면 null. */
  private static Integer parseSmallInt(String raw, int lo, int hi) {
    if (raw == null) return null;
    String s = raw.trim();
    if (s.isEmpty() || s.length() > 3) return null;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return null;
    }
    try {
      int v = Integer.parseInt(s);
      return v >= lo && v <= hi ? v : null;
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /**
   * v0.0.5: 알림 문구에 쓸 label을 정리한다. 줄바꿈은 공백, 그 밖의 제어 문자는 제거하고,
   * 최대 60글자(코드 포인트 기준 — 이모지를 잘라 서로게이트가 깨지지 않게)로 자른다.
   * v0.1.6: C1 제어 문자(U+0080–U+009F — U+0085 NEL, U+009B CSI 등)도 제거한다. 예전에는 0x7F까지만
   * 걸러 C1이 알림 제목·문구와 URL 복사 상태 줄에 그대로 들어갔다.
   */
  private static String sanitizeLabel(String label) {
    String raw = label == null ? "" : label;
    StringBuilder sb = new StringBuilder(raw.length());
    int count = 0;
    for (int i = 0; i < raw.length(); ) {
      int cp = raw.codePointAt(i);
      i += Character.charCount(cp);
      // v0.1.5: U+2028·U+2029(줄·문단 구분자)도 줄바꿈으로 보고 공백으로 바꿘다(알림 제목·요약 한 줄이 갈라지지 않게).
      if (cp == '\n' || cp == '\r' || cp == 0x2028 || cp == 0x2029) cp = ' ';
      if (cp < 0x20 || Character.isISOControl(cp)) continue; // C0 · DEL · C1(U+0080–U+009F)
      if (Character.isSurrogate((char) cp) && cp <= 0xFFFF) continue; // 짝 없는 서로게이트
      if (count >= 60) break;
      sb.appendCodePoint(cp);
      count++;
    }
    String s = sb.toString().trim();
    return s.isEmpty() ? "하차 지점" : s;
  }

  /**
   * v0.0.3: 토큰 비교는 JDK의 상수 시간 비교({@link MessageDigest#isEqual(byte[], byte[])})를 쓴다.
   * 이전의 직접 루프는 길이가 다르면 짧은 쪽만 비교해 길이 차이를 드러냈다.
   */
  static boolean constantTimeEquals(String expected, String supplied) {
    if (expected == null || supplied == null) return false;
    return MessageDigest.isEqual(
        expected.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8));
  }

  private static String jsonEscape(String s) {
    StringBuilder sb = new StringBuilder(s.length() + 8);
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      switch (c) {
        case '"': sb.append("\\\""); break;
        case '\\': sb.append("\\\\"); break;
        case '\n': sb.append("\\n"); break;
        case '\r': sb.append("\\r"); break;
        case '\t': sb.append("\\t"); break;
        default:
          if (c < 0x20 || Character.isISOControl(c)) sb.append(String.format("\\u%04x", (int) c));
          else sb.append(c);
      }
    }
    return sb.toString();
  }

  /** v0.0.5: URL용으로 감싼 [IPv6] / %25 영역 ID를 InetSocketAddress가 읽는 형태로 되돌린다. */
  static String probeHost(String host) {
    if (host == null) return null;
    String h = host.trim();
    if (h.startsWith("[") && h.endsWith("]")) h = h.substring(1, h.length() - 1);
    return h.replace("%25", "%");
  }

  /** 표시용 간단한 HTTP GET (연결 테스트). 응답 코드를 돌려주고 실패하면 -1. */
  public static int probe(String host, int port, int timeoutMs) {
    try (Socket s = new Socket()) {
      s.connect(new InetSocketAddress(probeHost(host), port), timeoutMs);
      s.setSoTimeout(timeoutMs);
      OutputStream out = s.getOutputStream();
      String req = "GET /ping HTTP/1.1\r\nHost: " + UrlBuilder.hostForUrl(host) + "\r\nConnection: close\r\n\r\n";
      out.write(req.getBytes(StandardCharsets.ISO_8859_1));
      out.flush();
      BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
      String line = r.readLine();
      if (line == null) return -1;
      String[] p = line.split(" ");
      if (p.length < 2) return -1;
      return Integer.parseInt(p[1]);
    } catch (RuntimeException | IOException e) {
      return -1;
    }
  }
}
