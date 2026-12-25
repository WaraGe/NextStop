# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

**釜山 · 梁山下車提醒與影片暫停** — 純 Java Android 應用程式（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [更新紀錄](CHANGELOG.md) · [v0.0.4 發行說明](docs/releases/v0.0.4.md) · [競品分析](docs/BENCHMARK.md)

NextStop 幫你在正確的站下車：選擇釜山/梁山的城市軌道車站或公車站並開始倒數，抵達時 NextStop 會
**暫停正在播放的影片，並震動、彈出提醒**。在沒有 GPS 的平板（OPPO Pad Mini OPD2515）上，可以用
**iPhone 捷徑的位置自動化**呼叫 NextStop 的本地 Webhook。

目前版本：**v0.0.4**（`versionCode 4`）。

> **v0.0.4 — 抵達震動模式 · 區間暱稱 · 精細稽核修正**
> - **抵達震動模式**：在 連結與設定 → ALERT 的「도착 진동 패턴」2×2 選項中可選 **기본/標準**（震動 2 次，與之前相同的波形）· **강하게/強**（每次 0.5 秒共 3 次）· **길게/長**（0.9 秒 1 次）· **짧게/短**（0.2 秒 1 次）。儲存為 `vibrate_pattern`，僅作用於下車時刻的震動，提前提醒的短震動維持不變。
> - **區間暱稱**：**快速開始**的最近搭乘、★收藏、預設列新增 **[✎ 별칭]** 按鈕——例如 `출근길`（上班路）。暱稱顯示為標題，下方資訊保留原區間（西面 → 老圃 等）。另外儲存在 `rides_v1_alias`（每列 4 欄位），與原有 5 欄位搭乘紀錄完全相容；最多 16 個字元、16 個暱稱，留空即刪除。
> - **稽核修正（重現 + 回歸測試）**：暫停期間不再觸發提前提醒/下車事件（`RideCountdown`）；`MediaPause` 在每次 `pause()` 前清理舊狀態並釋放已持有的焦點；**TriggerServer 同連接埠重啟 BindException**（`stopAsync` 同時關閉活動連線，`start()` 短暫重試）；支援 HTTP 標頭權杖（`X-NextStop-Token` · `Authorization: Bearer`）；`pre`/`preMin` 只接受數字範圍；重複且不一致的 `Content-Length` 回傳 400；`RouteStore` id 衝突時分配新 id；`RouteCodec` 僅接受恰好 12 個欄位；`AppUpdater` 預發佈識別碼按數字比較；沒有中間站的城際客運（老圃→石溪、梁山→海雲台）改為按分鐘提前提醒；沒有進行中的倒數時不喚醒前景服務；裝置時鐘回退時最近搭乘時間不回退；淺色/深色非文字對比度提升到 3:1。
> - **6 種語言 README**（韓文為主 · English · 简体中文 · 繁體中文 · 日本語 · ไทย）。簽章金鑰與 8 項權限與 v0.0.1 相同。

## 分頁與區段

| 分頁 | 區段 | 功能 |
| --- | --- | --- |
| **捷運** | `RIDE` · `LINE` · `STATION` | **快速開始**（最近搭乘 · ★收藏 · 預設，一鍵開始 · ↔反向 · **✎ 暱稱**），進行中的倒數（剩餘時間、站數、**預計抵達 HH:MM**、暫停/繼續/取消），7 條路線 / 166 個車站：釜山地鐵 1~4 號線、東海線（釜田–太和江）、釜山–金海輕軌、梁山線（老圃–北亭，**2026-12-31 開通預定**，2 號線梁山中央延伸段也標示開通預定）。先點上車站再點目的站，[↔ 交換出發/抵達]，**路線平均速度·轉乘站提示**，支援全路線車站搜尋。 |
| **公車** | `MY ROUTES` · `CURATED` · `REALTIME API` | 我的路線（新增/編輯/刪除、持久保存、防止重複），15 條精選路線 + 篩選 **全部 / 釜山 / 梁山 / 城際** + **路線號碼·站名搜尋**（2026-12-26 查證，包括老圃 → 通度寺新坪/石溪城際客運，以及老圃↔梁山市区無直達城際客運的說明），僅 10 條往返市區公車有 **[↔ 反向]**，公共資料入口 API 金鑰保存入口（即時查詢尚未接入）。 |
| **連結與設定** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` | iPhone 捷徑 Webhook 伺服器（連接埠 + 每次安裝的隨機權杖 + 可複製 URL + 5 步韓文指南，顯示啟動失敗原因）、影片暫停 / 震動與彈窗 / **抵達震動模式**（標準·強·長·短） / **提醒聲音** / 提前提醒（1~2 站或 N 分鐘前）、`[下車提醒 + 暫停影片測試]`、GPS 狀態（無 GPS 裝置自動鎖定）、自動/淺色/深色主題、兩個 Liquid Glass 透明度滑桿（底欄與卡片 0~100%）、5 種啟動圖示、應用內更新（GitHub `WaraGe/NextStop`，SHA-256 校驗）。 |

## 設計規則

- **僅使用純中性純色背景**：淺色 `#F5F6F8`，深色 `#0E1014`。沒有漸層、光斑或帶色背景。
- **Liquid Glass 框架**（與 PadFont/PadCTS 相同）：懸浮底部導覽、`dock_glass_pct` / `card_glass_pct` 滑桿（0% 不透明 → 100% 通透玻璃）、陰影只畫在玻璃外側。
- **對話框始終不透明**（`GlassOpacity.DIALOG_PERCENT = 0`），不受兩個滑桿影響。
- 滑桿使用平台 `SeekBar`（在捲動頁面內讓垂直滑動繼續捲動，只有超過觸控門檻才拖曳），軌道為 8 dp 細條（`GlassSliderTrack`）。
- 明確的區段標題、每張卡片只做一件事、觸控目標 ≥ 44~48 dp、窄視窗按鈕縱向排列、圖示選擇磁磚等寬格線並帶勾選標記，淺色/深色文字對比度符合 WCAG AA（4.5:1）以上。

