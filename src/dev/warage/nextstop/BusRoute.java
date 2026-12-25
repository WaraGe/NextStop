// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 버스(부산·양산·시외) 노선 모델 (순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 저장·편집되는 버스 노선 한 개: 노선번호, 지역(부산/양산/시외), 승차·하차 정류장, 소요시간, 알림 설정. */
public final class BusRoute {
  public static final String REGION_BUSAN = "부산";
  public static final String REGION_YANGSAN = "양산";
  public static final String REGION_INTERCITY = "시외";
  public static final String[] REGIONS = {REGION_BUSAN, REGION_YANGSAN, REGION_INTERCITY};

  public final String id;
  public final String region; // 부산 / 양산 / 시외
  public final String routeNo; // 예: "1003", "17", "2100", "시외"
  public final String routeType; // 예: "간선", "급행", "일반", "직행좌석", "시외", "안내"
  public final String boardingStop;
  public final String targetStop;
  public final List<String> keyStops; // 경유 정류장(순서대로, 선택)
  public final int estMinutes; // 예상 소요 시간(분)
  public final int alertBefore; // 정류장 "N개 전" 미리 알림 (0 = 설정값 사용)
  public final String fare; // 요금 안내 문자열(선택)
  public final String note; // 검증·주의 문구
  public final boolean curated; // 대표 예시(내장) 여부

  public BusRoute(
      String id,
      String region,
      String routeNo,
      String routeType,
      String boardingStop,
      String targetStop,
      List<String> keyStops,
      int estMinutes,
      int alertBefore,
      String fare,
      String note) {
    this(id, region, routeNo, routeType, boardingStop, targetStop, keyStops, estMinutes, alertBefore, fare, note, true);
  }

  public BusRoute(
      String id,
      String region,
      String routeNo,
      String routeType,
      String boardingStop,
      String targetStop,
      List<String> keyStops,
      int estMinutes,
      int alertBefore,
      String fare,
      String note,
      boolean curated) {
    this.id = RouteCodec.stripLoneSurrogates(id == null ? "" : id);
    this.region = normalizeRegion(region);
    this.routeNo = RouteCodec.stripLoneSurrogates(routeNo == null ? "" : routeNo).trim();
    this.routeType = RouteCodec.stripLoneSurrogates(routeType == null ? "" : routeType).trim();
    this.boardingStop = RouteCodec.stripLoneSurrogates(boardingStop == null ? "" : boardingStop).trim();
    this.targetStop = RouteCodec.stripLoneSurrogates(targetStop == null ? "" : targetStop).trim();
    List<String> cleanStops = new ArrayList<>();
    if (keyStops != null) {
      for (String s : keyStops) cleanStops.add(RouteCodec.stripLoneSurrogates(s == null ? "" : s));
    }
    this.keyStops = Collections.unmodifiableList(cleanStops);
    this.estMinutes = Math.max(1, Math.min(600, estMinutes));
    this.alertBefore = Math.max(0, Math.min(9, alertBefore));
    this.fare = RouteCodec.stripLoneSurrogates(fare == null ? "" : fare).trim();
    this.note = RouteCodec.stripLoneSurrogates(note == null ? "" : note).trim();
    this.curated = curated;
  }

  /** 모르는 지역 값은 부산으로 본다. */
  public static String normalizeRegion(String region) {
    if (region == null) return REGION_BUSAN;
    String r = region.trim();
    if (REGION_YANGSAN.equals(r) || REGION_INTERCITY.equals(r)) return r;
    if ("intercity".equalsIgnoreCase(r) || "시외버스".equals(r)) return REGION_INTERCITY;
    if ("yangsan".equalsIgnoreCase(r)) return REGION_YANGSAN;
    return REGION_BUSAN;
  }

  /** 경유 정류장 목록에서 승차↔하차 사이 정류장 수(모르면 0). */
  public int stopsBetween() {
    return MetroData.indexDistance(keyStops, boardingStop, targetStop);
  }

  public String title() {
    return boardingStop + " → " + targetStop;
  }

  /** "부산 · 간선 1003" 같은 한 줄 배지. 시외 노선은 "시외 일반 통도사(하북)"처럼 지역 "시외"를 유형 앞에 둔다. */
  public String badge() {
    StringBuilder sb = new StringBuilder();
    if (!REGION_INTERCITY.equals(region)) sb.append(region).append(" · ");
    if (!routeType.isEmpty()) sb.append(routeType);
    if (!routeNo.isEmpty()) {
      if (sb.length() > 0) sb.append(' ');
      sb.append(routeNo);
    }
    return sb.toString();
  }

  public String durationText() {
    return "예상 " + estMinutes + "분";
  }

  /**
   * v0.0.2: 1탭 반대 방향(출발 ↔ 도착)을 허용할 수 있는 노선인지.
   *
   * <p>부산·양산 시내버스는 왕복 운행이 같은 노선 번호로 확인된 방향 대칭 노선이라 반대 방향을
   * 쓸 수 있다. 반면 시외버스는 방향별 시간표·승차 위치가 달라(예: 노포 → 석계 24회) 검증되지
   * 않은 반대 방향을 만들어 내지 않도록 버튼을 두지 않는다. 참고 안내 카드(유형 "안내")도 제외.
   */
  public boolean canReverse() {
    if (REGION_INTERCITY.equals(region)) return false;
    if ("안내".equals(routeType)) return false;
    if (boardingStop.isEmpty() || targetStop.isEmpty() || boardingStop.equals(targetStop)) return false;
    return true;
  }

  /**
   * 출발 ↔ 도착을 바꾼 반대 방향 사본. 경유 정류장 순서도 뒤집어 {@link #stopsBetween()}이 같은
   * 정거장 수를 내게 한다. 저장하지 않는 임시 사본이며(같은 id) 하차 카운트다운 시작에만 쓴다.
   */
  public BusRoute reversed() {
    List<String> rev = new ArrayList<>(keyStops);
    Collections.reverse(rev);
    return new BusRoute(
        id, region, routeNo, routeType, targetStop, boardingStop, rev, estMinutes, alertBefore,
        fare, note, curated);
  }

  /** 같은 내용인지(복제 방지용). */
  public boolean sameRouteAs(BusRoute other) {
    if (other == null) return false;
    return region.equals(other.region)
        && routeNo.equals(other.routeNo)
        && boardingStop.equals(other.boardingStop)
        && targetStop.equals(other.targetStop);
  }

  public BusRoute withId(String newId) {
    return new BusRoute(
        newId, region, routeNo, routeType, boardingStop, targetStop, keyStops, estMinutes,
        alertBefore, fare, note, curated);
  }

  public BusRoute editableCopy() {
    return new BusRoute(
        id, region, routeNo, routeType, boardingStop, targetStop, keyStops, estMinutes,
        alertBefore, fare, note, false);
  }
}
