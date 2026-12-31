# S1 实现与验证记录

日期：2026-10-01。对象：内部合成资料开发增量；完整首版验收仍以[验收场景](acceptance.md)为准。这里区分工程、行为测试、设备证据与待验证项，不作为真实密码使用或发布结论。

## 构建与设备

- Debug `0.1.0-dev`，`com.localpasswordmanager.app.dev`；Release 尚未正式签名。
- JDK 17.0.20、Gradle 8.14.5、AGP 8.11.1、Kotlin 2.2.20、compile / target SDK 36；原生[重建入口](development.md)。
- 独立 AVD `local_password_manager_api36` / `emulator-5580`，Google APIs x86_64 Android 16 / API 36；fingerprint `google/sdk_gphone64_x86_64/emu64xa:16/BE2A.250530.026.F3/13894323:userdebug/dev-keys`，补丁 2025-07-05，emulator 37.1.11.0。
- 使用现有 SDK / JDK 新建专用 AVD，没有启动或清理旧 AVD；测试仅重建 debug APP 自身 `noBackupFilesDir/vault` 合成数据。设备飞行模式值为 `1`。

S1 基线安装包 SHA-256（下列 7 项 UI、进程重开及合成扫描的测试对象；快捷解锁增量另列）：

| 对象 | SHA-256 |
| --- | --- |
| Debug | `5B380A2733CB67A0307CF5F45F6433CAFBCE70A70280367B8183BF146134F0B6` |
| Release unsigned | `F27117168F3BDA33FA891050E0DC329EC1A32DB8F8EA846C239DD90F2F5D0D1A` |

## 已完成证据

| 验证 | 实际结果 | 入口与范围 |
| --- | --- | --- |
| 密码库 JVM 行为 | 12 tests，0 failures / errors / skipped，39.040 秒 | `:vault-core:test`；[核心模块](../vault-core/README.md) |
| 主密码等待策略 | 2 tests，0 failures / errors / skipped | `:app:testDebugUnitTest`；单调时间、部分秒、失败成本上限和成功重置 |
| 工程与 lint | Debug、Release、androidTest APK 构建及 lint 通过 | `scripts/android.ps1`；制品校验开启，版本锁定 |
| 最终 Manifest 静态边界 | Debug / Release 均通过 | `scripts/check-package.ps1`；无 INTERNET、禁备份、两代规则、无导出 provider |
| Android 设备 UI | 7 tests，0 failures / errors / skipped，273.310 秒 | `S1UiTest`；专用 Android 16 AVD |
| 独立进程重开 | 建立夹具 1 项通过；旧进程退出确认；新进程只读验证 1 项通过 | `scripts/check-process-restart.ps1`；原值可读、文件字节不变 |
| 合成资料落盘与日志扫描 | 3 个文件、8 个标记、3 种编码，0 命中 | `scripts/check-synthetic-data.ps1`；目标 APP 私有目录与其 UID 日志 |
| 文档结构与引用 | 通过 | `scripts/check-docs.ps1`；不替代 APP 验证 |

核心行为覆盖五字段 Unicode / emoji / 组合字符 / CRLF / 空格原值往返；密码错及裁剪变体拒绝；重复建库不覆盖；明文标记扫描；名称/账号/host 派生搜索；8 类损坏（含终止块 HMAC、尾随、截断、负长度与超大 KDF 请求）；4 个提交故障点；目录同步失败及回退同步持续失败保全加密旧副本；版本冲突；字段上限/未配对 surrogate；正在写入时锁定立即撤销后续访问。

Android 层目录同步使用真实 `Os.open` / `Os.fsync`，候选保存后才返回成功。错误密码或损坏不销毁文件。主密码冷却时间保留在进程内，后台不清除；正在解锁时不重复排队。进程重启后的本机等待不抵抗离线猜测。

设备 UI 覆盖确认不一致不建库、字段原值保存与搜索、错误主密码、Activity 重建、后台迟到解锁不能重新授权、旧授权代次不能复制、敏感剪贴板与原值、同文及整份 ClipData 再复制后保留新内容、自有内容到期清理、Home 后跨期限返回清理、窗口安全标志、SavedState Bundle 无合成秘密，以及未保存表单继续编辑/明确丢弃且库文件不变。

首轮 UI 为 6/7 通过，1 项因测试先查存在、再读节点时页面切换产生竞态；改为每次读取一次节点快照后，最终 7/7 通过。断言、超时及场景没有削弱，没有跳过。原失败报告保留在 `output/verification/first-ui-run/`，最终 XML 在 `output/verification/ui-final.xml`。

独立进程检查先建立合成库，再强制停止 APP 并用 `pidof` 确认旧进程不存在，最后由新进程解锁读取；读取检查不写库，库文件摘要保持一致。私有目录与目标 APP UID 日志扫描检查 UTF-8 / UTF-16LE / UTF-16BE 合成标记，没有命中。扫描仅覆盖本次标记与读取到的文件，不替代正式密码学审查或所有外流路径验证。

可再生原生报告在 `vault-core/build/reports/tests/test/`、`app/build/reports/tests/testDebugUnitTest/` 与 `app/build/reports/androidTests/connected/debug/`；独立证据在 `output/verification/process-restart.txt`、`output/verification/synthetic-scan.txt`。lint 没有错误，仍报告固定依赖有新版本、图标 v26 目录冗余及缺少 monochrome 图标等警告；未通过抑制规则隐藏。

## 模拟器快捷解锁增量

日期：2026-10-01。Debug / 标准 Android Emulator 在已有库的解锁页新增“一键解锁测试库”，使用现有合成口令正常认证；不自动登录，不修改主密码，不保存用户口令，不重建或覆盖库。Release 对应 source set 为空实现。

Debug / Release / androidTest 构建、APP 2 项单元测试及两种构建的 lint 通过。首次增加 `lintRelease` 时发现 release unit test 配置未锁定既有 JUnit / Hamcrest，已只补充这两个配置的锁定范围，版本不变；随后按严格锁定方式检查。

在当前专用模拟器保留现库执行 `QuickUnlockProbe`：1 test 通过，9.842 秒；不输入主密码即可解锁，主动锁定后再次解锁，文件字节与测试前完全一致。原生记录在 `output/verification/quick-unlock.txt`。本轮没有重跑会重建夹具的 S1 套件；上方 7 项 UI、进程重开及扫描属于基线证据。

最终 Debug / Release Manifest 检查通过。逐个 DEX 检查合成口令、快捷按钮文案和 test tag：Debug 三项均存在，Release 三项均不存在。

快捷解锁增量安装包 SHA-256（后续 UI 打磨安装包另列）：

