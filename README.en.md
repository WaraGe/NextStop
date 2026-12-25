# NextStop

[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**Busan · Yangsan alight alerts & video pause** — pure-Java Android app (minSdk 28 / targetSdk 35).
[Latest APK](https://github.com/WaraGe/NextStop/releases/latest) · [Changelog](CHANGELOG.md) · [v0.0.5 release notes](docs/releases/v0.0.5.md) · [Benchmark](docs/BENCHMARK.md)

NextStop helps you get off at the right stop. Pick a Busan/Yangsan subway station or bus stop, start a countdown,
and NextStop **pauses the video you are watching, vibrates and pops an alert** when you arrive. On a tablet without
GPS (OPPO Pad Mini OPD2515) an **iPhone Shortcuts location automation** can call NextStop's local webhook instead.

Current version: **v0.0.5** (`versionCode 5`).

> **v0.0.5 — countdown ±1 min / ±2 min micro adjustment · stronger webhook connection test · deep audit fixes**
> - **Countdown micro adjustment**: the active **Alight countdown** card gets **[−2 min] [−1 min] [+1 min] [+2 min]** buttons — extend when departure is delayed, shorten when you arrive early. Remaining time, estimated arrival (HH:MM), remaining stops and the progress bar update immediately, and it works while paused too (cumulative ±60 min, ±30 min per service call, never below zero).
> - **Webhook connection test**: a **[Test]** button on every address row in Link & settings → TRIGGER and **[Test all addresses]** in the guide card send a real `/ping` to each address:port and list the addresses that answered `200 OK`. Also fixed a device bug where the click handler opened a socket on the main thread, so Android's `NetworkOnMainThreadException` was swallowed as -1 and **the test always said "no response" on a real phone** — probing now runs on a worker thread.
> - **Deep audit fixes (reproduced + regression tests)**: `NextStopService` uses `stopSelf(lastStartId)` so an arrival stop never kills an immediate new trip; `TriggerServer` malformed `Content-Length` → 400, truncated body → 400, slow header → 408, no lingering old accept thread after restart, token header case/tabs, emoji label truncated safely at 60 code points; `UrlBuilder` IPv6 brackets/zone ID; `AlightSettings.parsePort` ASCII digits only; `RideBook` alias leading spaces and unpaired surrogates, corrupt alias backup (`rides_v1_alias_backup`), edited alias refreshed as newest; `RouteStore` max 100 routes; `AppUpdater` rejects draft releases, `Cache-Control: no-cache`, emoji-safe summary cut.
> - **README in 6 languages** (Korean primary · English · 简体中文 · 繁體中文 · 日本語 · ไทย). Same signing key and 8 permissions as v0.0.1.

## Tabs & sections

| Tab | Sections | What it does |
| --- | --- | --- |
| **Subway** | `RIDE` · `LINE` · `STATION` | **Quick start** (recent rides · ★ favorites · presets, 1-tap start · ↔ reverse · **✎ nickname**), active countdown (remaining time, stops, **arrival HH:MM**, **±1 / ±2 min adjustment**, pause/resume/cancel), 7 lines / 166 station entries: Busan Metro 1–4, Donghae Line (Bujeon–Taehwagang), Busan–Gimhae LRT, and Yangsan Line (Nopo–Bukjeong, **opens 2026-12-31**; Line 2 YangsanJungang extension is marked opening soon too). Boarding station → target station, [↔ Swap from/to], **per-line speed + transfer notes**, station search across all lines. |
| **Bus** | `MY ROUTES` · `CURATED` · `REALTIME API` | Saved routes (add/edit/delete, persisted, duplicate guard), 15 curated routes + filter chips **All / Busan / Yangsan / Intercity** + **route number / stop search** (verified 2026-12-26, including Nopo → TongdosaSinpyeong/Seokgye coaches and the note that no direct Nopo ↔ Yangsan-downtown coach exists), **[↔ Reverse]** only on the 10 reversible city buses, public-data-portal API key storage hook (live lookup not wired yet). |
| **Link & settings** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` | iPhone Shortcuts webhook server (port + per-install secret token + copyable URLs + per-address / all-address **[connection test]** + 5-step Korean guide, start-failure reason shown), media pause / vibration + popup / **arrival vibration pattern** (standard · strong · long · short) / **alert sound** / pre-alert (1–2 stops or N minutes before), `[Alight alert + pause video test]`, GPS status (locked on GPS-less devices), auto/light/dark theme, two Liquid Glass transparency sliders (dock & card 0–100 %), 5 launcher icons, in-app updater (GitHub `WaraGe/NextStop`, SHA-256 verified). |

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

## Build

Requirements: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`). No Gradle.

```bash
./build.sh                 # → nextstop-unsigned.apk (uses ANDROID_HOME or /workspace/.cache/toolchain/sdk)
sh tests/run-tests.sh      # desktop JVM unit tests (1155 checks)
```

Sign (APK Signature Scheme v3 only, minSdk 28):

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.0.5.apk nextstop-unsigned.apk
```

The release keystore lives outside the repository at `/workspace/nextstop-keystore/` (never commit `*.jks` or
`keystore.env`). Certificate SHA-256: `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`.

## Project layout

```
AndroidManifest.xml        package dev.warage.nextstop · 5 <activity-alias> launcher icons
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3-tab Liquid Glass UI (quick start · reverse · arrival clock · bus search · alert sound)
  NextStopService.java     foreground service: TriggerServer + RideCountdown + GPS status (monotonic elapsedRealtime)
  AlightRunner.java        pause media + vibrate (chosen pattern) + notification + in-app event (sound/quiet channels)
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + transient audio-focus fallback + isMusicActive
  MetroData.java           Busan/Yangsan subway lines, stations, per-line speed, transfer notes (generated)
  BusData.java             curated Busan/Yangsan/intercity bus routes + search (v0.0.3)
  BusRoute/RouteCodec/RouteStore.java  model (reversed copy), percent-encoded codec, corruption-safe CRUD
  RideBook.java            recent rides · ★ pinned · commute presets · route nicknames (v0.0.2, hardened v0.0.3/v0.0.4/v0.0.5)
  VibrationChoice.java     arrival vibration patterns (standard · strong · long · short) — pure Java (v0.0.4)
  ClockText.java           estimated arrival HH:MM (v0.0.2)
  RideCountdown.java       countdown state machine (pre-alert / alight / pause / cancel; no events while paused)
  TriggerServer/UrlBuilder.java  local HTTP webhook + URL escaping (16-conn cap 503, MessageDigest.isEqual)
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  pure-Java core (unit tested)
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  shared Liquid Glass frame
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  in-app updater (GitHub Releases + SHA-256)
  IconChoice/LauncherIcons.java  5 selectable launcher icons
res/                       values(-night) colors/styles, vector icons, 5 mipmap icon sets
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py (5 icon sets), gen_metro.py + data/stations.json
docs/SOURCES.md            data sources, verification dates and known limits
docs/BENCHMARK.md          alight-alert app benchmark and improvements adopted (v0.0.5)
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

Not verified on a physical device at v0.0.5: installing/running on an OPPO Pad Mini (OPD2515) or other device, **tapping ±1/±2 min and seeing the countdown, arrival HH:MM, vibration and alert change**, the **worker-thread `/ping` connection test answering 200 OK and showing its toast on a real Android phone** (the main-thread network exception fix), a real iPhone Shortcuts automation calling the server and per-address LAN [Test] succeeding on the same Wi-Fi/hotspot, the ± button horizontal scroll row, nickname dialog and vibration grid on a 360 dp screen / large font / dark & light (static width math and source-contract tests only), media pause, quiet alert channel and vibration feel in real video apps, and the live public-data-portal arrival API (only the key storage hook is provided).

## License

GPL-3.0-only. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.
