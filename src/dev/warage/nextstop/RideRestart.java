// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.23 — [다시 타기] 지연 보정 프리셋 · 최근 하차 기록에서 같은 구간 재시작 규칙(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.22: 하차 알림의 <b>[다시 타기]</b>와 최근 하차 기록 카드의 <b>[다시 타기]</b>가 같은 규칙을 쓰도록
 * 모은 순수 Java 규칙.
 *
 * <ul>
 *   <li>{@link #normalizeAdjust} — 저장된 ±분 보정값을 {@link RideCountdown#MAX_ADJUST_MS}(60분) 범위로
 *       정리한다. 0은 보정 없음, ±60 밖의 값은 손상된 저장값으로 보고 0으로 둔다(조용히 60으로 바꾸지 않는다).</li>
 *   <li>{@link #adjustMinutesFromMs} — 탑승 중 누적 보정(ms)을 다음 [다시 타기]가 이어 쓸 정수 분으로 반올림.</li>
 *   <li>{@link #sameSegment} — 저장된 마지막 탑승과 같은 구간(노선·승차역·하차역)인지. 다른 구간의 보정을
 *       섞지 않기 위해 최근 하차 기록의 [다시 타기]는 같은 구간일 때만 보정 프리셋을 붙인다.</li>
 *   <li>{@link #fromHistory} — 최근 하차 기록 한 건을 같은 구간으로 다시 타기할 시작 계획
 *       (노선·역·제목·예상 분·정거장 수·미리 알림 계획·보정 프리셋).</li>
 *   <li>{@link #restartNote} — 시작 안내 문구({@code 다시 타기 — 지난 보정 +5분을 이어서 시작}).</li>
 * </ul>
 *
 * <p>Android 의존이 없어 JVM 테스트가 보정 경계·구간 일치·기록 계획·문구를 그대로 검증한다.
 */
public final class RideRestart {
  private RideRestart() {}

  /** 저장할 수 있는 보정 분의 절댓값 상한 — {@link RideCountdown#MAX_ADJUST_MS}(60분)과 같은 값. */
  public static final int MAX_ADJUST_MINUTES = (int) (RideCountdown.MAX_ADJUST_MS / 60000L);

  /**
   * v0.1.22 감사: 이번 탑승(예상 {@code minutes}분)에 프리셋을 적용해도 남는 시간이 최소 1분 이상이 되도록
   * 음수 프리셋을 제한한다. 예전처럼 -분 프리셋을 그대로 적용하면 짧은 구간에서 남은 시간이 0이 되어
   * [다시 타기] 직후 바로 도착으로 판정될 수 있다. 양수 프리셋은 ±{@value #MAX_ADJUST_MINUTES} 그대로.
   */
  public static int clampPresetForTrip(int presetMinutes, int minutes) {
    int p = normalizeAdjust(presetMinutes);
    int m = Math.max(1, Math.min(600, minutes));
    int minPreset = -(m - 1);
    if (p < minPreset) p = minPreset;
    return p;
  }

  /** 저장된 보정 분을 정리한다. 0은 보정 없음, ±{@value #MAX_ADJUST_MINUTES} 밖은 손상된 값으로 0. */
  public static int normalizeAdjust(int minutes) {
    if (minutes < -MAX_ADJUST_MINUTES || minutes > MAX_ADJUST_MINUTES) return 0;
    return minutes;
  }

  /** 보정 분 표기: {@code +5분} · {@code −2분} · {@code 보정 없음}. */
  public static String adjustLabel(int minutes) {
    int m = normalizeAdjust(minutes);
    if (m == 0) return "보정 없음";
    return (m > 0 ? "+" : "−") + Math.abs(m) + "분";
  }

  /** 탑승 중 누적 보정(ms)을 저장할 정수 분으로 반올림한다(±{@value #MAX_ADJUST_MINUTES} 상한). */
  public static int adjustMinutesFromMs(long adjustMs) {
    if (adjustMs == 0L) return 0;
    double m = Math.round(adjustMs / 60000.0);
    if (m > MAX_ADJUST_MINUTES) m = MAX_ADJUST_MINUTES;
    if (m < -MAX_ADJUST_MINUTES) m = -MAX_ADJUST_MINUTES;
    return (int) m;
  }

  /** 두 구간(노선·승차역·하차역)이 같은지. 빈 값이 하나라도 있으면 false. */
  public static boolean sameSegment(
      String lineA, String fromA, String toA, String lineB, String fromB, String toB) {
    if (isEmpty(lineA) || isEmpty(fromA) || isEmpty(toA)
        || isEmpty(lineB) || isEmpty(fromB) || isEmpty(toB)) return false;
    return lineA.trim().equals(lineB.trim())
        && fromA.trim().equals(fromB.trim())
        && toA.trim().equals(toB.trim());
  }

  /**
   * 저장된 마지막 탑승 보정값 중 이 구간에 이어 쓸 값. 마지막 탑승과 같은 구간일 때만 정리된 보정값을,
   * 아니면 0(보정 없음)을 돌려준다.
   */
  public static int presetFor(
      String lineId, String from, String to,
      int savedAdjustMinutes, String lastLineId, String lastFrom, String lastTo) {
    if (!sameSegment(lineId, from, to, lastLineId, lastFrom, lastTo)) return 0;
    return normalizeAdjust(savedAdjustMinutes);
  }

  private static boolean isEmpty(String s) {
    return s == null || s.trim().isEmpty();
  }

  /** [다시 타기] 시작 안내 문구 — 보정 프리셋이 있으면 이어 시작함을, 없으면 보정 없이 시작함을 밝힌다. */
  public static String restartNote(int minutes) {
    int m = normalizeAdjust(minutes);
    if (m == 0) return "다시 타기 — 보정 없이 시작";
    return "다시 타기 — 지난 보정 " + adjustLabel(m) + "을 이어서 시작";
  }

  /** 기록에서 같은 구간으로 다시 타기할 수 있는지(지하철 구간이고 노선·두 역이 유효). */
  public static boolean restarteable(RideBook.HistoryEntry e) {
    if (e == null || !e.subway()) return false;
    MetroData.Line line = MetroData.line(e.lineId);
    if (line == null) return false;
    int from = line.indexOf(e.from);
    int to = line.indexOf(e.to);
    return from >= 0 && to >= 0 && from != to;
  }

  /** 기록·마지막 탑승에서 계산한 [다시 타기] 시작 계획. */
  public static final class Plan {
    public final String lineId;
    public final String from;
    public final String to;
    public final String label;
    public final int minutes;
    public final int stops;
    public final int preMode;
    public final int preValue;
    public final int adjustMinutes;

    Plan(
        String lineId, String from, String to, String label, int minutes, int stops,
        int preMode, int preValue, int adjustMinutes) {
      this.lineId = lineId == null ? "" : lineId;
      this.from = from == null ? "" : from;
      this.to = to == null ? "" : to;
      this.label = label == null ? "" : label;
      this.minutes = minutes;
      this.stops = stops;
      this.preMode = preMode;
      this.preValue = preValue;
      this.adjustMinutes = normalizeAdjust(adjustMinutes);
    }

    /**
     * v0.1.23 안정화: 이 계획으로 실제 탑승을 시작해도 되는지 — 노선이 있고 승차역·하차역이
     * 서로 다르며, 분이 1~600·정거장 수가 0~600·미리 알림 계획이 정규 범위 안인지.
     */
    public boolean valid() {
      if (lineId.isEmpty() || from.isEmpty() || to.isEmpty()) return false;
      if (from.equals(to)) return false;
      if (minutes < 1 || minutes > 600 || stops < 0 || stops > 600) return false;
      MetroData.Line line = MetroData.line(lineId);
      if (line == null) return false;
      int fi = line.indexOf(from);
      int ti = line.indexOf(to);
      if (fi < 0 || ti < 0 || fi == ti) return false;
      int mode = AlightSettings.normalizePreMode(preMode);
      int value = AlightSettings.normalizePlanValue(mode, preValue);
      return preMode == mode && preValue == value;
    }
  }

  /**
   * 최근 하차 기록 한 건을 같은 구간으로 다시 타기할 계획. 지하철 구간이 아니거나 유효하지 않으면 null.
   * 미리 알림 계획은 지금 설정({@code preMode}·{@code preValue})으로 다시 계산하고(짧은 구간 자동 조정 포함),
   * 보정 프리셋은 저장된 마지막 탑승 구간과 이 기록의 구간이 같을 때만 이어 쓴다.
   */
  public static Plan fromHistory(
      RideBook.HistoryEntry e, String alias, int preMode, int preValue,
      int savedAdjustMinutes, String lastLineId, String lastFrom, String lastTo) {
    if (!restarteable(e)) return null;
    MetroData.Line line = MetroData.line(e.lineId);
    if (line == null) return null;
    int from = line.indexOf(e.from);
    int to = line.indexOf(e.to);
    MetroData.Trip trip = MetroData.trip(line, from, to);
    if (trip == null) return null;
    int[] plan = AlightSettings.preAlertPlan(trip.stops, trip.estMinutes, preMode, preValue);
    // v0.1.23 안정화: 별칭도 저장 값처럼 정제한다(제어 문자·줄바꿈·16 코드 포인트 상한).
    String a = RideBook.sanitizeAlias(alias);
    String label = a.isEmpty() ? e.from + " → " + e.to : a;
    int adj = presetFor(line.id, e.from, e.to, savedAdjustMinutes, lastLineId, lastFrom, lastTo);
    return new Plan(line.id, e.from, e.to, label, trip.estMinutes, trip.stops, plan[0], plan[1], adj);
  }
}
