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

## 6. v0.0.3 노선별 표정 속도·환승 안내 검증 (2026-12-26)

v0.0.2까지 모든 노선에 균일 0.55 km/분을 적용했으나, 공개 소요 시간과 비교해 노선별 평균 표정 속도를
따로 두었다(MetroData.Line.kmPerMin, tools/gen_metro.py).

| 노선 | 거리(역 표 합) | 근거 소요 시간 | 적용 km/분 | 전 구간 추정 |
| --- | --- | --- | --- | --- |
| 1호선 | 40.4 km | 다대포해수욕장→부산역 약 38분 (19.9 km, exa.ai 2026-12-26) | 0.52 | 78분 |
| 2호선 | 46.1 km (양산중앙 포함) | 장산→양산(중앙) 약 90~91분 (metro-map.net·atlasbig 2026 참고 추정) | 0.51 | 90분 |
| 3호선 | 18.1 km | 수영→대저 약 36분 (같은 참고 추정) | 0.50 | 36분 |
| 4호선 | 12.0 km | 미남→안평 약 23~24분 (같은 참고 추정) | 0.52 | 23분 |
| 동해선 | 63.8 km (부전~태화강) | 부전→태화강 76분 (정책브리핑 2022-04-20·위키백과, 2021-12-28 개통 보도 1시간 16분) | 0.84 | 76분 |
| 김해경전철 | 22.6 km (역 표 합) | 표정속도 38 km/h 이상 (위키백과 부산-김해 경전철 차량) | 0.60 | 38분 |
| 양산선 | 12.5 km (역 표 합) | 노포→북정 약 25분 (뉴시스 2026-12-24·부산일보 2026-12-24) | 0.50 | 25분 |

참고: 뉴시스·부산일보·연합뉴스는 양산선 길이를 11.43 km(2호선 양산~양산중앙 연결 0.55 km)로 보도했지만,
위키백과 양산 도시철도·2호선 역 표의 역간 거리 합은 각각 12.5 km·0.9 km다. NextStop은 역 표의 누적 거리를
그대로 쓰고 전 구간 소요 시간(25분)에 맞춘 속도만 적용한다. 예상 시간은 평균 속도 근사치이며 실제 환승·대기
시간은 포함하지 않는다.

환승역 표시(접속 노선)는 각 노선 위키백과 역 표의 접속 노선을 2026-12-26 다시 대조해 대칭을 확인했다:
서면(1↔2), 연산(1↔3), 동래(1↔4), 부전·교대(1↔동해선), 수영(2↔3), 덕천(2↔3), 벡스코(2↔동해선),
사상(2↔김해경전철), 미남(3↔4), 거제(3↔동해선), 대저(3↔김해경전철), 노포(1↔양산선), 양산중앙(2↔양산선).
양산선 노포·양산중앙은 개찰구를 통과하지 않고 환승한다(부산교통공사 2026-12-24 보도, 뉴시스·부산일보).
부산교통공사 구간(서면·연산·동래·수영·덕천·미남)은 환승통로 직접환승, 동해선·김해경전철 접속역은
환승 게이트 없는 간접환승이라는 공개 정리도 있으나, NextStop은 환승 방식 문구를 추측하지 않고 역·노선만 보여 준다.

## 7. Not verified at v0.0.3

- Physical OPD2515 runtime (install, foreground service behaviour under ColorOS 17, media-key pause on real
  video apps, actual notifications/vibration).
- A real iPhone Shortcuts "특정 장소 도착 → URL 내용 가져오기" automation hitting the server over Wi-Fi/hotspot.
- Live 공공데이터포털 / TAGO arrival API (only the API-key storage hook exists; no request is made yet).
- GPS coordinate-based automatic alighting (v0.0.1 reports GPS status/current fix only).
- v0.0.3: the quiet notification channel (`nextstop_alerts_quiet`) producing no sound on a real device while
  keeping vibration/popup, the bus search field / transfer caption / horizontally scrolling quick-start row at
  360 dp on device, and the light/dark contrast changes as rendered pixels (JVM/source-contract tests only).

## 8. v0.0.4 벤치마크·감사 확인 (2026-12-26)

- 벤치마크 출처(공개 소개·도움말 기준, 앱 화면을 직접 조작해 확인하지 않음): 하차벨 App Store 소개(11가지 커스텀 진동 패턴,
  즐겨찾기 편집) <https://apps.apple.com/me/app/%ED%95%98%EC%B0%A8%EB%B2%A8/id6758746726>,
  이어폰 위치 알림(진동 세기 약하게·보통·강하게) <https://earlocalert.suhsaechan.kr/>,
  꼬끼오 알람(소리·진동·단계적 알람, 1정거장 전/3km 전) <https://cluckalarm.com/ko/>,
  Transit GO(단계별 알림·알림 맞춤) <https://help.transitapp.com/article/549-how-to-use-go>,
  내리GO(매너 진동모드·즐겨찾기) <https://apps.apple.com/me/app/%EB%82%B4%EB%A6%ACgo-%EB%B2%84%EC%8A%A4-%ED%95%98%EC%B0%A8-%EB%8F%84%EC%B0%A9-%EC%95%8C%EB%9E%8C/id6822344073>.
- 진동 파형(밀리초): 기본 `0,420,160,420`(v0.0.1과 동일) · 강하게 `0,500,120,500,120,500` · 길게 `0,900` · 짧게 `0,200`.
  모두 `VibrationEffect.createWaveform(pattern, -1)` 형식(첫 값은 시작 지연 0).
- 데이터 재확인: 양산선 노포–북정 7역·2호선 양산중앙은 이 릴리스(2026-12-26) 기준 **2026-12-31 개통 예정**이며
  개통식 12/30·첫차 노포 05:15 등은 1절 출처 그대로다. 시외버스 노포→양산시내 직통이 없다는 점(석계·통도사신평은
  양산 하북면)도 4절 출처 그대로이며, 노선 데이터의 `stopsBetween()` 전수에서 중간 정류장이 없는 2개 시외 노선
  (석계, 해운대)만 정거장 수 1개로 세어져 미리 알림을 분 단위로 대체했다.
- v0.0.4 감사에서 재현한 결함: RideCountdown 정지 중 이벤트, MediaPause 상태 잔존, TriggerServer 같은 포트 재시작
  BindException(기존 rebind 테스트가 5회 중 1~2회 간헐 실패하던 것으로 발견), 헤더 토큰 스텁, pre/preMin 주입,
  중복 Content-Length, RouteStore id 충돌, RouteCodec 13필드 허용, 버전 사전 릴리스 문자열 비교, 1정류장 버스 즉시
  미리 알림, 비활성 카운트다운의 서비스 깨우기, RideBook 시계 역행, 다크 선택 테두리(2.90)와 슬라이더 트랙
  (라이트 2.77 / 다크 2.99)의 비텍스트 3:1 미달.

## 9. Not verified at v0.0.4

- Physical OPD2515 / ColorOS 17 runtime: install, foreground service, media-key pause on real video apps, notification
  sound/quiet channel, and the 4 arrival vibration patterns' actual haptic feel.
- A real iPhone Shortcuts request sending the token in a header (`X-NextStop-Token` / `Authorization: Bearer`) over Wi-Fi/hotspot.
- The nickname dialog and 2×2 vibration grid rendered at 360 dp / large font / dark & light (static width math + source
  contract tests only). TriggerServer header tokens, conflicting duplicate Content-Length and same-port restart were verified
  only with live desktop JVM sockets.

## 10. v0.0.5 감사·개선 확인 (2026-12-26)

- 새 기능은 외부 데이터 추가 없이 기존 공개 자료(v0.0.1~v0.0.4)와 앱 내부 계약만 사용했다. 카운트다운 ±1분/±2분은 사용자가 직접 입력하는 보정이며 자동 지연 감지는 하지 않는다.
- v0.0.5 감사에서 재현한 결함: `NextStopService` 도착 직후 `stopSelf()`가 새 `TRIP_START`까지 끄는 경합, `TriggerServer` 재시작 뒤 옛 accept 스레드가 새 `ServerSocket`에서 함께 도는 경합, `Content-Length` 비숫자/음수/넘침을 0으로 삼키던 파싱, 짧은 본문 400 누락, 느린 헤더 타임아웃 무응답, `respond()` 헤더 맵 대소문자, 이모지 라벨 자르기가 서로게이트를 깨뜨림, IPv6 URL 대괄호 누락, `parsePort`가 `+8765`·전각 숫자를 통과, 별칭 앞 공백이 16글자 예산을 먹음·짝 없는 서로게이트, 별칭 손상 시 백업 없음, 수정한 별칭이 상한 정리에서 먼저 지워짐, `RouteStore` 무제한, `summarizeBody` 이모지 경계, draft 응답 수용, 업데이트 요청 캐시 헤더 없음, **메인 스레드 `TriggerServer.probe()`가 실기기에서 항상 -1(NetworkOnMainThreadException)**.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁), `apksigner verify --verbose`, `zipalign -c 4`, `aapt dump badging`. 실제 기기·실제 iPhone 단축어·실제 영상 앱 동작은 미검증(v0.0.4와 같은 한계).

## 11. v0.0.6 감사·개선 확인 (2026-12-26)

- 새 기능(JSON 백업·복원)은 외부 데이터가 필요 없고, 1~10절의 기존 확인 내용과 앱 내부 저장 형식만 사용했다.
  백업 형식은 기존 `routes_v1`(12필드)·`rides_v1`(5필드)·`rides_v1_alias`(4필드)의 값을 그대로 JSON으로 옮긴 것이다.
- v0.0.6 감사에서 재현한 결함: `TriggerServer` 31자리 이상 `Content-Length`가 400으로 처리(413이어야 함),
  퍼센트 인코딩 없이 보낸 UTF-8 한글 `label`이 깨진 글자로 알림에 실림(`ì„œë©´ì—­`), `HEAD /ping` 응답에 본문이 붙음,
  `RideBook` 손상 별칭 파일이 상한(16개)을 넘어 로드됨, `NextStopService.startTripInternal`에 600분 상한 없음,
  `UpdateCenter` 예기치 못한 확인 실패가 `last_check_ms`/`last_ok`에 기록되지 않음, `AppUpdater`가 `prerelease: true` API 응답을 수용.
- 함께 확인한 경계: RideCountdown 미리 알림 임계 ±1ms·정확히 0ms 도착·일시정지/재개 연속·취소/도착 뒤 무시·누적 ±60분 상한 뒤집기,
  알림 채널 재생성 호출 지점, TriggerServer 413/431/HEAD/`pre`·`preMin` 범위, AppUpdater 63·65자리 SHA 거절·512KB 초과 200 HTML
  릴리스 페이지 폴백·`pendingState` 분기, 노선별 표정 속도·환승 대칭 전수·양산선 2026-12-31·노포→양산시내 직통 없음 안내,
  WCAG 대비 추가 13쌍, 360dp 백업 카드·복원 다이얼로그 폭 계산.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁), `zipalign -c 4`, `apksigner verify --verbose`,
  `aapt dump badging`. 실제 기기·실제 iPhone 단축어·실제 영상 앱 동작은 미검증(v0.0.5와 같은 한계).

## 12. v0.0.7 감사·개선 확인 (2026-12-26)

- 새 기능(단축어 URL 도우미)은 외부 데이터가 필요 없고 기존 `UrlBuilder` 인코딩·`ADDRESS · TOKEN` 주소 목록·저장 노선/구간만 사용했다.
  미리 알림 선택지는 기존 서버의 `pre`(1~9)·`preMin`(1~60) 규칙 안(1~3정거장·3/5/10분)에서만 고른다.
- v0.0.7 감사에서 재현한 결함: `MainActivity` 다이얼로그 4곳이 겹쳐 열리고 onDestroy에서 정리하지 않음(창 누수),
  지연 렌더 10곳이 onDestroy 뒤에도 Activity를 붙잡음, `NextStopService`의 늦은 서버 콜백이 파괴된 서비스에서 울릴 수 있음,
  `AppUpdater` 200 HTML 태그 폴백이 페이지 전체 버퍼링·`indexOf`에 의존하고 JSON 깊이 제한 없음,
  `BackupCodec` 256KB 상한이 상한을 꽉 채운 자기 export(약 567,349자)를 `too_large`로 거절하는 왕복 무결성 결함,
  덮어쓰기·중복 항목의 건너뜀/반영 개수 부정확, `RideBook.importRide`가 trim에서 사라진 구간을 반영으로 셈,
  `TriggerServer` 긴 요청 줄 GET 431 응답 본문 누락, 잘못된 포트에서 ServerSocket 누수, `utf8Line`이 정상 UTF-8의 U+FFFD를 오판,
  노선 입력 폼이 백업 필드 상한과 불일치.
- 함께 확인한 경계: 14개 동시 `/alight`(전부 200·콜백 14개), 431 GET/HEAD 본문, 포트 70000/-1/65536 거절,
  `readHtmlTag` 모든 바이트 경계 분할·치우침·maxBytes, JSON 깊이 500/100, 최대 크기 백업 왕복 바이트 동일·이모지 UTF-16,
  덮어쓰기 중복 건너뜀 보고, 별칭 16개 상한, 360dp 가로 스크롤 칩 행·기존 `choiceChip` 대비 재사용, 6개 언어 README 구조/링크/2MB/도우미 문구.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁), `zipalign -c 4`, `apksigner verify --verbose`,
  `aapt dump badging`. 실제 기기·실제 iPhone 단축어·실제 영상 앱 동작은 미검증(v0.0.6과 같은 한계).

## 13. v0.0.8 감사·개선 확인 (2026-12-26)

- 새 기능(빠른 검색/필터)은 외부 데이터가 필요 없고, 기존 저장 데이터(최근·즐겨찾기 구간, 별칭, 내 노선)만 사용했다.
- v0.0.8 감사에서 재현한 결함: `AppUpdater.readHtmlTag`가 릴리스 HTML의 첫 `/releases/tag/…` 링크를 그대로 씀(머리·탐색에 다른 릴리스 링크가 먼저 나오면 엉뚱한 태그),
  `.sha256` 파서가 문서 어디든 64자리 16진수 조각을 잡음(둘째 줄·파일 이름 안 16진수 수용), `pendingState`가 손상된(0바이트·잘린) 대기 APK나 지난 APK 찌꺼기를 남김,
  백업 JSON의 짝 없는 서로게이트가 `RouteCodec.enc`에서 `?`로 바뀌어 왕복이 깨짐, 야간/주간 전환 시 열려 있던 다이얼로그가 옛 팔레트로 남음.
- 함께 확인한 경계: QuickFilter 토큰/NFC/범위, readHtmlTag canonical>og:url>twitter:url>첫 링크와 속성·주석·청크 경계, parseSha256File 24경계,
  isIntactApk·cleanupStaleApks, BackupCodec 100노선+50중복·깊이 32/33/20만·서로게이트 왕복, TriggerServer 혼합 동시 요청·동시 start()·트래픽 중 재시작,
  MainActivity 상태 23키·configChanges·팔레트 변경 다이얼로그 닫기, WCAG 새 대비 16쌍(라이트/다크), 6개 언어 README 구조/링크/문구.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁), `zipalign -c 4`, `apksigner verify --verbose`,
  `aapt dump badging`. 실제 기기·실제 GitHub 릴리스 HTML·실제 iPhone 단축어·실제 영상 앱 동작은 미검증(v0.0.7과 같은 한계).

## 14. v0.0.9 감사·개선 확인 (2026-12-26)

- 새 기능(SAF 파일 백업)은 외부 데이터가 필요 없고, 기존 백업 JSON 형식(schema 1)을 그대로 쓴다. 시스템 파일 선택 화면(SAF)은 Android 공개 API다.
- v0.0.9 감사에서 재현한 결함: `AppUpdater.readHtmlTag`가 2MB 스캔 예산이 링크 태그 중간에서 끝날 때 잘린 태그(`v`, `v0.0`)를 버전으로
  돌려줌(태그를 끝내는 구분 글자까지 읽었을 때만 인정하도록 수정), `BackupCodec` 중첩 깊이 상한이 `AppUpdater`(64)와 어긋남(32 → 64로 정렬).
- 함께 확인한 경계: BackupFiles 제안 파일명(UTC/KST)·4MB 상한(조기 중단·청크 경계)·엄격 UTF-8·빈/공백/BOM·파일 왕복·최악 크기 자기 백업,
  BackupCodec 최상위 멤버만 읽음(중첩 meta 오독 방어)·깊이 64/65 경계·이스케이프/원문 짝 없는 서로게이트, AppUpdater 깊이 64 경계·prerelease/draft
  거절(웹 폴백 없음)·parseSha256File 추가 경계·cleanupStaleApks 경로 안전, TriggerServer 408/413/431 경계·헤더/본문 한계값·동시 폼/헤더 요청·
  HEAD·utf8Line(CESU-8 등), RideCountdown ±조정 경계·일시정지/재개/취소, MainActivity SAF 결과 가드·다이얼로그/테마 계약, NextStopService 늦은
  콜백 가드, WCAG 새 대비 25쌍(라이트/다크)·360dp 버튼 예산·6개 언어 README 전환 링크/구조/문구.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 2153 체크), `zipalign -c 4`, `apksigner verify --verbose`,
  `aapt dump badging`. 실제 기기의 SAF 파일 선택 화면·실제 GitHub 릴리스 HTML·실제 iPhone 단축어·실제 영상 앱 동작은 미검증(v0.0.8과 같은 한계).

## 15. v0.1.0 감사·개선 확인 (2026-12-26)

- 새 기능(앱 정보·진단 요약 배지, 백업 내보내기 요약)은 외부 데이터가 필요 없다. 모든 숫자는 설치된 패키지 정보(`versionName`·`versionCode`·`requestedPermissions`), 내장 `MetroData`(7호선·166역)·`BusData`(대표 15노선), `RouteStore`·`RideBook` 저장소에서 계산한다(`AppSummary` 순수 Java).
- v0.1.0 감사에서 재현한 결함: `AppUpdater`·`BackupCodec`의 JSON `\uXXXX` 파서가 부호(`\u+123`·`\u-123`)와 전각 숫자까지 받아들이던 것(4자리 ASCII 16진수 검사로 수정), JSON 숫자 앞 `+` 허용, `BackupCodec.quote()`가 짝 없는 서로게이트를 `\ud800` 이스케이프로 남겨 첫 회차 왕복이 멱등이 아니던 것, `AppUpdater.storeVerifiedApk`가 `*.part`를 접두 보호 없이 지우고 `cleanupStaleApks`가 `NextStop-*.apk.idsig`를 남기던 것(다른 앱 파일 보존). 야간/주간 전환 때 열린 다이얼로그를 닫던 동작을 `restyleActiveDialog()` 팔레트 즉시 재적용으로 바꿨고, `presentDialog`가 이전 dismiss 리스너로 새 훅을 지우지 않게 참조를 먼저 비운다.
- 함께 확인한 경계: AppSummary 문구·360dp 배지 폭(279.2 ≤ 288dp), BackupCodec `\u` 이스케이프·멱등 export·BOM·혼합 깊이 64/65·2MB 경계, BackupFiles 제안 파일명(윤년·LA·KST 연말·자정)·4MB 경계·엄격 UTF-8, AppUpdater `readHtmlTag` canonical>og:url>twitter:url>링크·예산 중단·주석/0 예산, parseSha256File·expectedSha·reconcileSha, cleanupStaleApks·storeVerifiedApk 접두 보호(다른 앱 `.apk`/`.idsig`/`.part`·하위 디렉터리 보존), TriggerServer HEAD 431/413 본문 없음·전송 우선순위·라벨·utf8Line 경계, RideCountdown Long.MAX/MIN·시계 되돌림·이중 pause/resume·정거장 0개, MainActivity 팔레트 훅·SAF 가드·앱 정보 카드 소스 계약, NextStopService 늦은 콜백·±30분·`self[0]`, WCAG 새 대비 16쌍(라이트/다크), 6개 언어 README 구조/링크/문구.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 2398 체크), `zipalign -c 4`, `apksigner verify --verbose`, `aapt dump badging`. 실제 기기의 앱 정보 카드 렌더링·시스템 야간/주간 전환 중 다이얼로그 팔레트 재적용·SAF 파일 선택 화면·실제 GitHub 릴리스 HTML·실제 iPhone 단축어·실제 영상 앱 동작은 미검증(v0.0.9와 같은 한계).

## 16. v0.1.1 감사·개선 확인 (2026-12-26)

