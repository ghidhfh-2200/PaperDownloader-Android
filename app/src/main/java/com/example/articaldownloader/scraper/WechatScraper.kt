package com.example.articaldownloader.scraper

import dev.webdroid.Page
import dev.webdroid.WaitUntil
import kotlinx.coroutines.delay

object WechatScraper {

    suspend fun scrape(page: Page, url: String): ScrapedImages {
        page.goto(url, WaitUntil.Load, 60_000)
        // 等正文容器或图片出现，避免 onPageFinished 提前触发导致读到空页面
        try {
            page.waitForFunction("!!document.querySelector('#js_content') || document.images.length > 0", 12_000)
        } catch (_: Exception) {
        }
        delay(600)
        val finalUrl = page.url()
        val title = extractTitle(page)
        val urls = extractImages(page, finalUrl)
        return ScrapedImages(
            id = url,
            title = title,
            pageUrl = finalUrl,
            imageUrls = urls,
            userAgent = BrowserHost.DEFAULT_UA,
            cookieHeader = "",
        )
    }

    private suspend fun extractTitle(page: Page): String {
        for (selector in listOf("#activity-name", ".rich_media_title")) {
            try {
                val el = page.querySelector(selector)
                if (el != null && el.text.isNotBlank()) return el.text.trim()
            } catch (_: Exception) {
            }
        }
        return page.title().trim().ifBlank { "文章" }
    }

    private suspend fun extractImages(page: Page, baseUrl: String): List<String> {
        val urls = LinkedHashSet<String>()
        try {
            val imgs = page.querySelectorAll("img")
            for (img in imgs) {
                for (attr in listOf("data-src", "src", "data-original", "data-echo")) {
                    val v = img.attributes[attr]
                    if (v.isNullOrBlank()) continue
                    val abs = UrlUtil.absolute(baseUrl, v) ?: continue
                    if (abs.startsWith("http://") || abs.startsWith("https://")) urls.add(abs)
                }
            }
        } catch (_: Exception) {
        }
        return urls.toList()
    }
}
