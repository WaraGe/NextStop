# NextStop

[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**釜山 · 梁山下车提醒与视频暂停** — 纯 Java 安卓应用（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [更新日志](CHANGELOG.md) · [v0.0.7 发布说明](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [竞品分析](docs/BENCHMARK.md)

NextStop 帮你在正确的站下车：选择釜山/梁山的城市轨道交通车站或公交站并开始倒计时，到达时 NextStop 会
**暂停正在播放的视频，并振动、弹出提醒**。在没有 GPS 的平板（OPPO Pad Mini OPD2515）上，可以用
**iPhone 快捷指令的位置自动化**调用 NextStop 的本地 Webhook。

当前版本：**v0.0.7**（`versionCode 7`）。

> **v0.0.7 — 快捷指令 URL 助手 · 泄漏与线程安全审计 · 正式发布**
> - **iPhone 快捷指令 URL 助手**：在“连接与设置”标签的 `ADDRESS · TOKEN` 卡片中，选择最近/收藏区间或已保存公交线路的**下车站快速选择**与**提前提醒选项**（无 · 1/2/3 站 · 3/5/10 分钟），每个地址的 **[URL 复制]** 会预览并复制包含 `&pre=` / `&preMin=` 的完整 Webhook URL。选择在屏幕旋转后仍保留。
> - **泄漏与线程安全审计**：`MainActivity` 同时只保留一个对话框（`activeDialog` — 新开时关闭上一个）并在 `onDestroy` 中关闭，消除窗口泄漏；延迟重绘统一走带 `alive()` 守卫的 `postRender()`；`onDestroy` 清除全部 Handler 回调；`NextStopService` 在销毁/重启后忽略迟到的服务器回调。
> - **深度审计修正（复现 + 回归测试）**：`AppUpdater.readHtmlTag` 字节增量扫描器（在 1~N 字节分块边界处标签不再截断）+ JSON 嵌套深度限制；`BackupCodec` 上限提高到 **2MB**，使达到上限的自身备份（约 57 万字符）也能恢复而不再 `too_large`（覆盖跳过计数与重复项计数修正）；`RideBook.importRide` 不再把被上限挤掉的区间算作已导入；修正 `TriggerServer` 超长请求行 GET 431 缺少响应正文、非法端口套接字泄漏、含 U+FFFD 的合法 UTF-8 被误判；线路表单与恢复使用相同的字段上限校验。
> - **验证**：`sh tests/run-tests.sh`（JVM + 真实套接字 + 本地 HTTP 桩，**1571 项检查**）、`zipalign -c 4`、`apksigner verify`（原有 v3-only 密钥）、`aapt dump badging`（versionCode 7、8 项权限）。6 种语言 README（韩语为主）。
## 标签页与分区

| 标签页 | 分区 | 功能 |
| --- | --- | --- |
| **地铁** | `RIDE` · `LINE` · `STATION` | **快速开始**（最近乘车 · ★收藏 · 预设，一键开始 · ↔反向 · **✎ 昵称**），进行中的倒计时（剩余时间、站数、**预计到达 HH:MM**、**±1 分钟/±2 分钟微调**、暂停/继续/取消），7 条线路 / 166 个车站：釜山地铁 1~4 号线、东海线（釜田–太和江）、釜山–金海轻轨、梁山线（老圃–北亭，**2026-12-31 开通预定**，2 号线梁山中央延伸段也标注开通预定）。先点乘车站再点目的站，[↔ 交换出发/到达]，**线路平均速度·换乘站提示**，支持全线路车站搜索。 |
| **公交** | `MY ROUTES` · `CURATED` · `REALTIME API` | 我的线路（添加/编辑/删除、持久保存、防重复），15 条精选线路 + 筛选 **全部 / 釜山 / 梁山 / 城际** + **线路号·站名搜索**（2026-12-26 核实，包括老圃 → 通度寺新坪/石溪城际大巴，以及老圃↔梁山市区无直达城际大巴的说明），仅 10 条往返市区公交有 **[↔ 反向]**，公共数据门户 API 密钥保存入口（实时查询尚未接入），**JSON 备份·恢复**（备份复制·粘贴恢复·合并/覆盖·schema 1·上限 2MB·详细错误提示）。 |
| **连接与设置** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` | iPhone 快捷指令 Webhook 服务器（端口 + 每次安装的随机令牌 + 可复制 URL + **快捷指令 URL 助手**（快速下车站·提前提醒选择 → 完整 URL 预览与复制） + 5 步韩文指南，显示启动失败原因）、视频暂停 / 振动与弹窗 / **到达振动模式**（标准·强·长·短） / **提醒声音** / 提前提醒（1~2 站或 N 分钟前）、`[下车提醒 + 暂停视频测试]`、GPS 状态（无 GPS 设备自动锁定）、自动/浅色/深色主题、两个 Liquid Glass 透明度滑块（底栏与卡片 0~100%）、5 种启动图标、应用内更新（GitHub `WaraGe/NextStop`，SHA-256 校验）。 |

## 设计规则

- **仅使用纯中性纯色背景**：浅色 `#F5F6F8`，深色 `#0E1014`。没有渐变、光斑或带色背景。
- **Liquid Glass 框架**（与 PadFont/PadCTS 相同）：悬浮底部导航、`dock_glass_pct` / `card_glass_pct` 滑块（0% 不透明 → 100% 通透玻璃）、阴影只画在玻璃外侧。
- **对话框始终不透明**（`GlassOpacity.DIALOG_PERCENT = 0`），不受两个滑块影响。
- 滑块使用平台 `SeekBar`（在滚动页面内让纵向滑动继续滚动，只有超过触摸阈值才拖动），轨迹为 8 dp 细条（`GlassSliderTrack`）。
- 明确的分区标题、每张卡片只做一件事、触控目标 ≥ 44~48 dp、窄窗口按钮纵向排列、图标选择磁贴等宽网格并带勾选标记，浅色/深色文本对比度满足 WCAG AA（4.5:1）以上。

## 权限（最小化）

`INTERNET`、`ACCESS_NETWORK_STATE`、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、
`POST_NOTIFICATIONS`、`VIBRATE`，可选 `ACCESS_FINE_LOCATION`（仅在开启 GPS 时请求）、
`REQUEST_INSTALL_PACKAGES`（仅用于应用内更新的系统安装界面）。

没有 `ACCESS_BACKGROUND_LOCATION`、`SYSTEM_ALERT_WINDOW`、存储权限、root、Xposed/Zygisk。

## 构建

需要：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。不使用 Gradle。

```bash
./build.sh                 # → nextstop-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 单元测试（1571 项检查）
```

签名（仅 APK Signature Scheme v3，minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.0.6.apk nextstop-unsigned.apk
```

发布用 keystore 位于仓库之外 `/workspace/nextstop-keystore/`（切勿提交 `*.jks` 或 `keystore.env`）。
证书 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

## 项目结构

```
AndroidManifest.xml        package dev.warage.nextstop · 5 个 <activity-alias> 启动图标
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3 标签 Liquid Glass 界面（快速开始 · 反向 · 到达时刻 · 公交搜索 · 提醒声音）
  NextStopService.java     前台服务：TriggerServer + RideCountdown + GPS 状态（单调 elapsedRealtime）
  AlightRunner.java        暂停媒体 + 振动（可选模式）+ 通知 + 应用内事件（声音/静音渠道）
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 临时音频焦点回退 + isMusicActive
  MetroData.java           釜山/梁山城市轨道线路·车站·各线路速度·换乘提示（gen_metro.py 生成）
  BusData.java             釜山/梁山/城际精选公交线路 + 搜索（v0.0.3）
  BusRoute/RouteCodec/RouteStore.java  模型（反向副本）、百分号编码、损坏恢复存储
  RideBook.java            最近乘车 · ★收藏 · 通勤预设 · 区间昵称 · 备份导入（v0.0.2，v0.0.3~v0.0.6 加强）
  BackupCodec.java         JSON 备份·恢复编解码（我的线路·乘车·昵称，schema 1，合并/覆盖）— 纯 Java（v0.0.6）
  VibrationChoice.java     到达振动模式 4 种（标准·强·长·短）— 纯 Java（v0.0.4）
  ClockText.java           预计到达时刻 HH:MM（v0.0.2）
  RideCountdown.java       倒计时状态机（提前提醒 / 下车 / 暂停 / 取消，暂停中不产生事件）
  TriggerServer/UrlBuilder.java  本地 HTTP Webhook + URL 转义（16 连接上限 503、MessageDigest.isEqual）
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  纯 Java 核心（单元测试）
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  共用 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  应用内更新（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  5 种可选启动图标
res/                       values(-night) 颜色/样式、矢量图标、5 套 mipmap 图标
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py（5 套图标）、gen_metro.py + data/stations.json
docs/SOURCES.md            数据来源、核实日期与已知限制
docs/BENCHMARK.md          下车提醒应用竞品分析与采纳的改进（v0.0.6）
docs/releases/             各版本发布说明
```

## 数据与诚实

地铁车站列表来自各线路的韩文维基百科车站表；梁山线与 2 号线梁山中央的开通状态（2026-12-31）依据 2026-12-11 至 24 日报道的釜山交通公社/釜山市公告。预计时间是公开的全线耗时换算为各线路平均速度的近似值（1 号线 0.52 · 2 号线 0.51 · 3 号线 0.50 · 4 号线 0.52 · 东海线 0.84 · 釜山–金海轻轨 0.60 · 梁山线 0.50 km/分），不含换乘与候车时间。换乘提示依据车站表的换乘标记并核对对称；梁山线老圃·梁山中央免出闸换乘来自釜山交通公社 2026-12-24 公告。公交与城际大巴示例于 2026-12-26 依据公开资料核实，来源见 [docs/SOURCES.md](docs/SOURCES.md)。时刻表与票价会变化，乘车前请确认运营方的官方信息。

v0.0.7 未在真机验证的内容：OPPO Pad Mini（OPD2515）或其他设备上的安装与运行、「连接与设置」的**快捷指令 URL 助手**（快速下车站标签·提前提醒标签 → [URL 复制] 含 `&pre=`/`&preMin=`）与旋转后选择保留、真实 iPhone 快捷指令调用该 URL、同 Wi‑Fi/热点下 LAN 地址 [连接测试]、单一对话框 / `onDestroy` 清理 / 延迟重绘守卫（仅源码契约测试）、360dp 窄屏·大字体·深浅色下的助手标签行（横向滚动）·URL 行与 2MB 备份说明渲染（仅静态宽度计算与源码契约测试）、真实视频 App 的媒体暂停·提醒声音/静音渠道·振动感、公共数据门户实时到达 API（仅提供密钥保存入口）。

## 许可证

GPL-3.0-only。见 `LICENSE` 与 `THIRD_PARTY_NOTICES.md`。
