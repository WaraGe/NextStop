// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.15 — 같은 구간 최근 하차 기록의 실측 평균 소요 시간 제안 칩 규칙 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.util.List;

/**
 * v0.1.15: 탑승 중 카운트다운 카드의 "실측 평균 소요시간 제안 칩" 규칙.
 *
 * <p>같은 노선·승차역·하차역(같은 방향)의 최근 하차 기록({@link RideBook.HistoryEntry})이
 * {@link #MIN_SAMPLES}회 이상 쌓였으면, 그 기록들의 실제 소요 시간 평균을 내어 지금 카운트다운의
 * 남은 시간을 그 평균에 맞추는 보정 값을 계산한다(예: {@code 평균 약 19분 적용}).
 *
 * <ul>
 *   <li>지하철 구간이 유효하고 소요 시간을 알 수 있는 기록만 센다(단축어 일반 기록·다른 구간·0분 기록 제외).
 *   <li>평균은 분 단위로 반올림하며 1~{@value #MAX_MINUTES}분 범위로 제한한다.
 *   <li>보정 값은 한 번의 칩(서비스 {@code adjustTrip}의 ±{@value #MAX_STEP_MINUTES}분 상한)으로
 *       적용할 수 있는 범위로 제한한다 — 차이가 더 크면 눌렀을 때 다시 계산된 칩을 한 번 더 누른다.
 * </ul>
 *
 * <p>Android 의존이 없어 JVM 테스트가 평균·반올림·상한·문구를 그대로 검증한다.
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
    long sum = 0L;
    for (long v : s) sum += v;
    return sum / s.length;
  }

  /** 평균 소요 시간을 분으로 반올림(1~{@value #MAX_MINUTES}분). 기록이 부족하면 0. */
  public static int averageMinutes(List<RideBook.HistoryEntry> history, String lineId, String from, String to) {
    long avg = averageMs(history, lineId, from, to);
    if (avg <= 0L) return 0;
    long m = Math.round(avg / 60000.0);
    if (m < 1L) m = 1L;
    if (m > MAX_MINUTES) m = MAX_MINUTES;
    return (int) m;
  }

  /** 지금 보정까지 반영된 전체 예상 시간의 분 값(반올림, 0~{@value #MAX_MINUTES}). */
  public static int currentMinutes(long totalMs, long adjustMs) {
    long adjusted = Math.max(0L, totalMs + adjustMs);
    long m = Math.round(adjusted / 60000.0);
    if (m < 0L) m = 0L;
    if (m > MAX_MINUTES) m = MAX_MINUTES;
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

  /** 제안 칩 이름: {@code 평균 약 19분 적용}. */
  public static String chipLabel(int averageMinutes) {
    int m = Math.max(1, Math.min(MAX_MINUTES, averageMinutes));
    return "평균 " + HistoryText.duration(m * 60000L) + " 적용";
  }

  /** 이미 평균과 같을 때의 칩 이름: {@code 평균 약 19분 반영됨}. */
  public static String appliedLabel(int averageMinutes) {
    int m = Math.max(1, Math.min(MAX_MINUTES, averageMinutes));
    return "평균 " + HistoryText.duration(m * 60000L) + " 반영됨";
  }

  /** 제안 아래 설명 한 줄: {@code 최근 2회 실측 평균 약 19분 — 누르면 지금 예상 시간을 평균에 맞춥니다.}. */
  public static String note(int sampleCount, int averageMinutes) {
    int c = Math.max(0, sampleCount);
    int m = Math.max(1, Math.min(MAX_MINUTES, averageMinutes));
    return "최근 " + c + "회 실측 평균 " + HistoryText.duration(m * 60000L)
        + " — 누르면 지금 예상 시간을 평균에 맞춥니다.";
  }

  /** 평균을 적용한 뒤의 토스트. */
  public static String appliedToast(int averageMinutes) {
    int m = Math.max(1, Math.min(MAX_MINUTES, averageMinutes));
    return "실측 평균 " + HistoryText.duration(m * 60000L) + "에 맞췄습니다";
  }

  /** 이미 평균과 같을 때의 토스트. */
  public static String alreadyToast() {
    return "이미 실측 평균과 같습니다";
  }
}
