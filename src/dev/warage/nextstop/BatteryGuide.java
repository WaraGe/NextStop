// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.14 — 배터리 최적화/백그라운드 제한 점검 안내 규칙(새 권한 없음) · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

/**
 * v0.1.14: ColorOS·Android가 백그라운드 앱의 타이머를 늦추지 않도록, 기존 권한만으로 확인할 수 있는
 * 상태(배터리 최적화 예외 {@code PowerManager.isIgnoringBatteryOptimizations} · 절전 모드
 * {@code isPowerSaveMode} · 백그라운드 제한 {@code ActivityManager.isBackgroundRestricted})를
 * 정확히 문구로 바꾼다.
 *
 * <p>안내 화면은 <b>목록 화면</b>({@link #ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS})만 연다.
 * 앱을 목록에 바로 넣는 시스템 대화상자는 별도 권한이 있어야 해서 쓰지 않는다 — 매니페스트 권한 8개
 * 유지. 목록 화면을 열 수 없는 ROM에서는 앱 정보 화면({@link #ACTION_APPLICATION_DETAILS_SETTINGS})으로
 * 대신하고, 그것도 안 되면 호출자가 토스트로 안내한다.
 *
 * <p>Android 의존이 없어 JVM 테스트가 상태 조합별 문구를 그대로 검증한다.
 */
public final class BatteryGuide {
  private BatteryGuide() {}

  /** 안전한 기본 안내 화면: 설정 › 배터리 최적화 목록(권한 불필요). */
  public static final String ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS =
      "android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS";
  /** 대체 안내 화면: 이 앱의 앱 정보(권한 불필요, 거기서 배터리 설정으로 들어간다). */
  public static final String ACTION_APPLICATION_DETAILS_SETTINGS =
      "android.settings.APPLICATION_DETAILS_SETTINGS";
  /**
   * 앱을 목록에 바로 넣는 시스템 대화상자는 별도 권한이 필요해 쓰지 않는다 — 새 권한을 추가하지
   * 않는다는 규칙에 어긋난다.
   */

  /** 상태 한 줄: "허용됨" / "제한 대상" / "확인 불가". */
  public static String statusLabel(Boolean ignoring) {
    if (ignoring == null) return "확인 불가";
    return ignoring.booleanValue() ? "허용됨" : "제한 대상";
  }

  /** 손볼 것이 있는지: 최적화 대상이거나, 상태를 모르거나, 절전·백그라운드 제한이 켜져 있음. */
  public static boolean needsAttention(Boolean ignoring, boolean powerSave, boolean backgroundRestricted) {
    if (ignoring == null) return true;
    return !ignoring.booleanValue() || powerSave || backgroundRestricted;
  }

  /** 카드 머리 배지: "허용됨" / "제한될 수 있음" / "허용 · 절전 켜짐" / "허용 · 제한 켜짐" / "확인 불가". */
  public static String badge(Boolean ignoring, boolean powerSave, boolean backgroundRestricted) {
    if (ignoring == null) return "확인 불가";
    if (!ignoring.booleanValue()) return "제한될 수 있음";
    if (powerSave) return "허용 · 절전 켜짐";
    if (backgroundRestricted) return "허용 · 제한 켜짐";
    return "허용됨";
  }

  /** 콜아웃 제목. */
  public static String calloutTitle(Boolean ignoring, boolean powerSave, boolean backgroundRestricted) {
    return needsAttention(ignoring, powerSave, backgroundRestricted)
        ? "백그라운드에서 하차 알림이 늦춰질 수 있습니다"
        : "하차 알림 타이머가 백그라운드에서도 유지됩니다";
  }

  /** 콜아웃 본문 — 지금 상태와 다음 행동을 실제 값에서 만든다. */
  public static String advice(Boolean ignoring, boolean powerSave, boolean backgroundRestricted) {
    if (ignoring == null) {
      return "이 기기에서는 배터리 최적화 상태를 읽을 수 없습니다. 설정 › 앱 › NextStop › 배터리에서 "
          + "'제한 없음'(또는 '허용')을 직접 확인해 주세요.";
    }
    if (!ignoring.booleanValue()) {
      return "NextStop이 지금 배터리 최적화 대상입니다. ColorOS·Android가 백그라운드 앱의 타이머를 늦추면 "
          + "하차 알림이 늦거나 울리지 않을 수 있습니다. [배터리 최적화 설정 열기]에서 NextStop을 "
          + "'허용' 또는 '제한 없음'으로 바꿔 주세요.";
    }
    if (powerSave || backgroundRestricted) {
      String extra = powerSave && backgroundRestricted
          ? "절전 모드와 백그라운드 제한이 켜져 있습니다"
          : (powerSave ? "절전 모드가 켜져 있습니다" : "백그라운드 제한이 켜져 있습니다");
      return "배터리 최적화 예외는 허용되어 있지만 " + extra + ". 이 상태에서는 타이머가 늦춰질 수 있으니 "
          + "출발 전에 NextStop을 한 번 열어 두거나, 설정에서 절전·백그라운드 제한을 해제해 주세요.";
    }
    return "NextStop이 배터리 최적화 예외로 허용되어 있습니다. 하차 알림 타이머가 백그라운드에서도 "
        + "늦어지지 않도록 유지됩니다. 그래도 최근 앱 목록에서 앱을 지우면 예약 타이머가 사라질 수 있으니 "
        + "출발 직전에 NextStop을 한 번 열어 두세요.";
  }

  /** 앱에 적어 둘 행동 안내(설정 경로) — ColorOS와 일반 Android를 함께. */
  public static String pathHint() {
    return "ColorOS: 설정 › 앱 › NextStop › 배터리 › '제한 없음' (함께 '자동 실행 허용'을 켜면 더 확실) · "
        + "일반 Android: 설정 › 앱 › NextStop › 배터리 › '제한 없음'";
  }
}
