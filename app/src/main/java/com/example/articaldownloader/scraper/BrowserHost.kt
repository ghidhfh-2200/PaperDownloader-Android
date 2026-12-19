package com.example.articaldownloader.scraper

import android.content.Context
import dev.webdroid.BrowserConfig
import dev.webdroid.HeadlessBrowser
import dev.webdroid.Page
import dev.webdroid.Timeouts

object BrowserHost {
    const val DEFAULT_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    /** 桌面 UA，让小红书/公众号按 PC 端 SSR 渲染，拿到 __INITIAL_STATE__。 */
    fun create(context: Context, totalMillis: Long = 30 * 60_000L): HeadlessBrowser =
        HeadlessBrowser.create(
            context.applicationContext,
            BrowserConfig(
                enableProtocolBackend = false,
                timeouts = Timeouts(
                    navigationMillis = 60_000,
                    settleMillis = 20_000,
                    scriptMillis = 20_000,
                    totalMillis = totalMillis,
                ),
                maxSessions = 1,
                allowPrivateAddresses = false,
                userAgent = DEFAULT_UA,
            ),
        )

    /** 收集小红书相关 cookie，拼成 "k=v; k2=v2" 供 CDN 图片下载。 */
    suspend fun collectCookieHeader(page: Page): String {
        val map = LinkedHashMap<String, String>()
        for (url in listOf("https://www.xiaohongshu.com/", "https://www.xhscdn.com/")) {
            try {
                for (c in page.cookies(url)) {
                    if (c.name.isNotBlank() && c.value.isNotBlank()) map[c.name] = c.value
                }
            } catch (_: Exception) {
            }
        }
        return map.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }
}
