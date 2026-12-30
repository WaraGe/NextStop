<div align="center">

# NextStop

[한국어](README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

Get a reminder before your stop in Busan or Yangsan. NextStop pauses the video, vibrates and displays an alert.

[Latest APK](https://github.com/WaraGe/NextStop/releases/latest) · [Changelog](CHANGELOG.md) · [v0.1.37 release notes](docs/releases/v0.1.37.md) · [v0.1.36 release notes](docs/releases/v0.1.36.md) · [v0.1.35 release notes](docs/releases/v0.1.35.md) · [v0.1.34 release notes](docs/releases/v0.1.34.md) · [v0.1.33 release notes](docs/releases/v0.1.33.md) · [v0.1.32 release notes](docs/releases/v0.1.32.md) · [v0.1.31 release notes](docs/releases/v0.1.31.md) · [v0.1.30 release notes](docs/releases/v0.1.30.md) · [v0.1.29 release notes](docs/releases/v0.1.29.md) · [v0.1.28 release notes](docs/releases/v0.1.28.md) · [v0.1.27 release notes](docs/releases/v0.1.27.md) · [v0.1.26 release notes](docs/releases/v0.1.26.md) · [v0.1.25 release notes](docs/releases/v0.1.25.md) · [v0.1.24 release notes](docs/releases/v0.1.24.md) · [v0.1.23 release notes](docs/releases/v0.1.23.md) · [v0.1.22 release notes](docs/releases/v0.1.22.md) · [v0.1.21 release notes](docs/releases/v0.1.21.md)

**v0.1.37** shows the **average-speed time left** while downloading (`44% · 621.00 KB / 1.41 MB · about 3 s left` — omitted under 1 s, when complete, chunked, over 1 hour or retrying; `UpdateProgress.etaSeconds`, `etaText`), and **[Delete file]** now asks again with a confirmation (`DownloadHistory.deleteConfirmBody` — file name, decimal size, first 12 hex of SHA-256, warning). The success detail gains the **pending APK signing key line** (`signerLine` — `1388fdf8…b38219 · match`), and the waiting APK is re-checked against its SHA-256 through `ShaMatchCache` (NOFOLLOW) and deleted on mismatch. The download history gains an **outcome counts line** (`OK 1 · canceled 1 · failed 1 · Checksum file damaged ×1`, `countsLine`); when both the check and download histories hold 3+ records they collapse behind **[Show records]** / **[Hide records]** (diagnostics buttons stay outside), and the **[Records summary]** dialog (`[Copy]`, `[Share]`) gathers success rate, average ms and newest failures. Diagnostics add a `download counts:` line and the share header carries the download stats; the deep audit fixed the missing pending APK SHA-256 re-check, unguarded routes/rides prefs, and unguarded `edit()` in NextStopService/ThemePreference.

**v0.1.36** separates checksum failures into **API digest mismatch**, **checksum mismatch** and **Checksum file damaged** (`parseSha256Asset` causes `len65`/`name`/`two`/`empty`/`format`, `shaApiSummaryLine`, `shaAssetSummaryLine`), and a chunked download shows its decimal received size from the start (`0 B received · checking total size`) instead of a percent. The waiting update card gains the file summary (`DownloadHistory.pendingSummary`) and **[Delete file]** (`UpdateCenter.deletePendingApk` — refused while downloading, symlink NOFOLLOW safe), and while a pending APK remains a success record opens a `[Copy]` · `[Close]` · `[Delete file]` detail. `DownloadHistory.wholeElapsed` rejects exponent/decimal values such as `1e3` and `1.9`, empty-time lines are blocked, and the deep audit fixed symlink-following pending APK reads, the delete/start race, the TriggerServer HEAD 408 body, the handler thread start slot leak and NextStopService `getAll()` guards.

**v0.1.35** adds a **long-press copy on a failed download row**, **[Copy] in the failure detail dialog**, a one-line **download stats** summary (success rate · average elapsed ms) and a **SHA prefix summary for checksum and integrity failures** (`SHA expected 01234567… · actual fedcba98…`) — long-pressing a failed row copies the token-masked detail body (`Views.tapCaption` long-press, `detailRowA11y`, honest toasts in `copyDownloadDetail`), and a retryable failure offers [Copy], [Close] and [Download again] in a stacked column (`showGlassDialog` 9-arg). `DownloadHistory.statsLine` (`Last 3 downloads: 1 succeeded (33%) · avg 965 ms`) sits under the history title, the diagnostics report gains a `download stats:` line, and checksum/integrity failures show only the first 8 hex digits of the expected/actual SHA while storing 16 hex digits (`cleanSha`, `shaPrefix`, `shaSummaryLine`, `AppUpdater` `shaOut`, `UpdateCenter`). The deep audit fixed a rejected HEAD response that carried a body and the 28-client timeout flake by raising the listen backlog from 8 to 128 in `TriggerServer`.

**v0.1.34** adds a **failed-download detail dialog and [Download again]** to the download history and turns the progress row into a **TalkBack polite live region** — tapping a failed download row (48 dp `Views.tapCaption`) opens the token-masked full reason (up to 200 chars), time, elapsed ms, category and next step (`DownloadHistory.isFailure`, `detailTitle`, `detailMessage`, `detailA11y`, `nextAction`), and when the failure can be retried and a newer release is still known, **[Download again]/[Close]** re-checks and downloads the same release (`retryable`, `startRedownload` → `checkThenDownload`). The progress row rewrites its description only when the **announcement bucket** (`UpdateProgress.announceBucket` — every 10% with a known total, every decimal 1 MB without one) or the phase (`announceKey`) changes, so TalkBack no longer reads every 64 KB step. Cross-patch: download elapsed ms now comes from the monotonic clock (`UpdateProgress.elapsedMs`), the late-cancel decision, worker cleanup and `DOWNLOAD.complete()` share one `DL_LOCK` section, and download-history read-modify-write is guarded by `DOWNLOAD_HISTORY_LOCK`.

**v0.1.33** adds a **download history (last 3)** to the update card, makes each accordion **whole header row** tappable, and moves the progress bar to **decimal** KB/MB — `DownloadHistory` keeps structured download outcomes (success, cancel, failure, out of space, SHA) with attempts, elapsed ms and failure category, with all/success/failure filter chips (`전체 3` count badges), a `[받기 이력 비우기]` confirm dialog and a `download history` block in the diagnostics report (the filter is saved in `download_filter` and never overwritten on an empty-history render). The `Views.disclosure` and settings-group chevrons take no click or focus and fill the row height, so the arrow, the space below it and the title all toggle (one TalkBack node), while `UpdateProgress.barState`, a solid `Views.SliderTrack` bar, decimal `size`/`format` and an immutable `DownloadProgress` snapshot drive progress. Cross-patches fix `maskTokens` double-masking `Authorization: Bearer ghp_…` into `Bearer ******` (now `Bearer ***`) and leaked short header values, plus the first-render cancel button order and a cancel tapped after verification (`isDelivering` → `shouldOpenInstallAfterResult`). NextStop has no `?` help toggle, so none was replaced.

**v0.1.32** lets you **collapse and expand the check history** on the update card and tap a failed row for **failure details** — with three or more records only the newest stays visible behind **[Show all]** (`UpdateHistory.collapsible`, `visibleRecords`, `toggleLabel`), and the open state lives in `AccordionPrefs`-whitelisted `ui` prefs **`open.update_history`** so it survives a restart. Tapping a failed row opens the existing shared dialog with the token-masked **original reason (up to 400 chars, `MAX_DETAIL_CHARS` · `Record.detail` · `sanitizeDetail`)**, elapsed ms, category and next action, plus a **[Copy]** button. **[Share diagnostics]** now carries the subject **`NextStop v0.1.32 진단`** (`EXTRA_SUBJECT`) and a header (`NextStop v0.1.32 업데이트 진단 · 필터 선택: … · 최근 성공률`, `diagShareBody`), and when no share app opens it copies instead and says `공유 앱이 없어 복사했습니다`. `AppUpdater.storeVerifiedApk` refuses a symlinked cache directory before `mkdirs`, deletes `.part` only when it is a regular file (`deletePart`), and shares `cleanupAfterVerified` so unrelated `*.part` files stay. The audit fixed unguarded `getAll()` on damaged prefs (`intSetting`, `stringSetting`, `AlightRunner.prefText`, `Views.disclosure`, `LiquidGlassDrawable`, `GlassDock`), a fail-open `isSymlink`, and a verified download reported as failed when the pending prefs write threw.

**v0.1.31** adds **retry progress and cancel** to the in-app download — while retrying, the progress row shows `Try 1/2` (다시 시도 1/2) and a **[Cancel download]** button appears in the card (`UpdateCenter.cancelDownload` interrupts the worker: a retry pause stops at once, a streaming body stops at the next chunk, only the `.part` is removed and the pending APK stays intact). The check history now keeps **five records** (`MAX_RECORDS = 5`), failure reasons are scrubbed by **`maskTokens`** (idempotent — GitHub tokens, Authorization/X-Api-Key headers, Bearer tokens, URL credentials and secret query parameters), a timeout reason carries its check budget as **`시간 초과 (16초 예산)`**, and the whole download is bounded by a **3-minute budget** (`DOWNLOAD_TOTAL_MS = 180000`) with nanosecond-exact `UpdateCheck.expired`. `startCheck` stops a quiet automatic check from taking over a manual callback, and a rejected `execute()`/`MAIN.post` resets the `SingleFlight` slot.

**v0.1.30** adds a **download retry (up to 3 tries, 800/1,600 ms)** and `.part` cleanup to the in-app updater — `AppUpdater.downloadWithRetries` waits 800 ms then 1,600 ms after a failed try and starts a fresh `.part`, refuses a declared `Content-Length` over 64 MB before reading, and retries a body cut short as `short read` (ENOSPC stops at once with its own notice). Check history now stores the **elapsed time (`elapsedMs`)** and shows it on the card line (`성공 · 12-29 17:40 · 1,200 ms`) and in the diagnostics report; the `.sha256` asset is read by a **strict line parser** (`parseSha256File` — rejects two different digests, a hash inside a file name and 65-hex) and `reconcileSha` refuses a mismatch. Fixed the `UpdateCheck` clock-subtraction overflow, the `openFollowingRedirects` socket leak and a `.part` left behind after an `Error`.

**v0.1.29** adds **count badges** to the update-history filter chips and a one-line success rate — the chips read `전체 3` · `성공 2` · `실패 1` (`UpdateHistory.count` · `chipLabel`) and a caption below the records shows `최근 3건 중 성공 2건 (67%)` (`summaryLine`). The update check now runs inside a new pure-Java `UpdateCheck` **16 s total budget** (`TOTAL_MS = 16000` — 5 s first attempt + 1 s pause + 10 s fallback) that shrinks each hop's timeout to the time left (`hopTimeout`), guards rapid double taps (`if (updateBusy || updateChecking) return;`) and queues callbacks at **at most 4** (`MAX_QUEUED_CALLBACKS`). Cross-patches: `UpdateHistory.httpStatus` reads only standalone HTTP codes (rejects `myhttp 500`), HTTP is classified before offline/timeout, and `isHostOnlyOffline` treats only GitHub-host-only DNS failures as offline. Damaged-prefs write guards (`available` · `pendingApk`), a missing [Next action] after a stale record, and the `hopTimeout` ceil overflow are fixed too.

**v0.1.28** adds **All/Success/Failure filter chips** to the update card's check history and a **[Share diagnostics]** button — the chips hide when there are no records, the chosen filter survives recreation, and clearing the history resets it to All (`UpdateHistory.FILTER_ALL` · `FILTER_SUCCESS` · `FILTER_FAILURE` · `filterLabel` · `filter` · `emptyFilterText`). [Share diagnostics] sends the masked diagnostic report via `ACTION_SEND` text/plain (no new permission) and falls back to the clipboard when no share target opens. `AppUpdater` accepts only `sha256:` or a bare 64-hex digest via `parseDigestSha256` (rejecting `sha512:`/`md5:`), keeps the JSON nesting cap `MAX_DEPTH = 64`, and `UpdateCenter.startCheck` guards every prefs write on the failure and success paths against `RuntimeException`.

**v0.1.27** links the update card's check history to the **diagnostic log** and suggests a **next action per failure** — the last three checks now appear in the `DiagnosticLog` report (`update history`) and can be copied right from the card with [Copy diagnostics] (separate success/failure toasts). When the latest check failed, a [Next action] callout shows one line matched to the reason (`UpdateHistory.nextAction` — offline → check your internet connection · HTTP 403 → retry in 15 minutes or [Open release page] · timeout → check the connection and retry). `AppUpdater` limits `api.github.com` download paths to this repository's `releases` endpoints (`isAllowedReleasesApiPath`), binds asset selection to the release's own exact `NextStop-<ver>.apk` · `.apk.sha256` (`pickApkAsset` · `pickShaAsset`), and fixes raw error cleaning (`cleanUpdateError`), the stale "up to date" text after a failed check, and `fallbackRelease` tag parity with the download rule.

**v0.1.26** adds a **3-line update check history** to the update card — the last three check results with time, and failures classified as **offline · timeout · HTTP 403 · response format error** (`UpdateHistory`). Clear it with [Clear history] (confirmation dialog), and stale expansion states (`update_notes_open` · `update_sha_open`) are cleaned up when the newer version or pending APK changes. `AppUpdater` binds GitHub release download paths to exactly `<tag>/<asset>` (`v<ver>/NextStop-<ver>.apk` · `.apk.sha256`, `releaseDownloadPath`), and adds an empty-clipboard guard, clearing of the stale error notice after a successful retry, and `last_ok=false` recording on unchecked check exceptions. The deep audit moves transfer-link edits to the first-segment key (`moveFirst` · `dropThirdFirst`), normalizes a restored wait whose start time is in the future, blocks boarding a wait older than 6 hours, resumes the service notification after restore (`resumeTransferWait`), and fixes the 3rd-segment wait TalkBack wording.

**v0.1.25** adds **transfer-link editing**: name a link with its first segment's alias ([✎ Name]), reorder with [Up]/[Down], and trim a 3-segment link to 2 segments with [Drop 3rd] (`TransferLink.move`, `withoutThird`, `dropThird`, reusing `Link.valid` and `put`). The update card puts [Open release page] on its own row and [Copy address] · [Share] on the second row so nothing clips at 600 dp or 360 dp, and the pending APK SHA-256 shows a short form with a [Show full SHA-256] toggle (`UpdateCenter.shaOpen`). `AppUpdater` accepts only this repository's `https://github.com/WaraGe/NextStop/releases/…` page (`isAllowedReleasePageUrl`), validates the asset `size` upper bound (0, negative and huge values refused, `isAllowedAssetSize`), strips `#` headings in linear time (`stripLeadingMarker`), guards the boundary-haptic clock against rollback, and caches the installed signer fingerprint per process.

**v0.1.24** manages transfer links in a **transfer link list** (up to 8) and chains each link to a **3-segment** route (two transfers) (`TransferLink`). The list card offers [Start] and [Remove]; a favourite ride can add a third segment with [＋ 3rd: …]. The transfer-wait notification now shows elapsed time (`· 4 min`, refreshed every 30 s). AppUpdater narrows download asset hosts to the exact `objects.githubusercontent.com` and `release-assets.githubusercontent.com` hosts with `DOWNLOAD_URL_MAX = 2048`, and the update card adds the signing-key fingerprint plus [More]/[Less] for long release notes.

**v0.1.23** refines the **transfer-wait** screen with **elapsed** wait time (`환승 대기 N분째`, refreshed every 30 s) and a next-segment summary (alias, direction, stops, minutes, pre-alert plan); `[Cancel transfer]` becomes a **cancel confirmation** that needs a second tap within 4 s (`TransferLink`). The waiting state is restored after a restart, the crystal glass tab bar blocks same-slot drag misfires, multi-touch and outside releases and throttles boundary haptics to 45 ms, and `AppUpdater` limits redirect, tag and download hops to this repository's paths.

**v0.1.22** carries the last ride's ±minute correction into [Ride again] (and the [Ride again] button on recent history rows), and links two ★favourites so that after the first segment the app waits in a **transfer-wait** state showing the next line, direction and destination — the second timer starts only when you tap **[Board]** (waiting time is excluded from measured averages; `TransferLink` · `RideRestart`). Numeric input drafts survive redraws and recreation (`NumericInput.Draft`), and the update card shows a release-note summary, APK size (MB) and pending APK metadata.

**v0.1.21** adds trip action buttons to every alert type (pre-alert, transfer and alight: [+5 min] · [Arrived] · [Pause/Resume], and [Acknowledge] · [Ride again] on the alight alert), a one-time follow-up vibration if an alert is not acknowledged (off by default · 10/20/30 s), and voice options for speed (0.8×/1.0×/1.3×), brief speech and per-alert-type toggles. Every numeric field now uses one numeric stepper: tap to pick a value in a wheel picker, step −/+ by 1, or type with the number keypad — out-of-range input is rejected at once with `잘못된 값입니다 (허용 범위: …)` (`Views.numberBox` · `NumericInput` · `AlertFollowUp`).

**v0.1.20** adds **notification action** buttons on the active-trip notification ([+5 min] · [Arrived] · [Pause/Resume]) and a one-tap voice **[preview]** plus **earphone/Bluetooth-only** speech in Settings (`VoiceRoute` · `VoiceAnnouncer`) — no new permissions, immutable PendingIntents to the existing service. The v0.1.19 crystal glass tab bar and hero screen stay unchanged.

## First steps

Select the subway line and stations or save a bus route. Check the estimated duration and alert time, then start the countdown. Save frequent trips as favorites. On tablets without GPS, an iPhone Shortcuts location automation can call the local webhook.

Share your ETA or compare past trips. Estimates exclude waiting and transfers. Check current fares and schedules with the operator.

Remaining stops are a time-based estimate, so they are shown as **`시간 기준 약 N정거장`** (`StopEstimate`). For bus routes with an unknown stop count, the app explains before departure that the pre-alert switches to minutes and lets you change it. When you adjust the time for a delay or stall, the **changed ETA** (`DelayNotice`) appears at the top of the card first.

Turn on **voice guidance** in Settings › Alert behavior to hear the pre-alert, transfer and alight alerts read aloud in Korean by the device's TTS engine (`VoiceGuide`) — no extra permission. It helps when you are watching or listening with earphones.

In **v0.1.19** the home screen leads with a 40sp **hero** number (remaining stops or minutes), a thin progress line and one core button; all further detail sits in a collapsed "details" accordion (`UiSpec`: 8 · 16 · 24dp spacing, concentric corners and the other 9 formulas). The floating bottom tab bar (`LiquidGlassTabBar`) is a crisp translucent **crystal glass** capsule with **0% frost blur**: both the outer capsule and the selected pill are translucent glass, and the thin specular rim plus top lens highlight stay on the tab-bar glass piece only (drag to select, 1.07× magnify, spring snap, haptics).

## Permissions (minimal)

`INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`,
`POST_NOTIFICATIONS`, `VIBRATE`, optional `ACCESS_FINE_LOCATION` (requested only when GPS is turned on),
`REQUEST_INSTALL_PACKAGES` (only for the in-app updater's system install screen).

No `ACCESS_BACKGROUND_LOCATION`, no `SYSTEM_ALERT_WINDOW`, no storage permission, no root, no Xposed/Zygisk.
Backup files use SAF (the system document picker) with no extra permission.

<details>
<summary>Build and tests</summary>

Requirements: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`). No Gradle.

<div align="left">

```bash
./build.sh                 # → nextstop-unsigned.apk (uses ANDROID_HOME or /workspace/.cache/toolchain/sdk)
sh tests/run-tests.sh      # desktop JVM unit tests (5444 checks)
```

</div>

Sign (APK Signature Scheme v3 only, minSdk 28):

<div align="left">

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

</div>

The release keystore lives outside the repository at `/workspace/nextstop-keystore/` (never commit `*.jks` or
`keystore.env`). Certificate SHA-256: `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`.

</details>

## License

GPL-3.0-only. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.

[Previous README](https://github.com/WaraGe/NextStop/blob/dc32e150036d0bc69c79eb25cd357769753162e9/README.en.md)

<details>
<summary>More links</summary>

[v0.1.37](docs/releases/v0.1.37.md) · [v0.1.36](docs/releases/v0.1.36.md) · [v0.1.35](docs/releases/v0.1.35.md) · [v0.1.34](docs/releases/v0.1.34.md) · [v0.1.33](docs/releases/v0.1.33.md) · [v0.1.32](docs/releases/v0.1.32.md) · [v0.1.31](docs/releases/v0.1.31.md) · [v0.1.30](docs/releases/v0.1.30.md) · [v0.1.29](docs/releases/v0.1.29.md) · [v0.1.28](docs/releases/v0.1.28.md) · [v0.1.27](docs/releases/v0.1.27.md) · [v0.1.26](docs/releases/v0.1.26.md) · [v0.1.25](docs/releases/v0.1.25.md) · [v0.1.24](docs/releases/v0.1.24.md) · [v0.1.23](docs/releases/v0.1.23.md) · [v0.1.22](docs/releases/v0.1.22.md) · [v0.1.21](docs/releases/v0.1.21.md) · [v0.1.20](docs/releases/v0.1.20.md) · [v0.1.19](docs/releases/v0.1.19.md) · [v0.1.18](docs/releases/v0.1.18.md) · [v0.1.17](docs/releases/v0.1.17.md) · [v0.1.16](docs/releases/v0.1.16.md) · [v0.1.15](docs/releases/v0.1.15.md) · [v0.1.14](docs/releases/v0.1.14.md) · [v0.1.13](docs/releases/v0.1.13.md) · [v0.1.12](docs/releases/v0.1.12.md) · [v0.1.11](docs/releases/v0.1.11.md) · [v0.1.10](docs/releases/v0.1.10.md) · [v0.1.9](docs/releases/v0.1.9.md) · [v0.1.8](docs/releases/v0.1.8.md) · [v0.1.7](docs/releases/v0.1.7.md) · [v0.1.6](docs/releases/v0.1.6.md) · [v0.1.5](docs/releases/v0.1.5.md) · [v0.1.4](docs/releases/v0.1.4.md) · [v0.1.3](docs/releases/v0.1.3.md) · [v0.1.2](docs/releases/v0.1.2.md) · [v0.1.1](docs/releases/v0.1.1.md) · [v0.1.0](docs/releases/v0.1.0.md) · [v0.0.9](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [Benchmark](docs/BENCHMARK.md) · [docs/SOURCES.md](docs/SOURCES.md)

</details>

</div>
