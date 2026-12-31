# 栖密 · Qimi

**简体中文** · [English](README.en.md)

[项目主页](https://chenzhiyong1994.github.io/qimi/) · [GitHub](https://github.com/chenzhiyong1994/qimi) · [问题反馈](https://github.com/chenzhiyong1994/qimi/issues)

[1.1.0 发行页](https://github.com/chenzhiyong1994/qimi/releases/tag/v1.1.0) · [下载 Android APK](https://github.com/chenzhiyong1994/qimi/releases/download/v1.1.0/qimi-1.1.0.apk) · [更新说明与校验值](docs/releases/1.1.0.md)

**密码留在本地，轻松留给日常。**

![栖密白瓷版密码库和底部搜索栏，使用虚构示例](assets/promo/qimi-banner.png)

栖密是一款开源的 Android 本地密码管理器。用主密码解锁，就能记录、查找和复制账号与密码。应用不申请 `INTERNET` 权限，无需注册，没有云同步、联网埋点或远程图标。

**1.1.0 · 白瓷**　打开密码库，第一屏就是账号列表。搜索和新增移到底部，复制按钮紧挨对应内容，输入错误会在字段旁提示。[查看界面与交互](docs/experience-spec.md#10s1-当前界面实现)

已有 1.0.0 正式版时，直接安装新 APK。**请勿卸载旧版或清除数据。** 开发版 `.dev` 与正式版的密码库相互独立。

**请只用虚构资料测试，勿保存真实密码。** 目前没有备份恢复，忘记主密码无法找回。完整安全审查、系统云备份与设备迁移排除实测仍待完成。详见[项目状态](docs/project-status.md)与[验证记录](docs/validation-s1.md)。

## 当前能力

适用于 Android 10 及以上版本，应用界面为简体中文。

- 创建本地加密密码库，以主密码解锁。
- 新增或编辑记录时，只需填名称和密码。账号、网址和备注可选，保存后生效。
- 生成密码时可选简单、普通或复杂，默认普通 20 位。高级模式可选字符类型与 8–128 位长度。选用后仍需保存。
- 按名称、账号或域名搜索。列表只显示名称和固定长度的密码遮罩，进入详情后可查看或复制。
- 可主动锁定，退到后台也会锁定。显示的密码约 10 秒后隐藏，应用会尝试清理自己复制的内容。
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

默认构建的 Debug APK 输出至 `app/build/outputs/apk/debug/app-debug.apk`，未签名 Release 输出至 `app/build/outputs/apk/release/app-release-unsigned.apk`。分发文件名为 `qimi-1.1.0.apk`，签名打包单独执行，签名资料保存在仓库外。版本、依赖校验、重建和设备测试步骤见[开发文档](docs/development.md)。设备测试会重建合成夹具，只可在专用合成测试模拟器上执行。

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