- 새 기능(단축어 웹훅 설정 점검 요약 `ShortcutCheck`)은 외부 데이터가 필요 없다. 4개 항목(서버 실행·토큰 형식·LAN 주소·알림 권한)은 그릴 때마다 `NextStopService.isServerOn()/serverWanted()/serverError()/portOf()`, `AlightSettings.isTokenFormat(ensureToken())`, `localAddresses()`(비루프백 IPv4 수), `AlightRunner.notificationsAllowed()`에서 읽는다.
- v0.1.1 감사에서 재현한 결함: `AppUpdater.readHtmlTag`의 폴백 `/releases/tag/` KMP가 HTML 주석(`<!-- … -->`)·`<!DOCTYPE>`/`<![CDATA[…]]>`·`<?…?>` 안의 링크를 그대로 버전으로 받아들이던 것(폴백도 같은 규칙으로 건너뛰고 부분 일치를 끊도록 수정), HTML5 빈 주석 `<!-->`·`<!--->`가 문서 끝까지 주석으로 삼켜지던 것(즉시 닫힘으로 수정), 지하철 탭이 `preAlertPlan`을 거치지 않아 1정거장 구간(서면→부전, 2분)의 "1정거장 전"과 2정거장 구간의 "2정거장 전"이 출발 0.5초 뒤 첫 틱에 바로 울리던 것(지하철도 `preAlertPlan(정거장 수, 예상 분, 모드, 값)` 적용, 구간 길이 이상이면 한 단계 낮춤), `pre_mode`·`pre_value`·진동 패턴·API 키를 typed `getInt`/`getString`으로 읽어 저장 타입이 어긋나면 `ClassCastException`이 나던 것(`getAll()` + `AlightSettings.intPref()`/`stringSetting`으로, `AlightRunner`·`NextStopService`의 설정·토큰 읽기도 `prefText`로 수정).
- 함께 확인한 경계: `readHtmlTag` 청크 1·2·3·7·4096의 주석/DOCTYPE/PI/CDATA/빈 주석/인용 속성 `>`/인용 속성 안 `<!--`, 1.4MB 주석 안 마커 10만 개·1.5MB 단일 태그·3만 `<meta>`·40k 태그 페이지의 선형 시간, `preAlertPlan` 2·3정거장×값 1·2와 1정거장 2분/14분·4분/20분/1분×"10분 전"·길이 미상, `intPref` 13종·`prefText` 4종 입력, `ShortcutCheck` 모든 조합·360dp 배지 폭(≈98.5dp ≤ 288dp), 고정 시드 퍼지 1,500회(무작위 입력 예외 0), 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 감사용 스트레스 프로브(별도, 저장소 테스트 아님): `TriggerServer` 16 슬롯 포화 → 17번째 503, 200 동시 요청 200/503 전부 응답(트리거 67회), 같은 포트 즉시 재시작 20/20, 같은 포트 두 번째 서버 거부, 20KB 요청 줄 431 후 정상 200, 종료 후 서버 스레드 0. 무작위 입력 퍼지 2만 회와 저장소/백업 변이 퍼지에서 예외·멱등 실패 0.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 2486 체크), `zipalign -c 4`, `apksigner verify --verbose`, `aapt dump badging`. 실제 기기의 단축어 설정 점검 배지·콜아웃 렌더링, 실제 iPhone 단축어 웹훅 호출, 짧은 지하철 구간의 실제 미리 알림 시점은 미검증(v0.1.0과 같은 한계).

## 17. v0.1.2 감사·개선 확인 (2026-12-26)

- 새 기능(도착 알림 상태 1줄 `AlertMode`)은 외부 데이터가 필요 없다. 문구는 `AlightRunner.fire`의 실제 동작(진동 + 알림 팝업 ·
  알림 소리 · Android 13+ 알림 권한)에서 계산하고, 탑승 중 카운트다운 카드와 `ALERT ACTIONS · 하차 알림 동작` 카드에 표시한다.
- v0.1.2 감사에서 재현한 결함: `AppUpdater.readHtmlTag`가 HTML5 주석 end bang(`--!>`)을 닫지 않아 뒤의 canonical을 놓치던 것,
  `<!>`·`<!->` bogus comment가 다음 `>`까지 삼키던 것, `<!DOCTYPE …>` 인용 문자열 안 `>`·`<![CDATA[ … ]]>` 내용 안 `>`에서
  구역이 일찍 끝나 가짜 canonical/링크를 집던 것(HTML5 주석 6상태 + DOCTYPE 인용 + CDATA `]]>` 상태로 수정), `TriggerServer`가 요청
  본문을 다 읽지 않고 보내는 413/431/400/403/408 응답 뒤 남은 바이트를 그대로 둔 채 닫아 TCP RST로 응답이 묻히거나 남은 바이트가
  섞일 여지가 있던 것(항상 `Connection: close` + 반쪽 닫기 + 상한 64KB·150ms 드레인, 흘려 버린 바이트는 다시 해석하지 않음),
  `Transfer-Encoding`+`Content-Length` 동시 전송·미지원 `Transfer-Encoding`·서로 다른 중복 `Host`를 거절하지 않던 것(400),
  도메인 Host(DNS 리바인딩)·교차 출처 `Origin`/`Sec-Fetch-Site: cross-site`를 거절하지 않던 것(403 `forbidden_host`/`forbidden_origin`),
  1분 구간의 `preAlertPlan`이 "1분 전"을 돌려주어 출발 0.5초 첫 틱에 그대로 울리던 것(1분 구간은 0 = 없음, 서비스 입구
  `normalizePlanValue`도 0 유지), `BackupFiles`에 경로 기반 읽기의 심볼릭 링크·특수 파일 가드와 0바이트 스트림 상한이 없던 것.
- 함께 확인한 경계: `readHtmlTag` 주석 6상태·`--!>`·`--!->`·`<!>`·`<!->`·`<!!>`·`<?>`·DOCTYPE 인용·CDATA `>`/중첩 `]`/빈 CDATA/
  대소문자·청크 1·2·3·7·4096, `TriggerServer` `isAllowedHost` 15종·`originSameAsHost` 8종·실소켓 403/400/413·413 본문 안에 심은
  두 번째 `/alight` 미트리거·`probe` 정상, `BackupFiles` 심볼릭 링크/디렉터리/없는 파일/null/0바이트 스트림·`BackupCodec` 잘린
  백업 전부 `bad_json` 거절·경로처럼 생긴 노선 id 폐기·`apply(null)` 무변경, 환승 표 대칭(7개 노선 166역) 재확인,
  `restyleActiveDialog` 기존 계약 유지, 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 2583 체크), `zipalign -c 4`, `apksigner verify --verbose`,
  `aapt dump badging`. 실제 기기의 도착 알림 상태 1줄 렌더링, 실제 iPhone 단축어·다른 웹페이지에서의 Host/Origin 403 거절, 실제 GitHub
  릴리스 HTML·실제 영상 앱 동작은 미검증(v0.1.1과 같은 한계).

## 18. v0.1.3 감사·개선 확인 (2026-12-26)

- 새 기능(탑승 중 시간 보정 한 줄 `CountdownNote`)은 외부 데이터가 필요 없다. 문구·진행률은 `RideCountdown.adjustMs()` · `NextStopService.tripAdjustMs()` · `tripTotalMs()` · `tripRemainingMs()`에서 계산하고, 보정 값은 `ACTION_TRIP_ADJUST` 요청(±1/±2분, 서비스 ±30분 · 누적 ±60분 상한)이 실제로 적용한 값이다.
- v0.1.3 감사에서 재현한 결함: `UpdateCenter`·`ThemePreference`·`LauncherIcons`·`Views.disclosure`가 typed `getString/getInt/getLong/getBoolean`으로 저장값을 읽어 형이 어긋나면 `ClassCastException`이 나던 것(신규 `SafePrefs` — `getAll()` 스냅샷에서 형을 확인, 직접 typed getter 호출 0), `AppUpdater.isIntactApk`·`cleanupStaleApks`가 심볼릭 링크를 따라가 다른 APK를 대기 APK로 받아들이던 것과 링크·디렉터리 정리(링크만 삭제·대상 무변경, 6시간 넘은 고아 `NextStop-*.apk.part`만 정리), `storeVerifiedApk`가 링크된 `.part`를 따라 쓰거나 링크된 `updates` 디렉터리에 저장하던 것, `UpdateProvider.resolveApk`가 같은 디렉터리 안 링크를 서빙하던 것(링크 거부·NOFOLLOW 일반 파일만), `TriggerServer`에 요청 전체 기한이 없어 1바이트씩 늦게 보내는 slowloris가 16슬롯을 붙잡던 것(`REQUEST_DEADLINE_MS` 5초, 매 read 전 `armDeadline`), 503 과다 연결 거절이 accept 스레드를 막던 것(상한 있는 작업 스레드), `AlightRunner.fire`/`preAlert`가 예외를 내면 티커가 `trip`을 정리하지 못해 `00:00` 카운트다운이 남던 것(try/catch + `ensureChannels` 방어), `BackupFiles`가 BOM 두 개·BOM+공백 파일을 `empty`가 아니라 JSON 오류로 보던 것, `BackupCodec`이 문서 중간 BOM·숨은 제어 문자를 문자열 값에 남기고 경로형 노선 id(`.`·`..`·`.hidden`·`a..b`)를 받아들이던 것, `RouteCodec`/`RideBook`이 `+3`·전각 숫자를 저장 숫자로 읽던 것.
- 함께 확인한 경계: `SafePrefs` 형 불일치 8조합·누락·null 스냅샷·`contains`, 심볼릭 링크(대기 APK·`.idsig`/`.part` 링크·외부 링크·디렉터리·링크된 `.part`/목적지/`updates` 디렉터리)와 6시간 고아 `.part`, `TriggerServer` 1바이트/700ms 간격 slowloris 408(≈5초)·긴 URL(400자 label 200·60코드포인트 절단·16KB 초과 431)·질의 1500쌍 200·잘못된 UTF-8 200·16 슬롯 포화 중 10개 과다 연결 전부 503 JSON·슬롯 해제 직후 응답, `RideCountdown` `adjustMs`/`adjustedTotalMs`/±60분 상한/±2분 0 절단/도착 후 재시작 초기화, `MediaPause` 포커스 예외 뒤 재확인, `CountdownNote` 1분·90초·30초 표기와 0·500·429·600·1000 진행률, `BackupFiles`/`BackupCodec`/`RouteCodec` BOM·NUL/BEL·경로형 id 12종·정상 id 5종·ASCII 숫자 경계, 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 2722 체크), `zipalign -c 4`, `apksigner verify --verbose`,
  `aapt dump badging`. 실제 기기의 시간 보정 한 줄 렌더링·실제 파일 시스템의 심볼릭 링크 거절·실제 Wi-Fi의 slowloris/503 체감·실제 iPhone 단축어·실제 GitHub 릴리스 HTML·실제 영상 앱 동작은 미검증(v0.1.2와 같은 한계).


## 19. v0.1.4 감사·개선 확인 (2026-12-26)

- 새 기능(단축어 URL 복사 성공 상태 강조 `CopyNote`)은 외부 데이터가 필요 없다. 상태 문구는 복사 시점의 호스트·포트·라벨·미리 알림 선택지에서 계산하고(`CopyNote.copiedLine`), 지금 주소 목록 중 하나와 같은지(`CopyNote.isCurrent`)는 `MainActivity`가 그린 `urlRowRefs`로 판단한다. 클립보드 쓰기 성공 여부는 `ClipboardManager.setPrimaryClip`이 예외를 내지 않았는지로 보수적으로 판단한다(Android 13+는 OS 자체 확인 UI가 겹쳐 보일 수 있음).
- v0.1.4 감사에서 재현한 결함: `TriggerServer.finishConnection`의 남은 바이트 드레인이 read 한 번에만 150ms를 걸어, 413 응답 뒤 1바이트/40ms 드립 클라이언트 16개가 16슬롯을 43분 이상 붙잡고 새 `/ping`을 503으로 만든 것 → **드레인 전체 150ms 기한**(`DRAIN_DEADLINE_MS`, `DRAIN_MAX_BYTES` 64KB)으로 수정(같은 조건 500ms 뒤 probe 200); 503 거절 중인 소켓이 `connections` 밖이라 `stopAsync()`가 닫지 못하던 것 → accept 잠금 안에서 `connections`에 추적(슬롯에는 세지 않음)하고 모든 출구에서 제거; `AppUpdater.readHtmlTag`가 0바이트만 돌려주는 스트림에서 무한 루프하던 것 → 64회 연속 0(`HTML_ZERO_READ_LIMIT`)에서 중단하고 그 중단을 EOF가 아닌 것으로 보아 잘린 `tagBuf`를 버림; 닫힌 인용부호 뒤 `prevSig = '='`가 남아 길 잃은 인용부호(`<a x="1" ">`)가 다음 태그의 `>`까지 쓸어 canonical을 놓치고 옛 `og:url`을 반환하던 것 → 닫는 인용부호를 `prevSig`로 남김; `BackupFiles.readFile`이 확인 뒤 링크를 따라가는 `Files.newInputStream(path)`로 열어 TOCTOU가 있던 것 → `LinkOption.NOFOLLOW_LINKS`로 열고 링크면 `not_regular`; `RouteStore`·`RideBook`이 U+FEFF만 있는 저장값을 손상 백업 키에 복사하던 것 → `BackupFiles.isBlankIgnoringBom`(공개)로 빈 값 처리; `RouteCodec.dec`·`UrlBuilder.decodeQueryValue`가 `Character.digit(…, 16)`으로 전각·아랍어 숫자(`%１２`, `%٣٤`)를 16진수로 풀어 제어 문자로 바꾸던 것 → ASCII 16진수만(`RouteCodec.asciiHexDigit`).
- 함께 확인한 경계: 짧은 구간(`preAlertPlan` 0/1분) + ±1/±2분 보정 조합(1분 계획 없음 +2분 → 미리 알림 없이 3분 도착, 2분 `1분 전` +2분 → 3.5분 미리 알림·4분 도착, −1분 → 1분 계획·다음 틱 미리 알림·1분 도착, 2정거장/1분 `1정거장 전` +1분 → 90초 미리 알림·120초 도착; 6분×7정거장×모드×값×(±1/±2)×(두 번째 보정) 시뮬레이션에서 미리 알림 1회·도착 1회·순서 역전 0), `TriggerServer` 드레인 드립 실소켓(16 연결 413 → 1바이트/40ms → 500ms 뒤 probe 200)·거절 소켓 추적 소스 계약, `readHtmlTag` 0 스트림(65회 호출)·64회 0 뒤 정상 페이지·잘린 태그+0 스트림(null)·종료된 태그+0 스트림(반환)·닫힌 인용부호 뒤 길 잃은 인용부호(청크 5종)·`<!--!>`/`<!----!>`/`<!-- --!- -->`, `BackupFiles` NOFOLLOW 소스 계약·`RouteStore`/`RideBook` BOM-only 저장값(보관 안 함)과 실제 깨진 원문(보관), `RouteCodec.dec`/`UrlBuilder.decodeQueryValue` 전각·아랍어 `%` 이스케이프와 ASCII 디코드, `stopSelf(lastStartId)`·`destroyed`/`handler`/`server` 가드 재확인(새 결함 없음), `CopyNote` 문구·경계와 `MainActivity` 소스 계약, 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 2804 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기의 복사 상태 강조 렌더링·클립보드 쓰기, 실제 Wi-Fi 드립 클라이언트의 슬롯 해방 체감, Android의 `NOFOLLOW_LINKS` 동작, 실제 GitHub 릴리스 HTML의 인용부호 경계는 미검증(v0.1.3과 같은 한계).

## 20. v0.1.5 감사·개선 확인 (2026-12-26)

- 새 기능(마지막 JSON 백업 한 줄 `BackupStamp`)은 외부 데이터가 필요 없다. 값은 [백업 복사]·[파일로 내보내기]가 **성공한** 순간의 시각과 `routeStore().size()` · `rideBook().pinned().size()` · `recent().size()` · `aliasCount()`에서 계산해 `SharedPreferences("settings")`의 `backup_stamp_v1`(`at|routes|pinned|recent|aliases`)에 남기고, 카드의 한 줄은 지금 수와 비교해 `지금과 같음` / `이후 변경됨 — 다시 백업하세요`를 붙인다(`BackupStamp.line` → `Lang.format` 단일 패스 치환).
- v0.1.5 감사에서 재현한 결함: `AppUpdater.readHtmlTag`가 `prevSig` 어림으로 인용부호를 열어 (a) 태그 안 `<`를 새 태그 시작으로 보고 canonical 링크를 쪼개던 것(`<link rel="canonical" href="/releases/tag/v0.1.5" <meta property="og:url" content="/releases/tag/v0.9.9">` → og:url 반환) → HTML5 특성 상태 기계 `attrStep`(태그 이름·특성 이름 앞/안/뒤·값 앞·큰/작은따옴표 값·따옴표 없는 값·닫힌 값 뒤·자기 닫힘)로 교체, `cleanupStaleApks`가 `cache/updates` 자체가 심볼릭 링크면 대상 디렉터리를 정리하던 것 → `isSymlink(dir)` 거절, `BackupCodec`이 U+2028/U+2029(줄·문단 구분자)를 토큰 사이 공백으로 받지 않고(파싱 실패) 메모·정류장에 그대로 남기던 것 → JSON 공백 인정·`\n` 정리·내보내기 `\u2028`/`\u2029` 이스케이프·`isBlankIgnoringBom` 공백 인정, `BackupCodec.longValue`·`AppUpdater.num`·`GlassOpacity.parse`·`MainActivity` 입력칸이 전각(`２０`)·아랍어(`٣٤`)·앞의 `+` 숫자를 받아들이던 것 → 0~9 ASCII 숫자만(`RouteCodec.parseAsciiInt`), [백업 복사]·[토큰 복사]가 `copyToClipboard` 실패를 무시하고 성공 안내를 띄우던 것과 [URL 복사] 실패 시 이전 복사 상태를 지우던 것 → 실패 안내·이전 상태 보존, `RideBook.sanitizeAlias`·`TriggerServer.sanitizeLabel`·`CopyNote.copiedLine`이 U+2028/U+2029로 한 줄 라벨을 깨뜨릴 수 있던 것 → 공백 정리.
- 함께 확인한 경계: `attrStep` 전이 24종과 `attrInQuotedValue`, `readHtmlTag` 청크 1·2·3·7·4096의 12개 HTML5 경계(공백 없는 `rel="canonical"href=…`, 작은따옴표 rel·값 안 `>`, 태그 안 `<`, 따옴표 없는 값의 인용부호, 닫힌 값 뒤 길 잃은 인용부호·`=`, `href=…/ >`, 줄바꿈 태그, canonical 없는 링크 폴백), 링크된 `updates` 디렉터리와 일반 경로, `Lang.format` 단일 패스(값 안 `{1}`/`{2}` 재치환 없음·null·범위 밖·비숫자·닫히지 않은 중괄호), `BackupCodec` U+2028/U+2029 파싱·정리·이스케이프·멱등 왕복, 문자열 숫자 전각/아랍어/`+` 거부와 ASCII 허용, `BackupStamp` 문구·인코딩·잘못된 형식·360dp 폭 예산, 회전·재생성 상태(`copiedShortcutUrl`·`copiedShortcutLine`·`backupNotice`·`shortcutPreOption` 저장·prefs `getAll()` 읽기·`AlertMode`/`CountdownNote` 한 줄 재계산), 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 2897 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기의 백업 카드 한 줄 렌더링·클립보드 성공/실패 체감, 실제 GitHub 릴리스 HTML의 특성 경계, SAF 파일 선택 화면은 미검증(v0.1.4와 같은 한계).

## 21. v0.1.6 감사·개선 확인 (2026-12-26)

