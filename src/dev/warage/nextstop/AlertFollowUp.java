// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.21 — 미확인 하차 알림 한 번 더 진동 규칙 (순수 Java, Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.21 — 이슈 #1 3차 검수 제안 {@code 미확인 시 한 번 더 진동} 규칙.
 *
 * <p>하차 알림을 놓친 사용자에게 짧은 시간 뒤 <b>진동만 한 번 더</b> 울려 준다. 기본값은 꺼짐이고,
 * 지정한 시간(10 · 20 · 30초) 뒤 1회만 울린다. 확인({@code [확인]} 버튼·앱 열기)·취소·다음 구간
 * 시작·도착 완료 때 예약이 폐기되고, 영상 정지·소리·음성은 반복하지 않는다.
 *
 * <p>진동 설정 또는 "진동 + 알림 팝업"이 꺼져 있으면 예약하지 않는다. 알림 권한이 없으면
 * 알림창에는 보이지 않고 진동만 울린다는 사실을 설정 화면 상태 줄에 정직하게 적는다.
 */
public final class AlertFollowUp {
  private AlertFollowUp() {}

  /** 기본값: 꺼짐. */
  public static final boolean DEFAULT_ENABLED = false;
  /** 기본 지연(초). */
  public static final int DEFAULT_DELAY_SEC = 20;
  /** 설정 화면이 제공하는 지연 선택지(초). */
  public static final int[] DELAY_OPTIONS = {10, 20, 30};
  /** 지연 상한·하한(초). */
  public static final int MIN_DELAY_SEC = 5;
  public static final int MAX_DELAY_SEC = 60;

  /** 저장된 지연 값을 10 · 20 · 30초 중 하나로 정규화한다(모르는 값은 20초). */
  public static int parseDelay(Object raw) {
    int v = AlightSettings.intPref(raw, DEFAULT_DELAY_SEC);
    for (int opt : DELAY_OPTIONS) {
      if (opt == v) return opt;
    }
    return DEFAULT_DELAY_SEC;
  }

  /** 지연(초) → 예약 ms. 범위 밖은 5~60초로 클램프하고, 넘침은 없다. */
  public static long delayMs(int sec) {
    int s = Math.max(MIN_DELAY_SEC, Math.min(MAX_DELAY_SEC, sec));
    return s * 1000L;
  }

  /** 예약할지: 설정이 켜져 있고 "진동 + 알림 팝업"도 켜져 있어야 한다. */
  public static boolean shouldSchedule(boolean enabled, boolean vibrateOn) {
    return enabled && vibrateOn;
  }

  /** 예약이 아직 살아 있는지 — 예약 번호가 바뀌었거나 폐기됐으면 false. */
  public static boolean stillPending(boolean pending, long scheduledToken, long activeToken) {
    return pending && scheduledToken == activeToken;
  }

  /** 지연 선택지 이름: "10초 · 20초 · 30초". */
  public static String delayLabel(int sec) {
    return sec + "초";
  }

  /** 지연 칩 라벨: "10초", "20초", "30초". */
  public static String optionLabel(int index) {
    if (index < 0 || index >= DELAY_OPTIONS.length) return "";
    return delayLabel(DELAY_OPTIONS[index]);
  }

  /** 한 번 더 울리는 알림 제목. */
  public static String nudgeTitle(String label) {
    String l = label == null ? "" : label.trim();
    return l.isEmpty() ? "아직 확인하지 않았습니다" : "아직 확인하지 않았습니다 · " + l;
  }

  /** 한 번 더 울리는 알림 본문. */
  public static String nudgeBody(String label) {
    String l = label == null ? "" : label.trim();
    return l.isEmpty()
        ? "하차 알림을 확인하지 않아 한 번 더 진동합니다"
        : "하차 알림을 확인하지 않아 한 번 더 진동합니다 — " + l;
  }

  /**
   * 설정 화면 상태 줄. 꺼짐·진동 꺼짐·알림 권한 없음·정상 4가지를 실제 동작과 같은 말로 적는다.
   */
  public static String statusLine(
      boolean enabled, boolean vibrateOn, boolean notificationsAllowed, int delaySec) {
    int d = parseDelay(delaySec);
    if (!enabled) return "미확인 시 한 번 더 진동: 꺼짐";
    if (!vibrateOn) return "미확인 시 한 번 더 진동: 진동 + 알림 팝업이 꺼져 있어 울리지 않습니다";
    if (!notificationsAllowed) {
      return "미확인 시 " + d + "초 뒤 한 번 더 진동 · 알림 권한 없음 — 진동만 울립니다";
    }
    return "미확인 시 " + d + "초 뒤 한 번 더 진동 · 확인·취소·다음 출발 전까지 1회";
  }
}
