package com.example.articaldownloader.scraper

import android.content.Context
import dev.webdroid.ResourceType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * 负责：WebView 抓取图片地址 → OkHttp 多线程下载图片到临时目录。
 * 不生成 PDF、不持久化，供后续「图片列表手动筛选 → 生成 PDF」使用。
 */
class Downloader(context: Context) {

    private val appContext = context.applicationContext
    private val client = ImageDownloader.defaultClient()

    private val tempRoot: File
        get() = File(appContext.cacheDir, "artical_downloader")

    /** 删除所有临时图片目录。 */
    fun cleanupTemp() {
        runCatching { tempRoot.deleteRecursively() }
    }

    suspend fun downloadImages(
        platform: Platform,
        urls: List<String>,
        workers: Int = 2,
        imageConcurrency: Int = 4,
        delayMillis: Long = 1000,
        log: (String) -> Unit,
        onStatus: (String) -> Unit = {},
    ): List<DownloadedNote> = withContext(Dispatchers.IO) {
        val seen = LinkedHashSet<String>()
        val entries = urls.mapNotNull { url ->
            val key = if (platform == Platform.XHS) UrlUtil.extractNoteId(url) else url
            if (seen.add(key)) url else null
        }
        if (entries.isEmpty()) return@withContext emptyList()

        val storage = Storage(tempRoot)
        val used = mutableMapOf<String, String>()
        val jobs = mutableListOf<DownloadJob>()

        // 阶段一：逐篇用独立 WebView 解析（避免复用页面导致第二篇加载失败）
        val browser = BrowserHost.create(appContext)
        try {
            for ((idx, url) in entries.withIndex()) {
                onStatus("解析 ${idx + 1}/${entries.size}")
                log("")
                log("[${idx + 1}/${entries.size}] 解析 $url")
                val scraped = try {
                    val page = browser.newPage()
                    try {
                        page.blockResourceTypes(ResourceType.Images, ResourceType.Fonts, ResourceType.Media)
                        when (platform) {
                            Platform.XHS -> XhsScraper.scrape(page, url)
                            Platform.WECHAT -> WechatScraper.scrape(page, url)
                        }
                    } finally {
                        withContext(NonCancellable) {
                            try { page.close() } catch (_: Throwable) {}
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = if (e is ScrapeException) e.message else (e.message ?: e.javaClass.simpleName)
                    log("  [x] $msg")
                    if (delayMillis > 0) delay(delayMillis)
                    continue
                }
                if (scraped.imageUrls.isEmpty()) {
                    log("  [x] 没有找到图片（未登录/不可见/页面结构变化）")
                    if (delayMillis > 0) delay(delayMillis)
                    continue
                }
                val folder = storage.resolveNoteFolder(scraped.title, scraped.id, used)
                log("  [i] 标题：${scraped.title}，图片 ${scraped.imageUrls.size} 张")
                jobs.add(DownloadJob(scraped, folder))
                if (delayMillis > 0) delay(delayMillis)
            }
        } finally {
            withContext(NonCancellable) {
                try { browser.close() } catch (_: Throwable) {}
            }
        }

        // 阶段二：并发下载（笔记级并发 + 图片级并发）
        val noteSemaphore = Semaphore(maxOf(1, workers))
        coroutineScope {
            jobs.map { job ->
                async(Dispatchers.IO) {
                    noteSemaphore.withPermit { downloadNote(job, imageConcurrency, log, onStatus) }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private suspend fun downloadNote(
        job: DownloadJob,
        imageConcurrency: Int,
        log: (String) -> Unit,
        onStatus: (String) -> Unit,
    ): DownloadedNote? {
        val folder = job.folder
        val scraped = job.scraped
        folder.mkdirs()
        folder.listFiles()?.forEach { runCatching { it.delete() } }

        val label = scraped.title
        val total = scraped.imageUrls.size
        log("[$label] 开始下载 $total 张图片（并发 $imageConcurrency）……")

        val semaphore = Semaphore(maxOf(1, imageConcurrency))
        val completed = AtomicInteger(0)
        val results = coroutineScope {
            scraped.imageUrls.map { url ->
                async(Dispatchers.IO) {
                    val d = semaphore.withPermit {
                        ImageDownloader(client).download(url, scraped.pageUrl, scraped.userAgent, scraped.cookieHeader)
                    }
                    val n = completed.incrementAndGet()
                    onStatus("$label $n/$total")
                    d
                }
            }.awaitAll()
        }

        val saved = mutableListOf<ImageItem>()
        results.forEachIndexed { i, d ->
            val url = scraped.imageUrls[i]
            if (d == null) {
                log("[$label] (${i + 1}/$total) 下载失败")
                return@forEachIndexed
            }
            val data = d.data
            val ct = d.contentType
            if (!((ct ?: "").startsWith("image/") || ImageUtils.looksLikeImage(data))) {
                log("[$label] (${i + 1}/$total) 跳过（非图片：${ct ?: "unknown"}）")
                return@forEachIndexed
            }
            if (data.size < 1024) {
                log("[$label] (${i + 1}/$total) 跳过（<1KB 疑似占位图）")
                return@forEachIndexed
            }
            val idx = saved.size + 1
            val filename = "%02d.%s".format(idx, ImageUtils.guessExtension(data, ct))
            if (runCatching { File(folder, filename).writeBytes(data) }.isSuccess) {
                saved.add(ImageItem(idx, filename, url, ct ?: "", data.size.toLong()))
                log("[$label] (${i + 1}/$total) $filename  ${"%.1f".format(data.size / 1024.0)} KB")
            }
        }

        if (saved.isEmpty()) {
            runCatching { folder.deleteRecursively() }
            return null
        }
        val files = saved.map { File(folder, it.file) }.sortedBy { it.name }
        return DownloadedNote(scraped.title, folder, files)
    }

    private data class DownloadJob(val scraped: ScrapedImages, val folder: File)
}
