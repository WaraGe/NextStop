// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.34 — 앱 내 업데이트 내려받기 진행률 표기·진행 막대 상태·TalkBack 낭독 구간(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.Locale;

/**
 * 업데이트 APK를 내려받는 동안 설정 탭이 보여 주는 진행률 문구와 진행 막대 상태.
 *
 * <ul>
 *   <li>{@link #format(long, long)} — 전체 크기를 알면(HTTP {@code Content-Length} 또는 릴리스
 *       자산 크기) {@code "XX% · 662.68 KB / 662.68 KB"} — <b>십진 KB/MB/GB/TB만</b> 쓴다
 *       (1,000 B = 1 KB, 1,000,000 B = 1 MB — 2진 단위 금지);</li>
 *   <li>{@link #isDeterminate(long)} — 전체 크기를 모르면 false: 퍼센트를 지어내지 않고
 *       미정 progress bar와 받은 용량({@link #unknown(long)})만 보여 준다.</li>
 *   <li>v0.1.33: {@link #barState(boolean, boolean, long, long)} — 가로 진행 막대 상태
 *       ({@link #BAR_HIDDEN} = -2 숨김, {@link #BAR_INDETERMINATE} = -1 미정 흐름, 0..100 퍼센트).</li>
 *   <li>v0.1.34: {@link #announceBucket(long, long)} · {@link #announceKey(boolean, boolean, int,
 *       long, long)} — TalkBack polite live region이 진행 줄을 읽는 구간(전체 크기를 알면 10%마다,
 *       모르면 십진 1 MB마다)과 단조 시계 경과 시간 {@link #elapsedMs(long, long)}.</li>
 * </ul>
 */
public final class UpdateProgress {
  private UpdateProgress() {}

  /** v0.1.33: 진행 막대 숨김 — 내려받기 비활성 또는 취소 중. */
  public static final int BAR_HIDDEN = -2;
  /** v0.1.33: 진행 막대 미정 흐름 — 전체 크기를 모름. */
  public static final int BAR_INDETERMINATE = -1;

  /** 전체 크기를 알 때만 실제 퍼센트를 보여 줄 수 있다. */
  public static boolean isDeterminate(long total) {
    return total > 0;
  }

  /**
   * 받은 양 {@code done} / 전체 {@code total}의 퍼센트(0..100). 전체를 모르면 -1.
   * 전체를 넘긴 값은 100으로, 음수는 0으로 자른다.
   */
  public static int percent(long done, long total) {
    if (total <= 0) return -1;
    long d = Math.max(0L, done);
    if (d >= total) return 100;
    // v0.1.13: done이 아주 큰 값(> Long.MAX_VALUE / 100)이면 d * 100이 음수로 넘쳐 percent가 0으로
    // 돌아가던 것을, 실수 비율로 계산해 넘침을 피한다.
    long p = d <= Long.MAX_VALUE / 100L
        ? (d * 100L) / total
        : (long) ((double) d * 100.0 / (double) total);
    return (int) Math.max(0L, Math.min(99L, p));
  }

  /**
   * v0.1.33: 가로 진행 막대 상태 — 활성·총량 있음이면 0..100 퍼센트, 총량 미정이면
   * {@link #BAR_INDETERMINATE}(-1), 비활성이거나 취소 중이면 {@link #BAR_HIDDEN}(-2).
   * 사용자 규칙: 용량과 마찬가지로 막대도 단색(그라데이션 0%)만 그린다.
   */
  public static int barState(boolean active, boolean canceling, long done, long total) {
    if (!active || canceling) return BAR_HIDDEN;
    if (!isDeterminate(total)) return BAR_INDETERMINATE;
    return percent(done, total);
  }

  /**
   * v0.1.33: 검증된 성공 결과를 받은 화면이 설치 화면을 자동으로 열어도 되는지 — 성공이고,
   * 사용자가 다운로드가 이미 끝난 뒤에 취소를 눌러 "취소하지 못했습니다"(cancelTooLate) 상태가
   * 아니어야 한다. 취소가 늦은 경우에도 받아 둔 APK는 남아 [업데이트 설치]로 설치할 수 있다.
   */
  public static boolean shouldOpenInstallAfterResult(boolean ok, boolean cancelTooLate) {
    return ok && !cancelTooLate;
  }

  /**
   * v0.1.33: 십진 용량 표기 — {@code 999 B} · {@code 66.27 KB} · {@code 1.40 MB} · {@code 1.25 GB}.
   * 1,000 B = 1 KB, 1,000,000 B = 1 MB만 쓴다(2진 단위 없음). 음수는 {@code 0 B}.
   */
  public static String size(long bytes) {
    if (bytes < 1000L) return Math.max(0L, bytes) + " B";
    double v = bytes / 1000.0;
    String[] units = {"KB", "MB", "GB", "TB"};
    int u = 0;
    while (u < units.length - 1 && Math.round(v * 100.0) >= 100000L) {
      v /= 1000.0;
      u++;
    }
    return String.format(Locale.ROOT, "%.2f %s", v, units[u]);
  }

