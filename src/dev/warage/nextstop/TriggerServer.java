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
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Map;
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

  public static final int MAX_HEADER_BYTES = 16 * 1024;
  public static final int MAX_BODY_BYTES = 4096;
  /** v0.0.2: 동시에 처리할 연결 수 상한(로컬 네트워크용). v0.0.3: 초과하면 503으로 정중히 거절한다. */
  public static final int MAX_CONNECTIONS = 16;

  private final int requestedPort;
  private final String token;
  private final Callback callback;
  private final AtomicBoolean running = new AtomicBoolean(false);
  private final AtomicInteger activeConnections = new AtomicInteger(0);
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
    ServerSocket ss = new ServerSocket();
    ss.setReuseAddress(true);
    ss.bind(new InetSocketAddress(InetAddress.getByName("0.0.0.0"), requestedPort), 8);
    serverSocket = ss;
    boundPort = ss.getLocalPort();
    running.set(true);
    Thread t = new Thread(this::acceptLoop, "NextStopTriggerServer");
    t.setDaemon(true);
    thread = t;
    t.start();
    return boundPort;
  }

  /**
   * 서버를 멈추고 포트를 닫는다. 여러 번 불러도 안전하다.
   *
   * <p>v0.0.2: 리스닝 소켓을 먼저 닫고({@link #stopAsync()}) accept 스레드를 잠시 기다린다. 다른 앱에
   * 맡긴 호출(테스트 등)은 이 버전을 쓰고, Android 서비스의 메인 스레드는 기다리지 않는
   * {@link #stopAsync()}를 쓴다(메인 스레드 ANR 방지).
   */
  public synchronized void stop() {
    Thread t = thread;
    stopAsync();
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
    thread = null;
    boundPort = -1;
  }

  private void acceptLoop() {
    while (running.get()) {
      ServerSocket ss = serverSocket;
      if (ss == null || ss.isClosed()) break;
      Socket socket = null;
      try {
        socket = ss.accept();
      } catch (IOException e) {
        if (!running.get()) break;
        continue;
      }
      // v0.0.2: 연결마다 데몬 스레드로 처리한다. 예전에는 accept 스레드가 요청 하나를 끝까지
      // 읽느라(느린 클라이언트는 최대 3초) 그동안 다른 단말의 /ping·/alight 요청을 받지 못했다.
      if (activeConnections.get() >= MAX_CONNECTIONS) {
        // v0.0.3: 연결을 그냥 끊지 않고 503 JSON으로 거절한다(단축어가 실패 원인을 알 수 있게).
        rejectBusy(socket);
        continue;
      }
      final Socket conn = socket;
      activeConnections.incrementAndGet();
      Thread handler = new Thread(() -> {
        try {
          handleConnection(conn);
        } finally {
          activeConnections.decrementAndGet();
        }
      }, "NextStopTriggerConn");
      handler.setDaemon(true);
      handler.start();
    }
  }

  /** v0.0.3: 16개 연결이 모두 느린 클라이언트로 차 있을 때 새 연결에 503을 보내고 닫는다. */
  private static void rejectBusy(Socket socket) {
    try {
      socket.setSoTimeout(500);
      writeResponse(
          socket.getOutputStream(),
          new Response(503, "Service Unavailable",
              "{\"ok\":false,\"error\":\"too_many_connections\"}"));
    } catch (IOException | RuntimeException ignored) {
    } finally {
      try {
        socket.close();
      } catch (IOException ignored) {
      }
    }
  }

  private void handleConnection(Socket socket) {
    try {
      socket.setSoTimeout(3000);
      String remote = "";
      try {
        remote = socket.getInetAddress() == null ? "" : socket.getInetAddress().getHostAddress();
      } catch (RuntimeException ignored) {
      }
      InputStream in = socket.getInputStream();
      String requestLine = readLine(in, MAX_HEADER_BYTES);
      if (requestLine == null || requestLine.isEmpty()) return;
      if (requestLine.length() > MAX_HEADER_BYTES) {
        writeResponse(socket.getOutputStream(), new Response(431, "Request Header Fields Too Large",
            "{\"ok\":false,\"error\":\"header_too_large\"}"));
        return;
      }
      int headerBytes = requestLine.length();
      int contentLength = 0;
      String contentType = "";
      while (true) {
        String h = readLine(in, MAX_HEADER_BYTES);
        if (h == null || h.isEmpty()) break;
        headerBytes += h.length();
        if (headerBytes > MAX_HEADER_BYTES) {
          writeResponse(socket.getOutputStream(), new Response(431, "Request Header Fields Too Large",
              "{\"ok\":false,\"error\":\"header_too_large\"}"));
          return;
        }
        int colon = h.indexOf(':');
        if (colon > 0) {
          String name = h.substring(0, colon).trim().toLowerCase(Locale.ROOT);
          String value = h.substring(colon + 1).trim();
          if (name.equals("content-length")) {
            try {
              contentLength = Integer.parseInt(value);
            } catch (NumberFormatException ignored) {
            }
          } else if (name.equals("content-type")) {
            contentType = value.toLowerCase(Locale.ROOT);
          }
        }
      }
      String body = "";
      if (contentLength > 0) {
        if (contentLength > MAX_BODY_BYTES) {
          writeResponse(socket.getOutputStream(), new Response(413, "Payload Too Large",
              "{\"ok\":false,\"error\":\"body_too_large\"}"));
          return;
        }
        byte[] buf = new byte[contentLength];
        int read = 0;
        while (read < contentLength) {
          int n = in.read(buf, read, contentLength - read);
          if (n < 0) break;
          read += n;
        }
        body = new String(buf, 0, read, StandardCharsets.UTF_8);
      }
      String[] parts = requestLine.split(" ");
      if (parts.length < 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
        writeResponse(socket.getOutputStream(), new Response(400, "Bad Request",
            "{\"ok\":false,\"error\":\"bad_request\"}"));
        return;
      }
      Result result = respond(parts[0], parts[1], body, contentType, token);
      writeResponse(socket.getOutputStream(), result.response);
      if (result.triggerLabel != null && callback != null) {
        try {
          callback.onTrigger(result.triggerLabel, result.source, remote);
        } catch (RuntimeException ignored) {
        }
      }
    } catch (SocketTimeoutException ignored) {
    } catch (IOException ignored) {
    } finally {
      try {
        socket.close();
      } catch (IOException ignored) {
      }
    }
  }

  /** 한 줄(\r\n 또는 \n)을 최대 {@code max} 바이트까지 읽는다. EOF면 null. */
  private static String readLine(InputStream in, int max) throws IOException {
    StringBuilder sb = new StringBuilder();
    int b;
    while ((b = in.read()) >= 0) {
      if (b == '\n') break;
      if (b != '\r') sb.append((char) b);
      if (sb.length() > max) return sb.toString();
    }
    if (b < 0 && sb.length() == 0) return null;
    return sb.toString();
  }

  private static void writeResponse(OutputStream out, Response r) throws IOException {
    byte[] bytes = r.body.getBytes(StandardCharsets.UTF_8);
    String head = "HTTP/1.1 " + r.status + " " + r.reason + "\r\n"
        + "Content-Type: application/json; charset=utf-8\r\n"
        + "Content-Length: " + bytes.length + "\r\n"
        + "Cache-Control: no-store\r\n"
        + "Connection: close\r\n\r\n";
    out.write(head.getBytes(StandardCharsets.ISO_8859_1));
    out.write(bytes);
    out.flush();
  }

  /** 요청을 판정한다(소켓 없이도 호출 가능). */
  public static Result respond(String method, String target, String body, String contentType, String token) {
    String m = method == null ? "" : method.trim().toUpperCase(Locale.ROOT);
    String path = target == null ? "/" : target;
    String query = "";
    int q = path.indexOf('?');
    if (q >= 0) {
      query = path.substring(q + 1);
      path = path.substring(0, q);
    }
    Map<String, String> params = UrlBuilder.parseQuery(query);
    boolean isFormBody = contentType != null && contentType.contains("application/x-www-form-urlencoded");
    Map<String, String> bodyParams =
        (m.equals("POST") && isFormBody) ? UrlBuilder.parseQuery(body) : UrlBuilder.parseQuery(body);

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
    if (supplied == null) supplied = headerToken(target);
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
    if (pre != null && !pre.isEmpty()) source += " · " + pre + "정거장 전";
    if (preMin != null && !preMin.isEmpty()) source += " · " + preMin + "분 전";

    String json = "{\"ok\":true,\"label\":\"" + jsonEscape(label) + "\",\"message\":\"alight alert triggered\"}";
    return new Result(new Response(200, "OK", json), label, source);
  }

  private static String headerToken(String target) {
    // (미사용 예약) 헤더 토큰 지원 확장 자리. 현재는 쿼리/본문 토큰만 사용한다.
    return null;
  }

  private static String sanitizeLabel(String label) {
    String s = label.replace('\n', ' ').replace('\r', ' ').trim();
    if (s.length() > 60) s = s.substring(0, 60);
    return s;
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
          if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
          else sb.append(c);
      }
    }
    return sb.toString();
  }

  /** 표시용 간단한 HTTP GET (연결 테스트). 응답 코드를 돌려주고 실패하면 -1. */
  public static int probe(String host, int port, int timeoutMs) {
    try (Socket s = new Socket()) {
      s.connect(new InetSocketAddress(host, port), timeoutMs);
      s.setSoTimeout(timeoutMs);
      OutputStream out = s.getOutputStream();
      String req = "GET /ping HTTP/1.1\r\nHost: " + host + "\r\nConnection: close\r\n\r\n";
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
