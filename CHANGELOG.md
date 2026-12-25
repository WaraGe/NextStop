# NextStop — Changelog

## v0.0.2 — 2026-12-26

`versionCode 2` · `versionName 0.0.2` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 빠른 시작 — 최근 탑승 · ★ 즐겨찾기 · 추천 프리셋 (`RideBook`, 지하철 탭 `RIDE` 맨 위)
- 하차 알림을 시작할 때마다 그 구간을 **최근 탑승**에 자동 기록(최신 4개, 중복은 시각만 갱신).
- ★ 버튼으로 고정(즐겨찾기, 최신 4개). 고정한 항목은 최근 기록을 지워도 남는다.
- 기록이 없으면 추천 프리셋 **노포 → 양산중앙(양산선) · 서면 → 노포(1호선) · 서면 → 해운대(2호선)**를 보여 준다.
- 항목마다 [시작] 1탭으로 바로 카운트다운 시작, [↔ 반대로]로 반대 방향 시작.
- 저장은 `rides_v1`(lineId|from|to|pinned|lastAt, 퍼센트 인코딩). 깨진 줄은 건너뛰고, 해석할 수 없는 원문은
  덮어쓰기 전에 `rides_v1_backup`에 보관하며, 저장소 예외로 앱이 죽지 않는다.

### 1탭 반대 방향 (`출발 ↔ 도착 바꾸기`)
- 지하철: 빠른 시작의 [↔ 반대로], 구간 선택 카드의 [↔ 출발·도착 바꾸기]가 승차역과 하차역을 맞바꾼다.
- 버스: 내 노선·대표 노선 카드의 [↔ 반대]가 `BusRoute.reversed()`(승차/하차·경유 순서 반전)로 바로 출발한다.
  부산/양산 시내버스(왕복 운행 확인)만 표시하고, 방향별 시간표가 다른 시외버스와 안내 카드는 제외.

### 도착 예정 시각 `HH:MM` (`ClockText`)
- 진행 중 카드: 카운트다운 옆에 "도착 예정 HH:MM"(일시정지 중에는 "일시정지 중"), 0.5초마다 갱신.
- 구간 선택 카드: "정거장 N개 · X km · 예상 M분 · 도착 예정 HH:MM".

### 감사에서 고친 버그 (PadFont/PadCTS 교훈 반영)
- **서버 재시작 경합**: 포트 저장·토큰 재생성이 `stopServer` → 300ms 뒤 `startServer`를 호출해, 그 사이
  `stopSelf()`로 서비스가 내려가면 서버가 꺼진 채 남을 수 있던 경합을 없앴다. 이제 `restartServer()`가
  한 번의 `ACTION_SERVER_ON`으로 보내고 `startServerInternal()`이 같은 포트·토큰이면 재사용, 다르면 옛 서버를
  `stopAsync()`로 내리고 새로 바인딩한다.
- **메인 스레드 블로킹**: `stopServerInternal()`이 `TriggerServer.stop()`(accept 스레드를 최대 1.5초 join)을
  부르던 것을 리스닝 소켓만 닫는 `stopAsync()`로 바꿨다. `stop()`은 기존처럼 대기한다.
- **느린 연결 격리**: 요청을 accept 스레드에서 처리해 느린 클라이언트 하나가 최대 3초 동안 다른 `/ping`·`/alight`를
  막던 문제를 연결별 데몬 스레드(최대 16개)로 해결.
- **서버 시작 실패 표시**: 포트가 사용 중이면 UI가 "시작 중…"에 머물던 것을 `serverError()`와
  "서버를 시작하지 못했습니다" 안내로 표시.
- **영상 일시정지 사후 확인**: `dispatchMediaKeyEvent()`는 반환값이 없어 정지 키를 무시하는 앱에서도
  "성공"으로 끝나 오디오 포커스 폴백이 한 번도 실행되지 않았다. 정지 키를 보낸 450ms 뒤
  `AudioManager.isMusicActive()`로 아직 소리가 나면 `MediaPause.confirmPausedAfterKey()`가 임시 오디오 포커스를
  요청하고 2.5초 뒤 반납한다.
- **노선 저장소 복구**: 읽기 예외·유형 불일치(`getAll()` 사용)·비정상 숫자·중복 노선에 안전해지고, 해석할 수 없는
  원문은 `routes_v1_backup`에 백업한 뒤 빈 목록으로 시작한다.
- **화면 재생성**: 회전·테마 변경(`recreate()`) 때 역 검색어가 사라지던 것을 `onSaveInstanceState`로 보존.
  `onConfigurationChanged`는 `recreate()` 없이 다시 그리기만 하고, 테마 버튼은 업데이트 확인·다운로드 중
  재생성을 막으며, 진행 중 업데이트는 기존 `adoptDownload`/`adoptCheck`로 이어받는다.
- **교차 확인**: 슬라이더는 PadFont v1.2.3처럼 터치 슬롭을 직접 구현할 필요 없이 플랫폼 `SeekBar`(스크롤 컨테이너
  안에서 세로 스와이프를 양보)를 쓰고 있음을 계약 테스트로 고정. 트랙은 PadCTS v1.2.3 수정이 이미 들어간
  `GlassSliderTrack`(8 dp)이며, 모든 다이얼로그(2개)가 `LiquidGlassDrawable.dialog()`(DIALOG_PERCENT=0)와
  단색 무채색 배경만 쓰는지 테스트로 고정.