| 对象 | SHA-256 |
| --- | --- |
| Debug | `7AA348A022C332F495FAA43312A2F4C59A6E5F5DE59A04923B0DD7F91F60800F` |
| Release unsigned | `9906D3706F71FEC478579EFF7449334F17ECC450251CDDFDB8E4DC2E891385D5` |

## 视觉与交互打磨增量

日期：2026-10-01。沿用现有 Compose / Material 3，五个页面统一森林绿、暖白与系统深色、卡片、字体层级和本地图标；接入搜索清空、同一授权代次的列表位置、表单展开尺寸反馈、IME Done、复制按钮短暂成功状态、密码隐藏倒计时及忙碌 / 错误反馈。生产认证、存储、锁定和剪贴板判断未改。完整设计与当前覆盖分别见[体验规格](experience-spec.md)。

最终生产源通过 APP 2 项单元测试、Debug / Release / androidTest 构建及两种构建 lint；新增探针和失败诊断随后通过 androidTest 构建与 debug lint。严格依赖锁定及制品校验保持开启。Debug / Release 最终 Manifest 均无 INTERNET、禁备份并保留两代排除规则；逐个 DEX 检查确认快捷解锁的合成口令、文案和 test tag 在 Debug 存在、Release 缺失。

UI 打磨增量安装包 SHA-256（后续品牌增量另列）：

| 对象 | SHA-256 |
| --- | --- |
| Debug | `82F057929755276BCEAAD4D1620FBBD4AA1F33D68D4516730516A51C8BAD7A69` |
| Release unsigned | `A5DD269495B2E1E91522BB80A136824986F11DF9BB97F7CAC48A46319699A9D1` |

`UiPolishProbe` 在已有合成库的 `emulator-5580` 完成 2 项只读检查，0 failures / skipped，41.771 秒。它先核验库仅有一条完整已知 S1 夹具，五字段全部匹配；不建库、不保存、不删库，前后 KDBX 字节完全相同。覆盖普通界面、`font_scale=1.5` / 系统深色五页面与主要控件可达性、搜索清空、列表上下文、未保存继续编辑 / 丢弃及后台锁定；系统字体和夜间模式原值由 `finally` 恢复。

10 张 PNG 通过本应用 View 树软件绘制并实际查看，始终启用 `FLAG_SECURE`，仅导出上述完整已知夹具。图像在 `output/verification/ui-polish-images/ui-polish/`，原生结果在 `output/verification/ui-polish-probe.txt`。首轮 1 / 2 失败来自清空搜索断言把浮动标签也当作正文；已改为精确核对 `EditableText` 为空，同时保留前后结果数量、原场景与超时。原失败在 `ui-polish-first-probe.txt`。

完整 S1 回归使用新建独立 AVD `local_password_manager_ui_regression` / `emulator-5582`，只重建该设备 debug APP 自身的合成库；用户现有 `5580` 保留数据。首轮 6 / 7 通过，451.329 秒；`backgroundDuringUnlockDoesNotRestoreExpiredAuthorization` 在第二次解锁后等待列表超时，旧认证完成与旧授权撤销的断言已经通过。原样聚焦重跑再次超时，152.926 秒；追加只输出页面、忙碌 / 等待 / 错误布尔和合成输入相等结果的失败诊断后，两次聚焦重跑通过（36.592、136.106 秒）。生产源、认证门禁、原断言及 120 秒超时未改；键盘动画下触摸时序是候选原因，尚未确认，不把重跑通过称作根因修复。

第二次完整回归仍为 6 / 7，514.745 秒，同一处等待超时。初版诊断错误地捕获 `Exception`，未覆盖 Compose 1.9 直接继承 `Throwable` 的 `ComposeTimeoutException`；查验本地库后已精确捕获该类型。修正捕获后的聚焦 1 项通过（31.666 秒），相邻剪贴板 / 后台解锁 2 项通过（123.052 秒），仍未取得原超时的认证状态现场。

测试现已在解锁真实触摸前增加同步：按钮 enabled、完整可见，按钮几何和原生窗口 / IME 快照连续真实时间 250 ms 稳定且没有待布局；未完整可见则重新滚动。保留系统键盘与动画、物理 `performClick`、原场景、安全断言和认证 120 秒超时，没有语义点击替代或跳过。此改动补强输入同步，不宣称已经确认原失败的根因；补强后聚焦后台解锁 1 项通过，33.351 秒，完整 `S1UiTest` 最终 7 / 7 通过，0 failures / skipped，301.011 秒。最终原生结果在 `output/verification/ui-polish-s1-final.txt`。

原始证据保留在 `output/verification/ui-polish-s1-regression.txt`、`ui-polish-s1-diagnostic.txt`、`ui-polish-unlock-focused.txt`、`ui-polish-unlock-diagnostic.txt`、`ui-polish-unlock-diagnostic-repeat.txt`、`ui-polish-unlock-state.txt`、`ui-polish-unlock-pair-state.txt`、`ui-polish-unlock-touch-sync.txt`。新增测试源的构建与 lint 原生输出在 `ui-polish-touch-sync-build.txt`；生产 APK 摘要未变。

最终 Debug APK 已更新并打开于用户预览 AVD `local_password_manager_api36` / `5580`；安装前后原库 SHA-256 相同，未清数据或卸载。记录在 `output/verification/ui-polish-preview-install.txt`。完成测试后关闭本轮新建的 headless `5582` 进程，AVD 与合成夹具保留用于后续回归。

核心模块本轮未改，12 项行为、独立进程重开与合成扫描沿用 S1 基线证据，未重复执行。只读 UI 与静态包检查不证明完整首版或所有外流路径安全。

## 品牌名称与文案增量

日期：2026-10-01。名称与 slogan 采用[产品方案](product-plan.md)中的“栖密”。应用标题和建库 / 解锁主文案由本地字符串资源提供，口号在逗号处分行；Debug 安装名为“栖密 · 开发版”，Release 为“栖密”。工程标识、加密库路径、认证、存储和测试源未改。

最终 Debug / Release / androidTest 构建与两种构建 lint 通过；最终 Manifest 检查和 APK 实际 label 检查通过。记录在 `output/verification/brand-name-final-build.txt`、`brand-name-package-checks.txt`、`brand-name-package-metadata.json`。

最终版本的 `UiPolishProbe` 首轮为 1 / 2，29.046 秒：新增页输入后，返回按钮的可见性断言失败。保留原代码、断言、场景和超时原样重跑，2 / 2 通过，40.671 秒；键盘 / 滚动布局时序是候选原因，未确认根因，不把重跑通过称作修复。失败与重跑分别在 `brand-name-final-ui-probe.txt`、`brand-name-final-ui-repeat.txt`。口号分行前的一轮 2 / 2，35.084 秒，在 `brand-name-ui-probe.txt`。

