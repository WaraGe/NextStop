// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 부산·양산 도시철도 노선/역 데이터 (순수 Java, Android 의존 없음).
// 자동 생성: tools/gen_metro.py + tools/data/stations.json (생성 규칙은 docs/SOURCES.md 참고).
// 역 목록 출처: 한국어 위키백과 각 노선 문서의 역 목록 표
//   (부산 도시철도 1~4호선, 동해선 광역전철, 부산-김해 경전철, 양산 도시철도) — 2026-12-26 조회.
// 양산선(노포~북정 7역)과 2호선 양산중앙 연장은 2026-12-31 개통 예정
//   (부산교통공사·부산시 발표, 연합뉴스 2026-12-11 / 뉴시스·부산일보 2026-12-24).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MetroData {
  private MetroData() {}

  /** 도시철도 한 역. prevKm은 앞 역에서 온 역간 거리(km, 첫 역은 -1), cumKm은 기점부터 누적 거리(km). */
  public static final class Station {
    public final String no;
    public final String name;
    public final double prevKm;
    public final double cumKm;
    public final String region; // 부산 / 양산 / 울산 / 김해
    public final String[] transfers;
    public final String status; // null이면 영업 중, 아니면 "개통 예정" 등

    public Station(String no, String name, double prevKm, double cumKm, String region, String[] transfers, String status) {
      this.no = no;
      this.name = name;
      this.prevKm = prevKm;
      this.cumKm = cumKm;
      this.region = region;
      this.transfers = transfers == null ? new String[0] : transfers;
      this.status = status;
    }

    public boolean isYangsan() { return "양산".equals(region); }

    public boolean openingSoon() { return status != null && !status.isEmpty(); }

    public String transferText() { return transfers.length == 0 ? "" : String.join("·", transfers); }
  }

  /** 노선 한 개와 역 목록(기점→종점 순). kmPerMin은 이 노선의 평균 표정 속도(km/분). */
  public static final class Line {
    public final String id;
    public final String shortName;
    public final String name;
    public final String range;
    public final String status; // null이면 운행 중
    public final String note;
    public final double kmPerMin;
    public final Station[] stations;

    public Line(String id, String shortName, String name, String range, String status, String note, Station[] stations) {
      this(id, shortName, name, range, status, note, KM_PER_MIN, stations);
    }

    public Line(String id, String shortName, String name, String range, String status, String note, double kmPerMin, Station[] stations) {
      this.id = id;
      this.shortName = shortName;
      this.name = name;
      this.range = range;
      this.status = status;
      this.note = note;
      this.kmPerMin = kmPerMin > 0 ? kmPerMin : KM_PER_MIN;
      this.stations = stations;
    }

    public boolean openingSoon() { return status != null && !status.isEmpty(); }

    public int indexOf(String stationName) {
      if (stationName == null) return -1;
      for (int i = 0; i < stations.length; i++) if (stations[i].name.equals(stationName)) return i;
      return -1;
    }

    public int yangsanCount() {
      int n = 0;
      for (Station s : stations) if (s.isYangsan()) n++;
      return n;
    }
  }

  /** 검색 결과 한 줄(노선 + 역 인덱스). */
  public static final class Hit {
    public final Line line;
    public final int index;
    public final Station station;
    Hit(Line line, int index, Station station) { this.line = line; this.index = index; this.station = station; }
  }

  /** 승차역에서 하차역까지의 구간 요약(노선 안에서의 방향은 자동으로 정해진다). */
  public static final class Trip {
    public final Line line;
    public final int from;
    public final int to;
    public final int stops;
    public final double km;
    public final int estMinutes;
    public final String label;
    Trip(Line line, int from, int to, int stops, double km, int estMinutes, String label) {
      this.line = line; this.from = from; this.to = to; this.stops = stops;
      this.km = km; this.estMinutes = estMinutes; this.label = label;
    }
  }

  /**
   * 기본 예상 표정 속도(km/분). v0.0.3부터 노선마다 {@link Line#kmPerMin}을 쓴다.
   * (1호선 0.52 · 2호선 0.51 · 3호선 0.50 · 4호선 0.52 · 동해선 0.84 · 김해경전철 0.60 · 양산선 0.50)
   */
  public static final double KM_PER_MIN = 0.55;

  /** 노선별 표정 속도로 예상 소요 시간(분)을 계산한다. 거리 0 이하는 최소 2분. */
  public static int estimateMinutes(Line line, double km) {
    if (km <= 0) return 2;
    double speed = line != null && line.kmPerMin > 0 ? line.kmPerMin : KM_PER_MIN;
    return Math.max(2, (int) Math.round(km / speed));
  }

  /** 기본 속도(0.55 km/분)로 계산한 예상 소요 시간(분). 노선을 모를 때 쓴다. */
  public static int estimateMinutes(double km) {
    return estimateMinutes(null, km);
  }

  /** 화면 문구용 노선 표정 속도("0.52" 형식). */
  public static String speedText(Line line) {
    double speed = line != null && line.kmPerMin > 0 ? line.kmPerMin : KM_PER_MIN;
    return String.format(Locale.US, "%.2f", speed);
  }

  // ---- 부산 도시철도 1호선 · 다대포해수욕장 ↔ 노포 · 40개 역
  private static final Station[] ST_1 = {
    new Station("095", "다대포해수욕장", -1.0d, 0.0d, "부산", new String[]{}, null),
    new Station("096", "다대포항", 1.6d, 1.6d, "부산", new String[]{}, null),
    new Station("097", "낫개", 1.3d, 2.9d, "부산", new String[]{}, null),
    new Station("098", "신장림", 1.1d, 3.7d, "부산", new String[]{}, null),
    new Station("099", "장림", 0.8d, 4.8d, "부산", new String[]{}, null),
    new Station("100", "동매", 1.5d, 6.3d, "부산", new String[]{}, null),
    new Station("101", "신평", 1.6d, 7.9d, "부산", new String[]{}, null),
    new Station("102", "하단", 1.6d, 9.5d, "부산", new String[]{}, null),
    new Station("103", "당리", 0.8d, 10.3d, "부산", new String[]{}, null),
    new Station("104", "사하", 0.9d, 11.2d, "부산", new String[]{}, null),
    new Station("105", "괴정", 0.9d, 12.1d, "부산", new String[]{}, null),
    new Station("106", "대티", 0.8d, 12.9d, "부산", new String[]{}, null),
    new Station("107", "서대신", 1.4d, 14.3d, "부산", new String[]{}, null),
    new Station("108", "동대신", 0.7d, 15.0d, "부산", new String[]{}, null),
    new Station("109", "토성", 1.2d, 16.2d, "부산", new String[]{}, null),
    new Station("110", "자갈치", 1.0d, 17.2d, "부산", new String[]{}, null),
    new Station("111", "남포", 0.7d, 17.9d, "부산", new String[]{}, null),
    new Station("112", "중앙", 0.9d, 18.8d, "부산", new String[]{}, null),
    new Station("113", "부산역", 1.1d, 19.9d, "부산", new String[]{}, null),
    new Station("114", "초량", 0.8d, 20.7d, "부산", new String[]{}, null),
    new Station("115", "부산진", 0.8d, 21.5d, "부산", new String[]{}, null),
    new Station("116", "좌천", 1.0d, 22.5d, "부산", new String[]{}, null),
    new Station("117", "범일", 0.9d, 23.4d, "부산", new String[]{}, null),
    new Station("118", "범내골", 0.8d, 24.2d, "부산", new String[]{}, null),
    new Station("119", "서면", 1.2d, 25.4d, "부산", new String[]{"2호선",}, null),
    new Station("120", "부전", 0.6d, 26.0d, "부산", new String[]{"동해선",}, null),
    new Station("121", "양정", 1.4d, 27.4d, "부산", new String[]{}, null),
    new Station("122", "시청", 0.8d, 28.2d, "부산", new String[]{}, null),
    new Station("123", "연산", 0.9d, 29.1d, "부산", new String[]{"3호선",}, null),
    new Station("124", "교대", 1.0d, 30.1d, "부산", new String[]{"동해선",}, null),
    new Station("125", "동래", 1.2d, 31.3d, "부산", new String[]{"4호선",}, null),
    new Station("126", "명륜", 0.8d, 32.1d, "부산", new String[]{}, null),
    new Station("127", "온천장", 1.0d, 33.1d, "부산", new String[]{}, null),
    new Station("128", "부산대", 1.1d, 34.2d, "부산", new String[]{}, null),
    new Station("129", "장전", 1.0d, 35.2d, "부산", new String[]{}, null),
    new Station("130", "구서", 1.1d, 36.3d, "부산", new String[]{}, null),
    new Station("131", "두실", 1.0d, 37.3d, "부산", new String[]{}, null),
    new Station("132", "남산", 1.0d, 38.3d, "부산", new String[]{}, null),
    new Station("133", "범어사", 0.9d, 39.2d, "부산", new String[]{}, null),
    new Station("134", "노포", 1.2d, 40.4d, "부산", new String[]{"양산선",}, null),
  };

  public static final Line LINE_1 = new Line("1", "1호선", "부산 도시철도 1호선", "다대포해수욕장 ↔ 노포", null, "다대포해수욕장 ↔ 노포 · 40개 역 · 노포에서 양산선(2026-12-31 개통 예정) 환승", 0.52d, ST_1);

  // ---- 부산 도시철도 2호선 · 장산 ↔ 양산 · 44개 역
  private static final Station[] ST_2 = {
    new Station("201", "장산", -1.0d, 0.0d, "부산", new String[]{}, null),
    new Station("202", "중동", 0.9d, 0.9d, "부산", new String[]{}, null),
    new Station("203", "해운대", 0.9d, 1.8d, "부산", new String[]{}, null),
    new Station("204", "동백", 1.2d, 3.0d, "부산", new String[]{}, null),
    new Station("205", "벡스코", 1.1d, 4.1d, "부산", new String[]{"동해선",}, null),
    new Station("206", "센텀시티", 0.8d, 4.9d, "부산", new String[]{}, null),
    new Station("207", "민락", 1.0d, 5.9d, "부산", new String[]{}, null),
    new Station("208", "수영", 0.9d, 6.8d, "부산", new String[]{"3호선",}, null),
    new Station("209", "광안", 0.9d, 7.7d, "부산", new String[]{}, null),
    new Station("210", "금련산", 0.9d, 8.6d, "부산", new String[]{}, null),
    new Station("211", "남천", 0.9d, 9.5d, "부산", new String[]{}, null),
    new Station("212", "경성대·부경대", 0.8d, 10.3d, "부산", new String[]{}, null),
    new Station("213", "대연", 0.9d, 11.2d, "부산", new String[]{}, null),
    new Station("214", "못골", 0.7d, 11.9d, "부산", new String[]{}, null),
    new Station("215", "지게골", 0.9d, 12.8d, "부산", new String[]{}, null),
    new Station("216", "문현", 0.8d, 13.6d, "부산", new String[]{}, null),
    new Station("217", "국제금융센터·부산은행", 0.8d, 14.4d, "부산", new String[]{}, null),
    new Station("218", "전포", 0.8d, 15.2d, "부산", new String[]{}, null),
    new Station("219", "서면", 1.1d, 16.3d, "부산", new String[]{"1호선",}, null),
    new Station("220", "부암", 0.8d, 17.1d, "부산", new String[]{}, null),
    new Station("221", "가야", 0.7d, 17.8d, "부산", new String[]{}, null),
    new Station("222", "동의대", 0.9d, 18.7d, "부산", new String[]{}, null),
    new Station("223", "개금", 1.1d, 19.8d, "부산", new String[]{}, null),
    new Station("224", "냉정", 0.8d, 20.6d, "부산", new String[]{}, null),
    new Station("225", "주례", 0.9d, 21.5d, "부산", new String[]{}, null),
    new Station("226", "감전", 1.2d, 22.7d, "부산", new String[]{}, null),
    new Station("227", "사상", 1.1d, 23.8d, "부산", new String[]{"김해경전철",}, null),
    new Station("228", "덕포", 1.2d, 25.0d, "부산", new String[]{}, null),
    new Station("229", "모덕", 0.8d, 25.8d, "부산", new String[]{}, null),
    new Station("230", "모라", 1.0d, 26.8d, "부산", new String[]{}, null),
    new Station("231", "구남", 1.1d, 27.9d, "부산", new String[]{}, null),
    new Station("232", "구명", 0.7d, 28.6d, "부산", new String[]{}, null),
    new Station("233", "덕천", 1.2d, 29.8d, "부산", new String[]{"3호선",}, null),
    new Station("234", "수정", 1.5d, 31.3d, "부산", new String[]{}, null),
    new Station("235", "화명", 1.5d, 32.8d, "부산", new String[]{}, null),
    new Station("236", "율리", 1.2d, 34.0d, "부산", new String[]{}, null),
    new Station("237", "동원", 1.5d, 35.5d, "부산", new String[]{}, null),
    new Station("238", "금곡", 1.0d, 36.5d, "부산", new String[]{}, null),
    new Station("239", "호포", 1.5d, 38.0d, "양산", new String[]{}, null),
    new Station("240", "증산", 3.5d, 41.5d, "양산", new String[]{}, null),
    new Station("241", "부산대양산캠퍼스", 1.0d, 42.5d, "양산", new String[]{}, null),
    new Station("242", "남양산", 1.1d, 43.6d, "양산", new String[]{}, null),
    new Station("243", "양산", 1.6d, 45.2d, "양산", new String[]{}, null),
    new Station("244", "양산중앙", 0.9d, 46.1d, "양산", new String[]{"양산선",}, "개통 예정"),
  };

  public static final Line LINE_2 = new Line("2", "2호선", "부산 도시철도 2호선", "장산 ↔ 양산", null, "장산 ↔ 양산 · 43개 역 (+ 양산중앙 2026-12-31 개통 예정) · 호포~양산 6개 역이 양산시 · 양산중앙에서 양산선 환승", 0.51d, ST_2);

  // ---- 부산 도시철도 3호선 · 수영 ↔ 대저 · 17개 역
  private static final Station[] ST_3 = {
    new Station("301", "수영", -1.0d, 0.0d, "부산", new String[]{"2호선",}, null),
    new Station("302", "망미", 1.0d, 1.0d, "부산", new String[]{}, null),
    new Station("303", "배산", 1.2d, 2.2d, "부산", new String[]{}, null),
    new Station("304", "물만골", 1.1d, 3.3d, "부산", new String[]{}, null),
    new Station("305", "연산", 1.1d, 4.4d, "부산", new String[]{"1호선",}, null),
    new Station("306", "거제", 0.7d, 5.1d, "부산", new String[]{"동해선",}, null),
    new Station("307", "종합운동장", 0.7d, 5.8d, "부산", new String[]{}, null),
    new Station("308", "사직", 0.8d, 6.6d, "부산", new String[]{}, null),
    new Station("309", "미남", 0.8d, 7.4d, "부산", new String[]{"4호선",}, null),
    new Station("310", "만덕", 3.3d, 10.7d, "부산", new String[]{}, null),
    new Station("311", "남산정", 1.1d, 11.8d, "부산", new String[]{}, null),
    new Station("312", "숙등", 1.0d, 12.8d, "부산", new String[]{}, null),
    new Station("313", "덕천", 0.7d, 13.5d, "부산", new String[]{"2호선",}, null),
    new Station("314", "구포", 1.1d, 14.6d, "부산", new String[]{}, null),
    new Station("315", "강서구청", 1.6d, 16.2d, "부산", new String[]{}, null),
    new Station("316", "체육공원", 1.1d, 17.3d, "부산", new String[]{}, null),
    new Station("317", "대저", 0.8d, 18.1d, "부산", new String[]{"김해경전철",}, null),
  };

  public static final Line LINE_3 = new Line("3", "3호선", "부산 도시철도 3호선", "수영 ↔ 대저", null, "수영 ↔ 대저 · 17개 역 · 수영(2)·연산(1)·거제(동해선)·미남(4)·덕천(2)·대저(김해경전철) 환승", 0.50d, ST_3);

  // ---- 부산 도시철도 4호선 · 미남 ↔ 안평 · 14개 역
  private static final Station[] ST_4 = {
    new Station("401", "미남", -1.0d, 0.0d, "부산", new String[]{"3호선",}, null),
    new Station("402", "동래", 1.0d, 1.0d, "부산", new String[]{"1호선",}, null),
    new Station("403", "수안", 0.7d, 1.7d, "부산", new String[]{}, null),
    new Station("404", "낙민", 0.7d, 2.4d, "부산", new String[]{}, null),
    new Station("405", "충렬사", 0.7d, 3.1d, "부산", new String[]{}, null),
    new Station("406", "명장", 0.7d, 3.8d, "부산", new String[]{}, null),
    new Station("407", "서동", 1.0d, 4.8d, "부산", new String[]{}, null),
    new Station("408", "금사", 0.8d, 5.6d, "부산", new String[]{}, null),
    new Station("409", "반여농산물시장", 0.8d, 6.4d, "부산", new String[]{}, null),
    new Station("410", "석대", 1.2d, 7.6d, "부산", new String[]{}, null),
    new Station("411", "영산대", 1.4d, 9.0d, "부산", new String[]{}, null),
    new Station("412", "윗반송", 1.1d, 10.1d, "부산", new String[]{}, null),
    new Station("413", "고촌", 0.8d, 10.9d, "부산", new String[]{}, null),
    new Station("414", "안평", 1.1d, 12.0d, "부산", new String[]{}, null),
  };

  public static final Line LINE_4 = new Line("4", "4호선", "부산 도시철도 4호선", "미남 ↔ 안평", null, "미남 ↔ 안평 · 14개 역 · 미남(3)·동래(1) 환승", 0.52d, ST_4);

  // ---- 동해선 광역전철 · 부전 ↔ 태화강 · 23개 역
  private static final Station[] ST_5 = {
    new Station("K110", "부전", 0.0d, 0.0d, "부산", new String[]{"1호선",}, null),
    new Station("K111", "거제해맞이", 2.3d, 2.3d, "부산", new String[]{}, null),
    new Station("K112", "거제", 1.0d, 3.3d, "부산", new String[]{"3호선",}, null),
    new Station("K113", "교대", 0.7d, 4.0d, "부산", new String[]{"1호선",}, null),
    new Station("K114", "동래", 1.2d, 5.2d, "부산", new String[]{}, null),
    new Station("K115", "안락", 0.9d, 6.1d, "부산", new String[]{}, null),
    new Station("K116", "부산원동", 1.3d, 7.4d, "부산", new String[]{}, null),
    new Station("K117", "재송", 1.0d, 8.4d, "부산", new String[]{}, null),
    new Station("K118", "센텀", 1.0d, 9.4d, "부산", new String[]{}, null),
    new Station("K119", "벡스코", 1.4d, 10.8d, "부산", new String[]{"2호선",}, null),
    new Station("K120", "신해운대", 4.5d, 15.3d, "부산", new String[]{}, null),
    new Station("K121", "송정", 2.9d, 18.2d, "부산", new String[]{}, null),
    new Station("K122", "오시리아", 1.1d, 19.3d, "부산", new String[]{}, null),
    new Station("K123", "기장", 5.7d, 25.0d, "부산", new String[]{}, null),
    new Station("K124", "일광", 3.0d, 28.0d, "부산", new String[]{}, null),
    new Station("K125", "좌천", 5.3d, 33.3d, "부산", new String[]{}, null),
    new Station("K126", "월내", 3.4d, 36.7d, "부산", new String[]{}, null),
    new Station("K127", "서생", 2.5d, 39.2d, "울산", new String[]{}, null),
    new Station("K128", "남창", 8.4d, 47.6d, "울산", new String[]{}, null),
    new Station("K129", "망양", 4.4d, 52.0d, "울산", new String[]{}, null),
    new Station("K130", "덕하", 4.5d, 56.5d, "울산", new String[]{}, null),
    new Station("K131", "개운포", 2.4d, 58.9d, "울산", new String[]{}, null),
    new Station("K132", "태화강", 4.9d, 63.8d, "울산", new String[]{}, null),
  };

  public static final Line LINE_5 = new Line("donghae", "동해선", "동해선 광역전철", "부전 ↔ 태화강", null, "부전 ↔ 태화강 · 23개 역 (부산 17 · 울산 6) · 부전(1)·교대(1)·거제(3)·벡스코(2) 환승 · 전 구간 약 76분", 0.84d, ST_5);

  // ---- 부산-김해 경전철 · 사상 ↔ 가야대 · 21개 역
  private static final Station[] ST_6 = {
    new Station("1", "사상", -1.0d, 0.0d, "부산", new String[]{"2호선",}, null),
    new Station("2", "괘법르네시떼", 0.8d, 0.8d, "부산", new String[]{}, null),
    new Station("3", "서부산유통지구", 2.3d, 3.1d, "부산", new String[]{}, null),
    new Station("4", "공항", 0.9d, 4.0d, "부산", new String[]{}, null),
    new Station("5", "덕두", 1.3d, 5.3d, "부산", new String[]{}, null),
    new Station("6", "등구", 1.9d, 7.2d, "부산", new String[]{}, null),
    new Station("7", "대저", 2.0d, 9.2d, "부산", new String[]{"3호선",}, null),
    new Station("8", "평강", 1.0d, 10.2d, "부산", new String[]{}, null),
    new Station("9", "대사", 1.2d, 11.4d, "부산", new String[]{}, null),
    new Station("10", "불암", 1.1d, 12.5d, "김해", new String[]{}, null),
    new Station("11", "지내", 0.7d, 13.2d, "김해", new String[]{}, null),
    new Station("12", "김해대학", 0.8d, 14.0d, "김해", new String[]{}, null),
    new Station("13", "인제대", 1.3d, 15.3d, "김해", new String[]{}, null),
    new Station("14", "김해시청", 1.0d, 16.3d, "김해", new String[]{}, null),
    new Station("15", "부원", 0.6d, 16.9d, "김해", new String[]{}, null),
    new Station("16", "봉황", 1.0d, 17.9d, "김해", new String[]{}, null),
    new Station("17", "수로왕릉", 0.7d, 18.6d, "김해", new String[]{}, null),
    new Station("18", "박물관", 0.8d, 19.4d, "김해", new String[]{}, null),
    new Station("19", "연지공원", 1.1d, 20.5d, "김해", new String[]{}, null),
    new Station("20", "장신대", 1.2d, 21.7d, "김해", new String[]{}, null),
    new Station("21", "가야대", 0.9d, 22.6d, "김해", new String[]{}, null),
  };

  public static final Line LINE_6 = new Line("glrt", "김해경전철", "부산-김해 경전철", "사상 ↔ 가야대", null, "사상 ↔ 가야대 · 21개 역 (부산 9 · 김해 12) · 사상(2)·대저(3) 환승", 0.60d, ST_6);

  // ---- 부산 도시철도 양산선 · 노포 ↔ 북정 · 7개 역
  private static final Station[] ST_7 = {
    new Station("101", "노포", -1.0d, 0.0d, "부산", new String[]{"1호선",}, "개통 예정"),
    new Station("102", "사송", 2.9d, 2.9d, "양산", new String[]{}, "개통 예정"),
    new Station("103", "내송", 1.6d, 4.5d, "양산", new String[]{}, "개통 예정"),
    new Station("104", "양산시청", 3.8d, 8.3d, "양산", new String[]{}, "개통 예정"),
    new Station("105", "양산중앙", 1.0d, 9.3d, "양산", new String[]{"2호선",}, "개통 예정"),
    new Station("106", "신기", 1.4d, 10.7d, "양산", new String[]{}, "개통 예정"),
    new Station("107", "북정", 1.8d, 12.5d, "양산", new String[]{}, "개통 예정"),
  };

  public static final Line LINE_7 = new Line("yangsan", "양산선", "부산 도시철도 양산선", "노포 ↔ 북정", "2026-12-31 개통 예정 · 약 25분 · 7개 역 (개통식 12/30)", "노포 ↔ 북정 · 7개 역 (부산 1 · 양산 6) · 2026-12-31 개통 예정 · 노포(1호선)·양산중앙(2호선) 환승", 0.50d, ST_7);

  private static final Line[] LINES = {LINE_1, LINE_2, LINE_3, LINE_4, LINE_5, LINE_6, LINE_7};

  public static Line[] lines() {
    return LINES.clone();
  }

  public static Line line(String id) {
    if (id == null) return null;
    for (Line l : LINES) if (l.id.equals(id)) return l;
    for (Line l : LINES) if (l.shortName.equals(id) || l.name.equals(id)) return l;
    return null;
  }

  public static int totalStationCount() {
    int n = 0;
    for (Line l : LINES) n += l.stations.length;
    return n;
  }

  public static int yangsanStationCount() {
    int n = 0;
    for (Line l : LINES) n += l.yangsanCount();
    return n;
  }

  /** 역 이름(또는 역번호) 부분 일치 검색. 빈 검색어는 빈 목록. */
  public static List<Hit> search(String query) {
    List<Hit> out = new ArrayList<>();
    if (query == null) return out;
    String q = query.trim().toLowerCase(Locale.ROOT);
    if (q.isEmpty()) return out;
    for (Line l : LINES) {
      for (int i = 0; i < l.stations.length; i++) {
        Station s = l.stations[i];
        if (s.name.toLowerCase(Locale.ROOT).contains(q) || s.no.toLowerCase(Locale.ROOT).equals(q)) {
          out.add(new Hit(l, i, s));
        }
      }
    }
    return out;
  }

  /** 노선 안 두 역 사이의 정거장 수(방향 무관). */
  public static int stopsBetween(int a, int b) {
    return Math.abs(a - b);
  }

  /** 노선 안 두 역 사이의 거리(km, 누적 거리 차). */
  public static double kmBetween(Line line, int a, int b) {
    if (line == null || a < 0 || b < 0 || a >= line.stations.length || b >= line.stations.length) return 0;
    return Math.abs(line.stations[b].cumKm - line.stations[a].cumKm);
  }

  /**
   * 승차역 → 하차역 구간을 만든다. {@code from}과 {@code to}는 같은 노선의 역 인덱스.
   * 같은 역이면 null. 방향과 상관없이 가까운/먼 역 순서를 그대로 사용한다.
   */
  public static Trip trip(Line line, int from, int to) {
    if (line == null || from < 0 || to < 0 || from >= line.stations.length || to >= line.stations.length) return null;
    if (from == to) return null;
    int stops = stopsBetween(from, to);
    double km = kmBetween(line, from, to);
    int mins = estimateMinutes(line, km);
    String label = line.shortName + " · " + line.stations[from].name + " → " + line.stations[to].name;
    return new Trip(line, from, to, stops, km, mins, label);
  }

  /**
   * v0.0.3: 같은 노선 구간의 승차역·하차역이 환승역일 때 보여 줄 짧은 환승 안내.
   * 환승역이 아니면 ""(빈 문자열). 노선을 갈아타는 구간의 소요 시간은 계산하지 않으며,
   * 예상 소요 시간에는 환승·대기 시간이 포함되지 않는다.
   */
  public static String transferNote(Line line, int from, int to) {
    if (line == null || from < 0 || to < 0 || from >= line.stations.length || to >= line.stations.length) return "";
    List<String> parts = new ArrayList<>();
    Station a = line.stations[from];
    Station b = line.stations[to];
    addTransferPart(parts, line, a);
    if (to != from) addTransferPart(parts, line, b);
    if (parts.isEmpty()) return "";
    String note = "환승역: " + String.join(" · ", parts);
    if ("yangsan".equals(line.id)) {
      note += " — 노포·양산중앙은 개찰구를 통과하지 않고 환승 (2026-12-31 개통 예정)";
    }
    return note;
  }

  private static void addTransferPart(List<String> parts, Line line, Station s) {
    if (s.transfers.length == 0) return;
    parts.add(s.name + "(" + line.shortName + " ↔ " + s.transferText() + ")");
  }

  /** 같은 노선의 두 역 사이 정거장 수(부산 1002번처럼 정류장 목록이 있는 버스에도 쓰는 공용 규칙). */
  public static int indexDistance(List<String> stops, String from, String to) {
    if (stops == null || from == null || to == null) return 0;
    int a = stops.indexOf(from), b = stops.indexOf(to);
    if (a < 0 || b < 0 || a == b) return 0;
    return Math.abs(a - b);
  }
}

