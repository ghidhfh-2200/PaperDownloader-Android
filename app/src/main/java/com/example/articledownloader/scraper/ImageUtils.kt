package com.example.articledownloader.scraper

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache

object ImageUtils {

    val IMAGE_EXTS: Set<String> = setOf("webp", "jpg", "jpeg", "png", "gif", "avif", "bmp")

    private val RIFF = byteArrayOf('R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte())
    private val WEBP = byteArrayOf('W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte())
    private val PNG = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte())
    private val JPEG = byteArrayOf(0xFF.toByte(), 0xD8.toByte())
    private val GIF87 = byteArrayOf('G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), '8'.code.toByte(), '7'.code.toByte(), 'a'.code.toByte())
    private val GIF89 = byteArrayOf('G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), '8'.code.toByte(), '9'.code.toByte(), 'a'.code.toByte())
    private val AVIF = byteArrayOf('f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(), 'a'.code.toByte(), 'v'.code.toByte(), 'i'.code.toByte(), 'f'.code.toByte())
    private val AVIS = byteArrayOf('f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(), 'a'.code.toByte(), 'v'.code.toByte(), 'i'.code.toByte(), 's'.code.toByte())

    /** 粗略判断返回内容是不是图片，避免把 HTML 错误页存成 .jpg。 */
    fun looksLikeImage(data: ByteArray): Boolean {
        if (data.size < 12) return false
        return (data.hasPrefix(RIFF) && data.rangeEquals(8, WEBP)) ||
            data.hasPrefix(PNG) || data.hasPrefix(JPEG) ||
            data.hasPrefix(GIF87) || data.hasPrefix(GIF89) ||
            data.rangeEquals(4, AVIF) || data.rangeEquals(4, AVIS)
    }

    fun guessExtension(data: ByteArray, contentType: String?): String {
        val ctype = (contentType ?: "").lowercase()
        if ((data.hasPrefix(RIFF) && data.rangeEquals(8, WEBP)) || "webp" in ctype) return "webp"
        if (data.hasPrefix(PNG) || "png" in ctype) return "png"
        if (data.hasPrefix(GIF87) || data.hasPrefix(GIF89) || "gif" in ctype) return "gif"
        if (data.rangeEquals(4, AVIF) || data.rangeEquals(4, AVIS) || "avif" in ctype) return "avif"
        return "jpg"
    }

    /** 按最大边长降采样解码，避免大图 OOM。 */
    fun decodeSampled(path: String, maxDim: Int = 2560): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (e: Exception) {
            null
        }
    }

    /** 缩略图内存缓存，避免列表滚动时反复解码造成卡顿。 */
    private val thumbCache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    /** 带内存缓存的缩略图解码（列表预览用）。 */
    fun decodeThumbnail(path: String, maxDim: Int = 160): Bitmap? {
        thumbCache.get(path)?.let { return it }
        val bmp = decodeSampled(path, maxDim) ?: return null
        thumbCache.put(path, bmp)
        return bmp
    }

    private fun ByteArray.hasPrefix(prefix: ByteArray): Boolean {
        if (this.size < prefix.size) return false
        for (i in prefix.indices) if (this[i] != prefix[i]) return false
        return true
    }

    private fun ByteArray.rangeEquals(offset: Int, other: ByteArray): Boolean {
        if (this.size < offset + other.size) return false
        for (i in other.indices) if (this[offset + i] != other[i]) return false
        return true
    }
}