- 새 기능(도착 알림 테스트 미리보기 안내 `AlertMode.previewLine`·`testOutcome`)은 외부 데이터가 필요 없다. 설정 세 값(`KEY_VIBRATE_POPUP`·`KEY_ALERT_SOUND`·`notificationsAllowed`)을 `AlightRunner.fire`와 같은 규칙으로 해석해 테스트 카드 한 줄과 결과 팝업 문구를 만든다.
- v0.1.6 감사에서 재현한 결함: `AppUpdater.parseReleaseMetaTag`가 `rel`을 Java 정규식 `\s+`로 나눠 수직 탭(U+000B)을 구분자로 보고 `trim()`이 U+0000–U+0020을 잘라 HTML5의 ASCII 공백 토큰 집합과 달랐던 것 → `relHasCanonical`(탭·LF·FF·CR·스페이스만 구분, NBSP·U+2028·U+3000은 비구분); `readHtmlTag`가 태그 길이 예산을 바이트로 세어 한글 제목 1400자(4200바이트, 1400코드 포인트) 링크 태그가 넘쳐 canonical을 놓치던 것(앞의 링크 v9.9.9 반환) → UTF-8 연속 바이트를 세지 않고 코드 포인트만 셈; `BackupStamp.decode`가 16~18자리 atMs를 받아들여 `318857-05-21`·`31690708-07-05`·KST `10000-01-01` 같은 다섯 자리 이상 연도를 표시하던 것 → `MAX_AT_MS`(253402250399999, UTC+14에서도 9999-12-31 23:59) 상한과 `decode` 거부; `TriggerServer.sanitizeLabel`·`CopyNote.oneLine`이 C1 제어 문자(U+0080–U+009F)를 걸러 내지 않고 `BackupCodec.quote`가 원문으로 내보내던 것 → `Character.isISOControl`로 제거·공백·`\uXXXX` 이스케이프; `MainActivity.onResume`이 다른 앱·시스템 화면 복귀 시 다시 그리지 않아 탑승 종료·알림 권한·서버 상태가 stale로 남던 것 → `needsResumeRender` + `if (returning) render();`; 하차 알림 동작 토글("진동 + 알림 팝업"·"알림 소리")이 저장만 하고 그리지 않아 바로 아래 `AlertMode` 한 줄이 옛 설정을 보여 주던 것 → 저장 뒤 `render()`; `isIntactApk`가 `FileInputStream`·`ZipFile`로 경로를 다시 열어 링크를 따라갈 수 있던 것 → `NOFOLLOW_LINKS` 스트림 하나 + `ZipInputStream`; `storeVerifiedApk`가 남아 있던 일반 `.part`를 `O_TRUNC`로 열어 하드 링크 대상까지 자를 수 있던 것 → 남은 `.part`를 먼저 지우고 연 직후 링크·비일반 파일이면 거절; `UpdateProvider.openFile`이 경로를 다시 여는 `ParcelFileDescriptor.open(f, …)`로 링크를 따라갈 수 있던 것 → `Os.open(O_RDONLY|O_NOFOLLOW|O_CLOEXEC)` + `fstat` `S_ISREG` + `dup`.
- 함께 확인한 경계: `relHasCanonical` 15종, `readHtmlTag` 청크 1·2·3·7·4096의 다중 토큰 `rel`·비ASCII/잘못된 UTF-8·한글 제목 예산(1400자 통과, 4200자 폴백)·U+FFFD·NUL, `BackupStamp` 16~18자리·경계 253402250399999/253402300799999/253402300800000·5개 시간대 16자 날짜·건수 오버플로·전각·C1, C1(TriggerServer `/alight` 라벨·응답 JSON·CopyNote·BackupCodec 내보내기/다시 파싱·stripHiddenControls·sanitizeAlias), `AlertMode.previewLine`/`testOutcome` 4조합·`MainActivity` 토글 `render()`·`onResume` 복귀 재렌더 소스 계약, `isIntactApk` 정상/누락/빈 dex/잘린 ZIP/비ZIP/없음, 하드 링크·심볼릭 링크 `.part`, `UpdateProvider.openFile` 소스 계약, 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 2949 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기의 테스트 미리보기 렌더링·복귀 재렌더 체감, Android의 `Os.open(O_NOFOLLOW)` `openFile` 경로(소스 계약 테스트만), 실제 GitHub 릴리스 HTML의 다중 토큰 `rel`은 미검증(v0.1.5와 같은 한계).

## 22. v0.1.7 감사·개선 확인 (2026-12-26)

- 새 기능(하차 알림 상태 배지 `AlertMode.badgeWarning`·`MainActivity.alertModeBadge`, 선택 칩 접근성 `Lang` `a11y_chip_selected`)은 외부 데이터가 필요 없다. 배지 문구·경고 여부는 `KEY_VIBRATE_POPUP`·`KEY_ALERT_SOUND`·`notificationsAllowed` 세 값에서 `AlightRunner.fire`·`AlertMode`와 같은 규칙으로 계산한다.
- v0.1.7 감사에서 재현한 결함: `AppUpdater.readHtmlTag`가 데이터 상태의 `'<'` 뒤 글자를 가리지 않아 `<3 <link rel="canonical" …>`·`< b`·`<<`를 한 태그로 삼켜 뒤의 canonical 링크를 놓치던 것(앞의 링크 v9.9.9 반환) → HTML5 tag open / end tag open 상태(`isAsciiAlpha`, `endTagOpen`)로 ASCII 영문자·`!`·`?`·`/`일 때만 태그를 열고 나머지는 글자로 재소비; `parseReleaseMetaTag`가 태그 이름의 앞 ASCII 영문자만 읽어 `<link<link …>`·`<link.x …>`를 link 요소로 받아들이던 것 → 공백·`/`·`>`까지가 HTML5 태그 이름; `toLowerCase(Locale.ROOT)`가 켈빈 기호(U+212A)를 'k'로 접어 `hrKf`·`propertK`를 `href`·`property`로 받아들이던 것 → ASCII만 접는 `asciiEqualsIgnoreCase(CharSequence, from, to, word)`로 통일(터키어 ı/İ·켈빈 기호 거부).
- 함께 확인한 경계: 속성 값 안 `<!--`·`<![CDATA[`·`<?` 18종 × 청크 5종(`attrStep` 인용부호 상태가 데이터로 처리), 태그 열기 9종 × 청크 5종, 태그 이름·ASCII 접기 13종 × 청크 5종, `asciiEqualsIgnoreCase`·`relHasCanonical` 유니코드 유사 글자, `TriggerServer` U+2028/U+2029/C1·전각 `pre`/`preMin`·Host/Origin 403, `BackupStamp` U+2028/U+2029·전각 거부, `BackupFiles.readFile` `NOFOLLOW_LINKS`·심볼릭 링크, `RouteStore` U+2028/U+2029/BOM-only, 하드 링크 `.part`, `UpdateProvider.openFile` `O_NOFOLLOW`, `CopyNote`·`CountdownNote`·`BackupStamp` 360dp 폭 예산, 회전·재생성 상태 키 13종, 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 2986 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기의 카드 머리 배지·TalkBack 선택 상태 읽기, 실제 GitHub 릴리스 HTML의 태그 열기 경계는 미검증(v0.1.6과 같은 한계).

## 23. v0.1.8 감사·개선 확인 (2026-12-26)

- 새 기능(내용 지문 기반 백업 변경 감지 `BackupCodec.backupSignature`·`BackupStamp` 지문 필드)은 외부 데이터가 필요 없다. 지문은 `SIGNATURE_DOMAIN`(`nextstop.backup.v1\n`) + `exportJson(routes, rides, aliases, exportedAt=0)`의 UTF-8 바이트를 SHA-256(64자리 소문자 16진수)한 값이고, 저장 스탬프는 `at|routes|pinned|recent|aliases|signature` 6필드다. 지문이 없는 v0.1.5~v0.1.7의 5필드 스탬프는 개수 규칙으로 폴백한다.
- v0.1.8 감사에서 재현한 결함: `AppUpdater.parseReleaseMetaTag`가 속성 값의 HTML5 숫자 문자 참조를 디코드하지 않아 `href="/releases&#47;tag&#47;v0.1.8"`·`rel="canon&#105;cal"`·`property="og:u&#114;l"`을 canonical/og:url로 보지 못하던 것(앞의 링크 v9.9.9 반환) → `decodeNumericRefs`(10진·16진, 끝 `;` 선택, 속성 값 `;` 없이 `=`/ASCII 영숫자 뒤면 리터럴; `&#0;`·서로게이트·`> 0x10FFFF` → `U+FFFD`; C1 0x80–0x9F → windows-1252; 단일 패스·0x110000 포화; 이름 참조는 그대로); `MainActivity.styleDialogChip`이 노선 다이얼로그 지역 칩을 바꿀 때 색만 칠해 `setSelected`·`contentDescription`이 처음 선택에 머물던 것 → 회원 선택 상태·`a11y_chip_selected` 설명도 갱신; `BackupFiles.suggestedName`이 17~18자리 epoch를 `MAX_AT_MS`로 제한하지 않아 8자리 연도 파일명이 나오던 것 → `BackupStamp.MAX_AT_MS`로 제한; 예상 소요 시간·N분 전 입력칸이 17~18자리·범위 밖 입력을 조용히 버리던 것 → 사유 안내 후 저장하지 않음.
- 함께 확인한 경계: `backupSignature` 64자리 16진수·`exportedAt` 무관·빈/null 목록 동일 지문·같은 개수의 메모/노선 교체/즐겨찾기 스왑/`lastAt`/별칭 변경 시 달라짐·내보내기→파싱→덮어쓰기 복원 왕복 지문 유지, `BackupStamp` 6필드 왕복·대문자 정규화·잘못된 지문 6종·17~18자리 atMs·건수 오버플로·전각·C1·필드 수 거부·지문 있음/없음(5필드 폴백)·현재 지문 누락 시 changed·360dp 폭 예산, `decodeNumericRefs` 단위 31종과 HTML 14종 × 청크 1·2·3·7·4096, `isAsciiAlpha`·`asciiEqualsIgnoreCase`·`relHasCanonical`·`attrStep`·`O_NOFOLLOW`·`NOFOLLOW_LINKS`, `TriggerServer` 17~18자리 `pre`/`preMin`·17~18자리 `Content-Length` 413·16 슬롯 포화 503·슬롯 해제 후 200·드레인 150ms/64KB·요청 기한 5초, `RideCountdown` 17자리 `totalMs`·`preValue` `Integer.MAX_VALUE`, `AlertMode` 8조합 360dp 폭 예산·`choiceChip` TalkBack·`badgeWarning`, 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 3071 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기의 내용 지문 카드 한 줄 전환·다이얼로그 지역 칩 TalkBack 선택 상태·17~18자리 입력 오류 안내 렌더링, 실제 GitHub 릴리스 HTML의 숫자 문자 참조 링크는 미검증(v0.1.7과 같은 한계).

## 24. v0.1.9 감사·개선 확인 (2026-12-26)

- 실사용 화면 감사는 외부 데이터가 필요 없다. 기기·화면 규칙은 순수 Java `DialogFit`(다이얼로그 높이 상한 85%·창 폭 `min(520, 화면−32)`·IME 인셋 `frameBottomPadding`/`imeVisible`)과 `MainActivity.DialogBox`·인셋 리스너에, 입력 검증은 `AlightSettings.parsePreMinutes`(ASCII 1~30)에 모아 JVM 테스트로 검증했다.
- v0.1.9 감사에서 재현한 결함: (1) Android 11+ edge-to-edge(`setDecorFitsSystemWindows(false)`)에서 `WindowInsets.Type.ime()`를 무시해 키보드가 검색·입력칸을 가리던 것 → IME 인셋만큼 프레임 아래를 비우고 키보드가 올라오면 하단 독을 숨김 + 매니페스트 `adjustResize`; (2) 별칭·백업 복원·정보 다이얼로그가 높이 상한·스크롤 없이 `WRAP_CONTENT` 상자라 가로·큰 글꼴·긴 릴리스 노트·키보드에서 버튼이 화면 밖으로 밀릴 수 있던 것과 노선 다이얼로그의 `heightPixels * 0.86`(85% 상한 초과, 시스템 바 미고려) → `DialogFit` + `DialogBox`(85% AT_MOST 상한, 스크롤 본문 weight 1, 하단 버튼 고정, `SOFT_INPUT_ADJUST_RESIZE | SOFT_INPUT_STATE_HIDDEN`); (3) 회전·멀티윈도우 크기 변경 때 열려 있는 다이얼로그 창 폭이 옛 화면 폭 그대로이던 것 → `resizeActiveDialog`; (4) N분 전 [분 저장]이 0→1분·31+→30분으로 조용히 바꾸고 빈 칸을 이전 값으로 다시 저장하던 것 → `AlightSettings.parsePreMinutes`로 거절·안내; (5) 노선 수정에서 예상 소요 시간 빈 칸 → 20분으로 바뀌던 것 → `existing.estMinutes` 유지; (6) 노선 수정이 `alertBefore`를 0으로 초기화하던 것 → 유지; (7) 도착 뒤 "미리 알림" 알림이 남던 것 → 도착 알림 게시 전 `nm.cancel(NOTI_PRE_ID)`, 취소·새 출발 때 `AlightRunner.clearNotifications`; (8) iPhone 단축어 5단계 안내 이름(`오토메이션`·`특정 장소`·`URL 내용 가져오기`) → iPhone 한국어 UI(`자동화`·`도착`·`URL의 내용 가져오기`·`실행 전에 묻기`→`묻지 않음`); (9) 별칭이 없을 때도 보이던 [별칭 지우기], 내려받는 중에도 `확인 중…`이던 업데이트 버튼 문구.
- 함께 확인한 경계: `DialogFit` 높이·인셋·폭·IME 경계(값 30여 종: 0·음수·`Integer.MAX_VALUE`·UNSPECIFIED 창·키보드로 줄어든 창 높이·520dp 상한·360dp 폰 328dp), `MainActivity` 소스 계약(4개 `DialogBox`·스크롤 본문 3+1·`applyDialogWindow` 4·`resizeActiveDialog`·IME 인셋 리스너·독 숨김·`adjustResize`), `parsePreMinutes`(1·2·15·30·공백·0·31·99·600·빈 칸·null·음수·+·소수·전각·아랍어·17~18자리·`3a`·`3분`·`3 0`·앞자리 0), 노선 수정의 `estMinutes`/`alertBefore` 유지(모델 왕복 + `preAlertPlan`), `AlightRunner`/`NextStopService` 알림 정리 계약, 안내 문구·`CopyNote` 문구, 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 3154 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기의 키보드 동작(IME 인셋 패딩·독 숨김·adjustResize), 다이얼로그 85% 상한·가로 회전 재계산·키보드 `ADJUST_RESIZE`/`STATE_HIDDEN` 렌더링, 도착 알림 뒤 미리 알림 정리 체감은 미검증(v0.1.8과 같은 한계).

## 25. v0.1.10 확인 (2026-12-27) — 가로 태블릿 다이얼로그·업데이트 팝업 글자 사라짐 수정

- 외부 데이터가 필요 없다. 다이얼로그 높이 예산은 순수 Java `DialogFit`(고정 영역 `chromeHeightPx` · 스크롤 최대 높이 `scrollMaxHeightPx` · 바닥값 `MIN_SCROLL_DP = 72`)에, Android 뷰 규칙은 `MainActivity.DialogBox`·`CappedScrollView`·`dialogScrollBody`·`trackDialogText`/`dialogTextColor`·`resizeActiveDialog`에 모아 JVM 테스트로 검증했다.
- v0.1.10에서 재현한 결함: v0.1.9의 `DialogBox.onMeasure`가 스크롤 본문에 `height=0, weight=1`을 주고 측정 중에 `lp.weight`/`lp.height`를 바꿨다 되돌려, 남는 높이가 작은 가로 태블릿 창에서 스크롤 본문이 0px로 접혀 업데이트 팝업 본문 글자가 통째로 사라질 수 있던 것 → 스크롤 본문을 weight 0 · `WRAP_CONTENT`의 `CappedScrollView`(측정 중 LayoutParams 불변)로 바꾸고, `DialogBox.onMeasure`가 고정 영역(패딩+제목+오류 줄+버튼 줄)을 `UNSPECIFIED` 자연 높이로 먼저 잰 뒤 `DialogFit.scrollMaxHeightPx(예산, 고정 영역, dp(72))`를 `setMaxHeight`로 넘겨 `super.onMeasure(widthMeasureSpec, AT_MOST(예산))` 한 번으로 결정적으로 배치한다(남는 높이가 없을 때도 72dp 바닥값 → 0px 불가). `dialogTextColor = ink | 0xFF000000`으로 다이얼로그 글자색을 항상 불투명으로 칠하고, `resizeActiveDialog`가 새 폭 `setLayout` 뒤 데코 뷰에 `requestLayout()`을 걸어 회전 뒤 새 폭·새 예산으로 스크롤 최대 높이를 다시 계산한다.
- 함께 확인한 경계: `DialogFit.scrollMaxHeightPx`(정상·남는 높이 없음=바닥값·짧은 창=예산−고정 영역·음수·`Integer.MAX_VALUE` 포화·`min 0`), `chromeHeightPx`(음수·포화), 가로 화면 매트릭스 7종(1280×800 @2.0/@1.5/@1.0 · 600dp @2.0 · 480dp @1.5 · 360dp @2.0/@1.0)에서 스크롤 높이 > 0·고정 영역 + 스크롤 ≤ 예산·고정 영역 < 예산, `MainActivity` 소스 계약(단일 `super.onMeasure`·`lp.weight =`/`lp.height =` 없음·`CappedScrollView extends ScrollView`·`setScrollBody`·4개 다이얼로그·`requestLayout`), 다이얼로그 표면 불투명(`DIALOG_PERCENT = 0`·`fillAlpha(STYLE_DIALOG) = 255`)과 밝은/어두운 표면 대비 4색 × 2표면 AA ≥ 4.5:1, `AppUpdater.isNewer`/`compareVersions` 0.1.9 → 0.1.10와 로컬 HTTP 스텁 `fetchLatestFromUrls` 0.1.10 릴리스·자산, 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 3228 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. AOSP `LinearLayout.measureVertical`·`FrameLayout.onMeasure`·`ScrollView.measureChildWithMargins` 규칙을 옮긴 데스크톱 시뮬레이션으로 화면 높이 800/500/390/300/200px 창에서 제목·본문·버튼 높이를 확인했다. 실제 기기(가로 태블릿)에서의 업데이트 팝업 렌더링·스크롤·회전 재측정은 미검증(v0.1.9와 같은 한계).

## 26. v0.1.11 감사·개편 확인 (2026-12-27) — 설정 6묶음 접이식·하단 독 자동 숨김·토큰 가림·진단 로그·업데이트 진행률·엄격한 백업 검증

- 외부 데이터가 필요 없는 규칙은 순수 Java로 모았다: `SettingsGroups`(6묶음 ID·제목·접힘/하나만 펼침·요약 문구), `DockMotion`(자동 숨김 저장값·속도 0.5×~2.0× 클램프·170/215/200ms 지속 시간·`shouldHide`), `SecretMask`(토큰 앞뒤 4자 가림·질의 비밀 키 값 가림), `DiagnosticLog`(보고서 한 장·`redactSensitive`), `UpdateProgress`(XX% · X.X / Y.Y MB·미정 표기). `BackupCodec`에는 `Result.field`·`bad_type` 타입 검사·`validateForApply`를 추가했고, `AppUpdater.downloadVerified`는 `.part` 크기·SHA-256·`isIntactApk` 검사 뒤 원자적 교체를 로컬 HTTP 스텁으로 검증했다.
- v0.1.11에서 재현·수정한 감사 항목: (1) 업데이트 중 테마 선택이 표시 없이 무시되던 것 → 경고 콜아웃 + 상단 버튼 흐림; (2) 토큰 새로 만들기 확인 창; (3) N분 전 선택 마커가 원시 저장값과 비교되던 것; (4) 미디어 일시정지 토글의 `render()` 누락; (5) 같은 포트 재저장 시 불필요한 서버 재시작; (6) 빠른 시작 범위가 비면 빈 목록만 남던 것 → `QuickFilter.reconcileScope`; (7) 저장 노선 삭제 무확인 → 확인 창.
- 함께 확인한 경계: `SettingsGroups` 6묶음·normalize/toggle/isExpanded·요약 20여 조합, `DockMotion` 기본값·타입 불일치·`clampSpeed`/`speedFromRaw` 경계·지속 시간 3속도·`shouldHide` 8조합, `SecretMask` 32자리 토큰·짧은 값·질의 키 대소문자·URL 프래그먼트·`maskUrl` 비밀 외 보존, `UpdateProgress` 0/음수/전체 초과/미정, `DiagnosticLog` URL·Bearer·`X-NextStop-Token`·32-hex·경로·셸·줄 접기·80자 상한·빈 값, `BackupCodec` `field` 코드 9종·`bad_type` 10종·기존 관대 규칙 유지·`validateForApply` 제로 부분 반영 7종, `AppUpdater.downloadVerified` 정상/chunked/자산 크기 폴백/SHA·크기 불일치/비APK/잘림/302/안전장치·`parseContentLength` 8종·`sha256Hex(File)`, `MainActivity` 소스 계약(6묶음·Bundle 상태·셰브런 회전·TalkBack·12개 카드 빌더 보존·토큰 가림/보기/복사·진단·진행률 200ms 틱·다시 시도·다이얼로그 4개 계약), 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 3403 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기(OPD2515·iPhone)에서의 접이식 설정·토큰 가림·하단 독 자동 숨김·진행률 막대 렌더링과 실제 GitHub 릴리스 다운로드는 미검증(v0.1.10과 같은 한계).

