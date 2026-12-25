#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Generates src/dev/warage/nextstop/MetroData.java from tools/data/stations.json.

stations.json was parsed from the Korean Wikipedia station tables of each line (see docs/SOURCES.md).
"""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = json.loads((ROOT / "tools" / "data" / "stations.json").read_text(encoding="utf-8"))

META = [
    # id, shortName, name, range, lineStatus, note, kmPerMin, key in json
    # kmPerMin = 노선별 평균 표정 속도(km/분). 공개된 전 구간 소요 시간을 근거로 정한다(docs/SOURCES.md v0.0.3).
    ("1", "1호선", "부산 도시철도 1호선", "다대포해수욕장 ↔ 노포", None,
     "다대포해수욕장 ↔ 노포 · 40개 역 · 노포에서 양산선(2026-12-31 개통 예정) 환승", 0.52, "1"),
    ("2", "2호선", "부산 도시철도 2호선", "장산 ↔ 양산", None,
     "장산 ↔ 양산 · 43개 역 (+ 양산중앙 2026-12-31 개통 예정) · 호포~양산 6개 역이 양산시 · 양산중앙에서 양산선 환승", 0.51, "2"),
    ("3", "3호선", "부산 도시철도 3호선", "수영 ↔ 대저", None,
     "수영 ↔ 대저 · 17개 역 · 수영(2)·연산(1)·거제(동해선)·미남(4)·덕천(2)·대저(김해경전철) 환승", 0.50, "3"),
    ("4", "4호선", "부산 도시철도 4호선", "미남 ↔ 안평", None,
     "미남 ↔ 안평 · 14개 역 · 미남(3)·동래(1) 환승", 0.52, "4"),
    ("donghae", "동해선", "동해선 광역전철", "부전 ↔ 태화강", None,
     "부전 ↔ 태화강 · 23개 역 (부산 17 · 울산 6) · 부전(1)·교대(1)·거제(3)·벡스코(2) 환승 · 전 구간 약 76분", 0.84, "donghae"),
    ("glrt", "김해경전철", "부산-김해 경전철", "사상 ↔ 가야대", None,
     "사상 ↔ 가야대 · 21개 역 (부산 9 · 김해 12) · 사상(2)·대저(3) 환승", 0.60, "glrt"),
    ("yangsan", "양산선", "부산 도시철도 양산선", "노포 ↔ 북정",
     "2026-12-31 개통 예정 · 약 25분 · 7개 역 (개통식 12/30)",
     "노포 ↔ 북정 · 7개 역 (부산 1 · 양산 6) · 2026-12-31 개통 예정 · 노포(1호선)·양산중앙(2호선) 환승", 0.50, "yangsan"),
]


def esc(s):
    return s.replace("\\", "\\\\").replace('"', '\\"')


def clean_name(key, name):
    if key == "glrt":
        return re.sub(r"\([^)]*\)", "", name).strip()
    return name


def station_status(key, no, idx, total):
    if key == "yangsan":
        return "개통 예정"
    if key == "2" and no == "244":
        return "개통 예정"
    return None


def main():
    lines = dict(DATA)
    # 동해선 북울산(K133)은 표에 거리·역번호만 있고 영업 운행 목록(부전~태화강) 밖이라 제외한다.
    lines["donghae"] = [s for s in lines["donghae"] if s["no"] != "K133"]

    out = []
    out.append("""// SPDX-License-Identifier: GPL-3.0-only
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
""")

    for i, (lid, short_name, name, rng, status, note, speed, key) in enumerate(META, start=1):
        arr = lines[key]
        out.append(f"  // ---- {name} · {rng} · {len(arr)}개 역")
        out.append(f"  private static final Station[] ST_{i} = {{")
        for idx, s in enumerate(arr):
            nm = clean_name(key, s["name"])
            prev = -1.0 if s["prev"] is None else float(s["prev"])
            cum = 0.0 if s["cum"] is None else float(s["cum"])
            trs = "".join(f'"{esc(t)}", ' for t in s["transfers"]).rstrip()
            st = station_status(key, s["no"], idx, len(arr))
            st_java = "null" if st is None else f'"{esc(st)}"'
            out.append(
                f'    new Station("{esc(s["no"])}", "{esc(nm)}", {prev:.1f}d, {cum:.1f}d, '
                f'"{esc(s["region"])}", new String[]{{{trs}}}, {st_java}),')
        out.append("  };")
        out.append("")
        st_java = "null" if status is None else f'"{esc(status)}"'
        out.append(
            f'  public static final Line LINE_{i} = new Line("{esc(lid)}", "{esc(short_name)}", '
            f'"{esc(name)}", "{esc(rng)}", {st_java}, "{esc(note)}", {speed:.2f}d, ST_{i});')
        out.append("")

    names = ", ".join(f"LINE_{i}" for i in range(1, len(META) + 1))
    tail = """  private static final Line[] LINES = {__NAMES__};

  public static Line[] lines() {{
    return LINES.clone();
  }}

  public static Line line(String id) {{
    if (id == null) return null;
    for (Line l : LINES) if (l.id.equals(id)) return l;
    for (Line l : LINES) if (l.shortName.equals(id) || l.name.equals(id)) return l;
    return null;
  }}

  public static int totalStationCount() {{
    int n = 0;
    for (Line l : LINES) n += l.stations.length;
    return n;
  }}

  public static int yangsanStationCount() {{
    int n = 0;
    for (Line l : LINES) n += l.yangsanCount();
    return n;
  }}

  /** 역 이름(또는 역번호) 부분 일치 검색. 빈 검색어는 빈 목록. */
  public static List<Hit> search(String query) {{
    List<Hit> out = new ArrayList<>();
    if (query == null) return out;
    String q = query.trim().toLowerCase(Locale.ROOT);
    if (q.isEmpty()) return out;
    for (Line l : LINES) {{
      for (int i = 0; i < l.stations.length; i++) {{
        Station s = l.stations[i];
        if (s.name.toLowerCase(Locale.ROOT).contains(q) || s.no.toLowerCase(Locale.ROOT).equals(q)) {{
          out.add(new Hit(l, i, s));
        }}
      }}
    }}
    return out;
  }}

  /** 노선 안 두 역 사이의 정거장 수(방향 무관). */
  public static int stopsBetween(int a, int b) {{
    return Math.abs(a - b);
  }}

  /** 노선 안 두 역 사이의 거리(km, 누적 거리 차). */
  public static double kmBetween(Line line, int a, int b) {{
    if (line == null || a < 0 || b < 0 || a >= line.stations.length || b >= line.stations.length) return 0;
    return Math.abs(line.stations[b].cumKm - line.stations[a].cumKm);
  }}

  /**
   * 승차역 → 하차역 구간을 만든다. {@code from}과 {@code to}는 같은 노선의 역 인덱스.
   * 같은 역이면 null. 방향과 상관없이 가까운/먼 역 순서를 그대로 사용한다.
   */
  public static Trip trip(Line line, int from, int to) {{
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
  }}

  /** 같은 노선의 두 역 사이 정거장 수(부산 1002번처럼 정류장 목록이 있는 버스에도 쓰는 공용 규칙). */
  public static int indexDistance(List<String> stops, String from, String to) {{
    if (stops == null || from == null || to == null) return 0;
    int a = stops.indexOf(from), b = stops.indexOf(to);
    if (a < 0 || b < 0 || a == b) return 0;
    return Math.abs(a - b);
  }}
}}
""".replace("__NAMES__", names).replace("{{", "{").replace("}}", "}")
    out.append(tail)
    target = ROOT / "src" / "dev" / "warage" / "nextstop" / "MetroData.java"
    target.write_text("\n".join(out) + "\n", encoding="utf-8")
    print("wrote", target, "lines:", len(out))


if __name__ == "__main__":
    main()
