// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.2 — 도착 알림이 실제로 어떻게 울리는지 한 줄 요약(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.2: 설정 세 가지(진동 + 알림 팝업 · 알림 소리 · 알림 권한)가 합쳐져 <b>지금 도착 알림이 실제로
 * 어떻게 울리는지</b>를 한 줄로 보여 준다.
 *
 * <p>{@link AlightRunner#fire}의 실제 동작을 그대로 따르기 때문에, 설정 화면을 이리저리 뒤지지 않아도
 * 탑승 중 카드와 하차 알림 설정 카드에서 "지금 소리가 나는지 · 진동만인지 · 아예 무음인지"를 한눈에
 * 알 수 있다. 특히 "진동 + 알림 팝업"을 꺼 두면 상단 알림과 소리도 함께 꺼지고 앱 안내만 남는다는 점,
 * Android 13+에서 알림 권한이 없으면 진동만 울린다는 점을 그대로 드러낸다.
 */
public final class AlertMode {
  private AlertMode() {}

  /**
   * 도착 알림 상태 한 줄(카드 캡션용).
   *
   * @param vibratePopupOn "진동 + 알림 팝업" 설정
   * @param soundOn "알림 소리" 설정
   * @param notificationsAllowed POST_NOTIFICATIONS 허용 여부(Android 13 미만은 항상 true)
   */
  public static String line(boolean vibratePopupOn, boolean soundOn, boolean notificationsAllowed) {
    if (!vibratePopupOn) {
      return "도착 알림: 무음 · 무진동 — 앱 안내만 표시 (진동 + 알림 팝업 꺼짐)";
    }
    if (!notificationsAllowed) {
      return "도착 알림: 진동만 — 알림 권한이 없어 상단 알림·소리가 안 울립니다";
    }
    if (soundOn) {
      return "도착 알림: 소리 + 진동 + 상단 알림";
    }
    return "도착 알림: 진동 + 상단 알림 (소리 꺼짐)";
  }

  /** 짧은 배지용 이름: "소리 + 진동" / "진동만" / "무음". */
  public static String badge(boolean vibratePopupOn, boolean soundOn, boolean notificationsAllowed) {
    if (!vibratePopupOn) return "무음";
    if (!notificationsAllowed) return "진동만 · 권한 없음";
    return soundOn ? "소리 + 진동" : "진동만";
  }
}
