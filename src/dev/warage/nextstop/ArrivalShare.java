// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.15 — 도착 예정 시각 공유용 한 줄 복사 문구 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.util.TimeZone;

/**
 * v0.1.15: 탑승 중 카드의 [도착 시각 복사]가 클립보드에 넣는 한 줄 공유 문구.
 *
 * <p>카카오지하철·지하철종결자의 "도착시간 공유"처럼 약속 장소에서 기다리는 사람에게 도착 예정
 * 시각을 메신저로 보낼 수 있게, 앱 SDK 없이 클립보드 복사로만 제공한다(새 권한·새 다이얼로그 없음).
 *
 * <ul>
 *   <li>진행 중: {@code NextStop · 서면 → 노포 · 도착 예정 19:42 · 약 19분 남음}
 *   <li>일시정지 중: {@code NextStop · 서면 → 노포 · 일시정지 중} (시각이 흐르지 않으므로 예정 시각은 적지 않는다)
 * </ul>
 *
 * <p>구간 이름은 하차 기록과 같은 규칙({@link RideBook#sanitizeHistoryText})으로 한 줄·60자 상한으로
 * 다듬는다. Android 의존이 없어 JVM 테스트가 문구·경계를 그대로 검증한다.
 */
public final class ArrivalShare {
  private ArrivalShare() {}

  /** 공유 문구 앞에 붙는 앱 이름. */
  public static final String APP = "NextStop";

  /** 진행 중 도착 예정 시각 공유 한 줄. */
  public static String message(String tripLabel, long nowMs, long remainingMs, TimeZone tz) {
    return APP + " · " + label(tripLabel) + " · "
        + ClockText.arrivalLabel(nowMs, remainingMs, tz) + " · " + remainingText(remainingMs);
  }

  /** 일시정지 중 공유 한 줄(남은 시간이 흐르지 않으므로 예정 시각 없이). */
  public static String pausedMessage(String tripLabel) {
    return APP + " · " + label(tripLabel) + " · 일시정지 중";
  }

  /** 남은 시간 문구: {@code 곧 도착} / {@code 약 19분 남음}(최소 1분). */
  public static String remainingText(long remainingMs) {
    if (remainingMs <= 0L) return "곧 도착";
    long minutes = Math.round(remainingMs / 60000.0);
    if (minutes < 1L) minutes = 1L;
    return "약 " + minutes + "분 남음";
  }

  /** 구간 이름을 한 줄로 다듬는다(빈 값은 "하차 지점", 60 코드 포인트 상한). */
  public static String label(String tripLabel) {
    String s = RideBook.sanitizeHistoryText(tripLabel, RideBook.MAX_HISTORY_LABEL);
    return s.isEmpty() ? "하차 지점" : s;
  }

  /** 복사 성공 토스트. */
  public static String copiedToast() {
    return "도착 시각을 복사했습니다 — 메신저에 붙여넣어 공유하세요";
  }

  /** 복사 실패 토스트. */
  public static String failedToast() {
    return "도착 시각을 복사하지 못했습니다";
  }
}
