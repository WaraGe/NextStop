// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.11 — 개인정보를 가린 진단 로그 한 장(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.regex.Pattern;

/**
 * v0.1.11: 앱 정보 · 진단 카드의 [진단 로그 내보내기]가 만드는 한 장짜리 진단 요약.
 *
 * <p>앱 버전·버전 코드·Android SDK·기기 모델·선언/허용 권한 수·노선/즐겨찾기/최근/별칭 수·마지막
 * 하차 알림 상태·트리거 서버 상태·알림 설정·하단 독 설정을 적는다. <b>토큰·URL·헤더·파일 경로는
 * 절대 적지 않으며</b>, 어떤 값에 섞여 들어와도 {@link #redactSensitive(String)}가 가린다. 값은
 * 한 줄로 접고(제어 문자·줄 구분자 → 공백) {@link #MAX_FIELD_CHARS}자로 자른다.
 */
public final class DiagnosticLog {
  private DiagnosticLog() {}

  /** 보고서 한 줄에 적는 값의 최대 글자 수(넘으면 …로 자름). */
  public static final int MAX_FIELD_CHARS = 80;

  /** 진단에 쓰는 앱 상태 스냅샷. 기본값은 "알 수 없음"을 뜻한다. */
  public static final class Report {
    public String appVersion = "";
    public long versionCode = -1L;
    public String time = "";
    public int sdkInt = -1;
    public String device = "";
    public int permissionsDeclared = -1;
    public int permissionsGranted = -1;
    public String theme = "";
    public int routes = -1;
    public int pinned = -1;
    public int recent = -1;
    public int aliases = -1;
    public boolean backupRecorded;
    public int backupSchema = BackupCodec.SCHEMA_VERSION;
    public boolean serverWanted;
    public boolean serverOn;
    public boolean serverFailed;
    public int port = -1;
    public String tokenState = "";
    public String alert = "";
    public String preLabel = "";
    public String lastAlight = "";
    public boolean tripActive;
    public boolean tripPaused;
    public boolean dockAutoHide = true;
    public int dockSpeed = DockMotion.DEFAULT_SPEED;
    public String updateState = "";
  }

  public static String build(Report r) {
    Report x = r == null ? new Report() : r;
    StringBuilder sb = new StringBuilder(512);
    sb.append("NextStop diagnostic report\n");
    sb.append("time: ").append(text(x.time)).append('\n');
    sb.append("app: ").append(appLine(x)).append('\n');
    sb.append("android sdk: ").append(x.sdkInt >= 0 ? String.valueOf(x.sdkInt) : "unknown").append('\n');
    sb.append("device: ").append(text(x.device)).append('\n');
    sb.append("theme: ").append(text(x.theme)).append('\n');
    sb.append("permissions: ").append(countOrUnknown(x.permissionsDeclared))
        .append(" declared · ")
        .append(countOrUnknown(x.permissionsGranted))
        .append(" granted\n");
    sb.append("routes: ").append(countOrUnknown(x.routes))
        .append(" (favorites ").append(countOrUnknown(x.pinned))
        .append(" · recent ").append(countOrUnknown(x.recent))
        .append(" · aliases ").append(countOrUnknown(x.aliases))
        .append(")\n");
    sb.append("backup: ").append(x.backupRecorded ? "last backup recorded" : "no backup recorded")
        .append(" · schema ").append(x.backupSchema > 0 ? String.valueOf(x.backupSchema) : "unknown")
        .append('\n');
    sb.append("trigger server: ").append(serverState(x.serverWanted, x.serverOn, x.serverFailed))
        .append(" · port ").append(x.port > 0 ? String.valueOf(x.port) : "unknown")
        .append(" · token ").append(text(x.tokenState))
        .append('\n');
    sb.append("alert: ").append(text(x.alert))
        .append(" · pre ").append(text(x.preLabel))
        .append('\n');
    sb.append("last alight: ").append(text(x.lastAlight)).append('\n');
    sb.append("trip: ").append(x.tripActive ? (x.tripPaused ? "paused" : "active") : "idle").append('\n');
    sb.append("dock: ").append(x.dockAutoHide ? "auto-hide on" : "always shown")
        .append(" · ").append(DockMotion.speedLabel(x.dockSpeed)).append("×\n");
    if (x.updateState != null && !x.updateState.trim().isEmpty()) {
      sb.append("update: ").append(text(x.updateState)).append('\n');
    }
    return sb.toString();
  }

