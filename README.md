# Artical Downloader（小红书 / 公众号 图片下载器）

把 Python 版 [Scrapling](/mnt/data2/programming/projects/Python/Scrapling)（`test.py` 小红书 + `wechat.py` 公众号）移植到 Android 的应用。

- 抓取页面：使用 [WebDroid](/mnt/data2/programming/projects/Android/WebDroid/webdroid) —— 内嵌在 App 里的无头 `WebView` 浏览器（非 PC 端 CDP / headless 方案）。其 `:headless` 模块已 **vendor** 到本项目的 `:webdroid` 模块，编译时统一使用本项目的 AGP/Kotlin/SDK 版本。
- 图片下载：OkHttp（带 Cookie / Referer / UA，对应 Python 的 `curl_cffi`）。
- PDF 合成：`android.graphics.pdf.PdfDocument`（对应 Pillow）。
- 登录小红书：可见 `WebView` 登录页；`CookieManager` 是进程全局的，登录态自动被 WebDroid 无头页共享。

## 功能

| 平台 | 做法 |
|---|---|
| 小红书 | WebDroid 打开笔记页 → 读 `window.__INITIAL_STATE__` 的 `imageList`（有序）+ DOM 兜底（滚动/懒加载/方向键）→ 按域名过滤 + 去重 + 挑最高清 → 带 Cookie+Referer 下载 → 合成 PDF |
| 公众号 | WebDroid 打开文章页 → 解析标题（`#activity-name`/`.rich_media_title`）和图片（`img[data-src]` 等）→ 带 Referer 下载 |

- 单篇 / 批量（每行一个链接）
- 下载并合成 PDF / 只下载图片
- 日志实时显示
- 缩略图画廊：筛选、全选/取消全选、删除选中、一键合成 PDF
- 输出到 `Android/data/com.example.articaldownloader/files/downloads/<标题>/`，内含 `01.webp`、`<标题>.pdf`、`manifest.json`

## 构建

```bash
cd /mnt/data2/programming/projects/Android/ArticalDownloader
./gradlew :app:assembleDebug
```

要求：JDK 17+（项目走 `foojoy` 工具链自动解析）、Android SDK 37（`local.properties` 已指向 `/mnt/data1/AndroidSDK`）。

> 若在沙箱环境里 Gradle 因 `~/.gradle` 只读而报 `.lck` 错误，把 `GRADLE_USER_HOME` 指向工作区内即可：
> ```bash
> GRADLE_USER_HOME=$PWD/.gradle-home ./gradlew :app:assembleDebug
> ```

## 使用

1. 首次下载小红书：点「登录小红书」→ 扫码登录 → 返回。
2. 选择平台，粘贴链接（每行一个），点「下载并合成 PDF」或「只下载图片」。
3. 下载完成后自动进入画廊，可删图或重新合成 PDF。

## 与 Python 端的对应关系

| Python (Scrapling) | Android (本仓库) |
|---|---|
| `test.py` StealthySession/RemoteSession | `scraper/XhsScraper.kt`（WebDroid） |
| `test.py` JS 提取脚本 | `XhsScraper.kt` 内联的 `JS_*` |
| `wechat.py` fetch_article | `scraper/WechatScraper.kt` |
| `curl_cffi` 图片下载 | `scraper/ImageDownloader.kt`（OkHttp） |
| Pillow `build_pdf` | `scraper/PdfBuilder.kt` |
| 目录分配 / manifest | `scraper/Storage.kt`、`scraper/UrlUtil.kt` |
| `gui.py` | `ui/HomeScreen.kt`、`ui/GalleryScreen.kt`、`DownloadViewModel.kt` |

## 已知限制 / 后续

- `minSdk 26`（WebDroid 要求，Android 8.0+）。
- 下载在 ViewModel 协程中运行；批量下载如需后台保活，建议后续包一层 `ForegroundService`（WebDroid 文档建议长时间会话绑定前台服务）。
- AVIF 图片解码依赖 Android 12+；旧设备会跳过 AVIF（小红书图片以 WebP/JPEG 为主，影响小）。
- 小红书图片 CDN 用 OkHttp 直连（正常 TLS 指纹）；若 CDN 加强反爬，可改为经 WebDroid 页面内 `fetch` 获取字节。
