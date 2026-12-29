// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.33 — 앱 내 업데이트 내려받기 진행률 표기·진행 막대 상태(순수 Java, Android 의존 없음).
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
}
