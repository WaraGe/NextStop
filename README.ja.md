# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [ไทย](README.th.md)

**釜山・梁山の降車アラート＆動画一時停止** — pure-Java Android アプリ（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [変更履歴](CHANGELOG.md) · [v0.0.3 リリースノート](docs/releases/v0.0.3.md) · [ベンチマーク](docs/BENCHMARK.md)

NextStop は降りる場所を逃さないためのアプリです。釜山・梁山の都市鉄道駅やバス停を選んでカウントダウンを
開始すると、到着時に**再生中の動画を一時停止し、振動と通知ポップアップ**で知らせます。GPS のないタブレット
（OPPO Pad Mini OPD2515）では、**iPhone ショートカットの位置オートメーション**から NextStop のローカル
Webhook を呼び出せます。

現在のバージョン：**v0.0.3**（`versionCode 3`）。

> **v0.0.3 — 路線別速度 · 乗換案内 · バス検索 · 通知音 · 監査修正**
> - **路線別平均速度**：1号線 0.52 · 2号線 0.51 · 3号線 0.50 · 4号線 0.52 · **東海線 0.84** · 釜山–金海軽電鉄 0.60 · 梁山線 0.50 km/分。東海線 釜田→太和江 116 → **76分**、梁山線 老圃→北亭 25分・老圃→梁山中央 19分。
> - **乗換駅案内**：路線を乗り換える区間は1路線の時間で計算せず、乗車駅・降車駅が乗換駅ならカードに案内（西面 1↔2、徳川 2↔3、美南 3↔4、蓮山 1↔3、BEXCO 2↔東海線、沙上 2↔金海軽電鉄、大渚 3↔金海軽電鉄、老圃↔梁山線、梁山中央↔梁山線）。乗換・待ち時間は含まないことを明記。
> - **厳選バス検索**：バスタブ `CURATED` で路線番号・停留所名から検索（例：`17`、`老圃`、`通度寺`）。**クイックスタート**（最近の乗車・★お気に入り・プリセット、ワンタップ開始・↔逆方向）と到着予定 HH:MM はそのまま。
> - **通知音スイッチ**：オフにすると無音チャンネルで通知し、振動とポップアップだけになります。
> - 監査修正：TriggerServer 16 接続満杯で **503** JSON・`MessageDigest.isEqual` トークン比較・431 長すぎるリクエスト行、カウントダウンの `elapsedRealtime` 単調時計契約、RideBook 破損 UTF-8/厳密5フィールド/固定解除、絵文字デコード、BusRoute 全15路線の逆方向監査、AppUpdater HTMLタグ/フォールバック/バージョン違いAPK選択、ライトコントラスト強化、360dp クイックスタート横スクロール。
> - **6言語 README**（韓国語優先 · English · 简体中文 · 繁體中文 · 日本語 · ไทย）。署名キーと権限8個は v0.0.1 と同じです。

## タブ構成

| タブ | セクション | 機能 |
| --- | --- | --- |
| **地下鉄** | `RIDE` · `LINE` · `STATION` | **クイックスタート**（最近の乗車・★お気に入り・プリセット、ワンタップ開始・↔逆方向）、進行中のカウントダウン（残り時間・駅数・**到着予定 HH:MM**・一時停止/再開/取消）、7路線 166駅：釜山都市鉄道 1〜4号線、東海線（釜田–太和江）、釜山–金海軽電鉄、梁山線（老圃–北亭、**2026-12-31 開通予定**、2号線梁山中央延伸も開通予定表示）。乗車駅→降車駅の順にタップ、[↔ 出発・到着を入れ替え]、**路線別平均速度・乗換駅案内**、全路線の駅検索。 |
| **バス** | `MY ROUTES` · `CURATED` · `REALTIME API` | マイ路線（追加/編集/削除、保存、重複防止）、厳選 15 路線 + フィルター **全体 / 釜山 / 梁山 / 市外** + **路線番号・停留所検索**（2026-12-26 確認、老圃 → 通度寺新坪/石渓の市外バス、老圃↔梁山市内の直通市外バスなしの案内を含む）、往復の市内バス10路線だけ **[↔ 逆方向]**、公共データポータル API キー保存フック（リアルタイム照会は未実装）。 |
| **連携・設定** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` | iPhone ショートカット Webhook サーバー（ポート + インストールごとの秘密トークン + コピー用 URL + 5手順の韓国語ガイド、起動失敗理由の表示）、動画一時停止 / 振動・ポップアップ / **通知音** / 事前アラート（1〜2駅前または N 分前）、`[降車アラート + 動画一時停止テスト]`、GPS 状態（GPS のない端末ではロック）、自動/ライト/ダークテーマ、Liquid Glass 透明度スライダー2本（ドック・カード 0〜100%）、起動アイコン5種、アプリ内アップデート（GitHub `WaraGe/NextStop`、SHA-256 検証）。 |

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

## ビルド

必要：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。Gradle 不使用。

```bash
./build.sh                 # → nextstop-unsigned.apk（ANDROID_HOME または /workspace/.cache/toolchain/sdk を使用）
sh tests/run-tests.sh      # デスクトップ JVM 単体テスト（844 チェック）
```

署名（APK Signature Scheme v3 のみ、minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.0.3.apk nextstop-unsigned.apk
```

