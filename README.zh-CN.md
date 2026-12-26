# NextStop

[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**釜山 · 梁山下车提醒与视频暂停** — 纯 Java 安卓应用（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [更新日志](CHANGELOG.md) · [v0.1.1 发布说明](docs/releases/v0.1.1.md) · [v0.1.0 发布说明](docs/releases/v0.1.0.md) · [v0.0.9 发布说明](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [竞品分析](docs/BENCHMARK.md)

NextStop 帮你在正确的站下车：选择釜山/梁山的城市轨道交通车站或公交站并开始倒计时，到达时 NextStop 会
**暂停正在播放的视频，并振动、弹出提醒**。在没有 GPS 的平板（OPPO Pad Mini OPD2515）上，可以用
**iPhone 快捷指令的位置自动化**调用 NextStop 的本地 Webhook。

当前版本：**v0.1.1**（`versionCode 11`）。

> **v0.1.1 — 快捷指令 Webhook 设置检查 · HTML 注释/DOCTYPE 回退扫描修复 · 短区间提醒修复**
> - **快捷指令设置检查（`ShortcutCheck`）**：设置标签页的 `SHORTCUTS GUIDE` 卡片顶部新增 **`快捷指令检查 4/4`** 徽章和提示框，检查 iPhone 快捷指令 Webhook 所需的 4 项：触发服务器是否运行（关闭·启动中·启动失败）、令牌格式（32 位小写十六进制）、iPhone 可访问的局域网地址（Wi-Fi/热点）和通知权限。通过时一行摘要 `服务器运行中 · 令牌正常 · 局域网地址 1 个 · 已允许通知`，失败项逐条给出解决办法（打开服务器、更换端口、重新生成令牌、连接 Wi-Fi/热点、允许通知）。所有数值都在绘制时从实际状态读取。
> - **深度审计修复（复现 + 回归测试）**：`AppUpdater.readHtmlTag` 的回退 `/releases/tag/` 扫描不再抓取 HTML 注释（`<!-- … -->`）、`<!DOCTYPE>`/`<![CDATA[…]]>` 声明和 `<?…?>` 处理指令中的链接；HTML5 空注释 `<!-->` 和 `<!--->` 现在立即闭合（以前会吞掉后面的真正 canonical 链接），引号属性内的 `>` 仍然不会截断标签。地铁标签页也改走 `preAlertPlan`，1 站区间（西面 → 釜田，2 分钟）的“1 站前”不再在出发后立刻（0.5 秒的第一个 tick）响起——预提醒值大于等于区间长度时降低一档（1 站区间改为按分钟）。存储类型错乱的设置（`pre_mode`、`pre_value`、振动模式、API 密钥）改用 `getAll()` + `AlightSettings.intPref()` 读取，不再因 `ClassCastException` 崩溃。
> - **验证**：`sh tests/run-tests.sh`（JVM + 真实套接字 + 本地 HTTP 桩，**2486 项检查**）、`zipalign -c 4`、`apksigner verify`（原有 v3-only 密钥）、`aapt dump badging`（versionCode 11，8 个权限）。README 6 种语言（韩语优先）。

## 标签页与分区

| 标签页 | 分区 | 功能 |
| --- | --- | --- |
| **地铁** | `RIDE` · `LINE` · `STATION` | **快速开始**（最近乘车 · ★收藏 · 预设，一键开始 · ↔反向 · **✎ 昵称**，**快速搜索·筛选**（昵称·车站部分匹配，全部/★收藏/最近）），进行中的倒计时（剩余时间、站数、**预计到达 HH:MM**、**±1 分钟/±2 分钟微调**、暂停/继续/取消），7 条线路 / 166 个车站：釜山地铁 1~4 号线、东海线（釜田–太和江）、釜山–金海轻轨、梁山线（老圃–北亭，**2026-12-31 开通预定**，2 号线梁山中央延伸段也标注开通预定）。先点乘车站再点目的站，[↔ 交换出发/到达]，**线路平均速度·换乘站提示**，支持全线路车站搜索。 |
| **公交** | `MY ROUTES` · `CURATED` · `REALTIME API` | 我的线路（添加/编辑/删除、持久保存、防重复、**我的线路搜索**（线路号·车站·类型·备注部分匹配）），15 条精选线路 + 筛选 **全部 / 釜山 / 梁山 / 城际** + **线路号·站名搜索**（2026-12-26 核实，包括老圃 → 通度寺新坪/石溪城际大巴，以及老圃↔梁山市区无直达城际大巴的说明），仅 10 条往返市区公交有 **[↔ 反向]**，公共数据门户 API 密钥保存入口（实时查询尚未接入），**JSON 备份·恢复**（备份复制·粘贴恢复·**导出到文件·从文件导入**（SAF，无额外权限，上限 4MB）·合并/覆盖·schema 1·上限 2MB·详细错误提示）。 |
| **连接与设置** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` · `APP` | iPhone 快捷指令 Webhook 服务器（端口 + 每次安装的随机令牌 + 可复制 URL + **快捷指令 URL 助手**（快速下车站·提前提醒选择 → 完整 URL 预览与复制） + 5 步韩文指南，显示启动失败原因）、视频暂停 / 振动与弹窗 / **到达振动模式**（标准·强·长·短） / **提醒声音** / 提前提醒（1~2 站或 N 分钟前）、`[下车提醒 + 暂停视频测试]`、GPS 状态（无 GPS 设备自动锁定）、自动/浅色/深色主题、两个 Liquid Glass 透明度滑块（底栏与卡片 0~100%）、5 种启动图标、应用内更新（GitHub `WaraGe/NextStop`，SHA-256 校验）、**应用信息 · 诊断**（版本·8 项权限·166 站·15 条线路·我的线路数 **摘要徽章**）。 |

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
备份文件通过无需额外权限的 SAF（系统文件选择界面）读写。

## 构建

需要：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。不使用 Gradle。

```bash
./build.sh                 # → nextstop-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 单元测试（2486 项检查）
```

签名（仅 APK Signature Scheme v3，minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.1.apk nextstop-unsigned.apk
```

发布用 keystore 位于仓库之外 `/workspace/nextstop-keystore/`（切勿提交 `*.jks` 或 `keystore.env`）。
证书 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

## 项目结构

```
AndroidManifest.xml        package dev.warage.nextstop · 5 个 <activity-alias> 启动图标
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3 标签 Liquid Glass 界面（快速开始搜索 · 反向 · 到达时刻 · 公交搜索 · 提醒声音 · 快捷指令 URL 助手 · SAF 备份文件 v0.0.9 · 应用信息摘要徽章 · 对话框调色板即时重绘 v0.1.0）
  QuickFilter.java         最近·收藏区间（昵称·车站·线路）与保存线路（号码·车站·备注）快速搜索·范围筛选 — 纯 Java（v0.0.8）
  NextStopService.java     前台服务：TriggerServer + RideCountdown + GPS 状态（单调 elapsedRealtime）
  AlightRunner.java        暂停媒体 + 振动（可选模式）+ 通知 + 应用内事件（声音/静音渠道）
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 临时音频焦点回退 + isMusicActive
  MetroData.java           釜山/梁山城市轨道线路·车站·各线路速度·换乘提示（gen_metro.py 生成）
  BusData.java             釜山/梁山/城际精选公交线路 + 搜索（v0.0.3）
  BusRoute/RouteCodec/RouteStore.java  模型（反向副本）、百分号编码、损坏恢复存储
  RideBook.java            最近乘车 · ★收藏 · 通勤预设 · 区间昵称 · 备份导入（v0.0.2，v0.0.3~v0.0.6 加强）
  BackupCodec.java         JSON 备份·恢复编解码（我的线路·乘车·昵称，schema 1，合并/覆盖，仅最上层成员·深度 64 v0.0.9，严格 \uXXXX·幂等导出 v0.1.0）— 纯 Java（v0.0.6）
  BackupFiles.java         SAF 备份文件导出/导入助手（建议文件名·4MB 上限·严格 UTF-8）— 纯 Java（v0.0.9）
  AppSummary.java          应用信息·诊断一行摘要徽章与备份导出摘要文案 — 纯 Java（v0.1.0）
  ShortcutCheck.java       快捷指令 Webhook 设置检查（服务器·令牌·局域网地址·通知权限 4/4 徽章、提示框与解决办法）— 纯 Java（v0.1.1）
  VibrationChoice.java     到达振动模式 4 种（标准·强·长·短）— 纯 Java（v0.0.4）
  ClockText.java           预计到达时刻 HH:MM（v0.0.2）
  RideCountdown.java       倒计时状态机（提前提醒 / 下车 / 暂停 / 取消，暂停中不产生事件）
  TriggerServer/UrlBuilder.java  本地 HTTP Webhook + URL 转义（16 连接上限 503、MessageDigest.isEqual）
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  纯 Java 核心（单元测试）
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  共用 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  应用内更新（GitHub Releases + SHA-256，canonical/og:url 标签优先、严格 sha256sum 解析、损坏·过旧 APK 清理 v0.0.8、拒绝被预算截断的标签 v0.0.9，\uXXXX 四位校验·NextStop- 前缀清理 v0.1.0）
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

v0.1.1 未在真机验证的内容：**快捷指令设置检查徽章与提示框**的实际渲染及 4 项检查在真机上的状态（服务器启动失败原因 · LAN 地址检测 · Android 13+ 通知权限）、短地铁区间（西面→釜田等）事前提醒的实际响起时机（仅状态机单元测试）、OPPO Pad Mini（OPD2515）或其他设备上的安装与运行与 **应用信息 · 诊断卡片·一行摘要徽章**、系统深浅色切换时已打开对话框的即时调色板重绘（仅 JVM 单元测试与源码契约测试）、**SAF 导出到文件·从文件导入**（系统文件选择界面、建议文件名 `NextStop-backup-YYYYMMDD-HHmm.json`、选择保存位置、拒绝超过 4MB 的文件、非 UTF-8 与空文件提示、文件选择中旋转/重建后结果继续 — 仅 JVM 单元测试与源码契约测试）、真实 GitHub 发布页 HTML 的标签提取（仅本地 HTTP 桩测试）、真实 iPhone 快捷指令调用完整 URL 与同 Wi‑Fi/热点下 LAN 地址 [连接测试]、真实视频 App 的媒体暂停·提醒声音/静音渠道·振动感、公共数据门户实时到达 API（仅提供密钥保存入口）。

## 许可证

GPL-3.0-only。见 `LICENSE` 与 `THIRD_PARTY_NOTICES.md`。
