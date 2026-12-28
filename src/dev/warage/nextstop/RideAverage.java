// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.16 — 같은 구간 최근 하차 기록의 실측 평균·편차·신뢰도 요약과 보정 제안 규칙 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.util.List;

/**
 * v0.1.15~16: 탑승 중 카운트다운 카드와 최근 하차 알림 기록 카드의 "실측 소요 시간" 요약 규칙.
 *
 * <p>같은 노선·승차역·하차역(같은 방향)의 최근 하차 기록({@link RideBook.HistoryEntry})이
 * {@link #MIN_SAMPLES}회 이상 쌓였으면,
 *
 * <ul>
 *   <li>{@link #averageMs}·{@link #averageMinutes} — 실제 소요 시간 평균(분 단위 반올림, 1~{@value #MAX_MINUTES}분).</li>
 *   <li>{@link #rangeLabel} — 최소~최대 편차 한 줄(예: {@code 18~21분}, 편차가 없으면 빈 문자열).</li>
 *   <li>{@link #reliability} — 표본 수에 따른 실측 신뢰도 배지({@code 참고용} 2회 · {@code 보통} 3~4회 · {@code 높음} 5회 이상).</li>
 *   <li>{@link #summary} — 기록 카드용 한 줄 요약 {@code 표본 3회 · 평균 약 19분 · 범위 18~21분 · 신뢰도 보통}.</li>
 *   <li>{@link #entryBadge} — 기록 한 건이 평소와 얼마나 다른지 {@code 평소보다 2분 김 · 표본 3회 · …}.</li>
 *   <li>{@link #deltaMinutes} — 지금 예상 시간을 평균에 맞추는 1회 보정 값(±{@value #MAX_STEP_MINUTES}분 상한).</li>
 * </ul>
 *
 * <p>표본이 1회 이하면 평균·편차·신뢰도 표시는 모두 빈 문자열/0이라 과한 표시를 하지 않는다.
 * Android 의존이 없어 JVM 테스트가 평균·범위·신뢰도·반올림·상한·문구를 그대로 검증한다.
 */
public final class RideAverage {
  private RideAverage() {}

  /** 평균을 제안하려면 같은 구간 실측 기록이 최소 이만큼 있어야 한다. */
  public static final int MIN_SAMPLES = 2;
  /** 한 번의 보정 칩으로 적용할 수 있는 최대 분(NextStopService.adjustTrip ±30분과 같은 값). */
  public static final int MAX_STEP_MINUTES = 30;
  /** 예상 소요 시간 상한(NextStopService.startTrip 1~600분과 같은 값). */
  public static final int MAX_MINUTES = 600;
  /**
   * v0.1.19 감사: 보정까지 반영한 지금 예상 시간의 상한 — 원래 예상 600분 + 정체 보정 60분
   * ({@link RideCountdown#MAX_ADJUST_MS}) = 660분. 예전에는 {@link #currentMinutes}가 600분에서
   * 잘라, 600분 구간을 +분 보정하면 DelayNotice·평균 맞춤이 실제보다 60분 짧은 지금 예상(600분)을
   * 적었습니다(예: 600+10 보정 후 평균 590분과 비교 → 20분 늦음이 아닌 10분 늦음).
   */
  public static final int ADJUSTED_MAX_MINUTES = MAX_MINUTES + (int) (RideCountdown.MAX_ADJUST_MS / 60000L);
  /** 실측 신뢰도 "높음"의 최소 표본 수. */
  public static final int HIGH_CONFIDENCE_SAMPLES = 5;

  /**
   * 같은 노선·승차역·하차역(같은 방향)의 유효한 하차 기록 소요 시간(ms)만 모은다.
   * 기록은 최신순 최대 {@value RideBook#MAX_HISTORY}건이라 결과도 그 안에서 끝난다.
   */
  public static long[] samples(List<RideBook.HistoryEntry> history, String lineId, String from, String to) {
    if (history == null || lineId == null || from == null || to == null
        || lineId.isEmpty() || from.isEmpty() || to.isEmpty()) {
      return new long[0];
    }
    long[] tmp = new long[Math.min(history.size(), RideBook.MAX_HISTORY)];
    int n = 0;
    for (RideBook.HistoryEntry e : history) {
      if (e == null || !e.subway()) continue;
      if (!lineId.equals(e.lineId) || !from.equals(e.from) || !to.equals(e.to)) continue;
      long d = e.durationMs();
      if (d <= 0L) continue;
      if (n >= tmp.length) break;
      tmp[n++] = d;
    }
    long[] out = new long[n];
    System.arraycopy(tmp, 0, out, 0, n);
    return out;
  }

  /** 같은 구간 실측 기록 수(소요 시간을 알 수 있는 기록만). */
  public static int sampleCount(List<RideBook.HistoryEntry> history, String lineId, String from, String to) {
    return samples(history, lineId, from, to).length;
  }

