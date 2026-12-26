# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

**釜山 · 梁山下車提醒與影片暫停** — 純 Java Android 應用程式（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [更新紀錄](CHANGELOG.md) · [v0.1.2 發行說明](docs/releases/v0.1.2.md) · [v0.1.1 發行說明](docs/releases/v0.1.1.md) · [v0.1.0 發行說明](docs/releases/v0.1.0.md) · [v0.0.9 發行說明](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [競品分析](docs/BENCHMARK.md)

NextStop 幫你在正確的站下車：選擇釜山/梁山的城市軌道車站或公車站並開始倒數，抵達時 NextStop 會
**暫停正在播放的影片，並震動、彈出提醒**。在沒有 GPS 的平板（OPPO Pad Mini OPD2515）上，可以用
**iPhone 捷徑的位置自動化**呼叫 NextStop 的本地 Webhook。

目前版本：**v0.1.2**（`versionCode 12`）。

> **v0.1.2 — HTML5 註解 6 狀態（`--!>`）· CDATA/DOCTYPE 邊界 · 本機伺服器 Host/Origin 403 · 抵達提醒狀態一行**
> - **抵達提醒狀態一行（`AlertMode`、`MainActivity`）**：乘車中的倒數卡片與設定頁的 `하차 알림 동작`（抵達提醒動作）卡片會顯示目前抵達提醒實際的響鈴方式 — `도착 알림: 소리 + 진동 + 상단 알림`（聲音 + 震動 + 通知）、`도착 알림: 진동 + 상단 알림 (소리 꺼짐)`（震動 + 通知，聲音關閉）、`도착 알림: 진동만 — 알림 권한이 없어 상단 알림·소리가 안 울립니다`（僅震動，無通知權限）或 `도착 알림: 무음 · 무진동 — 앱 안내만 표시 (진동 + 알림 팝업 꺼짐)`（靜音，僅應用內提示）。文案與 `AlightRunner.fire` 的實際行為一致：關閉「震動 + 通知彈窗」會同時關閉通知與聲音，沒有通知權限時只震動。
> - **深度稽核修正（重現 + 回歸測試）**：`AppUpdater.readHtmlTag` 改為 HTML5 註解 6 狀態機（comment start · start dash · comment · end dash · end · end bang）——`<!-- x --!>` 現在會關閉註解，`<!>`、`<!->` 的 bogus comment 在同一個 `>` 處關閉，`<!DOCTYPE …>` 引號內與 `<![CDATA[ … ]]>` 內容中的 `>` 不再提前結束區域（1 位元組分塊結果也一致）。`TriggerServer` 對未讀完請求主體的 413/431/400/403/408 回應都會送出 `Connection: close`，半關閉後只丟棄有限量（64KB · 150ms）的剩餘位元組，避免 RST 吞掉回應或剩餘位元組被當成下一個請求；`Transfer-Encoding` 與 `Content-Length` 同時出現、不支援的 `Transfer-Encoding`、值不同的重複 `Host` 皆回傳 400。含點的網域 Host（DNS 重綁定）回傳 403 `forbidden_host`，非同源 `Origin` / `Sec-Fetch-Site: cross-site` 回傳 403 `forbidden_origin`，捷徑引導卡片以一行說明此邊界（`ShortcutCheck.boundaryNote`）。1 分鐘的短公車區間關閉事前提醒（`preAlertPlan` → 0 = 無），`BackupFiles.readFile` 拒絕符號連結、目錄與特殊檔案，串流讀取遇到一直回傳 0 位元組的串流會停止。
> - **驗證**：`sh tests/run-tests.sh`（JVM + 真實通訊端 + 本地 HTTP 樁，**2583 項檢查**）、`zipalign -c 4`、`apksigner verify`（原有 v3-only 金鑰）、`aapt dump badging`（versionCode 12，8 個權限）。README 6 種語言（韓語優先）。
> - **先前版本（v0.1.1）**：捷徑設定檢查摘要（`ShortcutCheck`）· HTML 註解/DOCTYPE 回退掃描修正 · 捷運也經 `preAlertPlan`，短區間（西面→釜田）的事前提醒不再在出發後立即響起。

## 分頁與區段

| 分頁 | 區段 | 功能 |
| --- | --- | --- |
| **捷運** | `RIDE` · `LINE` · `STATION` | **快速開始**（最近搭乘 · ★收藏 · 預設，一鍵開始 · ↔反向 · **✎ 暱稱**，**快速搜尋·篩選**（暱稱·車站部分符合，全部/★收藏/最近）），進行中的倒數（剩餘時間、站數、**預計抵達 HH:MM**、**±1 分鐘/±2 分鐘微調**、暫停/繼續/取消），7 條路線 / 166 個車站：釜山地鐵 1~4 號線、東海線（釜田–太和江）、釜山–金海輕軌、梁山線（老圃–北亭，**2026-12-31 開通預定**，2 號線梁山中央延伸段也標示開通預定）。先點上車站再點目的站，[↔ 交換出發/抵達]，**路線平均速度·轉乘站提示**，支援全路線車站搜尋。 |
| **公車** | `MY ROUTES` · `CURATED` · `REALTIME API` | 我的路線（新增/編輯/刪除、持久保存、防止重複、**我的路線搜尋**（路線號碼·車站·類型·備註部分符合）），15 條精選路線 + 篩選 **全部 / 釜山 / 梁山 / 城際** + **路線號碼·站名搜尋**（2026-12-26 查證，包括老圃 → 通度寺新坪/石溪城際客運，以及老圃↔梁山市区無直達城際客運的說明），僅 10 條往返市區公車有 **[↔ 反向]**，公共資料入口 API 金鑰保存入口（即時查詢尚未接入），**JSON 備份·還原**（備份複製·貼上還原·**匯出到檔案·從檔案匯入**（SAF，無額外權限，上限 4MB）·合併/覆蓋·schema 1·上限 2MB·詳細錯誤提示）。 |
| **連結與設定** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` · `APP` | iPhone 捷徑 Webhook 伺服器（連接埠 + 每次安裝的隨機權杖 + 可複製 URL + **捷徑 URL 助手**（快速下車站·提前提醒選擇 → 完整 URL 預覽與複製） + 5 步韓文指南，顯示啟動失敗原因）、影片暫停 / 震動與彈窗 / **抵達震動模式**（標準·強·長·短） / **提醒聲音** / 提前提醒（1~2 站或 N 分鐘前）、`[下車提醒 + 暫停影片測試]`、GPS 狀態（無 GPS 裝置自動鎖定）、自動/淺色/深色主題、兩個 Liquid Glass 透明度滑桿（底欄與卡片 0~100%）、5 種啟動圖示、應用內更新（GitHub `WaraGe/NextStop`，SHA-256 校驗）、**應用資訊 · 診斷**（版本·8 項權限·166 站·15 條路線·我的路線數 **摘要徽章**）。 |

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
備份檔案透過無需額外權限的 SAF（系統檔案選擇畫面）傳遞。

## 建置

需要：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。不使用 Gradle。

```bash
./build.sh                 # → nextstop-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 單元測試（2583 項檢查）
```

簽章（僅 APK Signature Scheme v3，minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.2.apk nextstop-unsigned.apk
```

發行用 keystore 位於倉庫之外 `/workspace/nextstop-keystore/`（切勿提交 `*.jks` 或 `keystore.env`）。
憑證 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

## 專案結構

```
AndroidManifest.xml        package dev.warage.nextstop · 5 個 <activity-alias> 啟動圖示
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3 分頁 Liquid Glass 介面（快速開始搜尋 · 反向 · 抵達時刻 · 公車搜尋 · 提醒聲音 · 捷徑 URL 助手 · SAF 備份檔案 v0.0.9 · 應用資訊摘要徽章 · 對話框調色盤即時重繪 v0.1.0）
  QuickFilter.java         最近·收藏區間（暱稱·車站·路線）與儲存路線（號碼·車站·備註）快速搜尋·範圍篩選 — 純 Java（v0.0.8）
  NextStopService.java     前景服務：TriggerServer + RideCountdown + GPS 狀態（單調 elapsedRealtime）
  AlightRunner.java        暫停媒體 + 震動（可選模式）+ 通知 + 應用內事件（聲音/靜音頻道）
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 臨時音訊焦點回退 + isMusicActive
  MetroData.java           釜山/梁山城市軌道路線·車站·各路線速度·轉乘提示（gen_metro.py 產生）
  BusData.java             釜山/梁山/城際精選公車路線 + 搜尋（v0.0.3）
  BusRoute/RouteCodec/RouteStore.java  模型（反向副本）、百分比編碼、損壞復原儲存
  RideBook.java            最近搭乘 · ★收藏 · 通勤預設 · 區間暱稱 · 備份匯入（v0.0.2，v0.0.3~v0.0.6 加強）
  BackupCodec.java         JSON 備份·還原編解碼（我的路線·乘車·暱稱，schema 1，合併/覆蓋，僅最上層成員·深度 64 v0.0.9，嚴格 \uXXXX·冪等匯出 v0.1.0）— 純 Java（v0.0.6）
  BackupFiles.java         SAF 備份檔案匯出/匯入助手（建議檔名·4MB 上限·嚴格 UTF-8）— 純 Java（v0.0.9） · v0.1.2 symlink/0-byte-stream guard
  AppSummary.java          應用資訊·診斷一行摘要徽章與備份匯出摘要文案 — 純 Java（v0.1.0）
  ShortcutCheck.java       捷徑 Webhook 設定檢查（伺服器·權杖·區域網路位址·通知權限 4/4 徽章、提示框與解決辦法）— 純 Java（v0.1.1）
  AlertMode.java           抵達提醒狀態一行（聲音+震動 / 僅震動 / 關閉聲音 / 靜音 / 無權限）— 純 Java（v0.1.2）
  VibrationChoice.java     抵達震動模式 4 種（標準·強·長·短）— 純 Java（v0.0.4）
  ClockText.java           預計抵達時刻 HH:MM（v0.0.2）
  RideCountdown.java       倒數狀態機（提前提醒 / 下車 / 暫停 / 取消，暫停中不產生事件）
  TriggerServer/UrlBuilder.java  本地 HTTP Webhook + URL 轉義（16 連線上線 503、MessageDigest.isEqual） · v0.1.2 Host/Origin 403 · TE 400 · `Connection: close` drain
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  純 Java 核心（單元測試）
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  共用 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  應用內更新（GitHub Releases + SHA-256，canonical/og:url 標籤優先、嚴格 sha256sum 解析、損壞·過舊 APK 清理 v0.0.8、拒絕被預算截斷的標籤 v0.0.9，\uXXXX 四位校驗·NextStop- 前綴清理 v0.1.0） · v0.1.2 HTML5 6-state comments `--!>` · CDATA `]]>` · DOCTYPE quotes
  IconChoice/LauncherIcons.java  5 種可選啟動圖示
res/                       values(-night) 顏色/樣式、向量圖示、5 套 mipmap 圖示
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py（5 套圖示）、gen_metro.py + data/stations.json
docs/SOURCES.md            資料來源、查證日期與已知限制
docs/BENCHMARK.md          下車提醒應用競品分析與採用的改進（v0.0.6）
docs/releases/             各版本發行說明
```