  private static String appLine(Report x) {
    String ver = text(x.appVersion);
    if ("unknown".equals(ver)) return "unknown";
    String v = ver.startsWith("v") || ver.startsWith("V") ? ver : "v" + ver;
    if (x.versionCode >= 0) v += " · versionCode " + x.versionCode;
    return v;
  }

  private static String countOrUnknown(int n) {
    return n >= 0 ? String.valueOf(n) : "unknown";
  }

  private static String serverState(boolean wanted, boolean on, boolean failed) {
    if (on) return "on";
    if (!wanted) return "off";
    return failed ? "failed" : "starting";
  }

  /**
   * 보고서 한 값: 민감 정보를 가린 뒤 제어 문자·줄 구분자를 공백으로 접고(보고서 줄 위조 불가)
   * {@link #MAX_FIELD_CHARS}자로 자른다. 빈 값은 "unknown".
   */
  public static String text(String s) {
    if (s == null) return "unknown";
    // v0.1.13: 민감 정보를 가리고, 짝 없는 서로게이트는 먼저 버린다.
    s = RouteCodec.stripLoneSurrogates(redactSensitive(s));
    StringBuilder sb = new StringBuilder();
    boolean pendingSpace = false;
    boolean cut = false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (isBreakOrControl(c)) {
        if (sb.length() > 0) pendingSpace = true;
        continue;
      }
      if (pendingSpace && sb.length() < MAX_FIELD_CHARS) sb.append(' ');
      pendingSpace = false;
      if (sb.length() >= MAX_FIELD_CHARS) {
        cut = true;
        break;
      }
      sb.append(c);
    }
    String t = sb.toString().trim();
    if (t.isEmpty()) return "unknown";
    if (cut) {
      // v0.1.13: 잘리는 자리가 이모지(서로게이트 쌍)의 앞글자면 쌍 전체를 버린다 — 짝 없는 높은 서로게이트가 남지 않게.
      int n = Math.min(t.length(), MAX_FIELD_CHARS - 1);
      if (n > 0 && Character.isHighSurrogate(t.charAt(n - 1))) n--;
      t = t.substring(0, n);
      return t + "…";
    }
    return t;
  }

  private static boolean isBreakOrControl(char c) {
    return c < 0x20 || c == 0x7F || c == '\u0085' || c == '\u2028' || c == '\u2029'
        || Character.isWhitespace(c);
  }

  // ---------------------------------------------------------------- sanitizer

  private static final Pattern URL =
      Pattern.compile("(?i)\\b[a-z][a-z0-9+.-]*://[^\\s\"'<>]+");
  private static final Pattern URL_CREDS =
      Pattern.compile("(?i)([a-z][a-z0-9+.-]*://)[^/\\s@]+@");
  private static final Pattern AUTH_VALUE =
      Pattern.compile("(?i)\\b(bearer|basic)\\s+[A-Za-z0-9._~+/=-]{4,}");
  private static final Pattern TOKEN_VALUE =
      Pattern.compile(
          "\\b(?:gh[pousr]_[A-Za-z0-9]{8,}|github_pat_[A-Za-z0-9_]{10,}|sk-[A-Za-z0-9_-]{8,}"
              + "|AIza[0-9A-Za-z_\\-]{10,}|AKIA[0-9A-Z]{12,}|ASIA[0-9A-Z]{12,}"
              + "|xox[abprs]-[A-Za-z0-9-]{8,}|eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}"
              + "(?:\\.[A-Za-z0-9_-]+)?)");
  /** 32자리 16진 토큰(NextStop 웹훅 토큰 형식) 단독 출현. */
  private static final Pattern HEX32 =
      Pattern.compile("(?<![0-9A-Fa-f])[0-9A-Fa-f]{32}(?![0-9A-Fa-f])");
  private static final Pattern SECRET_PAIR =
      Pattern.compile(
          "(?i)\\b(token|api[_-]?key|apikey|password|passwd|pwd|secret|auth(?:orization)?"
              + "|cookie|set-cookie|x-nextstop-token|session(?:id)?|sig(?:nature)?|key)"
              + "\\b\\s*[:=]\\s*(\"[^\"]*\"|'[^']*'|[^\\s,;&\"']+)");
  private static final Pattern PIPE_SU =
      Pattern.compile("(?i)[^\\n]*\\|\\s*(?:su|sudo)\\b[^\\n]*");
  private static final Pattern SHELL_CMD =
      Pattern.compile("(?i)\\b(adb\\s+shell|su\\s+-c|sh\\s+-c|sudo\\s+-S)\\b[^\\n]*");
  private static final Pattern USER_PATH =
      Pattern.compile(
          "(?i)(?:/(?:data|storage|sdcard|home|Users|mnt|media|var|system|proc|run/user|tmp|root)/"
              + "[^\\s,;\"']+|[A-Za-z]:\\\\Users\\\\[^\\s,;\"']+"
              + "|[A-Za-z]:/Users/[^\\s,;\"']+|~/[^\\s,;\"']+|%USERPROFILE%[^\\s,;\"']*)");
  /**
   * v0.1.13: PEM 비밀 키 블록 — {@code -----BEGIN [RSA|EC|OPENSSH|ENCRYPTED|PGP … ]PRIVATE KEY-----}부터
   * 짝이 맞는 {@code -----END …PRIVATE KEY-----}까지(끝 줄이 잘린 블록은 문자열 끝까지) 전부 가린다.
   */
  private static final Pattern PRIVATE_KEY_BLOCK =
      Pattern.compile(
          "(?i)-----BEGIN [A-Z0-9 ]*PRIVATE KEY(?: BLOCK)?-----[\\s\\S]*?"
              + "(?:-----END [A-Z0-9 ]*PRIVATE KEY(?: BLOCK)?-----|$)");

  /**
   * v0.1.11: 진단 보고서에 들어가기 전에 민감 정보를 가린다 — 모든 URL(스킴://…), URL user-info,
   * Authorization Bearer/Basic 값, 흔한 API 토큰 접두어, 32자리 16진 웹훅 토큰, {@code token=…}·
   * {@code X-NextStop-Token: …} 같은 비밀 키=값, 셸 명령/파이프 su, 사용자 홈·앱 데이터 경로.
   * 평범한 단어(기기 모델·상태 문구)는 건드리지 않는다.
   */
  public static String redactSensitive(String value) {
    if (value == null || value.isEmpty()) return value;
    // v0.1.13: PEM 비밀 키 블록(잘린 블록 포함)을 가장 먼저 가린다 — 다른 규칙이 base64 본문을 건드리기 전에.
    String out = PRIVATE_KEY_BLOCK.matcher(value).replaceAll("[redacted]");
    out = URL.matcher(out).replaceAll("[url]");
    out = URL_CREDS.matcher(out).replaceAll("$1[redacted]@");
    out = AUTH_VALUE.matcher(out).replaceAll("$1 [redacted]");
    out = TOKEN_VALUE.matcher(out).replaceAll("[redacted]");
    out = HEX32.matcher(out).replaceAll("[redacted]");
    out = SECRET_PAIR.matcher(out).replaceAll("$1=[redacted]");
    out = PIPE_SU.matcher(out).replaceAll("[shell command]");
    out = SHELL_CMD.matcher(out).replaceAll("[shell command]");
    out = USER_PATH.matcher(out).replaceAll("[path]");
    return out;
  }
}
