# NextStop

[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**釜山 · 梁山下车提醒与视频暂停** — 纯 Java 安卓应用（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [更新日志](CHANGELOG.md) · [v0.0.2 发布说明](docs/releases/v0.0.2.md) · [竞品分析](docs/BENCHMARK.md)

NextStop 帮你在正确的站下车：选择釜山/梁山的城市轨道交通车站或公交站并开始倒计时，到达时 NextStop 会
**暂停正在播放的视频，并振动、弹出提醒**。在没有 GPS 的平板（OPPO Pad Mini OPD2515）上，可以用
**iPhone 快捷指令的位置自动化**调用 NextStop 的本地 Webhook。

当前版本：**v0.0.2**（`versionCode 2`）。

> **v0.0.2 — 快速开始 · 一键反向 · 预计到达时间**
> - 地铁页 `RIDE` 顶部新增**快速开始**卡片：自动记录最近乘车（4 条）、★ 固定收藏（4 条）；没有记录时显示通勤预设 **老圃→梁山中央（梁山线）· 西面→老圃（1 号线）· 西面→海云台（2 号线）**，点一次[开始]即可出发。
> - **一键反向**：快速开始条目的 [↔ 反向]、地铁区间选择卡片的 [↔ 交换出发/到达]，以及釜山/梁山市区公交卡片的 [↔ 反向]（城际大巴因方向班次不同而不提供）。
> - 倒计时旁显示**预计到达时间（HH:MM）**，区间选择卡片也显示“现在出发预计 HH:MM 到达”。
> - 本次审计修复的错误：修改服务器端口/令牌时“停止→延迟启动”的竞态（改为一次原子重启）、`TriggerServer.stop()` 阻塞主线程、一个慢连接阻塞其他请求（每条连接独立线程）、应用忽略暂停键时音频焦点回退不生效（用 `isMusicActive` 事后确认）、线路存储损坏恢复与备份、屏幕重建后丢失车站搜索词。
> - **6 种语言 README**（韩语为主 · English · 简体中文 · 繁體中文 · 日本語 · ไทย）。签名密钥和权限与 v0.0.1 相同。

## 标签页与分区

| 标签页 | 分区 | 功能 |
| --- | --- | --- |
| **地铁** | `RIDE` · `LINE` · `STATION` | **快速开始**（最近乘车 · ★收藏 · 预设，一键开始 · ↔反向），进行中的倒计时（剩余时间、站数、**预计到达 HH:MM**、暂停/继续/取消），7 条线路 / 166 个车站：釜山地铁 1~4 号线、东海线（釜田–太和江）、釜山–金海轻轨、梁山线（老圃–北亭，**2026-12-31 开通预定**，2 号线梁山中央延伸段也标注开通预定）。先点乘车站再点目的站，[↔ 交换出发/到达]，支持全线路车站搜索。 |
| **公交** | `MY ROUTES` · `CURATED` · `REALTIME API` | 我的线路（添加/编辑/删除、持久保存、防重复），15 条精选线路 + 筛选 **全部 / 釜山 / 梁山 / 城际**（2026-12-26 核实，包括老圃 → 通度寺新坪/石溪城际大巴，以及老圃↔梁山市区无直达城际大巴的说明），往返市区公交有 **[↔ 反向]**，公共数据门户 API 密钥保存入口（实时查询尚未接入）。 |
| **连接与设置** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` | iPhone 快捷指令 Webhook 服务器（端口 + 每次安装的随机令牌 + 可复制 URL + 5 步韩文指南，显示启动失败原因）、视频暂停 / 振动与弹窗 / 提前提醒（1~2 站或 N 分钟前）、`[下车提醒 + 暂停视频测试]`、GPS 状态（无 GPS 设备自动锁定）、自动/浅色/深色主题、两个 Liquid Glass 透明度滑块（底栏与卡片 0~100%）、5 种启动图标、应用内更新（GitHub `WaraGe/NextStop`，SHA-256 校验）。 |

## 设计规则

- **仅使用纯中性纯色背景**：浅色 `#F5F6F8`，深色 `#0E1014`。没有渐变、光斑或带色背景。
- **Liquid Glass 框架**（与 PadFont/PadCTS 相同）：悬浮底部导航、`dock_glass_pct` / `card_glass_pct` 滑块（0% 不透明 → 100% 通透玻璃）、阴影只画在玻璃外侧。
- **对话框始终不透明**（`GlassOpacity.DIALOG_PERCENT = 0`），不受两个滑块影响。
- 滑块使用平台 `SeekBar`（在滚动页面内让纵向滑动继续滚动，只有超过触摸阈值才拖动），轨迹为 8 dp 细条（`GlassSliderTrack`）。
- 明确的分区标题、每张卡片只做一件事、触控目标 ≥ 44~48 dp、窄窗口按钮纵向排列、图标选择磁贴等宽网格并带勾选标记。

## 权限（最小化）

`INTERNET`、`ACCESS_NETWORK_STATE`、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、
`POST_NOTIFICATIONS`、`VIBRATE`，可选 `ACCESS_FINE_LOCATION`（仅在开启 GPS 时请求）、
`REQUEST_INSTALL_PACKAGES`（仅用于应用内更新的系统安装界面）。

没有 `ACCESS_BACKGROUND_LOCATION`、`SYSTEM_ALERT_WINDOW`、存储权限、root、Xposed/Zygisk。

## 构建

需要：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。不使用 Gradle。

```bash
./build.sh                 # → nextstop-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 单元测试（633 项检查）
```

签名（仅 APK Signature Scheme v3，minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.0.2.apk nextstop-unsigned.apk
```

发布用 keystore 位于仓库之外 `/workspace/nextstop-keystore/`（切勿提交 `*.jks` 或 `keystore.env`）。
证书 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

## 项目结构

```
AndroidManifest.xml        package dev.warage.nextstop · 5 个 <activity-alias> 启动图标
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3 标签 Liquid Glass 界面（快速开始 · 反向 · 到达时刻）
  NextStopService.java     前台服务：TriggerServer + RideCountdown + GPS 状态（原子重启）
  AlightRunner.java        暂停媒体 + 振动 + 通知 + 应用内事件（按键后确认）
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 临时音频焦点回退 + isMusicActive
  MetroData.java           釜山/梁山城市轨道线路与车站（tools/gen_metro.py 生成）
  BusData.java             釜山/梁山/城际精选公交线路
  BusRoute/RouteCodec/RouteStore.java  模型（反向副本）、百分号编码、损坏恢复存储
  RideBook.java            最近乘车 · ★收藏 · 通勤预设（v0.0.2）
  ClockText.java           预计到达时刻 HH:MM（v0.0.2）
  RideCountdown.java       倒计时状态机（提前提醒 / 下车 / 暂停 / 取消）
  TriggerServer/UrlBuilder.java  本地 HTTP Webhook + URL 转义（每连接线程、非阻塞 stopAsync）
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  纯 Java 核心（单元测试）
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  共用 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  应用内更新（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  5 种可选启动图标
res/                       values(-night) 颜色/样式、矢量图标、5 套 mipmap 图标
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py（5 套图标）、gen_metro.py + data/stations.json
docs/SOURCES.md            数据来源、核实日期与已知限制
docs/BENCHMARK.md          下车提醒应用竞品分析与采纳的改进（v0.0.2）
docs/releases/             各版本发布说明
```

## 数据与诚实

地铁车站列表来自各线路的韩文维基百科车站表；梁山线与 2 号线梁山中央的开通状态（2026-12-31）依据 2026-12-11 至 24 日报道的釜山交通公社/釜山市公告。公交与城际大巴示例于 2026-12-26 依据公开资料核实，来源见 [docs/SOURCES.md](docs/SOURCES.md)。时刻表与票价会变化，乘车前请确认运营方的官方信息。

v0.0.2 未在真机验证的内容：在 OPPO Pad Mini（OPD2515）或其他设备上的安装与运行、真实 iPhone 快捷指令自动化调用服务器、公共数据门户实时到达 API（仅提供密钥保存入口）、滑块触摸/反向按钮/到达时刻的真机画面（仅静态与 JVM 测试）、对忽略暂停键的应用进行音频焦点回退（依据平台行为设计与单元测试）。

## 许可证

GPL-3.0-only。见 `LICENSE` 与 `THIRD_PARTY_NOTICES.md`。