  /**
   * 전체 크기를 아는 진행률 문구: {@code "42% · 66.27 KB / 139.90 KB"}.
   * 전체 크기를 모르면 빈 문자열(대신 {@link #unknown(long)}을 쓴다).
   */
  public static String format(long done, long total) {
    if (!isDeterminate(total)) return "";
    // v0.1.12: 받은 양이 전체를 넘겨도 "100% · 2.20 MB / 2.10 MB"처럼 전체보다 큰 값을 보이지 않는다.
    long shown = Math.max(0L, Math.min(done, total));
    return percent(done, total) + "% · " + size(shown) + " / " + size(total);
  }

  /** 전체 크기를 모를 때의 문구: {@code "662.68 KB 수신 · 전체 크기 확인 중"}. */
  public static String unknown(long done) {
    return size(done) + " 수신 · 전체 크기 확인 중";
  }

  /**
   * v0.1.31: 재시도 중 진행 줄에 붙는 라벨 — {@code "다시 시도 1/2"}. 재시도 번호가 범위 밖
   * (1..maxRetries 밖)이거나 maxRetries가 0 이하이면 빈 문자열(재시도가 아니다).
   */
  public static String retryLabel(int retryNumber, int maxRetries) {
    if (maxRetries <= 0 || retryNumber <= 0 || retryNumber > maxRetries) return "";
    return "다시 시도 " + retryNumber + "/" + maxRetries;
  }

  /**
   * v0.1.31: 재시도 라벨을 진행 문구 앞에 붙인다 — {@code "다시 시도 1/2 · 내려받는 중…"}.
   * 재시도 중이 아니면 원래 문구를 그대로 돌려준다(null은 빈 문자열).
   */
  public static String withRetry(int retryNumber, int maxRetries, String text) {
    String label = retryLabel(retryNumber, maxRetries);
    String body = text == null ? "" : text;
    if (label.isEmpty()) return body;
    return label + " · " + body;
  }

  // ---- v0.1.34: monotonic download elapsed ms + TalkBack announcement bucket

  /**
   * v0.1.34 (PadCTS v1.3.15 패리티): 두 {@link System#nanoTime()} 값 사이의 경과 시간(ms) — 단조
   * 시계라 기기 시각이 바뀌어도 음수나 거대한 값이 되지 않는다. 0 이하의 차이는 0, 1 ms 미만의
   * 차이는 올림해서 1 ms, 결과는 {@link DownloadHistory#MAX_ELAPSED_MS}(600,000 ms) 상한으로
   * 자른다. 나노초 래프어라운드(wrap-around)를 지난 뺄셈도 그대로 맞다.
   */
  public static long elapsedMs(long startNanos, long endNanos) {
    long delta = endNanos - startNanos;
    if (delta <= 0L) return 0L;
    long ms = delta / 1_000_000L;
    if (ms <= 0L) ms = 1L;
    return Math.min(ms, DownloadHistory.MAX_ELAPSED_MS);
  }

  // ---- v0.1.37: average-speed remaining time (PadCTS v1.3.18 · PayCal v0.6.2 · PadFont v1.3.16 · SmoothOS v0.5.8 패리티)

  /** v0.1.37: 남은 시간을 계산할 만큼 충분한 경과 시간(ms) — 이보다 짧으면 생략한다. */
  public static final long ETA_MIN_ELAPSED_MS = 1_000L;
  /** v0.1.37: 남은 시간 문구로 보여 줄 최대 초 — 이보다 길면(느린 연결·비현실적 값) 생략한다. */
  public static final long ETA_MAX_SECONDS = 3_600L;

  /**
   * v0.1.37 (PayCal v0.6.2 · PadCTS v1.3.18 파리티): 남은 시간(초) 추정 — 받은 양·전체 크기·단조
   * 시계 경과 시간(ms)으로 평균 속도를 내 {@code (total - done) / (done / elapsed)}를 올림한다.
   * 전체 크기를 모르거나(chunked), 받은 양이 0이거나, 이미 다 받았거나(완료), 경과 시간이
   * {@link #ETA_MIN_ELAPSED_MS}(1초)보다 짧거나, 남은 시간이 {@link #ETA_MAX_SECONDS}(1시간)를
   * 넘으면 -1(생략). 절대 던지지 않고 NaN·무한대·오버플로를 거부한다.
   */
  public static long etaSeconds(long done, long total, long elapsedMs) {
    if (total <= 0L || done <= 0L || done >= total) return -1L;
    if (elapsedMs < ETA_MIN_ELAPSED_MS) return -1L;
    long d = Math.min(done, total);
    double speed = (double) d / (double) elapsedMs; // bytes per ms
    if (!(speed > 0.0) || Double.isNaN(speed) || Double.isInfinite(speed)) return -1L;
    double remainingMs = (double) (total - d) / speed;
    if (Double.isNaN(remainingMs) || Double.isInfinite(remainingMs) || remainingMs <= 0.0) return -1L;
    long secs = (long) Math.ceil(remainingMs / 1000.0);
    if (secs < 1L) secs = 1L;
    if (secs > ETA_MAX_SECONDS) return -1L;
    return secs;
  }