## 資料與誠實

捷運車站列表來自各路線的韓文維基百科車站表；梁山線與 2 號線梁山中央的開通狀態（2026-12-31）依據 2026-12-11 至 24 日報導的釜山交通公社/釜山市公告。預計時間是將公開的全線耗時換算為各路線平均速度的近似值（1 號線 0.52 · 2 號線 0.51 · 3 號線 0.50 · 4 號線 0.52 · 東海線 0.84 · 釜山–金海輕軌 0.60 · 梁山線 0.50 km/分），不含轉乘與候車時間。轉乘提示依據車站表的轉乘標記並核對對稱；梁山線老圃·梁山中央免出閘轉乘來自釜山交通公社 2026-12-24 公告。公車與城際客運示例於 2026-12-26 依據公開資料查證，來源見 [docs/SOURCES.md](docs/SOURCES.md)。時刻表與票價會變動，乘車前請確認營運方的官方資訊。

v0.1.2 未在實機驗證的內容：**抵達提醒狀態一行**的實際渲染、真實 iPhone 捷徑或其他網頁觸發的 Host/Origin 403 拒絕（僅本地通訊端測試）、**捷徑設定檢查徽章與提示框**的實際渲染及 4 項檢查在實機上的狀態（伺服器啟動失敗原因 · LAN 位址偵測 · Android 13+ 通知權限）、短捷運區間（西面→釜田等）事前提醒的實際響起時機（僅狀態機單元測試）、OPPO Pad Mini（OPD2515）或其他裝置上的安裝與執行與 **應用資訊 · 診斷卡片·一行摘要徽章**、系統深淺色切換時已開啟對話框的即時調色盤重繪（僅 JVM 單元測試與原始碼契約測試）、**SAF 匯出到檔案·從檔案匯入**（系統檔案選擇畫面、建議檔名 `NextStop-backup-YYYYMMDD-HHmm.json`、選擇儲存位置、拒絕超過 4MB 的檔案、非 UTF-8 與空檔案提示、檔案選擇中旋轉/重建後結果繼續 — 僅 JVM 單元測試與原始碼契約測試）、真實 GitHub 發佈頁 HTML 的標籤擷取（僅本地 HTTP 樁測試）、真實 iPhone 捷徑呼叫完整 URL 與同 Wi‑Fi/熱點下 LAN 位址 [連線測試]、真實影片 App 的媒體暫停·提醒聲音/靜音頻道·振動感、公共資料入口即時抵達 API（僅提供金鑰保存入口）。

## 授權

GPL-3.0-only。見 `LICENSE` 與 `THIRD_PARTY_NOTICES.md`。