## 27. v0.1.12 감사 — 버튼·팝업 글자 크기 예산 (`UiScale`) · 표·구분선 정리 · 진행률 클램프 (2026-12-27)

- 외부 데이터가 필요 없다. 화면 크기 규칙은 순수 Java `UiScale`(타입 스케일·버튼/칩/입력칸 높이·팝업 여백·글꼴 배율 상한 `DIALOG_MAX_FONT_SCALE = 1.25` / `BUTTON_MAX_FONT_SCALE = 1.2`·`cappedPx`·`lineHeightDp`·`textWidthDp`·`buttonHeightDp`·`buttonRowDp`·`dialogChromeDp`·`dialogInnerWidthDp`·`scrollAreaDp`·`popupSummaryLimit`·`accordionTitleSlotDp`·`accordionTitleLines`)에, Android 적용은 `Views`(타입 스케일 별칭·`cappedText`·`styledButton` 40dp/14sp·`CappedRow` 가로 액션 줄 420dp 상한·`smallButton`/`choiceChip`/`field`/`statusRow`/`checkRow`/`langChoiceCell`/`iconChoiceCell`/`toggleRow` 높이)·`MainActivity`(`sizeDialogText`·팝업 4개 20dp 여백·`showUpdateDialog`의 `UiScale.popupSummaryLimit`·접이식 머리줄 두 줄 줄바꿈)에 모아 JVM 테스트로 검증했다.
- v0.1.12에서 재현·수정한 감사 항목: (1) 팝업 제목 20sp · 본문 15sp · 버튼 15sp/50dp · 패딩 28dp가 시스템 글꼴 배율을 그대로 곱해(2.0배 → 제목 40sp) 짧은 가로 태블릿·폰에서 본문을 밀어내고 잘리던 것 → 17sp/14sp/14sp·40dp/20dp + 글꼴 배율 상한(`COMPLEX_UNIT_PX`); (2) 페이지 버튼 50dp·필 44dp·칩 44dp·입력칸 48dp가 과대 → 40/36/36/44dp(간격 8dp); (3) 넓은 화면에서 `Views.actions` 버튼이 카드 폭 전체로 늘어나던 것 → `CappedRow` 420dp·오른쪽 정렬; (4) 업데이트 팝업 요약 700자 고정 → `popupSummaryLimit`(폰 320자 · 1.25배 192자 · 태블릿 480자 상한); (5) 360dp에서 설정 접이식 제목("화면 · 테마 · 글래스 · 아이콘" 297dp > 288dp)이 말줄임되던 것 → 14sp 두 줄 줄바꿈; (6) `AppUpdater.summarizeBody`가 표 구분선(`|---|---|`)·가로줄(`---`)을 그대로 보여 주고 `| a | b |`를 접지 않던 것 → `isMarkdownRule`·`tableRow`; (7) `UpdateProgress.format`이 받은 양 > 전체일 때 `100% · 2.2 / 2.1 MB`처럼 전체보다 큰 값을 보이던 것 → 전체로 클램프.
- 함께 확인한 경계: `UiScale` 상수·`cappedScale`(0·음수·NaN·0.1 → 0.5 바닥·1.25/1.2 상한)·`cappedPx`(밀도 0 → 1·음수 sp → 0)·`lineHeightDp`·`textWidthDp`(한글 1.0×sp·소문자 0.55·대문자 0.66·숫자 0.62·공백 0.30·기호 0.95)·`buttonHeightDp`·`buttonRowDp`·`dialogChromeDp`(가로 129dp / 세로 177dp / 3버튼 225dp / 1.25배 135dp)·`dialogInnerWidthDp`(360→288·960→480·320→248·10→1)·`scrollAreaDp`(360×640@1.0 367dp·960×540 330dp·800×480 279dp·@2.0 361dp·72dp 바닥), **6화면(360×640 · 960×540 · 800×480 · 600×480 · 360×360 · 480×320) × 글꼴 배율 4종 × 밀도 4종** 매트릭스에서 스크롤 영역·예산−고정 영역 일치·고정 영역 < 예산·요약 한도 160~480자·`DialogFit.scrollMaxHeightPx` px 일치, `popupSummaryLimit` 단조성, 다이얼로그 제목 13종(17sp×1.25배 ≤ 288dp)·버튼 14종(≤ 태블릿 반폭 204dp·폰 256dp)·진행 줄 2종(결정적 288dp 한 줄·미정 2줄 이내), 접이식 6묶음 줄 수(360dp 1.0/2.0배 ≤ 2줄·960dp 1줄), `MainActivity`/`Views` 소스 계약(4개 팝업 20dp·`sizeDialogText` 7종 호출 수·`summarizeBody(release.body, limit)`·`setTextSize(숫자)` 리터럴 ≤ 14sp·`CappedRow`·12dp 모서리·`NarrowLayout` 20dp/16dp 파생), `summarizeBody` 표·구분선 6종, `UpdateProgress.format` 클램프, 기존 다이얼로그 4개 계약 유지, 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 3550 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기(OPD2515·iPhone·360dp 폰)에서의 40dp 버튼·36dp 필·17/14sp 팝업·두 줄 접이식 제목·420dp 가로 액션 줄 렌더링과 시스템 글꼴 '크게'에서의 1.25배 상한 체감은 미검증(v0.1.11과 같은 한계).

## 28. v0.1.13 파서 보안·개인키 마스킹·UI 마감 (2026-12-27)

- 외부 데이터가 필요 없는 규칙은 순수 Java에 모아 두었다: `AppUpdater` `JsonParser`(문자열 내 날것 제어 문자 거절 · 4자리 ASCII hex `\u` 이스케이프), `DiagnosticLog`(PEM `PRIVATE_KEY_BLOCK` · 80 UTF-16 단위 서로게이트 안전 절단), `UpdateProgress.percent`(오버플로 없는 퍼센트), `AppUpdater.sanitizeProjection`(`isBlankColumn`), `AppUpdater.summarizeBody`(짝 없는 서로게이트 제거 · 인라인 마크다운). Android 쪽은 `Views.styledButton`(태블릿 세로 버튼 `WRAP_CONTENT` 알약, `UiScale.verticalButtonWidthSpec`), `MainActivity`(`lastFontScale`·`lastDensity`·`dialogTextSizes`·`refitActiveDialogText()`·`Views.cappedText(tripClockView, …, CLOCK_SP, BUTTON_MAX_FONT_SCALE)`), `GlassDock.touchExplorationEnabled(Context)`(null-safe `AccessibilityManager`)에 적용했다.
- v0.1.13에서 교차 감사(PadGuard v0.1.12 · PayCal v0.2.8)로 재현·수정한 항목: (1) `AppUpdater` JSON 파서가 escapes 없는 LF/CR/TAB/NUL/U+001F를 문자열에 그대로 넣던 것 → `c < 0x20` 거절(RFC 8259 §7, `BackupCodec.JsonReader`와 동일 규칙); (2) `DiagnosticLog.redactSensitive`가 PEM 개인키 블록(RSA·EC·OPENSSH·ENCRYPTED·PGP PRIVATE KEY BLOCK·잘린 블록)을 가리지 않던 것 → `PRIVATE_KEY_BLOCK`을 가장 먼저 적용, `text()`의 79단위 절단이 40개 이모지 값에서 짝 없는 높은 서로게이트를 남기던 것 → 쌍 전체를 버림; (3) `UpdateProgress.percent`가 `done > Long.MAX_VALUE / 100`에서 `done * 100` 오버플로로 0%를 돌려주던 것 → 실수 비율·0..99 클램프; (4) `sanitizeProjection`이 NBSP·전각 공백·BOM·너비 0 문자만으로 된 열 이름을 통과시키던 것 → `isBlankColumn`; (5) `summarizeBody`의 짝 없는 서로게이트 → 제거; (6) 태블릿 세로 카드·팝업 버튼이 카드 폭 전체(MATCH_PARENT)로 늘던 것 → `UiScale.verticalButtonWidthSpec(wide)`(≥600dp `WRAP_CONTENT`, 폰 `MATCH_PARENT`); (7) 팝업이 열린 채 글꼴 배율·밀도를 바꾸면(`configChanges=fontScale|density`로 재생성 없음) 팝업 글자 px만 옛 크기로 남던 것 → `refitActiveDialogText()`; (8) 카운트다운 시계 32sp가 시스템 글꼴 2.0배에서 64sp가 되던 것 → 1.2배 상한; (9) `GlassDock.onScrollChange`의 `getSystemService(AccessibilityManager.class).isTouchExplorationEnabled()` null 참조 → `touchExplorationEnabled(Context)`.
- 의도적으로 넣지 않은 것: `attachBaseContext`/`ThemePreference.override`에서 전역 fontScale 클램프(override가 초기 배율을 고정해 `configChanges=fontScale`인 이 앱에서 세션 중 글꼴 변경이 영영 반영되지 않으므로, 위젯별 상한 + 열려 있는 팝업 refit로 대신함), PEM 공개키·인증서 가림(공개 정보), 페이지 본문 글자 상한(접근성 유지).
- 함께 확인한 경계(결함 없음): `BackupCodec` 비배열 섹션 4종 → `bad_section`, 같은 노선 id 2개 파싱·OVERWRITE 새 id 부여, `exportedAt` 1e308 → `Long.MAX_VALUE`·`"-5"` → -5, 잘린 이모지 이스케이프 정리; `BackupFiles` BOM+내용 보존·BOM+NUL/공백 `empty`·CESU-8 서로게이트 바이트 `bad_encoding`; `TriggerServer` 61개 이모지 라벨 → 60 코드 포인트.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 3616 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기(OPD2515·iPhone·360dp 폰)에서의 태블릿 버튼 알약·열려 있는 팝업 글꼴 재계산·시계 상한·하단 독 렌더링은 미검증(v0.1.12와 같은 한계).

## 29. v0.1.14 원탭 출퇴근·최근 하차 기록·배터리 점검·잔여 감사 (2026-12-27)

- 외부 데이터가 필요 없는 규칙은 순수 Java로 모았다: `CommuteShortcuts`(출퇴근 별칭 우선 → ★즐겨찾기 → 최근, 최대 2개, 버튼 라벨·TalkBack 설명), `RideBook.HistoryEntry`+`HistoryText`(하차 기록 검증·정리·10건 상한·시작/완료 시각·소요 시간, 자정·월말·연말 경계 날짜 문구), `BatteryGuide`(배터리 최적화 예외·절전 모드·백그라운드 제한 조합별 배지·콜아웃·안내, 권한 없는 목록/앱 정보 intent). Android 쪽은 `MainActivity`(원탭 출퇴근 한 줄 카드·최근 하차 기록 접이식 카드·건별 삭제/전체 삭제 확인·배터리 카드와 안전 intent 폴백)와 `NextStopService`(하차 순간 기록·취소 시 시작 정보 폐기·같은 `rides` SharedPreferences)에 적용했다.
- v0.1.14 감사에서 재현·수정한 결함: (1) `QuickFilter.tokens`가 NBSP만 공백으로 보고 전각 공백 U+3000·U+2028·em space를 구분자로 보지 않아 `서면　노포` 검색이 실패하던 것 → `isQuerySpace`/`stripQuerySpace`; (2) `AppUpdater` 버전 비교가 아랍어·전각 숫자를 숫자로 받아들이고(int 한계 초과 숫자를 0으로 꺾음) `isNewer("0.1.13","0.1.١٤")`가 참이던 것 → ASCII `leadingDigits` + `compareNumeric`; (3) `BackupCodec.JsonReader.number()`·`AppUpdater.JsonParser.number()`가 `01`·`-01`·`1.`·`.5`·`1e`·`--1`을 통과시키던 것 → RFC 8259 §6 숫자 문법; (4) `SettingsGroups.updateSubtitle`이 오래된 최신 버전에 "새 버전"을 붙이던 것 → `AppUpdater.isNewer`.
- 함께 확인한 경계: `HistoryEntry` 검증·정규화·길이 상한(제목 60·노선명 24 코드 포인트)·이모지 절단, `RideBook` begin/complete(지하철·버스·웹훅)·12시간 초과·시계 역행·중복·10건 상한·삭제/초기화/clearAll·손상 원문 백업·BOM 전용, `HistoryText` 자정·월말·연말·KST/UTC·소요 시간 반올림, `CommuteShortcuts` 우선순위 6조합, `BatteryGuide` 상태 5조합×배지/문구·intent 상수, `BackupCodec` history export/parse/apply/validate/bad_type/bad_section/상한/지문, `TriggerServer` HTTP 엣지, 짧은 구간 pre-alert, v0.1.13 수정분 재확인, 6개 언어 README·CHANGELOG·릴리스 노트 계약.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 3807 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기의 원탭 출퇴근바·하차 기록 카드·배터리 카드와 ColorOS 설정 화면 이동, 화면 꺼진 상태의 서비스 기록은 미검증(v0.1.13과 같은 한계).

## 30. v0.1.15 실측 평균 제안·보정 칩·도착 시각 복사·교차 보안/파서 감사 (2026-12-27)

- 외부 데이터가 필요 없는 규칙은 순수 Java로 모았다: `RideAverage`(같은 노선·승차역·하차역의 유효 하차 기록 표본 수·평균 ms·분 반올림 1~600·현재 예상 분·보정 델타 ±30·칩/설명/토스트 문구), `ArrivalShare`(진행 중/일시정지 공유 한 줄·남은 시간 문구·60 코드 포인트 구간 이름·토스트 문구). Android 쪽은 `MainActivity`(탑승 중 COUNTDOWN 카드: `RideBook.pendingRide()`+`history()`로 평균 제안 칩·`−1분/+1분/+5분` 보정 칩·[도착 시각 복사] 버튼과 `copyToClipboard`)에 적용했다.
- v0.1.15 감사에서 재현·수정한 결함: (1) `DiagnosticLog.SECRET_PAIR`가 키 뒤 따옴표를 구분자로 보지 않아 JSON의 `{"password":"…"}`, `"token"`, `"cookie"`, `"session_id"`를 통째로 통과시키고, 밑줄·하이픈 접두사가 붙은 키(`access_token=`, `refresh_token=`, `client_secret=`, `x-api-key`, `my_password=`)를 단어 경계 때문에 가리지 않던 것 → 식별자 접두사 허용·키 전체 이름 보존·따옴표 값 안쪽 가림(`Matcher` 루프); (2) `Cookie:`/`Set-Cookie:` 헤더가 첫 값만 가려지고 나머지 쿠키가 남던 것 → `COOKIE_HEADER`로 줄 끝까지 `Cookie: [redacted]`; (3) `AppUpdater.parseReleaseJson`이 `JsonParser.parseValue()`만 써서 `{…} x`·`{…}{}` 같은 뒤따르는 쓰레기 문자를 받아들이던 것 → `parseDocument()`로 문서 전체 확인; (4) `tag_name`·자산 `name`·`browser_download_url`·`name/body/html_url/digest`의 비문자열을 `String.valueOf`로 문자열화해 받아들이던 것과 공백만 있는 `tag_name`이 빈 버전으로 통과하던 것 → 비지 않은 문자열만, 비문자열은 빈 값/자산 건너뜀; (5) `JsonParser.number()`가 `1e999`(Infinity)를 통과시켜 자산 크기가 `Long.MAX_VALUE`가 되던 것 → NaN/Infinity 거절(`1e308`은 유지); (6) `prerelease:"true"`·`draft:1` 같은 비불리언을 참으로 읽던 것 → JSON 불리언만 참.
- 함께 확인한 경계(결함 없음): `BackupCodec` 재귀 하강 `JsonReader`의 공식 객체 문법(멤버 쉼표 누락·뒤 쉼표 `{"a":1,}`·`{,}`·이중/앞 쉼표·콜론/따옴표 누락·루트 뒤 바이트·중첩 객체/배열 뒤 쉼표 → `bad_json`, 중복 키 마지막 값 우선), `DiagnosticLog` OpenPGP 개인키 블록(CRLF·소문자·잘린 블록·여러 블록 → `[redacted]`)과 평범한 단어 보존(`privacy key note`·`cookie recipe`·`mytoken=5`·`tokenize this input`), `AppUpdater` SemVer 프리릴리스 숫자 비교(`0.1.15-beta.2 < 0.1.15-beta.10`, `1.0.0-rc.2 < 1.0.0-rc.10`, 숫자 < 영숫자, 짧은 쪽 낮음, 프리릴리스 < 정식, 빌드 메타데이터 무시), v0.1.14 합계·ASCII 버전 비교·RFC 8259 숫자·v0.1.13 PEM/제어 문자 수정분, v0.1.14 `HistoryText`·`CommuteShortcuts`·`BatteryGuide` 유지.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 3915 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기(OPD2515·iPhone·360dp 폰)에서의 평균 제안 칩·3개 보정 칩·[도착 시각 복사] 버튼 렌더링과 클립보드→메신저 붙여넣기, 인앱 업데이트 설치는 미검증(v0.1.14와 같은 한계).

## 31. v0.1.16 실측 신뢰도 배지·도착 시각 상세 공유·환승역 알림·교차 감사 (2026-12-27)

- 외부 데이터가 필요 없는 규칙은 순수 Java로 모았다: `RideAverage`(최소/최대 소요 시간·범위 문구 `rangeLabel`·신뢰도 배지 `reliability`(2회 참고용·3~4회 보통·5+ 높음)·한 줄 요약 `summary`·기록 배지 `entryBadge`·비교 문구 `compare`·평균 0 이하 빈 라벨), `ArrivalShare`(상세 한 줄 `detailMessage`·일시정지 상세 `pausedDetailMessage`·미리 알림 시각 `preAlertText`/`preAlertInMs`/`preAlertSetting`·조각 정리 `join`/`clean`·남은 시간 600분 상한), `TransferAlert`(구간 안 환승역 후보 `candidates`·울림 기준 `alertStopsLeft`·한 번 울림 `shouldFire`·칩/제목/본문/상태 문구). Android 쪽은 `MainActivity`(탑승 중 카드: 평균 칩 설명·환승역 칩·상세 공유 복사 / 최근 하차 기록 카드: 구간 요약·기록별 비교 배지), `NextStopService`(환승역 알림 상태·틱커 한 번 울림·미리 알림 조회자 `tripPreMode`/`tripPreValue`/`tripPreAlertFired`·`resetTransferAlert`), `AlightRunner`(`transferAlert`·`NOTI_TRANSFER_ID = 4304`)에 적용했다.
- v0.1.16 감사에서 재현·수정한 결함: (1) `DiagnosticLog.AUTH_VALUE`·`SHELL_CMD`의 `\s+`가 줄바꿈을 넘어 다음 줄을 가리던 것 → `[ \t]+`; (2) `DiagnosticLog`가 lowerCamelCase 비밀 키(`accessToken=`·`refreshToken=`·`clientSecret=`·`idToken=`·`myPassword=`·`sessionId=`·`xApiKey=`·`privateKey=`)를 대소문자 구분 없음 때문에 놓치던 것 → `CAMEL_SECRET_PAIR`로 먼저 가림(키 이름 보존·따옴표 값 안쪽); (3) `AppUpdater`가 숫자 없는 정규화 버전(`vv`→`v`·`v-`·`v.`·`v+`)을 버전으로 받고 `apkFileName(\"v\")`가 `NextStop-.apk`를 만들던 것 → `isVersionToken`을 `parseReleaseJson`·`fallbackRelease`·`apkFileName`·`pickApkAsset`에 적용; (4) v0.1.15 `ArrivalShare.remainingText` 상한 없음(`Long.MAX_VALUE` → 거대한 분 수) → 1~600분 클램프; (5) v0.1.15 `RideAverage` 라벨/설명이 평균 0 이하에서 \"약 1분\"을 지어내던 것 → 빈 문자열.
- 함께 확인한 경계(결함 없음): `DiagnosticLog`의 `access_token=`·`refresh_token=`·`client_secret=`·`id_token=`·`my_password=`·`x-api-key`·`x-session-id` 가림과 평범한 단어 보존(`mytoken=5`·`privacy key note`·`tokenize this input`·`cookie recipe`), 따옴표 JSON·`Cookie:`/`Set-Cookie:` 헤더 줄 끝·PEM 개인키 가림; `AppUpdater` 400자리 정수 → `null`, `1e999`/`-1e999` → `null`( `1e308` 유지), 비문자열 필드 빈 값·비불리언 `prerelease`/`draft` false; `BackupCodec` 엄격 객체 쉼표 문법(쉼표 누락·뒤 쉼표·`{,}`·루트 뒤 문자 → `bad_json`), 400자리 정수 → `bad_json`(400자리 숫자 문자열은 0으로 폴백, 예외 없음), `1e999`/`-1e999` → `bad_json`, `1e308` 허용, 비문자열 텍스트 필드·숫자 아닌 숫자 필드 → `bad_type`, 불리언 `schema` → `bad_schema`, 객체 `pinned` → `bad_type`(문자열/숫자 `pinned`는 기존 허용 규칙 유지); v0.1.15 수정분(PEM·제어 문자·strictObjectStructure·parseDocument·SemVer 프리릴리스) 유지.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4008 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기(OPD2515·iPhone·360dp 폰)에서의 신뢰도 배지·기록별 비교 배지·환승역 칩·환승역 알림·상세 공유 복사, 인앱 업데이트 설치는 미검증(v0.1.15와 같은 한계).

