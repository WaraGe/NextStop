// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 설정 키·기본값·정규화 규칙(순수 Java).
package dev.warage.nextstop;

import java.util.Locale;

/** SharedPreferences("settings")에 저장하는 값들의 키, 기본값, 정규화. */
public final class AlightSettings {
  private AlightSettings() {}

  public static final String PREFS = "settings";

  public static final String KEY_MEDIA_PAUSE = "media_pause";
  public static final String KEY_VIBRATE_POPUP = "vibrate_popup";
  /** v0.0.3: 하차 알림 소리(켜면 알림 채널 소리, 끄면 진동·팝업만). */
  public static final String KEY_ALERT_SOUND = "alert_sound";
  /** v0.0.4: 도착 알림 진동 패턴 id({@link VibrationChoice}). */
  public static final String KEY_VIBRATE_PATTERN = "vibrate_pattern";
  public static final String KEY_PRE_MODE = "pre_mode"; // 0 = 정거장 전, 1 = 분 전
  public static final String KEY_PRE_VALUE = "pre_value";
  public static final String KEY_GPS = "gps_enabled";
  public static final String KEY_PORT = "server_port";
  public static final String KEY_TOKEN = "server_token";
  public static final String KEY_SERVER_WANTED = "server_wanted";
  public static final String KEY_API_KEY = "api_key";

  public static final int DEFAULT_PORT = 8765;
  public static final int MIN_PORT = 1024;
  public static final int MAX_PORT = 65535;

  public static final boolean DEFAULT_MEDIA_PAUSE = true;
  public static final boolean DEFAULT_VIBRATE_POPUP = true;
  public static final boolean DEFAULT_ALERT_SOUND = true;
  public static final String DEFAULT_VIBRATE_PATTERN = VibrationChoice.DEFAULT_ID;
  public static final int DEFAULT_PRE_MODE = RideCountdown.MODE_STOPS;
  public static final int DEFAULT_PRE_VALUE = 1;
  public static final boolean DEFAULT_GPS = false;

  /** "1"/"true"/"on" → true. null/빈 값이면 기본값. */
  public static boolean parseBool(String raw, boolean fallback) {
    if (raw == null) return fallback;
    String s = raw.trim().toLowerCase(Locale.ROOT);
    if (s.isEmpty()) return fallback;
    if (s.equals("1") || s.equals("true") || s.equals("on") || s.equals("yes")) return true;
    if (s.equals("0") || s.equals("false") || s.equals("off") || s.equals("no")) return false;
    return fallback;
  }

  public static String storeBool(boolean v) {
    return v ? "1" : "0";
  }

  /**
   * 포트 문자열을 정규화한다. 범위 밖이거나 숫자가 아니면 null.
   * v0.0.5: 0~9 ASCII 숫자만 받는다. 예전에는 Integer.parseInt가 받아 주던 "+8765"와 전각·아랍어
   * 숫자("８７６５")까지 포트로 통과했다.
   */
  public static Integer parsePort(String raw) {
    if (raw == null) return null;
    String s = raw.trim();
    if (s.isEmpty() || s.length() > 5) return null;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return null;
    }
    try {
      int p = Integer.parseInt(s);
      if (p < MIN_PORT || p > MAX_PORT) return null;
      return p;
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /** 저장된 포트가 없거나 잘못됐으면 기본 포트. */
  public static int portOrDefault(String raw) {
    Integer p = parsePort(raw);
    return p == null ? DEFAULT_PORT : p;
  }

  public static int normalizePreMode(int mode) {
    return mode == RideCountdown.MODE_MINUTES ? RideCountdown.MODE_MINUTES : RideCountdown.MODE_STOPS;
  }

  /** 미리 알림 값 정규화: 정거장 모드는 1~2, 분 모드는 1~30. */
  public static int normalizePreValue(int mode, int value) {
    if (mode == RideCountdown.MODE_MINUTES) return Math.max(1, Math.min(30, value));
    return Math.max(1, Math.min(2, value));
  }

  public static String preLabel(int mode, int value) {
    if (mode == RideCountdown.MODE_MINUTES) return value + "분 전";
    return value + "정거장 전";
  }

  /**
   * v0.0.4: 버스 노선의 미리 알림 계획 {mode, value}.
   *
   * <p>노선 데이터에 중간 정류장이 없거나(stops 0) 승차·하차 두 정류장만 적혀 1개로 세어지는
   * 구간(예: 노포→석계·양산→해운대 시외버스)은 "1정거장 전"이 출발 직후 첫 틱에 바로 울려
   * 버린다. 정거장 수를 모를 때처럼 분 단위 미리 알림으로 대신한다(최소 2분).
   */
  public static int[] preAlertPlan(int stops, int mode, int value) {
    int m = normalizePreMode(mode);
    int v = normalizePreValue(m, value);
    if (m == RideCountdown.MODE_STOPS && stops <= 1) {
      return new int[] {RideCountdown.MODE_MINUTES, Math.max(2, Math.min(30, v == 1 ? 2 : v))};
    }
    return new int[] {m, v};
  }

  /** API 키를 화면에 보여 줄 때 끝 4자리만 남긴다. 비었으면 빈 문자열. */
  public static String maskKey(String key) {
    if (key == null || key.trim().isEmpty()) return "";
    String k = key.trim();
    if (k.length() <= 4) return "****";
    return "****" + k.substring(k.length() - 4);
  }

  public static boolean keySet(String key) {
    return key != null && !key.trim().isEmpty();
  }

  // ---- v0.0.3: 알림 소리 채널 ----
  /** Android 알림 채널 ID(소리 있음/조용함). 채널 설정은 사용자가 OS 설정에서도 바꿀 수 있다. */
  public static final String CHANNEL_ALERTS = "nextstop_alerts";
  public static final String CHANNEL_ALERTS_QUIET = "nextstop_alerts_quiet";

  /** 알림 소리 설정에 따라 게시할 채널 ID. 꺼져 있으면 무음 채널(진동·팝업은 유지)을 고른다. */
  public static String alertChannel(boolean sound) {
    return sound ? CHANNEL_ALERTS : CHANNEL_ALERTS_QUIET;
  }

  /** v0.0.4: 저장된 진동 패턴 id를 정규화한다(모르는 값 → 기본). */
  public static String vibratePatternOrDefault(String raw) {
    return VibrationChoice.normalize(raw);
  }

  /** 32자리 16진 토큰(영문 소문자+숫자)인지. */
  public static boolean isTokenFormat(String token) {
    if (token == null || token.length() != 32) return false;
    for (int i = 0; i < token.length(); i++) {
      char c = token.charAt(i);
      boolean ok = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f');
      if (!ok) return false;
    }
    return true;
  }
}
