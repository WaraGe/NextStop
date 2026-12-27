# NextStop

[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**釜山 · 梁山下车提醒与视频暂停** — 纯 Java 安卓应用（minSdk 28 / targetSdk 35）。
[最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [更新日志](CHANGELOG.md) · [v0.1.16 发布说明](docs/releases/v0.1.16.md) · [v0.1.15 发布说明](docs/releases/v0.1.15.md) · [v0.1.14 发布说明](docs/releases/v0.1.14.md) · [v0.1.13 发布说明](docs/releases/v0.1.13.md) · [v0.1.12 发布说明](docs/releases/v0.1.12.md) · [v0.1.11 发布说明](docs/releases/v0.1.11.md) · [v0.1.10 发布说明](docs/releases/v0.1.10.md) · [v0.1.9 发布说明](docs/releases/v0.1.9.md) · [v0.1.8 发布说明](docs/releases/v0.1.8.md) · [v0.1.7 发布说明](docs/releases/v0.1.7.md) · [v0.1.6 发布说明](docs/releases/v0.1.6.md) · [v0.1.5 发布说明](docs/releases/v0.1.5.md) · [v0.1.4 发布说明](docs/releases/v0.1.4.md) · [v0.1.3 发布说明](docs/releases/v0.1.3.md) · [v0.1.2 发布说明](docs/releases/v0.1.2.md) · [v0.1.1 发布说明](docs/releases/v0.1.1.md) · [v0.1.0 发布说明](docs/releases/v0.1.0.md) · [v0.0.9 发布说明](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [竞品分析](docs/BENCHMARK.md)

NextStop 帮你在正确的站下车：选择釜山/梁山的城市轨道交通车站或公交站并开始倒计时，到达时 NextStop 会
**暂停正在播放的视频，并振动、弹出提醒**。在没有 GPS 的平板（OPPO Pad Mini OPD2515）上，可以用
**iPhone 快捷指令的位置自动化**调用 NextStop 的本地 Webhook。

当前版本：**v0.1.16**（`versionCode 26`）。

> **v0.1.16 — 实测可信度徽章与偏差摘要 · 到达时间详细分享 · 换乘站提醒 · 交叉审计：实测平均附带偏差（最小~最大范围）、样本数与可信度徽章（`RideAverage`：참고용 · 보통 · 높음） · [到达时间复制] 一行加入线路名、预计到达与预提醒时间（`ArrivalShare`） · 途经换乘站前 1 站提醒（`TransferAlert`） · `DiagnosticLog` 分隔符不再跨行并用 `CAMEL_SECRET_PAIR` 遮盖驼峰密钥 · `AppUpdater` 拒绝空规范化版本（`isVersionToken`）**
> - **实测可信度徽章（`RideAverage`）**：乘车中卡片说明改为 `최근 3회 실측 평균 약 20분(18~23분) · 신뢰도 보통 — 누르면 지금 예상 시간을 평균에 맞춥니다.`，最近下车记录卡片显示 `표본 3회 · 평균 약 20분 · 범위 18~23분 · 신뢰도 보통` 与每条记录的 `평소보다 3분 김` 比较徽章。样本 1 条以下不显示。
> - **到达时间详细分享（`ArrivalShare`）**：`NextStop · 1호선 · 서면 → 노포 · 도착 예정 19:42 · 미리 알림 19:39 (3정거장 전) · 약 19분 남음` — 可选地包含线路名、预计到达与预提醒时间，空片段与换行被整理，分隔符不重复。
> - **换乘站提醒（`TransferAlert`，自主竞品调研）**：在区间内换乘站（1 号线 西面→老圃 的 釜田 · 莲山 · 教大 · 东莱）中选择标签，到站前 1 站短振一次 + 通知一次。无新权限、无新对话框。
> - **交叉审计**：`DiagnosticLog` 的 `Bearer`/`Basic` 与 shell 命令 `\s+` 不再吞掉下一行（仅空格/制表符），`CAMEL_SECRET_PAIR` 遮盖驼峰密钥（`accessToken=`、`clientSecret=`、`sessionId=`）；`AppUpdater` `isVersionToken` 拒绝 `v`、`vv`、`v-`、`v.` 且 `apkFileName("v")` 为空；固定 400 位整数、`1e999`、严格逗号及非字符串/非布尔字段回归；修复 v0.1.15 两处缺陷（`remainingText` 600 分钟上限、平均 0 以下标签不再编造 1 分钟）。
> - **验证**：`sh tests/run-tests.sh`（**4008 项检查**），`zipalign -c 4`，`apksigner verify`（v3-only 同一密钥），`aapt dump badging`（versionCode 26，权限 8 个）。APK `NextStop-0.1.16.apk`（601,243 bytes · SHA-256 `f03ee001…b76c829`）。
> **v0.1.15 — 实测平均建议 · 微调按钮 · 到达时间复制 · 交叉审计：同一区间最近下车记录达到 2 条时显示实测平均耗时建议按钮（`RideAverage`：`평균 약 19분 적용`）· 微调按钮改为 `−1 分钟 · +1 分钟 · +5 分钟` · 到达时间分享一行复制（`ArrivalShare`）· 交叉安全/解析器审计（`DiagnosticLog` 遮盖带引号的 JSON 密钥对、前缀密钥与 `Cookie:` 头到行尾，`AppUpdater` `parseDocument` 拒绝尾部垃圾、非字符串字段与 Infinity 数字，`BackupCodec` `strictObjectStructure` 回归锁定）**
> - **实测平均建议（`RideAverage`）**：进行中的 COUNTDOWN 卡片比较当前区间与最近下车记录，同一线路·乘车·下车区间（同方向）耗时记录达到 2 条以上时显示 `평균 약 19분 적용` 按钮。点一下将当前预计时间调整到实测平均（每次最多 ±30 分钟）；已经相等时显示 `평균 약 19분 반영됨`。
> - **微调按钮（`−1 分钟 · +1 分钟 · +5 分钟`）**：原先 `±1 分钟`/`±2 分钟` 的 4 个按钮改为 3 个，5 分钟延误一次即可调整，360dp 一行放得下。
> - **到达时间复制（`ArrivalShare`）**：受 Kakao 地铁·地铁终结者“到达时间分享”启发的一行剪贴板复制 — `NextStop · 서면 → 노포 · 도착 예정 19:42 · 약 19분 남음`（暂停时为 `일시정지 중`）。不新增权限与对话框。
> - **交叉审计**：`DiagnosticLog` 现在遮盖带引号的 JSON 密钥对（`"password":"…"`）、前缀密钥（`access_token=`、`client_secret=`）与 `Cookie:` / `Set-Cookie:` 头到行尾，并继续遮盖 OpenPGP 私钥块；`AppUpdater.parseReleaseJson` 拒绝尾部垃圾（`{…} x`）、非字符串字段与 `1e999` Infinity（SemVer `beta.2 < beta.10` 已确认）；`BackupCodec` 官方对象 JSON 语法（`strictObjectStructure`：拒绝缺少/多余成员逗号）以回归测试锁定。
> - **验证**：`sh tests/run-tests.sh`（**3915 项检查**）、`zipalign -c 4`、`apksigner verify`（仅 v3，沿用原密钥）、`aapt dump badging`（versionCode 25，8 项权限）。APK `NextStop-0.1.15.apk`（597,147 bytes · SHA-256 `2610fcc3…41b0c7e`）。

> **v0.1.14 — 一键通勤 · 最近下车记录 · 电池检查：一键通勤/回家快捷按钮（`CommuteShortcuts`）· 最近下车提醒记录（`HistoryText`：线路名·完成时间·耗时，最多 10 条，可折叠卡片·删除/清空，含 JSON 备份）· 电池优化/后台限制检查卡片（`BatteryGuide`，不新增权限，打开允许列表画面）· 审查修复（`QuickFilter` Unicode 空白搜索、`AppUpdater` 版本比较 `leadingDigits`、JSON 数字 RFC 8259 `bad_json`、`SettingsGroups.updateSubtitle`）**
> - **一键通勤（`CommuteShortcuts`）**：地铁标签页最上方一行显示最常用的最多 2 条路线——上班/下班/回家昵称优先 → ★收藏 → 最近，点一下立即开始倒计时。没有记录时不显示，360dp 下可横向滚动。
> - **最近下车记录（`HistoryText`）**：下车提醒响起时由 `NextStopService` 记录，即使屏幕关闭也不遗漏（线路名·完成时间·耗时，仅本机最多 10 条，跨午夜显示 `어제 23:58`/`오늘 00:03`）。折叠卡片显示最新摘要，展开后可逐条 [삭제] 与 [기록 전체 지우기]（带确认）。通过备份 JSON 的 `"history"` 数组导出/恢复（与旧备份向下兼容）。
> - **电池检查（`BatteryGuide`）**：设置 › 下车提醒动作中，不新增权限地读取 `isIgnoringBatteryOptimizations`·`isPowerSaveMode`·`isBackgroundRestricted`，用徽章、提示和状态行说明，[배터리 최적화 설정 열기] 打开无需权限的优化列表（失败时改为应用信息，再失败则提示）。
> - **审查修复**：`QuickFilter` 不把全角空格(U+3000)当作分隔符导致搜索失败；`AppUpdater` 版本比较接受阿拉伯/全角数字并把超 int 数字折为 0（`leadingDigits`）；JSON 解析器放行 `01`/`1.`/`.5`（RFC 8259 → `bad_json`）；`SettingsGroups.updateSubtitle` 对更旧的已保存版本也显示“新版本”。
> - **验证**：`sh tests/run-tests.sh`（**3807 checks**）、`zipalign -c 4`、`apksigner verify`（仅 v3，沿用原密钥）、`aapt dump badging`（versionCode 24，8 个权限）。APK `NextStop-0.1.14.apk`（593,051 bytes · SHA-256 `556b45d4…d442ea0`）。

> **v0.1.13 — 解析器安全 · 私钥遮盖 · 界面收尾：`AppUpdater` 拒绝 JSON 中的原始控制字符 · `DiagnosticLog` 遮盖 PEM 私钥块（`PRIVATE_KEY_BLOCK`）· 修复 `UpdateProgress.percent` 溢出 · `UpdateProvider` 丢弃不可见列名（`isBlankColumn`）· 平板竖排按钮改为紧凑药丸（`UiScale.verticalButtonWidthSpec`）· 弹窗打开时字体缩放实时重算（`refitActiveDialogText`）· 倒计时时钟上限 1.2× · `GlassDock` 空安全无障碍查询**
> - **解析与安全**：`AppUpdater` 的 `JsonParser.string()` 按 RFC 8259 拒绝字符串内未转义的原始控制字符（U+0000..U+001F，`control char in string`）。`DiagnosticLog.redactSensitive` 最先遮盖 PEM 私钥块（RSA · EC · OPENSSH · ENCRYPTED · PGP，截断的块遮到结尾）为 `[redacted]`，`text()` 的 80 单位截断不再切开表情符号代理对。`UpdateProgress.percent` 在超大字节数下不再因 `done * 100` 溢出返回 0%，`sanitizeProjection` 也会丢弃仅含 NBSP、全角空格、BOM 或零宽字符的列名（`isBlankColumn`）。`summarizeBody` 去掉孤立代理项，只去 `**` 和反引号，保留站名/线路名中的 `_` 与 `-`。
> - **界面收尾**：平板的竖排卡片/弹窗按钮通过 `UiScale.verticalButtonWidthSpec` 变为紧凑药丸（`WRAP_CONTENT`），手机保持全宽。弹窗打开期间改变系统字体大小或密度时，`onConfigurationChanged` 调用 `refitActiveDialogText()` 按 1.25× 上限重算弹窗文字并重新测量窗口；倒计时时钟也限制为 1.2×（32→38.4sp）。`GlassDock` 的 `AccessibilityManager` 查询已做空安全处理。
> - **验证**：`sh tests/run-tests.sh`（**3616 项检查**）、`zipalign -c 4`、`apksigner verify`（仅 v3，沿用原密钥）、`aapt dump badging`（versionCode 23，权限 8 个）。APK `NextStop-0.1.13.apk`（584,859 bytes · SHA-256 `b1be568e…32e94f0`）。

> **v0.1.12 — 按钮与弹窗字号全面审计（`UiScale`）· 弹窗标题 17sp · 正文 14sp · 按钮 14sp/40dp · 内边距 20dp · 按钮 50→40dp、小按钮 44→36dp、标签 44→36dp · 字体缩放上限 1.25×/1.2× · 横向按钮行上限 420dp（`CappedRow`）**
> - **反馈**：“按钮太大，更新弹窗里的字太大看不清” → 用 360×640dp 手机、960×540dp 与 800×480dp 横屏平板 × 字体缩放 1.0~2.0× × 密度 1.0~3.0 的预算矩阵逐一核算并修复。
> - **尺寸模型 `UiScale`（纯 Java）**：页面 22/18/16/14/12/11sp · 弹窗标题 **17** · 正文 **14** · 按钮 **14** · 错误 13sp · 按钮 **40dp** · 小按钮 **36dp** · 标签 **36dp** · 输入框 44dp · 最小宽度 48dp · 间距 8dp · 弹窗内边距 **20dp**（内宽 272→288dp）· 横向按钮行最大 **420dp**（`CappedRow`，平板上不再把按钮拉满整张卡片）。系统字体缩放仅生效至弹窗 1.25 倍、按钮 1.2 倍（`Views.cappedText` · `sizeDialogText`，`COMPLEX_UNIT_PX`）。
> - **更新弹窗**：更新说明摘要按 `UiScale.popupSummaryLimit`（宽 · 高 · 字体缩放）裁剪——手机约 320 字、1.25 倍 192 字、平板上限 480 字（取消固定 700 字），进度行上限 1.2 倍。360×640dp@1.0：固定区 177dp、滚动区 367dp；960×540dp@1.0：固定区 129dp、滚动区 330dp；800×480dp@1.0：滚动区 279dp。
> - **审计修复**：6 组折叠设置标题改为 14sp 并在 360dp 自动换行（不再出现“…”省略）、摘要 11sp、行高 52dp；`AppUpdater.summarizeBody` 跳过表格分隔线（`|---|---|`）与横线（`---`）并把 `| a | b |` 合并为 `a · b`；`UpdateProgress.format` 将超过总量的已下载值裁剪到总量。
> - **验证**：`sh tests/run-tests.sh`（**3550 项检查**）、`zipalign -c 4`、`apksigner verify`（仅 v3，沿用原密钥）、`aapt dump badging`（versionCode 22，权限 8 个）。APK `NextStop-0.1.12.apk`（584,859 bytes · SHA-256 `bc669027…ab7d2b6`）。

> **v0.1.11 — 设置六组折叠改版（`SettingsGroups`）· 底部栏自动隐藏与动画速度（`DockMotion`）· 令牌遮挡（`SecretMask`）· 诊断日志（`DiagnosticLog`）· 更新进度与 `.part` 校验（`UpdateProgress`·`downloadVerified`）· 严格备份校验（`validateForApply`）**
> - **设置改版**: 设置页分为六个折叠组（快捷指令触发、下车提醒、GPS、显示、底部栏、更新与应用信息），默认全部折叠，一次只展开一组，右侧实时显示一行摘要并保留旋转/主题切换后的展开状态，原有设置卡片全部保留。
> - **便利与安全**: 底部栏自动隐藏开关与动画速度 0.5×~2.0×（`DockMotion`），Webhook 令牌与触发 URL 默认遮挡 + 显示/隐藏 + 完整值安全复制（`SecretMask`），重置令牌前确认，导出遮蔽令牌·URL·路径的诊断日志（`DiagnosticLog`），更新下载进度（`XX% · X.X / Y.Y MB`，未知大小时为不确定进度条）+ `.part` 大小·SHA-256·APK 完整性校验后再原子替换 + [重试]（`UpdateProgress`·`AppUpdater.downloadVerified`），备份 schema·类型·范围校验并指出失败字段（`routes[0].boardingStop`）、零部分应用（`BackupCodec.validateForApply`）。
> - **审计修复**: 更新中主题锁定的可见提示、N 分钟前选中状态、媒体暂停开关重绘、同端口保存不再重启服务器、快速开始范围回退（`QuickFilter.reconcileScope`）、删除已存公交路线前确认。
> - **验证**: `sh tests/run-tests.sh`（**3403 项**），`zipalign -c 4`，`apksigner verify`（v3-only 原密钥），`aapt dump badging`（versionCode 21，8 项权限）。APK `NextStop-0.1.11.apk`（580,763 bytes · SHA-256 `560e76cc…fcdeea`）。

> **v0.1.10 — 修复平板横屏更新弹窗文字不显示：直接计算对话框滚动区高度（`CappedScrollView`·`DialogFit.scrollMaxHeightPx`）· 对话框文字恒为不透明（`dialogTextColor`）**
> - **已修复 — 平板横屏时更新弹窗正文文字消失**：v0.1.9 的 `DialogBox.onMeasure` 给滚动正文 `height=0, weight=1` 并在测量中反复改写 `lp.weight`/`lp.height`，在高度较小的横屏窗口里滚动区塌缩为 0 px。现在滚动正文是 `CappedScrollView`（weight 0 · `WRAP_CONTENT`，测量中不改 LayoutParams）；`DialogBox` 先按自然高度测量固定区域（内边距+标题+错误行+按钮行），再把预算（可用高度的 85% 或窗口高度，`DialogFit.measureCapPx`）减去固定区域后的余量用 `DialogFit.scrollMaxHeightPx` 交给滚动区（无余量时保留 72dp 下限，绝不 0 px）。
> - **文字恒不透明 · 旋转重测**：`trackDialogText` 通过 `dialogTextColor`（`ink | 0xFF000000`）着色，在浅色（#FFFFFF/#EEF2F7）和深色（#101010/#1E2024）对话框表面上对比度均达 AA ≥ 4.5:1；旋转后 `resizeActiveDialog` 设置新宽度并对装饰视图调用 `requestLayout()`，按新宽度与新预算重新计算滚动上限。
> - **验证**：`sh tests/run-tests.sh`（**3228 项检查**）、`zipalign -c 4`、`apksigner verify`（v3-only 原密钥）、`aapt dump badging`（versionCode 20，8 个权限）。APK `NextStop-0.1.10.apk`（564,379 字节 · SHA-256 `88dcc073…848e1e`）。
> - **上一版（v0.1.9，versionCode 19）**：键盘(IME)内边距 · 对话框 85% 高度上限（`DialogFit`·`DialogBox`）· `parsePreMinutes` · `NOTI_PRE_ID` · 快捷指令指南名称。
> **v0.1.9 — 实际使用界面与错误全面审计：键盘(IME)内边距（`DialogFit.frameBottomPadding`）· 对话框 85% 高度上限（`DialogFit`·`DialogBox`）· N分钟前范围校验（`parsePreMinutes`）· 清理过期的提前提醒（`NOTI_PRE_ID`）· 快捷指令指南名称**
> - **实用改进 — 键盘不再遮挡输入框**：Android 11+ edge-to-edge 下按 `WindowInsets.Type.ime()` 内边距让出底部，键盘弹出时隐藏悬浮底部栏；`MainActivity` 增加 `adjustResize`。
> - **四个对话框统一为 85% 高度上限 + 可滚动正文 + 底部按钮固定（`DialogFit`, `MainActivity.DialogBox`）**：别名、JSON 备份恢复、信息对话框的按钮不再被内容或键盘挤出屏幕，移除了路线对话框的 `heightPixels * 0.86`。`SOFT_INPUT_ADJUST_RESIZE | SOFT_INPUT_STATE_HIDDEN`，旋转时重新计算窗口宽度（`resizeActiveDialog`）。
> - **审计发现并修复的问题**：N分钟前保存把 0→1、31+→30 并静默重存空值 → 用 `AlightSettings.parsePreMinutes`（ASCII 1~30）拒绝并提示；编辑路线时清空预计时间变成 20 分钟 → 保留原值；编辑路线把 `alertBefore` 归零 → 保留；到达提醒后提前提醒通知残留 → 清理（`NOTI_PRE_ID`, `clearNotifications`）；快捷指令 5 步指南改用 iOS 实际韩文名称（`자동화`·`도착`·`URL의 내용 가져오기`·`실행 전에 묻기`→`묻지 않음`）；无别名时隐藏 [별칭 지우기]；更新按钮显示当前步骤。
> - **验证**：`sh tests/run-tests.sh`（JVM + 真实套接字 + 本地 HTTP 桩，**3154 项检查**）、`zipalign -c 4`、`apksigner verify`（v3-only 原密钥）、`aapt dump badging`（versionCode 19，8 个权限）。6 种语言 README（韩语优先）。APK `NextStop-0.1.9.apk`（564,379 bytes · SHA-256 `91e982ae…749e3`）。
> - **先前版本（v0.1.8, versionCode 18）**：基于 SHA-256 内容指纹的备份变更检测（`backupSignature`）· HTML5 数字字符引用解码（`decodeNumericRefs`）· 对话框地区芯片 TalkBack 状态（`styleDialogChip`）· 17~18 位输入提示。
> **v0.1.8 — 基于 SHA-256 内容指纹的备份变更检测（`backupSignature`）· HTML5 数字字符引用解码（`decodeNumericRefs`）· 对话框地区芯片 TalkBack 状态（`styleDialogChip`）· 17~18 位输入提示**
> - **实用改进 — 基于 SHA-256 内容指纹的备份变更检测（`BackupCodec.backupSignature`、`BackupStamp`）**：最后一次 JSON 备份记录导出内容的 64 位十六进制 SHA-256 指纹，即使线路/收藏/最近/别名的数量不变，只要备注、站点、收藏状态或别名内容改变，卡片行就会变为 `이후 변경됨 — 다시 백업하세요`。没有指纹的 v0.1.5~v0.1.7 五字段记录仍按数量规则比较。
> - **深度审计修复（复现 + 回归测试）**：`AppUpdater.parseReleaseMetaTag` 现在解码属性值中的 HTML5 数字字符引用（`decodeNumericRefs`），`href="/releases&#47;tag&#47;v0.1.8"`、`rel="canon&#105;cal"` 按 HTML5 解析（`&#0;`、代理项、`> 0x10FFFF` → `U+FFFD`；C1 0x80–0x9F → windows-1252；单遍）。`MainActivity.styleDialogChip` 切换地区芯片时同步更新 TalkBack 选中状态（`setSelected` + `contentDescription`）。`BackupFiles.suggestedName` 将 17~18 位 epoch 限制到 `MAX_AT_MS`，预计时间 / N分钟前输入框对 17~18 位非法输入给出提示而不是静默忽略。
> - **验证**：`sh tests/run-tests.sh`（JVM + 真实套接字 + 本地 HTTP 桩，**3071 项检查**）、`zipalign -c 4`、`apksigner verify`（v3-only 原密钥）、`aapt dump badging`（versionCode 18，8 个权限）。6 种语言 README（韩语优先）。
> - **先前版本（v0.1.7，versionCode 17）**：下车提醒状态徽章（`badgeWarning`）· 选择芯片无障碍（`a11y_chip_selected`）· HTML5 标签打开状态（`isAsciiAlpha`）· 仅 ASCII 的大小写比较（`asciiEqualsIgnoreCase`）。**先前版本（v0.1.6，versionCode 16）**：HTML5 多词元 `rel`（`relHasCanonical`）· 到达通知测试预览（`previewLine`/`testOutcome`）· 返回时重新渲染（`needsResumeRender`）。**先前版本（v0.1.5，versionCode 15）**：`attrStep` · U+2028/U+2029 · `Lang.format` · `BackupStamp`。
> **v0.1.7 — 下车提醒状态徽章（`badgeWarning`）· 选择芯片无障碍（`a11y_chip_selected`）· HTML5 标签打开状态（`isAsciiAlpha`）· 完整 HTML5 标签名 · 仅 ASCII 的大小写比较（`asciiEqualsIgnoreCase`）**
> - **实用改进 — 下车提醒状态徽章 + 选择芯片无障碍（`AlertMode.badgeWarning`、`MainActivity.alertModeBadge`、`Lang` `a11y_chip_selected`）**：`ALERT ACTIONS`·`TEST` 卡片标题行显示当前提醒方式徽章（`소리 + 진동` / `진동만` / `진동만 · 권한 없음` / `무음`），无声或缺少通知权限时变为警告色；`choiceChip`（快速开始范围·线路·公交筛选·选择芯片）向 TalkBack 播报 `전체 (선택됨)` 这样的选中状态。
> - **深度审计修复（复现 + 回归测试）**：`AppUpdater.readHtmlTag` 按 HTML5 标签打开状态处理，`<3 <link rel="canonical" …>`、`<<`、`< b` 等零散 `<` 不再吞掉后面的 canonical 链接（`isAsciiAlpha`）；`parseReleaseMetaTag` 按到空白、`/`、`>` 为止的完整 HTML5 标签名判断 `<link`/`<meta`。标签、属性名、`rel` 与 meta `property`/`name` 比较统一为仅折叠 ASCII 的 `asciiEqualsIgnoreCase`，凯尔文符号（U+212A）与土耳其 ı/İ 不再折叠成 `href`、`property`、`canonical`。属性值内 `<!--`·`<![CDATA[`·`<?` 18 种、标签打开 9 种、标签名/折叠 13 种均有回归测试；并复核了 `TriggerServer` 的 U+2028/U+2029/C1/全角数字、`BackupStamp`、`BackupFiles` NOFOLLOW 与硬链接 `.part` 防护。
> - **验证**：`sh tests/run-tests.sh`（JVM + 真实套接字 + 本地 HTTP 桩，**3071 项检查**）、`zipalign -c 4`、`apksigner verify`（v3-only 原密钥）、`aapt dump badging`（versionCode 17，8 个权限）。6 种语言 README（韩语优先）。
> - **先前版本（v0.1.6，versionCode 16）**：HTML5 多词元 `rel`（`relHasCanonical`）· 码点标签长度预算 · C1 控制字符 · 到达通知测试预览（`previewLine`/`testOutcome`）· 返回时重新渲染（`needsResumeRender`）· TOCTOU 加固 · `MAX_AT_MS` 四位数年份上限。 **先前版本（v0.1.5，versionCode 15）**：HTML5 属性状态机（`attrStep`）· U+2028/U+2029 · `Lang.format` · `BackupStamp`。**先前版本（v0.1.4，versionCode 14）**：快捷指令 URL 复制成功状态强调（`CopyNote`）· 整体 150 ms 排空期限（`DRAIN_DEADLINE_MS`）· 0 字节流 64 次拦截（`HTML_ZERO_READ_LIMIT`）。**先前版本（v0.1.3，versionCode 13）**：`SafePrefs` · APK 符号链接防护 · `REQUEST_DEADLINE_MS` 5 秒期限 · `CountdownNote`。**先前版本（v0.1.2，versionCode 12）**：`AlertMode` · Host/Origin 403 · HTML5 `--!>` 注释。**先前版本（v0.1.1）**：快捷指令设置检查（`ShortcutCheck`）· 短区间预提醒在出发后立刻响的问题修正。

## 标签页与分区

| 标签页 | 分区 | 功能 |
| --- | --- | --- |
| **地铁** | `RIDE` · `LINE` · `STATION` | **快速开始**（最近乘车 · ★收藏 · 预设，一键开始 · ↔反向 · **✎ 昵称**，**快速搜索·筛选**（昵称·车站部分匹配，全部/★收藏/最近）），**一键通勤**（`CommuteShortcuts`：上班·下班·回家昵称优先 → ★收藏 → 最近，最多 2 个一键开始），**最近下车提醒记录**（`HistoryText`：线路名·完成时间·耗时摘要，最多 10 条仅本机，单条删除/全部清除，含 JSON 备份），进行中的倒计时（剩余时间、站数、**预计到达 HH:MM**、**±1 分钟/±2 分钟 → −1/+1/+5 分钟微调 · 实测平均应用 · 到达时间复制**、暂停/继续/取消），7 条线路 / 166 个车站：釜山地铁 1~4 号线、东海线（釜田–太和江）、釜山–金海轻轨、梁山线（老圃–北亭，**2026-12-31 开通预定**，2 号线梁山中央延伸段也标注开通预定）。先点乘车站再点目的站，[↔ 交换出发/到达]，**线路平均速度·换乘站提示**，支持全线路车站搜索。 |
| **公交** | `MY ROUTES` · `CURATED` · `REALTIME API` | 我的线路（添加/编辑/删除、持久保存、防重复、**我的线路搜索**（线路号·车站·类型·备注部分匹配）），15 条精选线路 + 筛选 **全部 / 釜山 / 梁山 / 城际** + **线路号·站名搜索**（2026-12-26 核实，包括老圃 → 通度寺新坪/石溪城际大巴，以及老圃↔梁山市区无直达城际大巴的说明），仅 10 条往返市区公交有 **[↔ 反向]**，公共数据门户 API 密钥保存入口（实时查询尚未接入），**JSON 备份·恢复**（备份复制·粘贴恢复·**导出到文件·从文件导入**（SAF，无额外权限，上限 4MB）·合并/覆盖·schema 1·上限 2MB·详细错误提示）。 |
| **连接与设置** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` · `APP` | iPhone 快捷指令 Webhook 服务器（端口 + 每次安装的随机令牌 + 可复制 URL + **快捷指令 URL 助手**（快速下车站·提前提醒选择 → 完整 URL 预览与复制） + 5 步韩文指南，显示启动失败原因）、视频暂停 / 振动与弹窗 / **到达振动模式**（标准·强·长·短） / **提醒声音** / 提前提醒（1~2 站或 N 分钟前）、`[下车提醒 + 暂停视频测试]`、GPS 状态（无 GPS 设备自动锁定）、自动/浅色/深色主题、两个 Liquid Glass 透明度滑块（底栏与卡片 0~100%）、5 种启动图标、**电池优化·后台限制检查卡片**（`BatteryGuide`：允许/省电/受限状态，打开允许页面），应用内更新（GitHub `WaraGe/NextStop`，SHA-256 校验）、**应用信息 · 诊断**（版本·8 项权限·166 站·15 条线路·我的线路数 **摘要徽章**）。 |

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
sh tests/run-tests.sh      # 桌面 JVM 单元测试（3228 项检查）
```

签名（仅 APK Signature Scheme v3，minSdk 28）：

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

发布用 keystore 位于仓库之外 `/workspace/nextstop-keystore/`（切勿提交 `*.jks` 或 `keystore.env`）。
证书 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

## 项目结构

```
AndroidManifest.xml        package dev.warage.nextstop · 5 个 <activity-alias> 启动图标
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3 标签 Liquid Glass 界面（快速开始搜索 · 反向 · 到达时刻 · 公交搜索 · 提醒声音 · 快捷指令 URL 助手 · SAF 备份文件 v0.0.9 · 应用信息摘要徽章 · 对话框调色板即时重绘 v0.1.0） · shortcut URL copy highlight v0.1.4 · v0.1.7 alertModeBadge header badge + choiceChip a11y
  QuickFilter.java         最近·收藏区间（昵称·车站·线路）与保存线路（号码·车站·备注）快速搜索·范围筛选 — 纯 Java（v0.0.8）
  NextStopService.java     前台服务：TriggerServer + RideCountdown + GPS 状态（单调 elapsedRealtime）
  AlightRunner.java        暂停媒体 + 振动（可选模式）+ 通知 + 应用内事件（声音/静音渠道）
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 临时音频焦点回退 + isMusicActive
  MetroData.java           釜山/梁山城市轨道线路·车站·各线路速度·换乘提示（gen_metro.py 生成）
  BusData.java             釜山/梁山/城际精选公交线路 + 搜索（v0.0.3）
  BusRoute/RouteCodec/RouteStore.java  模型（反向副本）、百分号编码、损坏恢复存储
  RideBook.java            最近乘车 · ★收藏 · 通勤预设 · 区间昵称 · 备份导入（v0.0.2，v0.0.3~v0.0.6 加强）
  BackupCodec.java         JSON 备份·恢复编解码（我的线路·乘车·昵称，schema 1，合并/覆盖，仅最上层成员·深度 64 v0.0.9，严格 \uXXXX·幂等导出 v0.1.0）— 纯 Java（v0.0.6） · v0.1.5 U+2028/U+2029 cleanup · strict ASCII string numbers
  BackupFiles.java         SAF 备份文件导出/导入助手（建议文件名·4MB 上限·严格 UTF-8）— 纯 Java（v0.0.9） · v0.1.2 symlink/0-byte-stream guard · v0.1.4 NOFOLLOW_LINKS open
  AppSummary.java          应用信息·诊断一行摘要徽章与备份导出摘要文案 — 纯 Java（v0.1.0）
  ShortcutCheck.java       快捷指令 Webhook 设置检查（服务器·令牌·局域网地址·通知权限 4/4 徽章、提示框与解决办法）— 纯 Java（v0.1.1）
  AlertMode.java           到达提醒状态一行（声音+振动 / 仅振动 / 关闭声音 / 静音 / 无权限）— 纯 Java（v0.1.2） · v0.1.7 badgeWarning header badge
  CountdownNote.java       乘车中时间修正一行与按修正总时间计算的进度 — 纯 Java（v0.1.3）
  CopyNote.java            快捷指令 URL 复制成功状态强调（`✓ URL 복사됨 · 地址 · 标签 · 预提醒`、`✓ 복사됨` 按钮、检查卡片提示）— 纯 Java（v0.1.4）
  BackupStamp.java         最后 JSON 备份时刻·当时数量一行（备份卡片说明、相同/之后更改）与存储编码 — 纯 Java（v0.1.5）
  SafePrefs.java           从 getAll() 快照按类型读取的 SharedPreferences 辅助类 — 纯 Java（v0.1.3）
  VibrationChoice.java     到达振动模式 4 种（标准·强·长·短）— 纯 Java（v0.0.4）
  ClockText.java           预计到达时刻 HH:MM（v0.0.2）
  RideCountdown.java       倒计时状态机（提前提醒 / 下车 / 暂停 / 取消，暂停中不产生事件）
  TriggerServer/UrlBuilder.java  本地 HTTP Webhook + URL 转义（16 连接上限 503、MessageDigest.isEqual） · v0.1.2 Host/Origin 403 · TE 400 · `Connection: close` drain · v0.1.3 `REQUEST_DEADLINE_MS` 5s deadline · async 503 reject · v0.1.4 DRAIN_DEADLINE_MS total drain · 503 reject tracking · ASCII hex · v0.1.5 U+2028/U+2029 label cleanup
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  纯 Java 核心（单元测试）
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  共用 Liquid Glass 框架
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  应用内更新（GitHub Releases + SHA-256，canonical/og:url 标签优先、严格 sha256sum 解析、损坏·过旧 APK 清理 v0.0.8、拒绝被预算截断的标签 v0.0.9，\uXXXX 四位校验·NextStop- 前缀清理 v0.1.0） · v0.1.2 HTML5 6-state comments `--!>` · CDATA `]]>` · DOCTYPE quotes · v0.1.3 symlink guards (isIntactApk · cleanupStaleApks · storeVerifiedApk · UpdateProvider) · v0.1.4 HTML_ZERO_READ_LIMIT zero-read stop · closed-quote prevSig · v0.1.5 attrStep HTML5 attribute state machine · linked updates dir refused · v0.1.7 HTML5 tag open/end tag open (isAsciiAlpha) · full tag name · asciiEqualsIgnoreCase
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

v0.1.10 未在真机验证的内容：**平板横屏下更新弹窗的实际渲染**（`CappedScrollView` 滚动高度与滚动）、旋转时 `requestLayout` 重新测量的体验、`dialogTextColor` 不透明文字的渲染。v0.1.9 未在真机验证的内容：**键盘(IME)内边距、底部栏隐藏与 `adjustResize` 体验**、对话框 85% 高度上限、旋转时窗口宽度重算与 `SOFT_INPUT_ADJUST_RESIZE`/`STATE_HIDDEN` 渲染、到达提醒后提前提醒通知的清理。 v0.1.8 未在真机验证的内容：**基于指纹的备份变更检测**（`BackupStamp`·`backupSignature` 卡片行的实际切换）、**HTML5 数字字符引用解码**（真实 GitHub 发布页 HTML 的 `&#47;` 链接）、切换对话框地区芯片后的 TalkBack 选中状态、17~18 位输入错误提示的显示。 v0.1.7 未在真机验证的内容：**卡片标题行提醒徽章**（`AlertMode.badgeWarning`·`alertModeBadge` 渲染与警告色）、**选择芯片的 TalkBack 朗读**（`a11y_chip_selected`）、真实 GitHub 发布页 HTML 的标签打开与标签名边界。v0.1.6 未在真机验证的内容：**到达通知测试预览**（`AlertMode.previewLine`·`testOutcome` 渲染）、从其他应用返回时的重绘（`needsResumeRender`）与通知开关即时刷新、Android 真机 `UpdateProvider.openFile` 的 `O_NOFOLLOW`·`S_ISREG` 路径（仅源码契约测试）、真实 GitHub 发布 HTML 的多词元 `rel`。v0.1.5 未在真机验证的内容：**最后 JSON 备份一行**（`BackupStamp` — 卡片说明的实际渲染与真实剪贴板成功/失败）、真实 Android 设备上的链接 `cache/updates` 拒绝、真实 GitHub 发布 HTML 的属性边界（`attrStep`）。v0.1.4 未在真机验证的内容：**快捷指令 URL 复制成功状态强调**（`CopyNote` — `✓ 복사됨` 按钮、状态行、检查卡片提示的实际渲染与剪贴板写入）、在真实 Wi-Fi 下客户端持续滴字节时 150 ms 后服务器槽位是否释放与 503 拒绝套接字清理、Android 上的 `LinkOption.NOFOLLOW_LINKS` 打开、真实 GitHub 发布 HTML 的引号边界。沿用先前版本的局限：**乘车中时间修正一行**（`CountdownNote`）与修正后进度条的实际渲染（文案与计算仅 JVM 测试和源码契约测试）、在真实设备与文件系统上的**符号链接拒绝**（`isIntactApk`、`cleanupStaleApks`、`storeVerifiedApk`、`UpdateProvider` — 仅本地 JVM 文件系统测试；Android `UpdateProvider` 仅源码契约测试）、真实 Wi-Fi 下 **slowloris 与超载 503 拒绝**的体验（仅本地套接字测试）、在 OPPO Pad Mini（OPD2515）等真机上的安装运行与倒计时卡片实际布局（360dp 预算与文案仅 JVM 单元测试）、真实 iPhone 快捷指令或其他网页触发的 Host/Origin 403 拒绝、SAF 文件选择界面、真实 GitHub 发布 HTML、真实视频应用的媒体暂停/无声通知渠道/振动模式，以及公共数据门户的实时到达 API（仅提供密钥保存钩子）。

## 许可证

GPL-3.0-only。见 `LICENSE` 与 `THIRD_PARTY_NOTICES.md`。
