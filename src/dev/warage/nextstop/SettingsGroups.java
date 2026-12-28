// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.11 — 설정 탭 접이식 묶음(그룹) 규칙 (순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * v0.1.11: 세로로 길던 '연동 · 설정' 탭을 6개의 접이식 묶음으로 나누는 규칙.
 *
 * <p>묶음마다 제목·오른쪽 한 줄 요약(예: {@code 실행 중 · 8765}, {@code 소리 + 진동 · 1정거장 전},
 * {@code 다크 · 카드 40%}, {@code 자동 숨김 켬 · 1.0×}, {@code v0.1.11 · 최신})이 있고, 처음에는 모두
 * 접힌 상태({@code ""})다. 한 번에 하나만 펼쳐지며({@link #toggle}), 회전·재생성·테마 전환에도
 * {@link #normalize}로 되살린다. 펼친 묶음의 내용은 기존 설정 카드 빌더를 그대로 불러 기능 손실이 없다.
 */
public final class SettingsGroups {
  public static final String TRIGGER = "trigger";
  public static final String ALERT = "alert";
  public static final String GPS = "gps";
  public static final String DISPLAY = "display";
  public static final String DOCK = "dock";
  public static final String UPDATE = "update";

  /** 설정 탭 묶음 순서(화면에 보이는 그대로). */
  public static final String[] IDS = {TRIGGER, ALERT, GPS, DISPLAY, DOCK, UPDATE};

  /** 묶음 제목 — 왼쪽에 보여 주는 한 줄. */
  public static final String[] TITLES = {
    "단축어 트리거 · 주소/토큰",
    "하차 알림 동작",
    "GPS 직접 감지",
    "화면 · 테마 · 글래스 · 아이콘",
    "하단 독 표시 · 애니메이션",
    "업데이트 · 앱 정보 · 진단"
  };

  /** 아무 묶음도 펼치지 않은 기본 상태. */
  public static final String NONE = "";

  private SettingsGroups() {}

  public static int count() {
    return IDS.length;
  }

  public static String idAt(int index) {
    return index < 0 || index >= IDS.length ? "" : IDS[index];
  }

  public static String titleAt(int index) {
    return index < 0 || index >= TITLES.length ? "" : TITLES[index];
  }

  public static int indexOf(String id) {
    if (id == null) return -1;
    for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return i;
    return -1;
  }

  /** 모르는 값·null은 모두 "접힘"("")으로 본다. */
  public static String normalize(String id) {
    return indexOf(id) >= 0 ? id : NONE;
  }

  public static boolean isExpanded(String current, String id) {
    String cur = normalize(current);
    return !cur.isEmpty() && cur.equals(normalize(id));
  }

  /** 하나만 펼치는 토글: 같은 묶음을 다시 누르면 접고, 다른 묶음을 누르면 그것만 펼친다. */
  public static String toggle(String current, String id) {
    String target = normalize(id);
    if (target.isEmpty()) return NONE;
    return target.equals(normalize(current)) ? NONE : target;
  }

  /**
   * 트리거 묶음 요약: "실행 중 · 8765" / "시작 실패 · 8765" / "시작 중… · 8765" / "중지됨 · 8765".
   * 포트가 범위 밖이면 "?"를 보여 준다.
   */
  public static String triggerSubtitle(boolean serverWanted, boolean serverOn, boolean startFailed, int port) {
    String p = port > 0 ? String.valueOf(port) : "?";
    if (serverOn) return "실행 중 · " + p;
    if (!serverWanted) return "중지됨 · " + p;
    return (startFailed ? "시작 실패" : "시작 중…") + " · " + p;
  }

  /** 알림 묶음 요약: "소리 + 진동 · 1정거장 전" / "진동만 · 권한 없음 · 3분 전" / "무음 · 2정거장 전". */
  public static String alertSubtitle(
      boolean vibratePopupOn, boolean soundOn, boolean notificationsAllowed, String preLabel) {
    String badge = AlertMode.badge(vibratePopupOn, soundOn, notificationsAllowed);
    String pre = preLabel == null ? "" : preLabel.trim();
    return pre.isEmpty() ? badge : badge + " · " + pre;
  }

  /**
   * v0.1.20: 음성 안내 켜짐까지 붙인 알림 묶음 요약 — {@code 소리 + 진동 · 1정거장 전 · 음성 안내}.
   * 접힌 묶음 한 줄만 보고도 지금 말로 안내하는지 알 수 있게 한다(끄져 있으면 기존 요약 그대로).
   */
  public static String alertSubtitle(
      boolean vibratePopupOn, boolean soundOn, boolean notificationsAllowed, String preLabel,
      boolean voiceGuideOn) {
    String base = alertSubtitle(vibratePopupOn, soundOn, notificationsAllowed, preLabel);
    return voiceGuideOn ? base + " · 음성 안내" : base;
  }

  /** GPS 묶음 요약 — 긴 상태 문장 대신 한눈에 들어오는 짧은 말. */
  public static String gpsSubtitle(GpsSupport.Status status) {
    if (status == null) return "확인 불가";
    switch (status) {
      case OK:
        return "사용 가능";
      case LOCATION_OFF:
        return "위치 꺼짐";
      case NO_PERMISSION:
        return "권한 필요";
      default:
        return "GPS 없음";
    }
  }

  /** 화면 묶음 요약: "자동 · 카드 40%" / "다크 · 카드 0%" / "라이트 · 카드 30%". */
  public static String displaySubtitle(String themeMode, int cardPercent) {
    String m = ThemeMode.normalize(themeMode);
    String theme = ThemeMode.SYSTEM.equals(m) ? "자동" : (ThemeMode.LIGHT.equals(m) ? "라이트" : "다크");
    int pct = GlassOpacity.clamp(cardPercent);
    return theme + " · 카드 " + pct + "%";
  }

  /** 하단 독 묶음 요약: "자동 숨김 켬 · 1.0×" / "항상 표시 · 1.5×". */
  public static String dockSubtitle(boolean autoHide, int speed) {
    return (autoHide ? "자동 숨김 켬" : "항상 표시") + " · " + DockMotion.speedLabel(speed) + "×";
  }

  /**
   * 업데이트 묶음 요약: 현재가 최신이면 "v0.1.11 · 최신", 확인 전이면 "v0.1.11 · 확인 전",
   * 새 버전이 있으면 "v0.1.11 · 새 버전 v0.1.12".
   * v0.1.14: 저장된 최신 버전이 현재보다 오래됐으면(예: 옆에서 더 새 APK를 설치한 직후) "새 버전"이라고
   * 적지 않고 "최신"으로 본다 — 예전에는 문자열이 다르기만 하면 새 버전으로 보여 "새 버전 v0.1.10"처럼
   * 거꾸로 안내했다.
   */
  public static String updateSubtitle(String currentVersion, String latestVersion) {
    String cur = cleanVersion(currentVersion);
    if (cur.isEmpty()) return "버전 정보 없음";
    String latest = cleanVersion(latestVersion);
    if (latest.isEmpty()) return "v" + cur + " · 확인 전";
    if (AppUpdater.isNewer(cur, latest)) return "v" + cur + " · 새 버전 v" + latest;
    return "v" + cur + " · 최신";
  }

  /**
   * 마지막 백업 요약("최근 백업 12/26" — 저장 스탬프가 없거나 깨졌으면 "최근 백업 없음").
   * 진단·요약용으로 남겨 둔다(설정 묶음에는 백업 카드가 버스 탭에 있음).
   */
  public static String backupSubtitle(String rawStamp) {
    return backupSubtitle(rawStamp, ZoneId.systemDefault());
  }

  /** 테스트용 — 시간대를 지정해 "최근 백업 M/d"를 만든다. */
  public static String backupSubtitle(String rawStamp, ZoneId zone) {
    BackupStamp.Stamp stamp = BackupStamp.decode(rawStamp);
    if (stamp == null) return "최근 백업 없음";
    LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(stamp.atMs),
        zone == null ? ZoneId.systemDefault() : zone);
    return "최근 백업 " + t.getMonthValue() + "/" + t.getDayOfMonth();
  }

  private static String cleanVersion(String raw) {
    String v = raw == null ? "" : raw.trim();
    if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1).trim();
    return v;
  }
}
