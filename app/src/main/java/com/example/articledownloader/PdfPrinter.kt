package com.example.articledownloader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

object PdfPrinter {

    fun print(context: Context, file: File) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        printManager.print(
            file.nameWithoutExtension,
            PdfPrintAdapter(context.applicationContext, file),
            PrintAttributes.Builder().build(),
        )
    }

    /** 从内容 URI（如 MediaStore 里的 PDF）复制到临时文件后打印。 */
    fun printFromUri(context: Context, uriString: String) {
        val uri = Uri.parse(uriString)
        val temp = File(context.cacheDir, "print_${System.currentTimeMillis()}.pdf")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { input.copyTo(it) }
            }
            print(context, temp)
        } catch (e: Exception) {
            Toast.makeText(context, "打印失败", Toast.LENGTH_SHORT).show()
        }
    }
}

private class PdfPrintAdapter(
    private val context: Context,
    private val file: File,
) : PrintDocumentAdapter() {

    private var printAttributes: PrintAttributes? = null
    private val scale = 2

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        printAttributes = newAttributes
        val count = pageCount()
        if (count <= 0) {
            callback.onLayoutFailed("无法读取 PDF")
            return
        }
        val info = PrintDocumentInfo.Builder(file.name)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(count)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
    ) {
        try {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val printed = PrintedPdfDocument(context, printAttributes ?: PrintAttributes.Builder().build())
            try {
                for (i in 0 until renderer.pageCount) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }
                    val srcPage = renderer.openPage(i)
                    val bitmap = Bitmap.createBitmap(
                        srcPage.width * scale,
                        srcPage.height * scale,
                        Bitmap.Config.ARGB_8888,
                    )
                    srcPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    srcPage.close()

                    val page = printed.startPage(i)
                    page.canvas.drawBitmap(
                        bitmap,
                        null,
                        RectF(0f, 0f, page.canvas.width.toFloat(), page.canvas.height.toFloat()),
                        Paint(Paint.FILTER_BITMAP_FLAG),
                    )
                    printed.finishPage(page)
                    bitmap.recycle()
                }
                printed.writeTo(FileOutputStream(destination.fileDescriptor))
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } finally {
                printed.close()
                renderer.close()
                pfd.close()
            }
        } catch (e: Exception) {
            callback.onWriteFailed(e.message ?: "打印失败")
        }
    }

    private fun pageCount(): Int {
        return try {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val count = renderer.pageCount
            renderer.close()
            pfd.close()
            count
        } catch (e: Exception) {
            0
        }
    }
}