  /**
   * v0.1.37: 남은 시간 문구 — {@code 남은 시간 약 12초}, 계산할 수 없으면 빈 문자열(생략).
   * 360dp·1.15× 한 줄 예산 안의 짧은 문구다.
   */
  public static String etaText(long done, long total, long elapsedMs) {
    long secs = etaSeconds(done, total, elapsedMs);
    return secs > 0L ? "남은 시간 약 " + secs + "초" : "";
  }

  // ---- v0.1.38: 최근 4초 구간 남은 시간 (PadGuard v0.3.11 패리티)

  /** v0.1.38: 최근 속도 표본 구간(ms) — 평균 속도 대신 최근 4초의 속도로 남은 시간을 낸다. */
  public static final long ETA_WINDOW_MS = 4_000L;
  /** v0.1.38: 구간에 보관하는 최대 표본 수(64 KB · 1% 단계 표본). */
  public static final int ETA_WINDOW_MAX_SAMPLES = 32;

  /**
   * v0.1.38 (PadGuard v0.3.11 패리티): 최근 {@link #ETA_WINDOW_MS}(4초) 구간의 (단조 경과 ms, 받은 바이트)
   * 표본으로 남은 시간을 추정한다. v0.1.37의 전체 평균은 시작 직후 멈춤·버스트 한 번에 이후 추정이
   * 모두 왜곡됐다 — 이 구간은 최근 구간의 속도로 계산하고 구간은 최소 {@link #ETA_MIN_ELAPSED_MS}(1초)를
   * 보장한다. 구간 안에 표본이 모자라면 표본이 1초 이상 쌓일 때까지 오래된 표본을 끌어온다.
   * 추정이 1시간({@link #ETA_MAX_SECONDS})을 넘거나 구간에서 받은 바이트가 0(멈춤)이거나 전체 크기를
   * 모르거나 이미 완료면 -1(생략). 표본 추가는 다운로드 워커, 계산은 화면 스레드가 하므로 동기화한다.
   * 거꾸로 가거나 음수인 표본은 무시하고 최대 {@link #ETA_WINDOW_MAX_SAMPLES}개만 보관한다.
   */
  public static final class EtaWindow {
    private final long[] elapsed = new long[ETA_WINDOW_MAX_SAMPLES];
    private final long[] done = new long[ETA_WINDOW_MAX_SAMPLES];
    private int count;

    /** 모든 표본을 지운다(새 다운로드 · 재시도 시작 · 취소). */
    public synchronized void reset() {
      count = 0;
    }

    /** 표본 하나를 더한다. 단조(경과·받은 양이 뒤로 가지 않음)가 아니면 무시한다. */
    public synchronized void add(long doneBytes, long elapsedMs) {
      if (doneBytes < 0L || elapsedMs < 0L) return;
      if (count > 0) {
        int last = count - 1;
        if (elapsedMs < elapsed[last] || doneBytes < done[last]) return;
        if (elapsedMs == elapsed[last] && doneBytes == done[last]) return;
      }
      if (count == ETA_WINDOW_MAX_SAMPLES) {
        System.arraycopy(elapsed, 1, elapsed, 0, count - 1);
        System.arraycopy(done, 1, done, 0, count - 1);
        count--;
      }
      elapsed[count] = elapsedMs;
      done[count] = doneBytes;
      count++;
    }

    /** 지금 보관 중인 표본 수(0..{@link #ETA_WINDOW_MAX_SAMPLES}). */
    public synchronized int size() {
      return count;
    }

    /**
     * 최근 구간 속도의 남은 초(올림) 또는 -1(생략). 마지막 표본 시각까지의 시간만 계산한다 — 멈춘
     * 다운로드의 현재 경과 시간까지 반영하려면 {@link #etaSeconds(long, long)}를 쓴다.
     */
    public synchronized long etaSeconds(long total) {
      return etaSeconds(total, count < 1 ? 0L : elapsed[count - 1]);
    }

