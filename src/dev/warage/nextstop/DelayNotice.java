// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.17 — 정체·지연 시 예상 도착 시각 변경을 먼저 보여 주는 한 줄 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.util.TimeZone;

/**
 * v0.1.17 (이슈 #1 「남은 정거장 추정치와 실제 위치 구분 및 지연 보정」 후속): 정체·지연이 있을 때
 * <b>예상 도착 시각이 어떻게 바뀌었는지</b>를 탑승 카드 맨 위에서 먼저 보여 준다.
 *
 * <p>NextStop에는 실시간 위치가 없으므로 지연을 아는 방법은 두 가지뿐이다 — 사용자가 누른
 * {@code ±분} 보정({@link RideCountdown#adjustMs()})과 같은 구간의 최근 실측 평균
 * ({@link RideAverage#averageMinutes}). 이 둘을 함께 써서
 *
 * <ul>
 *   <li>{@code +5분} 보정(정체) → {@code 정체 · 도착 예정 19:42 → 19:47 (+5분)}
 *       (실측 평균이 있고 지금 예상이 더 길면 {@code , 실측 평균 20분보다 5분 늦음}을 덧붙인다)</li>
 *   <li>{@code −2분} 보정(조기) → {@code 조기 도착 · 도착 예정 19:42 → 19:40 (−2분)}</li>
 *   <li>보정 없이 실측 평균보다 지금 예상이 길면 → {@code 지연 예상 · 도착 예정 19:47 (실측 평균 15분 기준, 지금 20분)}</li>
 * </ul>
 *
 * <p>바뀐 것이 없으면 {@link #line}은 빈 문자열이라 카드에 아무것도 더하지 않는다(과한 표시 금지).
 * 일시정지 중에는 예정 시각이 흐르지 않으므로 카드가 이 줄을 붙이지 않는다(기존 일시정지 안내와 중복 금지).
 * Android 의존이 없어 JVM 테스트가 문구·경계를 그대로 검증한다.
 */
public final class DelayNotice {
  private DelayNotice() {}

  /** 탑승 카드 콜아웃 제목. */
  public static final String TITLE = "도착 예정 시각 변경";
  /**
   * v0.1.18 감사: ETA 표시 상한 — 실제 최대 남은 시간은 예상 600분 + 정체 보정 60분 = 660분이다.
   * 예전에는 600분에서 잘라 540분 넘는 구간에 +보정을 하면 카드의 도착 예정(HH:MM)과 이 콜아웃의
   * 예정 시각이 서로 달랐다.
   */
  public static final int MAX_DISPLAY_MINUTES = StopEstimate.MAX_REMAINING_MINUTES;

  /** 실측 평균보다 지금 예상(원래 예상 + 보정)이 몇 분 긴지. 평균이 없거나 더 짧으면 0. */
  public static int measuredDelayMinutes(long totalMs, long adjustMs, int avgMinutes) {
    if (avgMinutes <= 0) return 0;
    int current = RideAverage.currentMinutes(totalMs, adjustMs);
    int avg = Math.min(RideAverage.MAX_MINUTES, avgMinutes);
    return Math.max(0, current - avg);
  }

  /**
   * 지금 예상이 평소보다 늦어졌는지 — {@code +분} 보정(정체)이거나, 실측 평균보다 지금 예상이 길 때.
   * 조기 도착 보정({@code −분})만 있을 때는 false.
   */
  public static boolean late(long totalMs, long adjustMs, int avgMinutes) {
    if (adjustMs > 0L) return true;
    return adjustMs == 0L && measuredDelayMinutes(totalMs, adjustMs, avgMinutes) > 0;
  }

  /**
   * 도착 예정 시각이 바뀐 이유 한 단어 — {@code 정체} / {@code 조기 도착} / {@code 지연 예상} / 빈 문자열.
   * 빈 문자열이면 표시할 변경이 없다는 뜻이다.
   */
  public static String headline(long totalMs, long adjustMs, int avgMinutes) {
    if (adjustMs > 0L) return "정체";
    if (adjustMs < 0L) return "조기 도착";
    if (measuredDelayMinutes(totalMs, adjustMs, avgMinutes) > 0) return "지연 예상";
    return "";
  }

  /**
   * 예상 도착 시각 변경 한 줄. 바뀐 것이 없거나 남은 시간이 0 이하면 "".
   *
   * @param nowMs       지금 시각(epoch ms)
   * @param remainingMs 남은 시간(ms) — 보정이 반영된 값
   * @param totalMs     원래 구간 예상 시간(ms)
   * @param adjustMs    지금까지 적용한 보정 합(ms) — 양수 늦춤 / 음수 앞당김
   * @param avgMinutes  같은 구간 실측 평균(분) — 표본이 부족하면 0
   */
  public static String line(
      long nowMs, long remainingMs, long totalMs, long adjustMs, int avgMinutes, TimeZone tz) {
    if (remainingMs <= 0L) return "";
    String head = headline(totalMs, adjustMs, avgMinutes);
    if (head.isEmpty()) return "";

    long adj = Math.max(-RideCountdown.MAX_ADJUST_MS, Math.min(RideCountdown.MAX_ADJUST_MS, adjustMs));
    long rem = Math.max(0L, Math.min(remainingMs, MAX_DISPLAY_MINUTES * 60000L));
    // v0.1.18: nowMs + rem·nowEta - adj 넘침을 포화 연산으로 막는다(자정 넘김은 그대로 ClockText가 처리).
    long nowEta = ClockText.addClamped(nowMs, rem);

    if (adj != 0L) {
      long beforeEta = ClockText.subClamped(nowEta, adj); // 보정 전 예정 시각
      String span = (adj > 0L ? "+" : "−") + CountdownNote.duration(adj > 0L ? adj : -adj);
      StringBuilder sb = new StringBuilder();
      sb.append(head).append(" · 도착 예정 ")
          .append(ClockText.hhmm(beforeEta, tz)).append(" → ").append(ClockText.hhmm(nowEta, tz))
          .append(" (").append(span);
      int delay = measuredDelayMinutes(totalMs, adj, avgMinutes);
      if (adj > 0L && delay > 0) {
        int avg = Math.min(RideAverage.MAX_MINUTES, avgMinutes);
        sb.append(", 실측 평균 ").append(CountdownNote.duration(avg * 60000L))
            .append("보다 ").append(delay).append("분 늦음");
      }
      sb.append(')');
      return sb.toString();
    }

    int avg = Math.min(RideAverage.MAX_MINUTES, avgMinutes);
    int current = RideAverage.currentMinutes(totalMs, 0L);
    return head + " · 도착 예정 " + ClockText.hhmm(nowEta, tz) + " (실측 평균 "
        + CountdownNote.duration(avg * 60000L) + " 기준, 지금 " + current + "분)";
  }
}
