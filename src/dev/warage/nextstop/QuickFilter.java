// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.0.8 — 최근·즐겨찾기 구간과 저장 버스 노선의 빠른 검색·필터 (순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * v0.0.8: 빠른 시작(지하철 최근 탑승·★즐겨찾기)과 내 노선(저장 버스)의 부분 일치 검색·필터.
 *
 * <p>규칙:
 * <ul>
 *   <li>검색어·대상 문자열 모두 NFC로 정규화하고 영문은 대소문자를 무시한다(한글은 NFC/NFD 차이를
 *       흡수해 분해형 입력도 같은 역·별칭에 일치한다).
 *   <li>검색어를 공백으로 나눈 <b>모든 토큰</b>이 대상의 어느 필드에든 부분 일치하면 맞는다
 *       (예: {@code "1호선 노포"}). 검색어가 비어 있으면 모두 맞는다.
 *   <li>지하철 구간: 별칭 · 출발역 · 도착역 · {@code 출발 → 도착} · 노선 이름 · 노선 짧은 이름.
 *   <li>버스 노선: 지역 · 노선 번호 · 유형 · 배지 · 승차/하차 정류장 · {@code 승차 → 하차} ·
 *       경유 정류장 · 요금 · 메모.
 *   <li>빠른 시작 범위 필터: {@link #SCOPE_ALL} 전체 · {@link #SCOPE_PINNED} ★ 즐겨찾기 ·
 *       {@link #SCOPE_RECENT} 최근(고정 안 한 구간). 입력 순서(고정 먼저 · 최신순)를 그대로 지킨다.
 * </ul>
 */
public final class QuickFilter {
  private QuickFilter() {}

  public static final String SCOPE_ALL = "all";
  public static final String SCOPE_PINNED = "pinned";
  public static final String SCOPE_RECENT = "recent";

  /** 알 수 없는 범위 값은 전체로 본다. */
  public static String normalizeScope(String scope) {
    if (SCOPE_PINNED.equals(scope)) return SCOPE_PINNED;
    if (SCOPE_RECENT.equals(scope)) return SCOPE_RECENT;
    return SCOPE_ALL;
  }

  /** 범위 칩 이름. */
  public static String scopeLabel(String scope) {
    String s = normalizeScope(scope);
    if (SCOPE_PINNED.equals(s)) return "★ 즐겨찾기";
    if (SCOPE_RECENT.equals(s)) return "최근";
    return "전체";
  }

  /**
   * v0.1.11: 지금 범위가 더 이상 존재하지 않을 때(마지막 ★고정을 해제해 고정 구간이 없거나, 최근만
   * 남아 고정 안 한 구간이 없을 때) 전체로 되돌린다. 그대로 두면 범위 칩이 보이지 않는 채 목록이
   * 비어 "이 범위에 보여 줄 구간이 없습니다"만 남았다.
   */
  public static String reconcileScope(String scope, boolean hasPinned, boolean hasUnpinned) {
    String s = normalizeScope(scope);
    if (SCOPE_PINNED.equals(s) && !hasPinned) return SCOPE_ALL;
    if (SCOPE_RECENT.equals(s) && !hasUnpinned) return SCOPE_ALL;
    return s;
  }

  /** 검색어 정규화: NFC + 앞뒤 공백 제거 + 소문자. null은 "". v0.1.14: 전각 공백(U+3000)·NBSP 등 유니코드 공백도 앞뒤에서 자른다. */
  public static String normalizeQuery(String query) {
    if (query == null) return "";
    return stripQuerySpace(Normalizer.normalize(query, Normalizer.Form.NFC)).toLowerCase(Locale.ROOT);
  }

  /**
   * v0.1.14: 검색어 공백 — ASCII 공백·줄바꿈뿐 아니라 유니코드 공백(전각 공백 U+3000 · NBSP U+00A0 ·
   * U+2028/U+2029 등)도 구분자로 본다. 예전에는 NBSP만 특별 취급해 "서면\u3000노포"처럼 전각 공백으로
   * 구분한 검색이 한 토큰이 되어 아무것도 찾지 못했고, 앞뒤 전각 공백도 `String.trim()`이 자르지 못했다.
   */
  private static boolean isQuerySpace(char c) {
    return c == ' ' || c == '\t' || c == '\n' || c == '\r' || Character.isWhitespace(c) || Character.isSpaceChar(c);
  }

  private static String stripQuerySpace(String s) {
    int a = 0;
    int b = s.length();
    while (a < b && isQuerySpace(s.charAt(a))) a++;
    while (b > a && isQuerySpace(s.charAt(b - 1))) b--;
    return s.substring(a, b);
  }

  /** 검색어를 공백 단위 토큰으로 나눈다. 빈 검색어면 길이 0. */
  public static String[] tokens(String query) {
    String q = normalizeQuery(query);
    if (q.isEmpty()) return new String[0];
    List<String> out = new ArrayList<>();
    int start = -1;
    for (int i = 0; i <= q.length(); i++) {
      char c = i < q.length() ? q.charAt(i) : ' ';
      boolean ws = isQuerySpace(c);
      if (ws) {
        if (start >= 0) {
          out.add(q.substring(start, i));
          start = -1;
        }
      } else if (start < 0) {
        start = i;
      }
    }
    return out.toArray(new String[0]);
  }

  private static String fold(String value) {
    if (value == null || value.isEmpty()) return "";
    return Normalizer.normalize(value, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
  }

  /** 토큰 전부가 하나의 문자열(필드들을 줄바꿈으로 이은 것)에 부분 일치하는지. 토큰이 없으면 true. */
  private static boolean matchesTokens(String[] toks, String... fields) {
    if (toks == null || toks.length == 0) return true;
    StringBuilder hay = new StringBuilder();
    if (fields != null) {
      for (String f : fields) {
        if (f == null || f.isEmpty()) continue;
        if (hay.length() > 0) hay.append('\n');
        hay.append(fold(f));
      }
    }
    if (hay.length() == 0) return false;
    String text = hay.toString();
    for (String t : toks) {
      if (t.isEmpty()) continue;
      if (!text.contains(t)) return false;
    }
    return true;
  }

  /** 지하철 구간 하나가 검색어의 모든 토큰에 맞는지(별칭·역 이름·노선 이름 부분 일치). */
  public static boolean matchesRide(RideBook.Ride ride, String alias, String query) {
    return matchesRideTokens(ride, alias, tokens(query));
  }

  private static boolean matchesRideTokens(RideBook.Ride ride, String alias, String[] toks) {
    if (ride == null) return false;
    MetroData.Line line = ride.line();
    return matchesTokens(
        toks,
        alias,
        ride.from,
        ride.to,
        ride.title(),
        line == null ? "" : line.name,
        line == null ? "" : line.shortName);
  }

  /** 버스 노선 하나가 검색어의 모든 토큰에 맞는지(번호·정류장·유형·요금·메모 부분 일치). */
  public static boolean matchesRoute(BusRoute route, String query) {
    return matchesRouteTokens(route, tokens(query));
  }

  private static boolean matchesRouteTokens(BusRoute route, String[] toks) {
    if (route == null) return false;
    List<String> fields = new ArrayList<>();
    fields.add(route.region);
    fields.add(route.routeNo);
    fields.add(route.routeType);
    fields.add(route.badge());
    fields.add(route.boardingStop);
    fields.add(route.targetStop);
    fields.add(route.title());
    fields.add(route.fare);
    fields.add(route.note);
    if (route.keyStops != null) {
      for (String s : route.keyStops) fields.add(s);
    }
    return matchesTokens(toks, fields.toArray(new String[0]));
  }

  /**
   * 빠른 시작 목록에서 검색어와 범위(전체/★즐겨찾기/최근)에 맞는 구간만 원래 순서대로 돌려준다.
   * {@code source}가 null이면 빈 목록. 별칭은 {@code book}에서 읽는다.
   */
  public static List<RideBook.Ride> filterRides(
      List<RideBook.Ride> source, RideBook book, String query, String scope) {
    List<RideBook.Ride> out = new ArrayList<>();
    if (source == null) return Collections.unmodifiableList(out);
    String sc = normalizeScope(scope);
    String[] toks = tokens(query);
    for (RideBook.Ride r : source) {
      if (r == null) continue;
      if (SCOPE_PINNED.equals(sc) && !r.pinned) continue;
      if (SCOPE_RECENT.equals(sc) && r.pinned) continue;
      String alias = book == null ? "" : book.alias(r.lineId, r.from, r.to);
      if (matchesRideTokens(r, alias, toks)) out.add(r);
    }
    return Collections.unmodifiableList(out);
  }

  /** 저장 노선 목록에서 검색어에 맞는 노선만 원래 순서대로 돌려준다. */
  public static List<BusRoute> filterRoutes(List<BusRoute> source, String query) {
    List<BusRoute> out = new ArrayList<>();
    if (source == null) return Collections.unmodifiableList(out);
    String[] toks = tokens(query);
    for (BusRoute r : source) {
      if (matchesRouteTokens(r, toks)) out.add(r);
    }
    return Collections.unmodifiableList(out);
  }
}
