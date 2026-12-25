# NextStop — Changelog

## v0.0.4 — 2026-12-26

`versionCode 4` · `versionName 0.0.4` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 새 기능 1 — 도착 진동 패턴 선택 (`VibrationChoice`, `AlightRunner`, `AlightSettings`)
- 하차 시점 진동을 4가지 중 고른다: **기본**(`0,420,160,420` — v0.0.1부터의 진동 2번 그대로) · **강하게**(0.5초씩 3번) · **길게**(0.9초 1번) · **짧게**(0.2초 1번).
- 연동·설정 → `ALERT` 카드의 **"도착 진동 패턴"** 2×2 선택 칸(360dp에서도 선택 배지까지 들어감)에서 고르고 `settings`의 `vibrate_pattern`에 저장. 모르는 저장값은 기본.
- `AlightRunner.vibrate()`가 `VibrationEffect.createWaveform(pattern, -1)`로 선택한 파형을 울린다. 미리 알림 진동(짧게 260ms)은 그대로.
- 벤치마크: 하차벨의 커스텀 진동 패턴, 이어폰 위치 알림의 진동 세기(약하게·보통·강하게), 꼬끼오 알람의 단계적 알람 → 4개 선택지로 간단히 반영.

### 새 기능 2 — 구간 별칭 (`RideBook`, `MainActivity`)
- **빠른 시작**의 최근·★즐겨찾기·추천 프리셋 행에 **[✎ 별칭]** 버튼. 별칭(예: `출근길`)이 제목이 되고 메타 줄에 원래 구간이 남는다.
- 세 번째 불투명 Liquid Glass 다이얼로그(입력칸 + [별칭 지우기] [취소] [저장]).
- 전용 키 `rides_v1_alias`(줄당 `lineId|from|to|alias` 4필드, 퍼센트 인코딩). 기존 `rides_v1` 5필드 형식은 그대로라 v0.0.3 저장과 완전 호환.
- 최대 16글자(코드 포인트 — 이모지는 1글자), 최대 16개(넘으면 oldest 정리). 줄바꿈·탭→공백, 제어 문자 제거, 빈 값이면 삭제. 손상 별칭 줄은 무시.

### 감사에서 고친 버그 (재현 + 회귀 테스트)
- **RideCountdown 일시정지 중 이벤트**: 서비스 티커가 정지 중에도 `tick()`을 불러 미리 알림 구간·0초에서 멈춰 있으면 `PRE_ALERT`/`ALIGHT`가 울렸다 → `tick()`은 `running`일 때만 이벤트.
- **MediaPause 상태 잔존·포커스 누수**: `pause(false)` 후에도 `keyPaused`가 남아 `confirmPausedAfterKey`가 포커스를 잡았다 → `pause()` 시작 시 초기화·기존 포커스 반납. `AndroidMediaOutput.requestTransientFocus`도 기존 포커스를 먼저 반납.
- **TriggerServer 같은 포트 재시작 `BindException`(간헐)**: `stopAsync()`가 활성 연결 소켓을 남겨 느린 클라이언트가 포트를 잡고 있었다 → 활성 연결도 닫고 `start()`가 지정 포트일 때 최대 4회(40ms) 재시도. 느린 클라이언트를 붙인 채 재시작 5/5 성공.
- **TriggerServer 헤더 토큰**: `X-NextStop-Token` · `Authorization: Bearer`(대소문자·공백 허용) 지원. 쿼리 → 본문 → 헤더 순, 빈 토큰은 다음 출처로 폴백.
- **TriggerServer `pre`/`preMin` 주입**: 줄바꿈·임의 문자가 알림 문구에 들어가던 것을 1~9 / 1~60 ASCII 숫자만 허용으로 수정.
- **TriggerServer 중복 `Content-Length`**: 값이 다른 두 헤더는 400 `bad_request`(요청 밀수 차단), 같은 값은 무시. 헤더 바이트에 CRLF 2바이트 포함.
- **RouteStore id 충돌**: 쓰고 있는 id로 다른 노선을 add하면 재시작 때 하나가 사라지던 것 → 충돌 시 `newId()` 발급.
- **RouteCodec 필드 수**: 13필드 이상도 받던 것을 정확히 12필드만 허용.
- **AppUpdater 사전 릴리스 비교**: `beta.2` > `beta.10`으로 나오던 문자열 비교를 시맨틱 버전 숫자 비교로(`alpha < alpha.1`, `alpha.1 < alpha.beta`, `+build` 무시).
- **시외버스 출발 직후 미리 알림**: `stopsBetween()==1`인 노포→석계 · 양산→해운대 시외버스가 첫 틱에 PRE_ALERT → `AlightSettings.preAlertPlan`이 stops≤1이면 분 단위(최소 2분)로 대체. 나머지 12개 버스 노선은 그대로.
- **NextStopService 불필요한 포그라운드 시작**: 진행 중 카운트다운이 없을 때 `pauseTrip/resumeTrip/cancelTrip`이 서비스를 깨우지 않는다.
- **RideBook 시계 역행**: 같은 구간 재기록 시 `lastAt`이 뒤로 가지 않게 최댓값 유지.
- **비텍스트 대비 3:1 (WCAG 1.4.11)**: 다크 `op_choice_stroke` `#5A6A80 → #62748C`(2.90 → 3.35), 라이트 `op_slider_track` `#8C9DB1 → #788BA1`(2.77 → 3.50), 다크 `op_slider_track` `#55657A → #5F7087`(2.99 → 3.52).

