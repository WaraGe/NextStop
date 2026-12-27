# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

**釜山 · 梁山下車提醒與影片暫停** — 純 Java Android 應用程式（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [更新紀錄](CHANGELOG.md) · [v0.1.16 發行說明](docs/releases/v0.1.16.md) · [v0.1.15 發行說明](docs/releases/v0.1.15.md) · [v0.1.14 發行說明](docs/releases/v0.1.14.md) · [v0.1.13 發行說明](docs/releases/v0.1.13.md) · [v0.1.12 發行說明](docs/releases/v0.1.12.md) · [v0.1.11 發行說明](docs/releases/v0.1.11.md) · [v0.1.10 發行說明](docs/releases/v0.1.10.md) · [v0.1.9 發行說明](docs/releases/v0.1.9.md) · [v0.1.8 發行說明](docs/releases/v0.1.8.md) · [v0.1.7 發行說明](docs/releases/v0.1.7.md) · [v0.1.6 發行說明](docs/releases/v0.1.6.md) · [v0.1.5 發行說明](docs/releases/v0.1.5.md) · [v0.1.4 發行說明](docs/releases/v0.1.4.md) · [v0.1.3 發行說明](docs/releases/v0.1.3.md) · [v0.1.2 發行說明](docs/releases/v0.1.2.md) · [v0.1.1 發行說明](docs/releases/v0.1.1.md) · [v0.1.0 發行說明](docs/releases/v0.1.0.md) · [v0.0.9 發行說明](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [競品分析](docs/BENCHMARK.md)

NextStop 幫你在正確的站下車：選擇釜山/梁山的城市軌道車站或公車站並開始倒數，抵達時 NextStop 會
**暫停正在播放的影片，並震動、彈出提醒**。在沒有 GPS 的平板（OPPO Pad Mini OPD2515）上，可以用
**iPhone 捷徑的位置自動化**呼叫 NextStop 的本地 Webhook。

目前版本：**v0.1.16**（`versionCode 26`）。

> **v0.1.16 — 實測可信度徽章與偏差摘要 · 到達時間詳細分享 · 轉乘站提醒 · 交叉審查：實測平均附帶偏差（最小~最大範圍）、樣本數與可信度徽章（`RideAverage`：참고용 · 보통 · 높음） · [到達時間複製] 一行加入路線名、預計到達與預提醒時間（`ArrivalShare`） · 途經轉乘站前 1 站提醒（`TransferAlert`） · `DiagnosticLog` 分隔符不再跨行並以 `CAMEL_SECRET_PAIR` 遮罩駝峰密鑰 · `AppUpdater` 拒絕空正規化版本（`isVersionToken`）**
> - **實測可信度徽章（`RideAverage`）**：乘車中卡片說明改為 `최근 3회 실측 평균 약 20분(18~23분) · 신뢰도 보통 — 누르면 지금 예상 시간을 평균에 맞춥니다.`，最近下車紀錄卡片顯示 `표본 3회 · 평균 약 20분 · 범위 18~23분 · 신뢰도 보통` 與每筆紀錄的 `평소보다 3분 김` 比較徽章。樣本 1 筆以下不顯示。
> - **到達時間詳細分享（`ArrivalShare`）**：`NextStop · 1호선 · 서면 → 노포 · 도착 예정 19:42 · 미리 알림 19:39 (3정거장 전) · 약 19분 남음` — 可選擇性包含路線名、預計到達與預提醒時間，空片段與換行被整理，分隔符不重複。
> - **轉乘站提醒（`TransferAlert`，自主競品調查）**：在區間內轉乘站（1 號線 西面→老圃 的 釜田 · 蓮山 · 教大 · 東萊）中選擇標籤，於到站前 1 站短振一次 + 通知一次。無新權限、無新對話框。
> - **交叉審查**：`DiagnosticLog` 的 `Bearer`/`Basic` 與 shell 指令 `\s+` 不再吞掉下一行（僅空白/定位字元），`CAMEL_SECRET_PAIR` 遮罩駝峰密鑰（`accessToken=`、`clientSecret=`、`sessionId=`）；`AppUpdater` `isVersionToken` 拒絕 `v`、`vv`、`v-`、`v.` 且 `apkFileName("v")` 為空；固定 400 位整數、`1e999`、嚴格逗號及非字串/非布林欄位回歸；修復 v0.1.15 兩處缺陷（`remainingText` 600 分鐘上限、平均 0 以下標籤不再憑空產生 1 分鐘）。
> - **驗證**：`sh tests/run-tests.sh`（**4008 項檢查**），`zipalign -c 4`，`apksigner verify`（v3-only 同一金鑰），`aapt dump badging`（versionCode 26，權限 8 個）。APK `NextStop-0.1.16.apk`（601,243 bytes · SHA-256 `f03ee001…b76c829`）。
> **v0.1.15 — 實測平均建議 · 微調按鈕 · 到達時間複製 · 交叉審查：同一區間最近下車紀錄達到 2 筆時顯示實測平均耗時建議按鈕（`RideAverage`：`평균 약 19분 적용`）· 微調按鈕改為 `−1 分鐘 · +1 分鐘 · +5 分鐘` · 到達時間分享一行複製（`ArrivalShare`）· 交叉安全/解析器審查（`DiagnosticLog` 遮蓋帶引號的 JSON 金鑰對、前綴金鑰與 `Cookie:` 標頭到行尾，`AppUpdater` `parseDocument` 拒絕尾端垃圾、非字串欄位與 Infinity 數字，`BackupCodec` `strictObjectStructure` 回歸鎖定）**
> - **實測平均建議（`RideAverage`）**：進行中的 COUNTDOWN 卡片比較目前區間與最近下車紀錄，同一路線·乘車·下車區間（同方向）耗時紀錄達到 2 筆以上時顯示 `평균 약 19분 적용` 按鈕。點一下將目前預估時間調整到實測平均（每次最多 ±30 分鐘）；已經相等時顯示 `평균 약 19분 반영됨`。
> - **微調按鈕（`−1 分鐘 · +1 分鐘 · +5 分鐘`）**：原先 `±1 分鐘`/`±2 分鐘` 的 4 個按鈕改為 3 個，5 分鐘延誤一次即可調整，360dp 一行放得下。
> - **到達時間複製（`ArrivalShare`）**：受 Kakao 地鐵·地鐵終結者「到達時間分享」啟發的一行剪貼簿複製 — `NextStop · 서면 → 노포 · 도착 예정 19:42 · 약 19분 남음`（暫停時為 `일시정지 중`）。不新增權限與對話框。
> - **交叉審查**：`DiagnosticLog` 現在遮蓋帶引號的 JSON 金鑰對（`"password":"…"`）、前綴金鑰（`access_token=`、`client_secret=`）與 `Cookie:` / `Set-Cookie:` 標頭到行尾，並繼續遮蓋 OpenPGP 私鑰區塊；`AppUpdater.parseReleaseJson` 拒絕尾端垃圾（`{…} x`）、非字串欄位與 `1e999` Infinity（SemVer `beta.2 < beta.10` 已確認）；`BackupCodec` 官方物件 JSON 語法（`strictObjectStructure`：拒絕缺少/多餘成員逗號）以回歸測試鎖定。
> - **驗證**：`sh tests/run-tests.sh`（**3915 項檢查**）、`zipalign -c 4`、`apksigner verify`（僅 v3，沿用原金鑰）、`aapt dump badging`（versionCode 25，8 項權限）。APK `NextStop-0.1.15.apk`（597,147 bytes · SHA-256 `2610fcc3…41b0c7e`）。

> **v0.1.14 — 一鍵通勤 · 最近下車紀錄 · 電池檢查：一鍵通勤/回家快捷按鈕（`CommuteShortcuts`）· 最近下車提醒紀錄（`HistoryText`：路線名·完成時間·耗時，最多 10 筆，可折疊卡片·刪除/清空，含 JSON 備份）· 電池最佳化/背景限制檢查卡片（`BatteryGuide`，不新增權限，開啟允許清單畫面）· 審查修正（`QuickFilter` Unicode 空白搜尋、`AppUpdater` 版本比較 `leadingDigits`、JSON 數字 RFC 8259 `bad_json`、`SettingsGroups.updateSubtitle`）**
> - **一鍵通勤（`CommuteShortcuts`）**：捷運分頁最上方一列顯示最常用的最多 2 條路線——上班/下班/回家暱稱優先 → ★收藏 → 最近，點一下立即開始倒數。沒有紀錄時不顯示，360dp 下可橫向捲動。
> - **最近下車紀錄（`HistoryText`）**：下車提醒響起時由 `NextStopService` 記錄，即使螢幕關閉也不遺漏（路線名·完成時間·耗時，僅本機最多 10 筆，跨午夜顯示 `어제 23:58`/`오늘 00:03`）。折疊卡片顯示最新摘要，展開後可逐筆 [삭제] 與 [기록 전체 지우기]（含確認）。透過備份 JSON 的 `"history"` 陣列匯出/還原（與舊備份向下相容）。
> - **電池檢查（`BatteryGuide`）**：設定 › 下車提醒動作中，不新增權限地讀取 `isIgnoringBatteryOptimizations`·`isPowerSaveMode`·`isBackgroundRestricted`，以徽章、提示與狀態列說明，[배터리 최적화 설정 열기] 開啟無需權限的最佳化清單（失敗時改開應用程式資訊，再失敗則提示）。
> - **審查修正**：`QuickFilter` 不把全形空格(U+3000)當作分隔符導致搜尋失敗；`AppUpdater` 版本比較接受阿拉伯/全形數字並把超過 int 的數字折為 0（`leadingDigits`）；JSON 解析器放行 `01`/`1.`/`.5`（RFC 8259 → `bad_json`）；`SettingsGroups.updateSubtitle` 對更舊的已儲存版本也顯示「新版本」。
> - **驗證**：`sh tests/run-tests.sh`（**3807 checks**）、`zipalign -c 4`、`apksigner verify`（僅 v3，沿用原金鑰）、`aapt dump badging`（versionCode 24，8 個權限）。APK `NextStop-0.1.14.apk`（593,051 bytes · SHA-256 `556b45d4…d442ea0`）。

> **v0.1.13 — 解析器安全 · 私鑰遮蔽 · 介面收尾：`AppUpdater` 拒絕 JSON 中的原始控制字元 · `DiagnosticLog` 遮蔽 PEM 私鑰區塊（`PRIVATE_KEY_BLOCK`）· 修正 `UpdateProgress.percent` 溢位 · `UpdateProvider` 丟棄不可見欄位名（`isBlankColumn`）· 平板直排按鈕改為緊湊藥丸（`UiScale.verticalButtonWidthSpec`）· 彈窗開啟時字型縮放即時重算（`refitActiveDialogText`）· 倒數時鐘上限 1.2× · `GlassDock` 空值安全無障礙查詢**
> - **解析與安全**：`AppUpdater` 的 `JsonParser.string()` 依 RFC 8259 拒絕字串內未轉義的原始控制字元（U+0000..U+001F，`control char in string`）。`DiagnosticLog.redactSensitive` 最先遮蔽 PEM 私鑰區塊（RSA · EC · OPENSSH · ENCRYPTED · PGP，截斷的區塊遮到結尾）為 `[redacted]`，`text()` 的 80 單位截斷不再切開表情符號代理對。`UpdateProgress.percent` 在超大位元組數下不再因 `done * 100` 溢位回傳 0%，`sanitizeProjection` 也會丟棄僅含 NBSP、全角空格、BOM 或零寬字元的欄位名（`isBlankColumn`）。`summarizeBody` 移除孤立代理項，只去 `**` 與反引號，保留站名／路線名中的 `_` 與 `-`。
> - **介面收尾**：平板的直排卡片／彈窗按鈕透過 `UiScale.verticalButtonWidthSpec` 變成緊湊藥丸（`WRAP_CONTENT`），手機維持全寬。彈窗開啟期間改變系統字型大小或密度時，`onConfigurationChanged` 呼叫 `refitActiveDialogText()` 依 1.25× 上限重算彈窗文字並重新量測視窗；倒數時鐘也限制為 1.2×（32→38.4sp）。`GlassDock` 的 `AccessibilityManager` 查詢已做空值安全處理。
> - **驗證**：`sh tests/run-tests.sh`（**3616 項檢查**）、`zipalign -c 4`、`apksigner verify`（僅 v3，沿用原金鑰）、`aapt dump badging`（versionCode 23，權限 8 個）。APK `NextStop-0.1.13.apk`（584,859 bytes · SHA-256 `b1be568e…32e94f0`）。

> **v0.1.12 — 按鈕與彈窗字級全面稽核（`UiScale`）· 彈窗標題 17sp · 內文 14sp · 按鈕 14sp/40dp · 內距 20dp · 按鈕 50→40dp、小按鈕 44→36dp、標籤 44→36dp · 字型縮放上限 1.25×/1.2× · 橫向按鈕列上限 420dp（`CappedRow`）**
> - **回報**：「按鈕太大，更新彈窗裡的字太大看不清楚」→ 以 360×640dp 手機、960×540dp 與 800×480dp 橫向平板 × 字型縮放 1.0~2.0× × 密度 1.0~3.0 的預算矩陣逐一核算並修正。
> - **尺寸模型 `UiScale`（純 Java）**：頁面 22/18/16/14/12/11sp · 彈窗標題 **17** · 內文 **14** · 按鈕 **14** · 錯誤 13sp · 按鈕 **40dp** · 小按鈕 **36dp** · 標籤 **36dp** · 輸入框 44dp · 最小寬度 48dp · 間距 8dp · 彈窗內距 **20dp**（內寬 272→288dp）· 橫向按鈕列最大 **420dp**（`CappedRow`，平板上不再把按鈕拉滿整張卡片）。系統字型縮放僅套用至彈窗 1.25 倍、按鈕 1.2 倍（`Views.cappedText` · `sizeDialogText`，`COMPLEX_UNIT_PX`）。
> - **更新彈窗**：更新說明摘要依 `UiScale.popupSummaryLimit`（寬 · 高 · 字型縮放）裁剪——手機約 320 字、1.25 倍 192 字、平板上限 480 字（取消固定 700 字），進度列上限 1.2 倍。360×640dp@1.0：固定區 177dp、捲動區 367dp；960×540dp@1.0：固定區 129dp、捲動區 330dp；800×480dp@1.0：捲動區 279dp。
> - **稽核修正**：6 組摺疊設定標題改為 14sp 並在 360dp 自動換行（不再出現「…」省略）、摘要 11sp、列高 52dp；`AppUpdater.summarizeBody` 跳過表格分隔線（`|---|---|`）與橫線（`---`）並把 `| a | b |` 併成 `a · b`；`UpdateProgress.format` 將超過總量的已下載值裁剪至總量。
> - **驗證**：`sh tests/run-tests.sh`（**3550 項檢查**）、`zipalign -c 4`、`apksigner verify`（僅 v3，沿用原金鑰）、`aapt dump badging`（versionCode 22，權限 8 個）。APK `NextStop-0.1.12.apk`（584,859 bytes · SHA-256 `bc669027…ab7d2b6`）。

> **v0.1.11 — 設定六組摺疊改版（`SettingsGroups`）· 底部列自動隱藏與動畫速度（`DockMotion`）· 權杖遮罩（`SecretMask`）· 診斷日誌（`DiagnosticLog`）· 更新進度與 `.part` 驗證（`UpdateProgress`·`downloadVerified`）· 嚴格備份驗證（`validateForApply`）**
> - **設定改版**: 設定頁分為六個摺疊群組（捷徑觸發、下車提醒、GPS、顯示、底部列、更新與應用資訊），預設全部收起，一次只展開一組，右側即時顯示一行摘要並保留旋轉/主題切換後的展開狀態，原有設定卡片全部保留。
> - **便利與安全**: 底部列自動隱藏開關與動畫速度 0.5×~2.0×（`DockMotion`），Webhook 權杖與觸發 URL 預設遮罩 + 顯示/隱藏 + 完整值安全複製（`SecretMask`），重置權杖前確認，匯出遮蔽權杖·URL·路徑的診斷日誌（`DiagnosticLog`），更新下載進度（`XX% · X.X / Y.Y MB`，未知大小時為不確定進度條）+ `.part` 大小·SHA-256·APK 完整性驗證後再原子替換 + [重試]（`UpdateProgress`·`AppUpdater.downloadVerified`），備份 schema·型別·範圍驗證並指出失敗欄位（`routes[0].boardingStop`）、零部分套用（`BackupCodec.validateForApply`）。
> - **稽核修正**: 更新中主題鎖定的可見提示、N 分鐘前選取狀態、媒體暫停開關重繪、同連接埠儲存不再重啟伺服器、快速開始範圍回退（`QuickFilter.reconcileScope`）、刪除已存公車路線前確認。
> - **驗證**: `sh tests/run-tests.sh`（**3403 項**），`zipalign -c 4`，`apksigner verify`（v3-only 原金鑰），`aapt dump badging`（versionCode 21，8 項權限）。APK `NextStop-0.1.11.apk`（580,763 bytes · SHA-256 `560e76cc…fcdeea`）。

> **v0.1.10 — 修正平板橫向時更新彈窗文字不顯示：直接計算對話框捲動區高度（`CappedScrollView`·`DialogFit.scrollMaxHeightPx`）· 對話框文字恆為不透明（`dialogTextColor`）**
> - **已修正 — 平板橫向時更新彈窗正文文字消失**：v0.1.9 的 `DialogBox.onMeasure` 給捲動正文 `height=0, weight=1` 並在測量中反覆改寫 `lp.weight`/`lp.height`，在高度較小的橫向視窗裡捲動區塌縮為 0 px。現在捲動正文是 `CappedScrollView`（weight 0 · `WRAP_CONTENT`，測量中不改 LayoutParams）；`DialogBox` 先按自然高度測量固定區域（內距+標題+錯誤列+按鈕列），再把預算（可用高度的 85% 或視窗高度，`DialogFit.measureCapPx`）減去固定區域後的餘量用 `DialogFit.scrollMaxHeightPx` 交給捲動區（無餘量時保留 72dp 下限，絕不 0 px）。
> - **文字恆不透明 · 旋轉重測**：`trackDialogText` 透過 `dialogTextColor`（`ink | 0xFF000000`）著色，在淺色（#FFFFFF/#EEF2F7）和深色（#101010/#1E2024）對話框表面上對比度均達 AA ≥ 4.5:1；旋轉後 `resizeActiveDialog` 設定新寬度並對裝飾視圖呼叫 `requestLayout()`，按新寬度與新預算重新計算捲動上限。
> - **驗證**：`sh tests/run-tests.sh`（**3228 項檢查**）、`zipalign -c 4`、`apksigner verify`（v3-only 原金鑰）、`aapt dump badging`（versionCode 20，8 個權限）。APK `NextStop-0.1.10.apk`（564,379 位元組 · SHA-256 `88dcc073…848e1e`）。
> - **上一版（v0.1.9，versionCode 19）**：鍵盤(IME)內距 · 對話框 85% 高度上限（`DialogFit`·`DialogBox`）· `parsePreMinutes` · `NOTI_PRE_ID` · 捷徑指南名稱。
> **v0.1.9 — 實際使用介面與錯誤全面稽核：鍵盤(IME)內距（`DialogFit.frameBottomPadding`）· 對話框 85% 高度上限（`DialogFit`·`DialogBox`）· N 分鐘前範圍驗證（`parsePreMinutes`）· 清理過期的提前提醒（`NOTI_PRE_ID`）· 快捷指令指南名稱**
> - **實用改進 — 鍵盤不再遮住輸入框**：Android 11+ edge-to-edge 依 `WindowInsets.Type.ime()` 內距留出底部，鍵盤彈出時隱藏懸浮底部列；`MainActivity` 新增 `adjustResize`。
> - **四個對話框統一為 85% 高度上限 + 可捲動正文 + 底部按鈕固定（`DialogFit`, `MainActivity.DialogBox`）**：別名、JSON 備份還原、資訊對話框的按鈕不再被內容或鍵盤擠出畫面，移除路線對話框的 `heightPixels * 0.86`。`SOFT_INPUT_ADJUST_RESIZE | SOFT_INPUT_STATE_HIDDEN`，旋轉時重新計算視窗寬度（`resizeActiveDialog`）。
> - **稽核發現並修正的問題**：N 分鐘前儲存把 0→1、31+→30 並靜默重存空值 → 以 `AlightSettings.parsePreMinutes`（ASCII 1~30）拒絕並提示；編輯路線清空預估時間變成 20 分鐘 → 保留原值；編輯路線把 `alertBefore` 歸零 → 保留；到達提醒後提前提醒通知殘留 → 清理（`NOTI_PRE_ID`, `clearNotifications`）；快捷指令 5 步指南改用 iOS 實際韓文名稱（`자동화`·`도착`·`URL의 내용 가져오기`·`실행 전에 묻기`→`묻지 않음`）；無別名時隱藏 [별칭 지우기]；更新按鈕顯示目前步驟。
> - **驗證**：`sh tests/run-tests.sh`（JVM + 真實通訊端 + 本地 HTTP 樁，**3154 項檢查**）、`zipalign -c 4`、`apksigner verify`（v3-only 原金鑰）、`aapt dump badging`（versionCode 19，8 個權限）。6 種語言 README（韓語優先）。APK `NextStop-0.1.9.apk`（564,379 bytes · SHA-256 `91e982ae…749e3`）。
> - **先前版本（v0.1.8, versionCode 18）**：基於 SHA-256 內容指紋的備份變更偵測（`backupSignature`）· HTML5 數字字元參照解碼（`decodeNumericRefs`）· 對話框地區晶片 TalkBack 狀態（`styleDialogChip`）· 17~18 位輸入提示。
> **v0.1.8 — 基於 SHA-256 內容指紋的備份變更偵測（`backupSignature`）· HTML5 數字字元參照解碼（`decodeNumericRefs`）· 對話框地區晶片 TalkBack 狀態（`styleDialogChip`）· 17~18 位輸入提示**
> - **實用改進 — 基於 SHA-256 內容指紋的備份變更偵測（`BackupCodec.backupSignature`、`BackupStamp`）**：最後一次 JSON 備份記錄匯出內容的 64 位十六進位 SHA-256 指紋，即使路線/收藏/最近/別名的數量不變，只要備註、站點、收藏狀態或別名內容改變，卡片列就會變為 `이후 변경됨 — 다시 백업하세요`。沒有指紋的 v0.1.5~v0.1.7 五欄位紀錄仍按數量規則比較。
> - **深度稽核修正（重現 + 回歸測試）**：`AppUpdater.parseReleaseMetaTag` 現在解碼屬性值中的 HTML5 數字字元參照（`decodeNumericRefs`），`href="/releases&#47;tag&#47;v0.1.8"`、`rel="canon&#105;cal"` 依 HTML5 解析（`&#0;`、代理項、`> 0x10FFFF` → `U+FFFD`；C1 0x80–0x9F → windows-1252；單遍）。`MainActivity.styleDialogChip` 切換地區晶片時同步更新 TalkBack 選取狀態（`setSelected` + `contentDescription`）。`BackupFiles.suggestedName` 將 17~18 位 epoch 限制到 `MAX_AT_MS`，預計時間 / N分鐘前輸入框對 17~18 位非法輸入給出提示而不是靜默忽略。
> - **驗證**：`sh tests/run-tests.sh`（JVM + 真實通訊端 + 本地 HTTP 樁，**3071 項檢查**）、`zipalign -c 4`、`apksigner verify`（v3-only 原金鑰）、`aapt dump badging`（versionCode 18，8 個權限）。6 種語言 README（韓語優先）。
> - **先前版本（v0.1.7，versionCode 17）**：下車提醒狀態徽章（`badgeWarning`）· 選擇晶片無障礙（`a11y_chip_selected`）· HTML5 標籤開啟狀態（`isAsciiAlpha`）· 僅 ASCII 的大小寫比較（`asciiEqualsIgnoreCase`）。**先前版本（v0.1.6，versionCode 16）**：HTML5 多詞元 `rel`（`relHasCanonical`）· 到達通知測試預覽（`previewLine`/`testOutcome`）· 返回時重新繪製（`needsResumeRender`）。**先前版本（v0.1.5，versionCode 15）**：`attrStep` · U+2028/U+2029 · `Lang.format` · `BackupStamp`。
> **v0.1.7 — 下車提醒狀態徽章（`badgeWarning`）· 選擇晶片無障礙（`a11y_chip_selected`）· HTML5 標籤開啟狀態（`isAsciiAlpha`）· 完整 HTML5 標籤名 · 僅 ASCII 的大小寫比較（`asciiEqualsIgnoreCase`）**
> - **實用改進 — 下車提醒狀態徽章 + 選擇晶片無障礙（`AlertMode.badgeWarning`、`MainActivity.alertModeBadge`、`Lang` `a11y_chip_selected`）**：`ALERT ACTIONS`·`TEST` 卡片標題列顯示目前提醒方式徽章（`소리 + 진동` / `진동만` / `진동만 · 권한 없음` / `무음`），無聲或缺少通知權限時改為警告色；`choiceChip`（快速開始範圍·路線·公車篩選·選擇晶片）向 TalkBack 播報 `전체 (선택됨)` 這樣的選取狀態。
> - **深度稽核修正（重現 + 回歸測試）**：`AppUpdater.readHtmlTag` 依 HTML5 標籤開啟狀態處理，`<3 <link rel="canonical" …>`、`<<`、`< b` 等零散的 `<` 不再吞掉後面的 canonical 連結（`isAsciiAlpha`）；`parseReleaseMetaTag` 依到空白、`/`、`>` 為止的完整 HTML5 標籤名判斷 `<link`/`<meta`。標籤、屬性名、`rel` 與 meta `property`/`name` 比較統一為僅折疊 ASCII 的 `asciiEqualsIgnoreCase`，克耳文符號（U+212A）與土耳其 ı/İ 不再折疊成 `href`、`property`、`canonical`。屬性值內 `<!--`·`<![CDATA[`·`<?` 18 種、標籤開啟 9 種、標籤名/折疊 13 種均有回歸測試；並複核了 `TriggerServer` 的 U+2028/U+2029/C1/全形數字、`BackupStamp`、`BackupFiles` NOFOLLOW 與硬連結 `.part` 防護。
> - **驗證**：`sh tests/run-tests.sh`（JVM + 真實通訊端 + 本地 HTTP 樁，**3071 項檢查**）、`zipalign -c 4`、`apksigner verify`（v3-only 原金鑰）、`aapt dump badging`（versionCode 17，8 個權限）。6 種語言 README（韓語優先）。
> - **先前版本（v0.1.6，versionCode 16）**：HTML5 多詞元 `rel`（`relHasCanonical`）· 碼點標籤長度預算 · C1 控制字元 · 到達通知測試預覽（`previewLine`/`testOutcome`）· 返回時重新繪製（`needsResumeRender`）· TOCTOU 加固 · `MAX_AT_MS` 四位數年份上限。 **先前版本（v0.1.5，versionCode 15）**：HTML5 屬性狀態機（`attrStep`）· U+2028/U+2029 · `Lang.format` · `BackupStamp`。**先前版本（v0.1.4，versionCode 14）**：捷徑 URL 複製成功狀態強調（`CopyNote`）· 整體 150 ms 排空期限（`DRAIN_DEADLINE_MS`）· 0 位元組流 64 次攔截（`HTML_ZERO_READ_LIMIT`）。**先前版本（v0.1.3，versionCode 13）**：`SafePrefs` · APK 符號連結防護 · `REQUEST_DEADLINE_MS` 5 秒期限 · `CountdownNote`。**先前版本（v0.1.2，versionCode 12）**：`AlertMode` · Host/Origin 403 · HTML5 `--!>` 註解。**先前版本（v0.1.1）**：捷徑設定檢查（`ShortcutCheck`）· 短區間預先提醒在出發後立刻響的問題修正。

## 分頁與區段

| 分頁 | 區段 | 功能 |
| --- | --- | --- |
| **捷運** | `RIDE` · `LINE` · `STATION` | **快速開始**（最近搭乘 · ★收藏 · 預設，一鍵開始 · ↔反向 · **✎ 暱稱**，**快速搜尋·篩選**（暱稱·車站部分符合，全部/★收藏/最近）），**一鍵通勤**（`CommuteShortcuts`：上班·下班·回家暱稱優先 → ★收藏 → 最近，最多 2 個一鍵開始），**最近下車提醒紀錄**（`HistoryText`：路線名·完成時間·耗時摘要，最多 10 筆僅本機，單筆刪除/全部清除，含 JSON 備份），進行中的倒數（剩餘時間、站數、**預計抵達 HH:MM**、**±1 分鐘/±2 分鐘 → −1/+1/+5 分鐘微調 · 實測平均套用 · 到達時間複製**、暫停/繼續/取消），7 條路線 / 166 個車站：釜山地鐵 1~4 號線、東海線（釜田–太和江）、釜山–金海輕軌、梁山線（老圃–北亭，**2026-12-31 開通預定**，2 號線梁山中央延伸段也標示開通預定）。先點上車站再點目的站，[↔ 交換出發/抵達]，**路線平均速度·轉乘站提示**，支援全路線車站搜尋。 |
| **公車** | `MY ROUTES` · `CURATED` · `REALTIME API` | 我的路線（新增/編輯/刪除、持久保存、防止重複、**我的路線搜尋**（路線號碼·車站·類型·備註部分符合）），15 條精選路線 + 篩選 **全部 / 釜山 / 梁山 / 城際** + **路線號碼·站名搜尋**（2026-12-26 查證，包括老圃 → 通度寺新坪/石溪城際客運，以及老圃↔梁山市区無直達城際客運的說明），僅 10 條往返市區公車有 **[↔ 反向]**，公共資料入口 API 金鑰保存入口（即時查詢尚未接入），**JSON 備份·還原**（備份複製·貼上還原·**匯出到檔案·從檔案匯入**（SAF，無額外權限，上限 4MB）·合併/覆蓋·schema 1·上限 2MB·詳細錯誤提示）。 |
| **連結與設定** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` · `APP` | iPhone 捷徑 Webhook 伺服器（連接埠 + 每次安裝的隨機權杖 + 可複製 URL + **捷徑 URL 助手**（快速下車站·提前提醒選擇 → 完整 URL 預覽與複製） + 5 步韓文指南，顯示啟動失敗原因）、影片暫停 / 震動與彈窗 / **抵達震動模式**（標準·強·長·短） / **提醒聲音** / 提前提醒（1~2 站或 N 分鐘前）、`[下車提醒 + 暫停影片測試]`、GPS 狀態（無 GPS 裝置自動鎖定）、自動/淺色/深色主題、兩個 Liquid Glass 透明度滑桿（底欄與卡片 0~100%）、5 種啟動圖示、**電池最佳化·背景限制檢查卡片**（`BatteryGuide`：允許/省電/受限狀態，開啟允許畫面），應用內更新（GitHub `WaraGe/NextStop`，SHA-256 校驗）、**應用資訊 · 診斷**（版本·8 項權限·166 站·15 條路線·我的路線數 **摘要徽章**）。 |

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
sh tests/run-tests.sh      # 桌面 JVM 單元測試（3228 項檢查）
```

簽章（僅 APK Signature Scheme v3，minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

發行用 keystore 位於倉庫之外 `/workspace/nextstop-keystore/`（切勿提交 `*.jks` 或 `keystore.env`）。
憑證 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

## 專案結構

```
AndroidManifest.xml        package dev.warage.nextstop · 5 個 <activity-alias> 啟動圖示
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3 分頁 Liquid Glass 介面（快速開始搜尋 · 反向 · 抵達時刻 · 公車搜尋 · 提醒聲音 · 捷徑 URL 助手 · SAF 備份檔案 v0.0.9 · 應用資訊摘要徽章 · 對話框調色盤即時重繪 v0.1.0） · shortcut URL copy highlight v0.1.4 · v0.1.7 alertModeBadge header badge + choiceChip a11y
  QuickFilter.java         最近·收藏區間（暱稱·車站·路線）與儲存路線（號碼·車站·備註）快速搜尋·範圍篩選 — 純 Java（v0.0.8）
  NextStopService.java     前景服務：TriggerServer + RideCountdown + GPS 狀態（單調 elapsedRealtime）
  AlightRunner.java        暫停媒體 + 震動（可選模式）+ 通知 + 應用內事件（聲音/靜音頻道）
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 臨時音訊焦點回退 + isMusicActive
  MetroData.java           釜山/梁山城市軌道路線·車站·各路線速度·轉乘提示（gen_metro.py 產生）
  BusData.java             釜山/梁山/城際精選公車路線 + 搜尋（v0.0.3）
  BusRoute/RouteCodec/RouteStore.java  模型（反向副本）、百分比編碼、損壞復原儲存
  RideBook.java            最近搭乘 · ★收藏 · 通勤預設 · 區間暱稱 · 備份匯入（v0.0.2，v0.0.3~v0.0.6 加強）
  BackupCodec.java         JSON 備份·還原編解碼（我的路線·乘車·暱稱，schema 1，合併/覆蓋，僅最上層成員·深度 64 v0.0.9，嚴格 \uXXXX·冪等匯出 v0.1.0）— 純 Java（v0.0.6） · v0.1.5 U+2028/U+2029 cleanup · strict ASCII string numbers
  BackupFiles.java         SAF 備份檔案匯出/匯入助手（建議檔名·4MB 上限·嚴格 UTF-8）— 純 Java（v0.0.9） · v0.1.2 symlink/0-byte-stream guard · v0.1.4 NOFOLLOW_LINKS open
  AppSummary.java          應用資訊·診斷一行摘要徽章與備份匯出摘要文案 — 純 Java（v0.1.0）
  ShortcutCheck.java       捷徑 Webhook 設定檢查（伺服器·權杖·區域網路位址·通知權限 4/4 徽章、提示框與解決辦法）— 純 Java（v0.1.1）
  AlertMode.java           抵達提醒狀態一行（聲音+震動 / 僅震動 / 關閉聲音 / 靜音 / 無權限）— 純 Java（v0.1.2） · v0.1.7 badgeWarning header badge
  CountdownNote.java       乘車中時間修正一行與依修正總時間計算的進度 — 純 Java（v0.1.3）
  CopyNote.java            捷徑 URL 複製成功狀態強調（`✓ URL 복사됨 · 位址 · 標籤 · 預先提醒`、`✓ 복사됨` 按鈕、檢查卡片提示）— 純 Java（v0.1.4）
  BackupStamp.java         最後 JSON 備份時刻·當時數量一行（備份卡片說明、相同/之後變更）與儲存編碼 — 純 Java（v0.1.5）
  SafePrefs.java           從 getAll() 快照依型別讀取的 SharedPreferences 輔助類別 — 純 Java（v0.1.3）
  VibrationChoice.java     抵達震動模式 4 種（標準·強·長·短）— 純 Java（v0.0.4）
  ClockText.java           預計抵達時刻 HH:MM（v0.0.2）
  RideCountdown.java       倒數狀態機（提前提醒 / 下車 / 暫停 / 取消，暫停中不產生事件）
  TriggerServer/UrlBuilder.java  本地 HTTP Webhook + URL 轉義（16 連線上線 503、MessageDigest.isEqual） · v0.1.2 Host/Origin 403 · TE 400 · `Connection: close` drain · v0.1.3 `REQUEST_DEADLINE_MS` 5s deadline · async 503 reject · v0.1.4 DRAIN_DEADLINE_MS total drain · 503 reject tracking · ASCII hex · v0.1.5 U+2028/U+2029 label cleanup
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  純 Java 核心（單元測試）
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  共用 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  應用內更新（GitHub Releases + SHA-256，canonical/og:url 標籤優先、嚴格 sha256sum 解析、損壞·過舊 APK 清理 v0.0.8、拒絕被預算截斷的標籤 v0.0.9，\uXXXX 四位校驗·NextStop- 前綴清理 v0.1.0） · v0.1.2 HTML5 6-state comments `--!>` · CDATA `]]>` · DOCTYPE quotes · v0.1.3 symlink guards (isIntactApk · cleanupStaleApks · storeVerifiedApk · UpdateProvider) · v0.1.4 HTML_ZERO_READ_LIMIT zero-read stop · closed-quote prevSig · v0.1.5 attrStep HTML5 attribute state machine · linked updates dir refused · v0.1.7 HTML5 tag open/end tag open (isAsciiAlpha) · full tag name · asciiEqualsIgnoreCase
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

v0.1.10 未在實機驗證的內容：**平板橫向時更新彈窗的實際渲染**（`CappedScrollView` 捲動高度與捲動）、旋轉時 `requestLayout` 重新測量的體驗、`dialogTextColor` 不透明文字的渲染。v0.1.9 未在實機驗證的內容：**鍵盤(IME)內距、底部列隱藏與 `adjustResize` 體驗**、對話框 85% 高度上限、旋轉時視窗寬度重算與 `SOFT_INPUT_ADJUST_RESIZE`/`STATE_HIDDEN` 渲染、到達提醒後提前提醒通知的清理。 v0.1.8 未在實機驗證的內容：**基於指紋的備份變更偵測**（`BackupStamp`·`backupSignature` 卡片列的實際切換）、**HTML5 數字字元參照解碼**（真實 GitHub 發行頁 HTML 的 `&#47;` 連結）、切換對話框地區晶片後的 TalkBack 選取狀態、17~18 位輸入錯誤提示的顯示。 v0.1.7 未在實機驗證的內容：**卡片標題列提醒徽章**（`AlertMode.badgeWarning`·`alertModeBadge` 渲染與警告色）、**選擇晶片的 TalkBack 朗讀**（`a11y_chip_selected`）、真實 GitHub 發行頁 HTML 的標籤開啟與標籤名邊界。v0.1.6 未在實機驗證的內容：**到達通知測試預覽**（`AlertMode.previewLine`·`testOutcome` 渲染）、從其他應用返回時的重繪（`needsResumeRender`）與通知開關即時刷新、Android 實機 `UpdateProvider.openFile` 的 `O_NOFOLLOW`·`S_ISREG` 路徑（僅原始碼契約測試）、真實 GitHub 發行 HTML 的多詞元 `rel`。v0.1.5 未在實機驗證的內容：**最後 JSON 備份一行**（`BackupStamp` — 卡片說明的實際渲染與真實剪貼簿成功/失敗）、真實 Android 裝置上的連結 `cache/updates` 拒絕、真實 GitHub 發行 HTML 的屬性邊界（`attrStep`）。v0.1.4 未在實機驗證的內容：**捷徑 URL 複製成功狀態強調**（`CopyNote` — `✓ 복사됨` 按鈕、狀態列、檢查卡片提示的實際渲染與剪貼簿寫入）、在真實 Wi-Fi 下用戶端持續滴位元組時 150 ms 後伺服器槽位是否釋放與 503 拒絕通訊端清理、Android 上的 `LinkOption.NOFOLLOW_LINKS` 開啟、真實 GitHub 發行 HTML 的引號邊界。沿用先前版本的局限：**乘車中時間修正一行**（`CountdownNote`）與修正後進度條的實際渲染（文案與計算僅 JVM 測試與原始碼契約測試）、在真實裝置與檔案系統上的**符號連結拒絕**（`isIntactApk`、`cleanupStaleApks`、`storeVerifiedApk`、`UpdateProvider` — 僅本機 JVM 檔案系統測試；Android `UpdateProvider` 僅原始碼契約測試）、真實 Wi-Fi 下 **slowloris 與超載 503 拒絕**的體驗（僅本機通訊端測試）、在 OPPO Pad Mini（OPD2515）等實機上的安裝執行與倒數卡片實際版面（360dp 預算與文案僅 JVM 單元測試）、真實 iPhone 捷徑或其他網頁觸發的 Host/Origin 403 拒絕、SAF 檔案選擇介面、真實 GitHub 發行 HTML、真實影片應用程式的媒體暫停/無聲通知頻道/震動模式，以及公共資料入口的即時到達 API（僅提供金鑰保存鉤子）。

## 授權

GPL-3.0-only。見 `LICENSE` 與 `THIRD_PARTY_NOTICES.md`。
