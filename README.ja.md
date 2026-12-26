# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [ไทย](README.th.md)

**釜山・梁山の降車アラート＆動画一時停止** — pure-Java Android アプリ（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [変更履歴](CHANGELOG.md) · [v0.1.4 リリースノート](docs/releases/v0.1.4.md) · [v0.1.3 リリースノート](docs/releases/v0.1.3.md) · [v0.1.2 リリースノート](docs/releases/v0.1.2.md) · [v0.1.1 リリースノート](docs/releases/v0.1.1.md) · [v0.1.0 リリースノート](docs/releases/v0.1.0.md) · [v0.0.9 リリースノート](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [ベンチマーク](docs/BENCHMARK.md)

NextStop は降りる場所を逃さないためのアプリです。釜山・梁山の都市鉄道駅やバス停を選んでカウントダウンを
開始すると、到着時に**再生中の動画を一時停止し、振動と通知ポップアップ**で知らせます。GPS のないタブレット
（OPPO Pad Mini OPD2515）では、**iPhone ショートカットの位置オートメーション**から NextStop のローカル
Webhook を呼び出せます。

現在のバージョン：**v0.1.4**（`versionCode 14`）。

> **v0.1.4 — ショートカット URL コピー成功状態の強調（`CopyNote`）· サーバーのドレイン全体 150 ms 期限 · 0 バイトストリーム 64 回で停止 · 引用符/NOFOLLOW/BOM/ASCII 16進数の監査修正**
> - **実用改善 — ショートカット URL コピー成功状態の強調（`CopyNote`、`MainActivity`）**: [URL 복사] を押すとその行のボタンが `URL 복사` → `✓ 복사됨` に変わり、アドレス一覧の下に `✓ URL 복사됨 · 192.168.0.5:8765 · 라벨 '노포역' · 미리 알림 1정거장 전` が残ります。ショートカット点検カード（`단축어 점검 4/4`）のコールアウトにも同じコピー状態と `3단계의 'URL 내용 가져오기'에 붙여넣으세요` の案内が付きます。ラベル・事前通知・トークンが変わってコピー済み URL が現在の URL と違くなると、再コピーを促す案内に変わります（`copyToClipboard` が成否を返す）。
> - **深掘り監査の修正（再現 + 回帰テスト）**: `TriggerServer.finishConnection` の残りバイトドレインは 1 回の read にだけ 150 ms を掛けていたため、413/403/408/503 のあと 40~100 ms おきに 1 バイトを送り続けるクライアントが 16 スロットを 43 分~1.8 時間占有できました — **全体 150 ms の期限**（`DRAIN_DEADLINE_MS`）に修正し、503 拒否中のソケットも `connections` に登録して `stopAsync()` が閉じるようにしました。`AppUpdater.readHtmlTag` は 0 バイトを返し続けるストリームで無限ループしていたのを 64 回連続 0（`HTML_ZERO_READ_LIMIT`）で停止するようにし（EOF ではないため途中のタグ断片は捨てる）、閉じた引用符のあとに残った `prevSig = '='` が迷子の引用符を新しい値の開始と誤認して次のタグの canonical を飲み込む（古い `og:url` に戻る）問題を直しました。`BackupFiles.readFile` は `LinkOption.NOFOLLOW_LINKS` で開き（確認とオープンの間のシンボリックリンク競合を遮断）、`RouteStore`/`RideBook` は BOM だけの保存値を破損バックアップとして扱わず（`isBlankIgnoringBom`）、`RouteCodec.dec`/`UrlBuilder.decodeQueryValue` は `%` の後に ASCII 16 進数だけを認めます。
> - **検証**: `sh tests/run-tests.sh`（JVM + 実ソケット + ローカル HTTP スタブ、**2804 チェック**）、`zipalign -c 4`、`apksigner verify`（既存の v3-only キー）、`aapt dump badging`（versionCode 14、権限 8 個）。README 6 言語（韓国語優先）。
> - **前バージョン（v0.1.3・versionCode 13）**: `SafePrefs` の型安全な読み取り · APK シンボリックリンク対策 · `REQUEST_DEADLINE_MS` 5 秒リクエスト期限 · 乗車中の時間補正の1行表示（`CountdownNote`）。**前バージョン（v0.1.2・versionCode 12）**: 到着通知の1行表示（`AlertMode`）· Host/Origin 403 · HTML5 コメント `--!>`。**前バージョン（v0.1.1）**: ショートカット設定チェック（`ShortcutCheck`）· 短い区間の事前通知が出発直後に鳴らなくなった修正。

## タブ構成

| タブ | セクション | 機能 |
| --- | --- | --- |
| **地下鉄** | `RIDE` · `LINE` · `STATION` | **クイックスタート**（最近の乗車・★お気に入り・プリセット、ワンタップ開始・↔逆方向・**✎ ニックネーム**、**クイック検索・フィルター**（ニックネーム・駅名の部分一致、全体/★お気に入り/最近））、進行中のカウントダウン（残り時間・駅数・**到着予定 HH:MM**・**±1分/±2分 微調整**・一時停止/再開/取消）、7路線 166駅：釜山都市鉄道 1〜4号線、東海線（釜田–太和江）、釜山–金海軽電鉄、梁山線（老圃–北亭、**2026-12-31 開通予定**、2号線梁山中央延伸も開通予定表示）。乗車駅→降車駅の順にタップ、[↔ 出発・到着を入れ替え]、**路線別平均速度・乗換駅案内**、全路線の駅検索。 |
| **バス** | `MY ROUTES` · `CURATED` · `REALTIME API` | マイ路線（追加/編集/削除、保存、重複防止、**マイ路線検索**（路線番号・停留所・種別・メモの部分一致））、厳選 15 路線 + フィルター **全体 / 釜山 / 梁山 / 市外** + **路線番号・停留所検索**（2026-12-26 確認、老圃 → 通度寺新坪/石渓の市外バス、老圃↔梁山市内の直通市外バスなしの案内を含む）、往復の市内バス10路線だけ **[↔ 逆方向]**、公共データポータル API キー保存フック（リアルタイム照会は未実装）、**JSON バックアップ・復元**（バックアップをコピー・貼り付けて復元、**ファイルへ書き出し・ファイルから読み込み**（SAF、追加権限なし、最大 4MB）、統合/上書き、schema 1、最大 2MB、詳細エラー案内）。 |
| **連携・設定** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` · `APP` | iPhone ショートカット Webhook サーバー（ポート + インストールごとの秘密トークン + コピー用 URL + **ショートカット URL ヘルパー**（クイック降車地点・事前アラート選択 → 完成 URL のプレビューとコピー） + 5手順の韓国語ガイド、起動失敗理由の表示）、動画一時停止 / 振動・ポップアップ / **到着振動パターン**（標準・強め・長め・短め） / **通知音** / 事前アラート（1〜2駅前または N 分前）、`[降車アラート + 動画一時停止テスト]`、GPS 状態（GPS のない端末ではロック）、自動/ライト/ダークテーマ、Liquid Glass 透明度スライダー2本（ドック・カード 0〜100%）、起動アイコン5種、アプリ内アップデート（GitHub `WaraGe/NextStop`、SHA-256 検証）、**アプリ情報 · 診断**（バージョン·権限8個·166駅·15路線·マイ路線数 **要約バッジ**）。 |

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
sh tests/run-tests.sh      # デスクトップ JVM 単体テスト（2804 チェック）
```

署名（APK Signature Scheme v3 のみ、minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.4.apk nextstop-unsigned.apk
```

リリース用 keystore はリポジトリ外の `/workspace/nextstop-keystore/` にあります（`*.jks`・`keystore.env` はコミットしない）。
証明書 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

## プロジェクト構成

```
AndroidManifest.xml        package dev.warage.nextstop · 5 つの <activity-alias> 起動アイコン
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3タブ Liquid Glass UI（クイックスタート検索 · 逆方向 · 到着時刻 · バス検索 · 通知音 · ショートカット URL ヘルパー · SAF バックアップファイル v0.0.9 · アプリ情報要約バッジ · ダイアログ配色の即時再適用 v0.1.0） · shortcut URL copy highlight v0.1.4
  QuickFilter.java         最近・お気に入り区間（ニックネーム·駅·路線）と保存路線（番号·停留所·メモ）のクイック検索・範囲フィルター — 純 Java（v0.0.8）
  NextStopService.java     フォアグラウンドサービス：TriggerServer + RideCountdown + GPS（単調 elapsedRealtime）
  AlightRunner.java        メディア一時停止 + 振動（選択パターン） + 通知 + アプリ内イベント（音あり/無音チャンネル）
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 一時的な音声フォーカスフォールバック + isMusicActive
  MetroData.java           釜山/梁山の都市鉄道路線・駅・路線別速度・乗換案内（gen_metro.py 生成）
  BusData.java             釜山/梁山/市外の厳選バス路線 + 検索（v0.0.3）
  BusRoute/RouteCodec/RouteStore.java  モデル（逆方向コピー）、パーセントエンコード、破損復旧ストア
  RideBook.java            最近の乗車 · ★お気に入り · 通勤プリセット · 区間ニックネーム · バックアップ反映（v0.0.2、v0.0.3〜v0.0.6 強化）
  BackupCodec.java         JSON バックアップ・復元コーデック（マイ路線・乗車・ニックネーム、schema 1、統合/上書き、最上位メンバーのみ・深さ 64 v0.0.9、厳格 \uXXXX・冪等な書き出し v0.1.0）— 純 Java（v0.0.6）
  BackupFiles.java         SAF バックアップファイルの書き出し/読み込みヘルパー（推奨ファイル名・4MB 上限・厳格 UTF-8）— 純 Java（v0.0.9） · v0.1.2 symlink/0-byte-stream guard · v0.1.4 NOFOLLOW_LINKS open
  AppSummary.java          アプリ情報・診断の1行要約バッジとバックアップ書き出し要約文 — 純 Java（v0.1.0）
  ShortcutCheck.java       ショートカット Webhook 設定チェック（サーバー·トークン·LAN アドレス·通知権限の 4/4 バッジ·コールアウト·解決案内）— 純 Java（v0.1.1）
  AlertMode.java           到着通知の1行表示（音+振動 / 振動のみ / 音 OFF / 無音 / 権限なし）— 純 Java（v0.1.2）
  CountdownNote.java       乗車中の時間補正の1行表示と補正後の合計時間による進捗 — 純 Java（v0.1.3）
  CopyNote.java            ショートカット URL コピー成功状態の強調（`✓ URL 복사됨 · アドレス · ラベル · 事前通知`、`✓ 복사됨` ボタン、点検カードのコールアウト）— 純 Java（v0.1.4）
  SafePrefs.java           getAll() スナップショットから型を確かめて読む SharedPreferences ヘルパー — 純 Java（v0.1.3）
  VibrationChoice.java     到着振動パターン4種（標準・強め・長め・短め）— 純 Java（v0.0.4）
  ClockText.java           到着予定時刻 HH:MM（v0.0.2）
  RideCountdown.java       カウントダウン状態機械（事前アラート / 降車 / 一時停止 / 取消、一時停止中はイベントなし）
  TriggerServer/UrlBuilder.java  ローカル HTTP Webhook + URL エスケープ（16接続上限 503、MessageDigest.isEqual） · v0.1.2 Host/Origin 403 · TE 400 · `Connection: close` drain · v0.1.3 `REQUEST_DEADLINE_MS` 5s deadline · async 503 reject · v0.1.4 DRAIN_DEADLINE_MS total drain · 503 reject tracking · ASCII hex
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  純 Java コア（単体テスト）
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  共通 Liquid Glass フレーム
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  アプリ内アップデート（GitHub Releases + SHA-256、canonical/og:url タグ優先、厳格 sha256sum パーサ、破損·古い APK の整理 v0.0.8、予算で切れたタグを拒否 v0.0.9、\uXXXX 4桁検査・NextStop- 接頭辞の整理 v0.1.0） · v0.1.2 HTML5 6-state comments `--!>` · CDATA `]]>` · DOCTYPE quotes · v0.1.3 symlink guards (isIntactApk · cleanupStaleApks · storeVerifiedApk · UpdateProvider) · v0.1.4 HTML_ZERO_READ_LIMIT zero-read stop · closed-quote prevSig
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

v0.1.4 で実機確認していないもの：**ショートカット URL コピー成功状態の強調**（`CopyNote` — `✓ 복사됨` ボタン・状態行・点検カードのコールアウトの実際の描画とクリップボード書き込み）、実 Wi-Fi でクライアントが滴り続けても 150 ms 後にサーバーのスロットが解放されるかと 503 拒否ソケットの整理、Android での `LinkOption.NOFOLLOW_LINKS` オープン、実際の GitHub リリース HTML の引用符境界。前のバージョンからの限界：**乗車中の時間補正の1行表示**（`CountdownNote`）と補正を反映した進捗バーの実際の描画（文言・計算は JVM テストとソース契約テストのみ）、実機・実ファイルシステムでの**シンボリックリンク拒否**（`isIntactApk`・`cleanupStaleApks`・`storeVerifiedApk`・`UpdateProvider` — ローカル JVM ファイルシステムテストのみ。Android の `UpdateProvider` はソース契約テストのみ）、実 Wi-Fi での **slowloris・過剰接続の 503 拒否**の体感（ローカルソケットテストのみ）、OPPO Pad Mini（OPD2515）などの実機でのインストール・実行とカウントダウンカードの実際のレイアウト（360dp 予算・文言は JVM 単体テストのみ）、実際の iPhone ショートカットや他ウェブページからの Host/Origin 403 拒否、SAF ファイル選択画面、実際の GitHub リリース HTML、実際の動画アプリでのメディア一時停止・無音通知チャンネル・振動パターン、公共データポータルのリアルタイム到着 API（キー保管フックのみ）。

## ライセンス

GPL-3.0-only。`LICENSE` と `THIRD_PARTY_NOTICES.md` を参照してください。