  /** 같은 구간 실측 기록의 평균 소요 시간(ms). 기록이 {@link #MIN_SAMPLES}개 미만이면 0. */
  public static long averageMs(List<RideBook.HistoryEntry> history, String lineId, String from, String to) {
    long[] s = samples(history, lineId, from, to);
    if (s.length < MIN_SAMPLES) return 0L;
    return meanMs(s);
  }

  private static long meanMs(long[] s) {
    long sum = 0L;
    for (long v : s) sum += v;
    return sum / s.length;
  }

  /** 평균 소요 시간을 분으로 반올림(1~{@value #MAX_MINUTES}분). 기록이 부족하면 0. */
  public static int averageMinutes(List<RideBook.HistoryEntry> history, String lineId, String from, String to) {
    long avg = averageMs(history, lineId, from, to);
    if (avg <= 0L) return 0;
    return clampMinutes(Math.round(avg / 60000.0));
  }

  /** 같은 구간 실측 기록의 최소 소요 시간(ms). 기록이 {@link #MIN_SAMPLES}개 미만이면 0. */
  public static long minMs(List<RideBook.HistoryEntry> history, String lineId, String from, String to) {
    long[] s = samples(history, lineId, from, to);
    if (s.length < MIN_SAMPLES) return 0L;
    long min = s[0];
    for (long v : s) if (v < min) min = v;
    return min;
  }

  /** 같은 구간 실측 기록의 최대 소요 시간(ms). 기록이 {@link #MIN_SAMPLES}개 미만이면 0. */
  public static long maxMs(List<RideBook.HistoryEntry> history, String lineId, String from, String to) {
    long[] s = samples(history, lineId, from, to);
    if (s.length < MIN_SAMPLES) return 0L;
    long max = s[0];
    for (long v : s) if (v > max) max = v;
    return max;
  }

  private static int clampMinutes(long m) {
    if (m < 1L) return 1;
    if (m > MAX_MINUTES) return MAX_MINUTES;
    return (int) m;
  }

  /**
   * v0.1.16: 최소~최대 편차 한 줄(예: {@code 18~21분}, 65~80분 → {@code 약 1시간 5분~약 1시간 20분}).
   * 분으로 반올림한 최소·최대가 같으면 빈 문자열(편차 없음 — 과한 표시 없음).
   */
  public static String rangeLabel(long minMs, long maxMs) {
    if (minMs <= 0L || maxMs <= 0L || maxMs < minMs) return "";
    int lo = clampMinutes(Math.round(minMs / 60000.0));
    int hi = clampMinutes(Math.round(maxMs / 60000.0));
    if (lo == hi) return "";
    if (hi < 60) return lo + "~" + hi + "분";
    return HistoryText.duration(lo * 60000L) + "~" + HistoryText.duration(hi * 60000L);
  }

  /** v0.1.16: 표본 수에 따른 실측 신뢰도 배지 — 2회 참고용 · 3~4회 보통 · 5회 이상 높음(1회 이하는 ""). */
  public static String reliability(int sampleCount) {
    if (sampleCount < MIN_SAMPLES) return "";
    if (sampleCount >= HIGH_CONFIDENCE_SAMPLES) return "높음";
    if (sampleCount >= 3) return "보통";
    return "참고용";
  }

  /**
   * v0.1.16: 기록 카드의 한 줄 실측 요약 —
   * {@code 표본 3회 · 평균 약 19분 · 범위 18~21분 · 신뢰도 보통}. 표본이 1회 이하면 "".
   */
  public static String summary(List<RideBook.HistoryEntry> history, String lineId, String from, String to) {
    long[] s = samples(history, lineId, from, to);
    if (s.length < MIN_SAMPLES) return "";
    long min = s[0];
    long max = s[0];
    for (long v : s) {
      if (v < min) min = v;
      if (v > max) max = v;
    }
    int avg = clampMinutes(Math.round(meanMs(s) / 60000.0));
    StringBuilder sb = new StringBuilder();
    sb.append("표본 ").append(s.length).append("회 · 평균 ").append(HistoryText.duration(avg * 60000L));
    String range = rangeLabel(min, max);
    if (!range.isEmpty()) sb.append(" · 범위 ").append(range);
    sb.append(" · 신뢰도 ").append(reliability(s.length));
    return sb.toString();
  }

  /** v0.1.16: 한 표본과 평균(분)의 차이 문구 — {@code 평소보다 2분 김} / {@code 2분 짧음} / {@code 평소와 비슷}. */
  public static String compare(int durationMinutes, int averageMinutes) {
    if (durationMinutes <= 0 || averageMinutes <= 0) return "";
    int d = clampMinutes(durationMinutes) - clampMinutes(averageMinutes);
    if (d == 0) return "평소와 비슷";
    return d > 0 ? "평소보다 " + d + "분 김" : "평소보다 " + (-d) + "분 짧음";
  }

