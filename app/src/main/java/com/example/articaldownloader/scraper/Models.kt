package com.example.articaldownloader.scraper

import java.io.File

enum class Platform(val label: String) { XHS("小红书"), WECHAT("公众号") }

/** 抓取到的笔记/文章图片信息。 */
data class ScrapedImages(
    val id: String,
    val title: String,
    val pageUrl: String,
    val imageUrls: List<String>,
    val userAgent: String,
    val cookieHeader: String,
)

data class ImageItem(
    val index: Int,
    val file: String,
    val url: String,
    val contentType: String,
    val bytes: Long,
)

/** 一篇下载完成的笔记：标题 + 临时目录 + 图片文件列表。 */
data class DownloadedNote(
    val title: String,
    val folder: File,
    val files: List<File>,
)

/** 地址栏里的一条链接：显示标题 + 原始 URL。 */
data class LinkItem(
    val title: String,
    val url: String,
)

/** 试卷源：名称 + 入口链接。 */
data class ExamSource(
    val name: String,
    val url: String,
)

data class DownloadOutcome(
    val ok: Boolean,
    val title: String,
    val count: Int,
    val folder: File? = null,
    val pdfUri: String? = null,
    val error: String? = null,
)

/** 抓取失败（登录页、网络等）。 */
class ScrapeException(message: String) : Exception(message)
