# NextStop data sources & verification notes

All data checks below were performed on **2026-12-26 (Asia/Seoul)**. Timetables, fares and opening dates
change; NextStop labels curated routes as examples and lets you edit or replace them.

## 1. 부산·양산 도시철도 노선/역 (MetroData.java)

Station lists, order, station numbers and inter-station / cumulative distances were parsed from the station
tables (`역 목록`) of these Korean Wikipedia articles (retrieved 2026-12-26 via the MediaWiki API):

- 부산 도시철도 1호선 — <https://ko.wikipedia.org/wiki/부산_도시철도_1호선> (40 stations, 다대포해수욕장 095 – 노포 134, 40.4 km)
- 부산 도시철도 2호선 — <https://ko.wikipedia.org/wiki/부산_도시철도_2호선> (43 stations 장산–양산 + 양산중앙 244 = 44 entries;
  호포·증산·부산대양산캠퍼스·남양산·양산·양산중앙 are in 경상남도 양산시; 46.1 km)
- 부산 도시철도 3호선 — <https://ko.wikipedia.org/wiki/부산_도시철도_3호선> (17 stations, 수영–대저, 18.1 km)
- 부산 도시철도 4호선 — <https://ko.wikipedia.org/wiki/부산_도시철도_4호선> (14 stations, 미남–안평, 12.0 km)
- 동해선 광역전철 — <https://ko.wikipedia.org/wiki/동해선_광역전철> (23 revenue stations 부전–태화강, 63.8 km;
  부산 17, 울산 6). 북울산(K133) appears in the table without distances / in italics and is outside the
  부전–태화강 revenue list, so it is excluded.
- 부산-김해 경전철 — <https://ko.wikipedia.org/wiki/부산-김해_경전철> (21 stations, 사상–가야대, 22.6 km; 부산 9, 김해 12)
- 양산 도시철도 — <https://ko.wikipedia.org/wiki/양산_도시철도> (7 stations, 노포 101 – 북정 107, 12.5 km)

Transfer flags (`접속 노선`) were read from the same tables and cross-checked for symmetry in the unit tests
(e.g. 1호선 서면 ↔ 2호선 서면, 1호선 노포 ↔ 양산선 노포, 2호선 양산중앙 ↔ 양산선 양산중앙).

### Yangsan Line / Line 2 양산중앙 opening status

- 연합뉴스 2026-12-11 — <https://www.yna.co.kr/view/AKR20261211019100051>:
  양산선 노포–북정 11.43 km, 7 stations, total trip ≈ 25 min, opening ceremony 12/30 14:00 at 양산중앙역,
  official service from **2026-12-31** (first train 노포 05:15, 북정 05:16).
- 뉴시스 2026-12-24 — <https://www.newsis.com/view/NISX20261224_0003922512>:
  219 trips/day, headway 7.5 min (rush) / 13.5 min (off-peak), fare same as Busan Metro (1,600 / 1,800 won),
  Line 2 terminus changes from 양산 to 양산중앙 from 12/31, 양산역(시청) renamed 양산역.
- 부산일보 2026-12-24 — <https://www.busan.com/view/section/view.php?code=2026122409512310874> (same facts)
- 중앙일보 2026-12-13 — <https://www.joongang.co.kr/article/25487202> (25 min, 7.5–13.5 min headway, 12/31 opening)

NextStop therefore tags every Yangsan Line station and Line 2 양산중앙 as **"개통 예정"** and shows the
line status "2026-12-31 개통 예정 · 약 25분 · 7개 역 (개통식 12/30)".

## 2. 부산 시내버스 (BusData.java — 부산 curated routes)

- 부산광역시 시내버스 목록 (나무위키, 2026-10-16 revision, snapshot read 2026-12-26):
  <https://namu.wiki/w/부산광역시_시내버스/목록> — endpoints, key via stops and headways for 1002 (급행),
  1003, 57, 88, 101, 148.
- info.koreacharts.com (TAGO 기반 노선별 정류소 순서):
  - 1002 <https://info.koreacharts.com/citybus/route/BSB5201002000/contents.html> (용당공영차고지 ↔
    해운대구문화복합센터, 107 stops; 부산종합터미널·노포역 → 금정구청 → 부곡시장 → 온천장역 → 동래시장 →
    해운대경찰서 → 센텀시티역)
  - 1003 <https://info.koreacharts.com/citybus/route/BSB5201003000/contents.html> (기장교리 ↔ 부산대학병원, 110 stops)
  - 148 <https://info.koreacharts.com/citybus/route/BSB5200148000/contents.html> (금정공영차고지 ↔ 모라주공, 114 stops)
  - 88 <https://info.koreacharts.com/citybus/route/BSB5200088000/contents.html> (태종대 ↔ 당감주공)
- 57번 정류소 순서: <https://busroute2.tistory.com/41> (사직동 ↔ 부산진시장, 배차 8~9분)

