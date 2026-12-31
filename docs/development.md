# Android 开发与重建

1.1.0 使用白瓷界面，覆盖 S1 建库、编辑记录、手动取用与密码生成。请只用合成资料，备份恢复与完整安全验收完成前不要保存真实密码。实际证据见[验证记录](validation-s1.md)，制品信息见[1.1.0 说明](releases/1.1.0.md)。

## 工程与版本

| 对象 | 固定配置 | 用途 |
| --- | --- | --- |
| APP 版本 | versionName `1.1.0`、versionCode `3` | GitHub 标签 `v1.1.0`，发布状态见[项目状态](project-status.md) |
| Gradle Wrapper | 8.14.5，官方分发 SHA-256 | 独立重建入口，不依赖另一项目的 wrapper |
| JDK | 17 | Gradle、Kotlin/JVM 与 Android 编译 |
| Android Gradle Plugin | 8.11.1 | 支持编译 API 36 |
| Kotlin / Compose compiler plugin | 2.2.20 | 同版本插件 |
| Compose BOM | 2025.08.01 | 原生 Compose / Material 3 界面 |
| Android | minSdk 29、compileSdk / targetSdk 36 | Android 10+ 候选；实测支持范围另记 |
| 密码库核心 | Kotpass 0.13.0、Okio JVM 3.15.0 | KDBX；[模块契约与兼容边界](../vault-core/README.md) |