  /**
   * v0.1.16: 하차 기록 한 건의 배지 — {@code 평소보다 2분 김 · 표본 3회 · 평균 약 19분 · 범위 18~21분 · 신뢰도 보통}.
   * 지하철 구간이 아니거나 소요 시간이 없거나 같은 구간 표본이 1회 이하면 "".
   */
  public static String entryBadge(RideBook.HistoryEntry e, List<RideBook.HistoryEntry> history) {
    if (e == null || !e.subway()) return "";
    long dur = e.durationMs();
    if (dur <= 0L) return "";
    int count = sampleCount(history, e.lineId, e.from, e.to);
    if (count < MIN_SAMPLES) return "";
    int avg = averageMinutes(history, e.lineId, e.from, e.to);
    int mine = clampMinutes(Math.round(dur / 60000.0));
    String cmp = compare(mine, avg);
    String sum = summary(history, e.lineId, e.from, e.to);
    return cmp.isEmpty() ? sum : cmp + " · " + sum;
  }

  /** 지금 보정까지 반영된 전체 예상 시간의 분 값(반올림, 0~{@value #ADJUSTED_MAX_MINUTES}). */
  public static int currentMinutes(long totalMs, long adjustMs) {
    // v0.1.18 감사: totalMs + adjustMs 넘침(Long.MAX_VALUE + 보정 → 음수 → 0분)을 포화 덧셈으로 막는다.
    // v0.1.19 감사: 상한을 600이 아니라 600 + 보정 상한 60 = 660분으로 맞춘다.
    long adjusted = Math.max(0L, ClockText.addClamped(totalMs, adjustMs));
    long m = Math.round(adjusted / 60000.0);
    if (m < 0L) m = 0L;
    if (m > ADJUSTED_MAX_MINUTES) m = ADJUSTED_MAX_MINUTES;
    return (int) m;
  }

  /**
   * 실측 평균 분에 맞추려면 지금 적용해야 할 보정 분(양수=늦춤, 음수=앞당김).
   * 평균이 없으면 0, 한 번에 적용할 수 있는 범위는 ±{@value #MAX_STEP_MINUTES}분.
   */
  public static int deltaMinutes(long totalMs, long adjustMs, int averageMinutes) {
    if (averageMinutes <= 0) return 0;
    int target = Math.min(MAX_MINUTES, averageMinutes);
    int delta = target - currentMinutes(totalMs, adjustMs);
    if (delta > MAX_STEP_MINUTES) delta = MAX_STEP_MINUTES;
    if (delta < -MAX_STEP_MINUTES) delta = -MAX_STEP_MINUTES;
    return delta;
  }

  /** v0.1.16: 평균이 0 이하(평균 없음)면 빈 문자열 — 예전에는 0을 1로 올려 "평균 약 1분 적용"을 지어냈다. */
  private static String durationOrEmpty(int averageMinutes) {
    if (averageMinutes <= 0) return "";
    int m = Math.min(MAX_MINUTES, averageMinutes);
    return HistoryText.duration(m * 60000L);
  }

  /** 제안 칩 이름: {@code 평균 약 19분 적용}. 평균이 없으면 "". */
  public static String chipLabel(int averageMinutes) {
    String d = durationOrEmpty(averageMinutes);
    return d.isEmpty() ? "" : "평균 " + d + " 적용";
  }

  /** 이미 평균과 같을 때의 칩 이름: {@code 평균 약 19분 반영됨}. 평균이 없으면 "". */
  public static String appliedLabel(int averageMinutes) {
    String d = durationOrEmpty(averageMinutes);
    return d.isEmpty() ? "" : "평균 " + d + " 반영됨";
  }

  /** 제안 아래 설명 한 줄(기본): {@code 최근 2회 실측 평균 약 19분 — 누르면 지금 예상 시간을 평균에 맞춥니다.}. */
  public static String note(int sampleCount, int averageMinutes) {
    return note(sampleCount, averageMinutes, 0L, 0L);
  }

  /**
   * v0.1.16: 편차(최소~최대)와 신뢰도를 함께 적은 설명 한 줄 —
   * {@code 최근 3회 실측 평균 약 19분(18~21분) · 신뢰도 보통 — 누르면 지금 예상 시간을 평균에 맞춥니다.}.
   * 평균이 없으면 "".
   */
  public static String note(int sampleCount, int averageMinutes, long minMs, long maxMs) {
    String d = durationOrEmpty(averageMinutes);
    if (d.isEmpty()) return "";
    int c = Math.max(0, sampleCount);
    StringBuilder sb = new StringBuilder();
    sb.append("최근 ").append(c).append("회 실측 평균 ").append(d);
    String range = rangeLabel(minMs, maxMs);
    if (!range.isEmpty()) sb.append('(').append(range).append(')');
    String rel = reliability(c);
    if (!rel.isEmpty()) sb.append(" · 신뢰도 ").append(rel);
    sb.append(" — 누르면 지금 예상 시간을 평균에 맞춥니다.");
    return sb.toString();
  }

  /** 평균을 적용한 뒤의 토스트. 평균이 없으면 "". */
  public static String appliedToast(int averageMinutes) {
    String d = durationOrEmpty(averageMinutes);
    return d.isEmpty() ? "" : "실측 평균 " + d + "에 맞췄습니다";
  }

  /** 이미 평균과 같을 때의 토스트. */
  public static String alreadyToast() {
    return "이미 실측 평균과 같습니다";
  }
}
