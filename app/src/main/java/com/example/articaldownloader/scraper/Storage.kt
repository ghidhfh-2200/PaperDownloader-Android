package com.example.articaldownloader.scraper

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.OffsetDateTime

class Storage(private val root: File) {

    /** 读取输出目录里已有的文件夹，避免同名笔记互相覆盖。 */
    fun loadExistingFolders(): MutableMap<String, String> {
        val used = mutableMapOf<String, String>()
        if (!root.exists()) return used
        root.listFiles()?.filter { it.isDirectory }?.forEach { child ->
            var id = ""
            val manifest = File(child, "manifest.json")
            if (manifest.exists()) {
                try {
                    id = JSONObject(manifest.readText()).optString("id", "")
                } catch (_: Exception) {
                }
            }
            used[child.name.lowercase()] = id
        }
        return used
    }

    /** 按标题分配文件夹；重名时追加序号。 */
    fun resolveNoteFolder(title: String, id: String, used: MutableMap<String, String>): File {
        val base = UrlUtil.safeName(title, id)
        var candidate = base
        var index = 2
        while (true) {
            val key = candidate.lowercase()
            val owner = used[key]
            if (owner == null || owner == id) {
                used[key] = id
                return File(root, candidate)
            }
            candidate = "$base ($index)"
            index++
        }
    }

    fun writeManifest(
        folder: File,
        id: String,
        pageUrl: String,
        title: String,
        count: Int,
        pdf: String?,
        images: List<ImageItem>,
    ) {
        val arr = JSONArray()
        for (item in images) {
            arr.put(JSONObject().apply {
                put("index", item.index)
                put("file", item.file)
                put("url", item.url)
                put("content_type", item.contentType)
                put("bytes", item.bytes)
            })
        }
        val manifest = JSONObject().apply {
            put("id", id)
            put("page_url", pageUrl)
            put("title", title)
            put("downloaded_at", OffsetDateTime.now().toString())
            put("count", count)
            put("pdf", pdf ?: JSONObject.NULL)
            put("images", arr)
        }
        File(folder, "manifest.json").writeText(manifest.toString(2))
    }
}
