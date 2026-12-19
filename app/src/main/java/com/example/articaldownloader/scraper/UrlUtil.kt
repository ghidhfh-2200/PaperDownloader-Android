package com.example.articaldownloader.scraper

import android.net.Uri

object UrlUtil {
    private val NOTE_ID_RE = Regex("/(?:explore|discovery|item)/([0-9a-fA-F]{24})")
    private val INVALID_FILENAME_RE = Regex("[\\\\/:*?\"<>|\\x00-\\x1f]")
    private val URL_RE = Regex("https?://[^\\s<>\"']+")

    fun hostOf(url: String): String = runCatching { Uri.parse(url).host ?: "" }.getOrDefault("")

    fun pathOf(url: String): String = runCatching { Uri.parse(url).path ?: "" }.getOrDefault("")

    fun lastPathSegment(url: String): String =
        runCatching { Uri.parse(url).lastPathSegment ?: "" }.getOrDefault("")

    fun extractNoteId(url: String): String {
        NOTE_ID_RE.find(url)?.let { return it.groupValues[1] }
        return lastPathSegment(url).ifBlank { "note" }
    }

    fun articleSlug(url: String): String {
        val uri = Uri.parse(url)
        uri.getQueryParameter("sn")?.let { return it }
        val parts = (uri.path ?: "").split("/").filter { it.isNotBlank() }
        if (parts.isNotEmpty()) return parts.last()
        return url.replace("https://", "").replace("http://", "").replace("/", "_")
    }

    fun safeName(text: String?, fallback: String): String {
        var name = INVALID_FILENAME_RE.replace(text ?: "", "_")
        name = Regex("\\s+").replace(name, " ").trim().trim('.')
        if (name.length > 80) name = name.substring(0, 80).trimEnd()
        if (name.isNotEmpty()) return name
        val fb = INVALID_FILENAME_RE.replace(fallback.ifBlank { "note" }, "_").trim()
        return fb.ifBlank { "note" }
    }

    fun normalizeUrl(value: String?): String? {
        if (value.isNullOrBlank()) return null
        var url = value.trim().replace("&amp;", "&")
        if (url.startsWith("//")) url = "https:$url"
        val host = hostOf(url).lowercase()
        if (url.startsWith("http://") && (host.endsWith("xhscdn.com") || host.endsWith("xiaohongshu.com"))) {
            url = "https://" + url.removePrefix("http://")
        }
        if (!url.startsWith("https://") && !url.startsWith("http://")) return null
        val path = pathOf(url)
        if (path.isBlank() || path == "/") return null
        return url
    }

    fun isNoteImage(url: String): Boolean {
        val host = hostOf(url).lowercase()
        if (host.isEmpty()) return false
        if (listOf("avatar", "emoji", "fe-static", "sns-emoji").any { it in host }) return false
        return "sns-webpic" in host || "sns-img" in host || host == "ci.xiaohongshu.com"
    }

    fun dedupeKey(url: String): String {
        val host = hostOf(url).lowercase()
        val name = lastPathSegment(url).substringBefore("!")
        if ("xhscdn.com" in host && name.isNotEmpty()) return name
        return pathOf(url).substringBefore("!").ifEmpty { url }
    }

    fun imageQuality(url: String): Int {
        val name = lastPathSegment(url)
        if ('!' !in name) return 3
        if ("!nd_dft" in name) return 2
        if ("!nd_prv" in name) return 0
        return 1
    }

    fun selectBestUrls(raw: List<String>, includeAll: Boolean = false): List<String> {
        val best = LinkedHashMap<String, Pair<Int, String>>()
        for (value in raw) {
            val url = normalizeUrl(value) ?: continue
            if (!includeAll && !isNoteImage(url)) continue
            val key = dedupeKey(url)
            val score = imageQuality(url)
            val existing = best[key]
            if (existing == null) best[key] = score to url
            else if (score > existing.first) best[key] = score to url
        }
        return best.values.map { it.second }
    }

    fun parseUrls(text: String): List<String> {
        val out = mutableListOf<String>()
        for (line in text.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            URL_RE.find(trimmed)?.let { m ->
                out.add(m.value.trimEnd(')', ',', ';'))
            }
        }
        return out
    }

    fun absolute(baseUrl: String, link: String): String? = runCatching {
        java.net.URL(java.net.URL(baseUrl), link).toString()
    }.getOrNull()
}
