// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.0.6 — 즐겨찾기·최근 탑승·별칭·사용자 버스 노선 JSON 백업/복원 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * v0.0.6: 사용자 데이터(내 노선 · 최근 탑승/즐겨찾기 구간 · 구간 별칭)를 하나의 JSON 문자열로 내보내고,
 * 붙여넣은 JSON을 <b>합치기</b> 또는 <b>덮어쓰기</b>로 복원한다.
 *
 * <p>형식(schema 1):
 * <pre>
 * {"app":"NextStop","schema":1,"exportedAt":1766700000000,
 *  "routes":[{"id":"u-…","region":"부산","routeNo":"1003","routeType":"간선",
 *             "boardingStop":"…","targetStop":"…","keyStops":["…"],"estMinutes":25,
 *             "alertBefore":1,"fare":"","note":"","curated":false}],
 *  "rides":[{"lineId":"1","from":"서면","to":"노포","pinned":true,"lastAt":1766700000000}],
 *  "aliases":[{"lineId":"1","from":"서면","to":"노포","alias":"출근길"}]}
 * </pre>
 *
 * <p>방어 규칙: 앞의 UTF-8 BOM({@code \uFEFF})은 건너뛰고, 원문 길이는 {@link #MAX_CHARS}자로 제한한다.
 * 최상위는 객체여야 하며 {@code app}은 {@code NextStop}, {@code schema}는 1~{@link #SCHEMA_VERSION}만 받는다.
 * v0.0.9: {@code app}·{@code schema}·{@code routes}·{@code rides}·{@code aliases}·{@code exportedAt}은
 * <b>최상위 객체의 멤버만</b> 읽는다 — {@code {"meta":{"app":"OtherApp","routes":[…]}}}처럼 다른
 * 객체 안에 중첩된 같은 이름은 보지 않으므로 그런 JSON은 app 항목이 없는 백업으로 거절된다.
 * 중첩 깊이는 {@link #MAX_DEPTH}(64)까지 허용하고 그보다 깊으면 구문 오류로 거절한다.
 * 더 새 버전의 schema는 “앱을 업데이트하세요”로 거절한다. 항목 하나가 잘못돼도 나머지는 살리되 몇 개를 왜
 * 건너뛰었는지 {@link Result#message}에 적는다. 가져온 노선은 항상 편집 가능한 내 노선({@code curated=false})이
 * 되고, 노선 id가 이상하면 새 id를 붙인다. 문자열 필드는 길이를 잘라 저장소·알림이 넘치지 않게 한다.
 */
public final class BackupCodec {
  private BackupCodec() {}

  public static final String APP_NAME = "NextStop";
  public static final int SCHEMA_VERSION = 1;
  /**
   * 붙여넣기 복원 입력의 최대 길이(문자 수, BOM 포함).
   *
   * <p>v0.0.6은 256KB였는데, 앱 상한을 꽉 채운 합법적인 자기 백업(노선 100개 × 경유지 60개 × 80자 +
   * 메모 500자 = 약 57만 자)이 자기 export인데도 "너무 큽니다"로 거절됐다(왕복 무결성 결함).
   * v0.0.7: 2MB로 올려, 상한 안의 노선·정류장 데이터를 채운 백업도 항상 다시 복원할 수 있다.
   */
  public static final int MAX_CHARS = 2 * 1024 * 1024;

  /**
   * 화면·안내 문구용 상한 표기 — v1.0.0 최종 감사: 글자 수 상한은 글자 수로 적는다
   * ({@code 2,097,152자}, too_large 안내와 같은 표기). 예전에는 2,097,152<글자>를 "2MB"로 적어
   * 바이트 크기(십진 2.10 MB)와 섞어 읽혔다.
   */
  public static String limitLabel() {
    return String.format(java.util.Locale.US, "%,d", MAX_CHARS) + "자";
  }

  public static final int MAX_ID = 64;
  public static final int MAX_REGION = 16;
  public static final int MAX_ROUTE_NO = 40;
  public static final int MAX_ROUTE_TYPE = 30;
  public static final int MAX_STOP = 80;
  public static final int MAX_STOPS = 60;
  public static final int MAX_FARE = 120;
  public static final int MAX_NOTE = 500;
  /** 한 백업에서 읽어 들이는 최대 노선 항목 수(초과분은 건너뜀 안내). */
  public static final int MAX_PARSED_ROUTES = 300;
  /** v0.1.14: 한 백업에서 읽어 들이는 최대 하차 기록 항목 수(초과분은 건너뜀 안내). */
  public static final int MAX_PARSED_HISTORY = 100;

  /**
   * JSON 중첩 깊이 상한(최상위 객체가 깊이 1).
   *
   * <p>v0.0.6은 32였는데, v0.0.9에서 {@code AppUpdater}의 JSON 파서와 같은 64로 맞췄다. 이보다 깊은
   * 입력은 값의 내용과 무관하게 {@code bad_json}(중첩이 너무 깊습니다)으로 곧바로 거절해 깊은 중첩이
   * 스택을 넘치게 하지 않는다.
   */
  public static final int MAX_DEPTH = 64;

  public enum Mode {
    /** 지금 데이터에 더한다(같은 노선·구간은 합치고 중복 노선은 건너뜀). */
    MERGE,
    /** 지금 데이터를 지우고 백업 내용으로 바꾼다. */
    OVERWRITE
  }

  /** 검증을 통과한 백업 내용. */
  public static final class Parsed {
    public final int schema;
    public final long exportedAt;
    public final List<BusRoute> routes;
    public final List<RideBook.Ride> rides;
    public final List<RideBook.AliasEntry> aliases;
    /** v0.1.14: 최근 하차 알림 기록(없는 v0.1.13 이전 백업은 빈 목록). */
    public final List<RideBook.HistoryEntry> history;
    public final int skippedRoutes;
    public final int skippedRides;
    public final int skippedAliases;
    public final int skippedHistory;
    public final String firstSkipReason;

    /** v0.1.13 이전 형식(하차 기록 없음) — 테스트·기존 호출자 호환. */
    Parsed(
        int schema,
        long exportedAt,
        List<BusRoute> routes,
        List<RideBook.Ride> rides,
        List<RideBook.AliasEntry> aliases,
        int skippedRoutes,
        int skippedRides,
        int skippedAliases,
        String firstSkipReason) {
      this(schema, exportedAt, routes, rides, aliases, Collections.<RideBook.HistoryEntry>emptyList(),
          skippedRoutes, skippedRides, skippedAliases, 0, firstSkipReason);
    }

    Parsed(
        int schema,
        long exportedAt,
        List<BusRoute> routes,
        List<RideBook.Ride> rides,
        List<RideBook.AliasEntry> aliases,
        List<RideBook.HistoryEntry> history,
        int skippedRoutes,
        int skippedRides,
        int skippedAliases,
        int skippedHistory,
        String firstSkipReason) {
      this.schema = schema;
      this.exportedAt = exportedAt;
      this.routes = Collections.unmodifiableList(routes);
      this.rides = Collections.unmodifiableList(rides);
      this.aliases = Collections.unmodifiableList(aliases);
      this.history = Collections.unmodifiableList(history == null ? new ArrayList<RideBook.HistoryEntry>() : history);
      this.skippedRoutes = skippedRoutes;
      this.skippedRides = skippedRides;
      this.skippedAliases = skippedAliases;
      this.skippedHistory = skippedHistory;
      this.firstSkipReason = firstSkipReason == null ? "" : firstSkipReason;
    }

    public int skippedTotal() {
      return skippedRoutes + skippedRides + skippedAliases + skippedHistory;
    }

    /** "노선 3개 · 구간 2개 · 별칭 1개" 같은 한 줄 요약. v0.1.14: 하차 기록이 있을 때만 " · 기록 N개"를 붙인다. */
    public String summary() {
      String base = "노선 " + routes.size() + "개 · 구간 " + rides.size() + "개 · 별칭 " + aliases.size() + "개";
      return history.isEmpty() ? base : base + " · 기록 " + history.size() + "개";
    }
  }

  /** parse()/apply() 결과. 실패하면 ok=false, code=오류 코드, message=사람이 읽을 상세 안내. */
  public static final class Result {
    public final boolean ok;
    public final String code;
    public final String message;
    /**
     * v0.1.11: 거절된 정확한 항목 경로("app", "schema", "routes", "exportedAt", "routes[2].estMinutes",
     * "rides[1].lineId" …). 항목과 무관한 실패(빈 입력·크기 초과·JSON 구문 오류)는 "".
     */
    public final String field;
    public final Parsed parsed;
    public final int routesAdded;
    public final int routesSkipped;
    public final int ridesImported;
    public final int aliasesImported;
    public final int aliasesSkipped;
    /** v0.1.14: 반영(또는 중복 제외)한 하차 기록 수. */
    public final int historyImported;

    private Result(
        boolean ok,
        String code,
        String message,
        String field,
        Parsed parsed,
        int routesAdded,
        int routesSkipped,
        int ridesImported,
        int aliasesImported,
        int aliasesSkipped,
        int historyImported) {
      this.ok = ok;
      this.code = code;
      this.message = message == null ? "" : message;
      this.field = field == null ? "" : field;
      this.parsed = parsed;
      this.routesAdded = routesAdded;
      this.routesSkipped = routesSkipped;
      this.ridesImported = ridesImported;
      this.aliasesImported = aliasesImported;
      this.aliasesSkipped = aliasesSkipped;
      this.historyImported = historyImported;
    }

    static Result error(String code, String message) {
      return error(code, message, "");
    }

    static Result error(String code, String message, String field) {
      return new Result(false, code, message, field, null, 0, 0, 0, 0, 0, 0);
    }

    static Result parsed(Parsed p, String message) {
      return new Result(true, null, message, "", p, 0, 0, 0, 0, 0, 0);
    }

    static Result applied(
        Parsed p, String message, int routesAdded, int routesSkipped, int ridesImported, int aliasesImported, int aliasesSkipped) {
      return new Result(true, null, message, "", p, routesAdded, routesSkipped, ridesImported, aliasesImported, aliasesSkipped, 0);
    }

    static Result applied(
        Parsed p, String message, int routesAdded, int routesSkipped, int ridesImported, int aliasesImported, int aliasesSkipped, int historyImported) {
      return new Result(true, null, message, "", p, routesAdded, routesSkipped, ridesImported, aliasesImported, aliasesSkipped, historyImported);
    }
  }

  // ---------------------------------------------------------------- export

  /**
   * v0.1.8: 백업 내용 지문({@link #backupSignature})에 섞는 도메인 접두어. 같은 JSON 바이트가
   * 다른 용도로 해시돼도 이 백업 지문과 겹치지 않게 한다.
   */
  public static final String SIGNATURE_DOMAIN = "nextstop.backup.v1\n";

  /**
   * v0.1.8: 백업 내용의 SHA-256 지문 — 64자리 소문자 16진수.
   *
   * <p>정규 형식은 {@link #SIGNATURE_DOMAIN} + {@link #exportJson(List, List, List, long)}(시각 0 고정)이다.
   * {@code exportedAt}은 0으로 고정해 언제 백업하든 같은 내용이면 같은 지문이 나오고, 노선·구간·별칭의
   * 필드(메모·요금·경유지·즐겨찾기·마지막 탑승 시각·별칭 등) 중 하나라도 바뀌면 지문이 달라진다 —
   * 노선/즐겨찾기/최근/별칭 개수가 같아도 내용이 바뀐 백업을 {@link BackupStamp} 한 줄이
   * {@code 이후 변경됨 — 다시 백업하세요}로 감지한다. 빈 목록·null은 모두 같은 빈 백업 지문이다.
   *
   * <p>{@link #exportJson(List, List, List, long)}과 정확히 같은 항목·같은 순서를 해시하므로, 내보낸 JSON을
   * 그대로 다시 불러왔을 때의 내용과 지문이 일치한다.
   */
  public static String backupSignature(
      List<BusRoute> routes, List<RideBook.Ride> rides, List<RideBook.AliasEntry> aliases) {
    return backupSignature(routes, rides, aliases, Collections.<RideBook.HistoryEntry>emptyList());
  }

  /**
   * v0.1.14: 최근 하차 알림 기록까지 섞은 백업 내용 지문. 정규 형식은
   * {@link #SIGNATURE_DOMAIN} + {@link #exportJson(List, List, List, List, long)}(시각 0 고정)이다.
   * 기록이 추가·삭제되거나 소요 시간·제목이 바뀌면 지문이 달라진다.
   */
  public static String backupSignature(
      List<BusRoute> routes, List<RideBook.Ride> rides, List<RideBook.AliasEntry> aliases,
      List<RideBook.HistoryEntry> history) {
    String canonical = SIGNATURE_DOMAIN + exportJson(routes, rides, aliases, history, 0L);
    return AppUpdater.sha256Hex(canonical.getBytes(StandardCharsets.UTF_8));
  }

  /** v0.1.8: 지금 저장소(내 노선 · 즐겨찾기/최근 · 별칭 · v0.1.14 하차 기록) 전체의 백업 내용 지문. */
  public static String backupSignature(RouteStore routes, RideBook rides) {
    List<BusRoute> r = routes == null ? Collections.<BusRoute>emptyList() : routes.all();
    List<RideBook.Ride> b = rides == null ? Collections.<RideBook.Ride>emptyList() : rides.quickList();
    List<RideBook.AliasEntry> a = rides == null ? Collections.<RideBook.AliasEntry>emptyList() : rides.aliases();
    List<RideBook.HistoryEntry> h = rides == null ? Collections.<RideBook.HistoryEntry>emptyList() : rides.history();
    return backupSignature(r, b, a, h);
  }

  /** 저장소 전체를 JSON으로 내보낸다. 내보낼 것이 없어도 유효한 빈 백업을 만든다. */
  public static String exportJson(RouteStore routes, RideBook rides, long nowMs) {
    List<BusRoute> r = routes == null ? Collections.<BusRoute>emptyList() : routes.all();
    List<RideBook.Ride> b = rides == null ? Collections.<RideBook.Ride>emptyList() : rides.quickList();
    List<RideBook.AliasEntry> a = rides == null ? Collections.<RideBook.AliasEntry>emptyList() : rides.aliases();
    List<RideBook.HistoryEntry> h = rides == null ? Collections.<RideBook.HistoryEntry>emptyList() : rides.history();
    return exportJson(r, b, a, h, nowMs);
  }

  /** 목록으로 직접 내보낸다(테스트·도구용). v0.1.14: 하차 기록은 빈 목록으로 내보낸다. */
  public static String exportJson(
      List<BusRoute> routes, List<RideBook.Ride> rides, List<RideBook.AliasEntry> aliases, long nowMs) {
    return exportJson(routes, rides, aliases, Collections.<RideBook.HistoryEntry>emptyList(), nowMs);
  }

  /** 목록으로 직접 내보낸다(하차 기록 포함, 테스트·도구용). */
  public static String exportJson(
      List<BusRoute> routes, List<RideBook.Ride> rides, List<RideBook.AliasEntry> aliases,
      List<RideBook.HistoryEntry> history, long nowMs) {
    StringBuilder sb = new StringBuilder(512);
    sb.append("{\"app\":");
    quote(sb, APP_NAME);
    sb.append(",\"schema\":").append(SCHEMA_VERSION);
    sb.append(",\"exportedAt\":").append(Math.max(0L, nowMs));
    sb.append(",\"routes\":[");
    boolean first = true;
    if (routes != null) {
      for (BusRoute r : routes) {
        if (r == null) continue;
        if (!first) sb.append(',');
        first = false;
        sb.append("{\"id\":");
        quote(sb, r.id);
        sb.append(",\"region\":");
        quote(sb, r.region);
        sb.append(",\"routeNo\":");
        quote(sb, r.routeNo);
        sb.append(",\"routeType\":");
        quote(sb, r.routeType);
        sb.append(",\"boardingStop\":");
        quote(sb, r.boardingStop);
        sb.append(",\"targetStop\":");
        quote(sb, r.targetStop);
        sb.append(",\"keyStops\":[");
        for (int i = 0; i < r.keyStops.size(); i++) {
          if (i > 0) sb.append(',');
          quote(sb, r.keyStops.get(i));
        }
        sb.append("],\"estMinutes\":").append(r.estMinutes);
        sb.append(",\"alertBefore\":").append(r.alertBefore);
        sb.append(",\"fare\":");
        quote(sb, r.fare);
        sb.append(",\"note\":");
        quote(sb, r.note);
        sb.append(",\"curated\":").append(r.curated);
        sb.append('}');
      }
    }
    sb.append("],\"rides\":[");
    first = true;
    if (rides != null) {
      for (RideBook.Ride r : rides) {
        if (r == null) continue;
        if (!first) sb.append(',');
        first = false;
        sb.append("{\"lineId\":");
        quote(sb, r.lineId);
        sb.append(",\"from\":");
        quote(sb, r.from);
        sb.append(",\"to\":");
        quote(sb, r.to);
        sb.append(",\"pinned\":").append(r.pinned);
        sb.append(",\"lastAt\":").append(Math.max(0L, r.lastAt));
        sb.append('}');
      }
    }
    sb.append("],\"aliases\":[");
    first = true;
    if (aliases != null) {
      for (RideBook.AliasEntry a : aliases) {
        if (a == null) continue;
        if (!first) sb.append(',');
        first = false;
        sb.append("{\"lineId\":");
        quote(sb, a.lineId);
        sb.append(",\"from\":");
        quote(sb, a.from);
        sb.append(",\"to\":");
        quote(sb, a.to);
        sb.append(",\"alias\":");
        quote(sb, a.alias);
        sb.append('}');
      }
    }
    sb.append("],\"history\":[");
    first = true;
    if (history != null) {
      for (RideBook.HistoryEntry h : history) {
        if (h == null) continue;
        if (!first) sb.append(',');
        first = false;
        sb.append("{\"lineId\":");
        quote(sb, h.lineId);
        sb.append(",\"from\":");
        quote(sb, h.from);
        sb.append(",\"to\":");
        quote(sb, h.to);
        sb.append(",\"lineName\":");
        quote(sb, h.lineName);
        sb.append(",\"label\":");
        quote(sb, h.label);
        sb.append(",\"startedAt\":").append(Math.max(0L, h.startedAt));
        sb.append(",\"completedAt\":").append(Math.max(0L, h.completedAt));
        sb.append('}');
      }
    }
    sb.append("]}");
    return sb.toString();
  }

  private static void quote(StringBuilder sb, String s) {
    sb.append('"');
    if (s != null) {
      int n = s.length();
      for (int i = 0; i < n; i++) {
        char c = s.charAt(i);
        switch (c) {
          case '"':
            sb.append("\\\"");
            break;
          case '\\':
            sb.append("\\\\");
            break;
          case '\n':
            sb.append("\\n");
            break;
          case '\r':
            sb.append("\\r");
            break;
          case '\t':
            sb.append("\\t");
            break;
          case '\b':
            sb.append("\\b");
            break;
          case '\f':
            sb.append("\\f");
            break;
          case '\u2028':
            // v0.1.5: 줄 구분자·문단 구분자는 \\uXXXX 이스케이프로 내보낸다 — JSON은 허용하지만
            // JavaScript 문자열·일부 편집기에서 줄바꿈으로 바뀌어 백업 한 줄이 갈라지지 않게.
            sb.append("\\u2028");
            break;
          case '\u2029':
            sb.append("\\u2029");
            break;
          default:
            // v0.1.6: C1 제어 문자(U+007F–U+009F)도 역슬래시 u 이스케이프로 적는다 — 예전에는 0x20 미만만
            // 이스케이프해, 저장돼 있던 NEL(U+0085)·CSI(U+009B) 같은 글자가 내보내기 JSON에 그대로 나왔다.
            if (c < 0x20 || Character.isISOControl(c)) {
              sb.append(String.format(Locale.US, "\\u%04x", (int) c));
            } else if (Character.isHighSurrogate(c)) {
              if (i + 1 < n && Character.isLowSurrogate(s.charAt(i + 1))) {
                sb.append(c).append(s.charAt(++i));
              }
              // v0.1.0: 짝 없는 서로게이트는 내보내기에서도 버린다 — parse가 같은 규칙으로 지우므로
              // 내보내기→파싱→다시 내보내기가 첫 회차부터 바이트 단위로 같아지고(멱등),
              // 엄격한 UTF-8 인코더로도 항상 변환된다.
            } else if (Character.isLowSurrogate(c)) {
              // 짝 없는 낮은 서로게이트도 버린다.
            } else {
              sb.append(c);
            }
        }
      }
    }
    sb.append('"');
  }

  // ---------------------------------------------------------------- parse

  /**
   * 붙여넣은 JSON을 검증하고 {@link Parsed}로 만든다. 실패하면 ok=false와 상세 사유(code + message).
   * 개별 항목 오류(노선의 승차·하차 누락 등)는 건너뛰고 남은 것으로 진행한 뒤 message에 개수를 적는다.
   */
  public static Result parse(String raw) {
    if (raw == null) return Result.error("empty", "붙여넣은 내용이 비어 있습니다. [백업 복사]로 복사한 JSON을 붙여넣어 주세요.", "input");
    if (raw.length() > MAX_CHARS) return tooLarge(raw.length());
    String s = raw;
    if (!s.isEmpty() && s.charAt(0) == '\uFEFF') s = s.substring(1); // UTF-8 BOM
    s = trimJsonSpace(s);
    if (s.isEmpty()) return Result.error("empty", "붙여넣은 내용이 비어 있습니다. [백업 복사]로 복사한 JSON을 붙여넣어 주세요.", "input");

    Object root;
    try {
      root = new JsonReader(s).parseDocument();
    } catch (JsonError e) {
      return Result.error(
          "bad_json",
          "JSON 형식이 아닙니다 (" + e.getMessage() + "). 복사한 내용이 중간에 잘리지 않았는지 확인하세요.",
          "json");
    }
    if (!(root instanceof Map)) {
      return Result.error("bad_root", "백업 JSON의 최상위가 객체({ … })가 아닙니다. NextStop에서 [백업 복사]로 만든 JSON을 붙여넣어 주세요.", "root");
    }
    Map<?, ?> map = (Map<?, ?>) root;

    String app = text(map.get("app"));
    if (!APP_NAME.equals(app)) {
      if (app.isEmpty()) {
        return Result.error("wrong_app", "백업에 app 항목이 없습니다 — NextStop에서 [백업 복사]로 만든 JSON인지 확인하세요.", "app");
      }
      return Result.error(
          "wrong_app",
          "NextStop 백업이 아닙니다 (field app · app=" + cap(app, 32) + "). 다른 앱의 JSON을 붙여넣지 않았는지 확인하세요.",
          "app");
    }

    Object schemaRaw = map.get("schema");
    if (schemaRaw == null) {
      return Result.error("no_schema", "백업에 schema 버전이 없습니다 (field schema). NextStop에서 [백업 복사]로 만든 JSON을 붙여넣어 주세요.", "schema");
    }
    if (!(schemaRaw instanceof Number)) {
      return Result.error("bad_schema", "schema 값이 숫자가 아닙니다 (field schema · " + cap(text(schemaRaw), 24) + "). 백업 파일이 손상되었을 수 있습니다.", "schema");
    }
    long schemaLong = ((Number) schemaRaw).longValue();
    if (schemaLong > SCHEMA_VERSION) {
      return Result.error(
          "future_schema",
          "이 백업은 더 새 버전(schema " + schemaLong + " · field schema)에서 만들어졌습니다. NextStop을 최신 버전으로 업데이트한 뒤 복원하세요.",
          "schema");
    }
    if (schemaLong < 1 || schemaLong != ((Number) schemaRaw).doubleValue()) {
      return Result.error("bad_schema", "지원하지 않는 schema 값입니다 (field schema · schema=" + schemaLong + "). 현재 앱은 schema 1까지 복원할 수 있습니다.", "schema");
    }
    int schema = (int) schemaLong;

    // v0.1.11: 최상위 exportedAt은 숫자 또는 숫자 문자열만 받는다(객체·배열·불리언은 정확한 항목 이름으로 거절).
    Object exportedRaw = map.get("exportedAt");
    if (exportedRaw != null && !(exportedRaw instanceof Number || exportedRaw instanceof String)) {
      return badType("exportedAt", "숫자(또는 숫자 문자열)여야 합니다");
    }

    List<?> rawRoutes = listSection(map, "routes");
    if (rawRoutes == null) return Result.error("bad_section", "백업의 routes 항목이 배열이 아닙니다 (field routes). 백업 파일이 손상되었을 수 있습니다.", "routes");
    List<?> rawRides = listSection(map, "rides");
    if (rawRides == null) return Result.error("bad_section", "백업의 rides 항목이 배열이 아닙니다 (field rides). 백업 파일이 손상되었을 수 있습니다.", "rides");
    List<?> rawAliases = listSection(map, "aliases");
    if (rawAliases == null) return Result.error("bad_section", "백업의 aliases 항목이 배열이 아닙니다 (field aliases). 백업 파일이 손상되었을 수 있습니다.", "aliases");
    // v0.1.14: 하차 기록 섹션은 선택 — v0.1.13 이전 백업에는 없으므로 빈 목록으로 시작한다.
    List<?> rawHistory = listSection(map, "history");
    if (rawHistory == null) return Result.error("bad_section", "백업의 history 항목이 배열이 아닙니다 (field history). 백업 파일이 손상되었을 수 있습니다.", "history");

    List<BusRoute> routes = new ArrayList<>();
    int skipRoutes = 0;
    String firstReason = "";
    int routeIndex = 0;
    for (Object o : rawRoutes) {
      final String rp = "routes[" + routeIndex + "]";
      routeIndex++;
      if (routes.size() >= MAX_PARSED_ROUTES) {
        skipRoutes++;
        if (firstReason.isEmpty()) firstReason = "노선 항목이 너무 많아 " + MAX_PARSED_ROUTES + "개까지만 읽습니다";
        continue;
      }
      String reason = null;
      BusRoute r = null;
      if (!(o instanceof Map)) {
        reason = "노선 항목이 객체가 아닙니다";
      } else {
        Map<?, ?> m = (Map<?, ?>) o;
        // v0.1.11: 명시적 타입 검사 — 텍스트 항목은 문자열만, 숫자 항목은 숫자/숫자 문자열만 받는다.
        Result typeError = checkFieldTypes(m, rp, new String[] {"id", "region", "routeNo", "routeType", "boardingStop", "targetStop", "fare", "note"},
            new String[] {"estMinutes", "alertBefore"});
        if (typeError != null) return typeError;
        Object ks = m.get("keyStops");
        if (ks != null && !(ks instanceof List)) return badType(rp + ".keyStops", "배열이어야 합니다");
        if (ks instanceof List) {
          List<?> ksl = (List<?>) ks;
          for (int j = 0; j < ksl.size(); j++) {
            if (!(ksl.get(j) instanceof String)) return badType(rp + ".keyStops[" + j + "]", "문자열이어야 합니다");
          }
        }
        String boarding = cap(clean(m.get("boardingStop")).trim(), MAX_STOP);
        String target = cap(clean(m.get("targetStop")).trim(), MAX_STOP);
        if (boarding.isEmpty() || target.isEmpty()) {
          reason = "승차·하차 정류장이 비어 있습니다";
        } else if (boarding.equals(target)) {
          reason = "승차 정류장과 하차 정류장이 같습니다";
        } else {
          String id = clean(m.get("id")).trim();
          if (!isSafeId(id)) id = "";
          String region = cap(clean(m.get("region")).trim(), MAX_REGION);
          String routeNo = cap(clean(m.get("routeNo")).trim(), MAX_ROUTE_NO);
          String routeType = cap(clean(m.get("routeType")).trim(), MAX_ROUTE_TYPE);
          List<String> stops = new ArrayList<>();
          if (ks instanceof List) {
            for (Object so : (List<?>) ks) {
              String st = cap(clean(so).trim(), MAX_STOP);
              if (!st.isEmpty() && stops.size() < MAX_STOPS) stops.add(st);
            }
          }
          int minutes = intValue(m.get("estMinutes"), 20);
          int alert = intValue(m.get("alertBefore"), 0);
          String fare = cap(clean(m.get("fare")).trim(), MAX_FARE);
          String note = cap(clean(m.get("note")).trim(), MAX_NOTE);
          r = new BusRoute(id, region, routeNo, routeType, boarding, target, stops, minutes, alert, fare, note, false);
        }
      }
      if (r == null) {
        skipRoutes++;
        if (firstReason.isEmpty() && reason != null) firstReason = reason;
      } else {
        routes.add(r);
      }
    }

    List<RideBook.Ride> rides = new ArrayList<>();
    int skipRides = 0;
    int rideIndex = 0;
    for (Object o : rawRides) {
      final String rp = "rides[" + rideIndex + "]";
      rideIndex++;
      if (!(o instanceof Map)) {
        skipRides++;
        if (firstReason.isEmpty()) firstReason = "구간 항목이 객체가 아닙니다";
        continue;
      }
      Map<?, ?> m = (Map<?, ?>) o;
      Result typeError = checkFieldTypes(m, rp, new String[] {"lineId", "from", "to"}, new String[] {"lastAt"});
      if (typeError != null) return typeError;
      Object pinnedRaw = m.get("pinned");
      if (pinnedRaw != null && !(pinnedRaw instanceof String || pinnedRaw instanceof Number || pinnedRaw instanceof Boolean)) {
        return badType(rp + ".pinned", "true/false 여야 합니다");
      }
      String lineId = clean(m.get("lineId")).trim();
      String from = clean(m.get("from")).trim();
      String to = clean(m.get("to")).trim();
      boolean pinned = boolValue(m.get("pinned"), false);
      long lastAt = longValue(m.get("lastAt"), 0L);
      RideBook.Ride ride = new RideBook.Ride(lineId, from, to, pinned, lastAt);
      if (!ride.valid()) {
        skipRides++;
        if (firstReason.isEmpty()) firstReason = "구간의 노선·역을 찾을 수 없습니다";
        continue;
      }
      rides.add(ride);
    }

    List<RideBook.AliasEntry> aliases = new ArrayList<>();
    int skipAliases = 0;
    int aliasIndex = 0;
    for (Object o : rawAliases) {
      final String ap = "aliases[" + aliasIndex + "]";
      aliasIndex++;
      if (!(o instanceof Map)) {
        skipAliases++;
        if (firstReason.isEmpty()) firstReason = "별칭 항목이 객체가 아닙니다";
        continue;
      }
      Map<?, ?> m = (Map<?, ?>) o;
      Result typeError = checkFieldTypes(m, ap, new String[] {"lineId", "from", "to", "alias"}, new String[0]);
      if (typeError != null) return typeError;
      String lineId = clean(m.get("lineId")).trim();
      String from = clean(m.get("from")).trim();
      String to = clean(m.get("to")).trim();
      String alias = RideBook.sanitizeAlias(clean(m.get("alias")));
      RideBook.Ride ride = new RideBook.Ride(lineId, from, to, false, 0L);
      if (!ride.valid() || alias.isEmpty()) {
        skipAliases++;
        if (firstReason.isEmpty()) firstReason = alias.isEmpty() ? "별칭이 비어 있습니다" : "별칭의 노선·역을 찾을 수 없습니다";
        continue;
      }
      aliases.add(new RideBook.AliasEntry(ride.lineId, ride.from, ride.to, alias));
    }

    // v0.1.14: 하차 기록 — 노선·역이 유효한 지하철 구간이거나, 노선 정보 없는 일반(단축어) 기록.
    List<RideBook.HistoryEntry> history = new ArrayList<>();
    int skipHistory = 0;
    int historyIndex = 0;
    for (Object o : rawHistory) {
      final String hp = "history[" + historyIndex + "]";
      historyIndex++;
      if (history.size() >= MAX_PARSED_HISTORY) {
        skipHistory++;
        if (firstReason.isEmpty()) firstReason = "하차 기록이 너무 많아 " + MAX_PARSED_HISTORY + "개까지만 읽습니다";
        continue;
      }
      if (!(o instanceof Map)) {
        skipHistory++;
        if (firstReason.isEmpty()) firstReason = "하차 기록 항목이 객체가 아닙니다";
        continue;
      }
      Map<?, ?> m = (Map<?, ?>) o;
      Result typeError = checkFieldTypes(m, hp, new String[] {"lineId", "from", "to", "lineName", "label"},
          new String[] {"startedAt", "completedAt"});
      if (typeError != null) return typeError;
      String lineId = clean(m.get("lineId")).trim();
      String from = clean(m.get("from")).trim();
      String to = clean(m.get("to")).trim();
      String lineName = clean(m.get("lineName"));
      String label = clean(m.get("label"));
      long startedAt = longValue(m.get("startedAt"), 0L);
      long completedAt = longValue(m.get("completedAt"), 0L);
      RideBook.HistoryEntry entry =
          new RideBook.HistoryEntry(lineId, from, to, lineName, label, startedAt, completedAt);
      if (!entry.valid()) {
        skipHistory++;
        if (firstReason.isEmpty()) firstReason = "하차 기록의 노선·역·시각을 확인할 수 없습니다";
        continue;
      }
      history.add(entry);
    }

    Parsed parsed =
        new Parsed(
            schema,
            longValue(map.get("exportedAt"), 0L),
            routes,
            rides,
            aliases,
            history,
            skipRoutes,
            skipRides,
            skipAliases,
            skipHistory,
            firstReason);
    StringBuilder msg = new StringBuilder();
    msg.append("백업 확인 완료 — ").append(parsed.summary());
    if (parsed.skippedTotal() > 0) {
      msg.append(" · 형식이 맞지 않아 건너뜀: 노선 ").append(skipRoutes)
          .append(", 구간 ").append(skipRides)
          .append(", 별칭 ").append(skipAliases);
      if (skipHistory > 0) msg.append(", 기록 ").append(skipHistory);
      if (!firstReason.isEmpty()) msg.append(" (예: ").append(firstReason).append(")");
    }
    return Result.parsed(parsed, msg.toString());
  }

  /**
   * v0.1.11: 항목 하나의 필드 타입 검사 — {@code textFields}는 문자열(또는 없음/null)만, {@code numericFields}는
   * 숫자·숫자 문자열(또는 없음/null)만 받는다. 어긋나면 그 항목의 정확한 경로({@code routes[2].estMinutes})를
   * 담은 {@code bad_type} 오류를, 모두 맞으면 null을 돌려준다.
   */
  private static Result checkFieldTypes(Map<?, ?> m, String prefix, String[] textFields, String[] numericFields) {
    if (textFields != null) {
      for (String k : textFields) {
        Object v = m.get(k);
        if (v != null && !(v instanceof String)) return badType(prefix + "." + k, "문자열이어야 합니다");
      }
    }
    if (numericFields != null) {
      for (String k : numericFields) {
        Object v = m.get(k);
        if (v != null && !(v instanceof Number || v instanceof String)) return badType(prefix + "." + k, "숫자여야 합니다");
      }
    }
    return null;
  }

  /** v0.1.11: 필드 타입 위반 거절 — 실패 항목 경로와 사유를 함께 남긴다. */
  private static Result badType(String field, String reason) {
    return Result.error(
        "bad_type",
        "백업 항목 " + field + "의 값이 올바르지 않습니다 (" + reason + "). 백업 파일이 손상되었거나 손으로 고친 JSON입니다.",
        field);
  }

  private static Result invalidField(String field, String reason) {
    return Result.error(
        "invalid_entry",
        "백업 항목 " + field + "을(를) 복원할 수 없습니다 (" + reason + "). 아무것도 반영하지 않았습니다.",
        field);
  }

  private static int codePointLength(String s) {
    return s == null ? 0 : s.codePointCount(0, s.length());
  }

  private static Result tooLarge(int length) {
    return Result.error(
        "too_large",
        "백업 데이터가 너무 큽니다 (현재 "
            + String.format(Locale.US, "%,d", length)
            + "자 · 최대 "
            + String.format(Locale.US, "%,d", MAX_CHARS)
            + "자). 노선을 정리한 뒤 다시 백업하거나 JSON을 나눠 주세요.",
        "length");
  }

  /** 섹션이 없으면 빈 목록, 있으면 List만, 그 밖의 타입이면 null(오류). */
  private static List<?> listSection(Map<?, ?> map, String key) {
    Object v = map.get(key);
    if (v == null) return Collections.emptyList();
    if (v instanceof List) return (List<?>) v;
    return null;
  }

  private static String text(Object o) {
    if (o == null) return "";
    if (o instanceof String) return (String) o;
    if (o instanceof Number || o instanceof Boolean) return String.valueOf(o);
    return "";
  }

  /**
   * v0.1.5: 짝 없는 서로게이트를 버린 문자열(저장 UTF-8이 '?'로 바뀌며 깨지는 것을 막는다).
   * v0.1.3: 보이지 않는 제어 문자(\u0000–\u0008 · \u000B · \u000C · \u000E–\u001F · DEL)도 버린다.
   * 메모의 줄바꿈(\n)·캐리지리턴(\r)·탭(\t)은 글의 일부이므로 그대로 둔다(내보내기·되돌리기가 같은 글).
   * v0.1.5: U+2028(줄 구분자)·U+2029(문단 구분자)는 줄바꿈(\n)으로 정리한다 — 눈에 보이는 줄바꿈
   * 글자가 정류장 이름·메모에 그대로 남아 알림·한 줄 요약을 깨뜨리지 않게.
   * 가져온 정류장 이름·메모에 NUL 같은 제어 문자가 저장되어 알림·화면 문구를 깨뜨리지 않게 한다.
   */
  private static String clean(Object o) {
    return RouteCodec.stripLoneSurrogates(stripHiddenControls(text(o)));
  }

  /** v0.1.3: 줄바꿈·캐리지리턴·탭을 제외한 ISO 제어 문자와 U+FEFF(문서 중간 BOM)를 삭제한다. v0.1.5: U+2028/U+2029는 \n으로. */
  static String stripHiddenControls(String s) {
    if (s == null || s.isEmpty()) return "";
    boolean clean = true;
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      if (isHiddenControl(ch) || isLineSeparator(ch)) {
        clean = false;
        break;
      }
    }
    if (clean) return s;
    StringBuilder sb = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      if (isHiddenControl(ch)) continue;
      sb.append(isLineSeparator(ch) ? '\n' : ch);
    }
    return sb.toString();
  }

  /** v0.1.5: U+2028 LINE SEPARATOR · U+2029 PARAGRAPH SEPARATOR. */
  static boolean isLineSeparator(char c) {
    return c == '\u2028' || c == '\u2029';
  }

  private static boolean isHiddenControl(char c) {
    return (Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t') || c == '\uFEFF';
  }

  private static boolean boolValue(Object o, boolean fallback) {
    if (o instanceof Boolean) return (Boolean) o;
    if (o instanceof String) {
      String s = ((String) o).trim().toLowerCase(Locale.ROOT);
      if (s.equals("true") || s.equals("1")) return true;
      if (s.equals("false") || s.equals("0")) return false;
    }
    if (o instanceof Number) return ((Number) o).intValue() != 0;
    return fallback;
  }

  private static int intValue(Object o, int fallback) {
    long v = longValue(o, Long.MIN_VALUE);
    if (v == Long.MIN_VALUE) return fallback;
    if (v > Integer.MAX_VALUE) return Integer.MAX_VALUE;
    if (v < Integer.MIN_VALUE) return Integer.MIN_VALUE;
    return (int) v;
  }

  private static long longValue(Object o, long fallback) {
    if (o instanceof Number) {
      double d = ((Number) o).doubleValue();
      if (Double.isNaN(d) || Double.isInfinite(d)) return fallback;
      return (long) d;
    }
    if (o instanceof String) {
      // v0.1.5: 문자열 숫자는 0~9 ASCII 숫자만(맨 앞 '-' 허용). Long.parseLong이 받아 주던 앞의 '+'·
      // 전각 숫자("２０")·아랍어 숫자("٣٤")를 거절한다.
      String s = ((String) o).trim();
      int start = !s.isEmpty() && s.charAt(0) == '-' ? 1 : 0;
      if (start == s.length()) return fallback;
      for (int i = start; i < s.length(); i++) {
        char c = s.charAt(i);
        if (c < '0' || c > '9') return fallback;
      }
      try {
        return Long.parseLong(s);
      } catch (NumberFormatException ignored) {
      }
    }
    return fallback;
  }

  /** v0.1.5: JSON 공백(스페이스·탭·LF·CR·FF) + BOM + U+2028/U+2029. */
  private static boolean isJsonSpace(char c) {
    return c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\f' || c == '\uFEFF'
        || c == '\u2028' || c == '\u2029';
  }

  /** v0.1.5: 앞뒤의 JSON 공백(BOM·U+2028/U+2029 포함)을 잘라낸다. */
  private static String trimJsonSpace(String s) {
    int a = 0;
    int b = s.length();
    while (a < b && isJsonSpace(s.charAt(a))) a++;
    while (b > a && isJsonSpace(s.charAt(b - 1))) b--;
    return s.substring(a, b);
  }

  /**
   * 노선 id로 보존해도 되는지: 1~64자, ASCII 영문·숫자·-·_·. 만.
   * v0.1.3: 경로처럼 생긴 id는 폐기한다 — "." · ".." · ".hidden" · "a..b" · 끝이 "." 인 값과
   * 영문·숫자가 하나도 없는 값("-", "_", "._-")은 새 id로 바꾼다.
   */
  static boolean isSafeId(String id) {
    if (id == null || id.isEmpty() || id.length() > MAX_ID) return false;
    if (id.charAt(0) == '.' || id.charAt(id.length() - 1) == '.' || id.contains("..")) return false;
    boolean alnum = false;
    for (int i = 0; i < id.length(); i++) {
      char c = id.charAt(i);
      boolean letter = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
      boolean digit = c >= '0' && c <= '9';
      if (letter || digit) alnum = true;
      boolean ok = letter || digit || c == '-' || c == '_' || c == '.';
      if (!ok) return false;
    }
    return alnum;
  }

  /** 코드 포인트 경계를 지켜 max 글자 이하로 자른다. */
  private static String cap(String s, int max) {
    if (s == null) return "";
    if (s.length() <= max) return s;
    int cut = 0;
    int count = 0;
    int i = 0;
    while (i < s.length() && count < max) {
      int cp = s.codePointAt(i);
      int adv = Character.charCount(cp);
      cut = i + adv;
      i += adv;
      count++;
    }
    return s.substring(0, cut);
  }

  // ---------------------------------------------------------------- apply

  /**
   * 검증된 백업을 저장소에 반영한다. OVERWRITE는 지금 데이터를 지우고 백업 내용으로 바꾸고,
   * MERGE는 중복 노선을 건너뛰며 구간(고정 OR·최신 시각)·별칭을 합친다. 상한(노선 100개,
   * 최근 4 · 즐겨찾기 4, 별칭 16개)은 저장소 규칙을 그대로 따른다.
   */
  public static Result apply(Parsed parsed, Mode mode, RouteStore routeStore, RideBook rideBook) {
    if (parsed == null) return Result.error("no_data", "복원할 백업 데이터가 없습니다.", "parsed");
    if (routeStore == null || rideBook == null) return Result.error("no_target", "저장소를 열 수 없어 복원하지 못했습니다.", "store");
    // v0.1.11: 저장소를 건드리기 전에 Parsed 전체를 다시 검증한다(제로 부분 반영).
    Result invalid = validateForApply(parsed);
    if (invalid != null) return invalid;
    Mode m = mode == null ? Mode.MERGE : mode;

    int routesAdded = 0;
    int routesSkipped = 0;
    if (m == Mode.OVERWRITE) {
      for (BusRoute old : new ArrayList<>(routeStore.all())) routeStore.delete(old.id);
    }
    for (BusRoute r : parsed.routes) {
      if (routeStore.isFull()) {
        routesSkipped++;
        continue;
      }
      BusRoute added = routeStore.add(r.editableCopy());
      if (added != null) routesAdded++;
      else routesSkipped++; // 같은 노선이 이미 있음(MERGE) 또는 상한
    }

    int ridesImported = 0;
    int ridesSkipped = 0;
    int aliasesImported = 0;
    int aliasesSkipped = 0;
    int historyImported = 0;
    int historySkipped = 0;
    if (m == Mode.OVERWRITE) rideBook.clearAll();
    // v0.0.7: 같은 구간·별칭이 백업 안에 여러 번 나오면 "반영 개수"를 중복으로 세지 않고,
    // 상한 밖으로 밀려 사라진 항목은 건너뜀으로 센다.
    Set<String> appliedRides = new HashSet<>();
    for (RideBook.Ride r : parsed.rides) {
      if (rideBook.importRide(r.lineId, r.from, r.to, r.pinned, r.lastAt)) {
        if (appliedRides.add(r.key())) ridesImported++;
      } else {
        ridesSkipped++;
      }
    }
    Set<String> appliedAliases = new HashSet<>();
    for (RideBook.AliasEntry a : parsed.aliases) {
      if (rideBook.importAlias(a.lineId, a.from, a.to, a.alias)) {
        String key = new RideBook.Ride(a.lineId, a.from, a.to, false, 0L).key();
        if (appliedAliases.add(key)) aliasesImported++;
      } else {
        aliasesSkipped++;
      }
    }
    // v0.1.14: 하차 기록 — 같은 기록은 한 번만 세고, 최신 순 상한 밖으로 밀려 최종 목록에 남지 않은
    // 항목(뒤에 들어온 최신 기록 때문에 지워진 것 포함)은 건너뜀으로 센다.
    Set<String> appliedHistory = new HashSet<>();
    for (RideBook.HistoryEntry h : parsed.history) {
      if (h != null && rideBook.importHistory(
          h.lineId, h.from, h.to, h.lineName, h.label, h.startedAt, h.completedAt)) {
        appliedHistory.add(h.key());
      } else {
        historySkipped++;
      }
    }
    Set<String> historyLeft = new HashSet<>();
    for (RideBook.HistoryEntry h : rideBook.history()) historyLeft.add(h.key());
    for (String key : appliedHistory) {
      if (historyLeft.contains(key)) historyImported++;
      else historySkipped++;
    }

    StringBuilder msg = new StringBuilder();
    if (m == Mode.OVERWRITE) {
      msg.append("덮어쓰기 복원 완료 — 노선 ").append(routesAdded)
          .append("개 · 구간 ").append(ridesImported)
          .append("개 · 별칭 ").append(aliasesImported).append("개");
      if (historyImported > 0) msg.append(" · 기록 ").append(historyImported).append("개");
      // v0.0.7: 덮어쓰기에서도 백업 안의 중복·상한 초과로 버린 항목 수를 안내한다(조용히 사라지지 않게).
      if (routesSkipped + ridesSkipped + aliasesSkipped + historySkipped > 0) {
        msg.append(" · 건너뜀(중복·한도 초과): 노선 ").append(routesSkipped)
            .append(", 구간 ").append(ridesSkipped)
            .append(", 별칭 ").append(aliasesSkipped);
        if (historySkipped > 0) msg.append(", 기록 ").append(historySkipped);
      }
    } else {
      msg.append("합치기 복원 완료 — 노선 ").append(routesAdded).append("개 추가");
      if (routesSkipped > 0) msg.append("(중복·한도 초과 ").append(routesSkipped).append("개 건너뜀)");
      msg.append(" · 구간 ").append(ridesImported).append("개 반영 · 별칭 ").append(aliasesImported).append("개 반영");
      if (historyImported > 0) msg.append(" · 기록 ").append(historyImported).append("개 반영");
      if (ridesSkipped + aliasesSkipped + historySkipped > 0) {
        msg.append(" (건너뜀: 구간 ").append(ridesSkipped).append(", 별칭 ").append(aliasesSkipped);
        if (historySkipped > 0) msg.append(", 기록 ").append(historySkipped);
        msg.append(")");
      }
    }
    int parseSkipped = parsed.skippedTotal();
    if (parseSkipped > 0) {
      msg.append(" · 형식 오류로 건너뜀: 노선 ").append(parsed.skippedRoutes)
          .append(", 구간 ").append(parsed.skippedRides)
          .append(", 별칭 ").append(parsed.skippedAliases);
      if (parsed.skippedHistory > 0) msg.append(", 기록 ").append(parsed.skippedHistory);
      if (!parsed.firstSkipReason.isEmpty()) msg.append(" (예: ").append(parsed.firstSkipReason).append(")");
    }
    return Result.applied(
        parsed,
        msg.toString(),
        routesAdded,
        routesSkipped,
        ridesImported,
        aliasesImported,
        aliasesSkipped + ridesSkipped + parseSkipped,
        historyImported);
  }

  /**
   * v0.1.11: apply()가 저장소를 건드리기 전에 Parsed 전체를 다시 검증한다(제로 부분 반영).
   *
   * <p>노선은 승차·하차 정류장(비어 있지 않고 서로 다름) · 소요 시간 1~600 · 미리 알림 0~9 · 문자열
   * 길이 상한(번호 40 · 유형 30 · 정류장 80 · 경유 60개 · 요금 120 · 메모 500)을, 구간은
   * {@link RideBook.Ride#valid()}를, 별칭은 노선·역 유효성과 비지 않은 별칭을 확인한다. 하나라도
   * 어긋나면 첫 실패 항목의 정확한 경로({@code routes[3].boardingStop} …)와 사유를 담은
   * {@code invalid_entry} 결과를 돌려주고 저장소는 그대로 둔다.
   */
  public static Result validateForApply(Parsed parsed) {
    if (parsed == null) return Result.error("no_data", "복원할 백업 데이터가 없습니다.", "parsed");
    if (parsed.routes == null) return invalidField("routes", "노선 목록이 없습니다");
    if (parsed.rides == null) return invalidField("rides", "구간 목록이 없습니다");
    if (parsed.aliases == null) return invalidField("aliases", "별칭 목록이 없습니다");
    if (parsed.routes.size() > MAX_PARSED_ROUTES) {
      return invalidField("routes", "노선 항목이 너무 많습니다 (최대 " + MAX_PARSED_ROUTES + "개)");
    }
    for (int i = 0; i < parsed.routes.size(); i++) {
      BusRoute r = parsed.routes.get(i);
      String p = "routes[" + i + "]";
      if (r == null) return invalidField(p, "노선 항목이 비어 있습니다");
      if (r.boardingStop == null || r.boardingStop.trim().isEmpty()) return invalidField(p + ".boardingStop", "승차 정류장이 비어 있습니다");
      if (r.targetStop == null || r.targetStop.trim().isEmpty()) return invalidField(p + ".targetStop", "하차 정류장이 비어 있습니다");
      if (r.boardingStop.trim().equals(r.targetStop.trim())) return invalidField(p + ".targetStop", "승차 정류장과 하차 정류장이 같습니다");
      if (r.estMinutes < 1 || r.estMinutes > 600) return invalidField(p + ".estMinutes", "1~600분 범위를 벗어났습니다");
      if (r.alertBefore < 0 || r.alertBefore > 9) return invalidField(p + ".alertBefore", "0~9 범위를 벗어났습니다");
      if (!r.id.isEmpty() && !isSafeId(r.id)) return invalidField(p + ".id", "노선 id 형식이 올바르지 않습니다");
      if (codePointLength(r.id) > MAX_ID) return invalidField(p + ".id", "길이 상한을 넘었습니다");
      if (r.region == null || codePointLength(r.region) > MAX_REGION) return invalidField(p + ".region", "길이 상한을 넘었습니다");
      if (codePointLength(r.routeNo) > MAX_ROUTE_NO) return invalidField(p + ".routeNo", "길이 상한을 넘었습니다");
      if (codePointLength(r.routeType) > MAX_ROUTE_TYPE) return invalidField(p + ".routeType", "길이 상한을 넘었습니다");
      if (codePointLength(r.boardingStop) > MAX_STOP) return invalidField(p + ".boardingStop", "길이 상한을 넘었습니다");
      if (codePointLength(r.targetStop) > MAX_STOP) return invalidField(p + ".targetStop", "길이 상한을 넘었습니다");
      if (r.keyStops == null) return invalidField(p + ".keyStops", "경유 정류장 목록이 없습니다");
      if (r.keyStops.size() > MAX_STOPS) return invalidField(p + ".keyStops", "경유 정류장이 너무 많습니다");
      for (int j = 0; j < r.keyStops.size(); j++) {
        if (codePointLength(r.keyStops.get(j)) > MAX_STOP) return invalidField(p + ".keyStops[" + j + "]", "길이 상한을 넘었습니다");
      }
      if (codePointLength(r.fare) > MAX_FARE) return invalidField(p + ".fare", "길이 상한을 넘었습니다");
      if (codePointLength(r.note) > MAX_NOTE) return invalidField(p + ".note", "길이 상한을 넘었습니다");
    }
    for (int i = 0; i < parsed.rides.size(); i++) {
      RideBook.Ride r = parsed.rides.get(i);
      if (r == null || !r.valid()) return invalidField("rides[" + i + "]", "구간의 노선·역을 찾을 수 없습니다");
    }
    for (int i = 0; i < parsed.aliases.size(); i++) {
      RideBook.AliasEntry a = parsed.aliases.get(i);
      String p = "aliases[" + i + "]";
      if (a == null) return invalidField(p, "별칭 항목이 비어 있습니다");
      RideBook.Ride ride = new RideBook.Ride(a.lineId, a.from, a.to, false, 0L);
      if (!ride.valid()) return invalidField(p, "별칭의 노선·역을 찾을 수 없습니다");
      if (RideBook.sanitizeAlias(a.alias).isEmpty()) return invalidField(p + ".alias", "별칭이 비어 있습니다");
    }
    // v0.1.14: 하차 기록 — 개수 상한·시각 범위·라벨/노선명 길이·지하철 구간(또는 노선 없는 일반 기록)을 검사.
    if (parsed.history == null) return invalidField("history", "하차 기록 목록이 없습니다");
    if (parsed.history.size() > MAX_PARSED_HISTORY) {
      return invalidField("history", "하차 기록이 너무 많습니다 (최대 " + MAX_PARSED_HISTORY + "개)");
    }
    for (int i = 0; i < parsed.history.size(); i++) {
      RideBook.HistoryEntry h = parsed.history.get(i);
      String p = "history[" + i + "]";
      if (h == null) return invalidField(p, "하차 기록 항목이 비어 있습니다");
      if (h.completedAt < 1L || h.completedAt > RideBook.MAX_HISTORY_AT_MS) {
        return invalidField(p + ".completedAt", "완료 시각 범위를 벗어났습니다");
      }
      if (h.startedAt < 0L || h.startedAt > h.completedAt) {
        return invalidField(p + ".startedAt", "시작 시각이 완료 시각보다 늦습니다");
      }
      if (codePointLength(h.lineName) > RideBook.MAX_HISTORY_LINE) return invalidField(p + ".lineName", "길이 상한을 넘었습니다");
      if (codePointLength(h.label) > RideBook.MAX_HISTORY_LABEL) return invalidField(p + ".label", "길이 상한을 넘었습니다");
      if (h.lineId.isEmpty() && h.from.isEmpty() && h.to.isEmpty()) {
        if (h.label.isEmpty()) return invalidField(p + ".label", "하차 지점 이름이 비어 있습니다");
      } else if (!h.subway()) {
        return invalidField(p, "하차 기록의 노선·역을 찾을 수 없습니다");
      }
    }
    return null;
  }

  /** ASCII 16진수 한 글자(0-9a-fA-F)의 값, 아니면 -1. v0.1.0: \\u 이스케이프 검사용. */
  private static int hexDigit(char c) {
    if (c >= '0' && c <= '9') return c - '0';
    if (c >= 'a' && c <= 'f') return c - 'a' + 10;
    if (c >= 'A' && c <= 'F') return c - 'A' + 10;
    return -1;
  }

  // ---------------------------------------------------------------- minimal JSON reader

  /** 위치를 담은 JSON 구문 오류. */
  private static final class JsonError extends RuntimeException {
    JsonError(String message) {
      super(message);
    }
  }

  /** 최소 재귀 하강 JSON 읽기(객체 → LinkedHashMap, 배열 → ArrayList). 깊이 제한으로 스택 넘침을 막는다. */
  private static final class JsonReader {
    private static final int MAX_DEPTH = BackupCodec.MAX_DEPTH;
    private final String s;
    private int i;
    private int depth;

    JsonReader(String s) {
      this.s = s;
    }

    Object parseDocument() {
      Object v = value();
      ws();
      if (i != s.length()) throw fail("문서 끝에 예상치 못한 글자");
      return v;
    }

    private JsonError fail(String what) {
      int pos = Math.min(i, s.length());
      return new JsonError((pos + 1) + "번째 글자에서 " + what);
    }

    private void ws() {
      while (i < s.length()) {
        char c = s.charAt(i);
        if (isJsonSpace(c)) i++;
        else break;
      }
    }

    private Object value() {
      ws();
      if (i >= s.length()) throw fail("값이 끝났습니다");
      char c = s.charAt(i);
      switch (c) {
        case '{':
          return object();
        case '[':
          return array();
        case '"':
          return string();
        case 't':
          expect("true");
          return Boolean.TRUE;
        case 'f':
          expect("false");
          return Boolean.FALSE;
        case 'n':
          expect("null");
          return null;
        default:
          return number();
      }
    }

    private void expect(String word) {
      if (!s.startsWith(word, i)) throw fail("'" + word + "'가 필요합니다");
      i += word.length();
    }

    private Map<String, Object> object() {
      if (++depth > MAX_DEPTH) throw fail("중첩이 너무 깊습니다");
      Map<String, Object> map = new LinkedHashMap<>();
      i++; // {
      ws();
      if (i < s.length() && s.charAt(i) == '}') {
        i++;
        depth--;
        return map;
      }
      while (true) {
        ws();
        if (i >= s.length() || s.charAt(i) != '"') throw fail("키 이름이 와야 합니다");
        String key = string();
        ws();
        if (i >= s.length() || s.charAt(i) != ':') throw fail("':'가 필요합니다");
        i++;
        map.put(key, value());
        ws();
        if (i >= s.length()) throw fail("객체가 닫히지 않았습니다");
        char c = s.charAt(i++);
        if (c == '}') {
          depth--;
          return map;
        }
        if (c != ',') throw fail("',' 또는 '}'가 필요합니다");
      }
    }

    private List<Object> array() {
      if (++depth > MAX_DEPTH) throw fail("중첩이 너무 깊습니다");
      List<Object> list = new ArrayList<>();
      i++; // [
      ws();
      if (i < s.length() && s.charAt(i) == ']') {
        i++;
        depth--;
        return list;
      }
      while (true) {
        list.add(value());
        ws();
        if (i >= s.length()) throw fail("배열이 닫히지 않았습니다");
        char c = s.charAt(i++);
        if (c == ']') {
          depth--;
          return list;
        }
        if (c != ',') throw fail("',' 또는 ']'가 필요합니다");
      }
    }

    private String string() {
      StringBuilder sb = new StringBuilder();
      i++; // opening quote
      while (i < s.length()) {
        char c = s.charAt(i++);
        if (c == '"') return sb.toString();
        if (c != '\\') {
          if (c < 0x20) throw fail("문자열 안에 제어 문자가 있습니다");
          sb.append(c);
          continue;
        }
        if (i >= s.length()) throw fail("문자열 이스케이프가 잘렸습니다");
        char e = s.charAt(i++);
        switch (e) {
          case '"':
            sb.append('"');
            break;
          case '\\':
            sb.append('\\');
            break;
          case '/':
            sb.append('/');
            break;
          case 'b':
            sb.append('\b');
            break;
          case 'f':
            sb.append('\f');
            break;
          case 'n':
            sb.append('\n');
            break;
          case 'r':
            sb.append('\r');
            break;
          case 't':
            sb.append('\t');
            break;
          case 'u':
            if (i + 4 > s.length()) throw fail("\\u 이스케이프가 잘렸습니다");
            // v0.1.0: 정확히 4자리 ASCII 16진수만 허용한다. Integer.parseInt(..., 16)은 부호가 붙은
            // "\\u+123"·"\\u-123"과 전각 숫자까지 받아들여 다른 문자로 바꿔 버렸다.
            int code = 0;
            for (int k = 0; k < 4; k++) {
              int d = hexDigit(s.charAt(i + k));
              if (d < 0) throw fail("\\u 이스케이프가 잘못되었습니다");
              code = (code << 4) | d;
            }
            sb.append((char) code);
            i += 4;
            break;
          default:
            throw fail("알 수 없는 이스케이프 \\" + e);
        }
      }
      throw fail("문자열이 닫히지 않았습니다");
    }

    /**
     * v0.1.14: RFC 8259 §6 숫자 문법 그대로 읽는다 — {@code -? (0 | [1-9][0-9]*) (\.[0-9]+)? ([eE][+-]?[0-9]+)?}.
     * 예전에는 숫자 비슷한 글자를 모아 Long/Double 파서에 넘겨 {@code 01}·{@code -01}·{@code 1.}·{@code .5}
     * 같은 잘못된 JSON도 통과했다.
     */
    private Object number() {
      int start = i;
      if (i < s.length() && s.charAt(i) == '-') i++;
      if (i >= s.length()) throw fail("숫자 형식이 잘못되었습니다");
      char first = s.charAt(i);
      if (first == '0') {
        i++;
        if (i < s.length() && isAsciiDigit(s.charAt(i))) throw fail("숫자 형식이 잘못되었습니다");
      } else if (first >= '1' && first <= '9') {
        i++;
        while (i < s.length() && isAsciiDigit(s.charAt(i))) i++;
      } else {
        throw fail("숫자 형식이 잘못되었습니다");
      }
      boolean isInt = true;
      if (i < s.length() && s.charAt(i) == '.') {
        isInt = false;
        i++;
        if (i >= s.length() || !isAsciiDigit(s.charAt(i))) throw fail("숫자 형식이 잘못되었습니다");
        while (i < s.length() && isAsciiDigit(s.charAt(i))) i++;
      }
      if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
        isInt = false;
        i++;
        if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) i++;
        if (i >= s.length() || !isAsciiDigit(s.charAt(i))) throw fail("숫자 형식이 잘못되었습니다");
        while (i < s.length() && isAsciiDigit(s.charAt(i))) i++;
      }
      String n = s.substring(start, i);
      try {
        if (isInt) {
          return Long.valueOf(Long.parseLong(n));
        }
        double d = Double.parseDouble(n);
        if (Double.isNaN(d) || Double.isInfinite(d)) throw fail("숫자가 범위를 벗어났습니다");
        return Double.valueOf(d);
      } catch (NumberFormatException e) {
        throw fail("숫자 형식이 잘못되었습니다");
      }
    }

    private static boolean isAsciiDigit(char c) {
      return c >= '0' && c <= '9';
    }
  }
}
