# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [ไทย](README.th.md)

**釜山・梁山の降車アラート＆動画一時停止** — pure-Java Android アプリ（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [変更履歴](CHANGELOG.md) · [v0.1.16 リリースノート](docs/releases/v0.1.16.md) · [v0.1.15 リリースノート](docs/releases/v0.1.15.md) · [v0.1.14 リリースノート](docs/releases/v0.1.14.md) · [v0.1.13 リリースノート](docs/releases/v0.1.13.md) · [v0.1.12 リリースノート](docs/releases/v0.1.12.md) · [v0.1.11 リリースノート](docs/releases/v0.1.11.md) · [v0.1.10 リリースノート](docs/releases/v0.1.10.md) · [v0.1.9 リリースノート](docs/releases/v0.1.9.md) · [v0.1.8 リリースノート](docs/releases/v0.1.8.md) · [v0.1.7 リリースノート](docs/releases/v0.1.7.md) · [v0.1.6 リリースノート](docs/releases/v0.1.6.md) · [v0.1.5 リリースノート](docs/releases/v0.1.5.md) · [v0.1.4 リリースノート](docs/releases/v0.1.4.md) · [v0.1.3 リリースノート](docs/releases/v0.1.3.md) · [v0.1.2 リリースノート](docs/releases/v0.1.2.md) · [v0.1.1 リリースノート](docs/releases/v0.1.1.md) · [v0.1.0 リリースノート](docs/releases/v0.1.0.md) · [v0.0.9 リリースノート](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [ベンチマーク](docs/BENCHMARK.md)

NextStop は降りる場所を逃さないためのアプリです。釜山・梁山の都市鉄道駅やバス停を選んでカウントダウンを
開始すると、到着時に**再生中の動画を一時停止し、振動と通知ポップアップ**で知らせます。GPS のないタブレット
（OPPO Pad Mini OPD2515）では、**iPhone ショートカットの位置オートメーション**から NextStop のローカル
Webhook を呼び出せます。

現在のバージョン：**v0.1.16**（`versionCode 26`）。

> **v0.1.16 — 実測信頼度バッジ・偏差の要約 · 到着時刻の詳細共有 · 乗換駅アラート · クロス監査：実測平均に偏差（最小~最大範囲）・標本数・信頼度バッジ（`RideAverage`：참고용 · 보통 · 높음） · [到着時刻コピー] に路線名・到着予定・事前通知時刻（`ArrivalShare`） · 途中の乗換駅の 1 駅前に通知（`TransferAlert`） · `DiagnosticLog` の区切り文字が改行を越えない修正と `CAMEL_SECRET_PAIR` · `AppUpdater` が空の正規化バージョンを拒否（`isVersionToken`）**
> - **実測信頼度バッジ（`RideAverage`）**：乗車中のカード行が `최근 3회 실측 평균 약 20분(18~23분) · 신뢰도 보통 — 누르면 지금 예상 시간을 평균에 맞춥니다.` に変わり、最近の降車記録カードに `표본 3회 · 평균 약 20분 · 범위 18~23분 · 신뢰도 보통` の要約と記録ごとの `평소보다 3분 김` 比較バッジを 1 行で表示します。標本 1 回以下は表示しません。
> - **到着時刻の詳細共有（`ArrivalShare`）**：`NextStop · 1호선 · 서면 → 노포 · 도착 예정 19:42 · 미리 알림 19:39 (3정거장 전) · 약 19분 남음` — 路線名・到着予定・事前通知時刻を任意で含め、空の断片と改行を整理し区切り文字を重複させません。
> - **乗換駅アラート（`TransferAlert`、自前ベンチマーク）**：区間内の乗換駅（1 号線 西面→老圃 の 釜田・蓮山・教大・東萊）をチップで選ぶと 1 駅前に短い振動＋通知を 1 回。新しい権限・ダイアログなし。
> - **クロス監査**：`DiagnosticLog` の `Bearer`/`Basic` とシェルコマンド `\s+` が次行を飲み込まないよう空白・タブのみにし、`CAMEL_SECRET_PAIR` で lowerCamelCase の秘密キー（`accessToken=`・`clientSecret=`・`sessionId=`）をマスク。`AppUpdater` `isVersionToken` で `v`・`vv`・`v-`・`v.` を拒否し `apkFileName("v")` を空に。400 桁整数・`1e999`・厳格なカンマ・非文字列/非ブールフィールドを回帰で固定。v0.1.15 のバグ 2 件（`remainingText` 600 分上限、平均 0 以下のラベル）を修正。
> - **検証**：`sh tests/run-tests.sh`（**4008 チェック**）、`zipalign -c 4`、`apksigner verify`（v3-only 同一キー）、`aapt dump badging`（versionCode 26、権限 8 個）。APK `NextStop-0.1.16.apk`（601,243 bytes · SHA-256 `f03ee001…b76c829`）。
> **v0.1.15 — 実測平均の提案 · 微調整チップ · 到着時刻コピー · 交差監査：同じ区間の最近の降車記録が2回以上で実測平均所要時間の提案チップ（`RideAverage`：`평균 약 19분 적용`）· 調整チップを `−1分 · +1分 · +5分` に整理 · 到着時刻の共有ワンラインコピー（`ArrivalShare`）· 交差セキュリティ/パーサー監査（`DiagnosticLog` の引用符付き JSON 秘密キー・接頭辞キー・`Cookie:` ヘッダー行末までのマスク、`AppUpdater` `parseDocument` で後続ゴミ・非文字列フィールド・Infinity を拒否、`BackupCodec` `strictObjectStructure` 回帰固定）**
> - **実測平均の提案（`RideAverage`）**：走行中の COUNTDOWN カードで、同じ路線・乗車駅・降車駅（同方向）の所要時間記録が2回以上あれば `평균 약 19분 적용` チップを表示。押すと現在の予想時間を実測平均に合わせ（1回 ±30分）、一致済みなら `평균 약 19분 반영됨`。
> - **調整チップ（`−1分 · +1分 · +5分`）**：従来の `±1分`/`±2分` 4チップを3チップに整理し、5分の遅れを1タップで反映、360dp で1行に収まるようにしました。
> - **到着時刻コピー（`ArrivalShare`）**：Kakao地下鉄・地下鉄終結者の「到着時間共有」に着想したワンラインのクリップボードコピー — `NextStop · 서면 → 노포 · 도착 예정 19:42 · 약 19분 남음`（一時停止中は `일시정지 중`）。新しい権限・ダイアログなし。
> - **交差監査**：`DiagnosticLog` が引用符付き JSON 秘密キー値（`"password":"…"`）・接頭辞キー（`access_token=`・`client_secret=`）・`Cookie:`/`Set-Cookie:` ヘッダーを行末までマスクし、OpenPGP 秘密キーブロックもマスクすることを再確認。`AppUpdater.parseReleaseJson` は後続ゴミ（`{…} x`）・非文字列フィールド・`1e999` Infinity を拒否（SemVer `beta.2 < beta.10` 確認）。`BackupCodec` 公式オブジェクト JSON 文法（`strictObjectStructure`：メンバーカンマ欠落・末尾カンマ拒否）を回帰固定。
> - **検証**：`sh tests/run-tests.sh`（**3915 チェック**）、`zipalign -c 4`、`apksigner verify`（v3-only 既存キー）、`aapt dump badging`（versionCode 25、権限8個）。APK `NextStop-0.1.15.apk`（597,147 bytes · SHA-256 `2610fcc3…41b0c7e`）。

> **v0.1.14 — ワンタップ通勤 · 最近の降車履歴 · バッテリー点検：通勤・帰宅ワンタップ（`CommuteShortcuts`）・最近の降車アラート履歴（`HistoryText`: 路線名・完了時刻・所要時間、最大10件、折りたたみカード・削除/全消去、JSONバックアップ対応）・バッテリー最適化/バックグラウンド制限の点検カード（`BatteryGuide`、新規権限なしで状態確認・許可画面を開く）・監査修正（`QuickFilter` 全角空白の検索、`AppUpdater` バージョン比較 `leadingDigits`、JSON数値 RFC 8259 `bad_json`、`SettingsGroups.updateSubtitle`）**
> - **ワンタップ通勤（`CommuteShortcuts`）**: 地下鉄タブ最上部の1行に、よく使う最大2区間 — 出勤・退勤・帰宅ニックネーム優先 → ★お気に入り → 最近の順。1タップでカウントダウン開始。記録がなければ表示せず、360dpでは横スクロール。
> - **最近の降車履歴（`HistoryText`）**: 降車アラートが鳴ると `NextStopService` が画面オフでも記録（路線名・完了時刻・所要時間、ローカル最大10件、日付またぎは `어제 23:58`/`오늘 00:03`）。折りたたみ時は最新1件の要約、展開すると個別 [삭제] と [기록 전체 지우기]（確認あり）。バックアップJSONの `"history"` 配列で書き出し/復元（旧バックアップと互換）。
> - **バッテリー点検（`BatteryGuide`）**: 設定 › 降車アラート動作の中で `isIgnoringBatteryOptimizations`・`isPowerSaveMode`・`isBackgroundRestricted` を新規権限なしで読み、バッジ・コールアウト・状態行で案内。[배터리 최적화 설정 열기] は権限不要の一覧画面を開き、失敗時はアプリ情報、さらに失敗時はトースト。
> - **監査修正**: `QuickFilter` が全角空白(U+3000)を区切りと見ず検索失敗、`AppUpdater` バージョン比較がアラビア数字・全角数字を受け入れ int 超過を0に切り捨て（`leadingDigits`）、JSONパーサーが `01`/`1.`/`.5` を通過（RFC 8259 → `bad_json`）、古い保存版にも「새 버전」を付けた `SettingsGroups.updateSubtitle`。
> - **検証**: `sh tests/run-tests.sh`（**3807 checks**）、`zipalign -c 4`、`apksigner verify`（v3-only・既存キー）、`aapt dump badging`（versionCode 24、権限8個）。APK `NextStop-0.1.14.apk`（593,051 bytes · SHA-256 `556b45d4…d442ea0`）。

> **v0.1.13 — パーサー防御・秘密鍵マスク・UI 仕上げ：`AppUpdater` が JSON の生の制御文字を拒否 · `DiagnosticLog` が PEM 秘密鍵ブロックをマスク（`PRIVATE_KEY_BLOCK`）· `UpdateProgress.percent` のオーバーフロー修正 · `UpdateProvider` が不可視の列名を破棄（`isBlankColumn`）· タブレットの縦ボタンをコンパクトなピルに（`UiScale.verticalButtonWidthSpec`）· ポップアップ表示中のフォント倍率変更を即時再計算（`refitActiveDialogText`）· カウントダウン時計の上限 1.2 倍 · `GlassDock` の null 安全なアクセシビリティ取得**
> - **パーサーと安全**：`AppUpdater` の `JsonParser.string()` は RFC 8259 どおり、文字列内のエスケープされていない生の制御文字（U+0000..U+001F、`control char in string`）を拒否します。`DiagnosticLog.redactSensitive` は PEM 秘密鍵ブロック（RSA · EC · OPENSSH · ENCRYPTED · PGP、途中で切れたブロックは末尾まで）を最初に `[redacted]` に置き換え、`text()` の 80 単位の切り詰めは絵文字のサロゲートペアを分断しません。`UpdateProgress.percent` は非常に大きいバイト数で `done * 100` がオーバーフローして 0% を返していたのを修正し、`sanitizeProjection` は NBSP・全角スペース・BOM・幅ゼロ文字だけの列名も破棄します（`isBlankColumn`）。`summarizeBody` は孤立サロゲートを除き、`**` とバッククォートだけを剥がして駅名・路線名の `_` と `-` は残します。
> - **UI 仕上げ**：タブレットの縦カード・ポップアップのボタンは `UiScale.verticalButtonWidthSpec` でコンパクトなピル（`WRAP_CONTENT`）に、スマホは全幅のままです。ポップアップが開いた状態でフォントサイズや密度を変えると、`onConfigurationChanged` が `refitActiveDialogText()` で 1.25 倍上限のまま文字を再計算してウィンドウを再計測します。カウントダウン時計も 1.2 倍上限（32→38.4sp）です。`GlassDock` の `AccessibilityManager` 取得は null 安全になりました。
> - **検証**：`sh tests/run-tests.sh`（**3616 チェック**）、`zipalign -c 4`、`apksigner verify`（v3 のみ、既存キー）、`aapt dump badging`（versionCode 23、権限 8 個）。APK `NextStop-0.1.13.apk`（584,859 bytes · SHA-256 `b1be568e…32e94f0`）。

> **v0.1.12 — ボタン・ポップアップ文字サイズ全面監査（`UiScale`）· ポップアップ見出し 17sp · 本文 14sp · ボタン 14sp/40dp · 余白 20dp · ボタン 50→40dp・小型ボタン 44→36dp・チップ 44→36dp · フォント拡大上限 1.25×/1.2× · 横並びアクション行の上限 420dp（`CappedRow`）**
> - **報告**: 「ボタンが大きすぎ、更新ポップアップの文字が大きすぎて読めない」→ 360×640dp スマホ、960×540dp・800×480dp 横画面タブレット × フォント倍率 1.0〜2.0× × 密度 1.0〜3.0 の予算マトリクスで確認し修正しました。
> - **サイズモデル `UiScale`（純粋 Java）**: ページ 22/18/16/14/12/11sp · ポップアップ見出し **17** · 本文 **14** · ボタン **14** · エラー 13sp · ボタン **40dp** · 小型ボタン **36dp** · チップ **36dp** · 入力欄 44dp · 最小幅 48dp · 間隔 8dp · ポップアップ余白 **20dp**（内側幅 272→288dp）· 横並びアクション行は最大 **420dp**（`CappedRow`、タブレットでカード幅いっぱいに伸びなくなりました）。システムのフォント倍率はポップアップ 1.25 倍・ボタン 1.2 倍までしか反映しません（`Views.cappedText` · `sizeDialogText`、`COMPLEX_UNIT_PX`）。
> - **更新ポップアップ**: リリースノート要約は `UiScale.popupSummaryLimit`（幅・高さ・フォント倍率）の分だけに切り詰め（スマホ約 320 字・1.25 倍で 192 字・タブレット上限 480 字、固定 700 字は廃止）、進行行は 1.2 倍上限。360×640dp@1.0：固定部 177dp・スクロール 367dp、960×540dp@1.0：固定部 129dp・スクロール 330dp、800×480dp@1.0：スクロール 279dp。
> - **監査での修正**: 6 グループ折りたたみ設定の見出しを 14sp にして 360dp では 2 行に折り返し（「…」で省略されなくなりました）、要約 11sp・行高 52dp。`AppUpdater.summarizeBody` は表の区切り線（`|---|---|`）と横線（`---`）を飛ばし、`| a | b |` を `a · b` にまとめます。`UpdateProgress.format` は総量を超えた受信値を総量に丸めます。
> - **検証**: `sh tests/run-tests.sh`（**3550 チェック**）、`zipalign -c 4`、`apksigner verify`（v3 のみ、既存キー）、`aapt dump badging`（versionCode 22、権限 8 個）。APK `NextStop-0.1.12.apk`（584,859 bytes · SHA-256 `bc669027…ab7d2b6`）。

> **v0.1.11 — 設定を 6 グループの折りたたみに刷新（`SettingsGroups`）· 下部ドックの自動非表示とアニメーション速度（`DockMotion`）· トークン遮蔽（`SecretMask`）· 診断ログ（`DiagnosticLog`）· 更新の進捗と `.part` 検証（`UpdateProgress`·`downloadVerified`）· 厳格なバックアップ検証（`validateForApply`）**
> - **設定の刷新**: 設定タブを 6 つの折りたたみグループ（ショートカット連携・降車アラート・GPS・画面・下部ドック・更新/アプリ情報）に分け、最初はすべて閉じた一画面で表示し、同時に 1 つだけ開きます。右側に実際の値の一行要約（`실행 중 · 8765`、`소리 + 진동 · 1정거장 전`、`다크 · 카드 40%`、`자동 숨김 켬 · 1.0×`、`v0.1.11 · 최신`）を出し、回転・テーマ切替でも開閉状態を保ちます（既存の設定カードはすべて維持）。
> - **便利さと安全**: 下部ドックの自動非表示 ON/OFF と速度 0.5×〜2.0×（`DockMotion`）、Webhook トークン・トリガー URL の既定遮蔽 + 表示/非表示 + 全体値の安全コピー（`SecretMask`）、トークン再生成の確認、トークン・URL・パスを伏せた診断ログの書き出し（`DiagnosticLog`）、更新の進捗（`XX% · X.X / Y.Y MB`、サイズ不明時は不確定バー）+ `.part` のサイズ・SHA-256・APK 健全性チェック後の原子的置換 + [再試行]（`UpdateProgress`·`AppUpdater.downloadVerified`）、スキーマ・型・範囲の検証と失敗項目名（`routes[0].boardingStop`）・部分適用ゼロ（`BackupCodec.validateForApply`）。
> - **全面監査の修正**: 更新中のテーマロック表示、N 分前の選択状態、メディア一時停止トグルの再描画、同じポート保存時の不要な再起動を除去、クイック開始スコープの復帰（`QuickFilter.reconcileScope`）、保存バス路線の削除確認。
> - **検証**: `sh tests/run-tests.sh`（**3403 チェック**）、`zipalign -c 4`、`apksigner verify`（v3-only 既存キー）、`aapt dump badging`（versionCode 21、権限 8 個）。APK `NextStop-0.1.11.apk`（580,763 bytes · SHA-256 `560e76cc…fcdeea`）。

> **v0.1.10 — タブレット横向きの更新ポップアップ文字消えを修正: ダイアログのスクロール高さを直接計算（`CappedScrollView`·`DialogFit.scrollMaxHeightPx`）· ダイアログ文字色を常に不透明に（`dialogTextColor`）**
> - **修正 — 横向き（タブレット）で更新ポップアップの本文が消えた**: v0.1.9 の `DialogBox.onMeasure` はスクロール本文に `height=0, weight=1` を与え、測定中に `lp.weight`/`lp.height` を書き換えて戻していたため、残り高さが小さい横向きウィンドウではスクロール領域が 0px に潰れました。スクロール本文は `CappedScrollView`（weight 0・`WRAP_CONTENT`、測定中に LayoutParams を変更しない）にし、`DialogBox` が固定領域（余白＋タイトル＋エラー行＋ボタン行）を自然高さで先に測定し、予算（使える高さの 85% またはウィンドウ高さ、`DialogFit.measureCapPx`）から固定領域を引いた残りを `DialogFit.scrollMaxHeightPx` でスクロール最大高さにします（残りが無くても 72dp の下限 → 0px にならない）。
> - **文字色を常に不透明・回転時の再測定**: `trackDialogText` は `dialogTextColor`（`ink | 0xFF000000`）で着色し（明るい面 #FFFFFF/#EEF2F7・暗い面 #101010/#1E2024 でコントラスト AA ≥ 4.5:1）、回転後は `resizeActiveDialog` が新しい幅を設定してデコレーションビューに `requestLayout()` を呼び、新しい幅・予算でスクロール上限を再計算します。
> - **検証**: `sh tests/run-tests.sh`（**3228 チェック**）、`zipalign -c 4`、`apksigner verify`（v3-only 既存キー）、`aapt dump badging`（versionCode 20、権限 8 個）。APK `NextStop-0.1.10.apk`（564,379 bytes · SHA-256 `88dcc073…848e1e`）。
> - **前回（v0.1.9、versionCode 19）**: キーボード（IME）インセット · ダイアログ 85% 高さ上限（`DialogFit`·`DialogBox`）· `parsePreMinutes` · `NOTI_PRE_ID` · ショートカット案内名。
> **v0.1.9 — 実利用画面・エラー総点検: キーボード（IME）インセット（`DialogFit.frameBottomPadding`）· ダイアログ 85% 高さ上限（`DialogFit`·`DialogBox`）· N分前の範囲検証（`parsePreMinutes`）· 古い事前通知の整理（`NOTI_PRE_ID`）· ショートカット案内名**
> - **実用改善 — キーボードが入力欄を隠さない**: Android 11+ edge-to-edge で `WindowInsets.Type.ime()` インセット分だけ下を空け、キーボード表示中は下部ドックを隠します。`MainActivity` に `adjustResize` を追加。
> - **4つのダイアログを 85% 高さ上限 + スクロール本文 + 下部ボタン固定に統一（`DialogFit`, `MainActivity.DialogBox`）**: 別名・JSON バックアップ復元・情報ダイアログでも内容やキーボードでボタンが画面外に出ず、ルートダイアログの `heightPixels * 0.86` を廃止。`SOFT_INPUT_ADJUST_RESIZE | SOFT_INPUT_STATE_HIDDEN`、回転時に窓幅を再計算（`resizeActiveDialog`）。
> - **監査で再現・修正したバグ**: N分前の保存が 0→1 / 31+→30 に黙って変え空欄を再保存していた → `AlightSettings.parsePreMinutes`（ASCII 1〜30）で拒否・案内。ルート編集で予想時間を空欄にすると 20 分になる／`alertBefore` が 0 に初期化される → 保持。到着通知後に残る事前通知を整理（`NOTI_PRE_ID`・`clearNotifications`）。ショートカット 5 手順を実際の韓国語 UI 名（`자동화`·`도착`·`URL의 내용 가져오기`·`실행 전에 묻기`→`묻지 않음`）に修正。別名がないときは [별칭 지우기] を非表示、更新ボタンは現在の段階を表示。
> - **検証**: `sh tests/run-tests.sh`（JVM + 実ソケット + ローカル HTTP スタブ、**3154 チェック**）、`zipalign -c 4`、`apksigner verify`（v3-only 既存キー）、`aapt dump badging`（versionCode 19、権限 8 個）。6 言語 README（韓国語優先）。APK `NextStop-0.1.9.apk`（564,379 bytes · SHA-256 `91e982ae…749e3`）。
> - **前バージョン（v0.1.8・versionCode 18）**: SHA-256 内容フィンガープリントによるバックアップ変更検知（`backupSignature`）· HTML5 数値文字参照のデコード（`decodeNumericRefs`）· ダイアログの地域チップ TalkBack 状態（`styleDialogChip`）· 17〜18 桁入力の案内。
> **v0.1.8 — SHA-256 内容フィンガープリントによるバックアップ変更検知（`backupSignature`）· HTML5 数値文字参照のデコード（`decodeNumericRefs`）· ダイアログの地域チップ TalkBack 状態（`styleDialogChip`）· 17〜18 桁入力の案内**
> - **実用改善 — 最後の JSON バックアップに SHA-256 内容フィンガープリント（`BackupCodec.backupSignature`、`BackupStamp`）**: エクスポート内容の 64 桁 16 進 SHA-256 フィンガープリントを記録し、路線/お気に入り/最近/別名の件数が同じでもメモ・停留所・お気に入り状態・別名など中身が変わればカードの行が `이후 변경됨 — 다시 백업하세요` に変わります。フィンガープリントのない v0.1.5〜v0.1.7 の 5 フィールド記録は件数ルールでフォールバックします。
> - **深掘り監査の修正（再現 + 回帰テスト）**: `AppUpdater.parseReleaseMetaTag` が属性値の HTML5 数値文字参照をデコードせず `href="/releases&#47;tag&#47;v0.1.8"`・`rel="canon&#105;cal"` を見落としていたのを `decodeNumericRefs` で修正（`&#0;`・サロゲート・`> 0x10FFFF` → `U+FFFD`、C1 0x80–0x9F → windows-1252、単一パス）。`MainActivity.styleDialogChip` は地域チップ切替時に TalkBack の選択状態（`setSelected` + `contentDescription`）も更新。`BackupFiles.suggestedName` は 17〜18 桁の epoch を `MAX_AT_MS` に制限し、予想所要時間・N分前の欄は 17〜18 桁の不正入力を黙って捨てずに案内します。
> - **検証**: `sh tests/run-tests.sh`（JVM + 実ソケット + ローカル HTTP スタブ、**3071 チェック**）、`zipalign -c 4`、`apksigner verify`（v3-only 既存キー）、`aapt dump badging`（versionCode 18、権限 8 個）。README 6 言語（韓国語優先）。
> - **前バージョン（v0.1.7・versionCode 17）**: 降車通知状態バッジ（`badgeWarning`）· 選択チップのアクセシビリティ（`a11y_chip_selected`）· HTML5 タグ開始状態（`isAsciiAlpha`）· ASCII 限定の大文字小文字比較（`asciiEqualsIgnoreCase`）。**前バージョン（v0.1.6・versionCode 16）**: HTML5 複数トークン `rel`（`relHasCanonical`）· 降車通知テストのプレビュー（`previewLine`/`testOutcome`）· 復帰時の再描画（`needsResumeRender`）。**前バージョン（v0.1.5・versionCode 15）**: `attrStep` · U+2028/U+2029 · `Lang.format` · `BackupStamp`。
> **v0.1.7 — 降車通知状態バッジ（`badgeWarning`）· 選択チップのアクセシビリティ（`a11y_chip_selected`）· HTML5 タグ開始状態（`isAsciiAlpha`）· HTML5 タグ名全体 · ASCII 限定の大文字小文字比較（`asciiEqualsIgnoreCase`）**
> - **実用改善 — 降車通知状態バッジ + 選択チップのアクセシビリティ（`AlertMode.badgeWarning`、`MainActivity.alertModeBadge`、`Lang` `a11y_chip_selected`）**: `ALERT ACTIONS`·`TEST` カードの見出しに現在の通知方式バッジ（`소리 + 진동` / `진동만` / `진동만 · 권한 없음` / `무음`）を表示し、無音や通知権限なしのときは警告色にします。`choiceChip`（クイックスタート範囲・路線・バス絞り込み・選択チップ）は TalkBack に `전체 (선택됨)` のように選択状態を読み上げます。
> - **深掘り監査の修正（再現 + 回帰テスト）**: `AppUpdater.readHtmlTag` は HTML5 のタグ開始状態に従い、`<3 <link rel="canonical" …>`・`<<`・`< b` のようなはぐれた `<` が後続の canonical リンクを飲み込まないようにし（`isAsciiAlpha`）、`parseReleaseMetaTag` は空白・`/`・`>` までの HTML5 タグ名全体で `<link`/`<meta` を判定します。タグ・属性名・`rel`・meta `property`/`name` の比較は ASCII だけを畳む `asciiEqualsIgnoreCase` に統一し、ケルビン記号（U+212A）やトルコ語の ı/İ が `href`・`property`・`canonical` に畳まれなくなりました。属性値内の `<!--`・`<![CDATA[`・`<?` 18種、タグ開始 9種、タグ名・畳み込み 13種を回帰テストにし、`TriggerServer` の U+2028/U+2029/C1・全角数字、`BackupStamp`、`BackupFiles` NOFOLLOW・ハードリンク `.part` を再確認しました。
> - **検証**: `sh tests/run-tests.sh`（JVM + 実ソケット + ローカル HTTP スタブ、**3071 チェック**）、`zipalign -c 4`、`apksigner verify`（v3-only 既存キー）、`aapt dump badging`（versionCode 17、権限 8 個）。README 6 言語（韓国語優先）。
> - **前バージョン（v0.1.6・versionCode 16）**: HTML5 複数トークン `rel`（`relHasCanonical`）· コードポイントのタグ長予算 · C1 制御文字 · 降車通知テストのプレビュー（`previewLine`/`testOutcome`）· 復帰時の再描画（`needsResumeRender`）· TOCTOU 強化 · `MAX_AT_MS` 4桁年上限。 **前バージョン（v0.1.5・versionCode 15）**: HTML5 属性状態機械（`attrStep`）· U+2028/U+2029 · `Lang.format` · `BackupStamp`。**前バージョン（v0.1.4・versionCode 14）**: ショートカット URL コピー成功状態の強調（`CopyNote`）· ドレイン全体 150 ms 期限（`DRAIN_DEADLINE_MS`）· 0 バイトストリーム 64 回で停止（`HTML_ZERO_READ_LIMIT`）。**前バージョン（v0.1.3・versionCode 13）**: `SafePrefs` · APK シンボリックリンク対策 · `REQUEST_DEADLINE_MS` 5 秒期限 · `CountdownNote`。**前バージョン（v0.1.2・versionCode 12）**: `AlertMode` · Host/Origin 403 · HTML5 コメント `--!>`。**前バージョン（v0.1.1）**: ショートカット設定チェック（`ShortcutCheck`）· 短い区間の事前通知が出発直後に鳴る問題を修正。

## タブ構成

| タブ | セクション | 機能 |
| --- | --- | --- |
| **地下鉄** | `RIDE` · `LINE` · `STATION` | **クイックスタート**（最近の乗車・★お気に入り・プリセット、ワンタップ開始・↔逆方向・**✎ ニックネーム**、**クイック検索・フィルター**（ニックネーム・駅名の部分一致、全体/★お気に入り/最近））、**ワンタップ通勤**（`CommuteShortcuts`: 出勤・退勤・帰宅ニックネーム優先 → ★お気に入り → 最近、最大2件をワンタップ開始）、**最近の降車アラート履歴**（`HistoryText`: 路線名・完了時刻・所要時間の要約、最大10件ローカル専用、個別削除/全消去、JSONバックアップに含む）、進行中のカウントダウン（残り時間・駅数・**到着予定 HH:MM**・**±1分/±2分 → −1/+1/+5分 微調整 · 実測平均の適用 · 到着時刻コピー**・一時停止/再開/取消）、7路線 166駅：釜山都市鉄道 1〜4号線、東海線（釜田–太和江）、釜山–金海軽電鉄、梁山線（老圃–北亭、**2026-12-31 開通予定**、2号線梁山中央延伸も開通予定表示）。乗車駅→降車駅の順にタップ、[↔ 出発・到着を入れ替え]、**路線別平均速度・乗換駅案内**、全路線の駅検索。 |
| **バス** | `MY ROUTES` · `CURATED` · `REALTIME API` | マイ路線（追加/編集/削除、保存、重複防止、**マイ路線検索**（路線番号・停留所・種別・メモの部分一致））、厳選 15 路線 + フィルター **全体 / 釜山 / 梁山 / 市外** + **路線番号・停留所検索**（2026-12-26 確認、老圃 → 通度寺新坪/石渓の市外バス、老圃↔梁山市内の直通市外バスなしの案内を含む）、往復の市内バス10路線だけ **[↔ 逆方向]**、公共データポータル API キー保存フック（リアルタイム照会は未実装）、**JSON バックアップ・復元**（バックアップをコピー・貼り付けて復元、**ファイルへ書き出し・ファイルから読み込み**（SAF、追加権限なし、最大 4MB）、統合/上書き、schema 1、最大 2MB、詳細エラー案内）。 |
| **連携・設定** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` · `APP` | iPhone ショートカット Webhook サーバー（ポート + インストールごとの秘密トークン + コピー用 URL + **ショートカット URL ヘルパー**（クイック降車地点・事前アラート選択 → 完成 URL のプレビューとコピー） + 5手順の韓国語ガイド、起動失敗理由の表示）、動画一時停止 / 振動・ポップアップ / **到着振動パターン**（標準・強め・長め・短め） / **通知音** / 事前アラート（1〜2駅前または N 分前）、`[降車アラート + 動画一時停止テスト]`、GPS 状態（GPS のない端末ではロック）、自動/ライト/ダークテーマ、Liquid Glass 透明度スライダー2本（ドック・カード 0〜100%）、起動アイコン5種、**バッテリー最適化・バックグラウンド制限の点検カード**（`BatteryGuide`: 許可/省電力/制限の状態、許可画面を開く）、アプリ内アップデート（GitHub `WaraGe/NextStop`、SHA-256 検証）、**アプリ情報 · 診断**（バージョン·権限8個·166駅·15路線·マイ路線数 **要約バッジ**）。 |

## デザイン規則

- **純粋な無彩色の単色背景のみ**：ライト `#F5F6F8`、ダーク `#0E1014`。グラデーション・アンビエントオーブ・色付き背景なし。
- **Liquid Glass フレーム**（PadFont/PadCTS と同じ）：フローティング下部ドック、`dock_glass_pct` / `card_glass_pct` スライダー（0% 不透明 → 100% 透明なガラス）、影はガラスの外側だけに描画。
- **ダイアログは常に不透明**（`GlassOpacity.DIALOG_PERCENT = 0`）、2本のスライダーの影響を受けない。
- スライダーはプラットフォームの `SeekBar`（スクロールページ内で縦スワイプをスクロールに譲り、タッチスロップを超えてからドラッグ）＋ 8 dp の細いトラック（`GlassSliderTrack`）。
- 明確なセクション見出し、カード1枚に1つの役割、タッチ対象 44〜48 dp 以上、狭いウィンドウではボタンを縦積み、アイコン選択タイルは均等グリッド＋チェックバッジ、ライト/ダークのテキストコントラスト WCAG AA（4.5:1）以上。

## 権限（最小）

`INTERNET`、`ACCESS_NETWORK_STATE`、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、
`POST_NOTIFICATIONS`、`VIBRATE`、任意で `ACCESS_FINE_LOCATION`（GPS をオンにしたときのみ要求）、
`REQUEST_INSTALL_PACKAGES`（アプリ内アップデートのシステムインストール画面用のみ）。

`ACCESS_BACKGROUND_LOCATION`・`SYSTEM_ALERT_WINDOW`・ストレージ権限なし。root・Xposed・Zygisk 不使用。
バックアップファイルは追加権限のない SAF（システムのファイル選択画面）でやり取りします。

## ビルド

必要：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。Gradle 不使用。

```bash
./build.sh                 # → nextstop-unsigned.apk（ANDROID_HOME または /workspace/.cache/toolchain/sdk を使用）
sh tests/run-tests.sh      # デスクトップ JVM 単体テスト（3228 チェック）
```

署名（APK Signature Scheme v3 のみ、minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

リリース用 keystore はリポジトリ外の `/workspace/nextstop-keystore/` にあります（`*.jks`・`keystore.env` はコミットしない）。
証明書 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

## プロジェクト構成

```
AndroidManifest.xml        package dev.warage.nextstop · 5 つの <activity-alias> 起動アイコン
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3タブ Liquid Glass UI（クイックスタート検索 · 逆方向 · 到着時刻 · バス検索 · 通知音 · ショートカット URL ヘルパー · SAF バックアップファイル v0.0.9 · アプリ情報要約バッジ · ダイアログ配色の即時再適用 v0.1.0） · shortcut URL copy highlight v0.1.4 · v0.1.7 alertModeBadge header badge + choiceChip a11y
  QuickFilter.java         最近・お気に入り区間（ニックネーム·駅·路線）と保存路線（番号·停留所·メモ）のクイック検索・範囲フィルター — 純 Java（v0.0.8）
  NextStopService.java     フォアグラウンドサービス：TriggerServer + RideCountdown + GPS（単調 elapsedRealtime）
  AlightRunner.java        メディア一時停止 + 振動（選択パターン） + 通知 + アプリ内イベント（音あり/無音チャンネル）
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 一時的な音声フォーカスフォールバック + isMusicActive
  MetroData.java           釜山/梁山の都市鉄道路線・駅・路線別速度・乗換案内（gen_metro.py 生成）
  BusData.java             釜山/梁山/市外の厳選バス路線 + 検索（v0.0.3）
  BusRoute/RouteCodec/RouteStore.java  モデル（逆方向コピー）、パーセントエンコード、破損復旧ストア
  RideBook.java            最近の乗車 · ★お気に入り · 通勤プリセット · 区間ニックネーム · バックアップ反映（v0.0.2、v0.0.3〜v0.0.6 強化）
  BackupCodec.java         JSON バックアップ・復元コーデック（マイ路線・乗車・ニックネーム、schema 1、統合/上書き、最上位メンバーのみ・深さ 64 v0.0.9、厳格 \uXXXX・冪等な書き出し v0.1.0）— 純 Java（v0.0.6） · v0.1.5 U+2028/U+2029 cleanup · strict ASCII string numbers
  BackupFiles.java         SAF バックアップファイルの書き出し/読み込みヘルパー（推奨ファイル名・4MB 上限・厳格 UTF-8）— 純 Java（v0.0.9） · v0.1.2 symlink/0-byte-stream guard · v0.1.4 NOFOLLOW_LINKS open
  AppSummary.java          アプリ情報・診断の1行要約バッジとバックアップ書き出し要約文 — 純 Java（v0.1.0）
  ShortcutCheck.java       ショートカット Webhook 設定チェック（サーバー·トークン·LAN アドレス·通知権限の 4/4 バッジ·コールアウト·解決案内）— 純 Java（v0.1.1）
  AlertMode.java           到着通知の1行表示（音+振動 / 振動のみ / 音 OFF / 無音 / 権限なし）— 純 Java（v0.1.2） · v0.1.7 badgeWarning header badge
  CountdownNote.java       乗車中の時間補正の1行表示と補正後の合計時間による進捗 — 純 Java（v0.1.3）
  CopyNote.java            ショートカット URL コピー成功状態の強調（`✓ URL 복사됨 · アドレス · ラベル · 事前通知`、`✓ 복사됨` ボタン、点検カードのコールアウト）— 純 Java（v0.1.4）
  BackupStamp.java         最後の JSON バックアップ時刻・当時の数 1 行（バックアップカードのキャプション、同じ/変更あり）と保存エンコード — 純 Java（v0.1.5）
  SafePrefs.java           getAll() スナップショットから型を確かめて読む SharedPreferences ヘルパー — 純 Java（v0.1.3）
  VibrationChoice.java     到着振動パターン4種（標準・強め・長め・短め）— 純 Java（v0.0.4）
  ClockText.java           到着予定時刻 HH:MM（v0.0.2）
  RideCountdown.java       カウントダウン状態機械（事前アラート / 降車 / 一時停止 / 取消、一時停止中はイベントなし）
  TriggerServer/UrlBuilder.java  ローカル HTTP Webhook + URL エスケープ（16接続上限 503、MessageDigest.isEqual） · v0.1.2 Host/Origin 403 · TE 400 · `Connection: close` drain · v0.1.3 `REQUEST_DEADLINE_MS` 5s deadline · async 503 reject · v0.1.4 DRAIN_DEADLINE_MS total drain · 503 reject tracking · ASCII hex · v0.1.5 U+2028/U+2029 label cleanup
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  純 Java コア（単体テスト）
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  共通 Liquid Glass フレーム
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  アプリ内アップデート（GitHub Releases + SHA-256、canonical/og:url タグ優先、厳格 sha256sum パーサ、破損·古い APK の整理 v0.0.8、予算で切れたタグを拒否 v0.0.9、\uXXXX 4桁検査・NextStop- 接頭辞の整理 v0.1.0） · v0.1.2 HTML5 6-state comments `--!>` · CDATA `]]>` · DOCTYPE quotes · v0.1.3 symlink guards (isIntactApk · cleanupStaleApks · storeVerifiedApk · UpdateProvider) · v0.1.4 HTML_ZERO_READ_LIMIT zero-read stop · closed-quote prevSig · v0.1.5 attrStep HTML5 attribute state machine · linked updates dir refused · v0.1.7 HTML5 tag open/end tag open (isAsciiAlpha) · full tag name · asciiEqualsIgnoreCase
  IconChoice/LauncherIcons.java  5種の起動アイコン
res/                       values(-night) 色/スタイル、ベクターアイコン、5セットの mipmap アイコン
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py（5種アイコン）、gen_metro.py + data/stations.json
docs/SOURCES.md            データ出典、確認日、既知の制限
docs/BENCHMARK.md          降車アラートアプリのベンチマークと採用した改善（v0.0.6）
docs/releases/             バージョン別リリースノート
```

