// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.17 — 시간 비례 '추정' 정거장과 실제 위치를 정직하게 구분하는 표기 규칙 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.17 (이슈 #1 「남은 정거장 추정치와 실제 위치 구분 및 지연 보정」): NextStop에는 실시간 열차 위치
 * 정보가 없어 남은 정거장 수를 <b>남은 시간 비율</b>로 계산한다({@link RideCountdown#remainingStops}).
 * 그 값을 그대로 "남은 3정거장"처럼 보여 주면 실제로 지나온 역의 수와 다를 수 있어 위치처럼 오해된다.
 *
 * <p>그래서 시간 비례 계산 경로에서는 언제나 <b>{@code 시간 기준 약 N정거장}</b>으로 적고, 미리 알림
 * 문구·탑승 카드·공유 문구가 같은 규칙을 쓰게 한다.
 *
 * <ul>
 *   <li>{@link #remainingLabel} — 탑승 카드 오른쪽 줄. 총 정거장 수가 있으면 {@code 시간 기준 약 5정거장}
 *       (도착 시 {@code 곧 도착}), 없으면(0) {@code 남은 12분}.</li>
 *   <li>{@link #preAlertLabel} — 미리 알림 알림·카드 문구. 정거장 모드 + 총 정거장 수 있음 →
 *       {@code 시간 기준 약 1정거장 전}. 총 정거장 수가 없으면(0) {@code RideCountdown}이 설정값을 분으로
 *       해석하므로 {@code 시간 기준 2분 전 (정거장 수 미상)}, 분 모드면 {@code 2분 전}.</li>
 *   <li>{@link #cardPreLine} — 탑승 카드의 {@code 미리 알림: … · 정거장 10개 구간} /
 *       {@code 미리 알림: 2분 전 · 정거장 수 미상(분 단위)} 한 줄.</li>
 *   <li>{@link #unknownStopsNotice} — 총 정거장 수를 모르는 노선(버스 등)을 시작하기 <b>전에</b>
 *       미리 알림이 분 단위로 바뀜을 안내하는 문구.</li>
 * </ul>
 *
 * <p>Android 의존이 없어 JVM 테스트가 문구·경계를 그대로 검증한다.
 */
public final class StopEstimate {
  private StopEstimate() {}

  /** 시간 비례 추정임을 밝히는 접두어. */
  public static final String APPROX_PREFIX = "시간 기준 약 ";
  /**
   * 분으로 표시할 때의 상한 — 예상 600분(NextStopService.startTrip 상한) + 정체 보정 60분
   * (RideCountdown.MAX_ADJUST_MS). v0.1.18 감사: 예전에는 600분에서 잘라 600분짜리 구간에 +분 보정을
   * 하면 카드 시계(최대 660:00)와 남은 분 표시·정체 ETA가 60분까지 어긋났다.
   */
  public static final int MAX_REMAINING_MINUTES =
      600 + (int) (RideCountdown.MAX_ADJUST_MS / 60000L);

  /**
   * 남은 시간 비율로 계산한 추정 정거장 수(올림, 1..totalStops).
   * {@link RideCountdown#remainingStops}와 같은 식이며, totalStops가 0 이하면 0을 돌려준다.
   */
  public static int stopsFor(long remainingMs, long totalMs, int totalStops) {
    return RideCountdown.remainingStopsFor(remainingMs, totalMs, totalStops);
  }

  /** {@code 시간 기준 약 N정거장} (N은 0 이상으로 정리). */
  public static String approxStops(int stops) {
    return APPROX_PREFIX + Math.max(0, stops) + "정거장";
  }

  /**
   * 탑승 카드의 남은 정거장 줄.
   *
   * <ul>
   *   <li>총 정거장 수 있음 → {@code 시간 기준 약 5정거장} (남은 시간 0이면 {@code 곧 도착})</li>
   *   <li>총 정거장 수 미상(0) → {@code 남은 12분} (0이면 1분, 최대 660분 = 600분 예상 + 60분 정체 보정)</li>
   * </ul>
   */
  public static String remainingLabel(long remainingMs, long totalMs, int totalStops) {
    if (totalStops > 0) {
      int stops = stopsFor(remainingMs, totalMs, totalStops);
      if (stops <= 0) return "곧 도착";
      return approxStops(stops);
    }
    long rem = Math.max(0L, remainingMs);
    long minutes = (long) Math.ceil(rem / 60000.0);
    if (minutes < 1L) minutes = 1L;
    if (minutes > MAX_REMAINING_MINUTES) minutes = MAX_REMAINING_MINUTES;
    return "남은 " + minutes + "분";
  }

  /**
   * 미리 알림 표기(알림 본문·토스트·카드 공용).
   *
   * <ul>
   *   <li>{@code preValue <= 0} → {@code 없음}</li>
   *   <li>분 모드 → {@code 2분 전}</li>
   *   <li>정거장 모드 + 총 정거장 수 있음 → {@code 시간 기준 약 1정거장 전}</li>
   *   <li>정거장 모드 + 총 정거장 수 미상(0) → {@code 시간 기준 2분 전 (정거장 수 미상)}
   *       ({@link RideCountdown#preCondition}이 설정값을 분으로 해석한다)</li>
   * </ul>
   */
  public static String preAlertLabel(int mode, int preValue, int totalStops) {
    if (preValue <= 0) return "없음";
    if (mode == RideCountdown.MODE_MINUTES) return preValue + "분 전";
    if (totalStops > 0) return APPROX_PREFIX + preValue + "정거장 전";
    return "시간 기준 " + preValue + "분 전 (정거장 수 미상)";
  }

  /**
   * 탑승 카드의 미리 알림 한 줄.
   *   {@code 미리 알림: 시간 기준 약 1정거장 전 · 정거장 10개 구간}
   *   {@code 미리 알림: 2분 전 · 정거장 수 미상(분 단위)}
   */
  public static String cardPreLine(int mode, int preValue, int totalStops) {
    String pre = preAlertLabel(mode, preValue, totalStops);
    if (totalStops > 0) return "미리 알림: " + pre + " · 정거장 " + totalStops + "개 구간";
    if (pre.contains("정거장 수 미상")) return "미리 알림: " + pre + " · 분 단위";
    return "미리 알림: " + pre + " · 정거장 수 미상(분 단위)";
  }

  /**
   * v0.1.19 첫 화면 히어로 숫자: 남은 정거장(시간 비례 추정, {@code 3정거장}) 또는 남은 분
   * ({@code 12분}), 도착이면 {@code 곧 도착}. 헤드라인은 짧고 굵게, 자세한 "시간 기준 약" 문구는
   * {@link #remainingLabel}·{@link #cardPreLine}이 맡는다.
   */
  public static String heroHeadline(long remainingMs, long totalMs, int totalStops) {
    if (totalStops > 0) {
      int stops = stopsFor(remainingMs, totalMs, totalStops);
      return stops <= 0 ? "곧 도착" : stops + "정거장";
    }
    long rem = Math.max(0L, remainingMs);
    if (rem <= 0L) return "곧 도착";
    long minutes = (long) Math.ceil(rem / 60000.0);
    if (minutes < 1L) minutes = 1L;
    if (minutes > MAX_REMAINING_MINUTES) minutes = MAX_REMAINING_MINUTES;
    return minutes + "분";
  }

  /** v0.1.19 히어로 아래 보조 줄: {@code 약 6분 남음} (남은 시간이 없으면 빈 문자열). */
  public static String heroSubline(long remainingMs) {
    if (remainingMs <= 0L) return "";
    long minutes = Math.round(remainingMs / 60000.0);
    if (minutes < 1L) minutes = 1L;
    if (minutes > MAX_REMAINING_MINUTES) minutes = MAX_REMAINING_MINUTES;
    return "약 " + minutes + "분 남음";
  }

  /**
   * 총 정거장 수를 모르는 노선(경유 정류장이 없는 버스 등)을 시작하기 전에 보여 주는 안내.
   * 미리 알림 조건이 정거장 수가 아니라 <b>분 단위</b>로 바뀜을 알리고, 시작 전에 바꿀 수 있게 한다.
   */
  public static String unknownStopsNotice(int minutes) {
    if (minutes <= 0) {
      return "정거장 수를 알 수 없는 노선입니다 — 미리 알림이 분 단위로 바뀝니다. "
          + "지금 설정(1분 구간)에서는 미리 알림이 없습니다. 시작 전에 아래에서 분 단위로 바꿀 수 있습니다.";
    }
    int m = Math.max(1, Math.min(30, minutes));
    return "정거장 수를 알 수 없는 노선입니다 — 미리 알림이 분 단위로 바뀝니다(지금 " + m
        + "분 전). 시작 전에 아래에서 분 단위로 바꿀 수 있습니다.";
  }
}