## 32. v0.1.17 시간 비례 추정 정거장 정직 표기·총 정거장 미상 분 단위 안내·정체 시 도착 시각 변경 (2026-12-28)

- 외부 데이터가 필요 없는 규칙은 순수 Java로 모았다: `StopEstimate`(시간 비례 추정 정거장 `stopsFor`·남은 줄 `remainingLabel`·미리 알림 표기 `preAlertLabel`·카드 미리 알림 줄 `cardPreLine`·정거장 수 미상 안내 `unknownStopsNotice`), `DelayNotice`(실측 평균 대비 지연 분 `measuredDelayMinutes`·`late`·`headline`·도착 예정 시각 변경 한 줄 `line`), `RideCountdown.remainingStopsFor`(비율 식 단일화), `CountdownNote.duration` `Long.MIN_VALUE` 보강. Android 쪽은 `MainActivity`(탑승 카드 남은 줄·미리 알림 줄·맨 위 정체 콜아웃·실측 평균 도우미 `tripAverageMinutes`·정거장 수 미상 콜아웃/분 입력칸 `buildUnknownStopsPreNotice`·노선 카드 2종·설정 안내·미리 알림 미리보기 `effectivePreLabel`·환승역 문구), `NextStopService`(`tripPreText`·`tripWhenText`·`ACTION_TRIP_START`의 `stops<=0` 분 해석), `TransferAlert`(상태·토스트), `ArrivalShare`(미리 알림 표기, 총 정거장 수 인자)에 적용했다.
- v0.1.17 감사에서 재현·수정한 결함: (1) `CountdownNote.duration(Long.MIN_VALUE)`가 `Math.abs(long)` 넘침으로 음수 크기(`−1537…분`)를 만들던 것 → double 크기로 먼저 변환; (2) 기존 `remainLine()`이 아주 큰 남은 시간에서 `(int) Math.ceil(...)` 넘침·상한 없음이던 것 → `StopEstimate.remainingLabel`이 1~600분으로 클램프; (3) `NextStopService`의 `ACTION_TRIP_START`가 `stops<=0`으로 분 모드로 바꿀 때 정거장 모드(1~2) 클램프를 먼저 거쳐 외부 Intent의 `pre_value=7`(분)이 2분으로 꺾이던 것 → 분 모드(0~30)로 다시 정규화; (4) 비율 식이 `RideCountdown`·`StopEstimate`에 중복되지 않게 `remainingStopsFor`로 단일화.
- 함께 확인한 경계(결함 없음): 총 10정거장 20분 중 10분 경과 → 추정 5정거장(시간 비례), 정체 +5분 보정 뒤 8정거장과 카드 맨 위 `정체 · 도착 예정 … → … (+5분)`; 총 정거장 0 → 분 모드 2분 전 `PRE_ALERT`·`ALIGHT` 1회·`남은 N분`·`정거장 수 미상(분 단위)`; 일시정지 중 보정 + 재개 → 보정된 남은 시간으로 `PRE_ALERT`·`ALIGHT` 각 1회; 도착 직전(30초 남음) +5분 연장 → 미리 알림 재발 0회·하차 1회·하차 뒤 보정 무시·`AlightRunner.fire`에서만 미디어 일시정지 1회; `Long.MAX_VALUE`/`Long.MIN_VALUE` 보정·남은 시간 클램프; v0.1.16 `preAlertPlan`·`TransferAlert` 후보·`preLabel` 설정 이름 유지.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4124 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기(OPD2515·iPhone·360dp 폰)에서의 `시간 기준 약` 줄 줄바꿈·정체 콜아웃·정거장 수 미상 노선의 분 입력과 저장, 인앱 업데이트 설치는 미검증(v0.1.16과 같은 한계).

## 33. v0.1.18 하차 알림 음성 안내·추정정거장/마스킹 심층 감사 (2026-12-28)

