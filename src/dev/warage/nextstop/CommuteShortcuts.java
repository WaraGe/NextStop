// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.14 — 출퇴근/귀가 원탭 바로가기 규칙(별칭·즐겨찾기 상위 2개) · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v0.1.14: 지하철 탭 맨 위 한 줄 컴팩트 영역의 "원탭 출퇴근" 바로가기를 고르는 규칙.
 *
 * <p>이미 저장된 빠른 시작 목록({@link RideBook#quickList()} — ★즐겨찾기 먼저, 그다음 최근 순)에서
 * 최대 {@value #MAX_SHORTCUTS}개를 고른다. 우선순위:
 * <ol>
 *   <li><b>출퇴근 별칭</b>: 별칭이 {@code 출근}·{@code 퇴근}·{@code 귀가}·{@code 등교}·{@code 하교}·{@code 복귀}
 *       중 하나를 담고 있는 구간(예: "출근길", "귀가" → 먼저 보이는 1탭 버튼).</li>
 *   <li><b>★ 즐겨찾기</b>(최신 순) 상위.</li>
 *   <li>그래도 모자라면 <b>최근 탑승</b>(최신 순).</li>
 * </ol>
 * 기록이 없으면 빈 목록(영역 자체를 그리지 않는다 — 메인 화면을 어지럽히지 않는다).
 *
 * <p>버튼 글자는 별칭이 있으면 별칭(예: "출근"), 없으면 {@code 서면 → 노포}다.
 */
public final class CommuteShortcuts {
  private CommuteShortcuts() {}

  /** 한 줄에 보여 줄 원탭 바로가기 최대 개수. */
  public static final int MAX_SHORTCUTS = 2;

  /** 출퇴근으로 보는 별칭 낱말들. */
  public static final String[] COMMUTE_WORDS = {"출근", "퇴근", "귀가", "등교", "하교", "복귀"};

  /** 별칭이 출퇴근 낱말을 담고 있는지(앞뒤 공백 무시, 대소문자 무관). */
  public static boolean isCommuteAlias(String alias) {
    if (alias == null) return false;
    String a = alias.trim();
    if (a.isEmpty()) return false;
    for (String w : COMMUTE_WORDS) {
      if (a.contains(w)) return true;
    }
    return false;
  }

  /**
   * 원탭 바로가기로 보여 줄 구간(최대 {@value #MAX_SHORTCUTS}개). {@code book}이 null이면 빈 목록.
   * 노선·역이 유효하지 않은 구간은 건너뛴다(빠른 시작 목록은 이미 유효하지만 방어).
   */
  public static List<RideBook.Ride> picks(RideBook book) {
    if (book == null) return Collections.emptyList();
    List<RideBook.Ride> all = book.quickList();
    Map<String, RideBook.Ride> out = new LinkedHashMap<>();
    for (RideBook.Ride r : all) {
      if (r == null || !r.valid()) continue;
      if (isCommuteAlias(book.alias(r.lineId, r.from, r.to))) out.put(r.key(), r);
    }
    for (RideBook.Ride r : all) {
      if (r == null || !r.valid()) continue;
      if (r.pinned) out.put(r.key(), r);
    }
    for (RideBook.Ride r : all) {
      if (r == null || !r.valid()) continue;
      if (!out.containsKey(r.key())) out.putIfAbsent(r.key(), r);
    }
    List<RideBook.Ride> list = new ArrayList<>(out.values());
    if (list.size() > MAX_SHORTCUTS) list = new ArrayList<>(list.subList(0, MAX_SHORTCUTS));
    return Collections.unmodifiableList(list);
  }

  /** 바로가기 버튼 글자: 별칭이 있으면 별칭, 없으면 "승차역 → 하차역". */
  public static String label(RideBook.Ride ride, String alias) {
    if (ride == null) return "";
    String a = alias == null ? "" : alias.trim();
    return a.isEmpty() ? ride.title() : a;
  }

  /** TalkBack용 설명: "출근 · 1호선 서면 → 노포 하차 알림 바로 시작". */
  public static String description(RideBook.Ride ride, String alias, String lineShortName) {
    if (ride == null) return "";
    String lbl = label(ride, alias);
    String ln = lineShortName == null ? "" : lineShortName.trim();
    String route = ride.title();
    StringBuilder sb = new StringBuilder(lbl);
    if (!ln.isEmpty()) sb.append(" · ").append(ln);
    if (!lbl.equals(route)) sb.append(" ").append(route);
    sb.append(" 하차 알림 바로 시작");
    return sb.toString();
  }
}
