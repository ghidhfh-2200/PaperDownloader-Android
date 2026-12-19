# Article Downloader（公众号试卷下载器）

一款 Android 应用：抓取**微信公众号文章**里的试卷/题目图片，经筛选后合成多页 PDF，保存到系统「下载」目录，并支持预览、打印与管理。

> 早期版本曾是「小红书 / 公众号 图片下载器」。目前主流程已聚焦微信公众号文章（试卷）；小红书抓取逻辑（`XhsScraper.kt`）与扫码登录页（`LoginActivity.kt`）仍保留在仓库中，但已不在当前 UI 流程里使用。

## 功能

- **链接管理**：粘贴公众号文章链接（单篇 / 多篇，每行一个），自动抓取文章标题回显。
- **试卷源**：内置入口（如「学教有方」）+ 自定义试卷源，持久化保存。
- **内嵌浏览器**：`WebView` 打开公众号文章，注入悬浮「复制链接并跳转」按钮，通过 `articledownloader://` scheme 回跳并自动回填链接。
- **抓取**：WebDroid 无头 `WebView` 打开文章页，解析标题（`#activity-name` / `.rich_media_title`）与图片（`img[data-src]` / `src` / `data-original` / `data-echo`）。
- **图片下载**：OkHttp 多线程下载（笔记级 + 图片级并发），带 UA / Referer，自动识别图片格式、剔除 `<1KB` 占位图与非图片响应。
- **图片筛选**：缩略图画廊、全选 / 反选 / 单选、大图预览（双指缩放）、按尺寸过滤（「少数服从多数」剔除头像 / 广告等异尺寸图）。
- **PDF 合成**：`android.graphics.pdf.PdfDocument`（150 DPI），按所选图片顺序合成为多页 PDF。
- **PDF 保存**：MediaStore 写入公共 `Download/<文件夹>/`（默认 `ArticleDownloader`，可在设置中修改；Android 9 及以下走传统外部存储路径）。
- **下载历史**：列出已生成的 PDF，支持打开 / 打印 / 重命名 / 删除。
- **打印**：`PrintManager` + `PdfRenderer` 直接打印 PDF。

## 技术栈

| 领域 | 技术 |
|---|---|
| 语言 | Kotlin 2.2.10 |
| 构建 | Gradle（Kotlin DSL）+ AGP 9.4.0，foojay 工具链自动解析 JDK 17 |
| UI | Jetpack Compose + Material 3（Compose BOM 2026.02.01）、Activity Compose |
| 状态管理 | `AndroidViewModel` + `StateFlow` / `MutableState` + Kotlin Coroutines / Flow |
| 网络 | OkHttp 4.12.0（图片 / 标题下载） |
| 网页抓取 | WebDroid（`dev.webdroid` 无头浏览器库，vendor 到 `:webdroid` 模块）+ `androidx.webkit` 1.12.1 |
| PDF | `android.graphics.pdf.PdfDocument`（合成）、`MediaStore`（存储）、`PrintManager` + `PdfRenderer`（打印） |
| SDK | `compileSdk` / `targetSdk` 37，`minSdk` 26（Android 8.0+） |
| 测试 | JUnit 4.13.2、Espresso 3.5.1、androidx.test |

## 模块结构

- `:app` —— 主应用：Compose UI（`ui/`）+ 抓取 / 下载 / PDF 逻辑（`scraper/`）。
- `:webdroid` —— 已 vendor 的 WebDroid 无头 `WebView` 浏览器库，编译时统一使用本项目的 AGP / Kotlin / SDK 版本。

## 构建

```bash
cd /mnt/data2/programming/projects/Android/ArticleDownloader
./gradlew :app:assembleDebug
```

要求：JDK 17+（项目通过 `foojay` 工具链自动解析）、Android SDK 37（`local.properties` 已指向 `/mnt/data1/AndroidSDK`）。

> 若在沙箱环境里 Gradle 因 `~/.gradle` 只读而报 `.lck` 错误，把 `GRADLE_USER_HOME` 指向工作区内即可：
> ```bash
> GRADLE_USER_HOME=$PWD/.gradle-home ./gradlew :app:assembleDebug
> ```

## 使用

1. 在主页粘贴公众号文章链接，或点「挑选试卷」→ 选试卷源 → 内嵌浏览器打开 → 「复制链接并跳转」回填链接。
2. 点「下载」，等待抓取与图片下载完成。
3. 在「图片筛选」页勾选要保留的图片（默认已按尺寸过滤），点「生成PDF」。
4. 到「下载历史」里打开 / 打印 / 重命名 / 删除生成的 PDF。

## 与早期 Python 版的对应关系

项目最初由 Python 版 [Scrapling](/mnt/data2/programming/projects/Python/Scrapling) 移植而来，主要对应关系保留如下：

| Python (Scrapling) | Android (本仓库) |
|---|---|
| `wechat.py` fetch_article | `scraper/WechatScraper.kt` |
| `test.py`（小红书） | `scraper/XhsScraper.kt`（已不在主流程） |
| `curl_cffi` 图片下载 | `scraper/ImageDownloader.kt`（OkHttp） |
| Pillow `build_pdf` | `scraper/PdfBuilder.kt` |
| 目录分配 / manifest | `scraper/Storage.kt`、`scraper/UrlUtil.kt` |
| `gui.py` | `ui/HomeScreen.kt`、`ui/GalleryScreen.kt`、`ui/HistoryScreen.kt`、`ui/DownloadViewModel.kt` 等 |

## 已知限制 / 后续

- `minSdk 26`（WebDroid 要求，Android 8.0+）。
- 下载在 `ViewModel` 协程中运行；批量下载如需后台保活，建议后续包一层 `ForegroundService`（WebDroid 文档建议长时间会话绑定前台服务）。
- AVIF 图片解码依赖 Android 12+，旧设备会跳过 AVIF（公众号图片以 WebP/JPEG 为主，影响小）。
- 公众号图片 CDN 用 OkHttp 直连（正常 TLS 指纹）；若 CDN 加强反爬，可改为经 WebDroid 页面内 `fetch` 获取字节。
