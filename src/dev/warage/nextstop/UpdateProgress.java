// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.11 — 앱 내 업데이트 내려받기 진행률 표기(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.Locale;

/**
 * 업데이트 APK를 내려받는 동안 설정 탭이 보여 주는 진행률 문구.
 *
 * <ul>
 *   <li>{@link #format(long, long)} — 전체 크기를 알면(HTTP {@code Content-Length} 또는 릴리스
 *       자산 크기) {@code "XX% · X.X / Y.Y MB"};</li>
 *   <li>{@link #isDeterminate(long)} — 전체 크기를 모르면 false: 퍼센트를 지어내지 않고
 *       미정 progress bar와 받은 용량({@link #unknown(long)})만 보여 준다.</li>
 * </ul>
 */
public final class UpdateProgress {
  private UpdateProgress() {}

  private static final long BYTES_PER_MB = 1024L * 1024L;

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

  /** 메가바이트 표기(1024*1024 바이트 = 1MB, 소수 첫째 자리), 예: {@code "1.2"}. */
  public static String megabytes(long bytes) {
    double mb = Math.max(0L, bytes) / (double) BYTES_PER_MB;
    return String.format(Locale.ROOT, "%.1f", mb);
  }

  /**
   * 전체 크기를 아는 진행률 문구: {@code "42% · 0.9 / 2.1 MB"}.
   * 전체 크기를 모르면 빈 문자열(대신 {@link #unknown(long)}을 쓴다).
   */
  public static String format(long done, long total) {
    if (!isDeterminate(total)) return "";
    // v0.1.12: 받은 양이 전체를 넘겨도 "100% · 2.2 / 2.1 MB"처럼 전체보다 큰 값을 보이지 않는다.
    long shown = Math.max(0L, Math.min(done, total));
    return percent(done, total)
        + "% · "
        + megabytes(shown)
        + " / "
        + megabytes(total)
        + " MB";
  }

  /** 전체 크기를 모를 때의 문구: {@code "0.9 MB 수신 · 전체 크기 확인 중"}. */
  public static String unknown(long done) {
    return megabytes(done) + " MB 수신 · 전체 크기 확인 중";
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
}