只读探针核验完整已知 S1 合成夹具并保持前后库字节一致，字体和夜间模式已恢复。最终 10 张软件绘制图像在 `output/verification/brand-name-images/ui-polish/`，品牌页普通与大字体 / 深色画面已实际查看，始终保留 `FLAG_SECURE`。最终 Debug APK 已保留数据更新并打开于 `local_password_manager_api36` / `5580`；安装和检查后原库 SHA-256 与本轮开始相同，见 `brand-name-preview-install.txt`。本轮没有重跑会重建夹具的 S1 套件或核心测试，相关行为沿用上方基线证据。

品牌名称与文案增量安装包 SHA-256（后续 Logo 增量另列）：

| 对象 | SHA-256 |
| --- | --- |
| Debug | `BA1832797387A37037B59282492C61FB33A84E335FBE68D6F5607148F8095BC0` |
| Release unsigned | `FB214643A24DAE74D39E9937E24525123ED7C5FB897FAA2B9058B382E8BF3523` |

## Logo 设计与接入增量

日期：2026-10-01。主标记采用开口栖巢、单齿短钥匙与 q 形轮廓；森林绿 / 暖白 SVG 母稿、透明 PNG、应用图标与组合预览在[品牌资产](../assets/brand/README.md)。AUTH / LIST 顶部品牌标记与 adaptive launcher 共用两条本地矢量路径；Android 13+ 提供同轮廓 monochrome。操作图标、认证、存储、包名和测试源未改，APP 不加载生成探索素材。

Debug / Release / androidTest 构建及两种构建 lint 通过，最终 Debug / Release Manifest 检查通过。证据在 `output/verification/logo-build.txt`、`logo-package-checks.txt` 与 `logo-package-metadata.json`。矢量曲线控制点均位于 adaptive 前景中心半径 33dp 内；当前未实测全部厂商遮罩或 Launcher 主题图标开关。

在保留现有合成库的 `local_password_manager_api36` / `emulator-5580` 执行两项聚焦只读检查：`QuickUnlockProbe.oneTapUnlockAndLockAgainPreservesExistingVault` 和 `UiPolishProbe.largeFontAndDarkLayoutKeepControlsReachable`，2 / 2 通过，0 failures / skipped，25.635 秒。前后库字节一致，`font_scale=1.0` 与夜间模式 `no` 已恢复，最新 Debug APK 已保留数据更新并打开。原生证据在 `output/verification/logo-focused-probes.txt` 与 `logo-preview-install.txt`。

本次导出 5 张大字体 / 深色 View 树软件绘制图像，位于 `output/verification/logo-ui-images/`；解锁与列表两处品牌标记画面已实际查看，始终保留 `FLAG_SECURE`。此次没有重跑完整 S1、普通模式 UI 探针或核心测试，相关行为仍沿用上述基线；不把本次两项聚焦检查写成整套验收通过。

Logo 增量安装包 SHA-256：

| 对象 | SHA-256 |
| --- | --- |
| Debug | `FDBBEF678571E6C05430AD18CD2FE306E653AC6BD9CF0D5AD541B0D7A3E380C7` |
| Release unsigned | `82DA1BB4F4F7B807EBD6B735E0E23DBB91833712B210031686590863C52D32AB` |

## GitHub 开源准备增量

日期：2026-10-01。用户明确授权公开源码。建立独立 Git 仓库，根 README 提供品牌、当前能力、路线和重建入口；自有源码及成品品牌资产采用 Apache-2.0，第三方许可和归属见[许可索引](../THIRD_PARTY_NOTICES.md)。密码库、签名文件、机器配置、构建 / 验证输出及原始生成素材由 Git 忽略，保留在本机。

为明确公开合成夹具与字段选择语义，将 `credential` 的布尔参数改名 `includePassword`，S1 测试字段改为 `RAW_ENTRY_FIXTURE`，核心编辑 / Unicode / 长度边界输入提取为具名合成字段。原密码值、业务判断、断言、场景和超时均保留；生产差异仅参数及引用命名，存储源码未改。

最终核心 12 项测试通过，0 failures / errors / skipped，32.225 秒；APP 2 项测试通过，0 failures / errors / skipped。Debug / Release / androidTest 构建及两种 lint 通过，103 秒；首次命令行任务数组传递错误在测试前停止，纠正为 PowerShell 数组调用后完成全部检查。两次原生日志分别保留在 `output/verification/opensource-build-first-call.txt` 与 `opensource-build.txt`。本轮没有操作模拟器或重跑设备测试，设备行为沿用前述增量证据。

官方 Gradle 8.14.5 Wrapper JAR 校验通过，SHA-256 为 `7d3a4ac4de1c32b59bc6a4eb8ecb8e612ccd0cf1ae1e99f66902da64df296172`。Debug / Release 最终 Manifest 检查及文档检查通过。本次仅公开源码与成品资产，不提供正式签名安装版，不将源码开源视为完整首版验收通过。

创建公开仓库前完成计划地址的完整提交审计，创建后重新绑定实际 `https://github.com/chenzhiyong1994/qimi.git`、`refs/heads/main` 与空远端状态审计：1 个根提交、79 个 blob，0 blocker。14 个 review 为 4 张第一方品牌图、2 处 SHA-256 数字段、7 处类型 / 运行时值 / 具名合成字段引用及 1 个官方 Wrapper JAR；实际内容核验后全部解决。`verify` 通过，随后由守门器发布精确分支并回读 GitHub ref，确认首次公开 OID `4e334e95130752249e2f7ea05b649b43045a0e9b` 与本地一致。

GitHub API 已确认仓库公开、默认分支 main、Apache-2.0；凭据扫描与推送保护为 enabled，发布后告警查询返回 0 条。这是查询时点的纵深检查结果，不替代本地完整审计。后续文档状态同步同样按精确提交审计后推送；当前入口见[项目状态](project-status.md)。

## 基础密码生成增量

日期：2026-10-04。按用户要求将基础密码生成提前接入 S1 新增账号表单；三档参数、互斥与高级空项默认由 [UX-12](experience-spec.md)维护，随机源及候选生命周期由 [SEC-23](security-and-data.md)维护。生成器没有编辑、草稿或复制旁路；正式保存仍使用既有 KDBX 提交路径。

APP 单元测试 14 / 14 通过：新增 `PasswordGeneratorTest` 12 项（0.176 秒）与原有解锁限速 2 项（0.024 秒），无失败、错误或跳过。覆盖默认普通 / 高级关闭、三档规则、高级独立默认与单项覆盖、开关互斥、非法长度，以及全部 15 种非空字符组合在 8 / 20 / 128 位时的字符范围和类别必含。审查确认采用 `SecureRandom.nextInt(bound)` 从合并池抽样，整条拒绝缺少所选类型的结果；不以样本不重复作为安全证明。

