package com.example.articledownloader.scraper

import android.text.Html
import okhttp3.Request

/** 轻量抓取公众号文章标题（纯 HTTP，无需 WebView）。 */
object TitleFetcher {

    fun fetchTitle(url: String): String? {
        return try {
            val client = ImageDownloader.defaultClient()
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", BrowserHost.DEFAULT_UA)
                .build()
            val html = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
            if (html.isNullOrBlank()) return null
            extractTitle(html)
        } catch (e: Exception) {
            null
        }
    }

    private fun extractTitle(html: String): String? {
        // 优先 #activity-name
        val h1 = Regex("""<h1[^>]*id=["']activity-name["'][^>]*>(.*?)</h1>""", setOf(RegexOption.DOT_MATCHES_ALL))
            .find(html)
        if (h1 != null) {
            val text = Html.fromHtml(h1.groupValues[1], Html.FROM_HTML_MODE_LEGACY).toString().trim()
            if (text.isNotEmpty()) return text
        }
        // 退回 <title>
        val t = Regex("""<title>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL)).find(html)
        val text = t?.groupValues?.get(1)?.trim()
        return text?.takeIf { it.isNotEmpty() }
    }
}
