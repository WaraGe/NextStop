// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.18 — 개인정보를 가린 진단 로그 한 장(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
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
    /**
     * v0.1.27: 최근 업데이트 확인 기록(최신 3건)을 한 줄씩 개행으로 이은 글자. 빈 값이면 보고서에
     * 넣지 않는다. 각 줄은 {@link #build}가 한 줄로 접고 민감 정보를 가린 뒤 최대 3줄까지만 적는다.
     */
    public String updateHistory = "";
    /**
     * v0.1.33: 최근 다운로드(받기) 기록(최신 3건)을 한 줄씩 개행으로 이은 글자. 빈 값이면 보고서에
     * 넣지 않는다. 각 줄은 {@link #build}가 한 줄로 접고 민감 정보를 가린 뒤 최대 3줄까지만 적는다.
     */
    public String downloadHistory = "";
    /**
     * v0.1.35: 받기 이력의 성공률·평균 소요 ms 한 줄({@link DownloadHistory#statsLine}) — 빈 값이면
     * 보고서에 넣지 않는다.
     */
    public String downloadStats = "";
    /**
     * v0.1.37 (PadCTS v1.3.18 · PadFont v1.3.16 파리티): 받기 기록의 결과별 건수 한 줄
     * ({@link DownloadHistory#countsLine} — {@code 성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1}) —
     * 빈 값이면 보고서에 넣지 않는다.
     */
    public String downloadCounts = "";
    /**
     * v0.1.43(v0.1.42 후보 3 — 진단 보고서 대기 APK 줄): 대기 APK 정보 한 줄
     * ({@link DownloadHistory#pendingMetaInfoLine} — {@code 대기 APK 정보 · versionCode 52 · minSdk 28}).
     * 빈 값이면 보고서에 넣지 않는다.
     */
    public String pendingApkInfo = "";
    /**
     * v0.1.43: 대기 APK 설치 전 호환성 안내 한 줄({@link DownloadHistory#pendingCompatNotice} — minSdk가
     * 기기보다 높거나 versionCode가 설치본과 같을 때). 빈 값이면 보고서에 넣지 않는다.
     */
    public String pendingCompat = "";
    /**
     * v0.1.43: 저장 공간 정리 한 줄({@link UpdateStorage#spaceLine} — 받아 둔 업데이트 파일 · 오래된
     * .idsig/.part 잔존 건수·십진 크기). 빈 값이면 보고서에 넣지 않는다.
     */
    public String updateStorage = "";
    /**
     * v1.0.0 최종 감사: 대기 APK가 설치 차단된 사유 한 줄({@link InstallCheck#blockReportLine} —
     * {@code 설치 차단: 서명 불일치 — [파일 지우기]로 …}). 서명 불일치·다운그레이드·패키지 불일치일 때만
     * 채워지고(minSdk·같은 versionCode는 pendingCompat 줄이 담당해 중복하지 않는다), 빈 값이면 줄을 넣지 않는다.
     */
    public String pendingBlock = "";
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
    // v0.1.43(v0.1.42 후보 3): 대기 APK 정보·설치 전 안내·저장 공간 정리 한 줄 — 값은 text()로 한 줄 접기·
    // 민감 정보 가림·80자 상한을 거친다. 비어 있으면 줄 자체를 넣지 않는다.
    if (x.pendingApkInfo != null && !x.pendingApkInfo.trim().isEmpty()) {
      sb.append("pending apk: ").append(text(x.pendingApkInfo)).append('\n');
    }
    if (x.pendingCompat != null && !x.pendingCompat.trim().isEmpty()) {
      sb.append("pending notice: ").append(text(x.pendingCompat)).append('\n');
    }
    if (x.updateStorage != null && !x.updateStorage.trim().isEmpty()) {
      sb.append("update storage: ").append(text(x.updateStorage)).append('\n');
    }
    // v1.0.0 최종 감사: 대기 APK가 서명·다운그레이드·패키지 불일치로 설치 차단된 경우 그 사유 — 80자 상한.
    if (x.pendingBlock != null && !x.pendingBlock.trim().isEmpty()) {
      sb.append("pending block: ").append(text(x.pendingBlock)).append('\n');
    }
    // v0.1.27: 최근 확인 기록 3건 — 각 줄은 한 줄로 접고 민감 정보를 가린 뒤(MAX_FIELD_CHARS)
    // 최대 UpdateHistory.MAX_RECORDS줄까지만 적는다.
    List<String> history = updateHistoryLines(x.updateHistory);
    if (!history.isEmpty()) {
      sb.append("update history: ").append(history.size()).append(" entries\n");
      for (String line : history) sb.append("  - ").append(line).append('\n');
    }
    // v0.1.33: 최근 받기 기록 3건 — 확인 기록과 같은 규칙(한 줄 접기·민감 정보 가림·최대 3줄).
    if (x.downloadStats != null && !x.downloadStats.trim().isEmpty()) {
      sb.append("download stats: ").append(text(x.downloadStats)).append('\n');
    }
    // v0.1.37: 결과별 건수(성공·취소·실패·실패 사유별 횟수) — 확인 기록·받기 기록 줄 앞에 넣는다.
    if (x.downloadCounts != null && !x.downloadCounts.trim().isEmpty()) {
      sb.append("download counts: ").append(text(x.downloadCounts)).append('\n');
    }
    List<String> downloads = downloadHistoryLines(x.downloadHistory);
    if (!downloads.isEmpty()) {
      sb.append("download history: ").append(downloads.size()).append(" entries\n");
      for (String line : downloads) sb.append("  - ").append(line).append('\n');
    }
    return sb.toString();
  }

  /** v0.1.27: 진단 보고서에 넣을 확인 기록 줄 — 빈 줄을 건너뛰고 앞의 3줄만, 각 줄은 clean()으로
   * ANSI/제어·FORMAT 문자를 걷어 낸 뒤 text()로 한 줄·마스킹·상한을 적용한다. */
  static List<String> updateHistoryLines(String raw) {
    List<String> out = new ArrayList<>();
    if (raw == null || raw.trim().isEmpty()) return out;
    String[] lines = raw.split("\n", -1);
    for (String ln : lines) {
      if (out.size() >= UpdateHistory.MAX_RECORDS) break;
      if (ln == null) continue;
      String cleaned = clean(ln);
      if (cleaned.isEmpty()) continue;
      out.add(text(cleaned));
    }
    return out;
  }

  /** v0.1.33: 진단 보고서에 넣을 받기 기록 줄 — 빈 줄을 건너뛰고 앞의 3줄만, 각 줄은 clean()으로
   * ANSI/제어·FORMAT 문자를 걷어 낸 뒤 text()로 한 줄·마스킹·상한을 적용한다. */
  static List<String> downloadHistoryLines(String raw) {
    List<String> out = new ArrayList<>();
    if (raw == null || raw.trim().isEmpty()) return out;
    String[] lines = raw.split("\n", -1);
    for (String ln : lines) {
      if (out.size() >= DownloadHistory.MAX_RECORDS) break;
      if (ln == null) continue;
      String cleaned = clean(ln);
      if (cleaned.isEmpty()) continue;
      out.add(text(cleaned));
    }
    return out;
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
   * 보고서 한 값: 제어 문자·줄 구분자·유니코드 공백을 공백 하나로 <b>먼저</b> 접고, 그다음 민감 정보를
   * 가려(보고서 줄 위조 불가) {@link #MAX_FIELD_CHARS}자로 자른다. 빈 값은 "unknown".
   *
   * <p>v0.1.18 감사: 예전에는 마스킹을 먼저 하고 접었다. 그래서 키와 '=' 사이에 줄바꿈·NBSP(U+00A0)·
   * 전각 공백(U+3000)·폭 0 문자(U+200B)를 끼우면(`token\n=abc`, `token\u3000=abc`, `token\u00A0=abc`)
   * 마스크 패턴이 구분자를 보지 못해 빠져나갔고, 그다음 접기가 `token =abc`로 이어 붙여 그대로
   * 보고서에 실렸다. 이제 한 줄로 접은 뒤 가린다.
   */
  public static String text(String s) {
    if (s == null) return "unknown";
    // v0.1.13: 짝 없는 서로게이트는 먼저 버린다.
    String clean = RouteCodec.stripLoneSurrogates(s);
    // v0.1.18: 접기 먼저 — 줄바꿈·유니코드 공백이 키와 '=' 사이의 마스킹을 빠져나가지 못하게.
    StringBuilder sb = new StringBuilder(Math.min(clean.length(), 256));
    boolean pendingSpace = false;
    for (int i = 0; i < clean.length(); i++) {
      char c = clean.charAt(i);
      if (isBreakOrControl(c)) {
        if (sb.length() > 0) pendingSpace = true;
        continue;
      }
      if (pendingSpace) {
        sb.append(' ');
        pendingSpace = false;
      }
      sb.append(c);
    }
    String folded = sb.toString().trim();
    if (folded.isEmpty()) return "unknown";
    String masked = redactSensitive(folded);
    if (masked.length() <= MAX_FIELD_CHARS) return masked;
    // v0.1.13: 잘리는 자리가 이모지(서로게이트 쌍)의 앞글자면 쌍 전체를 버린다 — 짝 없는 높은 서로게이트가 남지 않게.
    int n = Math.min(masked.length(), MAX_FIELD_CHARS - 1);
    if (n > 0 && Character.isHighSurrogate(masked.charAt(n - 1))) n--;
    return masked.substring(0, n) + "…";
  }

  /**
   * v0.1.18: C0/DEL 제어 문자, 줄 구분자(U+0085·U+2028·U+2029), 모든 유니코드 공백(NBSP·전각 공백 등
   * {@link Character#isSpaceChar(char)})과 보이지 않는 구분자(FEFF·180E·200B–200D·2060)를 줄바꿈/공백으로
   * 본다. 예전에는 NBSP·FEFF·200B가 남아 `token\u00A0=abc`가 가림을 빠져나갔다.
   *
   * <p>v0.1.19 감사: 유니코드 FORMAT 문자(U+200E/U+200F 방향 표시, U+202A–202E 양방향 제어,
   * U+2066–2069 양방향 격리, U+00AD 소프트 하이픈, U+061C 아랍 문자 표시, U+034F 결합 문자 결합자)는
   * 공백도 제어 문자도 아니어서 접히지 않았다. 그래서 `token\u200E=abc`·`token\u00AD=abc`·
   * `token\u2066=abc`처럼 키와 '=' 사이에 끼우면 마스크를 그대로 빠져나갔다. 이제 보이지 않는
   * 글자(FORMAT·034F)도 모두 접는다.
   */
  private static boolean isBreakOrControl(char c) {
    if (Character.getType(c) == Character.FORMAT) return true;
    return c < 0x20 || c == 0x7F || c == '\u0085' || c == '\u2028' || c == '\u2029'
        || c == '\uFEFF' || c == '\u180E' || c == '\u200B' || c == '\u200C' || c == '\u200D'
        || c == '\u2060' || c == '\u00AD' || c == '\u034F' || c == '\u061C'
        || Character.isWhitespace(c) || Character.isSpaceChar(c);
  }

  // ---------------------------------------------------------------- clean (v0.1.21)

  /** v0.1.21: 화면·진단에 보여 주면 안 되는 문자인지 — C0/DEL 제어, C1 제어, 모든 FORMAT 문자. */
  public static boolean isUnsafe(char c) {
    if (c < 0x20 || c == 0x7f) return true;
    if (c >= 0x80 && c <= 0x9f) return true;
    return Character.getType(c) == Character.FORMAT;
  }

  /**
   * v0.1.21 (PadCTS v1.2.8 교차 감사): 릴리스 노트 같은 원격 텍스트를 화면에 보여 주기 전에
   * 정리한다 — ANSI/VT 이스케이프(중첩 포함 고정점 루프), C0/C1 제어 · 모든 FORMAT 문자(양방향
   * 제어·폭 0 문자·소프트 하이픈·BOM)를 지우고, 탭·줄바꿈·유니코드 공백은 공백 하나로 접으며,
   * 짝 없는 서로게이트는 버린다. 결과에는 앞뒤 공백이 없고 연속 공백이 없다. null은 "".
   */
  public static String clean(String raw) {
    if (raw == null) return "";
    String s = raw;
    // 고정점 제거: ESC ESC [ 3 1 m 처럼 중첩된 이스케이프가 일부만 지워져 남지 않게 한다.
    String prev;
    int guard = 0;
    do {
      prev = s;
      s = stripEscapes(s);
      if (++guard > 8) break;
    } while (!s.equals(prev));
    StringBuilder out = new StringBuilder(s.length());
    boolean pendingSpace = false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '\n' || c == '\r' || c == '\t' || c == ' ' || c == 0x00A0 || c == 0x3000
          || c == 0x2028 || c == 0x2029 || Character.isWhitespace(c) || Character.isSpaceChar(c)) {
        if (out.length() > 0) pendingSpace = true;
        continue;
      }
      if (isUnsafe(c)) continue;
      if (Character.isSurrogate(c)) {
        if (Character.isHighSurrogate(c) && i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
          if (pendingSpace) {
            out.append(' ');
            pendingSpace = false;
          }
          out.append(c).append(s.charAt(++i));
        }
        continue;
      }
      if (pendingSpace) {
        out.append(' ');
        pendingSpace = false;
      }
      out.append(c);
    }
    return out.toString();
  }

  /** ESC로 시작하는 CSI · OSC · 두 글자 이스케이프를 한 번에 제거한다. */
  private static String stripEscapes(String s) {
    int n = s.length();
    if (s.indexOf('\u001b') < 0) return s;
    StringBuilder b = new StringBuilder(n);
    for (int i = 0; i < n; i++) {
      char c = s.charAt(i);
      if (c != '\u001b') {
        b.append(c);
        continue;
      }
      if (i + 1 >= n) break;
      char next = s.charAt(i + 1);
      if (next == '[') {
        int j = i + 2;
        while (j < n && s.charAt(j) >= 0x20 && s.charAt(j) <= 0x3F) j++;
        if (j < n && s.charAt(j) >= 0x40 && s.charAt(j) <= 0x7E) j++;
        i = j - 1;
      } else if (next == ']') {
        int j = i + 2;
        int limit = Math.min(n, i + 256);
        while (j < limit) {
          char cj = s.charAt(j);
          if (cj == '\u0007') {
            j++;
            break;
          }
          if (cj == '\u001b' && j + 1 < n && s.charAt(j + 1) == '\\') {
            j += 2;
            break;
          }
          j++;
        }
        i = j - 1;
      } else if (next == '\u001b') {
        continue;
      } else {
        i++;
      }
    }
    return b.toString();
  }

  // ---------------------------------------------------------------- sanitizer

  private static final Pattern URL =
      Pattern.compile("(?i)\\b[a-z][a-z0-9+.-]*://[^\\s\"'<>]+");
  private static final Pattern URL_CREDS =
      Pattern.compile("(?i)([a-z][a-z0-9+.-]*://)[^/\\s@]+@");
  /**
   * v0.1.16: Authorization 값 — "Bearer"/"Basic" 뒤의 구분자는 공백·탭만 받는다. 예전 \\s+는 줄바꿈을
   * 넘어 다음 줄의 첫 단어까지 가렸다("bearer\nnextline" → "bearer [redacted]", 줄바꿈 소실).
   */
  /**
   * v0.1.18: 키와 구분자 사이·Bearer/Basic 뒤에 허용하는 가로 공백 — ASCII 공백/탭과 유니코드 공백
   * (NBSP U+00A0 · 오검 공백 U+1680 · U+180E · U+2000–U+200D · U+202F · U+205F · U+2060 · 전각 공백
   * U+3000 · BOM U+FEFF). 줄바꿈은 일부러 넣지 않는다 — 마스크가 줄을 넘지 않게(접기는 text()가 먼저).
   */
  private static final String BLANKS =
      " \\t\\u00A0\\u00AD\\u034F\\u061C\\u1680\\u180E\\u2000-\\u200F\\u202A-\\u202E"
          + "\\u202F\\u205F\\u2060-\\u2064\\u2066-\\u206F\\u3000\\uFEFF";
  /** v0.1.18: Bearer/Basic 뒤에도 유니코드 공백을 받는다(`Bearer\u00A0token` 우회 차단). */
  private static final Pattern AUTH_VALUE =
      Pattern.compile("(?i)\\b(bearer|basic)[" + BLANKS + "]+[A-Za-z0-9._~+/=-]{4,}");
  private static final Pattern TOKEN_VALUE =
      Pattern.compile(
          "\\b(?:gh[pousr]_[A-Za-z0-9]{8,}|github_pat_[A-Za-z0-9_]{10,}|sk-[A-Za-z0-9_-]{8,}"
              + "|AIza[0-9A-Za-z_\\-]{10,}|AKIA[0-9A-Z]{12,}|ASIA[0-9A-Z]{12,}"
              + "|xox[abprs]-[A-Za-z0-9-]{8,}|eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}"
              + "(?:\\.[A-Za-z0-9_-]+)?)");
  /** 32자리 16진 토큰(NextStop 웹훅 토큰 형식) 단독 출현. */
  private static final Pattern HEX32 =
      Pattern.compile("(?<![0-9A-Fa-f])[0-9A-Fa-f]{32}(?![0-9A-Fa-f])");
  /**
   * v0.1.15: HTTP {@code Cookie:} / {@code Set-Cookie:} 헤더 줄 — 쿠키 여러 개가 한 줄에 이어져 있어도
   * 줄 끝까지 통째로 가린다.{@code Cookie: SID=abc; csrftoken=zzz} → {@code Cookie: [redacted]}.
   */
  private static final Pattern COOKIE_HEADER =
      Pattern.compile("(?i)\\b((?:set-)?cookie[ \\t]*:[ \\t]*)([^\\r\\n]+)");
  /**
   * v0.1.15: 비밀 키-값(키 그룹 1, 키 뒤 따옴표·구분자 그룹 3, 값 그룹 4).
   *
   * <p>예전 패턴은 {@code \\b(token|secret|…)}로 시작해 ① JSON처럼 키가 따옴표로 닫힌
   * {@code "password":"hunter2"}·{@code "session_id":"…"}를 키 뒤 따옴표에서 막혔고(구분자 앞에 "가 있음),
   * ② {@code access_token=}·{@code refresh_token=}·{@code client_secret=}·{@code x-api-key}처럼 식별자 접두사가
   * 붙은 키를(밑줄·하이픈은 단어 문자라 \\b가 없음) 건드리지 않아 비밀 값이 진단 보고서에 그대로 나갔다.
   * 이제 키 앞의 {@code foo_}/{@code foo-} 접두사를 허용하고 키 전체를 보존하며, 값이 따옴표로 감싸이면
   * 따옴표 안의 값을 가린다. 구분자 주변은 공백만(줄바꿈을 넘어 다음 줄을 삼키지 않게).
   */
  private static final Pattern SECRET_PAIR =
      Pattern.compile(
          // v0.1.18 감사(다른 앱에서 발견된 우회를 교차 적용): (1) 구분자 없는 합성 소문자 키
          // (accesstoken · authtoken · refreshtoken · clientsecret · userpassword · sessiontoken, 대문자 포함),
          // (2) 비밀 낱말 뒤 숫자 접미(token2 · password1 · access_token2 · apiKey2), (3) 비밀 낱말 뒤
          // _/- 꼬리(access_token_v2 · client_secret_key · my_password_2 · x-api-key-v2), (4) 배열 키
          // (token[]=), (5) 구분자 주변 유니코드 공백(token\u00A0= · token\u3000=)까지 키 이름 전체로 잡아 가린다.
          "(?i)(?<![A-Za-z0-9])("
              + "(?:[a-z0-9]+[_-])*"
              + "(?:access|refresh|auth|oauth|id|api|session|client|user|login|account|service|app"
              + "|device|push|fcm|csrf|xsrf|jwt|sso|bearer|sign|signing|root|admin|db|database"
              + "|master|private|public|shared|security|personal|pass|backup|recovery|sync|local"
              + "|remote|webhook|bot|server|token|password|secret|credential)?"
              + "(?:token|password|passwd|pwd|secret|api[_-]?key|apikey"
              + "|auth(?:orization)?|cookie|sig(?:nature)?|session(?:[_-]?id)?|credential"
              + "|private[_-]?key|su[_-]?pass(?:word)?|key)"
              + "(?:[_-][a-z0-9]+|[0-9]+)*)"
              + "\\b((?:\\[[0-9a-z_\\-]*\\])?[\"']?[" + BLANKS + "]*[:=][" + BLANKS + "]*)"
              + "(\"(?:[^\"\\\\\\r\\n]|\\\\.)*\"|'(?:[^'\\\\\\r\\n]|\\\\.)*'|[^\\s,;&\"']+)");
  /**
   * v0.1.16: lowerCamelCase 비밀 키-값({@code accessToken=}, {@code refreshToken=}, {@code clientSecret=},
   * {@code idToken=}, {@code myPassword=}, {@code sessionId=}, {@code xApiKey=}, {@code privateKey=} …).
   *
   * <p>{@code (?i)}인 {@link #SECRET_PAIR}는 대소문자를 구분하지 않아 "myToken"과 평범한 단어 "mytoken"을
   * 가릴 수 없으므로(기존 규칙은 소문자 {@code mytoken=5}를 보존), 대소문자를 구분하는 별도 규칙으로
   * "단어 안에 들어온 대문자 낱말(Token/Secret/Password/ApiKey/PrivateKey/SessionId…)"만 가린다.
   * 키 전체 이름은 보존하고 값만 {@code [redacted]}로 바꾼다(따옴표 값은 따옴표 안에서).
   */
  private static final Pattern CAMEL_SECRET_PAIR =
      Pattern.compile(
          // v0.1.18 감사: PascalCase 접두(AccessToken · RefreshToken · ClientSecret · NewPassword ·
          // MySessionId · XApiKey · IdToken · AuthToken), SessionID/apiKey, 숫자 접미(apiKey2 ·
          // myAccessToken2), 구분자 주변 유니코드 공백(clientSecret\u00A0=)을 받는다. 평범한 단어
          // (mytoken · Secretary · PasswordManager · SessionIdle · tokenize)는 그대로 둔다.
          "(?<![A-Za-z0-9])((?:(?:[A-Za-z][a-zA-Z0-9]*)?(?:Token|Secret|Password|Passwd|ApiKey|apiKey"
              + "|PrivateKey|Credential|Signature|SessionId|SessionID)|sessionId|sessionID|SessionId"
              + "|apiKey)(?:[0-9]+)?)"
              + "\\b([\"']?[" + BLANKS + "]*[:=][" + BLANKS + "]*)"
              + "(\"(?:[^\"\\\\\\r\\n]|\\\\.)*\"|'(?:[^'\\\\\\r\\n]|\\\\.)*'|[^\\s,;&\"']+)");
  private static final Pattern PIPE_SU =
      Pattern.compile("(?i)[^\\n]*\\|[" + BLANKS + "]*(?:su|sudo)\\b[^\\n]*");
  /** v0.1.16: 셸 명령의 인자 구분자도 공백·탭만(\\s+는 줄바꿈을 넘어 다음 줄을 통째로 가렸다). v0.1.18: 유니코드 공백 포함. */
  private static final Pattern SHELL_CMD =
      Pattern.compile("(?i)\\b(adb[" + BLANKS + "]+shell|su[" + BLANKS + "]+-c|sh[" + BLANKS + "]+-c|sudo[" + BLANKS + "]+-S)\\b[^\\n]*");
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
    // v0.1.15: Cookie: / Set-Cookie: 헤더는 줄 끝까지 통째로 가린다(뒤의 쿠키 이름·값까지).
    Matcher cm = COOKIE_HEADER.matcher(out);
    StringBuffer cb = new StringBuffer(out.length() + 16);
    while (cm.find()) {
      cm.appendReplacement(cb, Matcher.quoteReplacement(cm.group(1) + "[redacted]"));
    }
    cm.appendTail(cb);
    out = cb.toString();
    out = URL.matcher(out).replaceAll("[url]");
    out = URL_CREDS.matcher(out).replaceAll("$1[redacted]@");
    out = AUTH_VALUE.matcher(out).replaceAll("$1 [redacted]");
    out = TOKEN_VALUE.matcher(out).replaceAll("[redacted]");
    out = HEX32.matcher(out).replaceAll("[redacted]");
    // v0.1.16: lowerCamelCase 비밀 키(accessToken=, refreshToken=, clientSecret=, myPassword= …)를 먼저 가린다.
    // 키 전체 이름은 그대로 두고 값만 가린다. (?i) 규칙보다 먼저 돌아 "mytoken=5" 같은 평범한 단어는 건드리지 않는다.
    Matcher cs = CAMEL_SECRET_PAIR.matcher(out);
    StringBuffer csb = new StringBuffer(out.length() + 16);
    while (cs.find()) {
      String val = cs.group(3);
      char q = val.length() >= 2 ? val.charAt(0) : 0;
      boolean quoted = (q == '"' || q == '\'') && val.charAt(val.length() - 1) == q;
      String replacement = cs.group(1) + cs.group(2) + (quoted ? q + "[redacted]" + q : "[redacted]");
      cs.appendReplacement(csb, Matcher.quoteReplacement(replacement));
    }
    cs.appendTail(csb);
    out = csb.toString();
    // v0.1.15: 키 전체(접두사 포함)·구분자를 보존하고 값만 가린다 — 따옴표로 감싼 값은 따옴표 안에서 가린다.
    // v0.1.18: 키 그룹(1) · 구분자 그룹(2) · 값 그룹(3) 구조.
    Matcher sm = SECRET_PAIR.matcher(out);
    StringBuffer sb = new StringBuffer(out.length() + 16);
    while (sm.find()) {
      String val = sm.group(3);
      char q = val.length() >= 2 ? val.charAt(0) : 0;
      boolean quoted = (q == '"' || q == '\'') && val.charAt(val.length() - 1) == q;
      String replacement = sm.group(1) + sm.group(2) + (quoted ? q + "[redacted]" + q : "[redacted]");
      sm.appendReplacement(sb, Matcher.quoteReplacement(replacement));
    }
    sm.appendTail(sb);
    out = sb.toString();
    out = PIPE_SU.matcher(out).replaceAll("[shell command]");
    out = SHELL_CMD.matcher(out).replaceAll("[shell command]");
    out = USER_PATH.matcher(out).replaceAll("[path]");
    return out;
  }
}