默认构建脚本完成 Debug / Release / androidTest、APP 单元测试与 debug lint（5 分 49 秒）；未变化的核心 12 项测试为 `UP-TO-DATE`，沿用此前基线。两次测试代码修订后分别完成最终测试包与 debug lint 检查（84 秒、38 秒）。最终 Debug / Release Manifest 均无 INTERNET、禁备份、含两代排除规则且无导出 provider。保留原固定工具版本；SDK XML 版本兼容警告与 Gradle 9 弃用提示未阻断检查，未通过升级依赖或关闭校验规避。

首次离线基线因本机插件缓存缺项未进入测试；联网按原锁定版本解析后发现已有 `kotlinx-coroutines-bom:1.8.0` POM 缺少校验条目。实际缓存 SHA-256 与 [Maven Central 公布值](https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/kotlinx-coroutines-bom/1.8.0/kotlinx-coroutines-bom-1.8.0.pom.sha256) 一致（`1239e9dbe1397cd5971342956b2511bc3ace7b641842e4372a088dcfa8b9ad55`），仅补齐该条目，未改依赖版本或降低校验。新规则测试虽先于实现编写，构建基线受阻期间没有取得可执行的红灯断言；最终测试结果以上述实际运行证据为准。

设备使用已核实的独立 Android 16 AVD `local_password_manager_ui_regression` / `emulator-5582`，只重建该设备的 debug 合成夹具，不操作用户预览 AVD。结果如下：

| 检查 | 结果与证据 |
| --- | --- |
| 原有 S1 回归 | 7 / 7，309.755 秒；`output/verification/password-generator-s1-regression.txt` |
| 生成器首轮 | 3 / 4，81.698 秒；最后一项在建库 `master_confirm` 可见性断言失败，尚未进入生成器；`password-generator-ui-first.txt` |
| 生成器第二轮 | 3 / 4，114.109 秒；原值比较错误读取隐藏 `EditableText`；`password-generator-ui-second.txt` |
| 生成器最终整套 | 4 / 4，130.461 秒；无跳过；`output/verification/password-generator-ui-final.txt` |
| 视觉与窗口 | 普通及 1.5 倍字体 / 深色面板可达，实际查看 `output/verification/password-generator-images/` 两张合成截图；Activity 和 Dialog 均保持 `FLAG_SECURE` |

第一轮失败只确认在原生布局与测试查询交界，未宣称已证明系统根因。测试增加完整可见区域、窗口 / IME 连续稳定 250 ms 和字体 / 夜间配置恢复等待，保留 120 秒超时、真实触摸及原断言。第二轮通过本机 Compose 1.9.0 依赖字节码确认：`CoreTextFieldSemanticsModifierNode` 把视觉变换后的文本写入 `EditableText`，默认密码变换为 U+2022。测试先在打开生成器前验证这一基线，再主动显示并精确比较原值；取消、系统返回与使用后均采用相同读取路径，随后重新隐藏。表单、详情与重新打开的 KDBX 原值断言均保留，生产代码未为这些失败改动。

最终专项还覆盖候选默认隐藏、Compose 时钟推进 10 秒后隐藏、规则变更使候选失效、长度错误禁止生成、关闭高级忽略非法自定义值、候选使用前库字节不变，以及主动锁定 / 后台 / Activity 重建后候选与未保存输入销毁、Bundle 不含候选。截图只软件绘制已知空合成库的应用 View，不解除安全窗口标志；字体与夜间模式恢复为原值 `1.0` / `no`。

| 最终制品 | SHA-256 |
| --- | --- |
| Debug | `CDC8019D6500B575D8C92FAC26EB3E50DF4BA0D68F2759CEEAD839276AD82676` |
| Release unsigned | `9811FD3AF85CBBF61D397F5B1F2CB505B6C1A539219812D1CA362D328A3F60DA` |

中英 README、规格、路线、决策与主页能力文案已同步；主页只改文本，JavaScript 语法检查通过，没有重新发布或线上视觉验收。本轮不重做云备份 / D2D、全平台录屏 / TalkBack、完整内存 / 日志扫描或正式密码学审查，仍不是完整首版验收或正式安装版发布。

## 主密码最小长度调整

日期：2026-10-04。按用户明确要求，将主密码最小长度从 16 降为 8 个 Unicode code points，保留 128 上限、Unicode 有效性与原值保真。同步核心凭据校验、建库表单校验和提示；已有库口令、格式和加密参数不变。

新增核心边界测试在修改生产代码前确实失败于 8 字符建库，原始 XML 留在 `output/verification/master-password-boundary-before.xml`。修改后核心 13 / 13 通过（37.829 秒），含 8 位 ASCII、包含补充平面字符 / 首尾空格的 8 code points、128 上限的创建 / 保存 / 重开；拒绝边界按新需求由 15 调整为 7，另覆盖 7 个 emoji、129 字符及非法 surrogate。原有长主密码、错误认证、原值保真与存储故障回归保留并通过。

APP 14 / 14 单元测试通过。默认构建脚本完成 Debug / Release / androidTest、debug lint 和核心 / APP 测试（2 分 13 秒）；两种最终 Manifest 检查与文档检查通过。专用 AVD `local_password_manager_ui_regression` / `5582` 定向运行 `S1UiTest#masterPasswordMinimumAllowsEightCharacters`，1 / 1 通过（28.843 秒）：7 字符显示正确提示且未建库，同一表单改 8 字符可建库、保存记录，锁定后用同一 8 字符主密码解锁并读到原值。记录位于 `output/verification/master-password-minimum-ui.txt`；其余设备场景沿用前述基线，本轮未重跑整套设备验收。

本轮 Debug SHA-256：`5CFDF822A38EE09B7AD9F9DA7F5C8A5C5BE688DEB3F9A409E2D2B42DF6830259`；Release unsigned：`0DCD586DE41DB70E1D1EF37DC3EFE241C7D3E1DD6C87492AEB05A6838E45FB75`。改动仅本地提交，未推送或发布。

## 已保存记录编辑与界面精简

日期：2026-10-04。详情新增“编辑账号”，共享表单原值预填名称、账号、密码、网址、备注；保存捕获原 ID 与基准版本，沿用核心更新与提交路径，不另建记录。未修改时禁用保存，VM 也不提交无变化更新；返回按五字段差异判断是否提示丢弃，后台 / 锁定丢弃未保存变化。列表仅显示名称、标题头像与固定 8 圆点密码遮罩；新增 / 详情类型标记、列表 / 解锁开发页脚及详情常驻剪贴板提示已移除，帮助页保留实际能力边界。