### 테스트
- `sh tests/run-tests.sh`: **633 체크** (v0.0.1 419 + v0.0.2 214). RideBook·ClockText·BusRoute 반대 방향·
  TriggerServer 재시작/느린 연결/사용 중 포트·RouteStore 복구·MediaPause 사후 확인·슬라이더/재생성/다이얼로그/
  배경 소스 계약·6개 언어 README 계약.

### 문서
- `README.md`(한국어 우선) + `README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`.
- `docs/BENCHMARK.md` — 카카오지하철·지하철종결자·카카오버스·Transit·Citymapper·지하섬·이번정거장 비교.
- `docs/releases/v0.0.2.md`.

## v0.0.1 — 2026-12-26

First release. Package `dev.warage.nextstop`, versionCode 1, minSdk 28 / targetSdk 35.

### 지하철
- Busan Metro Line 1 (40 stations), Line 2 (44 incl. 양산중앙), Line 3 (17), Line 4 (14),
  Donghae Line 부전–태화강 (23), Busan–Gimhae LRT (21) and **Yangsan Line 노포–북정 (7)** — 166 station entries.
- **Yangsan Line and Line 2 양산중앙 extension are marked "2026-12-31 개통 예정"** (opening ceremony 12/30,
  free ride 12/30 15:30–18:00; 노포–북정 ≈ 25 min; 219 trips/day; fare same as Busan Metro).
- Yangsan stations tagged (`양산`) on Line 2 (호포·증산·부산대양산캠퍼스·남양산·양산·양산중앙) and the Yangsan Line
  (사송·내송·양산시청·양산중앙·신기·북정).
- Tap boarding station → tap target station → `[하차 알림 시작]`. Directions are inferred automatically;
  estimated time uses 0.55 km/min over the official cumulative distances. Station search across all lines.

### 버스 (부산 / 양산 / 시외)
- Filter chips `전체 / 부산 / 양산 / 시외`.
- 15 curated, source-verified example routes (2026-12-26):
  - 부산: 1003 (기장교리↔부산대학병원), 1002 급행 (용당↔센텀, via 노포역), 148, 57, 88, 101
  - 양산: 17 (증산↔노포역, via 양산시외버스터미널·양산역·사송), 2100 직행좌석 (노포역↔울산, via 덕계),
    58, 60
  - 시외: 노포(부산종합버스터미널) → 석계(양산 하북, 14분·1,900원·24회), 노포 → 통도사신평(양산 하북,
    25분·3,000원·24회), 양산시외버스터미널 → 부산해운대(50분·3회), 양산 → 울산(60분·33회),
    plus an 안내 card: **no direct Nopo ↔ Yangsan-downtown intercity bus** (use Yangsan 17 or the 12/31 Yangsan Line).
- Saved routes: add / edit / delete, percent-encoded storage, duplicate guard, Busan/Yangsan/intercity tags.
- 공공데이터포털 API key hook: key stored locally (masked), honest "not wired yet" caption in v0.0.1.

### 연동 · 설정
- **iPhone Shortcuts webhook server** inside a specialUse foreground service: configurable port (default 8765),
  random 32-hex per-install token, LAN/loopback addresses, one-tap copyable
  `http://<ip>:<port>/alight?token=…&label=…` URLs, 5-step Korean Shortcuts guide, `127.0.0.1` connection test.
  `GET /ping` 200; `/alight` requires the token (401 otherwise), accepts GET or POST form, label up to 60 chars.
- **Alert actions**: media pause toggle (`KEYCODE_MEDIA_PAUSE`, transient `AUDIOFOCUS_GAIN_TRANSIENT` fallback
  released after 2.5 s), vibration + high-priority notification + in-app popup toggle, pre-alert
  (1정거장 전 / 2정거장 전 / N분 전 1–30), and `[하차 알림 + 영상 정지 테스트]`.
- **GPS (experimental)**: provider/hardware/permission/location-on status; on GPS-less devices such as OPD2515
  the toggle is locked with "이 기기엔 GPS가 없거나 꺼져 있음". v0.0.1 shows status/last fix only;
  coordinate-based auto-alight is planned for a later version.
- **Theme**: 자동(시스템) / 라이트 / 다크 — pure neutral solid background `#F5F6F8` / `#0E1014`.
- **Liquid Glass**: dock and card 0–100 % opacity sliders (`dock_glass_pct`, `card_glass_pct`), 100 % = clear
  glass, dialogs always opaque (`DIALOG_PERCENT = 0`).
- **5 selectable launcher icons** with `<activity-alias>` switching: 클래식 스탑, 모노 다크, 미니멀 화이트,
  지하철 라인, 버스 · 시외 — header logo switches together.
- **In-app updater** (`WaraGe/NextStop`): launch popup toggle (default ON), manual check, GitHub API with
  403→redirect fallback, SHA-256 verification (API digest + `.apk.sha256` reconciled), signer check, install
  via app-private ContentProvider.

### Testing
- 419 desktop JVM checks (`sh tests/run-tests.sh`): palette & resource colours, GlassOpacity dialog rules,
  ThemeMode, 166-station MetroData integrity & transfers, BusData/RouteCodec/RouteStore CRUD, RideCountdown
  state machine, UrlBuilder + live TriggerServer socket tests (401/404/405/400/200, Korean labels, clean stop),
  MediaPause fallback, GpsSupport absence handling, AlightSettings, IconChoice/manifest, GlassSliderTrack,
  AppUpdater SHA-256/JSON/fallback, UpdatePopup.

### Signed release
- `NextStop-0.0.1.apk` — APK Signature Scheme v3 only, RSA 2048, cert SHA-256
  `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`.
- Keystore kept outside the repository at `/workspace/nextstop-keystore/` (never committed).