リリース用 keystore はリポジトリ外の `/workspace/nextstop-keystore/` にあります（`*.jks`・`keystore.env` はコミットしない）。
証明書 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

## プロジェクト構成

```
AndroidManifest.xml        package dev.warage.nextstop · 5 つの <activity-alias> 起動アイコン
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3タブ Liquid Glass UI（クイックスタート · 逆方向 · 到着時刻 · バス検索 · 通知音）
  NextStopService.java     フォアグラウンドサービス：TriggerServer + RideCountdown + GPS（単調 elapsedRealtime）
  AlightRunner.java        メディア一時停止 + 振動 + 通知 + アプリ内イベント（音あり/無音チャンネル）
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 一時的な音声フォーカスフォールバック + isMusicActive
  MetroData.java           釜山/梁山の都市鉄道路線・駅・路線別速度・乗換案内（gen_metro.py 生成）
  BusData.java             釜山/梁山/市外の厳選バス路線 + 検索（v0.0.3）
  BusRoute/RouteCodec/RouteStore.java  モデル（逆方向コピー）、パーセントエンコード、破損復旧ストア
  RideBook.java            最近の乗車 · ★お気に入り · 通勤プリセット（v0.0.2、v0.0.3 境界処理強化）
  ClockText.java           到着予定時刻 HH:MM（v0.0.2）
  RideCountdown.java       カウントダウン状態機械（事前アラート / 降車 / 一時停止 / 取消）
  TriggerServer/UrlBuilder.java  ローカル HTTP Webhook + URL エスケープ（16接続上限 503、MessageDigest.isEqual）
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  純 Java コア（単体テスト）
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  共通 Liquid Glass フレーム
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  アプリ内アップデート（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  5種の起動アイコン
res/                       values(-night) 色/スタイル、ベクターアイコン、5セットの mipmap アイコン
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py（5種アイコン）、gen_metro.py + data/stations.json
docs/SOURCES.md            データ出典、確認日、既知の制限
docs/BENCHMARK.md          降車アラートアプリのベンチマークと採用した改善（v0.0.3）
docs/releases/             バージョン別リリースノート
```

## データと誠実さ

地下鉄の駅リストは各路線の韓国語版 Wikipedia の駅一覧表から取得し、梁山線・2号線梁山中央の開通状況（2026-12-31）は 2026-12-11〜24 日に報じられた釜山交通公社・釜山市の発表に従いました。予想時間は公開された全線所要時間を路線別平均速度に換算した近似値（1号線 0.52 · 2号線 0.51 · 3号線 0.50 · 4号線 0.52 · 東海線 0.84 · 釜山–金海軽電鉄 0.60 · 梁山線 0.50 km/分）で、乗換・待ち時間は含みません。乗換案内は駅表の接続路線を対称確認したもので、梁山線老圃・梁山中央の改札を通らずに乗換は釜山交通公社 2026-12-24 発表に基づきます。バス・市外バスの例は 2026-12-26 に公開資料で確認し、出典は [docs/SOURCES.md](docs/SOURCES.md) にあります。時刻表や運賃は変わるため、乗車前に運行事業者の公式情報を確認してください。

v0.0.3 で実機確認していないもの：OPPO Pad Mini（OPD2515）や他の端末でのインストール・実行、実際の iPhone ショートカットオートメーションがサーバーを呼び出すこと、公共データポータルのリアルタイム到着 API（キー保存フックのみ）、**通知音オフの無音チャンネルが実機で本当に無音のまま振動・ポップアップだけになるか**、バス検索欄・乗換案内・360dp 横スクロール・コントラスト調整の実機表示（静的・JVM・ソケットテストのみ）。

## ライセンス

GPL-3.0-only。`LICENSE` と `THIRD_PARTY_NOTICES.md` を参照してください。