先在旧 APK 上运行 `EntryEditingUiTest#editPrefillsAllFieldsAndPersistsUnderTheSameIdentity`，28.325 秒失败于缺少 `edit_entry`；实现后同一测试 1 / 1 通过（48.914 秒），证明五字段预填、原值修改、同 ID / version+1、仅一条记录，以及锁定解锁后的持久化结果。原生证据分别在 `output/verification/entry-edit-red.txt` 与 `entry-edit-green.txt`。之后审查发现无变化保存会占用五份历史额度，已加入不提交的保护，并在最终专项中检查按钮状态和取消时库字节不变。

默认构建完成 Debug / Release / androidTest、APP 单元测试与 debug lint（1 分 19 秒）；无变化保存保护后的最终应用构建与 APP 测试完成（1 分），最终测试包与 debug lint 完成（1 分 1 秒）。APP 14 项测试通过；核心未修改，13 项测试为 `UP-TO-DATE`，沿用前述主密码增量基线。两种最终 Manifest 检查通过，固定工具与依赖版本不变；日志分别为 `entry-edit-build.txt`、`entry-edit-final-app-build.txt` 与 `entry-edit-final-test-build.txt`。

最终应用在专用 `local_password_manager_ui_regression` / `emulator-5582` 完成原有 S1 8 项与生成器 4 项设备回归，共 12 / 12，0 failures / skipped，444.22 秒；证据为 `output/verification/entry-edit-existing-regression.txt`。该回归包含主密码 8 字符、原值保存取用、后台授权撤销、剪贴板清理及生成器规则与候选生命周期。

最终编辑专项 `EntryEditingUiTest` 4 / 4 通过，0 failures / skipped，170.594 秒；证据为 `output/verification/entry-edit-ui-final.txt`。覆盖五字段修改与重开保真、同 ID 与版本更新；未改禁保存 / 直接返回、有改继续或丢弃、校验失败保留输入且库字节不变；编辑中关闭生成器保留原值、使用候选尚未写库、正式保存才提交，以及后台丢弃后续变化。列表语义检查不含账号、域名、类型和密码原值，新增 / 详情 / 解锁相关删除文案均有断言。

普通与 `font_scale=1.5` / 深色的列表、详情、编辑共 6 张合成截图已实际查看，布局与滚动操作可达；证据在 `output/verification/entry-editing-images/`。截图仅对已验证的单条合成夹具软件绘制，密码保持隐藏，始终启用 `FLAG_SECURE`。最终系统设置已恢复 `font_scale=1.0` / 夜间模式 `no`。

最终 Debug SHA-256：`CF888FD64C59AAB24D02896FB6C5E4625280090AE4F601A469AAF29AC8C4AF73`；Release unsigned：`B0F3D46A12E32CAF7833521AF095929A95A3B5B2D0908A75F1EFF2E611BA4712`。

用户预览 `emulator-5580` 仅用 `adb install -r` 更新应用，安装前后当前库和此前首次设置操作留存的回退副本 SHA-256 分别一致；未重建、卸载或清数据。启动后停在解锁页供用户继续测试，指定开发页脚已消失；证据在 `output/verification/entry-edit-preview-update.txt`。本轮代码仅本地提交，未推送或发布。

中英 README、体验 / 产品 / 验收 / 路线 / 决策、开发入口、核心契约说明和主页能力文案已同步。主页旧截图明确标为此前版本，JavaScript 语法检查通过，未重新发布或做线上视觉验收。编辑存储故障和版本冲突沿用核心测试证据，本轮新增 UI 测试不宣称注入覆盖这两类故障；云备份、D2D、真机与完整安全验收仍不在本次覆盖范围内。

## 1.0.0 正式签名制品验证

日期：2026-10-04。最终 APK 来源提交为 `23a297b00c83aa9bc57afc503f7b98fcc4a72931`，应用标识 `com.localpasswordmanager.app`，版本 `1.0.0` / code `2`，minSdk `29` / targetSdk `36`。签名、对齐、包标识与版本、无 `INTERNET` 及非 debuggable 检查通过；原生打包证据在 `output/verification/release-1.0.0-final-package.txt`。最终文件 `qimi-1.0.0.apk` 为 21,346,126 bytes，APK SHA-256 与公开证书摘要见[发行说明](releases/1.0.0.md)。后续发布记录的文档提交不改变该 APK 来源或 `v1.0.0` 标签。

最终签名包在专用 Android 16 `local_password_manager_ui_regression` / `emulator-5582` 完成基础流程检查：覆盖安装保持现有合成库，解锁、新增记录、编辑、保存完成后读取新值，强制停止再重开解锁后读回一致；列表不暴露账号或密码原值，Release 没有快捷解锁入口。最终证据在 `output/verification/release-1.0.0-device-verified.txt`。用户预览 `emulator-5580` 的数据未操作；专用 AVD 验证结束后关闭，合成数据保留。

此前原生探针存在 UI 可见性与等待保存完成的失败，保留 `release-1.0.0-device.txt`、`release-1.0.0-device-final.txt`、`release-1.0.0-device-checked.txt` 等原始记录。最终探针在详情页显示按钮可用且新值读回后才认定保存完成，再执行强制停止；没有修改生产代码、原断言或超时。该签名包检查与此前 Debug instrumentation 分开记录，不将其扩大为全部设备、安全或恢复验收。

