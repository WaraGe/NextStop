# NextStop

[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**Busan · Yangsan alight alerts & video pause** — pure-Java Android app (minSdk 28 / targetSdk 35).
[Latest APK](https://github.com/WaraGe/NextStop/releases/latest) · [Changelog](CHANGELOG.md) · [v0.1.13 release notes](docs/releases/v0.1.13.md) · [v0.1.12 release notes](docs/releases/v0.1.12.md) · [v0.1.11 release notes](docs/releases/v0.1.11.md) · [v0.1.10 release notes](docs/releases/v0.1.10.md) · [v0.1.9 release notes](docs/releases/v0.1.9.md) · [v0.1.8 release notes](docs/releases/v0.1.8.md) · [v0.1.7 release notes](docs/releases/v0.1.7.md) · [v0.1.6 release notes](docs/releases/v0.1.6.md) · [v0.1.5 release notes](docs/releases/v0.1.5.md) · [v0.1.4 release notes](docs/releases/v0.1.4.md) · [v0.1.3 release notes](docs/releases/v0.1.3.md) · [v0.1.2 release notes](docs/releases/v0.1.2.md) · [v0.1.1 release notes](docs/releases/v0.1.1.md) · [v0.1.0 release notes](docs/releases/v0.1.0.md) · [v0.0.9 release notes](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [Benchmark](docs/BENCHMARK.md)

NextStop helps you get off at the right stop. Pick a Busan/Yangsan subway station or bus stop, start a countdown,
and NextStop **pauses the video you are watching, vibrates and pops an alert** when you arrive. On a tablet without
GPS (OPPO Pad Mini OPD2515) an **iPhone Shortcuts location automation** can call NextStop's local webhook instead.

Current version: **v0.1.13** (`versionCode 23`).

> **v0.1.13 — parser security, private-key masking, UI polish: `AppUpdater` rejects raw JSON control characters · `DiagnosticLog` masks PEM private-key blocks (`PRIVATE_KEY_BLOCK`) · `UpdateProgress.percent` overflow fixed · `UpdateProvider` invisible column names dropped (`isBlankColumn`) · tablet vertical buttons become compact pills (`UiScale.verticalButtonWidthSpec`) · open popup text re-fitted live on font-scale/density change (`refitActiveDialogText`) · countdown clock capped at 1.2× · `GlassDock` null-safe accessibility**
> - **Parser & security**: `AppUpdater` `JsonParser.string()` now rejects unescaped raw control characters (U+0000..U+001F) per RFC 8259 (`control char in string`). `DiagnosticLog.redactSensitive` masks PEM private-key blocks first (RSA · EC · OPENSSH · ENCRYPTED · PGP, truncated blocks to the end of the value) to `[redacted]`, and the 80-unit cut in `text()` no longer splits an emoji surrogate pair. `UpdateProgress.percent` no longer overflows `done * 100` to 0% for huge byte counts, and `sanitizeProjection` drops column names made only of NBSP, full-width space, BOM or zero-width characters (`isBlankColumn`). `summarizeBody` drops lone surrogates and strips only `**` and backticks, keeping `_` and `-` in station/route names.
> - **UI polish**: vertical card/dialog buttons on tablets use `UiScale.verticalButtonWidthSpec` (compact `WRAP_CONTENT` pill) while phones keep full-width buttons. When the system font scale or density changes while a dialog is open, `onConfigurationChanged` calls `refitActiveDialogText()` to re-apply the 1.25× cap and re-measure the window; the countdown clock is capped at 1.2× (32→38.4sp). `GlassDock`'s `AccessibilityManager` lookup is null-safe.
> - **Verified**: `sh tests/run-tests.sh` (**3616 checks**), `zipalign -c 4`, `apksigner verify` (v3-only, same key), `aapt dump badging` (versionCode 23, 8 permissions). APK `NextStop-0.1.13.apk` (584,859 bytes · SHA-256 `b1be568e…32e94f0`).

> **v0.1.12 — full sizing & typography audit (`UiScale`) · popup title 17sp · body 14sp · buttons 14sp/40dp · 20dp dialog padding · buttons 50→40dp, pills 44→36dp, chips 44→36dp · font-scale cap 1.25×/1.2× · wide action row capped at 420dp (`CappedRow`)**
> - **Reported**: "buttons are too big and the update popup text is so large it can't be read" → checked and fixed across a 360×640dp phone, 960×540dp and 800×480dp landscape tablets × font scale 1.0–2.0× × density 1.0–3.0 budget matrix.
> - **Size model `UiScale` (pure Java)**: page 22/18/16/14/12/11sp · dialog title **17** · body **14** · buttons **14** · error 13sp · buttons **40dp** · compact pills **36dp** · chips **36dp** · fields 44dp · min width 48dp · gap 8dp · dialog padding **20dp** (inner width 272→288dp) · wide action row at most **420dp** (`CappedRow`, no more card-wide stretched buttons on tablets). The system font scale is honoured only up to 1.25× in dialogs and 1.2× on buttons (`Views.cappedText` · `sizeDialogText`, `COMPLEX_UNIT_PX`).
> - **Update popup**: the release-note summary is cut to `UiScale.popupSummaryLimit` (width · height · font scale) — about 320 chars on a phone, 192 at 1.25×, capped at 480 on a tablet (the fixed 700-char limit is gone) — and the progress line is capped at 1.2×. 360×640dp@1.0: 177dp fixed chrome, 367dp scroll; 960×540dp@1.0: 129dp chrome, 330dp scroll; 800×480dp@1.0: 279dp scroll.
> - **Audit fixes**: the 6-group settings headers now use 14sp titles that wrap to two lines at 360dp (no more "화면 · 테마 · 글래스 · 아…" ellipsis), 11sp subtitles and a 52dp row; `AppUpdater.summarizeBody` skips table dividers (`|---|---|`) and rules (`---`) and folds `| a | b |` into `a · b`; `UpdateProgress.format` clamps the received size to the total.
> - **Verified**: `sh tests/run-tests.sh` (**3550 checks**), `zipalign -c 4`, `apksigner verify` (v3-only, same key), `aapt dump badging` (versionCode 22, 8 permissions). APK `NextStop-0.1.12.apk` (584,859 bytes · SHA-256 `bc669027…ab7d2b6`).

> **v0.1.11 — collapsible 6-group settings (`SettingsGroups`) · dock auto-hide & animation speed (`DockMotion`) · token masking (`SecretMask`) · diagnostic log (`DiagnosticLog`) · update progress + `.part` verification (`UpdateProgress`·`downloadVerified`) · strict backup validation (`validateForApply`)**
> - **Settings redesign**: the settings tab is now six collapsed groups (Shortcuts trigger, alert actions, GPS, display/glass/icons, bottom dock, update/app info) that open one at a time, each with a live right-aligned summary (`실행 중 · 8765`, `소리 + 진동 · 1정거장 전`, `다크 · 카드 40%`, `자동 숨김 켬 · 1.0×`, `v0.1.11 · 최신`). The open group survives rotation and theme changes, and every original setting card still renders inside its group.
> - **Tailored convenience & security**: dock auto-hide ON/OFF and animation speed 0.5×–2.0× (`DockMotion`, including the tab indicator), webhook token and trigger URLs masked by default with Show/Hide and full-value copy (`SecretMask`), confirmation before regenerating the token, a redacted diagnostic log export (`DiagnosticLog` — tokens, URLs, headers, paths masked), update download progress (`XX% · X.X / Y.Y MB` or an indeterminate bar when the size is unknown) with `.part` size + SHA-256 + APK integrity verification before atomic replacement and a retry button (`UpdateProgress`·`AppUpdater.downloadVerified`), strict backup schema/type/range checks naming the failing field (`routes[0].boardingStop`) with zero partial apply (`BackupCodec.validateForApply`).
> - **Audit fixes**: visible theme lock during updates, N-minute pre-alert selected state, media-pause toggle re-render, no needless server restart when saving the same port, quick-start scope fallback (`QuickFilter.reconcileScope`), and a confirmation before deleting a saved bus route.
> - **Verified**: `sh tests/run-tests.sh` (**3403 checks**), `zipalign -c 4`, `apksigner verify` (v3-only, existing key), `aapt dump badging` (versionCode 21, 8 permissions). APK `NextStop-0.1.11.apk` (580,763 bytes · SHA-256 `560e76cc…fcdeea`).

> **v0.1.10 — Tablet landscape update popup text fix: the dialog scroll height is computed directly (`CappedScrollView`·`DialogFit.scrollMaxHeightPx`) · always-opaque dialog text (`dialogTextColor`)**
> - **Fixed — the update popup body text disappeared in landscape on tablets**: the v0.1.9 `DialogBox.onMeasure` gave the scroll body `height=0, weight=1` and mutated `lp.weight`/`lp.height` back and forth during measure, so in a short landscape window the scroll area collapsed to 0 px. The scroll body is now a `CappedScrollView` (weight 0 · `WRAP_CONTENT`, LayoutParams never touched during measure); `DialogBox` first measures the fixed chrome (padding + title + error line + button row) at natural height and gives the scroll body the budget (`DialogFit.measureCapPx` of 85 % usable height or the window height) minus that chrome via `DialogFit.scrollMaxHeightPx` (a 72 dp floor when no room is left — never 0 px).
> - **Opaque dialog text · rotation re-measure**: `trackDialogText` colours text through `dialogTextColor` (`ink | 0xFF000000`), AA ≥ 4.5:1 on the light (#FFFFFF/#EEF2F7) and dark (#101010/#1E2024) dialog surfaces. After rotation `resizeActiveDialog` sets the new width and calls `requestLayout()` on the decor view so the scroll cap is recomputed for the new width and budget.
> - **Verified**: `sh tests/run-tests.sh` (**3228 checks**), `zipalign -c 4`, `apksigner verify` (v3-only, existing key), `aapt dump badging` (versionCode 20, 8 permissions). APK `NextStop-0.1.10.apk` (564,379 bytes · SHA-256 `88dcc073…848e1e`).
> - **Previous (v0.1.9, versionCode 19)**: keyboard (IME) insets · 85 % dialog height cap (`DialogFit`·`DialogBox`) · `parsePreMinutes` · `NOTI_PRE_ID` · Shortcuts guide labels.
> **v0.1.9 — Real-use screen & error audit: keyboard (IME) insets (`DialogFit.frameBottomPadding`) · 85% dialog height cap (`DialogFit`·`DialogBox`) · N-minute range validation (`parsePreMinutes`) · stale pre-alert cleanup (`NOTI_PRE_ID`) · Shortcuts guide labels**
> - **Usability — the keyboard no longer covers inputs**: on Android 11+ edge-to-edge the frame is padded by the `WindowInsets.Type.ime()` inset and the floating bottom dock hides while the keyboard is up; `adjustResize` added to `MainActivity`.
> - **All four dialogs: 85% height cap + scroll body + fixed bottom buttons (`DialogFit`, `MainActivity.DialogBox`)**: alias, JSON backup restore and info dialogs keep their buttons on screen with long content or short heights, and the route dialog's `heightPixels * 0.86` is gone. `SOFT_INPUT_ADJUST_RESIZE | SOFT_INPUT_STATE_HIDDEN`, and the open dialog's width is recomputed on rotation (`resizeActiveDialog`).
> - **Bugs reproduced and fixed**: N-minute save silently clamped 0→1 / 31+→30 and re-saved blanks → rejected with `AlightSettings.parsePreMinutes` (ASCII 1–30); blank estimated minutes on edit reset to 20 → keeps the saved estimate; editing a route reset `alertBefore` to 0 → preserved; the pre-alert notification stayed after the alight alert → cleared (`NOTI_PRE_ID`, `clearNotifications`); the Shortcuts 5-step guide uses the real Korean iOS labels (`자동화`·`도착`·`URL의 내용 가져오기`·`실행 전에 묻기`→`묻지 않음`); [별칭 지우기] hidden when there is no alias; the update button shows the current busy step.
> - **Verified**: `sh tests/run-tests.sh` (JVM + live sockets + local HTTP stubs, **3154 checks**), `zipalign -c 4`, `apksigner verify` (v3-only, existing key), `aapt dump badging` (versionCode 19, 8 permissions). Six README languages (Korean first). APK `NextStop-0.1.9.apk` (564,379 bytes · SHA-256 `91e982ae…749e3`).
> - **Previous (v0.1.8, versionCode 18)**: SHA-256 content-fingerprint backup change detection (`backupSignature`) · HTML5 numeric character reference decoding (`decodeNumericRefs`) · dialog region chip TalkBack state (`styleDialogChip`) · 17–18-digit input messages.
> **v0.1.8 — SHA-256 content-fingerprint backup change detection (`backupSignature`) · HTML5 numeric character reference decoding (`decodeNumericRefs`) · dialog region chip TalkBack state (`styleDialogChip`) · 17–18 digit input guidance**
> - **Practical improvement — SHA-256 content fingerprint for the last JSON backup (`BackupCodec.backupSignature`, `BackupStamp`)**: the last-backup stamp now stores a 64-hex SHA-256 fingerprint of the exported content, so even when the route/favorite/recent/alias counts stay the same, editing a note, stop, pin state or alias turns the card line into `이후 변경됨 — 다시 백업하세요`. Legacy 5-field stamps without a fingerprint keep the count rule.
> - **Deep-audit fixes (reproduced + regression tests)**: `AppUpdater.parseReleaseMetaTag` now decodes HTML5 numeric character references in attribute values (`decodeNumericRefs`) so `href="/releases&#47;tag&#47;v0.1.8"` and `rel="canon&#105;cal"` resolve like HTML5 (`&#0;`, surrogates and `> 0x10FFFF` → `U+FFFD`; C1 0x80–0x9F → windows-1252; single pass). `MainActivity.styleDialogChip` now updates the region chip's TalkBack selected state (`setSelected` + `contentDescription`) when the choice changes. `BackupFiles.suggestedName` clamps 17–18 digit epochs to `MAX_AT_MS`, and the 예상 소요 시간 / N분 전 fields report invalid 17–18 digit input instead of silently dropping it.
> - **Verified**: `sh tests/run-tests.sh` (JVM + live sockets + local HTTP stubs, **3071 checks**), `zipalign -c 4`, `apksigner verify` (v3-only, existing key), `aapt dump badging` (versionCode 18, 8 permissions). Six README languages (Korean first).
> - **Previous (v0.1.7, versionCode 17)**: alert status badge (`badgeWarning`) · choice chip accessibility (`a11y_chip_selected`) · HTML5 tag open state (`isAsciiAlpha`) · ASCII-only case folding (`asciiEqualsIgnoreCase`). **Previous (v0.1.6, versionCode 16)**: HTML5 multi-token `rel` (`relHasCanonical`) · alert test preview (`previewLine`/`testOutcome`) · re-render on return (`needsResumeRender`). **Previous (v0.1.5, versionCode 15)**: `attrStep` · U+2028/U+2029 · `Lang.format` · `BackupStamp`.
> **v0.1.7 — arrival alert status badge (`badgeWarning`) · choice chip accessibility (`a11y_chip_selected`) · HTML5 tag open state (`isAsciiAlpha`) · full HTML5 tag name · ASCII-only case folding (`asciiEqualsIgnoreCase`)**
> - **Practical improvement — alert status badge + choice chip accessibility (`AlertMode.badgeWarning`, `MainActivity.alertModeBadge`, `Lang` `a11y_chip_selected`)**: the `ALERT ACTIONS` and `TEST` card headers now show the current alert mode as a badge (`소리 + 진동` / `진동만` / `진동만 · 권한 없음` / `무음`), switching to the warning colour when silent or missing notification permission. `choiceChip` (quick-start scope, line, bus filter and picker chips) now announces its selected state to TalkBack as `전체 (선택됨)`.
> - **Deep-audit fixes (reproduced + regression tests)**: `AppUpdater.readHtmlTag` follows the HTML5 tag open state so a stray `<` (`<3 <link rel="canonical" …>`, `<<`, `< b`) can no longer swallow the canonical link (`isAsciiAlpha`), and `parseReleaseMetaTag` matches the full HTML5 tag name up to whitespace, `/` or `>` (`<link`/`<meta`). Tag, attribute, `rel` and meta `property`/`name` comparisons use the ASCII-only `asciiEqualsIgnoreCase`, so the Kelvin sign (U+212A) and Turkish ı/İ no longer fold into `href`, `property` or `canonical`. 18 attribute-value `<!--` / `<![CDATA[` / `<?` cases, 9 tag-open cases and 13 tag-name/folding cases are regression-tested; `TriggerServer` U+2028/U+2029/C1/full-width digits, `BackupStamp`, `BackupFiles` NOFOLLOW and the hard-linked `.part` guard were re-checked.
> - **Verified**: `sh tests/run-tests.sh` (JVM + live sockets + local HTTP stubs, **3071 checks**), `zipalign -c 4`, `apksigner verify` (v3-only, existing key), `aapt dump badging` (versionCode 17, 8 permissions). Six README languages (Korean first).
> - **Previous (v0.1.6, versionCode 16)**: HTML5 multi-token `rel` (`relHasCanonical`) · code-point tag budget · C1 controls · alert test preview (`previewLine`/`testOutcome`) · re-render on return (`needsResumeRender`) · TOCTOU hardening · `MAX_AT_MS` four-digit year bound. **Previous (v0.1.5, versionCode 15)**: HTML5 attribute state machine (`attrStep`) · U+2028/U+2029 · `Lang.format` · `BackupStamp`. **Previous (v0.1.4, versionCode 14)**: shortcut URL copy success highlight (`CopyNote`) · 150 ms total drain deadline (`DRAIN_DEADLINE_MS`) · zero-read stream guard (`HTML_ZERO_READ_LIMIT`). **Previous (v0.1.3, versionCode 13)**: `SafePrefs` · APK symlink guards · `REQUEST_DEADLINE_MS` 5 s deadline · `CountdownNote`. **Previous (v0.1.2, versionCode 12)**: `AlertMode` · Host/Origin 403 · HTML5 `--!>` comments. **Previous (v0.1.1)**: Shortcut setup check (`ShortcutCheck`) · short-trip pre-alert no longer fires right after boarding.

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
sh tests/run-tests.sh      # desktop JVM unit tests (3228 checks)
```

Sign (APK Signature Scheme v3 only, minSdk 28):

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

The release keystore lives outside the repository at `/workspace/nextstop-keystore/` (never commit `*.jks` or
`keystore.env`). Certificate SHA-256: `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`.

## Project layout

```
AndroidManifest.xml        package dev.warage.nextstop · 5 <activity-alias> launcher icons
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3-tab Liquid Glass UI (quick start search · reverse · arrival clock · bus search · alert sound · shortcut URL helper · SAF backup files v0.0.9 · app info summary badge · live dialog palette refresh v0.1.0) · shortcut URL copy highlight v0.1.4 · v0.1.7 alertModeBadge header badge + choiceChip a11y
  QuickFilter.java         quick search & scope filter for recent/pinned rides (nickname·station·line) and saved routes (number·stops·note) — pure Java (v0.0.8)
  NextStopService.java     foreground service: TriggerServer + RideCountdown + GPS status (monotonic elapsedRealtime)
  AlightRunner.java        pause media + vibrate (chosen pattern) + notification + in-app event (sound/quiet channels)
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + transient audio-focus fallback + isMusicActive
  MetroData.java           Busan/Yangsan subway lines, stations, per-line speed, transfer notes (generated)
  BusData.java             curated Busan/Yangsan/intercity bus routes + search (v0.0.3)
  BusRoute/RouteCodec/RouteStore.java  model (reversed copy), percent-encoded codec, corruption-safe CRUD
  RideBook.java            recent rides · ★ pinned · commute presets · route nicknames · backup import (v0.0.2, hardened v0.0.3–v0.0.6)
  BackupCodec.java         JSON backup/restore codec (saved routes · rides · nicknames, schema 1, merge/overwrite, top-level members only · depth 64 v0.0.9, strict \uXXXX · idempotent export v0.1.0) — pure Java (v0.0.6) · v0.1.5 U+2028/U+2029 cleanup · strict ASCII string numbers
  BackupFiles.java         SAF backup file export/import helper (suggested name · 4MB cap · strict UTF-8) — pure Java (v0.0.9) · v0.1.2 symlink/0-byte-stream guard · v0.1.4 NOFOLLOW_LINKS open
  AppSummary.java          app info/diagnostics one-line badge and backup export summary text — pure Java (v0.1.0)
  ShortcutCheck.java       shortcut webhook setup check (server · token · LAN address · notification permission 4/4 badge, callout and fix hints) — pure Java (v0.1.1)
  AlertMode.java           one-line arrival alert status (sound + vibration / vibration only / sound off / silent / no permission) — pure Java (v0.1.2) · v0.1.7 badgeWarning header badge
  CountdownNote.java       one-line trip adjustment (`시간 보정 +2분(늦춤) · 원래 예상 → 지금`) and progress with the adjusted total — pure Java (v0.1.3)
  CopyNote.java            shortcut URL copy success highlight (`✓ URL 복사됨 · host · label · pre-alert`, `✓ 복사됨` button, check-card callout) — pure Java (v0.1.4)
  BackupStamp.java         last JSON backup time + counts line (backup card caption, same/changed suffix) and stored encoding — pure Java (v0.1.5)
  SafePrefs.java           type-safe SharedPreferences reads over a getAll() snapshot — pure Java (v0.1.3)
  VibrationChoice.java     arrival vibration patterns (standard · strong · long · short) — pure Java (v0.0.4)
  ClockText.java           estimated arrival HH:MM (v0.0.2)
  RideCountdown.java       countdown state machine (pre-alert / alight / pause / cancel; no events while paused)
  TriggerServer/UrlBuilder.java  local HTTP webhook + URL escaping (16-conn cap 503, MessageDigest.isEqual) · v0.1.2 Host/Origin 403 · TE 400 · `Connection: close` drain · v0.1.3 `REQUEST_DEADLINE_MS` 5s deadline · async 503 reject · v0.1.4 DRAIN_DEADLINE_MS total drain · 503 reject tracking · ASCII hex · v0.1.5 U+2028/U+2029 label cleanup
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  pure-Java core (unit tested)
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  shared Liquid Glass frame
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  in-app updater (GitHub Releases + SHA-256; canonical/og:url tag priority, strict sha256sum parser, corrupt/stale APK cleanup v0.0.8, rejects tags cut by the budget v0.0.9, strict 4-hex \uXXXX · NextStop- prefix cleanup v0.1.0) · v0.1.2 HTML5 6-state comments `--!>` · CDATA `]]>` · DOCTYPE quotes · v0.1.3 symlink guards (isIntactApk · cleanupStaleApks · storeVerifiedApk · UpdateProvider) · v0.1.4 HTML_ZERO_READ_LIMIT zero-read stop · closed-quote prevSig · v0.1.5 attrStep HTML5 attribute state machine · linked updates dir refused · v0.1.7 HTML5 tag open/end tag open (isAsciiAlpha) · full tag name · asciiEqualsIgnoreCase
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

Not verified on a physical device at v0.1.10: the **real rendering of the update popup in tablet landscape** (the `CappedScrollView` scroll height and scrolling), the feel of re-measuring on rotation via `requestLayout`, and the `dialogTextColor` opaque text rendering. Not verified on a physical device at v0.1.9: **keyboard (IME) inset padding, dock hiding and `adjustResize` feel**, the 85% dialog height cap, rotation width recomputation and `SOFT_INPUT_ADJUST_RESIZE`/`STATE_HIDDEN` rendering, and pre-alert notification cleanup after the alight alert. Not verified on a physical device at v0.1.8: **fingerprint-based backup change detection** (`BackupStamp`·`backupSignature` card line in the app), **HTML5 numeric character reference decoding** against real GitHub release HTML, TalkBack reading the region chip after switching in the dialog, and the 17–18 digit input error messages. Not verified on a physical device at v0.1.7: the **card header alert badge** (`AlertMode.badgeWarning`·`alertModeBadge` rendering and warning colour), **TalkBack reading of choice chips** (`a11y_chip_selected`), and the tag-open / tag-name boundaries on real GitHub release HTML. Not verified on a physical device at v0.1.6: the **alert test preview** (`AlertMode.previewLine`·`testOutcome` rendering), re-render on return from another app (`needsResumeRender`) and instant refresh on alert toggles, Android `UpdateProvider.openFile` `O_NOFOLLOW`·`S_ISREG` path (source-contract tests only), multi-token `rel` in real GitHub release HTML. Not verified on a physical device at v0.1.5: the **last JSON backup line** (`BackupStamp` — real caption rendering and clipboard success/failure), symlinked `cache/updates` refusal on a real Android device, real GitHub release HTML attribute boundaries (`attrStep`). Not verified on a physical device at v0.1.4: the real rendering and clipboard write of the **shortcut URL copy highlight** (`CopyNote` — `✓ 복사됨` button, status line, check-card callout), the 150 ms server drain freeing slots under a live Wi-Fi drip client and 503 reject socket tracking, Android's `LinkOption.NOFOLLOW_LINKS` open for SAF files, and the quote edge of a real GitHub release HTML. Earlier-version limits: the real rendering of the **one-line trip adjustment** (`CountdownNote`) and its progress bar (wording and calculation are JVM and source-contract tests only), **symlink refusal** on a real device/filesystem (`isIntactApk`, `cleanupStaleApks`, `storeVerifiedApk`, `UpdateProvider` — local JVM filesystem tests only; the Android `UpdateProvider` is checked by source contract only), the feel of **slowloris and over-capacity 503 rejection** on a real Wi-Fi network (local socket tests only), installing/running on an OPPO Pad Mini (OPD2515) or other device and the real layout of the countdown card (360dp budget and wording are JVM tests only), Host/Origin 403 rejection from a real iPhone Shortcut or a foreign web page, the SAF document picker, real GitHub release HTML, media pause / quiet alert channel / vibration patterns in real video apps, and the live public-data-portal arrival API (only the key storage hook is provided).

## License

GPL-3.0-only. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.