Durations shown for these city routes are **estimates** (marked "예상") and are editable.

## 3. 양산 시내버스 (BusData.java — 양산 curated routes)

- 양산 17번 (증산차고지 ↔ 부산종합버스터미널(노포역)): 정류소 목록 — bus.koreacharts.com (TAGO, 2026-12-26):
  <https://bus.koreacharts.com/city-bus/38100/YSB0017009001.html>; 나무위키 양산 버스 17 (2026-12-23):
  <https://namu.wiki/w/양산_버스_17> (17·17-1, 17번 1일 4회); exa.ai 정류장 도착 안내 (2026-12-26) shows
  노포역 → 시외버스터미널 ≈ 28–29 min.
- 양산 2100/2300 직행좌석 (노포역 ↔ 울산시외버스터미널): 나무위키 <https://namu.wiki/w/양산_버스_2100,_2300>
  (2026-12-23: 부산–울산 50~80분, 10~15분 배차, 부산–양산 구간 2,050원 카드 2025-08-01 기준);
  BusWhen 2100 stops/timetable <https://www.buswhen.com/yangsan/2100>.
- 양산 58번 (용당차고지 ↔ 금정세무서): <https://bus.koreacharts.com/city-bus/38100/YSB0058009000.html>.
- 양산 60번 (용당차고지 ↔ 부산종합터미널(노포역)): 나무위키 <https://namu.wiki/w/양산_버스_60> (2026-12-23:
  배차 25~40분 평일 / 42~56분 주말, 통신사로 경유).
- 양산시 버스정보 모바일 (official): <http://bus.yangsan.go.kr> (59·61 정류소 순서 확인).

## 4. 시외버스 (노포 출발 양산 방면 등)

- 부산종합버스터미널 시외버스 시간표 (asamaru.net, updated 2026-12-16, read 2026-12-26):
  <https://transportation.asamaru.net/시외버스/시간표/부산종합버스터미널/>
  - 노포 → **석계(경남)** (양산 하북면): 24 runs/day 06:20–21:30, 14 min, 일반 1,900원.
  - 노포 → **통도사신평버스터미널** (양산 하북면): 24 runs/day 06:20–21:30, 25 min, 일반 3,000원.
  - 노포 → 언양: 24 runs/day, 40 min, 4,600원 (referenced in the note).
  - Destination list (67 routes) contains **no 양산시내/양산시외버스터미널** route.
- 부산종합버스터미널 운행노선 안내 <https://transportation.asamaru.net/시외버스/터미널/부산종합버스터미널/>
  lists 양산시 destinations as 석계(경남) and 통도사신평버스터미널 only.
- 나무위키 양산시외버스터미널 (2026-12-15): <https://namu.wiki/w/양산시외버스터미널> — "부산 노포동 방면 시외버스는
  없다. 17번 버스를 이용하면 한번에 가며…". 양산 터미널 출발 노선 29개 목록에도 노포/부산종합 행이 없음
  (<https://bus.campmoa.com/시외버스/양산/>, <https://businfo.bebop81.com/양산시외버스터미널-시외버스-시간표>).
  → NextStop shows an **안내** card for "노포 ↔ 양산시내" explaining this and pointing to Yangsan 17 / the
  Yangsan Line (12/31).
- 양산시외버스터미널 → 부산해운대: 11:20·16:20·21:20 (3 runs), ≈ 50 min, 5,000–5,200원 (우등)
  (<https://reconlab.kr/transport/yangsan-intercity-bus-terminal/>, <https://bus.campmoa.com/시외버스/양산/>).
- 양산시외버스터미널 → 울산시외버스터미널: 33 runs/day 06:30–22:40, ≈ 1 h, 4,800~6,300원 (same sources).

## 5. Device / preference facts

- OPPO Pad Mini (OPD2515) has no GPS hardware → NextStop evaluates GPS via
  `PackageManager.FEATURE_LOCATION_GPS` + `LocationManager.getAllProviders()` and locks the toggle with
  "이 기기엔 GPS가 없거나 꺼져 있음" when absent.
- Background colours #F5F6F8 (light) / #0E1014 (dark), neutral-only surfaces, opaque dialogs, dock/card
  opacity sliders and the 5-icon picker follow the user's stated preferences and the PadFont/PadCTS frame.

## 6. Not verified at v0.0.1

- Physical OPD2515 runtime (install, foreground service behaviour under ColorOS 17, media-key pause on real
  video apps, actual notifications/vibration).
- A real iPhone Shortcuts "특정 장소 도착 → URL 내용 가져오기" automation hitting the server over Wi-Fi/hotspot.
- Live 공공데이터포털 / TAGO arrival API (only the API-key storage hook exists; no request is made yet).
- GPS coordinate-based automatic alighting (v0.0.1 reports GPS status/current fix only).
