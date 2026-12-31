# 栖密 1.1.0 宣传素材

[双语 README 封面](qimi-banner.png)和主页分享预览沿用白瓷版的色彩与排版。右边的手机显示实际[密码库](qimi-list.png)，外框、蓝色曲面与文字由本仓库的 [HTML 模板](banner.html)绘制。画面已标明使用合成数据。

密码库、[编辑](qimi-edit.png)、[生成器](qimi-generator.png)和[详情](qimi-detail.png)均来自 Android 16 专用合成模拟器。四张原图均为 1080 × 2400，保留真实中文界面和密码遮罩。详见[截图来源与复现方式](screenshots-source.md)。English 仅用于项目介绍。

五张 PNG 在 [website/assets](../../website/assets/) 各有一份字节相同的部署副本。网页[蓝色标记](../../website/assets/qimi-symbol.svg)沿用[品牌原稿](../brand/README.md)轮廓。替换图片时同步这两个目录，检查可见内容、元数据和校验值。APP 无需联网加载展示素材。

## 离线导出封面

在仓库根目录用 Python Playwright 和本机 Edge 执行下列代码。导出文件位于当前目录，先核对画面再更新两份副本。参考环境为 Windows、Edge 159.0.4402.78、Playwright 1.58.0、Noto Sans SC 与 Segoe UI。系统字体、浏览器版本与光栅化差异可能改变输出字节。

```python
from pathlib import Path
from playwright.sync_api import sync_playwright

with sync_playwright() as p:
    browser = p.chromium.launch(channel="msedge", headless=True)
    page = browser.new_page(viewport={"width": 1600, "height": 900},
                            device_scale_factor=1.5, color_scheme="light",
                            reduced_motion="reduce", offline=True, service_workers="block")
    page.goto(Path("assets/promo/banner.html").resolve().as_uri())
    page.evaluate("document.fonts.ready")
    page.locator("img").evaluate("img => img.decode()")
    page.evaluate("new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)))")
    page.screenshot(path="qimi-banner.png", animations="disabled")
    browser.close()
```

本版输出为 2400 × 1350 PNG，SHA-256 为 `cdf85d87fb9f9bb4f348ba5b16be320d300c8eba8e7d9428d76eec0b6baf77ab`。