## データと誠実さ

地下鉄の駅リストは各路線の韓国語版 Wikipedia の駅一覧表から取得し、梁山線・2号線梁山中央の開通状況（2026-12-31）は 2026-12-11〜24 日に報じられた釜山交通公社・釜山市の発表に従いました。予想時間は公開された全線所要時間を路線別平均速度に換算した近似値（1号線 0.52 · 2号線 0.51 · 3号線 0.50 · 4号線 0.52 · 東海線 0.84 · 釜山–金海軽電鉄 0.60 · 梁山線 0.50 km/分）で、乗換・待ち時間は含みません。乗換案内は駅表の接続路線を対称確認したもので、梁山線老圃・梁山中央の改札を通らずに乗換は釜山交通公社 2026-12-24 発表に基づきます。バス・市外バスの例は 2026-12-26 に公開資料で確認し、出典は [docs/SOURCES.md](docs/SOURCES.md) にあります。時刻表や運賃は変わるため、乗車前に運行事業者の公式情報を確認してください。

v0.1.10 で実機確認していないもの：**タブレット横向きでの更新ポップアップの実際の描画**（`CappedScrollView` のスクロール高さとスクロール）、回転時の `requestLayout` による再測定の体感、`dialogTextColor` の不透明文字色の描画。v0.1.9 で実機確認していないもの：**キーボード(IME)インセットの余白・下部ドック非表示・`adjustResize` の体感**、ダイアログ 85% 高さ上限・回転時の窓幅再計算・`SOFT_INPUT_ADJUST_RESIZE`/`STATE_HIDDEN` の描画、到着通知後の事前通知整理。 v0.1.8 で実機確認していないもの：**フィンガープリントによるバックアップ変更検知**（`BackupStamp`·`backupSignature` カード行の実際の切り替え）、**HTML5 数値文字参照のデコード**（実際の GitHub リリース HTML の `&#47;` リンク）、ダイアログの地域チップ切替後の TalkBack 選択状態、17〜18 桁入力のエラー表示。 v0.1.7 で実機確認していないもの：**カード見出しの通知方式バッジ**（`AlertMode.badgeWarning`·`alertModeBadge` の描画と警告色）、**選択チップの TalkBack 読み上げ**（`a11y_chip_selected`）、実際の GitHub リリース HTML のタグ開始・タグ名境界。v0.1.6 で実機確認していないもの：**降車通知テストのプレビュー**（`AlertMode.previewLine`·`testOutcome` の描画）、他のアプリからの復帰時の再描画（`needsResumeRender`）と通知トグル即時更新の体感、Android 実機の `UpdateProvider.openFile` `O_NOFOLLOW`·`S_ISREG` 経路（ソース契約テストのみ）、実際の GitHub リリース HTML の複数トークン `rel`。v0.1.5 で実機確認していないもの：**最後の JSON バックアップ 1 行**（`BackupStamp` — カードのキャプション描画と実際のクリップボード書き込みの成功/失敗）、実機 Android でのリンクされた `cache/updates` 拒否、実際の GitHub リリース HTML の属性境界（`attrStep`）。v0.1.4 で実機確認していないもの：**ショートカット URL コピー成功状態の強調**（`CopyNote` — `✓ 복사됨` ボタン・状態行・点検カードのコールアウトの実際の描画とクリップボード書き込み）、実 Wi-Fi でクライアントが滴り続けても 150 ms 後にサーバーのスロットが解放されるかと 503 拒否ソケットの整理、Android での `LinkOption.NOFOLLOW_LINKS` オープン、実際の GitHub リリース HTML の引用符境界。前のバージョンからの限界：**乗車中の時間補正の1行表示**（`CountdownNote`）と補正を反映した進捗バーの実際の描画（文言・計算は JVM テストとソース契約テストのみ）、実機・実ファイルシステムでの**シンボリックリンク拒否**（`isIntactApk`・`cleanupStaleApks`・`storeVerifiedApk`・`UpdateProvider` — ローカル JVM ファイルシステムテストのみ。Android の `UpdateProvider` はソース契約テストのみ）、実 Wi-Fi での **slowloris・過剰接続の 503 拒否**の体感（ローカルソケットテストのみ）、OPPO Pad Mini（OPD2515）などの実機でのインストール・実行とカウントダウンカードの実際のレイアウト（360dp 予算・文言は JVM 単体テストのみ）、実際の iPhone ショートカットや他ウェブページからの Host/Origin 403 拒否、SAF ファイル選択画面、実際の GitHub リリース HTML、実際の動画アプリでのメディア一時停止・無音通知チャンネル・振動パターン、公共データポータルのリアルタイム到着 API（キー保管フックのみ）。

## ライセンス

GPL-3.0-only。`LICENSE` と `THIRD_PARTY_NOTICES.md` を参照してください。