- 외부 데이터가 필요 없는 규칙은 순수 Java로 모았다: `VoiceGuide`(미리 알림·환승역·하차 음성 문구, "→"·"·" 읽기 정리 `spokenLabel`, 한 줄·80 코드 포인트 `clean`), `DiagnosticLog`(접기 먼저 → 마스킹, `BLANKS` 가로 공백 집합, 확장 `SECRET_PAIR`/`CAMEL_SECRET_PAIR`/`AUTH_VALUE`/`SHELL_CMD`/`PIPE_SU`), `ClockText.addClamped`/`subClamped`(넘침 포화), `StopEstimate.MAX_REMAINING_MINUTES = 660`, `DelayNotice.MAX_DISPLAY_MINUTES`, `TransferAlert.status(…, stopsBefore)`·`setToast(station, stopsBefore)`, `AppUpdater` 엄격 자산(URL 있는 자산만 선택 · digest 문자열/null · size 유한·음수 아님)과 `SAFE_APK_NAME`의 `+`. Android 쪽은 `VoiceAnnouncer`(TextToSpeech · 한국어/기본 언어 폴백 · `QUEUE_FLUSH` · 8초 유휴 `shutdown` · 예외 무시), `AlightRunner`(미리 알림·환승역·하차에서 음성 안내 호출, `prefText` 패키지 공개), `MainActivity`(음성 안내 토글·환승역 `stopsBefore` 전달), `AlightSettings.KEY_VOICE_GUIDE`(기본 꺼짐), `AndroidManifest.xml`(`<queries>` TTS_SERVICE · versionCode 28/0.1.18)에 적용했다.
- v0.1.18 감사에서 재현·수정한 결함: (1) `DiagnosticLog.text()`가 마스킹을 접기보다 먼저 해 `token\n=abc`·`token\u3000=abc`·`token\u00A0=abc`·`token\u200B=abc`가 `token =abc`로 접히며 마스크를 빠져나가던 것 → 접기 먼저 + `isBreakOrControl` 확장; (2) `SECRET_PAIR`/`CAMEL_SECRET_PAIR`가 구분자 없는 합성 키(`accesstoken`·`ACCESSTOKEN`·`authtoken`·`refreshtoken`·`clientsecret`·`userpassword`·`sessiontoken`·`idtoken`), 숫자 접미(`token2`·`password1`·`access_token2`·`apiKey2`·`myAccessToken2`), `_`/`-` 꼬리(`access_token_v2`·`client_secret_key`·`my_password_2`·`x-api-key-v2`), 배열 키(`token[]=`), PascalCase 접두(`AccessToken`·`ClientSecret`·`NewPassword`·`MySessionId`·`XApiKey`), 유니코드 공백 구분자(`clientSecret\u00A0=`)를 놓치던 것 → 확장 키 그룹 + `BLANKS`; (3) `AUTH_VALUE`/`SHELL_CMD`/`PIPE_SU`가 유니코드 공백(`Bearer\u00A0…`, `adb\u00A0shell`, `|\u3000su`)을 구분자로 보지 않던 것 → `BLANKS`(줄바꿈 제외); (4) 600분 예상 + 60분 정체 보정의 실제 최대 660분을 `StopEstimate`·`DelayNotice`가 600분에서 잘라 카드 ETA와 정체 콜아웃 ETA가 어긋나던 것 → 660분 상한; (5) `DelayNotice`의 nowMs+rem·nowEta−adj, `RideAverage.currentMinutes`의 totalMs+adjust(`Long.MAX_VALUE`+보정 → 음수 → 0분), `CountdownNote.adjustLine`/`progressPermille`, `RideCountdown.remainingMs`/`adjustedTotalMs`, `ArrivalShare.preAlertText`의 넘침 → `ClockText.addClamped`/`subClamped` 포화; (6) 바로 다음 역이 환승역일 때 `TransferAlert.status`가 실제 1정거장을 `2정거장 남음`으로 적고 토스트도 `1정거장 전`이라 하던 것 → `stopsBefore` 인자 오버로드; (7) `pickApkAsset`이 URL이 빈 자산을 골라 `no url`로 실패하던 것 · 비문자열 `digest`·불리언/배열/객체/음수/1e308 `size` 자산을 받던 것 → 자산 버리기; (8) `isSafeApkName`·`UpdateProvider.SAFE_APK`가 SemVer `+` 빌드 메타데이터를 거부해 `apkFileName("1.0.0+build.7")`이 설치 단계에서 `unsafe update file name`으로 실패하던 것 → `+` 허용.
- 함께 확인한 경계: `DiagnosticLog` 평범한 단어 보존(`mytoken=5`·`MYTOKEN=5`·`tokenize`·`Secretary`·`PasswordManager`·`SessionIdle`·`monkey=1`·`privacy key note`·`cookie recipe`), PEM·Cookie 헤더·따옴표 JSON 유지; 일시정지/재개+보정 3,000스텝 상태 기계 퍼징(미리 알림 ≤1·하차 1·정지 중 이벤트 0); ±60분 보정 상한(60분에서 +1분 무시·−60분 복원); 총 정거장 0 ↔ 양수 전환(`preAlertPlan` 0/1→분·2+→정거장, `StopEstimate` 라벨, `ArrivalShare.preAlertInMs`); `Long.MAX_VALUE`/`Long.MIN_VALUE` 포화; `RideCountdown`·`TransferAlert`·`BackupCodec`·`StopEstimate` 순수 Java 유지, 권한 8개·다이얼로그 4개 계약 유지.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4192 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, `aapt2 dump xmltree`(TTS_SERVICE query). APK `NextStop-0.1.18.apk` (605,339 bytes · SHA-256 `d9c82dc13d68e505c1b91499c5ca69f7ba68891ac192d91d427a619df34cc0dd`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 음성 안내 재생(기기 TTS 엔진·한국어 음성·이어폰 ducking), 음성 안내 토글 렌더링, 660분 콜아웃 ETA·다음 역 환승 상태 줄, 인앱 업데이트 설치는 미검증(v0.1.17과 같은 한계).


## 34. v0.1.19 크리스탈 유리 탭 바·릴스 9대 공식·히어로 우선 리디자인·심층 감사 (2026-12-28)

- 외부 데이터가 필요 없는 규칙은 순수 Java로 모았다: `UiSpec`(여백 8·16·24·`snapSpacing`·`onGrid`·동심원 `concentric`/`isConcentric`·그림자 0/4·터치 48·`HERO_SP 40`·`TABULAR_FEATURES "tnum"`·유리 등급 `glassTier`·`barWidthDp`·선택 알약 반투명 범위 `pillFillInRange`), `LiquidGlassTabBarModel`(셀 폭·알약 위치/높이·`dragPosition`/`indexAtX`/`exceedsSlop`·1.07× `GRAB_SCALE`·`emphasisScale`·스프링 `stepSpring`/`settled`/`settleFrames`·`grabDurationMs`·`slotWidthDp`/`labelsFitAt360`), `StopEstimate.heroHeadline`/`heroSubline`(히어로 숫자·보조 줄), `RideAverage.ADJUSTED_MAX_MINUTES = 660`, `ArrivalShare.MAX_REMAINING_MINUTES = 660`, `DiagnosticLog` FORMAT 문자 접기, `VoiceGuide.capSpeech`/`spokenLabel`, `AppUpdater` `pickShaAsset`·`ZERO_READ_LIMIT = 64`·`isBlankColumn`. Android 쪽은 `LiquidGlassTabBar`(드래그·스프링·햅틱·64dp 캡슐·3탭), `LiquidGlassDrawable`(그라데이션 0% 단색 유리·1.25~1.5dp 스펙큘러 림·렌즈 오벌·반투명 선택 알약·`setIndicatorPosition`/`animateIndicatorScale`), `GlassDock`(블러·스냅샷 제거, 자동 숨김만), `Views`/`MainActivity`(히어로 카드·`selectedButton`·`roundedStroke`·"자세히 보기" 아코디언·8/16/24dp 간격 스윕·무채색 반전 잉크 팔레트 #FFFFFF/#000000·#F5F6F8/#141414)에 적용했다.
- 디자인 원리 출처: `Kashifstar151/rn-liquid-glass-bottom-tabs`(플로팅 캡슐·드래그 이동·확대·스프링 스냅·3단계 폴백 — 원리만 참고, 라이브러리 미사용), `@leem0gi` 릴스 1탄(동심원 모서리·그림자 1~2단계·강조색 1곳·아이콘 1세트)·2탄(여백 8·16·24dp·묶음 8dp·묶음 사이 24dp·시작선 하나·터치 48×48dp·인접 버튼 8dp), 실기기 피드백 3건(PayCal v0.4.1 서리 블러 제거, PadCTS v1.2.5 선택 알약까지 반투명 유리, 전면 리디자인). 참고 앱: 카카오지하철·네이버지도·Transit(히어로 숫자·접이식 상세·하단 캡슐 바 — v0.1.20 후보의 알림 액션 버튼·음성 미리 듣기·실시간 도착 정보 근거).
- v0.1.19 감사에서 재현·수정한 결함: (1) `DiagnosticLog`가 `Character.FORMAT`(U+200E/U+200F/U+202A–202E/U+2066–2069/U+00AD/U+061C/U+034F)을 공백·제어로 보지 않아 `token\u200E=abc`가 마스크를 빠져나가던 것 → `isBreakOrControl` + `BLANKS`; (2) `VoiceGuide.spokenLabel`이 한쪽에만 공백이 있는 화살표(`서면→ 노포`·`서면 →노포`)에서 두 칸 공백·어색한 띄어쓰기를 만들고, 80자 상한이 구간 이름에만 걸려 완성 문구가 170자를 넘기던 것 → 공백 통째 치환 + `capSpeech`; (3) `VoiceAnnouncer`가 생성자 안 동기 `onInit(ERROR)`를 버리고 죽은 엔진을 8초 쥐던 것, 초기화 중 대기 문구 교체 시 8초 타이머를 다시 잡지 않던 것 → `earlyDone`/`earlyStatus` + `removeCallbacks`/`postDelayed`; (4) `RideAverage.currentMinutes` 상한 600이 +보정 10분을 잘라 `DelayNotice.measuredDelayMinutes`가 0이 되던 것 → 660, `ArrivalShare.MAX_REMAINING_MINUTES` 600→660; (5) `AppUpdater.pickShaAsset`이 URL 없는 `.sha256` 자산을 먼저 골라 실패하던 것 → URL 있는 정확한 `<apk>.sha256`만; (6) `sha256Hex`/`downloadVerified`/`downloadBytes`/`readText`가 0바이트를 무한히 돌려줄 때 무한 루프였던 것 → `ZERO_READ_LIMIT = 64`; (7) `.part`를 `FileOutputStream`으로 열어 경합·심볼릭 링크에 취약하던 것 → `FileChannel.open(..., CREATE_NEW, WRITE)` + `force(true)`; (8) `isBlankColumn`이 FORMAT 문자만 있는 열 이름을 통과시키던 것 → `Character.FORMAT` 접기.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4289 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`. 실제 기기(OPD2515·iPhone·360dp 폰)에서의 크리스탈 유리 탭 바 렌더링·드래그/스프링/햅틱 체감·히어로 숫자 줄바꿈·"자세히 보기" 접힘·새 팔레트 대비·인앱 업데이트 설치는 미검증(v0.1.18과 같은 한계).

## 35. v0.1.20 알림 액션 버튼·음성 미리 듣기/이어폰 전용·5종 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.19 벤치마크 후보)**: 카카오지하철·Transit의 탑승 알림은 앱을 열지 않고 알림에서 바로 남은 시간을 늘리거나 도착을 완료하는 액션 버튼을 제공하고, 카카오지하철은 이어폰 착용 시 음성으로 하차를 안내한다. 네이버지도는 안내 시작 전에 음성 안내를 미리 들어 볼 수 있다. v0.1.19 릴리스 노트(v0.1.20 후보 ① 알림 액션 버튼 · ② 음성 미리 듣기·이어폰 전용)를 이번 릴리스에서 구현했다. API 확인: Android `AudioManager.getAudioDevicesForAttributes(AudioAttributes)`(API 33+), `getDevices(GET_DEVICES_OUTPUTS)`, `AudioDeviceInfo.TYPE_*`(2 스피커·3 유선 헤드셋·4 유선 헤드폰·7 BLUETOOTH·8 A2DP·22 USB_HEADSET·23 HEARING_AID·26 BLE_HEADSET·27 BLE_SPEAKER·30 BLE_BROADCAST) — 모두 권한 없음. 참고 앱: 카카오지하철·네이버지도·Transit.
- 외부 데이터가 필요 없는 규칙은 순수 Java로 모았다: `VoiceRoute`(개인용 오디오 장치 판정 `isPersonalAudioType`/`anyPersonal`·`announceAllowed`·`outputStatus`), `VoiceGuide.previewText()`(미리 듣기 문장), `AlightSettings.KEY_VOICE_EARPHONE_ONLY`(기본 꺼짐), `SettingsGroups.alertSubtitle` 5인자(음성 안내 표시), `UiSpec.pillFillAlpha(boolean)`·`LiquidGlassTabBarModel.indexAtX` 수정. Android 쪽은 `NextStopService`(알림 액션 `[+5분 연장]`·`[도착 완료]`·`[일시정지/재개]`, `ACTION_TRIP_COMPLETE`, `NOTIFY_EXTEND_MINUTES=5`, 800ms 중복 탭 방어, `PendingIntent.getForegroundService` + `FLAG_IMMUTABLE`, `completeTripInternal`), `AndroidMediaOutput.personalAudioConnected()`(API 33 `Api33` 홀더 + 이하 `GET_DEVICES_OUTPUTS`), `VoiceAnnouncer`(이어폰 전용 검사·설정 우회 `preview()`), `MainActivity`([미리 듣기] 버튼·미리 듣기 문구·이어폰 전용 토글·지금 오디오 출력 한 줄·묶음 요약)에 적용했다.
- v0.1.20 5종 감사(`reference-skills/README.md`: ponytail·security-audit-skill·impeccable·taste-skill·ECC)에서 재현·수정한 결함: (1) `UiSpec.pillFillAlpha()`가 선택 알약의 반투명 알파 대신 255(불투명)를 돌려주던 모순 → `pillFillAlpha(boolean dark)` 0x20/0x3A; (2) `LiquidGlassTabBarModel.indexAtX()`가 셀 폭 0인 막대에서 0번 탭으로 오인 → `-1`; (3) `TriggerServer.respond()`의 같은 가지 삼항·미사용 변수 → 제거(동작 동일); (4) 알림 액션 PendingIntent·종료 상태·중복 탭·이어폰 판정 실패 닫힘을 소스 계약과 상태 기계 테스트로 고정. 미리 듣기 토스트도 "음성 엔진이 없으면 들리지 않습니다"로 정직하게 바꿈.
- 함께 확인한 경계: `VoiceRoute` 장치 종류 매트릭스(포함 8종·제외 6종·0/−1/99), `anyPersonal` null/빈/스피커만/스피커+블루투스, `announceAllowed` 6조합, `VoiceGuide.previewText()` == `preText(...)` 및 80 코드 포인트, `SettingsGroups.alertSubtitle` 음성 안내 on/off·빈 미리 알림, `indexAtX` 셀 경계·여백 밖·0폭·count 0, `TriggerServer` POST 폼/GET 본문 token+label, v0.1.19 UI 계약(40sp 히어로·1.07×·서리 블러 0%·순수 #FFFFFF/#000000) 유지.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4340 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`. APK `NextStop-0.1.20.apk` (613,531 bytes · SHA-256 `a4ce1873f2864785857df1494951ae177f84013e857d5690a762be0a7887a837`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 알림 액션 버튼 표시·잠금 화면 탭·이어폰/블루투스 감지·미리 듣기 TTS 소리·인앱 업데이트 설치는 미검증(v0.1.19와 같은 한계).

## 36. v0.1.21 알림 종류별 액션·미확인 재진동·음성 세부 선택·숫자 입력 통일·교차 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.20 후보 + 이슈 #1)**: Transit의 GO 설정은 알림별 음성 안내·헤드폰 전용·음성 선택 같은 세부 설정을 제공하고, 카카오지하철은 내릴 역에서 긴급하게 알람이 한 번 더 울린다고 안내한다. Walker(뚜벅이)는 시간표 기반 안내를 "지금 탔어요/내렸어요" 버튼으로 보정하게 한다. v0.1.20 릴리스 노트의 v0.1.21 후보 ②(알림 종류별 액션 확장 + 도착 알림 [다시 타기]) · ③(음성 속도·문구 길이·종류별 선택)과 GitHub 이슈 #1의 3차 검수 제안(미확인 시 한 번 더 진동 · 도착 알림의 하차 확인 우선)을 이번 릴리스에 반영했다. 참고: Transit GO <https://help.transitapp.com/article/549-how-to-use-go>, Walker <https://apps.apple.com/us/app/walker-commute-helper/id6834954713>.
- **의도적 범위**: 실시간 열차 도착 API(공공데이터 키 필요 — v0.1.22 후보), 환승 두 구간 이어 타기(이슈 #1 2차 검수 — v0.1.22 후보), 날짜·시간 입력칸(NextStop에는 없음), 커스텀 알림 레이아웃(RemoteViews).
- 외부 데이터가 필요 없는 규칙은 순수 Java로 모았다: `AlertFollowUp`(10/20/30초 지연 `parseDelay`·`delayMs` 5~60초 클램프·`shouldSchedule`·`stillPending`·`statusLine` 4상태·`nudgeTitle`/`nudgeBody`), `NumericInput`(ASCII 0~9 · 범위 검증 `validate` · 명시적 오류 문구 `잘못된 값입니다 (허용 범위: 1~30분)` · 1단위 `step`), `VoiceGuide`(속도 `normalizeSpeed`/`speechRate`/`speedLabel` · 짧게 읽기 `destination`/`preText(…, brief)`/`alightText(…, brief)`/`transferText(…, brief)` · 종류별 `allows`), `UiSpec.scaleAlpha`, `NarrowLayout.READABLE_WIDTH_DP`/`contentLeftDp`, `DiagnosticLog.clean`/`isUnsafe`, `AppUpdater.isAllowedCheckUrl`/`isAllowedTagLocation`. Android 쪽은 `NextStopService`(`ACTION_TRIP_AGAIN`·`ACTION_ALERT_ACK`·`tripActionFor`·`saveLastTrip`/`restartLastTripInternal`/`hasLastTrip`), `AlightRunner`(미리·환승 알림 액션 3개, 하차 알림 [확인] 65·[다시 타기] 66, `scheduleFollowUp`/`cancelFollowUp`/`acknowledgeAlert`), `VoiceAnnouncer`(종류별 토글 · `setSpeechRate`), `Views`(`numberBox`/`NumberBox`: −/+ 스텝 · 숫자 직접 입력 · NumberPicker 휠 피커 · 인라인 오류 · 큰 글꼴 3줄), `MainActivity`(음성 세부·재진동 설정 · 숫자 입력 5곳 변환 · 960dp 상한 topBar · onResume 폐기), `UpdateCenter.latestUrl` 재검증에 적용했다.
- **교차 패치(PadCTS v1.2.8 · SmoothOS v0.3.8) 확인**: ① `LiquidGlassDrawable.setAlpha`는 NextStop에서 이미 `scaled()` 배율 방식이라 알파 덮어쓰기 결함이 없었고, `UiSpec.scaleAlpha` 공용 함수로 단일화(탭바 `setAlpha` 호출 0). ② `Diagnostics.tail(raw, max <= 0)`에 해당하는 메서드는 NextStop에 없음 — `BackupCodec.cap` 빈 값 · `RideBook.sanitizeHistoryText` 1자 바닥 · `summarizeBody(body, 0)` 무제한을 경계 테스트로 고정. ③ `?` 도움말 UI 없음(해당 없음). ④ AppUpdater API/태그 폴백 리다이렉트 호스트 검증·`html_url` 검증·`summarizeBody`의 `DiagnosticLog.clean` 정제·URL 백슬래시 거부 반영.
- **의도적으로 넣지 않은 것**: NumberPicker 내부 EditText의 직접 편집(범위 밖 입력을 조용히 클램프하므로 포커스 차단, 직접 입력은 검증된 바깥 EditText), 모든 날짜·시간 피커(해당 입력 없음), 알림 [다시 타기]에 보정 프리셋(v0.1.22 후보).
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4404 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`. APK `NextStop-0.1.21.apk` (621,723 bytes · SHA-256 `477b1cb69e63adc42a7cbc54a1e81790360c89dc6a65551803fd68dfc8b45b4e`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 알림 액션·[다시 타기]·재진동 타이밍·음성 속도/짧게 읽기/종류별 토글·숫자 입력칸(휠·스텝·직접 입력·오류)·인앱 업데이트 설치는 미검증.

## 37. v0.1.22 [다시 타기] 지연 보정 프리셋·최근 기록 재시작·환승 두 구간 이어 타기·입력 초안·업데이트 카드 메타 (2026-12-29)

- **조사(공개 자료 + v0.1.21 후보 + 이슈 #1 2차 검수)**: Moovit Help Center "Live Directions & Get Off Alerts"(단계별 안내, 안내 카드를 밀어 다음 단계 보기 — 2026-12-28 갱신) · Moovit Android User Guide("You can also advance to the next step by pressing 'done'") · Transit GO <https://help.transitapp.com/article/549-how-to-use-go>("GO is not supported on multimodal trips", 승차·하차·대기 상태 구분 — 2026-09-15 갱신) · Transit Rate-My-Ride 문서(승차·대기·하차 판별, 2026-03-11). 이슈 #1 2차 검수 댓글(2026-12-27): 환승역 알림만 울린 시점에 다음 타이머가 시작되지 않아야 하고, 대기 시간이 이동 실측 평균에 섞이지 않아야 하며, 중간에 취소하거나 앱을 다시 열어도 종료한 구간의 알림이 재발하지 않아야 한다.
- **교차 패치(PadCTS v1.3.0 · PayCal v0.4.5)**: ① 입력 초안 보존(GlassOpacity.Draft → `NumericInput.Draft`, `Views.NumberBox` 초안 생성자·`draft()`·`applyDraft`, `MainActivity` 4개 초안 + `onSaveInstanceState`/`onCreate`). ② 업데이트 카드 릴리스 노트 요약·APK 크기·대기 APK 메타(AppUpdater `summarizeLine`/`formatBytes`/`apkAssetSize`/`pendingMetaLine`, UpdateCenter `latest_apk_size`/`PendingMeta`/`pendingMeta`). ③ PayCal v0.4.5의 NumberPicker 조용한 클램프 차단·릴리스 노트 정제 규칙은 v0.1.21에서 이미 반영되어 있어 그대로 유지(`FOCUS_BLOCK_DESCENDANTS` on NumberPicker only, `DiagnosticLog.clean`).
- 외부 데이터가 필요 없는 규칙은 순수 Java로 모았다: `RideRestart`(±60 정리·`adjustLabel`·`adjustMinutesFromMs`·`clampPresetForTrip`·`sameSegment`/`presetFor`·`restartNote`·`restarteable`·`fromHistory`), `TransferLink`(Segment/Link 유효성·`of`·`encode`/`decode`(6필드·512자·줄바꿈 거부)·`forFirst`·`secondCandidates`·`describe`/`describeSegment`·`directionText`·`waitingHero`/`waitingOverline`/`waitingDetail`/`waitingNote`/`waitingFgText`/`boardToast`/`boardLabel`/`connectToast`), `NumericInput.Draft`/`canonical`/`draftText`, `AppUpdater.summarizeLine`/`formatBytes`/`apkAssetSize`/`pendingMetaLine`. Android 쪽은 `NextStopService`(`ACTION_TRANSFER_BOARD`·`ACTION_TRANSFER_CANCEL`, `transferWait`/`pendingNext`, `enterTransferWaitIfPlanned`/`boardTransferInternal`/`transferAction` 67·68, `updateLastTripAdjust`, 프리셋·구간 저장) · `AlightRunner`(하차 알림 [탑승 확인] 67) · `Views.NumberBox` 초안 · `MainActivity`(환승 대기 카드·인라인 연결·기록 [다시 타기]·업데이트 카드 문구) · `UpdateCenter`(크기·`pendingMeta`).
- **감사에서 재현·수정한 결함**: (1) 음수 프리셋이 짧은 구간을 즉시 도착으로 만들 수 있음 → `clampPresetForTrip`; (2) 정거장 수 상한 누락(startTrip·startTripInternal·restartLastTripInternal) → 0~600; (3) 저장된 마지막 탑승 라벨 무정제 → `RideBook.sanitizeHistoryText(rawLabel, 60)`; (4) `TransferLink.decode`의 끝 줄바꿈 허용 → 자르기 전 거부 + 512자 상한; (5) 입력 초안 원문 무정제 → `NumericInput.draftText`(제어 문자 제거·18자); (6) `shouldStay()`에 환승 대기 누락 → 포함.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터 키 필요 — v0.1.23 후보), 3구간 이상·여러 환승 쌍(한 쌍만 저장), 환승 대기 경과 시간 표시(v0.1.23 후보), 날짜·시간 입력칸(없음), 커스텀 알림 레이아웃.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4469 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`. APK `NextStop-0.1.22.apk` (634,011 bytes · SHA-256 `1ce640c91cc25fdf6540e1e4ded88f0c3822428e59b293d1d2c99da61d8c9bf7`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 환승 대기 카드·알림 [탑승 확인] 탭 전달·[다시 타기] 프리셋 재시작·입력 초안 복원·업데이트 카드 표시·대기 APK 메타 읽기·인앱 업데이트 설치는 미검증.

## 38. v0.1.23 환승 대기 경과 시간·다음 구간 요약·취소 확인·재시작 복원·리다이렉트 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.22 후보)**: OneBusAway iOS PR #1069 「Improve trip transfer experience」<https://github.com/OneBusAway/onebusaway-ios/pull/1069>(2026-03-07 머지 — 환승 정류장에서 도착 시각 기준 남은 대기 시간을 보여 주고 놓친 출발편은 숨김) · Transit GO 도움말 <https://help.transitapp.com/article/549-how-to-use-go>(2026-09-15 갱신 — "GO is not supported on multimodal trips") · MTA 앱 업데이트 <https://pix11.com/news/transit/mta-app-updates-with-new-interface-and-fresh-arrival-display/>(2026-03-25 — 타고 있는 열차 기준 환승 열차 대기 시간) · `compose-liquid-glass-nav` `LiquidGlassHaptics`(경계를 넘을 때만 `thresholdCrossed` 틱) · Touch gesture 패턴 가이드 <https://uxpatternsguide.com/agent/patterns/touch-gesture.md>(2026-06-13 검증 — release outside / multipoint 취소) · Android Developers "Ensure compatibility with gesture navigation"(2026-12-24 갱신).
- **반영 1 — 환승 대기 UX (`TransferLink` · `NextStopService` · `MainActivity`)**: `waitingElapsedText`(경과 시간: `환승 대기 N분째`/`N시간 M분째`/`1분 미만`/`24시간 이상`, 30초마다 갱신·화면 떼면 정지) · `waitingNextSummary`(별칭·노선·방향·정거장·예상 분·미리 알림 계획) · `cancelConfirmDue`/`CANCEL_CONFIRM_LABEL`/`cancelConfirmNote`/`cancelDescription`(4초 안 두 번째 탭, 새 다이얼로그 없음) · `encodeWait`/`decodeWait`(4필드 `line|from|to|startedAt`, 줄바꿈·512자·4필드 거절, 시작 시각 손상 시 0) · `waitExpired`(6시간) · `NextStopService.transferWaitStartedAt`/`saveTransferWait`/`clearTransferWaitSaved`/`restoreTransferWait`(onCreate·MainActivity.onCreate에서 복원, `[탑승 확인]`·`[환승 취소]`·새 탑승·취소·onDestroy에서 삭제) · `AlightSettings.KEY_TRANSFER_WAIT = "transfer_wait"`.
- **반영 2 — RideRestart 안정화**: `RideRestart.fromHistory`의 `RideBook.sanitizeAlias` 별칭 정제, `Plan.valid()`(노선·역·분 1~600·정거장 0~600·미리 알림 정규 범위), `MainActivity.restartFromHistory` 계획 재검증.
- **반영 3 — 교차 패치 (PadGuard v0.2.7 · PadFont v1.3.0 · SmoothOS v0.4.1 · PayCal v0.4.6)**: ① 탭바 `crossedBoundary`(같은 칸 드래그 오인 수정)·`BOUNDARY_HAPTIC_MIN_MS = 45`·`boundaryHapticDue`·`wasDragging`·`isTapWithin`·`scaleRectInside`(LiquidGlassDrawable 1.07× 알약 캡슐 안 유지)·`ACTION_POINTER_UP`/`gestureCancelled`·NaN/∞ 방어(`indexAtX`/`dragPosition`/`exceedsSlop`/`emphasisScale`). ② AppUpdater `isAllowedCheckUrl` 저장소 경로 한정(`/repos/WaraGe/NextStop…`·`/WaraGe/NextStop…`)·`hasUrlSafeChars`·`hasSafePath`·`isAllowedTagLocation`(`//evil`·다른 저장소·`..`·빈 태그 거절)·`MAX_REDIRECT_HOPS = 5`·원문 Location 사전 검사·`isAllowedDownloadUrl`(`downloadVerified`·`downloadBytes` 모든 홉 검증, loopback HTTP 테스트 이음새만 예외). ③ `NumericInput.draftText` trim 후 18자 상한 · `-0`/`-000`/`+0` NOT_NUMBER · `Views.NumberBox.applyDraft` `restoring` 플래그로 콜백 억제 · `NumericInput.Draft` 유지.
- **감사에서 재현·수정한 결함**: (1) `isAllowedTagLocation`이 protocol-relative `//evil`·다른 저장소·`..` 통과 → 이 저장소 접두사·`hasSafePath`·태그 확인; (2) `isAllowedCheckUrl`이 GitHub 두 호스트의 모든 경로 허용 → 저장소 경로·2048자·문자 검사; (3) 다운로드 리다이렉트가 임의 호스트로 이동 가능 → `isAllowedDownloadUrl` 모든 홉; (4) API 리다이렉트 원문 Location 사전 검사 누락 → `hasUrlSafeChars(rawLoc)`; (5) 탭바 같은 칸 드래그 오인·다중 손가락·바 밖 떼기 → `crossedBoundary`·`isTapWithin`·`ACTION_POINTER_UP`; (6) NaN 좌표가 0번 탭·아이콘 scale NaN → 방어 + `scaleRectInside`; (7) `draftText` 앞 공백이 18자 예산 소모 → trim 후 상한; (8) `applyDraft` 복원 중 콜백 호출 → `restoring`; (9) `fromHistory` 별칭 무정제·계획 미검증 → `sanitizeAlias`·`Plan.valid()`; (10) 환승 대기 상태가 재시작에 사라지고 경과 시간·취소 확인 없음 → `transfer_wait` 복원·30초 갱신·두 번 누르기 취소 확인.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터 키 필요 — v0.1.24 후보), 3구간 이상·여러 환승 쌍(한 쌍만 저장 — v0.1.24 후보), 알림의 [환승 취소] 두 번 누르기(알림 액션은 즉시 취소), 날짜·시간 입력칸(NextStop에는 없음), 커스텀 알림 레이아웃.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4533 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`. APK `NextStop-0.1.23.apk` (638,107 bytes · SHA-256 `b839c6ec50def97f91a24d5c58ad10ed572e1e2247b4c6fabb01a75533ab9a12`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 환승 대기 경과 시간·다음 구간 요약·취소 확인·재시작 복원·탭바 경계 햅틱·인앱 업데이트 리다이렉트·설치는 미검증.

## 39. v0.1.24 환승 연결 확장(3구간·연결 목록)·대기 알림 경과 시간·다운로드 호스트 정확 일치·업데이트 카드 지문/노트 접기·심층 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.23 후보 3번 + 교차 패치)**: Moovit Live Directions(단계별 안내 — 2026-12-28 갱신) · Transit GO 도움말 "GO is not supported on multimodal trips"(2026-09-15 갱신) — 2회 환승(3구간) 사슬의 근거. GitHub 릴리스 자산 302 `Location`은 `release-assets.githubusercontent.com/github-production-release-asset/…?sp=r&…&sig=…` **947자** 서명 URL(2026-12-29 `curl` 실측) — 호스트 정확 일치 + `DOWNLOAD_URL_MAX = 2048`의 근거. PadCTS v1.3.3 · PadRemote v0.1.21 · PadFont v1.3.1의 교차 패치(단일 패스 `format` 재확인, 실패 검사 시각 기록, `shortFingerprint`, `notesCollapsible`/`notesFull`, `formatBytes` 반올림 승격)를 맞췄다.
- **반영 1 — 환승 연결 확장 (`TransferLink` · `NextStopService` · `MainActivity` · `AlightRunner`)**: `Link.third` + `MAX_SEGMENTS = 3` · 9필드 `encode`/`decode`(3구간, 6필드 하위 호환) · `of(first, second, third)`·`withThird`·`thirdCandidates`·`waitingAfterLine` · 연결 목록 `encodeList`/`decodeList`/`put`/`remove`/`forFirst` + `MAX_LINKS = 8`·`MAX_LIST_ENCODED = 8192`(구분자 `;`, 예전 6필드 1개 호환) · `waitingElapsedShort`/`waitingFgText(Segment, startedAt, now)` · `boardToast(s, order)` · `encodeWait`/`decodeWait` 8필드(구간·시각·순번·세 번째 구간)·5필드(순번 3) · `NextStopService.transferAfter`·`pendingAfter`·`transferOrder`·`transferAfterNext`·`transferOrder`·`WAIT_NOTIFY_TICK_MS = 30000`·`waitTicker`/`scheduleWaitTicker` · `AlightRunner.withTransferWait` · `MainActivity.buildTransferLinksCard`/`startLinkedFirst`/`transferLinksRaw`/`saveTransferLinks`·`[＋ 3구간: …]` 인라인 추가.
- **반영 2 — 교차 패치 (`AppUpdater` · `UpdateCenter` · `MainActivity`)**: `DOWNLOAD_URL_MAX = 2048` 상수(3곳) · `isAllowedDownloadUrl` 호스트 정확 일치(`objects.githubusercontent.com`·`release-assets.githubusercontent.com`만, `*.githubusercontent.com` 와일드카드 제거) · `github.com`/`api.github.com` 저장소 경로 한정 + `hasSafePath` · `shortFingerprint` · `notesCollapsible`/`notesFull`/`NOTES_SUMMARY_CHARS = 220`/`NOTES_FULL_MAX_CHARS = 4000` · `formatBytes` 반올림 승격 · `UpdateCenter.notesOpen`/`setNotesOpen`/`KEY_NOTES_OPEN = "update_notes_open"` · `installedSignerFingerprint`/`pendingSignerFingerprint`/`currentSignerFingerprint` · 업데이트 카드 `[더 보기]/[접기]` 토글(TalkBack 설명) · 지문 caption 2종 · `startCheck` catch 기록 재확인.
- **감사에서 재현·수정한 결함**: (1) `restoreTransferWait`가 탑승 중(`trip != null`)에도 저장된 대기를 되살리던 것 → 가드; (2) 다음 구간이 지금 구간과 같으면 같은 구간을 한 번 더 이어 타던 것 → `nextIsCurrent`; (3) `decodeWait` 5필드 순번 무검증 → `parseWaitOrder`가 2·3만 인정, 이어지지 않는 세 번째 구간은 버리되 대기 유지; (4) `decodeList` 중복 첫 구간·깨진 항목·`put` 저장 미확인 → 먼저 것만 유지·건너뛰기·`forFirst` 재확인·가득 차면 null; (5) 3구간 사슬의 같은 구간 반복·역 불일치 → `Link.valid`; (6) `formatBytes(999999)` → `1000.00 KB` → `1.00 MB`; (7) 업데이트 카드 노트 200자 절단 → 220자 요약 + `[더 보기]`; (8) 대기 취소·새 탑승·탑승 취소·파괴 때 `transferAfter`/`pendingAfter`/`transferOrder` 잔존 → 모든 정리 경로 초기화.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터 키 필요 — v0.1.25 후보), 연결 순서 바꾸기·별칭·세 번째 구간 빼기(v0.1.25 후보), 날짜·시간 입력칸(없음), 커스텀 알림 레이아웃.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4596 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`, 실제 302 `Location`(947자) 정책 통과 + `downloadBytes` 리다이렉트 실다운로드. APK `NextStop-0.1.24.apk` (642,203 bytes · SHA-256 `de9f4816b53da01942f0bb872b436057049127168db746f222fd3296e19903ec`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 환승 연결 목록·3구간 연결·대기 알림 경과 시간·업데이트 카드 지문/노트 접기·인앱 업데이트 302 리다이렉트·설치는 미검증.

## 40. v0.1.25 환승 연결 편집(순서·이름·3구간 빼기)·업데이트 카드 2줄 버튼·SHA-256 접이식·교차 패치·심층 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.24 후보 3번 + 교차 패치)**: v0.1.24 릴리스 노트의 v0.1.25 후보 ③(환승 연결 편집 UX — 순서 바꾸기·이름 붙이기·세 번째 구간 빼기). PadCTS v1.3.4 · PayCal v0.4.8 · SmoothOS v0.4.4의 같은 날 교차 패치(업데이트 카드 `[릴리스 페이지 열기]` 단독 줄 + `[주소 복사]`·`[공유]` 둘째 줄, 대기 APK `SHA-256` 접이식 토글, 자산 `size` 상한, `stripLeadingMarker` 선형 스캔, `boundaryHapticDue` 시계 역행 오버플로 가드, `installedSignerFingerprint` 프로세스 캐시). GitHub 릴리스 자산 302 `Location` 실측 약 955자(2026-12-29 `curl`) — `DOWNLOAD_URL_MAX = 2048` 유지.
- **반영 1 — 환승 연결 편집 (`TransferLink` · `MainActivity`)**: `move(raw, index, delta)` · `withoutThird(link)` · `dropThird(raw, index)` · 라벨 `MOVE_UP_LABEL`/`MOVE_DOWN_LABEL`/`NAME_LABEL`/`NAME_EDIT_LABEL`/`DROP_THIRD_LABEL`. 연결 이름은 첫 구간 `RideBook` 별칭 재사용, 별칭 다이얼로그 공유(`showAliasDialog(line, ride, heading, hint)`), `buildTransferLinksCard`의 `[위]/[아래]`·`[✎ 이름]`·`[3구간 빼기]` 버튼과 `moveTransferLink`/`addLinkRowButton`/`showLinkAliasDialog`.
- **반영 2 — 교차 패치 (`AppUpdater` · `UpdateCenter` · `MainActivity` · `LiquidGlassTabBarModel`)**: `isAllowedReleasePageUrl`/`releasePageUrl` · `shortSha` · `isAllowedAssetSize`(0·음수·`MAX_APK_BYTES` 초과 거부) · `stripLeadingMarker` · `boundaryHapticDue`의 `nowMs < lastTickMs` 선검사 · `installedFingerprintCache`(volatile, 성공 지문만) · `UpdateCenter.pendingSha` 64-hex 소문자 검증 · `KEY_SHA_OPEN = "update_sha_open"`/`shaOpen`/`setShaOpen` · `latestApkSize` 상한 검증 · `copyToClipboard` null/예외 안전 · `copyWithToast` · `openReleasePage`/`shareReleasePage`.
- **감사에서 재현·수정한 결함**: (1) `pendingSha` 비-64-hex 값을 검증 통과로 표시 → `isSha256Hex` 검증; (2) `latestApkSize` 상한 밖 저장값 그대로 표시 → `isAllowedAssetSize`; (3) `pendingMetaLine` 범위 밖 크기 → `?`; (4) `copyToClipboard(null)`·`ClipData` null 경로 → null/예외 안전; (5) `summarizeBody` `#` 제거 O(n²) → 선형; (6) `boundaryHapticDue` 시계 역행 오버플로 → 빼기 전 비교; (7) 3버튼 한 줄 600dp 잘림 위험 → 2줄 분리; (8) `installedSignerFingerprint` 매 렌더 재조회 → 프로세스 캐시.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터 키 필요 — v0.1.26 후보), 연결별 별도 저장 형식(첫 구간 `RideBook` 별칭 재사용으로 충분), 날짜·시간 입력칸(없음), 커스텀 알림 레이아웃.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4651 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`, 실제 302 `Location`(약 955자) 정책 통과 + `downloadBytes`/`downloadVerified` 리다이렉트 실다운로드. APK `NextStop-0.1.25.apk` (646,299 bytes · SHA-256 `c09e6a7fb9790d265c30e2adf2a334ace49ef54c2d5f941b3bbad7288300a059`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 연결 편집·업데이트 카드 2줄 버튼·SHA-256 접이식·인앱 업데이트 302 리다이렉트·설치는 미검증.

## 41. v0.1.26 업데이트 확인 기록 3줄(UpdateHistory)·자산 경로 바인딩·펼침 상태 위생·대기 복원/편집 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.25 후보 3번 + 교차 패치)**: v0.1.25 릴리스 노트의 v0.1.26 후보 ③(업데이트 확인 기록·진단 — 최근 성공/실패 3건과 실패 사유). 동료 앱 PayCal v0.4.9·SmoothOS v0.4.5의 `UpdateHistory`(최신 3건, 120자 정제 사유)와 PayCal v0.5.0·PadGuard v0.2.10·SmoothOS v0.4.5의 같은 날 교차 패치(릴리스 경로 자산 바인딩, `update_notes_open`/`update_sha_open` pref 위생, 빈 클립보드 거부, 재시도 성공 뒤 잔존 오류 문구 정리, 확인 예외 `last_ok=false`). GitHub 릴리스 자산 302 `Location` 실측 약 955자(2026-12-29 `curl`) — `DOWNLOAD_URL_MAX = 2048` 유지.
- **반영 1 — 확인 기록·진단 (`UpdateHistory` · `UpdateCenter` · `MainActivity`)**: `UpdateHistory`(`MAX_RECORDS = 3` · `MAX_ERROR_CHARS = 120` · `MAX_RAW_CHARS = 4096` · `Record` · `sanitizeError`(DiagnosticLog.clean) · `failureReason`(오프라인·시간 초과·HTTP 403/코드·보안 연결 실패·응답 형식 오류·리다이렉트 차단) · `line` · `parse`(엄격 파서 `AppUpdater.parseJsonValue`, Long 시각만, 0~BackupStamp.MAX_AT_MS) · `append` · `quote`). `UpdateCenter.KEY_CHECK_HISTORY = "check_history"` · `checkHistory` · `clearCheckHistory` · `historyRaw`, `startCheck` 세 경로(실패 응답·성공·`catch (Throwable)`)의 이력 기록과 예외 경로 `ok=false`·`release=null`·`newer=false`·`failedAt`·prefs 쓰기 `try/catch`. `MainActivity`의 `확인 기록 (최근 N건)` 3줄 · `[기록 비우기]` 버튼(TalkBack) · `confirmClearCheckHistory`(공용 `showGlassDialog`) · `formatHistoryTime`(`MM-dd HH:mm`).
- **반영 2 — 교차 패치 (`AppUpdater` · `UpdateCenter` · `MainActivity`)**: `releaseDownloadPath(path)`·`releaseTagVersion(tag)`(정확히 `<tag>/<asset>`, `v<ver>/NextStop-<ver>.apk|.apk.sha256`, `?query`/`#fragment` 거부) · `parseJsonValue` · `toggleHygiene`/`ToggleHygiene` · `UpdateCenter.KEY_NOTES_VERSION = "update_notes_version"`·`KEY_SHA_APK = "update_sha_apk"`·`hygieneUpdatePrefs` · `copyToClipboard`의 `text == null || text.isEmpty()` 선거부 · `maybeAutoUpdateCheck`/`handleAdoptedCheckResult`/`onUpdateCheckClick`/`onUpdateInstallClick`/`startUpdateDownload`에서 `updateNotice`·`updateNoticeError` 초기화.
- **반영 3 — 심층 감사 (`TransferLink` · `NextStopService` · `MainActivity`)**: `indexOfFirst`/`moveFirst`/`dropThirdFirst`(첫 구간 키로 편집) · `normalizeWaitStart`(미래 시각 대기 보정) · `boardTransferInternal` 만료 검사 · `resumeTransferWait`(Activity 복원 뒤 서비스·알림 재개) · `boardDescription(s, order)`·`waitingNote(order)`(3구간은 “세 번째 타이머”) · 경과 시간·진행 줄 TalkBack 설명에 실제 글자 포함 · 취소 확인의 정직한 토스트.
- **감사에서 재현·수정한 결함**: (1) 카드에 담아 둔 인덱스로 다른 연결을 옮기거나 다른 연결의 세 번째 구간을 뺄 수 있음 → `moveFirst`/`dropThirdFirst`; (2) 미래 시각으로 저장된 대기가 6시간 만료 없이 “방금 시작”으로 남음 → `normalizeWaitStart`; (3) 서비스가 살아 있으면 6시간 넘은 대기에 탑승 가능 → `boardTransferInternal`·카드 만료 검사; (4) Activity만 복원한 대기에 서비스·상시 알림·틱이 끊김 → `resumeTransferWait`; (5) 3구간 마지막 대기 문구가 “두 번째 타이머” → 순번 문구; (6) TalkBack contentDescription이 동적 글자를 덮음 → 설명에 글자 포함·갱신; (7) 이미 끝난 대기 취소에 성공 토스트 → 대기 여부 확인.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터 키 필요 — v0.1.27 후보), 기록 서버 전송·클라우드 동기화(로컬 prefs만), 기록 자동 만료(사용자가 `[기록 비우기]`로 지움), 날짜·시간 입력칸(없음).
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4707 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`, 실제 302 `Location`(약 955자) 정책 통과 + `downloadBytes`/`downloadVerified` 리다이렉트 실다운로드. APK `NextStop-0.1.26.apk` (650,395 bytes · SHA-256 `1511278f5078c4899803fde852c25e7cfe574fc7b356e6516aade0502d6b54f8`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 확인 기록 3줄·`[기록 비우기]`·자산 바인딩 인앱 업데이트·환승 대기 복원/알림 재개·3구간 TalkBack·연결 편집은 미검증.

## 42. v0.1.27 확인 기록 진단 연동·실패별 다음 행동 안내·교차 패치·심층 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.26 후보 3번 + 교차 패치)**: v0.1.26 릴리스 노트의 v0.1.27 후보 ③(확인 기록 진단 로그 연동 + 실패별 다음 행동 안내). 동료 앱 SmoothOS v0.4.6 · PadGuard v0.3.0 · PayCal v0.5.1의 같은 날 교차 패치(`api.github.com` 다운로드 `releases` 한정 `isAllowedReleasesApiPath`, 타입 안전 pref 읽기, `parseLatestRelease` 자기 버전 자산만 바인딩). GitHub 릴리스 자산 302 `Location` 실측 약 949자(2026-12-29 `curl`) — `DOWNLOAD_URL_MAX = 2048` 유지.
- **반영 1 — 기록 진단 연동·다음 행동 (`UpdateHistory` · `DiagnosticLog` · `MainActivity`)**: `UpdateHistory.nextAction(String)`/`nextAction(Record)` · `ACTION_OFFLINE` · `ACTION_FORBIDDEN` · `ACTION_TIMEOUT`(오프라인·HTTP 403·시간 초과만 안내) · `DiagnosticLog.Report.updateHistory` · `DiagnosticLog.updateHistoryLines(raw)`(clean + text 마스킹, 최대 3줄) · `buildDiagnosticLog()`의 기록 줄 연결 · UPDATE 카드 `다음 행동` 경고 콜아웃(기존 `Views.callout`) · `[진단 복사]` 버튼 · `copyDiagnosticLog()`(copyWithToast 성공/실패 토스트 분리).
- **반영 2 — 교차 패치 (`AppUpdater` · `UpdateCenter` · `SafePrefs`)**: `isAllowedReleasesApiPath(path)`(`/repos/WaraGe/NextStop/releases` 와 하위만 다운로드 허용) · `pickApkAsset` 정확한 자기 버전 `NextStop-<ver>.apk`만(요청 버전=릴리스 버전, 대체 이름 폴백 제거) · `pickShaAsset` 정확한 `<apk>.sha256`만(대체 `NextStop-<ver>.sha256` 제거) · `UpdateCenter.safe(c)`/`popupEnabled(c)`의 `getAll()` try/catch · `SafePrefs`의 `instanceof` 검사 4종.
- **반영 3 — 심층 감사**: `cleanUpdateError(raw)`(화면·토스트의 원격/예외 오류 문구를 `UpdateHistory.sanitizeError`로 정제, 빈 값은 `알 수 없는 오류`) · `buildUpdateCard`의 `lastCheckOk` 우선 표시(실패 뒤 묵은 "최신 버전입니다" 제거) · `fallbackRelease`의 `version.equals(releaseTagVersion(t))` 검사(다운로드 허용 규칙과 불일치하는 태그 폴백 거절).
- **감사에서 재현·수정한 결함**: (1) 카드 본문·실패 문구·토스트에 정제하지 않은 예외/원격 오류 문자(ANSI·제어·양방향) → `cleanUpdateError`; (2) 마지막 확인 실패 뒤 예전 latest로 "최신 버전입니다" → `lastCheckOk` 우선 `확인 실패` 표시; (3) `fallbackRelease`가 대문자 V·프리릴리스·5마디 태그로 받을 수 없는 자산 URL을 생성 → `releaseTagVersion` 일치 검사; (4) `api.github.com` 다운로드가 저장소의 모든 API 경로 허용 → releases 하위 한정; (5) 자산 선택이 `NextStop-v<ver>.apk` 등 대체 이름·다른 버전 요청 허용 → 정확한 이름·릴리스 버전 바인딩; (6) 손상 prefs에서 `getAll()` 예외가 업데이트 카드·배경 확인을 죽일 수 있음 → `safe()`·`popupEnabled()` try/catch.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터 키 필요 — v0.1.28 후보), 확인 기록 실패만 보기 필터·진단 로그 공유(ACTION_SEND — v0.1.28 후보), 기록 서버 전송·클라우드 동기화(로컬 prefs만), 날짜·시간 입력칸(없음).
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4746 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`, 실제 302 `Location`(약 949자) 정책 통과 + `downloadBytes`/`downloadVerified` 리다이렉트 실다운로드. APK `NextStop-0.1.27.apk` (650,395 bytes · SHA-256 `5f841c69195be83c975c316d290d2dd29b6bb1a504f8c550b3ebca377ef56be1`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 확인 기록 3줄·`[다음 행동]`·`[진단 복사]`·자산 바인딩 인앱 업데이트는 미검증.

## 43. v0.1.28 확인 기록 필터·진단 로그 [진단 공유]·교차 패치·심층 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.27 후보 3번 + 교차 패치)**: v0.1.27 릴리스 노트의 v0.1.28 후보 ③(확인 기록 실패만 보기 필터 + 진단 로그 `[공유]`). 확인 기록 3건이 쌓여도 실패만 골라 보지 못했고, 진단 보고서는 클립보드 복사만 가능해 다른 기기·사람에게 보내려면 수동 붙여넣기가 필요했습니다. 동료 앱 SmoothOS v0.4.7 · PadFont v1.3.6 · PadCTS v1.3.8의 같은 날 교차 패치(`parseLatestRelease` digest 알고리즘 엄격 검증, JSON 중첩 깊이 상한 `MAX_DEPTH = 64`, `startCheck` 실패 경로 prefs 쓰기 `RuntimeException` 가드). GitHub 릴리스 자산 302 `Location`은 `release-assets.githubusercontent.com` 서명 쿼리 URL(실측 약 949자, 2026-12-29 `curl`) — `DOWNLOAD_URL_MAX = 2048` 유지.
- **반영 1 — 확인 기록 필터 (`UpdateHistory` · `MainActivity`)**: `FILTER_ALL`("all") · `FILTER_SUCCESS`("success") · `FILTER_FAILURE`("failure") · `normalizeFilter` · `filterLabel`("전체"/"성공"/"실패") · `filter(List, String)`(원래 순서, 읽기 전용 `Collections.unmodifiableList`, null 기록 건너뜀) · `emptyFilterText`("성공 기록이 없습니다."/"실패 기록이 없습니다."/전체는 빈 문자열). UPDATE 카드 `확인 기록 (최근 N건)` 아래 `choiceChip` 필터 칩(`scrollRow`)을 `if (!history.isEmpty())` 블록 안에만 그리고, 기록 줄은 `shownHistory = UpdateHistory.filter(history, currentFilter)`만 표시. `historyFilter`는 `onSaveInstanceState`(`historyFilter` 키)·`normalizeFilter`로 복원되고 `[기록 비우기]` 확인 뒤 전체로 초기화. `[다음 행동]` 콜아웃은 필터와 무관하게 최신 기록 기준 유지.
- **반영 2 — 진단 로그 [진단 공유] (`MainActivity.shareDiagnosticLog`)**: `[진단 공유]` 버튼(histRow, TalkBack `최근 확인 기록이 담긴 진단 로그 공유`) → `buildDiagnosticLog()`의 가린 보고서를 `Intent.ACTION_SEND` + `setType("text/plain")` + `EXTRA_TEXT` → `Intent.createChooser(send, "진단 로그 공유")`. `RuntimeException`이면 `copyWithToast(log, "공유 창을 열지 못해 진단 로그를 복사했습니다", "진단 로그를 공유하지도 복사하지도 못했습니다")`로 클립보드 폴백. URI 권한·`FileProvider`·`EXTRA_STREAM`·새 권한 0개.
- **반영 3 — 교차 패치 (`AppUpdater` · `UpdateCenter`)**: `parseDigestSha256(digest)` — `sha256:<64 hex>` 또는 64-hex만 소문자로 인정, `sha512:`/`md5:`/`sha384:`·63/65-hex·빈 값·null은 null. `parseReleaseJson`은 자산 `digest`를 이 함수로 검증해 비-SHA-256은 빈 문자열, `expectedSha`도 `parseDigestSha256(apk.digest)` 사용(예전 `startsWith("sha256:")` 부분 문자열 읽기 제거). `JsonParser`의 `MAX_DEPTH = 64` 유지 확인(63개 중첩 허용·64개 거부, 5000중첩에서 `StackOverflowError` 없음 — `parseReleaseJson`·`parseJsonValue`·`UpdateHistory.parse`). `UpdateCenter.startCheck`의 `!r.ok` 분기·성공 분기 prefs 쓰기를 각각 `try/catch(RuntimeException)`로 가드해 실패 시 `CHECK.complete()` 도달과 실제 오류·성공 결과 보존.
- **반영 4 — 심층 감사**: (1) `startCheck` 분기 prefs 쓰기 예외가 바깥 `catch (Throwable)`로 튀어 실제 네트워크 오류를 prefs 예외 문구로 덮고, 성공 확인을 `확인 실패`로 뒤집던 문제 → 분기별 가드; (2) `MainActivity.boolSetting`·`buildDiagnosticLog`의 `settings().getAll()`이 손상 prefs에서 `RuntimeException`을 던져 화면 렌더·진단 보고서를 죽일 수 있던 문제 → v0.1.27 `UpdateCenter.safe()`와 같은 기준의 `try/catch`(기본값 false); (3) `parseReleaseJson`이 SHA-256이 아닌 digest를 그대로 보관하던 문제 → `parseDigestSha256`. 360dp·1.15×에서 필터 칩 3개(210dp)·빈 필터 안내 한 줄·세 버튼 줄(600dp 태블릿 420dp CappedRow, 각 132dp) 예산 통과, `choiceChip`의 선택 상태 TalkBack과 `[진단 공유]` contentDescription 확인.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터포털 키 필요 — v0.1.29 후보), 공유용 파일 생성(`FileProvider`·저장소 권한 불필요 — `text/plain`으로 충분), 필터 상태의 앱 전역 prefs 저장(회전·재생성 유지에 인스턴스 상태로 충분), 기록 서버 전송·클라우드 동기화.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4797 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`, 실제 302 `Location` 정책 통과 + `downloadBytes`/`downloadVerified` 리다이렉트 실다운로드. APK `NextStop-0.1.28.apk` (650,395 bytes · SHA-256 `db4d29f0e39fcace2adee5713459341aeabbcfbd3c6726659ea5cb4a394bc33a`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 필터 칩·`[진단 공유]` 선택 창·클립보드 폴백·자산 바인딩 인앱 업데이트는 미검증.

## 44. v0.1.29 필터 칩 건수 배지·최근 성공률 한 줄·UpdateCheck 16초 예산·교차 패치·심층 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.28 후보 3번 + 교차 패치)**: v0.1.28 릴리스 노트의 v0.1.29 후보 ③(필터 칩 건수 표시 + 최근 3건 성공률 한 줄). 동료 앱 SmoothOS v0.4.8의 `UpdateCheck`(총 16초 예산 `TOTAL_MS = 16000` = 5초 첫 시도 + 1초 쉼 + 10초 폴백, 홉별 남은 예산 축소, 버튼 연타 방어, 콜백 큐 상한 `MAX_QUEUED_CALLBACKS = 4`)와 PadRemote v0.1.26 · PadFont v1.3.7의 교차 패치(`httpStatus` 단어 경계, HTTP 우선 분류, `isHostOnlyOffline` 호스트-only 가드). GitHub 릴리스 자산 302 `Location`은 `release-assets.githubusercontent.com` 서명 쿼리 URL(실측 약 953자, 2026-12-29 `curl`) — `DOWNLOAD_URL_MAX = 2048` 유지.
- **반영 1 — 건수 배지·성공률 (`UpdateHistory` · `MainActivity`)**: `count(List, filter)` · `chipLabel(filter, history)`(`전체 3` · `성공 2` · `실패 1`) · `summaryLine(history)`(`최근 3건 중 성공 2건 (67%)`, 최신 순 최대 `MAX_RECORDS`=3, null 건너뜀, 반올림 정수). UPDATE 카드 `choiceChip` 칩 글자에 건수를 붙이고 `확인 기록 (최근 N건)` 아래 `Views.caption`으로 성공률 한 줄을 그린다(기록 0건이면 빈 문자열이라 생략). TalkBack은 칩의 선택 설명(`a11y_chip_selected`)에 건수를 포함한다.
- **반영 2 — `UpdateCheck`(순수 Java) · `AppUpdater` · `UpdateCenter`**: `FIRST_WAIT_MS = 5000` · `RETRY_PAUSE_MS = 1000` · `RETRY_WAIT_MS = 10000` · `TOTAL_MS = 16000` · `MAX_QUEUED_CALLBACKS = 4` · `NO_DEADLINE` · `deadline` · `remainingMs` · `canRetry` · `hopTimeout` · `enqueue` · `runAll`. `AppUpdater.fetchLatestFromUrls(api, web, deadline)`가 API 5홉 리다이렉트·`readText(in, deadline)`·웹 폴백 `fetchLatestTag(web, RETRY_WAIT_MS, deadline)`·`readHtmlTag(in, max, deadline)`을 홉마다 남은 예산으로 축소한다. `UpdateCenter.startCheck`는 수동/화면 호출을 기존 adopt 규칙으로 교체하고 비-adoptable 호출자만 `UpdateCheck.enqueue`(최대 4개, 오래된 것부터 버림)로 큐에 쌓아 `UpdateCheck.runAll(primary, queued)`로 전달한다. `MainActivity`의 모든 확인 진입점은 `if (updateBusy || updateChecking) return;` 연타 가드를 둔다.
- **반영 3 — 교차 패치 (`UpdateHistory` · `AppUpdater` · `UpdateCenter`)**: `httpStatus(rawError)`는 단어 시작의 `HTTP 400~599`만 읽고(`myhttp 500`·`xhttp 403`·`http_403`·`HTTPS 403`·`HTTP 4030` 거부), `failureReason`은 HTTP를 오프라인·시간 초과보다 먼저 본다(`HTTP 403 / timed out` → HTTP 403). `isHostOnlyOffline`은 GitHub 호스트가 실제로 있을 때만 호스트-only DNS 실패를 오프라인으로 본다(구분자만 있는 문자열은 오프라인 아님). `reconcileSha`는 API digest와 `.sha256` 자산이 모두 있고 다르면 null이며 `UpdateCenter.downloadAndVerify`는 `update_sha_failed`로 설치하지 않는다.
- **반영 4 — 5종 심층 감사**: (1) 손상 prefs에서 `available()`·`pendingApk()` PENDING_CLEAR 쓰기와 `setWaitingInstallPermission`·`snoozeVersion`·`setPopupEnabled`·`setNotesOpen`·`setShaOpen`이 무가드 `edit()…apply()`로 렌더/토글을 죽이던 문제 → try/catch 가드; (2) 마지막 확인 실패인데 옛 성공 기록이 `history.get(0)`이면 `[다음 행동]`이 사라지던 문제 → `historyAction`이 비었고 `!lastCheckOk`이면 `lastError`로 재계산; (3) `hopTimeout`의 `leftNanos + 999_999L` 올림 나눗셈이 `Long.MAX_VALUE` 근처에서 넘쳐 1ms로 축소되던 문제 → 몫+나머지 올림; (4) `myhttp 500`·`HTTP 403 / timed out` 오분류 → 단어 경계·HTTP 우선 분류. 360dp·1.15×에서 건수 칩 3개(252dp ≤ 296dp)·성공률 한 줄(약 190dp) 예산 통과.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터포털 키 필요 — v0.1.30 후보), 다운로드 재시도(별도 다운로드 코어 변경 필요 — v0.1.30 후보), 기록 서버 전송·클라우드 동기화(로컬 prefs만), 앱 전역 필터 prefs 저장(인스턴스 상태로 충분).
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4855 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`, 실제 302 `Location` 정책 통과 + `downloadBytes`/`downloadVerified` 리다이렉트 실다운로드. APK `NextStop-0.1.29.apk` (654,491 bytes · SHA-256 `448c6845ae5318dcc5d5e33e6edbcc6c9a7d2e26834c84987dddc6e06150119c`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 건수 배지·성공률·16초 타임아웃·인앱 업데이트는 미검증.

## 45. v0.1.30 다운로드 재시도·소요 ms·엄격 .sha256·교차 패치·심층 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.29 후보 3번 + 교차 패치)**: v0.1.29 릴리스 노트의 v0.1.30 후보 ③(업데이트 다운로드 재시도 최대 3회, 800/1,600 ms + `.part` 정리). 동료 앱 PadFont v1.3.8의 `downloadWithRetries`(3회 · 800/1,600 ms · ENOSPC 즉시 중단 · 선언 `Content-Length` 64 MB 사전 거부 · `short read` · 엄격 `.sha256` 줄 파서), SmoothOS v0.4.5의 `.part` 정리, PadCTS v1.3.10의 확인 소요 시간(ms) 저장·표시(`MAX_ELAPSED_MS = 60,000`). GitHub 릴리스 자산 302 `Location`은 `release-assets.githubusercontent.com` 서명 쿼리 URL(약 947자, 2026-12-29 `curl`) — `DOWNLOAD_URL_MAX = 2048` 유지.
- **반영 1 — 다운로드 재시도 (`AppUpdater` · `UpdateCenter` · `MainActivity`)**: `DownloadResult` · `Sleeper` · `PartOpener` · `THREAD_SLEEPER` · `CREATENEW_PART_OPENER` · `DOWNLOAD_MAX_TRIES = 3` · `DOWNLOAD_RETRY_BASE_MS = 800L` · `MAX_APK_BYTES = 64 * 1024 * 1024` · `downloadRetryPauseMs`(800 → 1,600 ms, 60초 상한) · `isSpaceFailure` · `isRetryableDownloadError` · `downloadWithRetries` · `downloadAttempt` · `deletePart`. `downloadVerified` 공개 API는 재시도 코어를 호출. 재시도 때 진행률 `(0, -1)` 초기화. `short read N/M` · `APK is larger than 64 MB` · ENOSPC 즉시 중단. `MainActivity.handleUpdateDownloadResult`는 `AppUpdater.isSpaceFailure(detail)`이면 `저장 공간이 부족해 내려받지 못했습니다 — 불필요한 파일을 정리한 뒤 다시 시도하세요`.
- **반영 2 — 교차 패치 (`UpdateHistory` · `UpdateCenter` · `MainActivity` · `AppUpdater`)**: `Record.elapsedMs`(4인자 생성자, 3인자 유지) · `MAX_ELAPSED_MS = 60000L` · `cleanElapsed` · `elapsedText`(`1,200 ms`) · `append(..., elapsedMs)`(1..60,000 ms만 `"ms"` 저장) · `parse`가 문자열·음수·소수·지수·상한 초과 `"ms"`를 0으로. `UpdateCenter.startCheck`가 `System.nanoTime()`로 `fetchLatest()` 주변을 재어 성공·실패·`Throwable` 경로 모두 기록. 카드 줄 `성공 · 12-29 17:40 · 1,200 ms` / `실패 · 12-29 17:40 · 2,500 ms — HTTP 403 (한도 초과·접근 거부)`. `buildDiagnosticLog`의 `update:` 상태 줄과 기록 줄에 ms. `parseSha256File`을 엄격 줄 파서로 교체(다른 해시 2개·파일명 속 해시·65-hex·`sha256:` 접두 줄 거부, 같은 해시 두 줄 허용) + `containsSha256HexRun`. `reconcileSha` 불일치 거부 유지.
- **반영 3 — 5종 심층 감사**: (1) `UpdateCheck.remainingMs`/`hopTimeout` 시계 뺄셈 오버플로(마감 `Long.MAX_VALUE`·음수 `nowNanos`) → 넘침이면 예산 충분; (2) `openFollowingRedirects` 상태·헤더 예외 때 `disconnect()` 누락 → `finally { if (!handedOff) conn.disconnect(); }`; (3) `downloadAttempt`의 `Error` 뒤 `.part` 잔존 → `stored` + `finally { if (!stored) deletePart(part); }`; (4) `serverPoolV003` 16슬롯 503 테스트 플레이크 → 503이 관찰될 때까지 느린 소켓을 열며 프로브하는 결정적 루프.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터포털 키 필요 — v0.1.31 후보), 다운로드 재시도 진행 문구·취소(v0.1.31 후보), `.sha256` 자산 다운로드 재시도(`downloadBytes`는 메모리 1회 읽기), 기록 서버 전송·클라우드 동기화.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4911 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`, 실제 302 `Location` 통과 + `downloadVerified` 실다운로드. APK `NextStop-0.1.30.apk` (658,587 bytes · SHA-256 `3c69110969799da5e3566b57485c2e706350e4ada3750180556cff6a5d2e2d12`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 재시도 진행률·ENOSPC 안내·소요 ms 표시·엄격 `.sha256` 인앱 업데이트는 미검증.

## 46. v0.1.31 재시도 진행 안내·다운로드 취소·기록 5건·토큰 마스킹·3분 예산·교차 패치·심층 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.30 후보 3번 + 교차 패치)**: v0.1.30 릴리스 노트의 v0.1.31 후보 ③(다운로드 재시도 진행 안내 + 취소). 재시도가 도는 동안 진행 줄이 다시 `내려받는 중…`으로만 보여 몇 번째 재시도인지 알 수 없었고, 느린 전송·재시도 대기 중에 사용자가 끊을 방법도 없었습니다. 동료 앱 PadCTS v1.3.11(확인 기록 5건 · `maskTokens` · `시간 초과 (16초 예산)` · `execute()`/`MAIN.post` 슬롯 리셋 · 조용한 자동 확인 보호), PayCal v0.5.6(`DOWNLOAD_TOTAL_MS = 180000` · 나노초 정확 `expired` · 3분 예산), SmoothOS v0.5.0(확인 기록 5건). GitHub 릴리스 자산 302 `Location`은 `release-assets.githubusercontent.com` 서명 쿼리 URL(약 949자, 2026-12-29 `curl`) — `DOWNLOAD_URL_MAX = 2048` 유지.
- **반영 1 — 재시도 진행 안내 + 취소 (`AppUpdater` · `UpdateProgress` · `UpdateCenter` · `MainActivity`)**: `ProgressListener.onRetry(int, int)` · `retryLabel`/`withRetry`(`다시 시도 1/2`) · `notifyRetry` · `dlRetry`/`dlRetryMax` · `downloadRetry()`/`downloadRetryMax()` · `cancelDownload()`(worker 인터럽트) · `downloadCancelRequested` · `DownloadResult.isCancelled()` · 스트림 루프 인터럽트 확인 · `interrupted` 재시도 없음 · `.part` 정리 · 대기 APK 보존 · `[다운로드 취소]` 버튼 · `다운로드를 취소했습니다 — 받아 둔 업데이트는 그대로입니다`.
- **반영 2 — 교차 패치 (`UpdateHistory` · `UpdateCheck` · `AppUpdater` · `UpdateCenter`)**: `MAX_RECORDS = 5` · `MAX_RAW_CHARS = 8192` · `maskTokens`(GitHub 토큰 · Authorization/X-Api-Key 헤더 · Bearer · URL user:pass · 비밀 쿼리 파라미터, 멱등) · `timeoutBudgetLabel()`(`시간 초과 (16초 예산)`) · `DOWNLOAD_TOTAL_MS = 180000` · `downloadDeadline(startNanos)` · `UpdateCheck.expired(deadline, now)` · `downloadWithRetries(..., deadlineNanos)` · `openFollowingRedirects(url, deadlineNanos)` + `hopTimeout` connect/read 축소 · `startCheck` 조용한 확인 건너뛰기(`else if (!checkAdoptable)`) · `CHECK_NET.execute`/`MAIN.post`/`NET.execute`/`deliver MAIN.post` 거절 시 `SingleFlight.reset()`.
- **반영 3 — 5종 심층 감사**: (1) 취소한 워커의 인터럽트 플래그가 단일 스레드 `NET` 실행기를 오염 → 워커 종료 시 `Thread.interrupted()`; (2) 워커 시작 전 취소 유실 → `downloadCancelRequested`; (3) 실패한 시도 직후 취소가 네트워크 오류로 덮임 → `isInterrupted()` 우선; (4) `notifyRetry` 리스너 예외 격리; (5) `sanitizeError`가 마스킹 → 120자 자르기 순서.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터포털 키 필요 — v0.1.32 후보), 확인 기록 실패 상세 다이얼로그·접기(v0.1.32 후보), 소켓 `disconnect()`에 의한 즉시 취소(스레드 인터럽트 경계만 — 다음 청크/타임아웃에서 확인), 기록 서버 전송·클라우드 동기화.
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 4962 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`(616 ms), 실제 302 `Location` 949자 통과 + `downloadVerified` 실다운로드(658,587 bytes · 277 ms · `.part` 미잔존). APK `NextStop-0.1.31.apk` (658,587 bytes · SHA-256 `b23e5911c19cafaba276bbb96d51f00a07152400fd6a56c8805e468e5448787d`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 `다시 시도 1/2`·`[다운로드 취소]`·5건 기록·가린 실패 사유는 미검증.

## 47. v0.1.32 확인 기록 접기·실패 상세(400자)·진단 공유 템플릿·교차 패치·심층 감사 (2026-12-29)

- **조사(공개 자료 + v0.1.31 후보 3번 + 교차 패치)**: v0.1.31 릴리스 노트의 v0.1.32 후보 ③(확인 기록 실패 상세 보기 + 접기). 확인 기록이 5건으로 늘어 카드가 길어졌고, 실패 줄은 카드용 120자 상한 때문에 원문 사유의 앞부분만 보여 전체 사유와 다음 행동을 읽을 방법이 없었습니다. 동료 앱 PadCTS v1.3.12(확인 기록 접이식 · 실패 상세 다이얼로그 · `[진단 공유]` 제목·머리말·공유 앱 없음 안내 · `storeVerifiedApk` 심링크/일반 파일 정리 · pending prefs 가드), PayCal v0.5.7(진단 공유 `EXTRA_SUBJECT`·머리말), SmoothOS v0.5.2(진단 공유 템플릿·심링크 안전 정리)의 교차 패치를 NextStop에 맞췄습니다. GitHub 릴리스 자산 302 `Location`은 `release-assets.githubusercontent.com` 서명 쿼리 URL(약 __LOC_LEN__자, 2026-12-29 `curl`) — `DOWNLOAD_URL_MAX = 2048` 유지.
- **반영 1 — 확인 기록 접기 + 실패 상세 (`UpdateHistory` · `AccordionPrefs` · `Views` · `MainActivity`)**: `MAX_DETAIL_CHARS = 400` · `Record.detail`(JSON `detail`, 카드 120자 상한을 넘을 때만) · `sanitizeDetail`(정리 → `maskTokens` → 400자) · `MIN_COLLAPSE_RECORDS = 3` · `collapsible` · `visibleRecords` · `toggleLabel`(`자세히 보기`/`접기`) · `toggleA11y` · `detailTitle` · `detailMessage` · `detailA11y`. 신규 `AccordionPrefs`(ui prefs `open.*`/`help.*` 허용 목록 — `trip_details`·`trip_estimate`·`update_history`, `staleKeys`, `bool`, `openPref`)로 `open.update_history`를 저장·재시작 보존하고 `onCreate`의 `cleanOrphanAccordionPrefs()`가 고아·손상 키만 지웁니다. 실패 줄은 `Views.tapCaption`(48dp · 리플 · 포커스 · TalkBack)으로 탭하고 `showHistoryDetail`이 기존 공용 `showGlassDialog`로 `[복사]`/`[닫기]`를 보여 줍니다.
- **반영 2 — 교차 패치 (`UpdateHistory` · `MainActivity` · `AppUpdater` · `UpdateCenter`)**: `diagShareSubject`(`NextStop v0.1.32 진단`, `EXTRA_SUBJECT`) · `filterStateLine`(`필터 선택: 전체 5`) · `diagShareBody`(머리말 `NextStop v0.1.32 업데이트 진단 · 필터 선택: … · 최근 성공률`) · `shareFallbackMessage`(`공유 앱이 없어 복사했습니다`). `storeVerifiedApk` 캐시 디렉터리 심링크 거부(`mkdirs` 전) · 오류 경로 `deletePart(tmp)`(일반 파일·비링크만) · `cleanupAfterVerified` 공유(무관한 `*.part` 보존, `NextStop-*`만 정리). `UpdateCenter.downloadAndVerify`의 pending prefs 쓰기 `try/catch (RuntimeException)` 분리.
- **반영 3 — 5종 심층 감사**: (1) 손상 prefs `getAll()` 무가드(`MainActivity.intSetting`·`stringSetting`, `AlightRunner.prefText`, `Views.disclosure` 읽기/쓰기, `LiquidGlassDrawable.uiPrefs`, `GlassDock.DockScroll`) → 기본값 흡수; (2) `AppUpdater.isSymlink` fail-open → 예외 시 `true`; (3) pending prefs 예외로 검증된 다운로드가 실패로 뒤집힘 → 자체 `try/catch`; (4) `storeVerifiedApk` 맨 `tmp.delete()`·중복 정리 루프 → `deletePart` + `cleanupAfterVerified`; (5) 지역 변수 `historyExpanded`가 최근 하차 기록 아코디언 필드 가림 → `histOpen`.
- **의도적으로 넣지 않은 것**: 실시간 열차 도착 API(공공데이터포털 키 필요 — v0.1.33 후보), 받기 이력 필터·비우기(v0.1.33 후보), 기록 서버 전송·클라우드 동기화, 필터 상태의 앱 전역 prefs 저장(인스턴스 상태로 충분).
- 검증 방법: `sh tests/run-tests.sh` (데스크톱 JVM + 실소켓 + 로컬 HTTP 스텁, 5046 체크), `zipalign -c 4`, `apksigner verify --verbose --print-certs`, `aapt dump badging`, 라이브 `AppUpdater.fetchLatest()`, 실제 302 `Location` 통과 + `downloadBytes`/`downloadVerified` 실다운로드. APK `NextStop-0.1.32.apk` (662,683 bytes · SHA-256 `e403ac4dfe99cfd030d9917a9af55da1011bba39028e3450e7564db6a0fbb9b1`). 실제 기기(OPD2515·iPhone·360dp 폰)에서의 접이식 기록·실패 상세 다이얼로그·`[복사]`·`[진단 공유]` 제목/머리말은 미검증.
