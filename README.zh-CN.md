<div align="center">

# NextStop

[한국어](README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

在釜山或梁山乘车时，NextStop 会在下车前暂停视频，并通过振动和弹窗提醒你。

[v1.0.0 发布说明](docs/releases/v1.0.0.md) · [v0.1.43 发布说明](docs/releases/v0.1.43.md) · [最新 APK](https://github.com/WaraGe/NextStop/releases/latest) · [更新日志](CHANGELOG.md) · [v0.1.42 发布说明](docs/releases/v0.1.42.md) · [v0.1.41 发布说明](docs/releases/v0.1.41.md) · [v0.1.40 发布说明](docs/releases/v0.1.40.md) · [v0.1.39 发布说明](docs/releases/v0.1.39.md) · [v0.1.38 发布说明](docs/releases/v0.1.38.md) · [v0.1.37 发布说明](docs/releases/v0.1.37.md) · [v0.1.36 发布说明](docs/releases/v0.1.36.md) · [v0.1.35 发布说明](docs/releases/v0.1.35.md) · [v0.1.34 发布说明](docs/releases/v0.1.34.md) · [v0.1.33 发布说明](docs/releases/v0.1.33.md) · [v0.1.32 发布说明](docs/releases/v0.1.32.md) · [v0.1.31 发布说明](docs/releases/v0.1.31.md) · [v0.1.30 发布说明](docs/releases/v0.1.30.md) · [v0.1.29 发布说明](docs/releases/v0.1.29.md) · [v0.1.28 发布说明](docs/releases/v0.1.28.md) · [v0.1.27 发布说明](docs/releases/v0.1.27.md) · [v0.1.26 发布说明](docs/releases/v0.1.26.md) · [v0.1.25 发布说明](docs/releases/v0.1.25.md) · [v0.1.24 发布说明](docs/releases/v0.1.24.md) · [v0.1.23 发布说明](docs/releases/v0.1.23.md) · [v0.1.22 发布说明](docs/releases/v0.1.22.md) · [v0.1.21 发布说明](docs/releases/v0.1.21.md)

**v1.0.0** 是**最终稳定化正式版** —— 不新增功能，对全部代码、UI 与逻辑做最后一次审计并修正三处：① 存储空间清理扫描不再在 512 项处静默截断，只统计候选残留（`UpdateStorage.scanResult` · `ScanResult`），超过上限时优先检查最旧的项目（`entryMtimeNoFollow`），被截断时卡片、TalkBack 与诊断报告会标注 `· 512건까지만 검사(오래된 것 우선)`（`truncatedNote` · 5 参数 `spaceLine`）；② 诊断报告新增待安装 APK 的安装拦截原因行（`InstallCheck.blockReportLine` · `shortLabel` · `DiagnosticLog.Report.pendingBlock`）；③ 备份上限的标注改为十进制字节与字符数（`BackupFiles.limitLabel` → `4.19 MB` · `BackupCodec.limitLabel` → `2,097,152자`）。`versionName 1.0.0` · `versionCode 54` · 同样 8 个权限。回归测试 5970 项通过。

**v0.1.43** 在安装器打开前拦住**无法安装**的待安装 APK — 签名不一致、降级、包名不符，以及 `minSdk` 高于本机或 `versionCode` 与已安装应用相同，全部合并为一个判断（`InstallCheck.pendingBlock`），更新卡片与更新弹窗把 [安装] 换成禁用的 **无法安装** 按钮、连接到确认窗口的 [删除文件] 快捷按钮，以及原因和删除提示（此前只有卡片警告，安装窗口仍会打开）。**安装状态**缓存改为按 `versionCode|lastUpdateTime` 戳管理（`InstallCheck.installedStamp` · `installedStateStale` · `UpdateCenter.noteInstalledState`/`refreshInstalledState`），只有从安装页返回后包真的变化时才清空签名、versionCode 与待安装 APK 缓存。一次性 [撤销] 保管改为纯 Java **`UndoStash`** 持有器，并以单元测试固定一次性消费与「新记录阻断」规则。点按分类标签或 [记录摘要] 快捷按钮后，TalkBack 焦点移到重建的标签并滚动到可见区域（`focusChipView` · `pendingChipFocusTag`），快捷按钮朗读 `应用筛选：…`（`a11y_filter_shortcut`）。**诊断报告**新增 `待安装 APK 信息 · versionCode … · minSdk …`（`pendingMetaInfoLine`）、安装前提示和存储清理一行。深度审计修正了被阻止卡片上的空操作行、按与实际检查文件不同的文件生成的原因、重复的提前提示以及清空失败后残留的旧保管。回归测试 5894 项通过。

**v0.1.42** 加入**存储空间清理提示** — 以十进制 `KB`·`MB` 显示已下载的更新文件和旧的 `.idsig`/`.part` 残留占用，并提供一键[清理旧文件]（`UpdateStorage` · NOFOLLOW · 目录安全）。安全连接（TLS）失败从「其他失败」中分出独立的分类标签与计数（`FILTER_TLS="tls"` · 检查 8 键 · 下载 10 键 · `ACTION_TLS`），再次点按已选中的分类标签会清除回「全部」（`toggleClassFilter` · `isCategoryFilter` · `isClassFilter`），[记录摘要] 快捷按钮在只剩 1 个位置时优先给更近的失败一侧，位置 ≥2 时交替分配检查与下载（`summaryFilterShortcuts` · `SummaryShortcut` · `summaryCategoryLine` 隐藏 0 条分类）。当待安装 APK 的 `minSdk` 高于本机或 `versionCode` 与已安装应用相同时，会在安装前提前提示（`pendingCompatNotice`），成功详情新增 `待安装 APK 信息 · versionCode … · minSdk …` 一行（`pendingMetaInfoLine` · 9 参 `detailMessage`）。深度审计修正了 `nextAction(String)` 按 400 字详情分类、优先显示所选失败分类的下一步（`categoryNextAction`），并缓存已安装 `versionCode` 查询（`installedVersionCodeCache`）。

**v0.1.41** 会在重启应用后记住检查与下载记录的筛选选择（`update_history_filter` · `download_history_filter` · `migrateStoredFilter` · `cleanUpdateFilterPrefs` — 启动时清理并迁移一次，包括旧的 `download_filter` 值），检查记录达到 6 条以上时折叠为最新 5 条并提供 [查看全部]（`COLLAPSED_VISIBLE_RECORDS` · `visibleRecords`），在 [记录摘要] 中加入所选筛选状态行（已选筛选：… · `filterStateLine`）和失败分类快捷按钮（最多 2 个、总按钮不超过 6 个 · `visibleCategoryFilters` · `filterShortcutLabel`），[分享诊断] 首行也写入实际生效的筛选，且 [撤销] 确认框在主题·语言切换等界面重建后仍会保留（`undoDialogKind` · `canUndo` · `restoreUndoDialogAfterRecreate`）。深度审计修复了重建后撤销框消失、已消失分类的幽灵 `0` 状态行、旧筛选迁移优先级和 0 条分类快捷按钮。

**v0.1.40** 新增**清空记录后一次性 [撤销] 确认框**（[撤销]/[关闭] · 静态 volatile 暂存 · `CHECK_HISTORY_LOCK` · `undoClearCheckHistory`/`undoClearDownloadHistory`）、**[记录摘要] 失败分类行**（`summaryCategoryLine` — 仅显示 1 条以上的分类）、**HTTP 5xx · 4xx · 拦截专用下一步与分类名称标签**（`ACTION_HTTP_5XX` · `ACTION_HTTP_4XX` · `ACTION_BLOCKED` · `failureLabelWithClass` · 400 字详情分类）、**安装前兼容性检查**（`InstallCheck` · `installCompatibility` · `InstallArchiveCache` · `pendingInstallArchive` — 共享一次归档读取）以及**下载记录 10 条默认折叠为最新 5 条 + [查看更多]**（`COLLAPSED_VISIBLE_RECORDS`）。深度审计修复了 400 字详情分类遗漏、清空/撤销竞态、旋转丢失暂存、重复读取归档、键冲突与被拦截的安装仍打开安装器。

**v0.1.39** 把检查记录保留到 **最近 10 条**（`MAX_RECORDS` 10 · `MAX_RAW_CHARS` 16,384 · drop-oldest），并新增 **检查记录失败分类筛选** — `全部 · 成功 · HTTP 403 · HTTP 5xx · 超时 · 离线 · 其他失败`（`UpdateHistory.failureClassOf` · `visibleFilters` · `effectiveFilter` — 只绘制有记录的分类和选中的芯片，消失的分类回到全部，空记录不显示分类芯片）。**[分享诊断]** 标题下新增 **下载失败分类** 与成功率趋势一行（`categoryCountsLine` · `diagShareDownloadLine`）。待装 APK 的元数据用 **`PendingMetaCache`** 记录并与签名缓存共享一次归档读取（`readPendingArchive`）；**[记录摘要]** 对话框即使有 5 个纵向按钮也限制正文最大高度并滚动（`DialogFit.boxCapPx` — 滚动上限），不会把按钮挤出屏幕。深度审计修正了分享标题中消失的分类筛选、超出 10 条窗口的统计、空记录的孤立芯片、暂时读取失败的元数据缓存、5 按钮对话框按钮被裁切以及超过 `MAX_RAW_CHARS` 时整段历史被丢弃的问题。

**v0.1.38** 把下载记录保留到 **最近 10 条**（兼容旧的 3 条数据；`MAX_RAW_CHARS` 16,384），并把下载筛选芯片扩展为 **按失败分类筛选** — `全部 · 成功 · HTTP 403 · HTTP 5xx · 超时 · 校验不匹配 · 校验文件损坏 · 存储空间不足 · 其他失败`（`DownloadHistory.failureClassOf` · `visibleFilters` · `effectiveFilter` — 只显示非零分类和当前选中的芯片，消失的分类回到全部，`[重新下载]` 只出现在最新失败上）。**[记录摘要]** 对话框提供 `[复制]` · `[清空检查记录]` · `[清空下载记录]`（带数量确认框 · `showGlassDialogExtras`） · `[分享]` · `[确定]`，并显示 **成功率趋势**（`成功率趋势 · 之前 N 次 P% → 最新 1 次 Q% (上升/下降/持平)` · `checkTrendLine`）。剩余时间改为按 **最近 4 秒** 区间的速度计算（`UpdateProgress.EtaWindow` · `ETA_WINDOW_MS = 4,000` · `nowElapsedMs` 计入停顿时间），待安装 APK 的签名密钥指纹和匹配状态用 **`SignerCache`** 按路径 · 大小 · 修改时间记住（空指纹不缓存 · NOFOLLOW · `pendingSignerInfo`）。深度审计修复了分类过滤消失后隐藏新记录、旧 `failure` 过滤偏好、旧失败仍显示 `[重新下载]`、同一毫秒校验失败未比较 SHA、缓存空签名指纹以及每次渲染读取两次归档的问题。

**v0.1.37** 在下载时显示 **基于平均速度的剩余时间**（`44% · 621.00 KB / 1.41 MB · 剩余约 3 秒` — 不足 1 秒、已完成、chunked、超过 1 小时或重试时省略；`UpdateProgress.etaSeconds`、`etaText`），**[删除文件]** 会先用确认窗口（`DownloadHistory.deleteConfirmBody` — 文件名、十进制大小、SHA-256 前 12 位、警告）再问一次。成功详情加上 **待安装 APK 签名密钥行**（`signerLine`），待安装 APK 通过 `ShaMatchCache` 重新核对 SHA-256（NOFOLLOW），不符就删除。下载记录加上按结果的 **次数行**（`成功 1 · 取消 1 · 失败 1 · 校验文件损坏 ×1`，`countsLine`）；检查和下载记录都达到 3 条以上时用 **[展开记录]** / **[收起记录]** 收起（诊断按钮留在收起之外），**[记录摘要]** 对话框（`[复制]`、`[分享]`）汇总成功率、平均 ms 和最新失败。诊断报告增加 `download counts:` 行，分享标题带上下载统计；深度审计修复了待安装 APK 未复核 SHA-256、routes/rides prefs 未加保护、NextStopService/ThemePreference 的 `edit()` 未加保护。

**v0.1.36** 把校验失败细分为 **API 摘要不匹配**、**校验和不匹配** 与 **校验文件损坏**（`parseSha256Asset` 原因 `len65`/`name`/`two`/`empty`/`format` · `shaApiSummaryLine` · `shaAssetSummaryLine`），分块下载从开始就显示十进制接收大小（`0 B received · checking total size`）而不是百分比。已下载更新卡片新增文件摘要（`DownloadHistory.pendingSummary`）与 **[删除文件]**（`UpdateCenter.deletePendingApk` — 下载中拒绝 · 符号链接 NOFOLLOW 安全），有待安装 APK 时成功记录也可点开 `[复制]` · `[关闭]` · `[删除文件]` 详情。`DownloadHistory.wholeElapsed` 拒绝 `1e3`、`1.9` 这类指数/小数并拦截空时间行；深度审计修复了跟随符号链接的待安装 APK 读取、删除与下载开始的竞态、TriggerServer HEAD 408 正文、线程启动失败槽位泄漏和 NextStopService `getAll()` 保护。

**v0.1.35** 为下载记录加入**长按失败行复制**与**详情对话框 [复制]**，并新增**下载统计**一行（成功率 · 平均耗时 ms）以及**校验和与完整性失败的 SHA 前缀摘要**（`SHA 期望 01234567… · 实际 fedcba98…`）——长按失败的下载行会复制遮蔽令牌后的详情正文（`Views.tapCaption` 长按、`detailRowA11y`、`copyDownloadDetail` 的诚实空值/成功/失败提示），可重试的失败详情也提供 [复制]、[关闭]、[重新下载] 的纵向按钮列（`showGlassDialog` 9 参数）。`DownloadHistory.statsLine`（`最近 3 次中成功 1 次（33%）· 平均 965 ms`）显示在下载记录标题下，诊断报告中加入 `download stats:` 行，校验和/完整性失败只显示期望与实际 SHA 的前 8 位十六进制并仅保存 16 位（`cleanSha`、`shaPrefix`、`shaSummaryLine`、`AppUpdater` `shaOut`、`UpdateCenter`）。深度审计修复了被拒绝的 HEAD 响应仍带正文的缺陷，并把 `TriggerServer` 的 listen backlog 从 8 提高到 128，消除了 28 个并发客户端超时的偶发失败。

**v0.1.34** 为下载记录加入**下载失败详情对话框与 [重新下载]**，并把进度行改为 **TalkBack polite live region** — 点击失败的下载行（48 dp `Views.tapCaption`）会显示遮蔽令牌后的完整原因（最多 200 字）、时间、耗时 ms、分类与下一步（`DownloadHistory.isFailure`、`detailTitle`、`detailMessage`、`detailA11y`、`nextAction`），若该失败可重试且仍有新版本，则 **[重新下载]/[关闭]** 会重新检查并下载同一版本（`retryable`、`startRedownload` → `checkThenDownload`）。进度行只在**朗读分段**（`UpdateProgress.announceBucket` — 已知总大小时每 10%，未知时每十进制 1 MB）或阶段（`announceKey`）变化时改写说明，TalkBack 不再每 64 KB 读一次。交叉补丁：下载耗时改用单调时钟（`UpdateProgress.elapsedMs`），延迟取消判定、工作线程清理与 `DOWNLOAD.complete()` 共用同一 `DL_LOCK`，下载记录的读改写由 `DOWNLOAD_HISTORY_LOCK` 保护。

**v0.1.33** 为更新卡片加入**下载记录（最近 3 条）**，让手风琴的**整个标题行**都可点按，并把进度条改为**十进制** KB/MB — `DownloadHistory` 结构化保存下载结果（成功、取消、失败、存储空间不足、SHA）以及尝试次数、耗时 ms 与失败分类，并提供全部/成功/失败筛选标签（`전체 3` 数量徽章）、`[받기 이력 비우기]` 确认对话框和诊断报告中的 `download history` 区块（筛选保存在 `download_filter`，空记录渲染时不会覆盖）。`Views.disclosure` 与设置分组的箭头不接收点击或焦点并填满行高，箭头、下方空白与标题均可切换（TalkBack 只读一个节点）；`UpdateProgress.barState`、纯色 `Views.SliderTrack` 横条、十进制 `size`/`format` 与不可变 `DownloadProgress` 快照驱动进度。交叉补丁修复了 `maskTokens` 把 `Authorization: Bearer ghp_…` 二次遮蔽成 `Bearer ******`（现为 `Bearer ***`）以及 1 字符头部值泄漏，并修正了首次渲染取消按钮顺序与验证后取消（`isDelivering` → `shouldOpenInstallAfterResult`）。NextStop 原本没有 `?` 帮助切换，故未替换。

**v0.1.32** 让更新卡片的检查记录可以**折叠与展开**，点按失败行可查看**失败详情**——记录达 3 条以上时只保留最新 1 条，并以**[查看全部]**展开（`UpdateHistory.collapsible`、`visibleRecords`、`toggleLabel`），展开状态保存在 `AccordionPrefs` 白名单内的 `ui` 偏好 **`open.update_history`**，重启后仍保留。点按失败行会用现有共用对话框显示经过令牌遮蔽的**原始原因（最多 400 字，`MAX_DETAIL_CHARS`·`Record.detail`·`sanitizeDetail`）**、耗时 ms、分类与下一步行动，并提供**[复制]**按钮。**[分享诊断]** 带有主题 **`NextStop v0.1.32 진단`**（`EXTRA_SUBJECT`）与页首（`NextStop v0.1.32 업데이트 진단 · 필터 선택: … · 최근 성공률`，`diagShareBody`）；没有可分享的应用时改为复制并提示 `공유 앱이 없어 복사했습니다`。`AppUpdater.storeVerifiedApk` 在 `mkdirs` 前拒绝符号链接缓存目录，`.part` 仅在普通文件时删除（`deletePart`），并与 `cleanupAfterVerified` 共用清理范围，保留无关的 `*.part`。深度审计修复了损坏偏好中未加保护的 `getAll()`（`intSetting`、`stringSetting`、`AlightRunner.prefText`、`Views.disclosure`、`LiquidGlassDrawable`、`GlassDock`）、`isSymlink` 的 fail-open，以及待安装偏好写入异常导致已验证下载被判为失败的问题。

**v0.1.31** 为应用内下载加入**重试进度提示（重试 1/2）和取消**——重试时进度行显示 `重试 1/2`（`UpdateProgress.retryLabel`），下载期间卡片出现**[取消下载]**按钮（`UpdateCenter.cancelDownload` 中断工作线程：重试等待立即结束，正文传输在下一个分块停止，只删除 `.part` 并保留待安装 APK）。检查历史扩展到**最新 5 条**（`MAX_RECORDS = 5`），失败原因由 **`maskTokens`** 脱敏（幂等——GitHub 令牌、Authorization/X-Api-Key 头、Bearer 令牌、URL 凭据和秘密查询参数），超时原因附上检查预算 **`시간 초과 (16초 예산)`**，整个下载受 **3 分钟预算**（`DOWNLOAD_TOTAL_MS = 180000`）和纳秒精确的 `UpdateCheck.expired` 约束。`startCheck` 防止静默自动检查抢占手动回调，`execute()`/`MAIN.post` 被拒绝时重置 `SingleFlight` 槽位。

**v0.1.30** 为应用内更新加入**下载重试（最多 3 次，800/1,600 ms）**和 `.part` 清理——`AppUpdater.downloadWithRetries` 在失败后等待 800 ms → 1,600 ms 并用新的 `.part` 重试，声明的 `Content-Length` 超过 64 MB 时在读取前拒绝，正文短于声明长度时以 `short read` 重试（ENOSPC 立即停止并给出专门提示）。检查历史会保存**耗时（`elapsedMs`）**并显示在卡片行（`성공 · 12-29 17:40 · 1,200 ms`）与诊断报告；`.sha256` 资产改用**严格逐行解析**（`parseSha256File`——拒绝两个不同的哈希、文件名中的哈希和 65-hex），`reconcileSha` 拒绝不一致。同时修复了 `UpdateCheck` 时钟减法溢出、`openFollowingRedirects` 套接字泄漏以及 `Error` 后遗留的 `.part`。

**v0.1.29** 为更新历史的筛选标签加上**数量徽章**，并用一行汇总近 3 次的成功率——标签显示 `전체 3` · `성공 2` · `실패 1`（`UpdateHistory.count` · `chipLabel`），记录下方显示 `최근 3건 중 성공 2건 (67%)`（`summaryLine`）。更新检查改由新的纯 Java `UpdateCheck` 在 **16 秒总预算**（`TOTAL_MS = 16000`——首次 5 秒 + 暂停 1 秒 + 回退 10 秒）内完成，每一跳的超时按剩余预算收缩（`hopTimeout`），防止按钮连点（`if (updateBusy || updateChecking) return;`），检查中的回调**最多 4** 个（`MAX_QUEUED_CALLBACKS`）。交叉补丁：`UpdateHistory.httpStatus` 只识别独立单词的 HTTP 状态码（拒绝 `myhttp 500`），HTTP 优先于离线和超时分类，`isHostOnlyOffline` 仅把只含 GitHub 主机名的 DNS 失败判为离线。同时修复了损坏 prefs 写入保护（`available` · `pendingApk`）、旧记录遮挡 `[下一步]` 以及 `hopTimeout` 向上取整溢出。

**v0.1.28** 为更新卡片的检查记录添加 **全部/成功/失败 筛选标签**，并新增 **[分享诊断]** 按钮——记录为 0 条时标签隐藏，所选筛选在旋转后保留，清空记录时回到全部（`UpdateHistory.FILTER_ALL` · `FILTER_SUCCESS` · `FILTER_FAILURE` · `filterLabel` · `filter` · `emptyFilterText`）。[分享诊断] 通过 `ACTION_SEND` text/plain 发送已遮蔽的诊断报告（不新增权限），无法打开分享窗口时改为复制到剪贴板。`AppUpdater` 以 `parseDigestSha256` 只接受 `sha256:` 或 64 位十六进制摘要（拒绝 `sha512:`/`md5:`），并保持 JSON 嵌套上限 `MAX_DEPTH = 64`；`UpdateCenter.startCheck` 对失败与成功路径的 prefs 写入都加了 `RuntimeException` 保护。

**v0.1.27** 将更新卡片的检查记录接入**诊断日志**，并为**每种失败给出下一步** — 最近三次检查会写入 `DiagnosticLog` 报告（`update history`），并可用[复制诊断]按钮直接复制（成功/失败提示分开）。最后一次检查失败时，[下一步] 提示会按原因给出一行操作（`UpdateHistory.nextAction` — 离线 → 检查网络连接 · HTTP 403 → 15 分钟后重试或[打开发布页面] · 超时 → 检查连接后重试）。`AppUpdater` 将 `api.github.com` 下载路径限定为本仓库的 `releases` 子路径（`isAllowedReleasesApiPath`），把资源选择绑定到发行版自身版本的精确 `NextStop-<ver>.apk` · `.apk.sha256`（`pickApkAsset` · `pickShaAsset`），并修正了错误文本清理（`cleanUpdateError`）、失败后残留的“已是最新版本”以及 `fallbackRelease` 标签与下载规则的匹配。

**v0.1.26** 在更新卡片上加入**3 行检查记录** — 最近三次检查的成功/失败、时间，以及按**离线 · 超时 · HTTP 403 · 响应格式错误**分类的失败原因（`UpdateHistory`）。可用[清除记录]（确认窗口）清除，新版本或待装 APK 变化时会清理旧的展开状态（`update_notes_open` · `update_sha_open`）。`AppUpdater` 将 GitHub 发布下载路径绑定为严格的 `<tag>/<asset>` 两段（`v<ver>/NextStop-<ver>.apk` · `.apk.sha256`，`releaseDownloadPath`），并加入空剪贴板拒绝、重试成功后清除残留错误提示、检查异常记录 `last_ok=false`。深度审计把换乘连接编辑改为按第一段键查找（`moveFirst` · `dropThirdFirst`），修正未来时间的等待恢复、阻止搭乘超过 6 小时的等待、恢复后重新拉起服务通知（`resumeTransferWait`）以及第 3 段等待的 TalkBack 文案。

**v0.1.25** 加入了**编辑换乘连接**：用第一段的别名给连接命名（[✎ 名称]）、用[上]/[下]调整顺序、用[去掉第 3 段]把 3 段连接缩成 2 段（`TransferLink.move`、`withoutThird`、`dropThird`，复用 `Link.valid` 与 `put` 校验）。更新卡片把[打开发布页面]单独一行、[复制地址]·[分享]放在第二行，避免在 600dp、360dp 被截断；待装 APK 的 `SHA-256` 默认显示短格式并可[查看完整 SHA-256]（`UpdateCenter.shaOpen`）。`AppUpdater` 仅允许本仓库的 `https://github.com/WaraGe/NextStop/releases/…` 页面（`isAllowedReleasePageUrl`），校验资源 `size` 上限（拒绝 0、负数和过大值，`isAllowedAssetSize`），`summarizeBody` 以线性扫描去除 `#`（`stripLeadingMarker`），防止边界触感时钟回退溢出，并按进程缓存已安装签名指纹。

**v0.1.24** 用**换乘连接列表**（最多 8 个）管理换乘连接，每个连接可串成 **3 段**（换乘 2 次）路线（`TransferLink`）。列表卡片提供[开始]与[解除连接]，收藏区间可用[＋ 3 段: …]追加第三段。换乘等待通知也显示已过时间（`· 4 分钟`，每 30 秒刷新）。`AppUpdater` 将下载资源主机收窄为 `objects.githubusercontent.com` 与 `release-assets.githubusercontent.com` 精确匹配并应用 `DOWNLOAD_URL_MAX = 2048`，更新卡片新增签名密钥指纹与长发布说明的[更多]/[收起]。

**v0.1.23** 完善“换乘等待”界面：显示**等待已过**时间（`환승 대기 N분째`，每 30 秒刷新）与下一段摘要（别名、方向、站数、预计分钟、提前提醒计划）；`[환승 취소]` 首次点击变为**取消确认**，须在 4 秒内再按一次（`TransferLink`）。等待状态在重启后恢复；水晶玻璃标签栏修复同格拖动误触、多指与栏外松手，边界振动限 45ms；`AppUpdater` 将重定向、标签与下载跳转限制在本仓库路径。

**v0.1.22** 让下车提醒的[再次乘车]与最近下车记录中的[再次乘车]沿用上一次乘车的 ±分钟修正值作为预设；把两个 ★收藏区间连接起来，第一段结束后进入“换乘等待”状态，醒目显示下一条线路、方向和目的地，只有按下[确认乘车]才会开始第二个计时器（等待时间不计入实测平均；`TransferLink` · `RideRestart`）。数字输入框的草稿在重绘、重建后保留文字与错误提示（`NumericInput.Draft`），更新卡片显示发布说明摘要、APK 大小（MB）与待安装 APK 元数据。

**v0.1.21** 为提前提醒、换乘站与下车提醒全部加上行程操作按钮（[+5 分钟] · [到达完成] · [暂停/继续]，下车提醒 [确认] · [再次乘车]），新增未确认时再振动一次（默认关闭 · 10/20/30 秒 · 仅一次）与语音提示速度（0.8×/1.0×/1.3×）、简短朗读、按提醒类型开关。所有数字输入框统一为：点击用滚轮选择器选取、−/+ 每次调 1、数字键盘直接输入；超出范围的输入立即以 `잘못된 값입니다 (허용 범위: …)` 拒绝（`Views.numberBox` · `NumericInput` · `AlertFollowUp`）。

**v0.1.20** 在行程通知上加入了**通知操作**按钮（[+5 分钟] · [到达完成] · [暂停/继续]），并在设置中加入了语音**试听**与**仅耳机/蓝牙时朗读**（`VoiceRoute` · `VoiceAnnouncer`）——不新增权限，v0.1.19 的水晶玻璃标签栏与主数字首页保持不变。

## 快速开始

选择地铁线路和起终点，或保存公交路线。确认预计用时和提前提醒时间，启动倒计时。常用路线可以收藏。没有 GPS 的平板可通过 iPhone 快捷指令的位置自动化调用本地 Webhook。

可分享预计到达时间并比较历史行程。估算不含候车和换乘时间，票价和时刻表请以运营方公告为准。

剩余站数按时间比例估算，因此显示为 **`시간 기준 약 N정거장`**（`StopEstimate`）。站数未知的公交线路会在出发前说明提前提醒改为按分钟，并可修改。因延误修改时间后，会先在卡片顶部显示**预计到达时间变化**（`DelayNotice`）。

在设置 › 下车提醒行为中开启**语音提示**后，提前提醒、换乘站与下车提醒会由设备的 TTS 引擎朗读（`VoiceGuide`），无需额外权限，戴耳机看视频或听音乐时也不会错过下车。

**v0.1.19** 首页以 40sp **主数字**（剩余站数或分钟）、细进度条和一个核心按钮为主，其余详细说明收进可折叠的“详情”手风琴（`UiSpec`：8 · 16 · 24dp 间距、同心圆角等 9 条公式）。底部悬浮标签栏（`LiquidGlassTabBar`）是**霜冻模糊 0%** 的清晰半透明**水晶玻璃**胶囊：外层胶囊与选中胶囊都是半透明玻璃，细高光边框和顶部镜头高光只属于标签栏玻璃本身（拖动选择、1.07× 放大、弹簧吸附、触感反馈）。

## 权限（最小化）

`INTERNET`、`ACCESS_NETWORK_STATE`、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、
`POST_NOTIFICATIONS`、`VIBRATE`，可选 `ACCESS_FINE_LOCATION`（仅在开启 GPS 时请求）、
`REQUEST_INSTALL_PACKAGES`（仅用于应用内更新的系统安装界面）。

没有 `ACCESS_BACKGROUND_LOCATION`、`SYSTEM_ALERT_WINDOW`、存储权限、root、Xposed/Zygisk。
备份文件通过无需额外权限的 SAF（系统文件选择界面）读写。

<details>
<summary>构建与测试</summary>

需要：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`、`d8`、`zipalign`、`apksigner`）。不使用 Gradle。

<div align="left">

```bash
./build.sh                 # → nextstop-unsigned.apk（使用 ANDROID_HOME 或 /workspace/.cache/toolchain/sdk）
sh tests/run-tests.sh      # 桌面 JVM 单元测试（5970 项检查）
```

</div>

签名（仅 APK Signature Scheme v3，minSdk 28）：

<div align="left">

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

</div>

发布用 keystore 位于仓库之外 `/workspace/nextstop-keystore/`（切勿提交 `*.jks` 或 `keystore.env`）。
证书 SHA-256：`1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`。

</details>

## 许可证

GPL-3.0-only。见 `LICENSE` 与 `THIRD_PARTY_NOTICES.md`。

[旧版说明](https://github.com/WaraGe/NextStop/blob/dc32e150036d0bc69c79eb25cd357769753162e9/README.zh-CN.md)

<details>
<summary>更多链接</summary>

[v1.0.0](docs/releases/v1.0.0.md) · [v0.1.43](docs/releases/v0.1.43.md) · [v0.1.42](docs/releases/v0.1.42.md) · [v0.1.41](docs/releases/v0.1.41.md) · [v0.1.40](docs/releases/v0.1.40.md) · [v0.1.39](docs/releases/v0.1.39.md) · [v0.1.38](docs/releases/v0.1.38.md) · [v0.1.37](docs/releases/v0.1.37.md) · [v0.1.36](docs/releases/v0.1.36.md) · [v0.1.35](docs/releases/v0.1.35.md) · [v0.1.34](docs/releases/v0.1.34.md) · [v0.1.33](docs/releases/v0.1.33.md) · [v0.1.32](docs/releases/v0.1.32.md) · [v0.1.31](docs/releases/v0.1.31.md) · [v0.1.30](docs/releases/v0.1.30.md) · [v0.1.29](docs/releases/v0.1.29.md) · [v0.1.28](docs/releases/v0.1.28.md) · [v0.1.27](docs/releases/v0.1.27.md) · [v0.1.26](docs/releases/v0.1.26.md) · [v0.1.25](docs/releases/v0.1.25.md) · [v0.1.24](docs/releases/v0.1.24.md) · [v0.1.23](docs/releases/v0.1.23.md) · [v0.1.22](docs/releases/v0.1.22.md) · [v0.1.21](docs/releases/v0.1.21.md) · [v0.1.20](docs/releases/v0.1.20.md) · [v0.1.19](docs/releases/v0.1.19.md) · [v0.1.18](docs/releases/v0.1.18.md) · [v0.1.17](docs/releases/v0.1.17.md) · [v0.1.16](docs/releases/v0.1.16.md) · [v0.1.15](docs/releases/v0.1.15.md) · [v0.1.14](docs/releases/v0.1.14.md) · [v0.1.13](docs/releases/v0.1.13.md) · [v0.1.12](docs/releases/v0.1.12.md) · [v0.1.11](docs/releases/v0.1.11.md) · [v0.1.10](docs/releases/v0.1.10.md) · [v0.1.9](docs/releases/v0.1.9.md) · [v0.1.8](docs/releases/v0.1.8.md) · [v0.1.7](docs/releases/v0.1.7.md) · [v0.1.6](docs/releases/v0.1.6.md) · [v0.1.5](docs/releases/v0.1.5.md) · [v0.1.4](docs/releases/v0.1.4.md) · [v0.1.3](docs/releases/v0.1.3.md) · [v0.1.2](docs/releases/v0.1.2.md) · [v0.1.1](docs/releases/v0.1.1.md) · [v0.1.0](docs/releases/v0.1.0.md) · [v0.0.9](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [竞品分析](docs/BENCHMARK.md) · [docs/SOURCES.md](docs/SOURCES.md)

</details>

</div>
