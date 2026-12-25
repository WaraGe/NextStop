# NextStop — Changelog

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
