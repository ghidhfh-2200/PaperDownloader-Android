package com.example.articaldownloader.scraper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object PdfBuilder {
    private const val DPI = 150f

    /** 把图片按顺序合成一个多页 PDF（对应 Pillow 的 resolution=150），通过 onProgress 回报进度。 */
    fun build(
        imagePaths: List<File>,
        outFile: File,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): Boolean {
        if (imagePaths.isEmpty()) return false
        val doc = PdfDocument()
        try {
            var pageIndex = 0
            imagePaths.forEachIndexed { i, path ->
                val bitmap = ImageUtils.decodeSampled(path.absolutePath)
                if (bitmap != null) {
                    val pageWidth = (bitmap.width * 72f / DPI).roundToInt().coerceAtLeast(1)
                    val pageHeight = (bitmap.height * 72f / DPI).roundToInt().coerceAtLeast(1)
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, ++pageIndex).create()
                    val page = doc.startPage(pageInfo)
                    val canvas: Canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    canvas.drawBitmap(
                        bitmap,
                        null,
                        RectF(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat()),
                        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
                    )
                    doc.finishPage(page)
                    bitmap.recycle()
                }
                onProgress(i + 1, imagePaths.size)
            }
            if (pageIndex == 0) return false
            FileOutputStream(outFile).use { doc.writeTo(it) }
            return true
        } catch (e: Exception) {
            return false
        } finally {
            doc.close()
        }
    }
}
