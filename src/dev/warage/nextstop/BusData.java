// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 대표 버스 노선(부산·양산·시외) 내장 목록.
// 모든 항목은 2026-12-26 공개 자료로 확인한 대표 예시(curated)이며, 사용자가 자유롭게 추가·수정할 수 있다.
// 출처는 docs/SOURCES.md 참고.
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class BusData {
  private BusData() {}

  public static final String VERIFIED_ON = "2026-12-26";

  private static List<String> stops(String... s) {
    return Arrays.asList(s);
  }

  private static final List<BusRoute> CURATED =
      Collections.unmodifiableList(
          Arrays.asList(
              // ------------------------------------------------------------ 부산 시내버스
              new BusRoute(
                  "c-busan-1003",
                  BusRoute.REGION_BUSAN,
                  "1003",
                  "간선",
                  "해운대해수욕장",
                  "부산역",
                  stops(
                      "기장교리", "기장시장", "송정해수욕장", "해운대해수욕장", "수영역",
                      "경성대·부경대역", "부산진역", "부산역", "남포동", "부산대학병원"),
                  25,
                  1,
                  "카드 1,600원~ (부산 시내버스 거리요금)",
                  "기장교리 ↔ 부산대학병원(110개 정류소, 배차 10~15분). 부산광역시 목록·정류소 순서 기준. 소요 시간은 예상치입니다."),
              new BusRoute(
                  "c-busan-1002",
                  BusRoute.REGION_BUSAN,
                  "1002",
                  "급행",
                  "부산종합터미널·노포역",
                  "센텀시티역",
                  stops(
                      "용당공영차고지", "서창동행정복지센터", "덕계상설시장", "부산종합터미널·노포역",
                      "금정구청", "부곡시장", "온천장역", "동래시장", "해운대경찰서", "센텀시티역",
                      "센텀파크"),
                  35,
                  1,
                  "",
                  "웅상(용당) ↔ 해운대구문화복합센터(센텀파크) · 107개 정류소 · 배차 12~19분. 노포역에서 센텀·해운대 방면."),
              new BusRoute(
                  "c-busan-148",
                  BusRoute.REGION_BUSAN,
                  "148",
                  "간선",
                  "부산종합터미널·노포역",
                  "덕천역",
                  stops(
                      "금정공영차고지", "부산종합터미널·노포역", "범어사역", "구서역", "부곡시장",
                      "동래시장", "미남역", "만덕역", "덕천역", "구포역", "모라역"),
                  35,
                  1,
                  "",
                  "금정공영차고지 ↔ 모라주공 · 114개 정류소 · 배차 9~11분. 노포에서 구포·모라 방면."),
              new BusRoute(
                  "c-busan-57",
                  BusRoute.REGION_BUSAN,
                  "57",
                  "간선",
                  "동래역",
                  "서면",
                  stops(
                      "사직동", "부산의료원", "사직야구장", "미남역", "동래역", "동래시장",
                      "배산역", "양정역", "부전역", "서면", "범내골", "부산진시장"),
                  20,
                  1,
                  "",
                  "사직동 ↔ 부산진시장 · 배차 8~9분. 동래에서 서면·부산진시장 방면."),
              new BusRoute(
                  "c-busan-88",
                  BusRoute.REGION_BUSAN,
                  "88",
                  "간선",
                  "부산역",
                  "서면역",
                  stops(
                      "태종대", "동삼시장", "영도구청", "부산역", "부산진역", "서면역",
                      "부산진구청", "당감시장", "은하수공원"),
                  12,
                  1,
                  "",
                  "태종대 ↔ 은하수공원(당감주공) · 118개 정류소. 영도·부산역에서 서면·당감 방면."),
              new BusRoute(
                  "c-busan-101",
                  BusRoute.REGION_BUSAN,
                  "101",
                  "간선",
                  "부산역",
                  "대연역",
                  stops(
                      "태종대", "영도구청", "부산대교", "부산역", "부산진시장", "문현교차로",
                      "대연역", "감만동"),
                  15,
                  1,
                  "",
                  "태종대 ↔ 감만동 · 배차 12~13분. 부산역에서 문현·대연 방면."),

              // ------------------------------------------------------------ 양산 시내버스
              new BusRoute(
                  "c-yangsan-17",
                  BusRoute.REGION_YANGSAN,
                  "17",
                  "일반",
                  "양산시외버스터미널",
                  "부산종합버스터미널(노포역)",
                  stops(
                      "증산차고지", "증산역", "양산부산대병원", "양산시외버스터미널", "양산역",
                      "양산시청", "사송", "부산종합버스터미널(노포역)"),
                  28,
                  1,
                  "",
                  "17·17-1번(증산 ↔ 노포역). 노포→양산시외버스터미널 약 28~29분. 17번은 1일 4회 운행(17-1 병행)이니 양산시 버스정보에서 시각을 확인하세요."),
              new BusRoute(
                  "c-yangsan-2100",
                  BusRoute.REGION_YANGSAN,
                  "2100",
                  "직행좌석",
                  "부산종합터미널(노포역)",
                  "덕계상설시장",
                  stops(
                      "부산종합터미널(노포역)", "창기마을", "덕계상설시장", "덕계사거리",
                      "양산성모병원", "서창동행정복지센터", "용당마을", "웅촌", "울주군청",
                      "울산시외버스터미널"),
                  25,
                  1,
                  "부산–양산 구간 2,050원 (카드, 2025-08 기준)",
                  "2300번 공동배차(평일 10~15분) · 노포역 ↔ 울산시외버스터미널 50~80분. 구 부산–울산 시외버스에서 전환된 직행좌석 노선."),
              new BusRoute(
                  "c-yangsan-58",
                  BusRoute.REGION_YANGSAN,
                  "58",
                  "일반",
                  "부산종합터미널(노포역)",
                  "덕계상설시장",
                  stops(
                      "용당차고지", "서창동행정복지센터", "명동마을", "덕계사거리", "덕계상설시장",
                      "창기마을", "부산종합터미널(노포역)", "범어사역", "구서역", "금정구청",
                      "금정세무서"),
                  20,
                  1,
                  "",
                  "용당차고지 ↔ 금정세무서 · 96개 정류소. 웅상(서창·덕계)에서 노포역·금정구청 방면."),
              new BusRoute(
                  "c-yangsan-60",
                  BusRoute.REGION_YANGSAN,
                  "60",
                  "일반",
                  "부산종합터미널(노포역)",
                  "명동마을",
                  stops(
                      "웅상공영차고지", "서창중학교", "명동마을", "덕계(두산위브)", "부산종합터미널(노포역)"),
                  20,
                  1,
                  "",
                  "용당차고지 ↔ 부산종합터미널(노포역) · 배차 25~40분(평일)/42~56분(주말). 통신사로를 지나 노포역까지 빠르게 갑니다."),

              // ------------------------------------------------------------ 시외버스 (노포 ↔ 양산·해운대·울산)
              new BusRoute(
                  "c-intercity-seokgye",
                  BusRoute.REGION_INTERCITY,
                  "석계(하북)",
                  "시외 일반",
                  "부산종합버스터미널(노포)",
                  "석계(경남)",
                  stops("부산종합버스터미널(노포)", "석계(경남)"),
                  14,
                  1,
                  "일반 1,900원",
                  "노포에서 양산(하북면)으로 들어가는 시외버스. 하루 24회 06:20~21:30 (2026-12-16 시간표). 언양 방면 차량이 석계를 경유합니다."),
              new BusRoute(
                  "c-intercity-tongdosa",
                  BusRoute.REGION_INTERCITY,
                  "통도사(하북)",
                  "시외 일반",
                  "부산종합버스터미널(노포)",
                  "통도사신평버스터미널",
                  stops("부산종합버스터미널(노포)", "석계(경남)", "통도사신평버스터미널", "언양방면"),
                  25,
                  1,
                  "일반 3,000원 (언양까지 4,600원)",
                  "노포 → 통도사신평(양산 하북면) 25분, 하루 24회 06:20~21:30. 언양행은 40분·4,600원 (2026-12-16 시간표 기준)."),
              new BusRoute(
                  "c-intercity-haeundae",
                  BusRoute.REGION_INTERCITY,
                  "해운대",
                  "시외 우등",
                  "양산시외버스터미널",
                  "부산해운대",
                  stops("양산시외버스터미널", "부산해운대"),
                  50,
                  1,
                  "약 5,000~5,200원 (우등)",
                  "하루 3회 (11:20·16:20·21:20, 2026-10~12 기준) · 약 50분. 양산에서 부산으로 가는 시외버스는 해운대행만 있습니다."),
              new BusRoute(
                  "c-intercity-ulsan",
                  BusRoute.REGION_INTERCITY,
                  "울산",
                  "시외 일반·우등",
                  "양산시외버스터미널",
                  "울산시외버스터미널",
                  stops("양산시외버스터미널", "울산신복", "울산공업탑", "울산시외버스터미널"),
                  60,
                  1,
                  "일반 4,800~5,300원 · 우등 6,300~6,800원",
                  "하루 33회 06:30~22:40 · 약 1시간 (2026-10~12 기준)."),
              new BusRoute(
                  "c-intercity-nopo-yangsan-info",
                  BusRoute.REGION_INTERCITY,
                  "",
                  "안내",
                  "부산종합버스터미널(노포역)",
                  "양산시외버스터미널",
                  stops("부산종합버스터미널(노포역)", "양산시외버스터미널"),
                  28,
                  1,
                  "",
                  "노포 ↔ 양산시내 직통 시외버스는 2026-12 기준 운행하지 않습니다. 대신 양산 17번(노포역↔양산시외버스터미널, 약 28분)을 타거나, 2026-12-31 개통 예정인 양산선(노포↔양산중앙)을 이용하세요.")));
  ;

  /** 대표 예시 노선 전체(읽기 전용). */
  public static List<BusRoute> curated() {
    return CURATED;
  }

  /** 지역 필터: null 또는 "전체"면 전체, 아니면 부산/양산/시외만. */
  public static List<BusRoute> curatedByRegion(String region) {
    if (region == null || region.isEmpty() || "전체".equals(region)) return CURATED;
    String r = BusRoute.normalizeRegion(region);
    List<BusRoute> out = new ArrayList<>();
    for (BusRoute route : CURATED) if (route.region.equals(r)) out.add(route);
    return out;
  }

  public static BusRoute curatedById(String id) {
    if (id == null) return null;
    for (BusRoute r : CURATED) if (r.id.equals(id)) return r;
    return null;
  }

  /** 노선번호로 대표 노선 찾기(예: "1002"). 없으면 null. */
  public static BusRoute curatedByNo(String routeNo) {
    if (routeNo == null) return null;
    for (BusRoute r : CURATED) if (r.routeNo.equals(routeNo.trim())) return r;
    return null;
  }

  /**
   * v0.0.3: 지역 필터 + 검색어로 대표 노선을 찾는다. 검색어는 노선 번호·유형·승차/하차/경유
   * 정류장·요금·메모 어디에든 부분 일치(대소문자 무시). 빈 검색어면 {@link #curatedByRegion}과 같다.
   */
  public static List<BusRoute> search(String region, String query) {
    List<BusRoute> base = curatedByRegion(region);
    String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    if (q.isEmpty()) return base;
    List<BusRoute> out = new ArrayList<>();
    for (BusRoute r : base) if (matches(r, q)) out.add(r);
    return out;
  }

  /** 대표 노선 한 개가 검색어(소문자 정규화)를 포함하는지. */
  public static boolean matches(BusRoute r, String q) {
    if (r == null) return false;
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    if (needle.isEmpty()) return true;
    StringBuilder hay = new StringBuilder();
    hay.append(r.routeNo).append(' ')
        .append(r.routeType).append(' ')
        .append(r.badge()).append(' ')
        .append(r.boardingStop).append(' ')
        .append(r.targetStop).append(' ')
        .append(r.fare).append(' ')
        .append(r.note);
    for (String s : r.keyStops) hay.append(' ').append(s);
    return hay.toString().toLowerCase(Locale.ROOT).contains(needle);
  }
}