### 테스트
- `sh tests/run-tests.sh`: **1027 체크** (v0.0.3 844 + v0.0.4 183). 6개 언어 README 구조/로컬 링크, 로컬 HTTP 서버 403→302 폴백 왕복, `storeVerifiedApk` 왕복·실패 시 이전 APK 보존, 실소켓 헤더 토큰·같은 포트 재시작 포함.

### 문서
- `README.md` + 5개 언어 README, `docs/releases/v0.0.4.md`, `docs/BENCHMARK.md`, `docs/SOURCES.md` 갱신.

## v0.0.3 — 2026-12-26

`versionCode 3` · `versionName 0.0.3` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 노선별 표정 속도 보정 (`MetroData`)
- 모든 노선에 0.55 km/분을 똑같이 적용하던 것을 노선별 평균 표정 속도로 바꿨다.
  1호선 `0.52` · 2호선 `0.51` · 3호선 `0.50` · 4호선 `0.52` · 동해선 `0.84` · 김해경전철 `0.60` · 양산선 `0.50` km/분
  (기준: 1호선 다대포해수욕장→부산역 ≈38분, 동해선 부전→태화강 76분, 양산선 노포→북정 ≈25분, 김해경전철 표정속도 38 km/h 이상).
- 동해선 부전→태화강 116분 → **76분**, 양산선 노포→북정 **25분**, 노포→양산중앙 **19분**.
- 구간 선택 카드: "예상 시간은 ○호선 평균 X.XXkm/분 기준 근사치이며 환승·대기 시간은 포함하지 않습니다."

### 환승역 안내 (`MetroData.transferNote`)
- 노선을 갈아타는 구간은 한 노선 예상 시간으로 계산하지 않는다(같은 노선 구간만).
- 승차역·하차역이 환승역이면 구간 선택 카드에 안내를 붙인다 — 서면(1↔2), 덕천(2↔3), 미남(3↔4), 연산(1↔3),
  벡스코(2↔동해선), 사상(2↔김해경전철), 대저(3↔김해경전철), 부전·교대(1↔동해선), 거제(3↔동해선), 수영(2↔3),
  동래(1↔4), 노포(1↔양산선), 양산중앙(2↔양산선).
- 양산선 노포↔양산중앙: "노포(양산선 ↔ 1호선) · 양산중앙(양산선 ↔ 2호선) — 노포·양산중앙은 개찰구를 통과하지 않고 환승 (2026-12-31 개통 예정)".
- 빠른 시작 양산선 메타에 "노포(1호선)·양산중앙(2호선) 환승" 표시.