[GitHub v1.0.0](https://github.com/chenzhiyong1994/qimi/releases/tag/v1.0.0) 于 2026-10-04 19:28:51（Asia/Shanghai）正式发布，Release ID `402985598`，`draft=false`、`prerelease=false`，为 Latest；发布时 main 与轻量标签 `v1.0.0` 均回读到上述来源提交。3 个附件为 APK、`SHA256SUMS.txt`、`certificate.txt`，服务端 digest / size 与本机一致。草稿阶段 `gh download` 停滞于 0 bytes，已停止本轮下载进程；先按服务端 SHA 校验并发布后，匿名 HTTP 完整下载公开 APK 成功，随后两份公开附属文件也下载回读，全部 SHA-256 与本机一致。证据在 `output/verification/release-1.0.0-server-asset-check.json`、`release-1.0.0-public-download.txt` 与 `release-1.0.0-public-sidecars.json`。最终标签、Latest 元数据和附件名称 / digest 复核稳定。

源码审计与 Pages 实际部署结果另见[开源记录](open-source.md)。完整安全评审、备份恢复、云备份 / D2D 排除及真机支持仍未完成；正式签名与公开下载不替代这些验收。

## 2027-01-01 界面重构与交互复验

本节记录正式签名前的 Android 界面迭代。产品范围与界面变化见[体验规格第 10 节](experience-spec.md#10s1-当前界面实现)，参考与素材来源见[决策记录](decisions.md#s1-界面重构)。应用包名、版本、原生依赖、仓库读写与 KDBX 格式均未变。后续签名和覆盖升级见下节。设备验证使用独立的 Android 16 / API 36 合成 AVD `qimi_design_review`，只定向安装 `.dev` 与 `.dev.test`，未操作用户预览设备。

### 对照基线与覆盖安装

本机证据目录为 `output/verification/design-20270101/`，不提交测试数据、日志或原始截图。取 `0abc98d` 的隔离快照，生产应用源码与已发布的 `23a297b` 相同。仅补入图像验收探针作为对照。首次离线构建缺少 AGP 8.11.1 插件解析记录，随后按原版本与依赖校验联网构建成功，未改锁文件。首次空库图像检查误将空网址视为所有文字的子串，已排除空值并纳入非空备注。旧版重跑 `DesignReviewProbe#light` 通过，得到 12 张同一流程的合成图。

首次安装改版时用 `adb install -r` 保留六条合成记录，库文件 SHA-256 一致。原模拟器进程在浅色走查中意外退出，未确认根因。保留同一虚拟磁盘，改用 `swiftshader`、关闭 Vulkan，从 `emulator-5594` 切换到 `emulator-5584`。系统扫描时未正常识别先前安装的两个包，重新覆盖安装并同步写入，未卸载或清数据。再核对同一 KDBX 的 SHA-256 一致。只读复查浅色、深色 1.5 倍和 320 dp 宽深色 1.5 倍各通过 1 项，逐次检查六条原值与库文件字节。记录为 `review-2b.log`、`dark-2.log` 和 `narrow2.log`。此后普通设备套件按项目约定重建专用 Debug 合成库。

图像来自通过夹具核验的应用窗口软件绘制。采集前核对窗口 `FLAG_SECURE` 和密码遮罩，不用系统截图。21st 用于对照设计案例，`21st check` 未识别 Kotlin 文件，视觉与交互结论取自原生应用验证。

### 实际失败与修订

首轮 S1 和新增交互共 11 项通过（`early-2.log`）。复核长表单时，补充了错误提示和输入框应同时可见的断言。此前布局在标准屏上也通过这条断言（`field-before.log`），整组滚入视野属于预防性处理。随后扩大交互专项，`interaction-4.log` 中 5 项有 1 项失败。五个字段逐项纠错通过，但末次点击保存后等待详情页超过 120 秒。期间观察到键盘仍打开、库仍为建库后的大小，无法单凭超时认定根因。

首轮修订后保存与取消独立于输入区域滚动。设备测试共用 [StableTarget](../app/src/androidTest/java/com/localpasswordmanager/app/StableTarget.kt)，复用原有生成器、编辑测试的窗口、输入法与目标位置稳定判断后真实点击。保留超时、原值比较与落盘核验，新增提交启动断言。同一条纠错用例定向通过（`field-after-5.log`，51.383 秒）。

首次 320 dp、1.5 倍字体定向复测时模拟器在第 1 项中退出，`field-narrow-6.log` 不计通过。以主机显卡渲染方式重启同一 AVD 到 `emulator-5586`，两个已安装包与待测包的 SHA-256 一致。检查并复原中断前由测试调整的分辨率、字体设置后重新执行。

窄屏重测 `field-narrow-6b.log` 有 2 项失败。账号框在错误出现时被局部裁切，8 行密码换行后一次上滑也没有到达末尾。现在输入法收起后重新定位整组字段。检查只观察窗口稳定，不代替用户关闭输入法或滚动，要求输入框与错误提示都完整显示。长密码仍在短溢出时要求一划到底，超过一屏时检查每次真实滑动都前进、到达末行且不延长 10 秒显示期限。两项在相同窗口与字号下复测通过（`field-narrow-8.log`，54.501 秒）。

### 首轮山月稿的构建与验收（已替换）

以下记录仅用于复现第一轮界面。用户随后放弃山月横幅，选定白瓷稿。以下包哈希、对照文件及测试数均属于旧稿。

- 在同一轮中用 `--rerun` 分别重跑核心 13 项和 APP 14 项，均无失败或跳过（`unit-rerun.log`）。最后的 `pwsh -NoProfile -File scripts/android.ps1 -Offline` 默认任务通过，耗时 57 秒，APP 单测和 Debug lint 实际执行，核心单测已是最新。生成 Debug、androidTest 和未签名 Release。Debug lint 为 0 错误、10 警告，其中 8 条为工具与库版本提示，2 条涉及已有 v26 启动图标资源。另跑 `:app:lintRelease` 为 0 错误、2 条同类图标警告，三份 APK 的哈希未变。构建有 Gradle 9 兼容性提示。未升级依赖。
- Debug 与 Release 均通过 `scripts/check-package.ps1`，并用 AAPT 与 DEX 复核。两者均无 INTERNET 权限、已禁备份并配置两代排除规则，无导出 Provider。应用包均不含图像测试探针，Release 不含快捷解锁标记和测试口令（`packages-final.log`）。
- 开发包 30,097,214 字节，SHA-256 为 `91063BA398B8383C9AB87613BFA0F8D0732847986321079B766D0965C90A0399`，通过 v2 签名与对齐检查。交付副本、本地构建和模拟器已安装开发包字节一致。未签名 Release 为 21,712,728 字节，SHA-256 为 `EA325E87E05C5BA4E925675077B84DE200305D26240DA934647AE23A071FDD2A`，仅用于静态复核。
- 完整设备回归通过 22/22，耗时 660.673 秒（`regression-final.log`）。按方法名逐项核对 `S1UiTest` 8 项、`PasswordGeneratorUiTest` 4 项、`EntryEditingUiTest` 4 项和 `InteractionRefinementTest` 6 项，均无失败或跳过。
- 320 × 640 dp、1.5 倍字体下的 3 项专项均通过（`field-narrow-9.log`，68.339 秒）。覆盖五字段错误与原值、长密码真实滑动、输入法已打开时未保存提醒完整显示及直接保存。软键盘可见性以系统窗口 inset 为准。密码隐藏和复制反馈的时间使用 Compose 测试时钟，不代表所有设备的实时时序。
- 同一版在 420 dpi 下依次通过浅色默认字号、窄屏深色 1.5 倍、标准屏深色 1.5 倍三组图像走查，分别留存 12、13、12 张图（`final-light`、`final-narrow`、`final-dark`）。窄屏滚到末条后，搜索与快捷新增仍可用，取消新增后末行位置偏差小于 2 像素，再检索可见首条结果。1080 × 2400 的浅色首屏在同样的六条合成记录下，完整可见账号从 4 条增至 6 条。
- 按当时 `VaultTheme.kt` 的 sRGB 色值核算 28 组浅深主题文字配色和 6 组边框配色，文字对比度最低约 5.20∶1，边框最低约 3.04∶1（`theme-pair-checks.csv`）。只覆盖所抽取的纯色组合，未将插画、禁用控件或系统叠层计入。
- 本机 `output/qimi-design-20270101/qimi-review.html` 收录 11 个页面或状态，按旧版浅色、新版浅色、新版深色大字与新版窄屏大字共 44 张图。每张内嵌 PNG 与对应原图逐字节一致。Edge 离线检查覆盖 5 档视口、切页、版本切换与放大查看，无外部请求。对照页及体验包只在本地交付。

### 白瓷稿的交互修订

用户在本机 21st 画布对照三种方案后选定 B「白瓷」。未上传账号资料。以下本机日志与图像均相对 `output/verification/design-20270101/v2/`。沿用首轮专用合成 AVD 和样例，安装前后比对库文件字节。需要建库或写入的测试仅重建这个专用 Debug 合成库。

- 第一版白瓷稿 3 组图像走查通过。320 × 640 dp、1.5 倍字号下 3 项交互中 1 项失败（`b1-fields.log`），键盘变化时确认主密码输入框未完整可见。改用同一窗口稳定性判断，等输入框完整进入可见区才交互。加上键盘中搜索与新增、长按复制说明不写剪贴板，5 项均通过（`b2-fields.log`）。列表隐私与读屏语义复验也通过（`b2-list.log`）。
- 复核深色大字页面后，短屏建库把标记收进顶栏，生成器加强开关、长度输入及选中规则的边界。刷新图标保持原意，候选区短暂报告“已生成”。详情与生成器共享长密码滚动提示。在窄屏大字下实测 128 位候选可滑到末尾，约 10 秒后重新遮蔽，4 项通过（`b3-fields.log`）。
- 720 × 360 dp、字号 1.0 的输入法占用 641 像素，状态栏占用 74 像素，剩余 230 像素（约 88 dp）。表单上下排列时密码输入框无法完整进入视口（`b3-rotated.log`，2 项超时）。改为在可用高度不足且宽度足够时将操作区移到右侧，正文留在左侧，重排中保持输入焦点。 首次复测时搜索与新增通过，保存后详情的密码遮罩仍落在首屏外（`b4-rotated.log`，2 项中 1 项失败）。宽横屏详情改为标识与字段左右排列。

### 白瓷版构建与设备证据

- 以 `pwsh -NoProfile -File scripts/android.ps1 -Offline` 执行默认任务，80 秒通过（`android-b5.log`）。用 `--rerun` 再次执行核心 13 项和 APP 14 项，全部通过且无跳过（`unit-lint-final.log`、`unit-summary-final.log`）。Debug 和 Release lint 各 0 错误，分别有 10 和 2 条警告。两者都提示现有 v26 启动图标的目录和 monochrome 配置，Android 13 及以上使用单独的 v33 资源。Debug 另有 8 条版本提示。构建仍提示 Gradle 9 兼容性，未升级依赖。
- 两种包均通过 `scripts/check-package.ps1` 和 AAPT、DEX 核对，无 INTERNET 权限，系统备份禁用，两代排除规则存在，未导出 Provider。应用包不含视觉探针，未签名 Release 不含开发快捷解锁和测试口令（`packages-final.log`）。仅对 Debug 做安装与模拟器操作。
- 开发包 30,215,045 字节，SHA-256 为 `8794F68DEC5D09AE376A81C75D3E1CAE8FF5DFD0029ADB60DF072DB1F8A1B5C0`。通过 APK v2 签名与对齐校验，覆盖安装后原合成库字节一致（`installed-b5.log`、`upgrade-b5.log`）。未签名 Release 21,472,823 字节，SHA-256 为 `4AEB8BE55FE188682AEFC243BF2F8A578625AD6C7A90E1D977E39B8BD86796B7`，只作本地检查。
- 模拟器安装包 SHA 与本地构建一致。四类设备测试共 25/25 通过，耗时 783.851 秒。与源码逐一核对 `S1UiTest` 8 项、`PasswordGeneratorUiTest` 5 项、`EntryEditingUiTest` 4 项和 `InteractionRefinementTest` 8 项，没有跳过（`regression-final.log`、`regression-passed.txt`）。320 × 640 dp、1.5 倍字号定向复测 6/6 通过，耗时 118.508 秒（`fields-narrow-final.log`），包括键盘可见时的搜索、无结果、保存与新增、长按说明、详情和候选滑动及五字段纠错。定时遮蔽和反馈使用 Compose 测试时钟。
- 同一 720 × 360 dp、420 dpi 短横屏重跑 2 项通过，59.683 秒（`b5-rotated.log`）。确认输入法实际展开时可看到未保存提示并能直接保存，详情有遮罩。键盘展开时仍可搜索、看到无结果提示、直接新增，取消返回保留查询且文件未变。
- 进程重启检查通过。两次测试分别用时 42.646、9.058 秒，强制停止后在新进程从磁盘认证，原文件字节一致。只读探针 3/3 通过，38.257 秒，结束后库文件未改变。合成数据扫描覆盖 46 个私有文件或日志，对 8 个标记分别查 UTF-8、UTF-16LE 和 UTF-16BE，零匹配。只覆盖实际取样文件，不能证明不存在残留。见 `restart-final.log`、`readonly-final.log`、`scan-final.log`。
- 浅深两套主题各核算正文 19 组、图标 8 组、关键状态与边界 21 组（`contrast/pairs.csv`）。96 组均达本轮目标，浅色最低分别为 4.81、3.67、3.04，深色为 5.85、4.82、3.37。比值均相对于 1，仅核算指定前景和底色组合，不将装饰图形、分隔线、禁用状态、动画和系统遮罩当作正文。

- 浅色默认、窄屏深色 1.5 倍与标准屏深色 1.5 倍各跑 1 次 `DesignReviewProbe`，分别用时 73.284、67.797、66.044 秒，通过 3/3。三组留存 12、13、12 张图（`final-light`、`final-narrow`、`final-dark`）。标准浅色 1080 × 2400 设备完整显示 6 条样例。320 × 640 dp 大字下真实上滑到底后，末行在操作区上方完整显示，取消新增后末行偏移小于 2 像素。同样匹配 6 条的搜索能回到首条。对三组原图再抽检开关、长度框、预设和高级规则等实色取样点，69/69 通过（`contrast/b5-samples.csv`）。 另以 2400 × 1200 横屏运行浅色走查，通过 1/1（`wide-final.log`，72.462 秒），留存 12 张横屏图。前后分辨率、密度、字体、夜间模式及旋转设置一致。
- 本机 `output/qimi-porcelain-20270101/` 含开发版 APK、使用说明、四屏速览、校验清单与 `qimi-review.html`。对照页覆盖 11 个界面状态，内嵌 55 张 PNG，逐张比对原始字节及尺寸。Edge 离线验证 5 档视口、键盘导航、版本切换和放大均通过，未发出外部请求（`check-viewer.log`）。安装包与模拟器上实测的 APK 及本地构建字节一致。图片只含合成资料，不随应用包分发。

## 1.1.0 正式签名制品验证

2027-01-01。白瓷版设备用例、图片与上述扫描使用本轮开发版源码，开发包仍标记 1.0.0 / 2。发布准备仅将工程版本改为 1.1.0 / 3，未改变界面或存储。公开审计将截图探针中的合成样例集合赋值判作敏感字面量。核对后将其命名为 `forbiddenScreenshotValues`，明确这些值禁止出现在截图中，保持原有校验条件。重新执行默认 Android 构建、Release lint、Debug 与 Release 包检查，均通过。两种 lint 各 0 错误，分别保留上述 10 与 2 条警告。签名脚本执行核心和 APP 测试、Release lint 与构建，并核验签名和对齐。

正式 APK 为 `com.localpasswordmanager.app`，最低 API 29，目标 API 36。APK v3 签名和对齐通过，签名证书摘要与 1.0.0 一致。无 INTERNET 权限和可调试标记。DEX 检查未发现视觉探针、开发快捷解锁标记或对应口令。签名包、校验值与使用限制见[发行说明](releases/1.1.0.md)。

专用 Android 16 / API 36 合成模拟器 `qimi_design_review`（当时为 `emulator-5586`）初始未安装正式包。先校验 1.0.0 文件与 GitHub 公开附件 SHA-256 一致，安装建库并保存合成记录。以 `adb install -r` 覆盖安装签名 1.1.0，复核设备安装文件 SHA-256。用原主密码解锁后，旧记录标题、账号和密码原值一致。随后更改密码、新增第二条记录、锁定并强停应用。重开解锁后两条记录逐项读回一致，列表不展示账号及密码，详情默认隐藏，未发现开发快捷入口。复测后再次锁定。未卸载或清除数据。

截图探针命名调整后，默认构建与两种包检查通过。使用 1.1.0 / 3 的 `.dev` 与测试包覆盖安装，安装前后合成库内容不变。只读 `DesignReviewProbe#light` 通过（1 项，45.2 秒）。导出的 9 张 PNG 均与此前开发版定稿逐字节一致，证据在 `output/verification/design-20270101/v2/release-readonly/`。

本地证据在 `output/verification/release-1.1.0/` 的 `default-android.log`、`final-android.log`、`signed-package.log`、`packages-final.log` 和 `upgrade-main.log`。签名版验证与 Debug 套件分开计数。这里只验证一个模拟器上的安装与读写流程，未覆盖厂商真机、完整安全审查、云备份、设备间传输及厂商迁移排除实测。

GitHub [v1.1.0](https://github.com/chenzhiyong1994/qimi/releases/tag/v1.1.0) 的 3 个附件在草稿和正式发布后均核验文件名、大小及服务端 SHA-256。匿名 HTTPS 回读均为 200，下载的 APK 与设备上通过覆盖安装的文件字节一致。首次校验脚本将多行输出中的其他行误判为 v3 验证失败。改为检查命令退出码、明确的 v3 成功行、单个签名人以及证书摘要后，对原下载文件重新校验通过，未替换制品。

## 验收映射与限制

| 场景 | 当前覆盖 | 未完成的完整场景 |
| --- | --- | --- |
| AC-01 | 无联网权限与 S1 离线设备环境 | 生成、草稿、恢复及 APP 身份网络活动全量核验 |
| AC-02 | S1 核心加密、篡改、提交候选与回退行为 | 草稿、历史管理、快照和导出后全范围扫描；正式密码学审查 |
| AC-05 / AC-07 | S1 建库、后台锁定、原值取用与复制等设备子项通过 | 生物识别回退、全部登录方式、填充及全部外部可见性 |
| AC-09 | 基础生成规则、三档 / 高级互斥、候选隐藏与失效、新增 / 编辑的取消、使用与正式保存、后台及重建清理通过 | 草稿衔接、生成器复制与历史仍待后续增量 |
| AC-12 | Android 16 自有剪贴板清理、后台返回核验及新复制内容保留子项通过 | 杀进程后的剪贴板清理不作保证；各版本与输入法副本边界仍须覆盖 |
| AC-19 | JVM 提交阶段故障注入、目录 flush 失败回退 | Android 真实满盘、每个提交点断进程、物理断电、迁移/恢复/换密 |
| AC-20 | S1 标签、隐藏语义、滚动、普通与深色大字画面、320 dp 窄屏下的键盘操作和错误定位等子项通过 | 全部字体 / 显示缩放档位、完整 TalkBack、1000 条规模及用户任务性能验收 |
| AC-03 / AC-04 | 备份排除配置已检查 | 云备份与 D2D / 厂商迁移实测；本轮 `bmgr enabled` 返回 disabled，不能据此称排除通过 |
| 后续增量场景 | 尚未实现的对应功能没有可点击伪入口 | AC-06/08/10/11/13–18/21 待执行 |

闲置 5 分钟、密码 10 秒隐藏、IME 禁个性化学习与 `FLAG_SECURE` 已实现，但真实锁屏、定时隐藏/闲置、屏幕录制与任务预览、完整字体缩放 / 读屏和不同 IME 的实际表现尚未完整执行。最小 API 29 与厂商真机未测，不列已验证支持；当前设备也没有完成云备份或真实 D2D。

没有主动备份恢复、草稿、生物识别或自动填充；基础编辑已接入，不把当前构建称作完整 MVP。KDBX 读取仅支持项目固定参数，不承诺任意外部库导入；崩溃现场恢复扫描、跨设备互操作、物理断电与规模性能尚未验证。下一增量优先 S2 离线备份、验证与恢复。

早期增量尚未建立 Git；本次依据用户明确开源请求初始化独立仓库，远端发布结果见[项目状态](project-status.md)。文档比较基线保留在本机 `output/document-baseline/`、`output/logo-baseline/` 与 `output/opensource-baseline/`，其余生成证据在 `output/verification/` 与各模块 `build/`；这些不随源码公开，也不作为重建依赖。
