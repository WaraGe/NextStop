<div align="center">

# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [ไทย](README.th.md)

在釜山或梁山搭車時，NextStop 會在下車前暫停影片，並以震動和彈出通知提醒你。

[v1.0.0 發行說明](docs/releases/v1.0.0.md) · [v0.1.43 發行說明](docs/releases/v0.1.43.md) · [最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [更新紀錄](CHANGELOG.md) · [v0.1.42 發行說明](docs/releases/v0.1.42.md) · [v0.1.41 發行說明](docs/releases/v0.1.41.md) · [v0.1.40 發行說明](docs/releases/v0.1.40.md) · [v0.1.39 發行說明](docs/releases/v0.1.39.md) · [v0.1.38 發行說明](docs/releases/v0.1.38.md) · [v0.1.37 發行說明](docs/releases/v0.1.37.md) · [v0.1.36 發行說明](docs/releases/v0.1.36.md) · [v0.1.35 發行說明](docs/releases/v0.1.35.md) · [v0.1.34 發行說明](docs/releases/v0.1.34.md) · [v0.1.33 發行說明](docs/releases/v0.1.33.md) · [v0.1.32 發行說明](docs/releases/v0.1.32.md) · [v0.1.31 發行說明](docs/releases/v0.1.31.md) · [v0.1.30 發行說明](docs/releases/v0.1.30.md) · [v0.1.29 發行說明](docs/releases/v0.1.29.md) · [v0.1.28 發行說明](docs/releases/v0.1.28.md) · [v0.1.27 發行說明](docs/releases/v0.1.27.md) · [v0.1.26 發行說明](docs/releases/v0.1.26.md) · [v0.1.25 發行說明](docs/releases/v0.1.25.md) · [v0.1.24 發行說明](docs/releases/v0.1.24.md) · [v0.1.23 發行說明](docs/releases/v0.1.23.md) · [v0.1.22 發行說明](docs/releases/v0.1.22.md) · [v0.1.21 發行說明](docs/releases/v0.1.21.md)

**v1.0.0** 是**最終穩定化正式版** —— 不新增功能，對全部程式碼、UI 與邏輯做最後一次稽核並修正三處：① 儲存空間清理掃描不再在 512 項處靜默截斷，只統計候選殘留（`UpdateStorage.scanResult` · `ScanResult`），超過上限時優先檢查最舊的項目（`entryMtimeNoFollow`），被截斷時卡片、TalkBack 與診斷報告會標註 `· 512건까지만 검사(오래된 것 우선)`（`truncatedNote` · 5 參數 `spaceLine`）；② 診斷報告新增待安裝 APK 的安裝攔截原因行（`InstallCheck.blockReportLine` · `shortLabel` · `DiagnosticLog.Report.pendingBlock`）；③ 備份上限的標註改為十進位位元組與字元數（`BackupFiles.limitLabel` → `4.19 MB` · `BackupCodec.limitLabel` → `2,097,152자`）。`versionName 1.0.0` · `versionCode 54` · 同樣 8 個權限。回歸測試 5970 項通過。

**v0.1.43** 在安裝器開啟前攔住**無法安裝**的待安裝 APK — 簽章不符、降級、套件名稱不符，以及 `minSdk` 高於本機或 `versionCode` 與已安裝應用相同，全部合併為一個判斷（`InstallCheck.pendingBlock`），更新卡片與更新彈窗把 [安裝] 換成停用的 **無法安裝** 按鈕、連到確認視窗的 [刪除檔案] 捷徑按鈕，以及原因和刪除提示（此前只有卡片警告，安裝視窗仍會開啟）。**安裝狀態**快取改為依 `versionCode|lastUpdateTime` 戳記管理（`InstallCheck.installedStamp` · `installedStateStale` · `UpdateCenter.noteInstalledState`/`refreshInstalledState`），只有從安裝頁返回後套件真的改變時才清空簽章、versionCode 與待安裝 APK 快取。一次性 [復原] 保管改為純 Java **`UndoStash`** 持有器，並以單元測試固定一次性消費與「新紀錄阻擋」規則。點按分類標籤或 [紀錄摘要] 捷徑按鈕後，TalkBack 焦點移到重建的標籤並捲動到可見區域（`focusChipView` · `pendingChipFocusTag`），捷徑按鈕朗讀 `套用篩選：…`（`a11y_filter_shortcut`）。**診斷報告**新增 `待安裝 APK 資訊 · versionCode … · minSdk …`（`pendingMetaInfoLine`）、安裝前提示與儲存空間清理一列。深度稽核修正了被阻擋卡片上的空操作列、依與實際檢查檔案不同的檔案生成的原因、重複的提前提示以及清空失敗後殘留的舊保管。回歸測試 5894 項通過。

**v0.1.42** 加入**儲存空間清理提示** — 以十進位 `KB`·`MB` 顯示已下載的更新檔案與舊的 `.idsig`/`.part` 殘留佔用，並提供一鍵[清理舊檔案]（`UpdateStorage` · NOFOLLOW · 目錄安全）。安全連線（TLS）失敗從「其他失敗」分出獨立的類別標籤與計數（`FILTER_TLS="tls"` · 檢查 8 鍵 · 下載 10 鍵 · `ACTION_TLS`），再次點按已選取的類別標籤會清除回「全部」（`toggleClassFilter` · `isCategoryFilter` · `isClassFilter`），[紀錄摘要] 捷徑按鈕在只剩 1 個位置時優先給較近的失敗一側，位置 ≥2 時交替分配檢查與下載（`summaryFilterShortcuts` · `SummaryShortcut` · `summaryCategoryLine` 隱藏 0 筆分類）。當待安裝 APK 的 `minSdk` 高於本機或 `versionCode` 與已安裝應用相同時，會在安裝前提前提示（`pendingCompatNotice`），成功詳情新增 `待安裝 APK 資訊 · versionCode … · minSdk …` 一列（`pendingMetaInfoLine` · 9 參 `detailMessage`）。深度稽核修正了 `nextAction(String)` 依 400 字詳情分類、優先顯示所選失敗分類的下一步（`categoryNextAction`），並快取已安裝 `versionCode` 查詢（`installedVersionCodeCache`）。

**v0.1.41** 會在重新開啟應用程式後記住檢查與下載紀錄的篩選選擇（`update_history_filter` · `download_history_filter` · `migrateStoredFilter` · `cleanUpdateFilterPrefs` — 啟動時清理並遷移一次，包括舊的 `download_filter` 值），檢查紀錄達 6 筆以上時折疊為最新 5 筆並提供 [顯示更多]（`COLLAPSED_VISIBLE_RECORDS` · `visibleRecords`），在 [紀錄摘要] 加入所選篩選狀態列（已選篩選：… · `filterStateLine`）和失敗分類捷徑按鈕（最多 2 個、總按鈕不超過 6 個 · `visibleCategoryFilters` · `filterShortcutLabel`），[分享診斷] 首行也寫入實際生效的篩選，且 [復原] 確認視窗在主題·語言切換等畫面重建後仍會保留（`undoDialogKind` · `canUndo` · `restoreUndoDialogAfterRecreate`）。深度稽核修正了重建後復原視窗消失、已消失分類的幽靈 `0` 狀態列、舊篩選遷移優先順序與 0 筆分類捷徑按鈕。

**v0.1.40** 新增**清空紀錄後一次性 [復原] 確認視窗**（[復原]/[關閉] · 靜態 volatile 暫存 · `CHECK_HISTORY_LOCK` · `undoClearCheckHistory`/`undoClearDownloadHistory`）、**[紀錄摘要] 失敗分類列**（`summaryCategoryLine` — 僅顯示 1 筆以上的分類）、**HTTP 5xx · 4xx · 攔截專用下一步與分類名稱標籤**（`ACTION_HTTP_5XX` · `ACTION_HTTP_4XX` · `ACTION_BLOCKED` · `failureLabelWithClass` · 400 字詳情分類）、**安裝前相容性檢查**（`InstallCheck` · `installCompatibility` · `InstallArchiveCache` · `pendingInstallArchive` — 共用一次封存讀取）以及**下載紀錄 10 筆預設摺疊為最新 5 筆 + [查看更多]**（`COLLAPSED_VISIBLE_RECORDS`）。深度稽核修正了 400 字詳情分類遺漏、清空/復原競態、旋轉遺失暫存、重複讀取封存、鍵衝突與被攔截的安裝仍開啟安裝器。

**v0.1.39** 把檢查紀錄保留到 **最近 10 筆**（`MAX_RECORDS` 10 · `MAX_RAW_CHARS` 16,384 · drop-oldest），並新增 **檢查紀錄失敗分類篩選** — `全部 · 成功 · HTTP 403 · HTTP 5xx · 逾時 · 離線 · 其他失敗`（`UpdateHistory.failureClassOf` · `visibleFilters` · `effectiveFilter` — 只繪製有紀錄的分類與選中的晶片，消失的分類回到全部，空紀錄不顯示分類晶片）。**[分享診斷]** 標題下新增 **下載失敗分類** 與成功率趨勢一行（`categoryCountsLine` · `diagShareDownloadLine`）。待裝 APK 的中繼資料以 **`PendingMetaCache`** 記住並與簽章快取共用一次封存讀取（`readPendingArchive`）；**[紀錄摘要]** 對話框即使在 5 個縱向按鈕時也限制內文最大高度並捲動（`DialogFit.boxCapPx` — 捲動上限），不會把按鈕擠出畫面。深度稽核修正了分享標題中消失的分類篩選、超出 10 筆視窗的統計、空紀錄的孤立晶片、暫時讀取失敗的中繼資料快取、5 按鈕對話框按鈕被裁切，以及超過 `MAX_RAW_CHARS` 時整段紀錄被捨棄的問題。

**v0.1.38** 把下載紀錄保留到 **最近 10 筆**（相容舊的 3 筆資料；`MAX_RAW_CHARS` 16,384），並把下載篩選晶片擴展為 **依失敗分類篩選** — `全部 · 成功 · HTTP 403 · HTTP 5xx · 逾時 · 校驗不符 · 校驗檔損壞 · 儲存空間不足 · 其他失敗`（`DownloadHistory.failureClassOf` · `visibleFilters` · `effectiveFilter` — 只顯示非零分類與目前選取的晶片，消失的分類回到全部，`[重新下載]` 只出現在最新失敗上）。**[記錄摘要]** 對話框提供 `[複製]` · `[清空檢查紀錄]` · `[清空下載紀錄]`（附數量確認框 · `showGlassDialogExtras`） · `[分享]` · `[確定]`，並顯示 **成功率趨勢**（`成功率趨勢 · 之前 N 次 P% → 最新 1 次 Q% (上升/下降/持平)` · `checkTrendLine`）。剩餘時間改為依 **最近 4 秒** 區間的速度計算（`UpdateProgress.EtaWindow` · `ETA_WINDOW_MS = 4,000` · `nowElapsedMs` 計入停頓時間），待安裝 APK 的簽名金鑰指紋與比對狀態用 **`SignerCache`** 依路徑 · 大小 · 修改時間記住（空指紋不快取 · NOFOLLOW · `pendingSignerInfo`）。深度稽核修正了分類篩選消失後隱藏新紀錄、舊 `failure` 篩選偏好、舊失敗仍顯示 `[重新下載]`、同一毫秒校驗失敗未比較 SHA、快取空簽名指紋以及每次渲染讀取兩次封存的問題。

**v0.1.37** 在下載時顯示 **依平均速度的剩餘時間**（`44% · 621.00 KB / 1.41 MB · 剩餘約 3 秒` — 不足 1 秒、已完成、chunked、超過 1 小時或重試時省略；`UpdateProgress.etaSeconds`、`etaText`），**[刪除檔案]** 會先用確認視窗（`DownloadHistory.deleteConfirmBody` — 檔名、十進位大小、SHA-256 前 12 位、警告）再問一次。成功詳情加上 **待安裝 APK 簽章金鑰列**（`signerLine`），待安裝 APK 透過 `ShaMatchCache` 重新核對 SHA-256（NOFOLLOW），不符就刪除。下載紀錄加上依結果的 **次數列**（`成功 1 · 取消 1 · 失敗 1 · 校驗檔損壞 ×1`，`countsLine`）；檢查與下載紀錄都達到 3 筆以上時以 **[展開紀錄]** / **[收起紀錄]** 收起（診斷按鈕留在收起之外），**[記錄摘要]** 對話框（`[複製]`、`[分享]`）彙整成功率、平均 ms 與最新失敗。診斷報告增加 `download counts:` 列，分享標題帶上下載統計；深度稽核修正了待安裝 APK 未複核 SHA-256、routes/rides prefs 未加保護、NextStopService/ThemePreference 的 `edit()` 未加保護。

**v0.1.36** 把校驗失敗細分為 **API 摘要不匹配**、**校驗碼不匹配** 與 **校驗檔損壞**（`parseSha256Asset` 原因 `len65`/`name`/`two`/`empty`/`format` · `shaApiSummaryLine` · `shaAssetSummaryLine`），分塊下載從開始就顯示十進位接收大小（`0 B received · checking total size`）而不是百分比。已下載更新卡片新增檔案摘要（`DownloadHistory.pendingSummary`）與 **[刪除檔案]**（`UpdateCenter.deletePendingApk` — 下載中拒絕 · 符號連結 NOFOLLOW 安全），有待安裝 APK 時成功紀錄也可點開 `[複製]` · `[關閉]` · `[刪除檔案]` 詳情。`DownloadHistory.wholeElapsed` 拒絕 `1e3`、`1.9` 這類指數/小數並攔截空時間列；深度稽核修正了跟隨符號連結的待安裝 APK 讀取、刪除與下載開始的競態、TriggerServer HEAD 408 正文、執行緒啟動失敗槽位洩漏和 NextStopService `getAll()` 保護。

**v0.1.35** 為下載紀錄加入**長按失敗列複製**與**詳情對話框 [複製]**，並新增**下載統計**一行（成功率 · 平均耗時 ms）以及**校驗碼與完整性失敗的 SHA 前綴摘要**（`SHA 期望 01234567… · 實際 fedcba98…`）——長按失敗的下載列會複製遮蔽權杖後的詳情正文（`Views.tapCaption` 長按、`detailRowA11y`、`copyDownloadDetail` 誠實的空值/成功/失敗提示），可重試的失敗詳情也提供 [複製]、[關閉]、[重新下載] 的縱向按鈕列（`showGlassDialog` 9 參數）。`DownloadHistory.statsLine`（`最近 3 次中成功 1 次（33%）· 平均 965 ms`）顯示在下載紀錄標題下，診斷報告加入 `download stats:` 行，校驗碼/完整性失敗只顯示期望與實際 SHA 的前 8 位十六進位並僅儲存 16 位（`cleanSha`、`shaPrefix`、`shaSummaryLine`、`AppUpdater` `shaOut`、`UpdateCenter`）。深度稽核修正了被拒絕的 HEAD 回應仍帶正文的缺陷，並把 `TriggerServer` 的 listen backlog 從 8 提高到 128，消除 28 個並發用戶端逾時的偶發失敗。

**v0.1.34** 為下載紀錄加入**下載失敗詳情對話框與 [重新下載]**，並把進度列改為 **TalkBack polite live region** — 點擊失敗的下載列（48 dp `Views.tapCaption`）會顯示遮蔽權杖後的完整原因（最多 200 字）、時間、耗時 ms、分類與下一步（`DownloadHistory.isFailure`、`detailTitle`、`detailMessage`、`detailA11y`、`nextAction`），若該失敗可重試且仍有新版本，則 **[重新下載]/[關閉]** 會重新檢查並下載同一版本（`retryable`、`startRedownload` → `checkThenDownload`）。進度列只在**朗讀分段**（`UpdateProgress.announceBucket` — 已知總大小時每 10%，未知時每十進位 1 MB）或階段（`announceKey`）變化時改寫說明，TalkBack 不再每 64 KB 讀一次。交叉補丁：下載耗時改用單調時鐘（`UpdateProgress.elapsedMs`），延遲取消判定、工作執行緒清理與 `DOWNLOAD.complete()` 共用同一 `DL_LOCK`，下載紀錄的讀改寫由 `DOWNLOAD_HISTORY_LOCK` 保護。

**v0.1.33** 為更新卡片加入**下載紀錄（最近 3 筆）**，讓手風琴的**整個標題列**都可點按，並把進度條改為**十進位** KB/MB — `DownloadHistory` 結構化保存下載結果（成功、取消、失敗、儲存空間不足、SHA）以及嘗試次數、耗時 ms 與失敗分類，並提供全部/成功/失敗篩選標籤（`전체 3` 數量徽章）、`[받기 이력 비우기]` 確認對話框與診斷報告中的 `download history` 區塊（篩選儲存在 `download_filter`，空紀錄渲染時不會覆寫）。`Views.disclosure` 與設定分組的箭頭不接收點擊或焦點並填滿列高，箭頭、下方空白與標題皆可切換（TalkBack 只讀一個節點）；`UpdateProgress.barState`、純色 `Views.SliderTrack` 橫條、十進位 `size`/`format` 與不可變 `DownloadProgress` 快照驅動進度。交叉修補修正了 `maskTokens` 把 `Authorization: Bearer ghp_…` 二次遮蔽成 `Bearer ******`（現為 `Bearer ***`）以及 1 字元標頭值洩漏，並修正了首次渲染取消按鈕順序與驗證後取消（`isDelivering` → `shouldOpenInstallAfterResult`）。NextStop 原本沒有 `?` 說明切換，故未替換。

**v0.1.32** 讓更新卡片的檢查紀錄可以**摺疊與展開**，點按失敗列可檢視**失敗詳情**——紀錄達 3 筆以上時只保留最新 1 筆，並以**[查看全部]**展開（`UpdateHistory.collapsible`、`visibleRecords`、`toggleLabel`），展開狀態保存在 `AccordionPrefs` 白名單內的 `ui` 偏好 **`open.update_history`**，重啟後仍保留。點按失敗列會用現有共用對話框顯示經過權杖遮蔽的**原始原因（最多 400 字，`MAX_DETAIL_CHARS`·`Record.detail`·`sanitizeDetail`）**、耗時 ms、分類與下一步行動，並提供**[複製]**按鈕。**[分享診斷]** 帶有主旨 **`NextStop v0.1.32 진단`**（`EXTRA_SUBJECT`）與頁首（`NextStop v0.1.32 업데이트 진단 · 필터 선택: … · 최근 성공률`，`diagShareBody`）；沒有可分享的應用時改為複製並提示 `공유 앱이 없어 복사했습니다`。`AppUpdater.storeVerifiedApk` 在 `mkdirs` 前拒絕符號連結快取目錄，`.part` 僅在一般檔案時刪除（`deletePart`），並與 `cleanupAfterVerified` 共用清理範圍，保留無關的 `*.part`。深度稽核修正了損壞偏好中未受保護的 `getAll()`（`intSetting`、`stringSetting`、`AlightRunner.prefText`、`Views.disclosure`、`LiquidGlassDrawable`、`GlassDock`）、`isSymlink` 的 fail-open，以及待安裝偏好寫入例外導致已驗證下載被判為失敗的問題。

**v0.1.31** 為應用內下載加入**重試進度提示（重試 1/2）與取消**——重試時進度列顯示 `重試 1/2`（`UpdateProgress.retryLabel`），下載期間卡片出現**[取消下載]**按鈕（`UpdateCenter.cancelDownload` 中斷工作執行緒：重試等待立即結束，正文傳輸在下一個區塊停止，只刪除 `.part` 並保留待安裝 APK）。檢查紀錄擴展到**最新 5 筆**（`MAX_RECORDS = 5`），失敗原因由 **`maskTokens`** 遮罩（冪等——GitHub 權杖、Authorization/X-Api-Key 標頭、Bearer 權杖、URL 憑證與祕密查詢參數），逾時原因附上檢查預算 **`시간 초과 (16초 예산)`**，整個下載受 **3 分鐘預算**（`DOWNLOAD_TOTAL_MS = 180000`）與奈秒精確的 `UpdateCheck.expired` 約束。`startCheck` 防止靜默自動檢查搶占手動回呼，`execute()`/`MAIN.post` 被拒絕時重設 `SingleFlight` 槽位。

**v0.1.30** 為應用內更新加入**下載重試（最多 3 次，800/1,600 ms）**與 `.part` 清理——`AppUpdater.downloadWithRetries` 在失敗後等待 800 ms → 1,600 ms 並以新的 `.part` 重試，宣告的 `Content-Length` 超過 64 MB 時在讀取前拒絕，正文短於宣告長度時以 `short read` 重試（ENOSPC 立即停止並顯示專屬提示）。檢查紀錄會儲存**耗時（`elapsedMs`）**並顯示在卡片列（`성공 · 12-29 17:40 · 1,200 ms`）與診斷報告；`.sha256` 資產改用**嚴格逐行解析**（`parseSha256File`——拒絕兩個不同的雜湊、檔名中的雜湊與 65-hex），`reconcileSha` 拒絕不一致。同時修正 `UpdateCheck` 時鐘減法溢位、`openFollowingRedirects` 通訊端洩漏以及 `Error` 後遺留的 `.part`。

**v0.1.29** 為更新紀錄的篩選標籤加上**數量徽章**，並用一行彙總近 3 次的成功率——標籤顯示 `전체 3` · `성공 2` · `실패 1`（`UpdateHistory.count` · `chipLabel`），紀錄下方顯示 `최근 3건 중 성공 2건 (67%)`（`summaryLine`）。更新檢查改由新的純 Java `UpdateCheck` 在 **16 秒總預算**（`TOTAL_MS = 16000`——首次 5 秒 + 暫停 1 秒 + 退回 10 秒）內完成，每一跳逾時按剩餘預算縮短（`hopTimeout`），防止按鈕連點（`if (updateBusy || updateChecking) return;`），檢查中的回呼**最多 4** 個（`MAX_QUEUED_CALLBACKS`）。交叉補丁：`UpdateHistory.httpStatus` 只辨識獨立單詞的 HTTP 狀態碼（拒絕 `myhttp 500`），HTTP 優先於離線和逾時分類，`isHostOnlyOffline` 僅把只含 GitHub 主機名的 DNS 失敗判為離線。同時修復損毀 prefs 寫入保護（`available` · `pendingApk`）、舊紀錄遮住 `[下一步]` 以及 `hopTimeout` 無條件進位溢位。

**v0.1.28** 為更新卡片的檢查記錄加入 **全部/成功/失敗 篩選標籤**，並新增 **[分享診斷]** 按鈕——記錄為 0 筆時標籤隱藏，所選篩選在旋轉後保留，清空記錄時回到全部（`UpdateHistory.FILTER_ALL` · `FILTER_SUCCESS` · `FILTER_FAILURE` · `filterLabel` · `filter` · `emptyFilterText`）。[分享診斷] 透過 `ACTION_SEND` text/plain 傳送已遮蔽的診斷報告（不新增權限），無法開啟分享視窗時改為複製到剪貼簿。`AppUpdater` 以 `parseDigestSha256` 只接受 `sha256:` 或 64 位十六進位摘要（拒絕 `sha512:`/`md5:`），並維持 JSON 巢狀上限 `MAX_DEPTH = 64`；`UpdateCenter.startCheck` 對失敗與成功路徑的 prefs 寫入都加上 `RuntimeException` 保護。

**v0.1.27** 將更新卡片的檢查紀錄接入**診斷日誌**，並為**每種失敗給出下一步** — 最近三次檢查會寫入 `DiagnosticLog` 報告（`update history`），並可用[複製診斷]按鈕直接複製（成功／失敗提示分開）。最後一次檢查失敗時，[下一步] 提示會依原因給出一行操作（`UpdateHistory.nextAction` — 離線 → 檢查網路連線 · HTTP 403 → 15 分鐘後重試或[開啟發行頁面] · 逾時 → 檢查連線後重試）。`AppUpdater` 將 `api.github.com` 下載路徑限定為本儲存庫的 `releases` 子路徑（`isAllowedReleasesApiPath`），把資源選擇綁定到發行版自身版本的精確 `NextStop-<ver>.apk` · `.apk.sha256`（`pickApkAsset` · `pickShaAsset`），並修正了錯誤文字清理（`cleanUpdateError`）、失敗後殘留的「已是最新版本」以及 `fallbackRelease` 標籤與下載規則的匹配。

**v0.1.26** 在更新卡片加入**3 行檢查紀錄** — 最近三次檢查的成功/失敗、時間，以及依**離線 · 逾時 · HTTP 403 · 回應格式錯誤**分類的失敗原因（`UpdateHistory`）。可用[清除紀錄]（確認視窗）清除，新版本或待裝 APK 變更時會清理舊的展開狀態（`update_notes_open` · `update_sha_open`）。`AppUpdater` 將 GitHub 發行下載路徑綁定為嚴格的 `<tag>/<asset>` 兩段（`v<ver>/NextStop-<ver>.apk` · `.apk.sha256`，`releaseDownloadPath`），並加入空剪貼簿拒絕、重試成功後清除殘留錯誤提示、檢查例外記錄 `last_ok=false`。深度審計把轉乘連接編輯改為依第一段鍵查找（`moveFirst` · `dropThirdFirst`），修正未來時間的等待恢復、阻止搭乘超過 6 小時的等待、恢復後重新拉起服務通知（`resumeTransferWait`）以及第 3 段等待的 TalkBack 文案。

**v0.1.25** 加入了**編輯轉乘連接**：用第一段的別名為連接命名（[✎ 名稱]）、用[上]/[下]調整順序、用[移除第 3 段]把 3 段連接縮成 2 段（`TransferLink.move`、`withoutThird`、`dropThird`，沿用 `Link.valid` 與 `put` 驗證）。更新卡片將[開啟發行頁面]獨立一行、[複製網址]·[分享]放在第二行，避免在 600dp、360dp 被截斷；待裝 APK 的 `SHA-256` 預設顯示短格式並可[查看完整 SHA-256]（`UpdateCenter.shaOpen`）。`AppUpdater` 僅允許本儲存庫的 `https://github.com/WaraGe/NextStop/releases/…` 頁面（`isAllowedReleasePageUrl`），驗證資源 `size` 上限（拒絕 0、負數與過大值，`isAllowedAssetSize`），`summarizeBody` 以線性掃描移除 `#`（`stripLeadingMarker`），防止邊界觸感時鐘回退溢位，並按行程快取已安裝簽章指紋。

**v0.1.24** 用**轉乘連接清單**（最多 8 個）管理轉乘連接，每個連接可串成 **3 段**（轉乘 2 次）路線（`TransferLink`）。清單卡片提供[開始]與[解除連接]，收藏區間可用[＋ 3 段: …]追加第三段。轉乘等待通知也顯示已過時間（`· 4 分鐘`，每 30 秒更新）。`AppUpdater` 將下載資源主機收窄為 `objects.githubusercontent.com` 與 `release-assets.githubusercontent.com` 精確匹配並套用 `DOWNLOAD_URL_MAX = 2048`，更新卡片新增簽章金鑰指紋與長發行說明的[更多]/[收起]。

**v0.1.23** 完善「轉乘等待」畫面：顯示**等待已過**時間（`환승 대기 N분째`，每 30 秒更新）與下一段摘要（別名、方向、站數、預計分鐘、提前提醒計畫）；`[환승 취소]` 第一次點擊會變成**取消確認**，須在 4 秒內再按一次（`TransferLink`）。等待狀態在重啟後恢復；水晶玻璃標籤列修正同格拖曳誤觸、多指與欄外放開，邊界震動限制為 45ms；`AppUpdater` 將重新導向、標籤與下載跳轉限制在本倉庫路徑。

**v0.1.22** 讓下車提醒的[再次搭乘]與最近下車紀錄中的[再次搭乘]沿用上一次乘車的 ±分鐘修正值作為預設；把兩個 ★收藏區間連結起來，第一段結束後進入「轉乘等待」狀態，醒目顯示下一條線路、方向與目的地，只有按下[確認搭乘]才會開始第二個計時器（等待時間不計入實測平均；`TransferLink` · `RideRestart`）。數字輸入框的草稿在重繪、重建後保留文字與錯誤提示（`NumericInput.Draft`），更新卡片顯示發行說明摘要、APK 大小（MB）與待安裝 APK 中繼資料。

**v0.1.21** 為提前提醒、轉乘站與下車提醒全部加上行程操作按鈕（[+5 分鐘] · [抵達完成] · [暫停/繼續]，下車提醒 [確認] · [再次搭乘]），新增未確認時再震動一次（預設關閉 · 10/20/30 秒 · 僅一次）與語音提示速度（0.8×/1.0×/1.3×）、簡短朗讀、依提醒類型開關。所有數字輸入框統一為：點擊用滾輪選擇器選取、−/+ 每次調整 1、數字鍵盤直接輸入；超出範圍的輸入立即以 `잘못된 값입니다 (허용 범위: …)` 拒絕（`Views.numberBox` · `NumericInput` · `AlertFollowUp`）。

**v0.1.20** 在行程通知上加入了**通知操作**按鈕（[+5 分鐘] · [抵達完成] · [暫停/繼續]），並在設定中加入了語音**試聽**與**僅耳機/藍牙時朗讀**（`VoiceRoute` · `VoiceAnnouncer`）——不新增權限，v0.1.19 的水晶玻璃標籤列與主數字首頁維持不變。

## 快速入門

選擇地鐵路線和起訖站，或儲存公車路線。確認預估車程和提前提醒時間後開始倒數。常用路線可以加入最愛。沒有 GPS 的平板可透過 iPhone 捷徑的位置自動化呼叫本機 Webhook。

可分享預計抵達時間並比較歷次車程。估算不含候車與轉乘時間，票價與時刻表請以營運單位公告為準。

剩餘站數依時間比例估算，因此顯示為 **`시간 기준 약 N정거장`**（`StopEstimate`）。站數未知的公車路線會在出發前說明預提醒改為以分鐘計，並可修改。因延誤調整時間後，會先在卡片最上方顯示**預計抵達時間變化**（`DelayNotice`）。

在設定 › 下車提醒行為開啟**語音提示**後，提前提醒、轉乘站與下車提醒會由裝置的 TTS 引擎朗讀（`VoiceGuide`），不需額外權限，戴耳機看影片或聽音樂時也不會錯過下車。

**v0.1.19** 首頁以 40sp **主數字**（剩餘站數或分鐘）、細進度條與一個核心按鈕為主，其餘詳細說明收進可折疊的「詳情」手風琴（`UiSpec`：8 · 16 · 24dp 間距、同心圓角等 9 條公式）。底部懸浮標籤列（`LiquidGlassTabBar`）是**霜凍模糊 0%** 的清晰半透明**水晶玻璃**膠囊：外層膠囊與選取膠囊皆為半透明玻璃，細高光邊框與頂部鏡頭高光只屬於標籤列玻璃本身（拖曳選取、1.07× 放大、彈簧吸附、觸覺回饋）。

## 權限（最小化）

`INTERNET`、`ACCESS_NETWORK_STATE`、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、
`POST_NOTIFICATIONS`、`VIBRATE`，選用 `ACCESS_FINE_LOCATION`（僅在開啟 GPS 時請求）、
`REQUEST_INSTALL_PACKAGES`（僅用於應用內更新的系統安裝畫面）。

沒有 `ACCESS_BACKGROUND_LOCATION`、`SYSTEM_ALERT_WINDOW`、儲存空間權限、root、Xposed/Zygisk。
備份檔案透過無需額外權限的 SAF（系統檔案選擇畫面）傳遞。

<details>
<summary>建置與測試</summary>

需要：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。不使用 Gradle。

<div align="left">

```bash
./build.sh                 # → nextstop-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 單元測試（5970 項檢查）
```

</div>

簽章（僅 APK Signature Scheme v3，minSdk 28）：

<div align="left">

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

</div>

發行用 keystore 位於倉庫之外 `/workspace/nextstop-keystore/`（切勿提交 `*.jks` 或 `keystore.env`）。
憑證 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

</details>

## 授權

GPL-3.0-only。見 `LICENSE` 與 `THIRD_PARTY_NOTICES.md`。

[舊版說明](https://github.com/WaraGe/NextStop/blob/dc32e150036d0bc69c79eb25cd357769753162e9/README.zh-TW.md)

<details>
<summary>其他連結</summary>

[v1.0.0](docs/releases/v1.0.0.md) · [v0.1.43](docs/releases/v0.1.43.md) · [v0.1.42](docs/releases/v0.1.42.md) · [v0.1.41](docs/releases/v0.1.41.md) · [v0.1.40](docs/releases/v0.1.40.md) · [v0.1.39](docs/releases/v0.1.39.md) · [v0.1.38](docs/releases/v0.1.38.md) · [v0.1.37](docs/releases/v0.1.37.md) · [v0.1.36](docs/releases/v0.1.36.md) · [v0.1.35](docs/releases/v0.1.35.md) · [v0.1.34](docs/releases/v0.1.34.md) · [v0.1.33](docs/releases/v0.1.33.md) · [v0.1.32](docs/releases/v0.1.32.md) · [v0.1.31](docs/releases/v0.1.31.md) · [v0.1.30](docs/releases/v0.1.30.md) · [v0.1.29](docs/releases/v0.1.29.md) · [v0.1.28](docs/releases/v0.1.28.md) · [v0.1.27](docs/releases/v0.1.27.md) · [v0.1.26](docs/releases/v0.1.26.md) · [v0.1.25](docs/releases/v0.1.25.md) · [v0.1.24](docs/releases/v0.1.24.md) · [v0.1.23](docs/releases/v0.1.23.md) · [v0.1.22](docs/releases/v0.1.22.md) · [v0.1.21](docs/releases/v0.1.21.md) · [v0.1.20](docs/releases/v0.1.20.md) · [v0.1.19](docs/releases/v0.1.19.md) · [v0.1.18](docs/releases/v0.1.18.md) · [v0.1.17](docs/releases/v0.1.17.md) · [v0.1.16](docs/releases/v0.1.16.md) · [v0.1.15](docs/releases/v0.1.15.md) · [v0.1.14](docs/releases/v0.1.14.md) · [v0.1.13](docs/releases/v0.1.13.md) · [v0.1.12](docs/releases/v0.1.12.md) · [v0.1.11](docs/releases/v0.1.11.md) · [v0.1.10](docs/releases/v0.1.10.md) · [v0.1.9](docs/releases/v0.1.9.md) · [v0.1.8](docs/releases/v0.1.8.md) · [v0.1.7](docs/releases/v0.1.7.md) · [v0.1.6](docs/releases/v0.1.6.md) · [v0.1.5](docs/releases/v0.1.5.md) · [v0.1.4](docs/releases/v0.1.4.md) · [v0.1.3](docs/releases/v0.1.3.md) · [v0.1.2](docs/releases/v0.1.2.md) · [v0.1.1](docs/releases/v0.1.1.md) · [v0.1.0](docs/releases/v0.1.0.md) · [v0.0.9](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [競品分析](docs/BENCHMARK.md) · [docs/SOURCES.md](docs/SOURCES.md)

</details>

</div>