### 버스 대표 노선 검색 (`BusData.search`)
- 버스 탭 `CURATED`에 노선 번호·정류장 검색 입력칸 추가(예: 17, 노포, 통도사). 지역 칩과 함께 동작,
  노선 번호·유형·승차/하차/경유 정류장·요금·메모 부분 일치(대소문자 무시), 입력 중 목록만 갱신, `busQuery` 재생성 보존.

### 알림 소리 켜기/끄기 (`AlightSettings`, `AlightRunner`)
- 하차 알림 동작에 "알림 소리" 스위치(기본 켜짐) 추가. 끄면 무음 채널 `nextstop_alerts_quiet`
  (`setSound(null, null)`)로 게시해 소리 없이 진동·팝업만 사용한다. 기존 영상 정지·진동·팝업 스위치와 독립.

### 감사에서 고친 버그 (재현 + 회귀 테스트)
- **TriggerServer 16 연결 포화**: 17번째 연결을 그냥 끊던 것을 `503 Service Unavailable`
  `{"ok":false,"error":"too_many_connections"}` 응답 후 닫도록 고쳤다. 슬롯이 풀리면 `/ping` 200 복귀.
- **상수 시간 토큰 비교**: 자체 루프를 `MessageDigest.isEqual`로 교체(길이 차이 누수 제거).
- **요청 줄 길이 제한**: 요청 줄이 16KB를 넘어도 431을 돌려주도록 보강.
- **NextStopService 단조 시계**: 시작·일시정지·재개·틱·남은 시간·포그라운드 알림이 모두
  `SystemClock.elapsedRealtime()`을 쓰는 것을 계약 테스트로 고정(벽시계는 `gpsFixAt` 표시에만).
- **RideBook**: 저장 줄은 정확히 5필드만 허용, `%FF%FE`·잘린 UTF-8 등 손상 퍼센트 인코딩은 건너뛰고 전체 손상 시
  `rides_v1_backup`에 보관. ★ 고정 해제는 최근 탑승 맨 앞으로(최근 4개가 차 있어도 사라지지 않음).
  같은 구간 재기록은 고정 유지·시각 갱신. 추천 프리셋 3개는 빈 기록에서도 유효.
- **RouteCodec/UrlBuilder**: 이스케이프되지 않은 서로게이트 쌍(이모지)을 "??"로 깨뜨리던 디코딩을 코드 포인트 단위로 고쳤다.
- **BusRoute.reversed() 전수 감사**: 내장 15개 중 왕복 시내버스 10개(부산 6 + 양산 4)만 반대 방향 가능,
  시외 4개 + 안내 1개(총 5개)는 `canReverse() == false`. 두 번 뒤집으면 원래 순서로 복귀.
- **AppUpdater/UpdatePopup**: HTML 본문의 `/releases/tag/v0.0.3" class=...` 같은 따옴표·공백에서 태그 파싱이
  멈추도록 수정, `fallbackRelease`가 `../evil`·따옴표·공백 태그를 거부, `pickApkAsset`이 다른 버전의 APK를
  대신 고르지 않음, `UpdatePopup.enabled("no")` 꺼짐 처리·시계 역행 재확인 테스트.
- **대비·좁은 화면**: 라이트 `op_text_muted` `#667180 → #5B6675`(surface_high 4.30 → 5.06),
  `op_success` `#1D7A48 → #176B3E`(컨테이너 4.59 → 5.62). 빠른 시작의 세 버튼을 가로 스크롤 행으로 감싸
  360dp·큰 글꼴에서도 잘리지 않게 함.

### 테스트
- `sh tests/run-tests.sh`: **844 체크** (v0.0.2 633 + v0.0.3 211). 6개 언어 README 구조/로컬 링크,
  360dp `NarrowLayout`, Lang 플레이스홀더, 라이트/다크 WCAG 대비 34쌍 포함.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`).
- `docs/releases/v0.0.3.md`, `docs/BENCHMARK.md`, `docs/SOURCES.md` 갱신.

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