[AGP 官方兼容表](https://developer.android.com/build/releases/agp-8-11-0-release-notes)要求 Gradle 至少 8.13 / JDK 17；[Kotlin 官方兼容表](https://kotlinlang.org/docs/gradle-configure-project.html)列出 Kotlin 2.2.20 与 Gradle 8.14、AGP 8.11.1 的兼容范围。这里记录实际固定组合，不追随自动升级。

依赖版本由 Gradle 脚本及两个模块的 `gradle.lockfile` 固定，下载制品由 [verification-metadata.xml](../gradle/verification-metadata.xml)校验；Wrapper 自带官方分发校验值。Gradle 原生下载缓存可以共享，项目源码、生成目录与依赖声明独立；不复制或借用兄弟项目的可写构建环境。首次重建需要下载声明的工具与依赖，之后可以尝试离线构建；APP 本身没有联网功能。

## 构建与检查

先配置 JDK 17 的 `JAVA_HOME`，以及含 Android 36 platform / Build Tools 35.0.0 的 `ANDROID_HOME`。也可给脚本显式传 `-JavaHome`、`-AndroidSdk`；本机路径不写入共享源码。SDK 的 `local.properties` 属于本机忽略文件。

```powershell
pwsh -NoProfile -File scripts/android.ps1
pwsh -NoProfile -File scripts/check-package.ps1
pwsh -NoProfile -File scripts/check-docs.ps1
```

默认运行核心 JVM 测试、APP 单元测试、Android lint、debug / release 构建和 instrumentation 测试包编译。只运行一个任务时可传 `-Task :vault-core:test`；缓存齐备后加 `-Offline`。不要以更新 lockfile / 校验元数据来掩盖未知制品变化；有意更新依赖时核对官方来源、版本、兼容与回归证据。

- 开发 APK：`app/build/outputs/apk/debug/app-debug.apk`，安装标识 `com.localpasswordmanager.app.dev`。
- 默认 Release 构建输出 `app/build/outputs/apk/release/app-release-unsigned.apk`；签名打包独立执行，分发文件名为 `qimi-1.1.0.apk`，正式安装标识 `com.localpasswordmanager.app`。
- 设备测试报告在 `app/build/reports/androidTests/connected/debug/`；核心报告在 `vault-core/build/reports/tests/test/`；这些都是可再生输出。

## 正式签名打包

签名打包入口为 [scripts/package-release.ps1](../scripts/package-release.ps1)，参数包括 `JavaHome`、`AndroidSdk`、`Keystore`、`KeyAlias` 与 `PasswordEnvironmentVariable`。最后一个参数只传含密码的环境变量名称，默认 `QIMI_SIGNING_PASSWORD`；不能把密码本身放入命令行、日志或源码。[.env.example](../.env.example)只说明变量，不会自动加载。签名库与其他签名资料保存在仓库外；默认构建不要求签名资料，也不自动分发 APK。

从安全存储临时注入口令后运行签名脚本。它先完成核心 / APP 测试、Release lint 与构建，再从 APK 元数据读取版本，使用现有 Build Tools 的 `zipalign` / `apksigner` 签名并复验。通过后输出 `output/releases/<版本>/qimi-<版本>.apk`、`SHA256SUMS.txt` 和仅含公开证书摘要的 `certificate.txt`；同版本目录已存在时拒绝覆盖。默认 Build Tools 为 `35.0.0`，可通过 `BuildToolsVersion` 显式选择已有版本，离线使用 `-Offline`。完成后清除口令环境变量，并长期安全保留签名身份与可恢复口令。

分发前核对最终 APK 的版本、安装标识、权限、签名证书及 SHA-256，并验证安装；打包成功、GitHub 附件上传成功与设备验证分别记录。正式包与 `.dev` 开发包是两个应用，不会自动迁入开发包密码库。今后覆盖更新须保持正式安装标识和签名身份；不要通过卸载或清数据处理安装问题。

## 模拟器快捷解锁

Debug 在标准 Android Emulator 的已有密码库解锁页提供“一键解锁测试库”，无需键盘输入。它只提交现有合成夹具口令，继续经过正常密码验证、失败等待与会话撤销；主动锁定或返回前台后可再次点击。自定义主密码仍须手动输入，按钮不会重建库、修改主密码或覆盖文件。

完整控件与合成口令只位于 `app/src/debug/`，`app/src/release/` 对应入口为空；Release 无按钮或固定测试口令。此入口不保存用户主密码，也不自动解锁。

`QuickUnlockProbe` 是可单独运行的只读设备探针，验证不输入密码即可解锁、锁定后再次解锁且现库字节不变。需已有使用合成夹具口令的专用 debug 库，缺少库会失败，不创建或删除数据。

先构建并用 `adb install -r` 安装 debug 与 androidTest 包，再单独执行；不要为此运行会重建夹具的进程重开脚本：

```powershell
adb -s emulator-5580 shell am instrument -w -r -e dedicatedSyntheticDevice true -e class com.localpasswordmanager.app.QuickUnlockProbe com.localpasswordmanager.app.dev.test/androidx.test.runner.AndroidJUnitRunner
```

## 专用设备测试

测试会重建合成库，仅允许专用模拟器、debug applicationId 和显式授权参数。不得把已有用户资料的模拟器或手机当作测试环境。选择设备后运行：

```powershell
pwsh -NoProfile -File scripts/android.ps1 -Task :app:assembleDebugAndroidTest
adb -s emulator-5582 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5582 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5582 shell am instrument -w -r -e dedicatedSyntheticDevice true -e class com.localpasswordmanager.app.S1UiTest,com.localpasswordmanager.app.PasswordGeneratorUiTest,com.localpasswordmanager.app.EntryEditingUiTest,com.localpasswordmanager.app.InteractionRefinementTest com.localpasswordmanager.app.dev.test/androidx.test.runner.AndroidJUnitRunner
pwsh -NoProfile -File scripts/check-process-restart.ps1 -DeviceSerial emulator-5582 -DedicatedSyntheticDevice
pwsh -NoProfile -File scripts/check-synthetic-data.ps1 -DeviceSerial emulator-5582 -DedicatedSyntheticDevice
```

序列号仅为示例，可能在重启后变化。先用 `adb devices -l`、`adb -s <序列号> emu avd name` 和目标包名核对设备，再替换命令中的序列号。此前使用 `local_password_manager_ui_regression`（当时为 `emulator-5582`），2027-01-01 界面验收使用 `qimi_design_review`（最终为 `emulator-5586`）。仅在专用合成设备上重建 Debug 应用的 `noBackupFilesDir/vault`。保留用户预览设备及其数据，不运行重建夹具的套件，不卸载或清数据。

Gradle 默认设备套件包含上面四个类。生成器类验证预设与高级规则、128 位候选滑动与定时隐藏、取消与保存、锁定和重建。编辑类覆盖原值预填、同 ID 持久化、编辑时使用生成器及丢弃未保存变化。`InteractionRefinementTest` 检查主密码确认与独立临时显示、五字段超限纠错、长密码滚动、软键盘展开时的搜索与新增、未保存提醒与保存、长按说明和连续复制反馈。键盘用例需要专用 AVD 能实际弹出软键盘。上述四类均重建专用合成库，只读探针与视觉导出不在默认套件中。实际结果见[验证记录](validation-s1.md)。

普通与大字体深色生成器面板的合成截图通过安全窗口内 View 软件绘制，保存在 APP 的 `cache/password-generator-ui/`。独立进程检查先建立合成夹具，再 `force-stop` 且确认旧进程退出，最后单独运行不写库的 `ProcessRestartProbe`；缺少夹具或读取失败会失败，不跳过。

编辑专项同样仅在核验既定合成夹具后绘制列表 / 详情 / 编辑页面，保持 `FLAG_SECURE`，截图位于 APP 的 `cache/entry-editing-ui/`；普通及大字体深色的实际验证结果见验证记录。

多台设备连接时优先使用上述显式 `adb -s` 定向安装和运行，避免未经核验的 Gradle 设备筛选触及保留数据的模拟器。S1 解锁测试在物理触摸前核验按钮完整可见和键盘 / 窗口布局稳定，不关闭动画或以语义回调替代触摸；原认证 120 秒超时与安全断言保持。

合成扫描脚本将当前 debug APP 私有目录与其 UID 日志读取到本机 `output/verification/`，检查固定合成标记；要求 PowerShell 7.4+。不用于真实库或其他 APP，不证明密码学安全。

## UI 组件与只读检查

品牌矢量、透明 PNG 和导出方式见[品牌资产](../assets/brand/README.md)。Header 的 `brand_mark.xml` 与 Launcher 的 `icon_foreground.xml` 共享图形路径。API 33+ 的 adaptive icon 额外引用同一前景作为 `monochrome`。白瓷版使用蓝底白色前景。列表和详情共用 [AccountArtwork.kt](../app/src/main/java/com/localpasswordmanager/app/AccountArtwork.kt)，只按名称匹配通用图形，没有匹配时按名称稳定选取抽象图案。装饰图形不代表身份，不能作为自动填充依据。

[VaultScreen.kt](../app/src/main/java/com/localpasswordmanager/app/VaultScreen.kt)负责页面切换、授权代次、顶栏和窗口边距。建库与解锁、列表、表单、详情、帮助和生成器分别在同目录的 `AuthForm.kt`、`VaultList.kt`、`EntryForm.kt`、`EntryDetail.kt`、`VaultHelp.kt` 和 `PasswordGeneratorSheet.kt`。共享输入控件、正文和操作区的自适应布局、限时显示的长密码滚动与反馈见 [VaultWidgets.kt](../app/src/main/java/com/localpasswordmanager/app/VaultWidgets.kt)，主题与本地图标见 [VaultTheme.kt](../app/src/main/java/com/localpasswordmanager/app/ui/VaultTheme.kt) 和 [VaultIcons.kt](../app/src/main/java/com/localpasswordmanager/app/ui/VaultIcons.kt)。

列表按需渲染，`LazyListState` 只记在当前授权代次的内存中。输入错误定位到对应字段，读写失败在页首显示。复制结果只标记最近一次操作，不能确认写入时就地提示重试。动效不保留锁定前页面或秘密。完整体验预期与当前覆盖分别见[体验规格](experience-spec.md)。

### 同一批合成资料的视觉回归

[DesignReviewProbe.kt](../app/src/androidTest/java/com/localpasswordmanager/app/DesignReviewProbe.kt) 仅允许 `qimi_design_review` 或 `local_password_manager_ui_regression` 专用 AVD 和 `.dev` 包。先核对 `adb devices -l`、`adb -s <序列号> emu avd name` 与包名，并按前文定向安装 Debug 和 androidTest 两个包。以下示例为只读复查，缺少六条已知记录时会拒绝执行。

```powershell
adb -s emulator-5586 shell am instrument -w -r -e dedicatedSyntheticDevice true -e designReviewFixture existing -e class com.localpasswordmanager.app.DesignReviewProbe#light com.localpasswordmanager.app.dev.test/androidx.test.runner.AndroidJUnitRunner
```

仅在可重建的专用合成环境制备夹具时，把 `existing` 换为 `1`。这会重建该 Debug 合成库，另采集建库、空库和新增画面。将 `#light` 改为 `#darkLarge` 可单独检查深色 1.5 倍字体。320 × 640 dp 窄屏还会验证搜索和新增固定在底部、末行完整可见、取消新增恢复列表位置和重新搜索回到首行。探针在 `finally` 恢复字体和夜间设置。测试前若另行调整分辨率，应先记录原值并在结束时还原。导出只使用验证过的合成内容，检查窗口 `FLAG_SECURE` 和隐藏语义，应用内 View 绘制的 PNG 位于 `cache/design-review/`。只读模式开始和结束核对库文件字节，目录可能保留以前轮次的图像，取证时须核对本次模式和文件名。

### 既有单条 S1 夹具的只读检查

[UiPolishProbe.kt](../app/src/androidTest/java/com/localpasswordmanager/app/UiPolishProbe.kt)使用 `resetVault=false`，不建库、不保存、不删库。它要求现库仅有一条既定 S1 记录，名称、账号、密码、网址、备注五字段全部匹配，且检查前后 KDBX 字节相同。缺少夹具或出现未知资料即失败。先安装 debug 与 androidTest 包，在已有完整合成夹具的独立模拟器上定向执行。

```powershell
adb -s emulator-5582 shell am instrument -w -r -e dedicatedSyntheticDevice true -e class com.localpasswordmanager.app.UiPolishProbe com.localpasswordmanager.app.dev.test/androidx.test.runner.AndroidJUnitRunner
```

2026-10-01 的记录为 2 / 2 通过，分别检查当时普通界面与 `font_scale=1.5` / 系统深色；字体与夜间模式原值在 `finally` 恢复。10 张 PNG 由本应用 View 树软件绘制，仅允许已知合成资料，始终保留 `FLAG_SECURE`，不使用系统屏幕截图接口。设备输出为 APP 的 `cache/ui-polish/`，该次本机证据在 `output/verification/ui-polish-images/ui-polish/`。此历史结果不替代本轮编辑与列表调整的验证，也不代表完整 S1 回归或安全验收全部通过。

## S1 的实现边界

已接入创建主密码确认、新增 / 编辑账号密码记录、搜索、详情显示与复制，以及共享表单的密码生成底部面板。编辑从详情进入，原值预填五字段，保存向 `saveEntry` 传入原 ID 与编辑基准版本；失败保留输入，无修改返回原详情，有修改返回须明确丢弃。列表仅名称与固定 8 圆点密码遮罩；解锁与列表移除开发页脚，新增与详情移除“账号密码”标记，详情移除常驻剪贴板说明，真实限制保留在帮助页。

生成器采用 `java.security.SecureRandom`，无需新依赖；预设与高级规则、空值回退、长度边界见 UX-12，抽样及候选生命周期见 SEC-23。当前没有非密码登录方式、草稿、生成器内复制、随机口令、标签、待整理、恢复、生物识别或自动填充入口。后台或锁定丢弃候选及未保存输入，界面不承诺恢复；已开始的保存仍按原存储契约提交或回退。后续仍按[迭代路线](iteration-roadmap.md)推进。

主密码与字段按 Unicode code point 计数：主密码 8–128；名称 100、账号 256、密码 1024、网址 2048、备注 10000。账号、密码与主密码原值保留；未配对 UTF-16 surrogate 拒绝，不替换。搜索仅用名称、账号与网址 host 的 NFC / 大小写派生值，不覆盖密码、备注或 URL path / query，不写磁盘索引。

Android 层把正式库和候选/回退文件放在 `noBackupFilesDir/vault`，配置 `allowBackup=false`、旧版与 cloud / device-transfer 排除规则；目录 `fsync` 适配由 [AndroidDurability.kt](../app/src/main/java/com/localpasswordmanager/app/AndroidDurability.kt)实现。系统云备份、D2D 和厂商迁移必须另行实测，当前不能宣称全部外流路径验证通过。

会话后台、锁屏、主动锁定和前台约 5 分钟闲置撤销。UI 授权代次先失效，正在执行的写入完成提交或回退；迟到结果不能重新显示内容。全部窗口 `FLAG_SECURE`；Activity 不保存页面 Bundle，输入禁用自动纠错并向 IME 请求禁止个性化学习，排除系统自动填充接收。无法保证受控系统、恶意输入法或所有运行时内存副本不泄露。

密码显示约 10 秒后隐藏；复制标记敏感，约 30 秒或锁定时核对本次 UUID 与系统剪贴板时间戳后清理。无法读取时保留核验信息，返回前台且获得焦点后重试；进程结束、后台限制及接收方/输入法副本不能保证清除。反馈不包含原值。
