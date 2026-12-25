# NextStop v0.0.2 — 하차 알림 앱 벤치마크와 반영한 개선

조사일: **2026-12-26 (Asia/Seoul)**. 공개된 앱 소개·고객센터 도움말·사용 안내 글을 읽고 정리했습니다.
앱 화면을 직접 조작해 검증한 것이 아니라 공개 문서 기준이므로, 기능 이름·위치는 버전에 따라 달라질 수 있습니다.

## 1. 본 앱들에서 본 핵심 패턴

| 앱 | 하차 알림 방식 | 눈에 띄는 점 | 출처 |
| --- | --- | --- | --- |
| **카카오지하철** | 하차역 **1정거장 전 "준비하세요"** + **도착 시 "내리세요"** 2회. 이어폰 착용 시 음성 안내, 한 번에 알림 1개 | **즐겨찾기 경로**에 하차 알람을 걸어 두고 재사용, **카카오톡으로 도착 예정 시간 공유**, 출구·하차문 정보 | <https://jaebak.kr/카카오지하철-앱-설치부터-하차-알림-설정까지-한-번/>, <https://michaela17.tistory.com/398>, <https://play.google.com/store/apps/details?hl=ko&id=net.orizinal.subway>, <https://bro.tjinmoney.com/kakaosubway-help-cs/> |
| **지하철종결자** | 경로 검색 → [하차알람] → [알람켜기]. 환승역/목적지역 **1정거장 전부터**. 안드로이드는 GPS, 아이폰은 시간표 기준 | **즐겨찾기·최근 검색·빠른 검색**, 승강기 가까운 빠른 하차 문 정보 | <https://blog.doppelsoft.net/12>, <https://blog.doppelsoft.net/14>, <https://tomobile.kr/지하철-종결자-앱-하차알람-등-사용법/>, <https://blog.doppelsoft.net/category/지하철/지하철종결자-faq/page/2> |
| **카카오버스** | 승차 알림(3·2·1 정류장 전), **하차 알림(2·1 정류장 전·도착 시)**, 5·3·1분 전 알림. 버스·지하철 통틀어 1개 | 홈 **즐겨찾기**에서 바로 알림 설정, 음성 안내 | <https://senior-guide.kr/guides/kakao-bus-getoff-alert>, <https://bro.tjinmoney.com/kakaobus-help-cs/>, <https://play.google.com/store/apps/details?hl=ko&id=com.astroframe.seoulbus>, <https://m.blog.naver.com/itkimu/223547032233> |
| **Transit (GO)** | 단계별 알림: "Go in X min" → "5…4…3…2 more stops" → "Your stop is next!" → "This is your stop!" | 백그라운드·음성 안내, 도착하면 자동 종료, 잠금화면 Live Notifications | <https://help.transitapp.com/article/549-how-to-use-go> |
| **Citymapper** | 경로에서 **GO**를 누르면 Get Off Alerts. 지하(오프라인)에서도 동작 | 음성 안내, Home/Work 저장으로 빠른 경로 선택 | <https://citymapper.com/news/823/get-off-alerts>, <https://play.google.com/store/apps/details?hl=en_SG&id=com.citymapper.app.release>, <https://apps.apple.com/us/app/citymapper-all-live-transit/id469463298> |
| **지하섬** (국내 하차 알림 앱) | 화면을 꺼도 **남은 정거장·도착 예정 시간**을 계속 표시, **1정거장 전 확대 알림 + 진동** | 역을 직접 고르면 **위치 권한 없이** 동작, 부산·울산 등 지방 지원 | <https://jihaseom.app/faq> |
| **이번정거장** (국내 하차 알림 특화) | 영상·웹툰을 보는 중에도 **화면을 덮는 팝업 + 강한 진동** | "동영상 시청 중 팝업 하차 안내"를 내세운 전문 유틸리티 | <https://www.googleplayapp.kr/2026/10/subway-app-recommendation-guide.html> |

## 2. NextStop에 이미 있던 강점

- **영상 일시정지 + 진동 + 알림 팝업**을 한 번에 수행(이번정거장의 "팝업+진동"에 대응, 다른 지하철 앱에는 없는 기능).
- **GPS 없는 태블릿(OPPO Pad Mini OPD2515)** 에서 iPhone 단축어 위치 자동화로 하차 알림을 울리는 로컬 웹훅 서버.
- **1정거장/2정거장 전 · N분 전** 미리 알림, 부산·양산 7개 노선 166역 + 부산/양산/시외 대표 버스 노선.

## 3. 비어 있던 부분 → v0.0.2에서 고른 3가지 (군더더기 없이)

1. **빠른 시작 — 최근 탑승 · ★ 즐겨찾기 · 추천 프리셋** (`RIDE` 맨 위, `RideBook`)
   - 카카오지하철의 즐겨찾기 경로, 지하철종결자의 빠른 검색·최근 검색, 카카오버스 홈 즐겨찾기에 대응.
   - 하차 알림을 시작할 때마다 그 구간을 자동 기록(최근 4개), ★로 고정(최대 4개). 기록이 없으면
     **노포 → 양산중앙(양산선) · 서면 → 노포(1호선) · 서면 → 해운대(2호선)** 추천 프리셋을 보여 주고
     [시작] 한 번으로 바로 카운트다운을 시작한다.
2. **1탭 반대 방향 (`↔`) — 지하철·버스 모두**
   - 지하철: 빠른 시작 각 항목의 [↔ 반대로], 구간 선택 카드의 [↔ 출발·도착 바꾸기].
   - 버스: 내 노선·대표 노선 카드의 [↔ 반대](왕복 시내버스 — 부산/양산). **시외버스는 방향별 시간표·승차
     위치가 달라(노포→석계 24회 등) 검증할 수 없으므로 반대 방향 버튼을 두지 않았다** — 지어내지 않는다.
3. **도착 예정 시각 `HH:MM`** (`ClockText`)
   - 지하섬의 "도착 예정 시간 상시 표시", 카카오버스의 도착 예정 시간에 대응.
   - 진행 중 카드의 카운트다운 옆에 "도착 예정 14:12"(일시정지 중에는 "일시정지 중"), 구간 선택 카드에는
     "정거장 15개 · 15.0km · 예상 27분 · 도착 예정 14:12".

### 의도적으로 넣지 않은 것 (앱을 가볍게 유지)

실시간 도착 정보 API 연동(공공데이터포털 키 보관 훅만 유지), 음성 안내, 역사 Wi-Fi 기반 위치 추정, 동시 다중
알림, 카카오톡 공유, 홈 화면 위젯, 워치 앱. NextStop은 "GPS 없는 태블릿에서도 확실히 내리는 데" 집중한다.
