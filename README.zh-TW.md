# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

**釜山 · 梁山下車提醒與影片暫停** — 純 Java Android 應用程式（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [更新紀錄](CHANGELOG.md) · [v0.0.5 發行說明](docs/releases/v0.0.5.md) · [競品分析](docs/BENCHMARK.md)

NextStop 幫你在正確的站下車：選擇釜山/梁山的城市軌道車站或公車站並開始倒數，抵達時 NextStop 會
**暫停正在播放的影片，並震動、彈出提醒**。在沒有 GPS 的平板（OPPO Pad Mini OPD2515）上，可以用
**iPhone 捷徑的位置自動化**呼叫 NextStop 的本地 Webhook。

目前版本：**v0.0.5**（`versionCode 5`）。

> **v0.0.5 — 倒數計時 ±1 分鐘/±2 分鐘微調 · Webhook 連線測試強化 · 深度稽核修正**
> - **倒數計時微調**：進行中的**下車倒數**卡片新增 **[−2 分鐘] [−1 分鐘] [+1 分鐘] [+2 分鐘]** 按鈕——出發延誤就延長，提早到達就縮短。剩餘時間、預計到達時間（HH:MM）、剩餘站數與進度條立即更新，暫停時也能調整（累計 ±60 分鐘，服務每次 ±30 分鐘，剩餘時間不低於 0）。
> - **Webhook 連線測試**：連結與設定 → TRIGGER 的每個位址列都有 **[測試]** 按鈕，指南卡片有 **[測試所有位址]**——向每個位址:連接埠實際傳送 `/ping` 並列出回傳 `200 OK` 的位址。同時修復了此前在點擊處理（主執行緒）直接開啟通訊端、Android 的 `NetworkOnMainThreadException` 被吞成 -1 導致**實機上總是顯示「無回應」**的缺陷（改由工作執行緒檢查）。
> - **深度稽核修正（重現 + 回歸測試）**：`NextStopService` 使用 `stopSelf(lastStartId)`，避免到站後的停止關掉緊接而來的新出發；`TriggerServer` 非法 `Content-Length` 400、截斷內文 400、慢速標頭 408、重啟後舊 accept 執行緒殘留、權杖標頭大小寫/定位字元、表情標籤按 60 碼點安全截斷；`UrlBuilder` IPv6 方括號/區域 ID；`AlightSettings.parsePort` 僅接受 ASCII 數字；`RideBook` 暱稱前導空白/孤立代理項清理、損壞暱稱備份（`rides_v1_alias_backup`）、修改過的暱稱刷新為最新；`RouteStore` 最多 100 條；`AppUpdater` 拒絕草稿發行、`Cache-Control: no-cache`、表情邊界摘要安全。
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
sh tests/run-tests.sh      # 桌面 JVM 單元測試（1155 項檢查）
```

簽章（僅 APK Signature Scheme v3，minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.0.5.apk nextstop-unsigned.apk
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
  RideBook.java            最近搭乘 · ★收藏 · 通勤預設 · 區間暱稱（v0.0.2，v0.0.3/v0.0.4/v0.0.5 加強）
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
docs/BENCHMARK.md          下車提醒應用競品分析與採用的改進（v0.0.5）
docs/releases/             各版本發行說明
```

## 資料與誠實

捷運車站列表來自各路線的韓文維基百科車站表；梁山線與 2 號線梁山中央的開通狀態（2026-12-31）依據 2026-12-11 至 24 日報導的釜山交通公社/釜山市公告。預計時間是將公開的全線耗時換算為各路線平均速度的近似值（1 號線 0.52 · 2 號線 0.51 · 3 號線 0.50 · 4 號線 0.52 · 東海線 0.84 · 釜山–金海輕軌 0.60 · 梁山線 0.50 km/分），不含轉乘與候車時間。轉乘提示依據車站表的轉乘標記並核對對稱；梁山線老圃·梁山中央免出閘轉乘來自釜山交通公社 2026-12-24 公告。公車與城際客運示例於 2026-12-26 依據公開資料查證，來源見 [docs/SOURCES.md](docs/SOURCES.md)。時刻表與票價會變動，乘車前請確認營運方的官方資訊。

v0.0.5 未在實機驗證的內容：OPPO Pad Mini（OPD2515）或其他裝置上的安裝與執行、**±1 分鐘/±2 分鐘按鈕 → 倒數·預計到達時間·震動·提醒**、實機上工作執行緒 `/ping` 連線測試收到 200 OK 並彈出提示（主執行緒網路例外修正路徑）、真實 iPhone 捷徑呼叫伺服器及同一 Wi‑Fi/熱點下 LAN 位址 [測試]、360 dp 窄螢幕·大字型·深淺色中的 ± 按鈕橫列·暱稱對話框·震動選擇格（僅靜態寬度計算與原始碼契約測試）、真實影片 App 的媒體暫停·靜音頻道·震動感、公共資料入口即時抵達 API（僅提供金鑰保存入口）。

## 授權

GPL-3.0-only。見 `LICENSE` 與 `THIRD_PARTY_NOTICES.md`。
