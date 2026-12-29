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
  /** v0.1.18: 하차 알림 음성 안내(기본 꺼짐 · 기기의 TTS 엔진 사용 · 새 권한 없음). */
  public static final String KEY_VOICE_GUIDE = "voice_guide";
  /** v0.1.20: 음성 안내를 이어폰·블루투스 연결 시에만 말할지(기본 꺼짐 · 새 권한 없음). */
  public static final String KEY_VOICE_EARPHONE_ONLY = "voice_earphone_only";
  /** v0.1.21: 음성 안내 속도("0.8" · "1.0" · "1.3" · 기본 1.0). */
  public static final String KEY_VOICE_SPEED = "voice_speed";
  /** v0.1.21: 음성 안내 짧게 읽기(구간 이름을 빼고 목적지·시점만 · 기본 꺼짐). */
  public static final String KEY_VOICE_BRIEF = "voice_brief";
  /** v0.1.21: 알림 종류별 음성 안내(기본 모두 켜짐). */
  public static final String KEY_VOICE_PRE = "voice_pre";
  public static final String KEY_VOICE_TRANSFER = "voice_transfer";
  public static final String KEY_VOICE_ALIGHT = "voice_alight";
  /** v0.1.21: 미확인 하차 알림 한 번 더 진동(기본 꺼짐 · 지연 10/20/30초). */
  public static final String KEY_FOLLOW_UP = "follow_up_nudge";
  public static final String KEY_FOLLOW_UP_DELAY = "follow_up_delay_sec";
  /** v0.1.21: [다시 타기] 알림 액션이 다시 시작할 마지막 탑승 구간. */
  public static final String KEY_LAST_TRIP_LABEL = "last_trip_label";
  public static final String KEY_LAST_TRIP_MINUTES = "last_trip_minutes";
  public static final String KEY_LAST_TRIP_STOPS = "last_trip_stops";
  public static final String KEY_LAST_TRIP_PRE_MODE = "last_trip_pre_mode";
  public static final String KEY_LAST_TRIP_PRE_VALUE = "last_trip_pre_value";
  /** v0.1.22: [다시 타기] 지연 보정 프리셋 — 마지막 탑승의 ±분 보정값과 그 구간(같은 구간일 때만 이어 쓴다). */
  public static final String KEY_LAST_TRIP_ADJUST = "last_trip_adjust_min";
  public static final String KEY_LAST_TRIP_LINE = "last_trip_line_id";
  public static final String KEY_LAST_TRIP_FROM = "last_trip_from";
  public static final String KEY_LAST_TRIP_TO = "last_trip_to";
  /** v0.1.22: 즐겨찾기 두 구간을 연결한 환승 이어 타기 저장값({@link TransferLink#encode}). */
  public static final String KEY_TRANSFER_LINK = "transfer_link";
  /** v0.1.23: 환승 대기 중인 다음 구간과 대기 시작 시각 — Activity·서비스 재시작 뒤 복원한다({@link TransferLink#encodeWait}). */
  public static final String KEY_TRANSFER_WAIT = "transfer_wait";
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
  public static final boolean DEFAULT_VOICE_GUIDE = false;
  public static final boolean DEFAULT_VOICE_EARPHONE_ONLY = false;
  public static final String DEFAULT_VOICE_SPEED = "1.0";
  public static final boolean DEFAULT_VOICE_BRIEF = false;
  public static final boolean DEFAULT_VOICE_PRE = true;
  public static final boolean DEFAULT_VOICE_TRANSFER = true;
  public static final boolean DEFAULT_VOICE_ALIGHT = true;
  public static final boolean DEFAULT_FOLLOW_UP = AlertFollowUp.DEFAULT_ENABLED;
  public static final int DEFAULT_FOLLOW_UP_DELAY = AlertFollowUp.DEFAULT_DELAY_SEC;
  public static final String DEFAULT_VIBRATE_PATTERN = VibrationChoice.DEFAULT_ID;
  public static final int DEFAULT_PRE_MODE = RideCountdown.MODE_STOPS;
  public static final int DEFAULT_PRE_VALUE = 1;
  public static final boolean DEFAULT_GPS = false;

  /**
   * v0.1.1: SharedPreferences.getAll()로 읽은 값을 문자열로 안전하게 해석한다.
   * null이면 null, 다른 타입(숫자·불리언)이면 String.valueOf로 넘긴다 —
   * typed getString은 저장 타입이 어긋나면 ClassCastException을 던진다.
   */
  public static String prefText(Object raw) {
    return raw == null ? null : String.valueOf(raw);
  }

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

  /**
   * v0.1.1: SharedPreferences.getAll()로 읽은 값을 정수로 안전하게 해석한다.
   *
   * <p>Android의 {@code getInt(key, default)}는 저장된 값이 다른 타입(문자열·불리언)이면
   * ClassCastException으로 앱을 죽인다. {@code getAll()} 맵의 값을 이 함수로 풀면 타입이 어긋난
   * 값도 기본값으로 조용히 넘어간다. 앞뒤 공백은 허용하되 부호 "+"·전각 숫자·소수·공백 섞인
   * 숫자는 거절한다.
   */
  public static int intPref(Object raw, int fallback) {
    if (raw == null) return fallback;
    String s = String.valueOf(raw).trim();
    if (s.isEmpty() || s.length() > 9) return fallback;
    int start = s.charAt(0) == '-' ? 1 : 0;
    if (start == s.length()) return fallback;
    for (int i = start; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return fallback;
    }
    try {
      return Integer.parseInt(s);
    } catch (NumberFormatException e) {
      return fallback;
    }
  }

  public static int normalizePreMode(int mode) {
    return mode == RideCountdown.MODE_MINUTES ? RideCountdown.MODE_MINUTES : RideCountdown.MODE_STOPS;
  }

  /**
   * v0.1.9: "N분 전" 입력칸의 글자를 미리 알림 분(1~30)으로 읽는다. 빈 칸·0·31 이상·음수·전각/아랍어 숫자·
   * 자릿수 초과·17~18자리처럼 범위 밖이거나 숫자가 아닌 값은 모두 null이다.
   *
   * <p>예전에는 [분 저장]이 0을 조용히 1분으로, 31 이상을 조용히 30분으로 바꿔 저장하고 빈 칸은 이전 값을
   * 다시 저장하면서 "1~30 사이" 안내 없이 성공 토스트를 띄웠다. 이제 null이면 같은 안내를 하고 저장하지 않는다.
   */
  public static Integer parsePreMinutes(String raw) {
    if (raw == null) return null;
    String t = raw.trim();
    if (t.isEmpty() || t.length() > 9) return null;
    for (int i = 0; i < t.length(); i++) {
      char c = t.charAt(i);
      if (c < '0' || c > '9') return null;
    }
    try {
      int v = Integer.parseInt(t);
      if (v < 1 || v > 30) return null;
      return Integer.valueOf(v);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /** 미리 알림 값 정규화: 정거장 모드는 1~2, 분 모드는 1~30. */
  public static int normalizePreValue(int mode, int value) {
    if (mode == RideCountdown.MODE_MINUTES) return Math.max(1, Math.min(30, value));
    return Math.max(1, Math.min(2, value));
  }

  /**
   * v0.1.2: 서비스가 Intent로 받는 계획값(미리 알림 없음 = 0 허용)을 정리한다.
   * 설정값(1~30 / 1~2)과 달리 {@link #preAlertPlan(int, int, int, int)}의 결과는 1분 구간에서
   * 0(미리 알림 없음)을 돌려주므로 서비스 입구에서 0을 1로 되돌리지 않는다.
   */
  public static int normalizePlanValue(int mode, int value) {
    if (mode == RideCountdown.MODE_MINUTES) return Math.max(0, Math.min(30, value));
    return Math.max(1, Math.min(2, value));
  }

  public static String preLabel(int mode, int value) {
    // v0.1.2: 0 = 미리 알림 없음(1분짜리 짧은 구간은 출발 직후에 울리므로 아예 끈다).
    if (value <= 0) return "없음";
    if (mode == RideCountdown.MODE_MINUTES) return value + "분 전";
    return value + "정거장 전";
  }

  /**
   * v0.0.4: 버스 노선의 미리 알림 계획 {mode, value}.
   *
   * <p>노선 데이터에 중간 정류장이 없거나(stops 0) 승차·하차 두 정류장만 적혀 1개로 세어지는
   * 구간(예: 노포→석계·양산→해운대 시외버스)은 "1정거장 전"이 출발 직후 첫 틱에 바로 울려
   * 버린다. 정거장 수를 모를 때처럼 분 단위 미리 알림으로 대신한다(최소 2분).
   *
   * <p>v0.1.1: 구간 길이(예상 분)까지 보는 {@link #preAlertPlan(int, int, int, int)}에 위임한다.
   */
  public static int[] preAlertPlan(int stops, int mode, int value) {
    return preAlertPlan(stops, 0, mode, value);
  }

  /**
   * v0.1.1: 구간 길이(정거장 수 {@code stops}, 예상 {@code minutes})까지 보고 미리 알림 계획을 정한다.
   *
   * <ul>
   *   <li>정거장 모드에서 stops ≤ 1 → 분 모드(최소 2분)로 대체(기존 규칙).
   *   <li>정거장 모드에서 미리 알림 값 ≥ stops → {@code stops - 1}로 낮춤. 예전에는 2정거장 구간에
   *       "2정거장 전"을 고르면 출발 0.5초 뒤 첫 틱에 바로 울렸다.
   *   <li>분 모드에서 미리 알림 값 ≥ 예상 분 → 최대 {@code minutes - 1}로 낮춤. 예전에는
   *       2분짜리 1정거장 구간이 "2분 전"으로 바뀌어 출발하자마자 울렸다.
   *   <li>v0.1.2: 예상 1분 구간은 0(미리 알림 없음)을 돌려준다. 1분 전은 출발 0.5초 첫 틱에 바로
   *       울리기 때문에, 하차 알림만 1분 뒤에 울린다({"없음"}).
   *   <li>{@code minutes ≤ 0}이면(길이를 모르면) 위 분 모드 낮춤은 하지 않는다(하위 호환).
   * </ul>
   */
  public static int[] preAlertPlan(int stops, int minutes, int mode, int value) {
    int m = normalizePreMode(mode);
    int v = normalizePreValue(m, value);
    if (m == RideCountdown.MODE_STOPS) {
      if (stops <= 1) {
        m = RideCountdown.MODE_MINUTES;
        v = Math.max(2, Math.min(30, v == 1 ? 2 : v));
      } else if (v >= stops) {
        v = stops - 1;
      }
    }
    if (m == RideCountdown.MODE_MINUTES && minutes > 0 && v >= minutes) {
      v = minutes - 1; // 1분 구간이면 0 — 출발 직후에 울리는 미리 알림은 끈다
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
