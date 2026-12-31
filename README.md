# 栖密 · Qimi

**简体中文** · [English](README.en.md)

[项目主页](https://chenzhiyong1994.github.io/qimi/) · [GitHub](https://github.com/chenzhiyong1994/qimi) · [问题反馈](https://github.com/chenzhiyong1994/qimi/issues)

[1.0.0 发行页](https://github.com/chenzhiyong1994/qimi/releases/tag/v1.0.0) · [下载 Android APK](https://github.com/chenzhiyong1994/qimi/releases/download/v1.0.0/qimi-1.0.0.apk) · [发行说明与安装边界](docs/releases/1.0.0.md)

**密码留在本地，轻松留给日常。**

![栖密产品宣传：密码留在本地，轻松留给日常](assets/promo/qimi-banner.png)

栖密是一款面向 Android 的开源本地密码管理应用，用主密码保护账号资料，让记录、查找和手动取用更顺手。应用不申请 `INTERNET` 权限，不接入云账户、云同步、联网埋点或远程图标。

**1.0.0** 提供本地建库、记录编辑、密码生成与手动取用，工程范围对应 S1 及其增量。正式版本号不表示完整 MVP 或安全验收完成：备份恢复、草稿、生物识别和自动填充尚未实现，完整安全审查与系统云备份 / 设备迁移实测尚未完成。请只使用合成资料测试，勿用于保管真实密码。实现、验证和实际发布状态见[项目状态](docs/project-status.md)与[验证记录](docs/validation-s1.md)。

## 当前能力

本地源码已采用「白瓷」界面。搜索和新增固定在列表底部，详情可直接复制，表单在相应字段提示错误。上面的 1.0.0 安装包和公开截图仍为此前版本。详见[界面与交互](docs/experience-spec.md#10s1-当前界面实现)。

- 创建本地加密密码库，以主密码解锁。
- 新增或从详情编辑名称、账号、密码、网址与备注，保留原值；保存才更新原记录。
- 新增或编辑账号时自动生成密码：简单 / 普通 / 复杂三档，默认普通；高级自定义可选复杂程度、8–128 位长度与字符类型，候选确认使用后才填入表单。
- 搜索记录，列表仅展示名称与固定密码遮罩；进入详情核对账号，按需显示或复制密码。
- 主动锁定与后台锁定，密码定时隐藏和敏感剪贴板清理。
- 原生 Compose 界面支持深色模式和系统字号。图标随包提供，账号图形只根据名称在本机绘制。

密码库使用 KDBX 4.1，保存过程包含候选复验、原子提交与失败回退。参数、数据保真和兼容边界见[密码库核心契约](vault-core/README.md)。外部 KDBX 互操作尚未验证。

## 后续路线

| 增量 | 计划内容 |
| --- | --- |
| S2 | 离线加密备份、可读性验证、恢复与失败保全 |
| S3 | 零散资料整理、其他登录方式、加密草稿与中断恢复 |
| S4 | 标签与收藏、生成候选的草稿 / 复制衔接、历史和回收站 |
| S5 | 生物识别解锁与可信目标的系统自动填充 |
| S6 | 完整 MVP、兼容与安全验收、发布准备 |

表中能力尚未实现。基础编辑与密码生成已按用户要求提前接入 S1；编辑没有草稿，后台或锁定丢弃未保存输入，生成器内不提供复制。后续继续推进 S2。完整依赖和验收边界见[迭代路线](docs/iteration-roadmap.md)。

## 构建与验证

准备 **JDK 17**、**Android SDK Platform 36** 和 **Build Tools 35.0.0**，配置 `JAVA_HOME` 与 `ANDROID_HOME`。项目自带 **Gradle 8.14.5** Wrapper，不需要全局安装 Gradle。首次构建需要下载声明的工具与依赖；APP 本身没有联网功能。最低配置为 Android 10（API 29），实际设备支持范围仍在验证。

Windows / PowerShell 7，在项目根目录运行：

```powershell
pwsh -NoProfile -File scripts/android.ps1
pwsh -NoProfile -File scripts/check-package.ps1
pwsh -NoProfile -File scripts/check-docs.ps1
```

Linux / macOS，在配置好同样的 JDK 与 SDK 后运行 Gradle Wrapper：

```bash
./gradlew :vault-core:test :app:testDebugUnitTest :app:lintDebug \
  :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest \
  --no-daemon --console=plain
```

默认构建的 Debug APK 输出至 `app/build/outputs/apk/debug/app-debug.apk`；未签名 Release 输出至 `app/build/outputs/apk/release/app-release-unsigned.apk`。分发文件名为 `qimi-1.0.0.apk`，签名打包单独执行，签名资料保存在仓库外。版本、依赖校验、重建和设备测试步骤见[开发文档](docs/development.md)。设备测试会重建合成夹具，只可在专用合成测试模拟器上执行。

Debug 的标准 Android Emulator 解锁页提供“一键解锁测试库”，仅适用于已有合成夹具口令的密码库。它仍经过正常认证，不创建或覆盖密码库；Release 不包含该按钮或合成口令。

## 参与开发

欢迎通过 [Issues](https://github.com/chenzhiyong1994/qimi/issues) 提交可复现问题和通过 [Pull Requests](https://github.com/chenzhiyong1994/qimi/pulls) 改进实现、测试或文档。请使用合成资料，不上传真实密码库、密码、密钥或未脱敏日志。涉及密码库、恢复和自动填充的改动须保留现有安全边界，并提供对应验证证据。

维护与阅读入口：

- [项目状态](docs/project-status.md)、[项目约束](AGENTS.md)：当前事实与维护约定。
- [产品方案](docs/product-plan.md)、[体验规格](docs/experience-spec.md)：目标、范围与用户路径。
- [安全与数据规格](docs/security-and-data.md)、[验收场景](docs/acceptance.md)：数据边界与验证要求。
- [开发文档](docs/development.md)、[核心模块](vault-core/README.md)、[决策记录](docs/decisions.md)：重建、存储契约与技术选择。
- [品牌资产](assets/brand/README.md)：Logo 矢量、透明 PNG 与导出方式。

## 许可证

自有源码与成品品牌资产采用 [Apache-2.0](LICENSE)。第三方许可和归属见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 与 [NOTICE](NOTICE)。
