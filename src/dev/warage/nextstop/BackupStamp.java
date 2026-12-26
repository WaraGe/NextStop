// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.5 — 마지막 JSON 백업 시각·내용 요약 한 줄 — 순수 Java(Android 의존 없음).
// v0.1.8 — SHA-256 내용 지문(signature)으로 같은 개수의 내용 변경까지 감지.
package dev.warage.nextstop;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * v0.1.5: 내 노선의 <b>백업 · 복원 (JSON)</b> 카드에 보여 줄 "마지막 JSON 백업" 한 줄.
 *
 * <p>예전에는 [백업 복사]·[파일로 내보내기]를 해도 카드에 흔적이 남지 않아, 마지막으로 언제·무엇을
 * 백업했는지와 그 뒤로 내 노선이 바뀌었는지 알 수 없었다. 백업이 성공할 때마다 그 시각과 내보낸 수
 * (노선 · ★ 즐겨찾기 · 최근 · 별칭)를 설정 저장소에 짧은 문자열({@code at|routes|pinned|recent|aliases})로
 * 남기고, 카드에는 이렇게 한 줄로 보여 준다.
 *
 * <ul>
 *   <li>기록 없음: {@code 마지막 JSON 백업: 아직 없음 — [백업 복사] 또는 [파일로 내보내기]로 저장하세요.}
 *   <li>기록 있음: {@code 마지막 JSON 백업: 2026-12-26 15:30 · 노선 3개 · ★ 즐겨찾기 1개 · 최근 2개 · 별칭 1개 · 지금과 같음}
 *   <li>그 뒤 데이터가 바뀜: 끝에 {@code · 이후 변경됨 — 다시 백업하세요}
 * </ul>
 *
 * <p>v0.1.8: 수 비교의 한계를 넘어 <b>SHA-256 내용 지문</b>({@link #SIGNATURE_CHARS}자리 소문자 16진수,
 * {@link BackupCodec#backupSignature})을 함께 저장한다({@code at|routes|pinned|recent|aliases|signature}).
 * 노선/즐겨찾기/최근/별칭의 개수가 그대로여도 노선 이름·정류장·메모·별칭·즐겨찾기 상태 같은 내용이
 * 바뀌면 지문이 달라져 {@code 이후 변경됨 — 다시 백업하세요}로 감지한다. 지문이 없는 v0.1.5~v0.1.7의
 * 5필드 스탬프는 예전처럼 개수 규칙으로 비교한다 — 그때 백업의 내용은 기록되지 않았으므로 "바뀌었다"고
 * 단정하지 않는다. 손상된 지문(길이·16진수가 아님)이 든 6필드 값은 깨진 스탬프로 보고 기록 없음으로 본다.
 *
 * <p>문구는 {@link Lang#format(String, Object...)}로 단일 패스 치환한다 — 값 안에 {@code {1}} 같은
 * 글자가 있어도 다시 치환되지 않는다. Android 의존이 없어 JVM 테스트가 문구·인코딩·경계를 그대로 검증한다.
 */
public final class BackupStamp {
  private BackupStamp() {}

  /** SharedPreferences("settings")에 저장하는 키. 값은 {@link #encode} 형식의 문자열. */
  public static final String KEY = "backup_stamp_v1";

  /** 기록이 없을 때의 한 줄. */
  public static final String NONE_LINE =
      "마지막 JSON 백업: 아직 없음 — [백업 복사] 또는 [파일로 내보내기]로 저장하세요.";

  /** 데이터가 백업 당시와 같을 때의 꼬리말. */
  public static final String SAME_SUFFIX = " · 지금과 같음";

  /** 데이터가 백업 당시와 다를 때의 꼬리말. */
  public static final String CHANGED_SUFFIX = " · 이후 변경됨 — 다시 백업하세요";

  private static final String TEMPLATE =
      "마지막 JSON 백업: {0} · 노선 {1}개 · ★ 즐겨찾기 {2}개 · 최근 {3}개 · 별칭 {4}개{5}";

  private static final String ENCODE_FORMAT = "%d|%d|%d|%d|%d";

  /** v0.1.8: SHA-256 내용 지문의 길이(16진수 문자 수). */
  public static final int SIGNATURE_CHARS = 64;

  /**
   * v0.1.6: 기록할 수 있는 가장 늦은 시각(ms). UTC+14:00에서도 연도가 네 자리(9999)로 끝나
   * {@code yyyy-MM-dd HH:mm} 날짜가 언제나 16자다. 예전에는 16~18자리 atMs(예: 9999999999999999)를
   * 받아들여 카드에 {@code 318857-05-21 02:46} 같은 다섯~여덟 자리 연도가 나왔다.
   */
  public static final long MAX_AT_MS = 253402300799999L - 14L * 60L * 60L * 1000L; // 9999-12-31 23:59 UTC+14

  /**
   * 한 번의 백업 기록. 수는 모두 0 이상, 시각은 0~{@link #MAX_AT_MS}로 보정한다.
   * v0.1.8: {@code signature}는 백업 내용의 SHA-256 지문(64자리 소문자 16진수)이며, 지문이 없는
   * 이전 스탬프는 빈 문자열("")이다.
   */
  public static final class Stamp {
    public final long atMs;
    public final int routes;
    public final int pinned;
    public final int recent;
    public final int aliases;
    public final String signature;

    /** v0.1.5~v0.1.7 형식(지문 없음)의 기록. */
    public Stamp(long atMs, int routes, int pinned, int recent, int aliases) {
      this(atMs, routes, pinned, recent, aliases, "");
    }

    public Stamp(long atMs, int routes, int pinned, int recent, int aliases, String signature) {
      this.atMs = Math.min(MAX_AT_MS, Math.max(0L, atMs));
      this.routes = Math.max(0, routes);
      this.pinned = Math.max(0, pinned);
      this.recent = Math.max(0, recent);
      this.aliases = Math.max(0, aliases);
      this.signature = normalizeSignature(signature);
    }

    /** v0.1.8: 이 기록에 내용 지문이 있는지(v0.1.8부터의 백업). */
    public boolean hasSignature() {
      return isWellFormedSignature(signature);
    }
  }

  /** v0.1.8: 64자리 소문자 16진수(SHA-256 지문)인지. */
  public static boolean isWellFormedSignature(String s) {
    if (s == null || s.length() != SIGNATURE_CHARS) return false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f');
      if (!hex) return false;
    }
    return true;
  }

  /**
   * v0.1.8: 앞뒤 공백을 뺀 ASCII 16진수(대문자 허용)를 소문자 64자리 지문으로 돌려준다.
   * 길이가 다르거나 비ASCII·전각 문자·다른 글자가 섞이면 빈 문자열("") — 손으로 고친 저장값이
   * 잘못된 지문으로 비교에 끼어들지 않는다.
   */
  public static String normalizeSignature(String s) {
    if (s == null) return "";
    String t = s.trim();
    if (t.length() != SIGNATURE_CHARS) return "";
    StringBuilder sb = new StringBuilder(SIGNATURE_CHARS);
    for (int i = 0; i < t.length(); i++) {
      char c = t.charAt(i);
      if (c >= '0' && c <= '9') {
        sb.append(c);
      } else if (c >= 'a' && c <= 'f') {
        sb.append(c);
      } else if (c >= 'A' && c <= 'F') {
        sb.append((char) (c + 32));
      } else {
        return "";
      }
    }
    return sb.toString();
  }

  /** 시각을 {@code yyyy-MM-dd HH:mm}으로. zone이 null이면 UTC, 범위 밖 시각은 0~{@link #MAX_AT_MS}로 보정한다. */
  public static String stampText(long atMs, TimeZone zone) {
    SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
    f.setTimeZone(zone == null ? TimeZone.getTimeZone("UTC") : zone);
    return f.format(new Date(Math.min(MAX_AT_MS, Math.max(0L, atMs))));
  }

  /** 저장용 문자열 {@code at|routes|pinned|recent|aliases} (v0.1.5~v0.1.7 형식, 지문 없음). */
  public static String encode(long atMs, int routes, int pinned, int recent, int aliases) {
    return encode(atMs, routes, pinned, recent, aliases, null);
  }

  /**
   * v0.1.8: 저장용 문자열 {@code at|routes|pinned|recent|aliases|signature}.
   * 지문이 올바른 64자리 16진수가 아니면(예: null·빈 값·손상) 지문 없는 5필드 형식으로 적는다.
   */
  public static String encode(
      long atMs, int routes, int pinned, int recent, int aliases, String signature) {
    Stamp s = new Stamp(atMs, routes, pinned, recent, aliases, signature);
    String base = String.format(Locale.US, ENCODE_FORMAT, s.atMs, s.routes, s.pinned, s.recent, s.aliases);
    return s.hasSignature() ? base + "|" + s.signature : base;
  }

  /**
   * 저장값을 풀어 돌려준다. 5필드(지문 없음) 또는 6필드(끝이 64자리 16진수 지문)만 받는다.
   * 형식이 다르거나 숫자가 0~9 ASCII 숫자가 아니면, 시각이 0~{@link #MAX_AT_MS} 밖이면(예: 16~18자리
   * 시각 → 다섯 자리 이상의 연도), 건수가 {@code Integer.MAX_VALUE}를 넘거나, 6번째 지문이
   * 올바른 16진수가 아니면 null.
   */
  public static Stamp decode(String raw) {
    if (raw == null) return null;
    String[] p = raw.trim().split("\\|", -1);
    if (p.length != 5 && p.length != 6) return null;
    Long[] v = new Long[5];
    for (int i = 0; i < 5; i++) {
      Long n = RouteCodec.parseAsciiLong(p[i]);
      if (n == null) return null;
      v[i] = n;
    }
    if (v[0].longValue() > MAX_AT_MS) return null;
    if (v[1].longValue() > Integer.MAX_VALUE || v[2].longValue() > Integer.MAX_VALUE
        || v[3].longValue() > Integer.MAX_VALUE || v[4].longValue() > Integer.MAX_VALUE) {
      return null;
    }
    String signature = "";
    if (p.length == 6) {
      signature = normalizeSignature(p[5]);
      if (signature.isEmpty()) return null;
    }
    return new Stamp(
        v[0].longValue(), v[1].intValue(), v[2].intValue(), v[3].intValue(), v[4].intValue(),
        signature);
  }

  /**
   * 지금 데이터의 수가 백업 당시와 같은지(지문 없이 개수만 비교 — v0.1.5~v0.1.7 스탬프의 규칙).
   */
  public static boolean matches(Stamp stamp, int routes, int pinned, int recent, int aliases) {
    return matches(stamp, routes, pinned, recent, aliases, null);
  }

  /**
   * v0.1.8: 지금 데이터가 백업 당시와 같은지.
   *
   * <ul>
   *   <li>지문이 있는 스탬프: 지금 지문({@code currentSignature}, {@link BackupCodec#backupSignature})이
   *       올바른 64자리 16진수이고 스탬프의 지문과 같아야 한다. 개수가 같아도 내용이 다르면 false다.
   *       (개수는 지문이 담은 내용의 요약이므로 함께 같아야 참으로 본다 — 손으로 고친 스탬프 방어.)
   *   <li>지문이 없는 이전 스탬프: 예전처럼 노선·★즐겨찾기·최근·별칭 수만 비교한다.
   * </ul>
   */
  public static boolean matches(
      Stamp stamp,
      int routes,
      int pinned,
      int recent,
      int aliases,
      String currentSignature) {
    if (stamp == null) return false;
    boolean counts = stamp.routes == Math.max(0, routes)
        && stamp.pinned == Math.max(0, pinned)
        && stamp.recent == Math.max(0, recent)
        && stamp.aliases == Math.max(0, aliases);
    if (stamp.hasSignature()) {
      String cur = normalizeSignature(currentSignature);
      return !cur.isEmpty() && stamp.signature.equals(cur) && counts;
    }
    return counts;
  }

  /** 저장값으로 카드 한 줄을 만든다(지문 없이 개수 규칙만 — 이전 스탬프 폴백). 기록이 없거나 깨졌으면 {@link #NONE_LINE}. */
  public static String line(
      String raw, int curRoutes, int curPinned, int curRecent, int curAliases, TimeZone zone) {
    return line(decode(raw), curRoutes, curPinned, curRecent, curAliases, null, zone);
  }

  /** v0.1.8: 저장값과 지금 내용 지문으로 카드 한 줄을 만든다. */
  public static String line(
      String raw,
      int curRoutes,
      int curPinned,
      int curRecent,
      int curAliases,
      String curSignature,
      TimeZone zone) {
    return line(decode(raw), curRoutes, curPinned, curRecent, curAliases, curSignature, zone);
  }

  /** 카드 한 줄(지문 없이 개수 규칙만). */
  public static String line(
      Stamp stamp, int curRoutes, int curPinned, int curRecent, int curAliases, TimeZone zone) {
    return line(stamp, curRoutes, curPinned, curRecent, curAliases, null, zone);
  }

  /**
   * 카드 한 줄. {@code stamp}가 null이면 {@link #NONE_LINE}, 아니면 마지막 백업 시각·당시 수와
   * 지금 데이터와 같은지(지문이 있으면 내용 지문으로, 없으면 개수로 — 다르면 다시 백업하라는 안내)를
   * 함께 보여 준다.
   */
  public static String line(
      Stamp stamp,
      int curRoutes,
      int curPinned,
      int curRecent,
      int curAliases,
      String curSignature,
      TimeZone zone) {
    if (stamp == null) return NONE_LINE;
    boolean same = matches(stamp, curRoutes, curPinned, curRecent, curAliases, curSignature);
    return Lang.format(
        TEMPLATE,
        stampText(stamp.atMs, zone),
        Integer.valueOf(stamp.routes),
        Integer.valueOf(stamp.pinned),
        Integer.valueOf(stamp.recent),
        Integer.valueOf(stamp.aliases),
        same ? SAME_SUFFIX : CHANGED_SUFFIX);
  }
}