## 權限（最小化）

`INTERNET`、`ACCESS_NETWORK_STATE`、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、
`POST_NOTIFICATIONS`、`VIBRATE`，選用 `ACCESS_FINE_LOCATION`（僅在開啟 GPS 時請求）、
`REQUEST_INSTALL_PACKAGES`（僅用於應用內更新的系統安裝畫面）。

沒有 `ACCESS_BACKGROUND_LOCATION`、`SYSTEM_ALERT_WINDOW`、儲存空間權限、root、Xposed/Zygisk。

## 建置

需要：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。不使用 Gradle。

```bash
./build.sh                 # → nextstop-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 單元測試（1027 項檢查）
```

簽章（僅 APK Signature Scheme v3，minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.0.4.apk nextstop-unsigned.apk
```

發行用 keystore 位於倉庫之外 `/workspace/nextstop-keystore/`（切勿提交 `*.jks` 或 `keystore.env`）。
憑證 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

## 專案結構

```
AndroidManifest.xml        package dev.warage.nextstop · 5 個 <activity-alias> 啟動圖示
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3 分頁 Liquid Glass 介面（快速開始 · 反向 · 抵達時刻 · 公車搜尋 · 提醒聲音）
  NextStopService.java     前景服務：TriggerServer + RideCountdown + GPS 狀態（單調 elapsedRealtime）
  AlightRunner.java        暫停媒體 + 震動（可選模式）+ 通知 + 應用內事件（聲音/靜音頻道）
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 臨時音訊焦點回退 + isMusicActive
  MetroData.java           釜山/梁山城市軌道路線·車站·各路線速度·轉乘提示（gen_metro.py 產生）
  BusData.java             釜山/梁山/城際精選公車路線 + 搜尋（v0.0.3）
  BusRoute/RouteCodec/RouteStore.java  模型（反向副本）、百分比編碼、損壞復原儲存
  RideBook.java            最近搭乘 · ★收藏 · 通勤預設 · 區間暱稱（v0.0.2，v0.0.3/v0.0.4 加強）
  VibrationChoice.java     抵達震動模式 4 種（標準·強·長·短）— 純 Java（v0.0.4）
  ClockText.java           預計抵達時刻 HH:MM（v0.0.2）
  RideCountdown.java       倒數狀態機（提前提醒 / 下車 / 暫停 / 取消，暫停中不產生事件）
  TriggerServer/UrlBuilder.java  本地 HTTP Webhook + URL 轉義（16 連線上線 503、MessageDigest.isEqual）
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  純 Java 核心（單元測試）
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  共用 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  應用內更新（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  5 種可選啟動圖示
res/                       values(-night) 顏色/樣式、向量圖示、5 套 mipmap 圖示
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py（5 套圖示）、gen_metro.py + data/stations.json
docs/SOURCES.md            資料來源、查證日期與已知限制
docs/BENCHMARK.md          下車提醒應用競品分析與採用的改進（v0.0.4）
docs/releases/             各版本發行說明
```

## 資料與誠實

捷運車站列表來自各路線的韓文維基百科車站表；梁山線與 2 號線梁山中央的開通狀態（2026-12-31）依據 2026-12-11 至 24 日報導的釜山交通公社/釜山市公告。預計時間是將公開的全線耗時換算為各路線平均速度的近似值（1 號線 0.52 · 2 號線 0.51 · 3 號線 0.50 · 4 號線 0.52 · 東海線 0.84 · 釜山–金海輕軌 0.60 · 梁山線 0.50 km/分），不含轉乘與候車時間。轉乘提示依據車站表的轉乘標記並核對對稱；梁山線老圃·梁山中央免出閘轉乘來自釜山交通公社 2026-12-24 公告。公車與城際客運示例於 2026-12-26 依據公開資料查證，來源見 [docs/SOURCES.md](docs/SOURCES.md)。時刻表與票價會變動，乘車前請確認營運方的官方資訊。

v0.0.4 未在實機驗證的內容：4 種抵達震動模式的實際震感差異、暱稱編輯對話框與 2×2 震動選擇在 360 dp 下的畫面、真實 iPhone 捷徑以 HTTP 標頭傳送權杖（URL 請求的請求標頭選項）、TriggerServer 同連接埠重啟/請求標頭權杖/重複 Content-Length（僅桌面 JVM 實套接字測試）、在 OPPO Pad Mini（OPD2515）或其他裝置上的安裝與執行、真實 iPhone 捷徑自動化呼叫伺服器、公共資料入口即時抵達 API（僅提供金鑰保存入口）、**關閉提醒聲音後靜音頻道在實機上真正無聲而只震動/彈窗**、公車搜尋輸入/轉乘提示/360 dp 橫向捲動/對比度調整的實機畫面（僅靜態、JVM 與通訊端測試）。

## 授權

GPL-3.0-only。見 `LICENSE` 與 `THIRD_PARTY_NOTICES.md`。
