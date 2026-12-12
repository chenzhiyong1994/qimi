# 栖密 · 本地密码管理

Android 首发。产品概览见 [README](README.md)。续做迭代或判断已实现、已验收和已发布范围时，核对[项目状态](docs/project-status.md)及其引用的证据。局部任务直接查对应规格，涉及安全与数据时同时核对[安全与数据规格](docs/security-and-data.md)。

## 数据与设备边界

- 密码数据仅存本地。禁止云账户、云同步、联网埋点、远程图标和云端 AI 处理密码。最终安装包无 `INTERNET` 权限，系统云备份、设备间传输与厂商迁移须分别排除并实测。
- 账号、密码和主密码原值保真。网址、备注、待整理原文、历史、草稿和元数据也受加密、备份与日志约束。未知自动填充目标不释放凭据，不以名称或模糊 URL 建立信任。
- 保存、恢复、迁移与主密码修改须可验证提交和回退，不静默覆盖、不虚报成功。说明主密码遗失、旧备份、本机快照与永久删除的实际边界，不引入解密后门或承诺绝对安全。
- 开发、原型与测试只用合成资料。真实密码、客户资料、密钥与内部链接不进源码或文档。保留用户库、备份与设备数据，不卸载或清数据。
- 设备测试只用[开发文档](docs/development.md)规定的专用合成模拟器，核对序列号及包名。普通设备套件会重建 Debug 合成库，验证已有夹具时选对应只读探针。用 `android.ps1` 执行 connected 任务须显式指定 `-DeviceSerial` 和 `-DedicatedSyntheticDevice`。

## 按任务选择依据和检查

- 范围、优先级和增量依赖见[产品方案](docs/product-plan.md)与[迭代路线](docs/iteration-roadmap.md)。按可独立验证的增量推进，区分方案、待决项与[已确认决策](docs/decisions.md)。记录新选择的实际版本、理由、兼容边界与重建入口。
- 页面、表单与用户路径见[体验规格](docs/experience-spec.md)，存储契约见[核心模块](vault-core/README.md)。开源、双语 README、主页与发布见[开源规范](docs/open-source.md)。
- 在仓库根目录按改动运行下列检查，工具链见开发文档，不借用兄弟项目。按[验收场景](docs/acceptance.md)验证行为，静态检查不能替代设备实测。

| 改动范围 | 检查入口 |
| --- | --- |
| 文档、链接与规则编号 | `pwsh -NoProfile -File scripts/check-docs.ps1` |
| Android 或核心代码 | `pwsh -NoProfile -File scripts/android.ps1` |
| 构建后检查合并 Manifest 的权限和备份排除配置（默认 Release） | `pwsh -NoProfile -File scripts/check-package.ps1` |

实现、验收证据或待办变化时更新项目状态。逐项结果与限制写入对应验证记录，如 [S1 记录](docs/validation-s1.md)。
