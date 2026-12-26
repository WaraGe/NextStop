# NextStop

[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**Busan · Yangsan alight alerts & video pause** — pure-Java Android app (minSdk 28 / targetSdk 35).
[Latest APK](https://github.com/WaraGe/NextStop/releases/latest) · [Changelog](CHANGELOG.md) · [v0.1.2 release notes](docs/releases/v0.1.2.md) · [v0.1.1 release notes](docs/releases/v0.1.1.md) · [v0.1.0 release notes](docs/releases/v0.1.0.md) · [v0.0.9 release notes](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [Benchmark](docs/BENCHMARK.md)

NextStop helps you get off at the right stop. Pick a Busan/Yangsan subway station or bus stop, start a countdown,
and NextStop **pauses the video you are watching, vibrates and pops an alert** when you arrive. On a tablet without
GPS (OPPO Pad Mini OPD2515) an **iPhone Shortcuts location automation** can call NextStop's local webhook instead.

Current version: **v0.1.2** (`versionCode 12`).

> **v0.1.2 — HTML5 six-state comments (`--!>`) · CDATA/DOCTYPE boundaries · local server Host/Origin 403 · one-line alert mode status**
> - **One-line arrival alert status (`AlertMode`, `MainActivity`)**: the active countdown card and the `하차 알림 동작` (alert behaviour) card in settings now show how the arrival alert will actually sound right now — `도착 알림: 소리 + 진동 + 상단 알림` (sound + vibration + notification), `도착 알림: 진동 + 상단 알림 (소리 꺼짐)` (vibration + notification, sound off), `도착 알림: 진동만 — 알림 권한이 없어 상단 알림·소리가 안 울립니다` (vibration only, notification permission missing) or `도착 알림: 무음 · 무진동 — 앱 안내만 표시 (진동 + 알림 팝업 꺼짐)` (silent, in-app only). The wording follows what `AlightRunner.fire` really does: turning off vibration + alert popup also turns off the notification and sound, and without notification permission only vibration fires.
> - **Deep audit fixes (reproduced + regression tests)**: `AppUpdater.readHtmlTag` now runs the HTML5 six-state comment machine (comment start · start dash · comment · end dash · end · end bang) — `<!-- x --!>` now closes the comment, `<!>` and `<!->` bogus comments close at that same `>`, and a `>` inside a quoted `<!DOCTYPE …>` or inside `<![CDATA[ … ]]>` no longer ends the zone early (identical results down to 1-byte chunks). `TriggerServer` sends `Connection: close` on 413/431/400/403/408 responses that did not read the request body, half-closes and drains only a bounded amount (64KB · 150ms) so RST cannot swallow the response and leftover bytes can never be parsed as another request; `Transfer-Encoding` + `Content-Length` together, unsupported `Transfer-Encoding` and conflicting duplicate `Host` headers are 400. Dotted domain Hosts (DNS rebinding) get 403 `forbidden_host`; cross-origin `Origin` / `Sec-Fetch-Site: cross-site` get 403 `forbidden_origin`, and the shortcut guide card states this boundary (`ShortcutCheck.boundaryNote`). A 1-minute bus hop disables the pre-alert (`preAlertPlan` → 0 = none), and `BackupFiles.readFile` refuses symbolic links, directories and special files while the stream reader stops on a stuck 0-byte stream.
> - **Verified**: `sh tests/run-tests.sh` (JVM + live sockets + local HTTP stubs, **2583 checks**), `zipalign -c 4`, `apksigner verify` (existing v3-only key), `aapt dump badging` (versionCode 12, 8 permissions). README in 6 languages (Korean primary).
> - **Previous (v0.1.1)**: Shortcut setup check summary (`ShortcutCheck`) · HTML comment/DOCTYPE fallback scan fix · subway trips now use `preAlertPlan` so short hops (Seomyeon → Bujeon) no longer pre-alert right after boarding.

## Tabs & sections

| Tab | Sections | What it does |
| --- | --- | --- |
| **Subway** | `RIDE` · `LINE` · `STATION` | **Quick start** (recent rides · ★ favorites · presets, 1-tap start · ↔ reverse · **✎ nickname**, **Quick search/filter** (nickname · station partial match, All/★Favorites/Recent scope chips)), active countdown (remaining time, stops, **arrival HH:MM**, **±1 min / ±2 min adjustment**, pause/resume/cancel), 7 lines / 166 station entries: Busan Metro 1–4, Donghae Line (Bujeon–Taehwagang), Busan–Gimhae LRT, and Yangsan Line (Nopo–Bukjeong, **opens 2026-12-31**; Line 2 YangsanJungang extension is marked opening soon too). Boarding station → target station, [↔ Swap from/to], **per-line speed + transfer notes**, station search across all lines. |
| **Bus** | `MY ROUTES` · `CURATED` · `REALTIME API` | Saved routes (add/edit/delete, persisted, duplicate guard, **saved-route search** (route number · stops · type · note partial match)), 15 curated routes + filter chips **All / Busan / Yangsan / Intercity** + **route number / stop search** (verified 2026-12-26, including Nopo → TongdosaSinpyeong/Seokgye coaches and the note that no direct Nopo ↔ Yangsan-downtown coach exists), **[↔ Reverse]** only on the 10 reversible city buses, public-data-portal API key storage hook (live lookup not wired yet), **JSON backup & restore** (copy backup · paste restore · **Export to file · Import from file** (SAF, no extra permission, 4MB cap) · merge/overwrite · schema 1 · 2MB cap · detailed errors). |
| **Link & settings** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` · `APP` | iPhone Shortcuts webhook server (port + per-install secret token + copyable URLs + **Shortcut URL helper** (quick destination + pre-alert picker → complete URL preview & copy) + per-address / all-address **[connection test]** + 5-step Korean guide, start-failure reason shown), media pause / vibration + popup / **arrival vibration pattern** (standard · strong · long · short) / **alert sound** / pre-alert (1–2 stops or N minutes before), `[Alight alert + pause video test]`, GPS status (locked on GPS-less devices), auto/light/dark theme, two Liquid Glass transparency sliders (dock & card 0–100 %), 5 launcher icons, in-app updater (GitHub `WaraGe/NextStop`, SHA-256 verified), **App info · diagnostics** (version · 8 permissions · 166 stations · 15 routes · my routes **summary badge**). |

## Design rules

- **Pure neutral solid backgrounds only**: light `#F5F6F8`, dark `#0E1014`. No gradients, ambient orbs or tinted backgrounds.
- **Liquid Glass frame** shared with PadFont/PadCTS: floating bottom dock, `dock_glass_pct` / `card_glass_pct` sliders (0 % opaque → 100 % clear glass), shadow clipped outside the glass.
- **Dialogs are always opaque** (`GlassOpacity.DIALOG_PERCENT = 0`), independent of both sliders.
- Sliders are the platform `SeekBar` (yields vertical swipes inside the scrolling page and only drags after the touch slop) with a slim 8 dp track (`GlassSliderTrack`).
- Clear section headers, one responsibility per card, touch targets ≥ 44–48 dp, stacked buttons in narrow windows, equal-grid icon tiles with a check badge, WCAG AA (4.5:1) text contrast in light and dark.

## Permissions (minimal)

`INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`,
`POST_NOTIFICATIONS`, `VIBRATE`, optional `ACCESS_FINE_LOCATION` (requested only when GPS is turned on),
`REQUEST_INSTALL_PACKAGES` (only for the in-app updater's system install screen).

No `ACCESS_BACKGROUND_LOCATION`, no `SYSTEM_ALERT_WINDOW`, no storage permission, no root, no Xposed/Zygisk.
Backup files use SAF (the system document picker) with no extra permission.

## Build

Requirements: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`). No Gradle.

```bash
./build.sh                 # → nextstop-unsigned.apk (uses ANDROID_HOME or /workspace/.cache/toolchain/sdk)
sh tests/run-tests.sh      # desktop JVM unit tests (2583 checks)
```

Sign (APK Signature Scheme v3 only, minSdk 28):

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.2.apk nextstop-unsigned.apk
```

The release keystore lives outside the repository at `/workspace/nextstop-keystore/` (never commit `*.jks` or
`keystore.env`). Certificate SHA-256: `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`.

## Project layout

```
AndroidManifest.xml        package dev.warage.nextstop · 5 <activity-alias> launcher icons
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3-tab Liquid Glass UI (quick start search · reverse · arrival clock · bus search · alert sound · shortcut URL helper · SAF backup files v0.0.9 · app info summary badge · live dialog palette refresh v0.1.0)
  QuickFilter.java         quick search & scope filter for recent/pinned rides (nickname·station·line) and saved routes (number·stops·note) — pure Java (v0.0.8)
  NextStopService.java     foreground service: TriggerServer + RideCountdown + GPS status (monotonic elapsedRealtime)
  AlightRunner.java        pause media + vibrate (chosen pattern) + notification + in-app event (sound/quiet channels)
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + transient audio-focus fallback + isMusicActive
  MetroData.java           Busan/Yangsan subway lines, stations, per-line speed, transfer notes (generated)
  BusData.java             curated Busan/Yangsan/intercity bus routes + search (v0.0.3)
  BusRoute/RouteCodec/RouteStore.java  model (reversed copy), percent-encoded codec, corruption-safe CRUD
  RideBook.java            recent rides · ★ pinned · commute presets · route nicknames · backup import (v0.0.2, hardened v0.0.3–v0.0.6)
  BackupCodec.java         JSON backup/restore codec (saved routes · rides · nicknames, schema 1, merge/overwrite, top-level members only · depth 64 v0.0.9, strict \uXXXX · idempotent export v0.1.0) — pure Java (v0.0.6)
  BackupFiles.java         SAF backup file export/import helper (suggested name · 4MB cap · strict UTF-8) — pure Java (v0.0.9) · v0.1.2 symlink/0-byte-stream guard
  AppSummary.java          app info/diagnostics one-line badge and backup export summary text — pure Java (v0.1.0)
  ShortcutCheck.java       shortcut webhook setup check (server · token · LAN address · notification permission 4/4 badge, callout and fix hints) — pure Java (v0.1.1)
  AlertMode.java           one-line arrival alert status (sound + vibration / vibration only / sound off / silent / no permission) — pure Java (v0.1.2)
  VibrationChoice.java     arrival vibration patterns (standard · strong · long · short) — pure Java (v0.0.4)
  ClockText.java           estimated arrival HH:MM (v0.0.2)
  RideCountdown.java       countdown state machine (pre-alert / alight / pause / cancel; no events while paused)
  TriggerServer/UrlBuilder.java  local HTTP webhook + URL escaping (16-conn cap 503, MessageDigest.isEqual) · v0.1.2 Host/Origin 403 · TE 400 · `Connection: close` drain
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  pure-Java core (unit tested)
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  shared Liquid Glass frame
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  in-app updater (GitHub Releases + SHA-256; canonical/og:url tag priority, strict sha256sum parser, corrupt/stale APK cleanup v0.0.8, rejects tags cut by the budget v0.0.9, strict 4-hex \uXXXX · NextStop- prefix cleanup v0.1.0) · v0.1.2 HTML5 6-state comments `--!>` · CDATA `]]>` · DOCTYPE quotes
  IconChoice/LauncherIcons.java  5 selectable launcher icons
res/                       values(-night) colors/styles, vector icons, 5 mipmap icon sets
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py (5 icon sets), gen_metro.py + data/stations.json
docs/SOURCES.md            data sources, verification dates and known limits
docs/BENCHMARK.md          alight-alert app benchmark and improvements adopted (v0.0.6)
docs/releases/             per-version release notes
```

## Data & honesty

Subway station lists come from the Korean Wikipedia station tables of each line; Yangsan Line and Line 2
YangsanJungang opening status (2026-12-31) follow Busan Metro / Busan city announcements reported 2026-12-11 to
24. Estimated times are approximations from published full-route durations converted to per-line average speeds
(Line 1 0.52 · Line 2 0.51 · Line 3 0.50 · Line 4 0.52 · Donghae 0.84 · Busan–Gimhae LRT 0.60 · Yangsan Line
0.50 km/min) and exclude transfer/waiting time. Transfer notes follow the station tables' transfer flags checked
for symmetry; the gate-free transfer at Nopo and YangsanJungang on the Yangsan Line comes from Busan Metro's
2026-12-24 announcement. Bus and coach examples were verified on 2026-12-26 from public sources listed in
[docs/SOURCES.md](docs/SOURCES.md). Timetables and fares change; always check the operator's official information.

Not verified on a physical device at v0.1.2: rendering of the **one-line alert mode status** and Host/Origin 403 rejection from a real iPhone Shortcut or a foreign web page (local socket tests only), rendering of the **shortcut setup check badge and callout** and the live state of its four items (server start failure reason · LAN address detection · Android 13+ notification permission), when the pre-alert actually rings on a short subway hop (Seomyeon → Bujeon etc.; state-machine unit tests only), installing/running on an OPPO Pad Mini (OPD2515) or other device, the **App info · diagnostics card and its one-line summary badge**, live dialog palette refresh while a system night/day switch happens with a dialog open (JVM unit tests and source-contract tests only), the **SAF export to file / import from file** flow (system document picker, suggested name `NextStop-backup-YYYYMMDD-HHmm.json`, choosing the save location, rejecting files over 4MB, messages for non-UTF-8 and empty files, and the result surviving recreation/rotation while the picker is open — JVM unit tests and source-contract tests only), real GitHub release HTML tag extraction (local HTTP stub only), a real iPhone Shortcuts automation calling the complete URL and per-address LAN [Test] on the same Wi-Fi/hotspot, media pause, quiet alert channel and vibration feel in real video apps, and the live public-data-portal arrival API (only the key storage hook is provided).

## License

GPL-3.0-only. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.
