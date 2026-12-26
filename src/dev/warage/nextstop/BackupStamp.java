// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.5 — 마지막 JSON 백업 시각·내용 요약 한 줄 — 순수 Java(Android 의존 없음).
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

  /**
   * v0.1.6: 기록할 수 있는 가장 늦은 시각(ms). UTC+14:00에서도 연도가 네 자리(9999)로 끝나
   * {@code yyyy-MM-dd HH:mm} 날짜가 언제나 16자다. 예전에는 16~18자리 atMs(예: 9999999999999999)를
   * 받아들여 카드에 {@code 318857-05-21 02:46} 같은 다섯~여덟 자리 연도가 나왔다.
   */
  public static final long MAX_AT_MS = 253402300799999L - 14L * 60L * 60L * 1000L; // 9999-12-31 23:59 UTC+14

  /** 한 번의 백업 기록. 수는 모두 0 이상, 시각은 0~{@link #MAX_AT_MS}로 보정한다. */
  public static final class Stamp {
    public final long atMs;
    public final int routes;
    public final int pinned;
    public final int recent;
    public final int aliases;

    public Stamp(long atMs, int routes, int pinned, int recent, int aliases) {
      this.atMs = Math.min(MAX_AT_MS, Math.max(0L, atMs));
      this.routes = Math.max(0, routes);
      this.pinned = Math.max(0, pinned);
      this.recent = Math.max(0, recent);
      this.aliases = Math.max(0, aliases);
    }
  }

  /** 시각을 {@code yyyy-MM-dd HH:mm}으로. zone이 null이면 UTC, 범위 밖 시각은 0~{@link #MAX_AT_MS}로 보정한다. */
  public static String stampText(long atMs, TimeZone zone) {
    SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
    f.setTimeZone(zone == null ? TimeZone.getTimeZone("UTC") : zone);
    return f.format(new Date(Math.min(MAX_AT_MS, Math.max(0L, atMs))));
  }

  /** 저장용 문자열 {@code at|routes|pinned|recent|aliases}. */
  public static String encode(long atMs, int routes, int pinned, int recent, int aliases) {
    Stamp s = new Stamp(atMs, routes, pinned, recent, aliases);
    return String.format(Locale.US, ENCODE_FORMAT, s.atMs, s.routes, s.pinned, s.recent, s.aliases);
  }

  /**
   * 저장값을 풀어 돌려준다. 형식이 다르거나 숫자가 0~9 ASCII 숫자가 아니면, 또는 시각이
   * 0~{@link #MAX_AT_MS} 밖이면(예: 16~18자리 시각 → 다섯 자리 이상의 연도) null.
   */
  public static Stamp decode(String raw) {
    if (raw == null) return null;
    String[] p = raw.trim().split("\\|", -1);
    if (p.length != 5) return null;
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
    return new Stamp(
        v[0].longValue(), v[1].intValue(), v[2].intValue(), v[3].intValue(), v[4].intValue());
  }

  /** 지금 데이터(노선·★즐겨찾기·최근·별칭 수)가 백업 당시와 같은지. */
  public static boolean matches(Stamp stamp, int routes, int pinned, int recent, int aliases) {
    if (stamp == null) return false;
    return stamp.routes == Math.max(0, routes)
        && stamp.pinned == Math.max(0, pinned)
        && stamp.recent == Math.max(0, recent)
        && stamp.aliases == Math.max(0, aliases);
  }

  /** 저장값으로 카드 한 줄을 만든다. 기록이 없거나 형식이 깨졌으면 {@link #NONE_LINE}. */
  public static String line(
      String raw, int curRoutes, int curPinned, int curRecent, int curAliases, TimeZone zone) {
    return line(decode(raw), curRoutes, curPinned, curRecent, curAliases, zone);
  }

  /**
   * 카드 한 줄. {@code stamp}가 null이면 {@link #NONE_LINE}, 아니면 마지막 백업 시각·당시 수와
   * 지금 데이터와 같은지(다르면 다시 백업하라는 안내)를 함께 보여 준다.
   */
  public static String line(
      Stamp stamp, int curRoutes, int curPinned, int curRecent, int curAliases, TimeZone zone) {
    if (stamp == null) return NONE_LINE;
    boolean same = matches(stamp, curRoutes, curPinned, curRecent, curAliases);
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
