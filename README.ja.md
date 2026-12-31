<div align="center">

# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [ไทย](README.th.md)

釜山・梁山での乗り過ごしを防ぎます。降車時刻が近づくと、動画を一時停止し、振動とポップアップでお知らせします。

[v1.0.0 リリースノート](docs/releases/v1.0.0.md) · [v0.1.43 リリースノート](docs/releases/v0.1.43.md) · [最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [変更履歴](CHANGELOG.md) · [v0.1.42 リリースノート](docs/releases/v0.1.42.md) · [v0.1.41 リリースノート](docs/releases/v0.1.41.md) · [v0.1.40 リリースノート](docs/releases/v0.1.40.md) · [v0.1.39 リリースノート](docs/releases/v0.1.39.md) · [v0.1.38 リリースノート](docs/releases/v0.1.38.md) · [v0.1.37 リリースノート](docs/releases/v0.1.37.md) · [v0.1.36 リリースノート](docs/releases/v0.1.36.md) · [v0.1.35 リリースノート](docs/releases/v0.1.35.md) · [v0.1.34 リリースノート](docs/releases/v0.1.34.md) · [v0.1.33 リリースノート](docs/releases/v0.1.33.md) · [v0.1.32 リリースノート](docs/releases/v0.1.32.md) · [v0.1.31 リリースノート](docs/releases/v0.1.31.md) · [v0.1.30 リリースノート](docs/releases/v0.1.30.md) · [v0.1.29 リリースノート](docs/releases/v0.1.29.md) · [v0.1.28 リリースノート](docs/releases/v0.1.28.md) · [v0.1.27 リリースノート](docs/releases/v0.1.27.md) · [v0.1.26 リリースノート](docs/releases/v0.1.26.md) · [v0.1.25 リリースノート](docs/releases/v0.1.25.md) · [v0.1.24 リリースノート](docs/releases/v0.1.24.md) · [v0.1.23 リリースノート](docs/releases/v0.1.23.md) · [v0.1.22 リリースノート](docs/releases/v0.1.22.md) · [v0.1.21 リリースノート](docs/releases/v0.1.21.md)

**v1.0.0** は**最終安定化リリース**です — 新機能は追加せず、コード・UI・ロジック全体を最後にもう一度監査した 3 件の修正：① ストレージ整理スキャンが 512 件で黙って打ち切られていた問題を直し、候補だけを数え（`UpdateStorage.scanResult` · `ScanResult`）、上限を超えたら古いもの優先（`entryMtimeNoFollow`）で検査し、打ち切られた場合はカード・TalkBack・診断レポートに `· 512건까지만 검사(오래된 것 우선)`（`truncatedNote` · 5 引数 `spaceLine`）を付けます。② 診断レポートに待機 APK のインストール遮断理由の行を追加（`InstallCheck.blockReportLine` · `shortLabel` · `DiagnosticLog.Report.pendingBlock`）。③ バックアップ上限の表示を十進バイト・文字数に修正（`BackupFiles.limitLabel` → `4.19 MB` · `BackupCodec.limitLabel` → `2,097,152자`）。`versionName 1.0.0` · `versionCode 54` · 同じ 8 権限。回帰テスト 5970 チェック PASS。

**v0.1.43** は**インストールできない待機 APK をインストーラーの前で止めます** — 署名不一致・ダウングレード・パッケージ不一致に加え、`minSdk` がこの端末より高い、または `versionCode` がインストール済みアプリと同じ場合も一つの判断にまとめ（`InstallCheck.pendingBlock`）、更新カードと更新ポップアップの [インストール] を無効な **[インストールできません]** ボタン、確認ダイアログにつながる [ファイルを削除] ショートカット、理由と削除の案内に置き換えます（以前はカードの警告だけで、インストーラーは開いていました）。**インストール状態**のキャッシュは `versionCode|lastUpdateTime` スタンプで管理し（`InstallCheck.installedStamp` · `installedStateStale` · `UpdateCenter.noteInstalledState`/`refreshInstalledState`）、インストール画面から戻ってパッケージが実際に変わったときだけ署名・versionCode・待機 APK のキャッシュを捨てます。1 回限りの [元に戻す] の保管は純 Java の **`UndoStash`** ホルダーへ移し、1 回消費と新しい記録によるブロックを単体テストで固定しました。分類チップや [記録の要約] のショートカットの後は TalkBack のフォーカスを描き直したチップへ移して画面内にスクロールし（`focusChipView` · `pendingChipFocusTag`）、ショートカットボタンは `フィルターを適用: …` と読み上げます（`a11y_filter_shortcut`）。**診断レポート**には `待機 APK 情報 · versionCode … · minSdk …`（`pendingMetaInfoLine`）、インストール前の案内、ストレージ整理の 1 行を追加しました。深い監査で、ブロックされたカードの空の操作行、検査したファイルと違うファイル基準の案内、事前案内の重複、クリア失敗後に残る古い保管を修正しました。回帰テスト 5894 チェック PASS。

**v0.1.42** は**ストレージ整理の案内**を追加します — ダウンロード済みの更新ファイルと古い `.idsig`/`.part` の残存容量を十進の `KB`·`MB` で表示し、[古いファイルを整理] のワンタップ整理を付けます（`UpdateStorage` · NOFOLLOW・ディレクトリ安全）。安全な接続（TLS）の失敗を「その他の失敗」から分離した専用分類チップと件数にし（`FILTER_TLS="tls"` · 確認 8 キー・ダウンロード 10 キー · `ACTION_TLS`）、選択中の分類チップを再タップすると「全体」に解除し（`toggleClassFilter` · `isCategoryFilter` · `isClassFilter`）、[記録の要約] のショートカットは残り 1 枠ならより新しい失敗側を優先し、2 枠以上なら確認とダウンロードを交互に配分します（`summaryFilterShortcuts` · `SummaryShortcut` · `summaryCategoryLine` の 0 件分類は非表示）。待機 APK の `minSdk` がこの端末より高い、または `versionCode` がインストール済みアプリと同じ場合はインストール前に事前案内を出し（`pendingCompatNotice`）、成功詳細に「待機 APK 情報 · versionCode … · minSdk …」の行を追加します（`pendingMetaInfoLine` · 9 引数 `detailMessage`）。深い監査で `nextAction(String)` を 400 字詳細基準に直し、分類フィルターに合う次の行動を優先表示し（`categoryNextAction`）、インストール済み `versionCode` の取得をキャッシュしました（`installedVersionCodeCache`）。

**v0.1.41** は確認・ダウンロード履歴のフィルター選択をアプリ再起動後も保持し（`update_history_filter` · `download_history_filter` · `migrateStoredFilter` · `cleanUpdateFilterPrefs` — 起動時に一度だけ整理・移行、旧 `download_filter` の値も移行）、確認履歴 10 件のカードを 6 件以上なら最新 5 件の折りたたみ + [すべて表示]（`COLLAPSED_VISIBLE_RECORDS` · `visibleRecords`）、[記録の要約] に選択中フィルターの状態行（選択フィルター: … · `filterStateLine`）と 1 件以上の失敗分類からカードのフィルターを切り替えるショートカットボタン（最大 2 個・全体 6 ボタン以下 · `visibleCategoryFilters` · `filterShortcutLabel`）を追加し、[診断を共有] のヘッダーも実際に適用されたフィルターで揃え、[元に戻す] 確認ダイアログがテーマ・言語切替などの画面再生成後も残るようにしました（`undoDialogKind` · `canUndo` · `restoreUndoDialogAfterRecreate`）。深い監査で、再生成後に元に戻すダイアログが消える不具合・消えた分類の幽霊 `0` 状態行・旧フィルター移行の優先順位・0 件分類のショートカットボタンを修正しました。

**v0.1.40** は**履歴を消去した直後の一度きり [元に戻す] 確認ダイアログ**（[元に戻す]/[閉じる] · 静的 volatile 保管 · `CHECK_HISTORY_LOCK` · `undoClearCheckHistory`/`undoClearDownloadHistory`）、**[記録概要] の失敗分類行**（`summaryCategoryLine` — 1 件以上の分類だけ）、**HTTP 5xx · 4xx · ブロック専用の次の手順と分類名ラベル**（`ACTION_HTTP_5XX` · `ACTION_HTTP_4XX` · `ACTION_BLOCKED` · `failureLabelWithClass` · 400 文字詳細での分類）、**インストール直前の互換性チェック**（`InstallCheck` · `installCompatibility` · `InstallArchiveCache` · `pendingInstallArchive` — 1 回のアーカイブ読み取りを共有）、**ダウンロード履歴 10 件を既定で最新 5 件に折りたたみ + [詳細を表示]**（`COLLAPSED_VISIBLE_RECORDS`）を加えました。深層監査で 400 文字詳細の分類漏れ・消去/復元の競合・回転での保管消失・再読み取り・キー衝突・ブロックされたインストールでインストーラーが開く問題を修正しました。

**v0.1.39** は確認履歴を **直近 10件** まで保持し（`MAX_RECORDS` 10 · `MAX_RAW_CHARS` 16,384 · drop-oldest）、**確認履歴の失敗分類別フィルター** を追加しました — `すべて · 成功 · HTTP 403 · HTTP 5xx · タイムアウト · オフライン · その他の失敗`（`UpdateHistory.failureClassOf` · `visibleFilters` · `effectiveFilter` — 1件以上ある分類と選択中のチップだけを描き、消えた分類はすべてへ戻り、空の履歴では分類チップを出しません）。**[診断を共有]** のヘッダーには **ダウンロード失敗分類** と成功率の推移の行が 2 行目に付きます（`categoryCountsLine` · `diagShareDownloadLine`）。待機 APK のメタはパス・サイズ・更新時刻キーの **`PendingMetaCache`** に覚え、署名キャッシュとアーカイブ 1 回の読み取り（`readPendingArchive`）を共有します。**[記録の概要]** ダイアログは 5 個の縦ボタンでも本文の最大高さ制限 + スクロール（`DialogFit.boxCapPx` — スクロール上限）でボタンを押し出しません。深層監査で共有ヘッダーの古い分類フィルター · 10件枠外を数えていた集計 · 空履歴の孤立チップ · 一時的な読み取り失敗メタのキャッシュ · 5ボタンダイアログのボタン切れ · `MAX_RAW_CHARS` 超過時に履歴全体が捨てられる問題を直しました。

**v0.1.38** はダウンロード履歴を **直近 10件** まで保持し（旧 3 件データも読み込み · `MAX_RAW_CHARS` 16,384）、フィルターを **失敗分類別フィルター** に広げました — `全体 · 成功 · HTTP 403 · HTTP 5xx · タイムアウト · チェックサム不一致 · チェックサムファイル破損 · 保存容量不足 · その他の失敗`（`DownloadHistory.failureClassOf` · `visibleFilters` · `effectiveFilter` — 1 件以上ある分類と選択中のチップだけを描き、消えた分類は全体へ戻り、`[再ダウンロード]` は最新の失敗にだけ表示）。**[記録の概要]** ダイアログは `[コピー]` · `[確認履歴を消去]` · `[ダウンロード履歴を消去]`（件数確認ダイアログ · `showGlassDialogExtras`） · `[共有]` · `[OK]` と **成功率の推移**（`成功率の推移 · 以前 N 件 P% → 最新 1 件 Q% (上昇/下降/維持)` · `checkTrendLine`）を表示します。残り時間は **直近 4 秒** の区間速度（`UpdateProgress.EtaWindow` · `ETA_WINDOW_MS = 4,000` · `nowElapsedMs` で停止時間も反映）で計算し、待機 APK の署名キー指紋・一致状態は **`SignerCache`** がパス・サイズ・更新時刻で記憶します（空の指紋はキャッシュしない · NOFOLLOW · `pendingSignerInfo`）。深掘り監査で、消えた分類フィルターが新記録を隠す問題・旧 `failure` フィルター pref・最新でない失敗の `[再ダウンロード]`・同一 ms のチェックサム失敗で SHA を比較しない問題・空署名指紋のキャッシュ・描画ごとの 2 回のアーカイブ読み取りを修正しました。

**v0.1.37** はダウンロード中に **平均速度からの残り時間**（`44% · 621.00 KB / 1.41 MB · 残り約 3 秒` — 1 秒未満・完了・chunked・1 時間超・再試行中は省略、`UpdateProgress.etaSeconds`・`etaText`）を表示し、**[ファイルを削除]** はファイル名・10 進サイズ・SHA-256 先頭 12 桁の確認ダイアログ（`DownloadHistory.deleteConfirmBody`）でもう一度確認します。成功詳細には **待機中 APK の署名キー行**（`signerLine`）が付き、待機中 APK は `ShaMatchCache` で SHA-256 を再照合し（NOFOLLOW）、不一致なら削除します。ダウンロード履歴には結果別の **件数行**（`成功 1 · キャンセル 1 · 失敗 1 · チェックサムファイル破損 ×1`、`countsLine`）が付き、確認・ダウンロード履歴がどちらも 3 件以上なら **[記録を展開]** / **[記録を閉じる]** で畳みます（診断ボタンは畳みの外）。**[記録の概要]** ダイアログ（`[コピー]`・`[共有]`）が成功率・平均 ms・最新の失敗をまとめます。診断レポートに `download counts:` 行、共有ヘッダーにダウンロード統計が加わり、深層監査で待機中 APK の SHA-256 未照合・routes/rides prefs の無ガード・NextStopService/ThemePreference の `edit()` 無ガードを修正しました。

**v0.1.36** はチェックサム失敗を **API ダイジェスト不一致**・**チェックサム不一致**・**チェックサムファイル破損**に分け（`parseSha256Asset` の原因 `len65`/`name`/`two`/`empty`/`format` · `shaApiSummaryLine` · `shaAssetSummaryLine`）、サイズ不明の chunked ダウンロードも最初から十進の受信サイズ（`0 B received · checking total size`）を表示します。待機中の更新カードにはファイル要約（`DownloadHistory.pendingSummary`）と **[ファイルを削除]**（`UpdateCenter.deletePendingApk` — ダウンロード中は拒否・シンボリックリンク NOFOLLOW 安全）を追加し、待機 APK が残っている間は成功記録もタップして `[コピー]`・`[閉じる]`・`[ファイルを削除]` の詳細を開けます。`DownloadHistory.wholeElapsed` は `1e3` や `1.9` を拒否し、空の時刻行を遮断します。深層監査でシンボリックリンクを辿る待機 APK 読み込み、削除とダウンロード開始の競合、TriggerServer HEAD 408 の本文、ハンドラスレッド開始失敗のスロット漏れ、NextStopService の `getAll()` ガードを修正しました。

**v0.1.35** はダウンロード履歴の**失敗行の長押しコピー**と**詳細ダイアログの [コピー]**、**ダウンロード統計**の一行（成功率 · 平均所要 ms）、**チェックサム・整合性失敗の SHA 先頭要約**（`SHA 期待 01234567… · 実際 fedcba98…`）を追加しました — 失敗したダウンロード行を長押しするとトークンを伏せた詳細本文をコピーし（`Views.tapCaption` 長押し・`detailRowA11y`・`copyDownloadDetail` の正直な空値/成功/失敗トースト）、再ダウンロードできる失敗の詳細にも [コピー]・[閉じる]・[再ダウンロード] の縦ボタン列を置きます（`showGlassDialog` 9 引数）。`DownloadHistory.statsLine`（`直近 3 件中 成功 1 件（33%）· 平均 965 ms`）が履歴タイトルの下に付き、診断レポートに `download stats:` 行が入り、チェックサム/整合性失敗は期待・実際の SHA の先頭 8 桁だけを表示して 16 桁 hex だけを保存します（`cleanSha`・`shaPrefix`・`shaSummaryLine`・`AppUpdater` `shaOut`・`UpdateCenter`）。深層監査で、拒否された HEAD 応答が本文を含んでいた不具合と、`TriggerServer` の listen backlog 8→128 による 28 同時クライアントのタイムアウトのフレークを修正しました。

**v0.1.34** はダウンロード履歴に**ダウンロード失敗詳細ダイアログと [再ダウンロード]** を加え、進行行を **TalkBack の polite live region** にしました — 失敗したダウンロード行（48 dp `Views.tapCaption`）をタップすると、トークンを伏せた全理由（最大 200 字）・時刻・経過 ms・分類・次の行動を表示し（`DownloadHistory.isFailure`・`detailTitle`・`detailMessage`・`detailA11y`・`nextAction`）、再試行できる失敗で新しいバージョンが残っていれば **[再ダウンロード]/[閉じる]** で同じリリースを再確認してダウンロードします（`retryable`・`startRedownload` → `checkThenDownload`）。進行行の説明は**読み上げ区間**（`UpdateProgress.announceBucket` — 合計が分かれば 10% ごと、不明なら 10 進 1 MB ごと）か段階（`announceKey`）が変わったときだけ書き換えるので、TalkBack は 64 KB ごとに読みません。クロスパッチ：ダウンロードの経過 ms は単調クロック（`UpdateProgress.elapsedMs`）で計り、遅延キャンセルの判定・ワーカー整理・`DOWNLOAD.complete()` を同じ `DL_LOCK` 内で行い、ダウンロード履歴の読み書きは `DOWNLOAD_HISTORY_LOCK` で守ります。

**v0.1.33** は更新カードに**ダウンロード履歴（最新 3 件）**を追加し、アコーディオンの**ヘッダー行全体**をタップ可能にし、進行バーを**10進** KB/MB にしました — `DownloadHistory` がダウンロード結果（成功・キャンセル・失敗・容量不足・SHA）と試行回数・経過 ms・失敗分類を構造化して保持し、すべて/成功/失敗のフィルターチップ（`전체 3` 件数バッジ）、`[받기 이력 비우기]` 確認ダイアログ、診断レポートの `download history` ブロックを提供します（フィルターは `download_filter` に保存し、空履歴の描画では上書きしません）。`Views.disclosure` と設定グループのシェブロンはクリック・フォーカスを持たず行の高さを満たすため、矢印・下の余白・タイトルのどこでも切り替わり（TalkBack は 1 ノード）、`UpdateProgress.barState`・単色 `Views.SliderTrack` バー・10進 `size`/`format`・不変 `DownloadProgress` スナップショットが進行を駆動します。交差パッチで `maskTokens` が `Authorization: Bearer ghp_…` を二重マスクして `Bearer ******` にしていた問題（`Bearer ***` に修正）と 1 文字ヘッダー値の漏洩、初回描画のキャンセルボタン順序、検証後のキャンセル（`isDelivering` → `shouldOpenInstallAfterResult`）を修正しました。NextStop には元々 `?` ヘルプ切り替えがないため置き換えていません。

**v0.1.32** は更新カードの確認履歴を**折りたたみ・展開**できるようにし、失敗行をタップすると**失敗詳細**を表示します——3 件以上あるときは最新 1 件だけを残して**[すべて表示]**で開き（`UpdateHistory.collapsible`・`visibleRecords`・`toggleLabel`）、開いた状態は `AccordionPrefs` の許可リストにある `ui` 設定 **`open.update_history`** に保存されるので再起動後も保たれます。失敗行をタップすると既存の共通ダイアログでトークンを伏せた**元の理由（最大 400 字、`MAX_DETAIL_CHARS`・`Record.detail`・`sanitizeDetail`）**、所要 ms、分類、次の行動を表示し、**[コピー]** ボタンを付けます。**[診断を共有]** には件名 **`NextStop v0.1.32 진단`**（`EXTRA_SUBJECT`）とヘッダー（`NextStop v0.1.32 업데이트 진단 · 필터 선택: … · 최근 성공률`、`diagShareBody`）が付き、共有アプリが無い場合はコピーして `공유 앱이 없어 복사했습니다` と伝えます。`AppUpdater.storeVerifiedApk` はキャッシュディレクトリのシンボリックリンクを `mkdirs` 前に拒否し、`.part` は通常ファイルのときだけ削除し（`deletePart`）、`cleanupAfterVerified` を共有して無関係な `*.part` を残します。深層監査で損傷した設定の無防備な `getAll()`（`intSetting`・`stringSetting`・`AlightRunner.prefText`・`Views.disclosure`・`LiquidGlassDrawable`・`GlassDock`）、`isSymlink` の fail-open、保留設定の書き込み例外で検証済みダウンロードが失敗になる問題を修正しました。

**v0.1.31** はアプリ内ダウンロードに**再試行の進行表示（再試行 1/2）とキャンセル**を加えました——再試行が始まると進行行が `再試行 1/2` と表示し（`UpdateProgress.retryLabel`）、ダウンロード中はカードに**[ダウンロードをキャンセル]**ボタンが現れます（`UpdateCenter.cancelDownload` は作業スレッドを中断し、再試行の待機は即座に、本文の転送は次のチャンクで止め、`.part` だけを消して待機中 APK はそのまま残します）。確認履歴は**最新 5 件**（`MAX_RECORDS = 5`）に増やし、失敗理由のトークン・署名を **`maskTokens`** で伏せ（冪等——GitHub トークン・Authorization/X-Api-Key ヘッダー・Bearer トークン・URL 資格情報・秘密のクエリパラメータ）、タイムアウト理由に確認予算を添えた **`시간 초과 (16초 예산)`** ラベルを付けました。ダウンロード全体は **3 分の予算**（`DOWNLOAD_TOTAL_MS = 180000`）とナノ秒単位の `UpdateCheck.expired` で縛ります。`startCheck` は静かな自動確認が手動確認のコールバックを奪わないようにし、`execute()`/`MAIN.post` が拒否されたら `SingleFlight` を戻します。

**v0.1.30** はアプリ内アップデートに**ダウンロード再試行（最大 3 回、800/1,600 ms）**と `.part` の後始末を加えました——`AppUpdater.downloadWithRetries` は失敗した試行の後 800 ms → 1,600 ms 待って新しい `.part` で再試行し、宣言された `Content-Length` が 64 MB を超える場合は読む前に拒否し、本文が宣言より短い場合は `short read` として再試行します（ENOSPC は即座に中止し専用の案内を表示）。確認履歴には**所要時間（`elapsedMs`）**が保存され、カードの行（`성공 · 12-29 17:40 · 1,200 ms`）と診断レポートに表示されます。`.sha256` アセットは**厳密な行パーサー**（`parseSha256File`——異なるハッシュ 2 つ・ファイル名内のハッシュ・65-hex を拒否）で読み、`reconcileSha` の不一致を拒否します。`UpdateCheck` の時計減算オーバーフロー、`openFollowingRedirects` のソケット漏れ、`Error` 後に残る `.part` も直しました。

**v0.1.29** は更新履歴のフィルターチップに**件数バッジ**を付け、直近 3 件の成功率を 1 行で要約します——チップは `전체 3` · `성공 2` · `실패 1` のように件数を表示し（`UpdateHistory.count` · `chipLabel`）、記録の下に `최근 3건 중 성공 2건 (67%)` の 1 行（`summaryLine`）を出します。更新確認は新しい純 Java `UpdateCheck` の **16 秒の総予算**（`TOTAL_MS = 16000`——初回 5 秒 + 休止 1 秒 + フォールバック 10 秒）で動き、ホップごとのタイムアウトを残り予算まで縮め（`hopTimeout`）、ボタン連打を防ぎ（`if (updateBusy || updateChecking) return;`）、確認中のコールバックは**最大 4** 件（`MAX_QUEUED_CALLBACKS`）までキューに入れます。クロスパッチとして `UpdateHistory.httpStatus` は単語境界の HTTP コードだけを読み（`myhttp 500` を拒否）、HTTP をオフライン・タイムアウトより先に分類し、`isHostOnlyOffline` は GitHub ホスト名だけの DNS 失敗だけをオフラインとみなします。壊れた prefs 書き込みガード（`available` · `pendingApk`）、古い記録の後の `[次の行動]` 欠落、`hopTimeout` の切り上げオーバーフローも直しました。

**v0.1.28** は更新カードの確認履歴に **すべて/成功/失敗 フィルターチップ**を追加し、**[診断を共有]** ボタンを加えました——記録が 0 件ならチップは隠れ、選んだフィルターは回転後も保持され、履歴を消去するとすべてに戻ります（`UpdateHistory.FILTER_ALL` · `FILTER_SUCCESS` · `FILTER_FAILURE` · `filterLabel` · `filter` · `emptyFilterText`）。[診断を共有] はマスク済みの診断レポートを `ACTION_SEND` text/plain で送り（新しい権限なし）、共有画面を開けないときはクリップボードにコピーします。`AppUpdater` は `parseDigestSha256` で `sha256:` または 64 桁 hex のみを認め（`sha512:`/`md5:` を拒否）、JSON の入れ子上限 `MAX_DEPTH = 64` を維持し、`UpdateCenter.startCheck` は失敗・成功経路の prefs 書き込みまで `RuntimeException` ガードで囲みます。

**v0.1.27** は更新カードの確認履歴を**診断ログ**につなぎ、**失敗ごとの次の行動**を提案します — 直近 3 回の確認結果が `DiagnosticLog` レポート（`update history`）に入り、カードの[診断をコピー]ボタンからそのままコピーできます（成功/失敗のトーストを分離）。最新の確認が失敗したときは[次の行動]コールアウトが理由に合った 1 行を表示します（`UpdateHistory.nextAction` — オフライン → インターネット接続を確認 · HTTP 403 → 15 分後に再試行するか[リリースページを開く] · タイムアウト → 接続を確認して再試行）。`AppUpdater` は `api.github.com` のダウンロード経路をこのリポジトリの `releases` 配下に限定し（`isAllowedReleasesApiPath`）、アセット選択をリリース自身のバージョンの正確な `NextStop-<ver>.apk` · `.apk.sha256` に結び付け（`pickApkAsset` · `pickShaAsset`）、エラー文言の整形（`cleanUpdateError`）、失敗後に残る「最新バージョンです」の除去、`fallbackRelease` とダウンロード規則のタグ一致を修正しました。

**v0.1.26** は更新カードに**確認履歴 3 行**を追加しました — 直近 3 回の確認結果と時刻、失敗理由を**オフライン · タイムアウト · HTTP 403 · 応答形式エラー**などに分類して表示します（`UpdateHistory`）。[履歴を消去]（確認ダイアログ）で消せ、新しいバージョンや待機 APK が変わると古い展開状態（`update_notes_open` · `update_sha_open`）を整理します。`AppUpdater` は GitHub リリースのダウンロード経路を正確に `<tag>/<asset>` の 2 段（`v<ver>/NextStop-<ver>.apk` · `.apk.sha256`、`releaseDownloadPath`）に縛る**アセットパスバインディング**を適用し、空クリップボードの拒否・再試行成功後の残存エラー文の整理・確認例外の `last_ok=false` 記録を加えました。深層監査で乗換リンク編集を最初の区間キーによる検索（`moveFirst` · `dropThirdFirst`）に直し、未来時刻で復元された乗換待ちの補正・6 時間を過ぎた待ちへの乗車阻止・復元後のサービス通知再開（`resumeTransferWait`）・3 区間目の待ちの TalkBack 文言を修正しました。

**v0.1.25** は**乗換リンクの編集**を追加しました — 最初の区間の別名でリンクに名前を付け（[✎ 名前]）、[上]/[下]で順序を入れ替え、3区間リンクは[3区間を削除]で2区間に縮めます（`TransferLink.move`・`withoutThird`・`dropThird`、既存の `Link.valid`・`put` 検証を再利用）。更新カードは[リリースページを開く]を単独行、[アドレスをコピー]・[共有]を2行目に分けて 600dp・360dp での見切れを防ぎ、待機 APK の `SHA-256` は短縮表示と[完全な SHA-256 を表示]の折りたたみにしました（`UpdateCenter.shaOpen`）。`AppUpdater` はこのリポジトリの `https://github.com/WaraGe/NextStop/releases/…` ページだけを許可し（`isAllowedReleasePageUrl`）、アセットの `size` 上限（0・負数・過大値を拒否、`isAllowedAssetSize`）を検証し、`summarizeBody` の `#` 除去を線形スキャンにし（`stripLeadingMarker`）、境界ハプティクスの時計逆行によるオーバーフローを防ぎ、インストール済み署名指紋をプロセス内でキャッシュします。

**v0.1.24** は乗換リンクを**乗換リンク一覧**（最大8件）で管理し、リンクごとに**3区間**（乗換2回）までつなげます（`TransferLink`）。一覧カードの[開始]・[リンク解除]、お気に入り区間の[＋ 3区間: …]で3区間目を追加できます。乗換待ちの通知にも経過時間（`· 4分目`、30秒ごとに更新）を表示します。`AppUpdater` はダウンロード資産のホストを `objects.githubusercontent.com`・`release-assets.githubusercontent.com` の完全一致に絞り `DOWNLOAD_URL_MAX = 2048` を適用し、更新カードには署名鍵の指紋と長いリリースノートの[もっと見る]/[閉じる]を追加しました。

**v0.1.23** は「乗換待ち」画面を整え、**待ち時間経過**（`환승 대기 N분째`・30秒ごとに更新）と次の区間の要約（別名・方面・駅数・予想分・事前通知計画）を表示します。`[환승 취소]` は最初のタップで**キャンセル確認**に変わり、4秒以内にもう一度押すと取り消します（`TransferLink`）。待機状態は再起動後も復元され、クリスタルガラスのタブバーは同じ枠内ドラッグの誤反応・複数指・バー外リリースを防ぎ、境界ハプティクスを45msに制限します。`AppUpdater` は**リダイレクト**・タグ・ダウンロードのホップをこのリポジトリのパスに限定します。

**v0.1.22** は、下車通知の [再乗車] と最近の下車履歴の [再乗車] が前回の ±分補正をプリセットとして引き継ぎ、★お気に入り2区間を連結して1区間目が終わると「乗換待ち」で次の路線・方面・目的地を大きく表示し、[乗車確認] を押してから2つ目のタイマーを開始します（待ち時間は実測平均に含めません · `TransferLink` · `RideRestart`）。数値入力欄の下書きは再描画・再生成後も文字とエラーを保持し（`NumericInput.Draft`）、更新カードにリリースノート要約・APKサイズ（MB）・待機APKのメタ情報を表示します。

**v0.1.21** は事前通知・乗換駅・下車通知すべてに乗車中の通知アクション（[+5分延長] · [到着完了] · [一時停止/再開]、下車通知には [確認] · [再乗車]）を付け、未確認時の追加バイブ1回（既定オフ · 10/20/30秒）、音声案内の速度（0.8×/1.0×/1.3×）・短く読む・通知種類別トグルを追加しました。すべての数値入力欄をホイールピッカー選択・−/+ 1ステップ・数字キーパッド直接入力に統一し、範囲外の入力は `잘못된 값입니다 (허용 범위: …)` で即座に拒否します（`Views.numberBox` · `NumericInput` · `AlertFollowUp`）。

**v0.1.20** では乗車中の通知に**通知アクション**ボタン（[+5分延長] · [到着完了] · [一時停止/再開]）を、設定に音声案内の**試聴**と**イヤホン・Bluetooth 接続時のみ読み上げ**（`VoiceRoute` · `VoiceAnnouncer`）を追加しました。権限の追加はなく、v0.1.19 のクリスタルガラス製タブバーとヒーロー画面はそのままです。

## 使い方

地下鉄の路線と乗降駅を選ぶか、バスの経路を登録します。所要時間と通知のタイミングを確認し、カウントダウンを開始します。よく使う経路はお気に入りに登録できます。GPS のないタブレットでは、iPhone のショートカットから位置情報に応じてローカル Webhook を呼び出せます。

到着予定時刻の共有や実測時間の比較もできます。待ち時間と乗り換え時間は含まれません。運賃と時刻表は運行会社にご確認ください。

残りの駅数は時間比例の推定のため **`시간 기준 약 N정거장`** と表示します（`StopEstimate`）。駅数が分からないバス路線は出発前に事前通知が分単位に変わることを案内し、変更できます。遅延で時刻を補正すると**到着予定時刻の変化**（`DelayNotice`）をカードの最上部に先に表示します。

設定 › 下車アラームの動作で**音声案内**をオンにすると、事前通知・乗換駅・下車通知を端末の TTS エンジンで短く読み上げます（`VoiceGuide`）。追加権限はなく、イヤホンで動画や音楽を聴いているときも乗り過ごしを防ぎます。

**v0.1.19** のホーム画面は、残り駅数（または残り分）を 40sp の**ヒーロー**数字で見せ、細い進捗線と主要ボタン 1 つだけを置き、それ以外の詳細案内は折りたたみ式の「詳細」に収めました（`UiSpec`：8 · 16 · 24dp の余白・同心円の角丸など 9 つの公式）。下部のフローティングタブバー（`LiquidGlassTabBar`）は**フロストブラー 0%** の鮮明な半透明**クリスタルガラス**カプセルで、外側カプセルも選択ピルも半透明ガラス、細いスペキュラールリムと上部レンズハイライトはタブバーのガラス部分だけにあります（ドラッグ選択・1.07× 拡大・スプリングスナップ・ハプティクス）。

## 権限（最小）

`INTERNET`、`ACCESS_NETWORK_STATE`、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、
`POST_NOTIFICATIONS`、`VIBRATE`、任意で `ACCESS_FINE_LOCATION`（GPS をオンにしたときのみ要求）、
`REQUEST_INSTALL_PACKAGES`（アプリ内アップデートのシステムインストール画面用のみ）。

`ACCESS_BACKGROUND_LOCATION`・`SYSTEM_ALERT_WINDOW`・ストレージ権限なし。root・Xposed・Zygisk 不使用。
バックアップファイルは追加権限のない SAF（システムのファイル選択画面）でやり取りします。

<details>
<summary>ビルドとテスト</summary>

必要：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。Gradle 不使用。

<div align="left">

```bash
./build.sh                 # → nextstop-unsigned.apk（ANDROID_HOME または /workspace/.cache/toolchain/sdk を使用）
sh tests/run-tests.sh      # デスクトップ JVM 単体テスト（5970 チェック）
```

</div>

署名（APK Signature Scheme v3 のみ、minSdk 28）：

<div align="left">

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

</div>

リリース用 keystore はリポジトリ外の `/workspace/nextstop-keystore/` にあります（`*.jks`・`keystore.env` はコミットしない）。
証明書 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

</details>

## ライセンス

GPL-3.0-only。`LICENSE` と `THIRD_PARTY_NOTICES.md` を参照してください。

[以前の README](https://github.com/WaraGe/NextStop/blob/dc32e150036d0bc69c79eb25cd357769753162e9/README.ja.md)

<details>
<summary>関連リンク</summary>

[v1.0.0](docs/releases/v1.0.0.md) · [v0.1.43](docs/releases/v0.1.43.md) · [v0.1.42](docs/releases/v0.1.42.md) · [v0.1.41](docs/releases/v0.1.41.md) · [v0.1.40](docs/releases/v0.1.40.md) · [v0.1.39](docs/releases/v0.1.39.md) · [v0.1.38](docs/releases/v0.1.38.md) · [v0.1.37](docs/releases/v0.1.37.md) · [v0.1.36](docs/releases/v0.1.36.md) · [v0.1.35](docs/releases/v0.1.35.md) · [v0.1.34](docs/releases/v0.1.34.md) · [v0.1.33](docs/releases/v0.1.33.md) · [v0.1.32](docs/releases/v0.1.32.md) · [v0.1.31](docs/releases/v0.1.31.md) · [v0.1.30](docs/releases/v0.1.30.md) · [v0.1.29](docs/releases/v0.1.29.md) · [v0.1.28](docs/releases/v0.1.28.md) · [v0.1.27](docs/releases/v0.1.27.md) · [v0.1.26](docs/releases/v0.1.26.md) · [v0.1.25](docs/releases/v0.1.25.md) · [v0.1.24](docs/releases/v0.1.24.md) · [v0.1.23](docs/releases/v0.1.23.md) · [v0.1.22](docs/releases/v0.1.22.md) · [v0.1.21](docs/releases/v0.1.21.md) · [v0.1.20](docs/releases/v0.1.20.md) · [v0.1.19](docs/releases/v0.1.19.md) · [v0.1.18](docs/releases/v0.1.18.md) · [v0.1.17](docs/releases/v0.1.17.md) · [v0.1.16](docs/releases/v0.1.16.md) · [v0.1.15](docs/releases/v0.1.15.md) · [v0.1.14](docs/releases/v0.1.14.md) · [v0.1.13](docs/releases/v0.1.13.md) · [v0.1.12](docs/releases/v0.1.12.md) · [v0.1.11](docs/releases/v0.1.11.md) · [v0.1.10](docs/releases/v0.1.10.md) · [v0.1.9](docs/releases/v0.1.9.md) · [v0.1.8](docs/releases/v0.1.8.md) · [v0.1.7](docs/releases/v0.1.7.md) · [v0.1.6](docs/releases/v0.1.6.md) · [v0.1.5](docs/releases/v0.1.5.md) · [v0.1.4](docs/releases/v0.1.4.md) · [v0.1.3](docs/releases/v0.1.3.md) · [v0.1.2](docs/releases/v0.1.2.md) · [v0.1.1](docs/releases/v0.1.1.md) · [v0.1.0](docs/releases/v0.1.0.md) · [v0.0.9](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [ベンチマーク](docs/BENCHMARK.md) · [docs/SOURCES.md](docs/SOURCES.md)

</details>

</div>
