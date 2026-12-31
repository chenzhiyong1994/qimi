# 1.1.0 白瓷界面截图来源

2027-01-01，在专用 Android 16 / API 36 模拟器 `qimi_design_review` 上用 [DesignReviewProbe](../../app/src/androidTest/java/com/localpasswordmanager/app/DesignReviewProbe.kt) 实际操作并导出。使用 1.1.0 / 3 Debug 安装包，1080 × 2400、420 dpi、浅色、系统字号 1.0。正式包的覆盖升级和读写另见[签名验证](../../docs/validation-s1.md#110-正式签名制品验证)。

画面由应用内的 Activity 与 Dialog 视图按窗口位置绘制，保留 `FLAG_SECURE`，不包含系统状态栏和导航栏的系统绘制层。四张图只更改文件名，未重排、缩放、改字或替换控件。主页中的手机边框由 CSS 绘制。

| 文件 | 导出的 PNG | 实际场景 |
| --- | --- | --- |
| [密码库](qimi-list.png) | `light-list.png` | 六条合成记录，名称与固定密码遮罩，底部搜索和新增 |
| [详情](qimi-detail.png) | `light-detail.png` | 个人邮箱，账号及密码可分别复制 |
| [编辑](qimi-edit.png) | `light-edit.png` | 网址和备注展开，未作修改 |
| [生成器](qimi-generator.png) | `light-generator.png` | 普通模式，20 位，候选隐藏，高级自定义关闭 |

## 合成数据与复现

仅在专用合成设备上按[开发文档](../../docs/development.md#同一批合成资料的视觉回归)核对序列号、AVD 与包名。只读复查使用 `designReviewFixture=existing` 和 `DesignReviewProbe#light`。探针校验六条记录的所有字段、检查窗口和可见文本，在操作前后对照密码库文件字节。数据不符时停止，不会在此模式下重建。另行制备新夹具会重建专用开发库，具体限制见开发文档。

六条记录为个人邮箱、工作空间、Mori Studio、灵感笔记、旅行相册和书签收藏。可见账号和网址使用预留示例域名 `example.com`。主密码、原密码与候选密码均未显示。该组图片仅用于界面演示。

设备输出目录为 `com.localpasswordmanager.app.dev` 的 `cache/design-review/`。只导出本次运行生成的上述四个文件。使用 `adb -s <序列号> exec-out run-as com.localpasswordmanager.app.dev cat cache/design-review/<文件名>` 时需要二进制保真的重定向，PowerShell 需 7.4 或更新版本。

本轮只读复验通过，四张图片与定稿和部署副本的 SHA-256 分别一致。完整记录见[验证记录](../../docs/validation-s1.md#110-正式签名制品验证)和[开源展示记录](../../docs/open-source.md)。旧版截图的来源及当时的探针命令保留在 [1.0.0 主页归档](https://github.com/chenzhiyong1994/qimi/blob/4802e0fdaaf7c5a9cada97e9f9d40cbe14428107/assets/promo/screenshots-source.md)。