    /**
     * v0.1.38: 시도 중 현재 경과 시간({@code nowElapsedMs})까지 반영한 최근 구간 남은 초. 새 표본이
     * 없이 흐른 멈춤 시간이 속도 계산에 들어가 추정이 마지막 표본 값에 얼지 않고 늘어난다(1시간을 넘으면
     * 생략). 마지막 표본보다 이른 값은 무시한다.
     */
    public synchronized long etaSeconds(long total, long nowElapsedMs) {
      if (count < 1 || total <= 0L) return -1L;
      int last = count - 1;
      long dNow = done[last];
      long eNow = Math.max(elapsed[last], nowElapsedMs);
      if (dNow <= 0L || dNow >= total) return -1L;
      int first = last;
      while (first > 0 && eNow - elapsed[first - 1] <= ETA_WINDOW_MS) first--;
      while (first > 0 && eNow - elapsed[first] < ETA_MIN_ELAPSED_MS) first--;
      long span = eNow - elapsed[first];
      long bytes = dNow - done[first];
      if (span < ETA_MIN_ELAPSED_MS || bytes <= 0L) return -1L;
      double rate = (double) bytes / (double) span; // bytes per ms
      if (!(rate > 0.0) || Double.isNaN(rate) || Double.isInfinite(rate)) return -1L;
      double remainingMs = (double) (total - dNow) / rate;
      if (Double.isNaN(remainingMs) || Double.isInfinite(remainingMs) || remainingMs <= 0.0) return -1L;
      double secs = Math.ceil(remainingMs / 1000.0);
      if (secs > (double) ETA_MAX_SECONDS) return -1L;
      long out = (long) secs;
      return out <= 0L ? 1L : out;
    }

    /** 최근 구간의 남은 시간 문구({@code 남은 시간 약 2초}) 또는 "". */
    public synchronized String etaText(long total) {
      return etaText(total, count < 1 ? 0L : elapsed[count - 1]);
    }

    /** v0.1.38: 현재 경과 시간을 반영한 남은 시간 문구(멈춤 인식) 또는 "". */
    public synchronized String etaText(long total, long nowElapsedMs) {
      long secs = etaSeconds(total, nowElapsedMs);
      return secs > 0L ? "남은 시간 약 " + secs + "초" : "";
    }
  }

  /**
   * v0.1.38 (PadGuard v0.3.11 패리티): 최근 구간 추정을 쓰는 진행 본문 — 전체 크기를 알면
   * {@code 45% · 630.00 KB / 1.39 MB · 남은 시간 약 2초}(추정이 없으면 남은 시간 생략), 모르면 받은
   * 십진 크기만. v0.1.37의 {@link #format} · {@link #size} 문구는 그대로다.
   */
  public static String progressBody(long done, long total, EtaWindow window) {
    if (isDeterminate(total)) {
      String body = format(done, total);
      String eta = window == null ? "" : window.etaText(total);
      return eta.isEmpty() ? body : body + " \u00b7 " + eta;
    }
    return size(Math.max(0L, done));
  }

  /** v0.1.38: 현재 경과 시간({@code nowElapsedMs})을 반영한 최근 구간 진행 본문. */
  public static String progressBody(long done, long total, EtaWindow window, long nowElapsedMs) {
    if (isDeterminate(total)) {
      String body = format(done, total);
      String eta = window == null ? "" : window.etaText(total, nowElapsedMs);
      return eta.isEmpty() ? body : body + " \u00b7 " + eta;
    }
    return size(Math.max(0L, done));
  }

  /**
   * v0.1.34: TalkBack 낭독 구간 — 진행 줄이 64 KB 단계마다 읽히지 않게 한다. 전체 크기를 알면
   * 10%마다 새 구간(0..10, 100% = 10), 모르면 십진 1 MB마다(0..64, APK 64 MB 상한). 음수는 0으로
   * 본다. 화면은 이 값(또는 {@link #announceKey})이 바뀔 때만 contentDescription을 바꾼다.
   */
  public static int announceBucket(long done, long total) {
    long d = Math.max(0L, done);
    if (isDeterminate(total)) {
      int p = percent(d, total);
      if (p < 0) p = 0;
      return Math.min(10, p / 10);
    }
    long mb = d / 1_000_000L;
    return (int) Math.max(0L, Math.min(64L, mb));
  }

  /**
   * v0.1.34: 진행 줄을 다시 낭독할지 정하는 키 — 취소 중({@code cancel}) · 검증 중({@code verify})
   * · 재시도 번호({@code r<n>})와 낭독 구간({@code b<bucket>})을 합친다. 재시도 시작·취소·검증 전환은
   * 언제나 새 키가 되고, 평소에는 {@link #announceBucket}이 바뀔 때만(10% · 1 MB) 새 키가 된다.
   */
  public static String announceKey(boolean canceling, boolean verifying, int retry, long done, long total) {
    if (canceling) return "cancel";
    if (verifying) return "verify";
    return "r" + Math.max(0, retry) + "b" + announceBucket(done, total);
  }
}
