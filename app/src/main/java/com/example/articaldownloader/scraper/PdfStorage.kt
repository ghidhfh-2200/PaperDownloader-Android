package com.example.articaldownloader.scraper

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

data class PdfItem(
    val title: String,
    val uri: String,
    val timestamp: Long,
    val sizeBytes: Long,
)

object PdfStorage {

    /** 把 PDF 保存到公共 Download/<folderName>/，返回内容 URI；失败返回 null。 */
    fun save(context: Context, pdfFile: File, displayName: String, folderName: String): String? {
        return if (Build.VERSION.SDK_INT >= 29) {
            saveViaMediaStore(context, pdfFile, displayName, folderName)
        } else {
            saveLegacy(context, pdfFile, displayName, folderName)
        }
    }

    fun queryHistory(context: Context, folderName: String): List<PdfItem> {
        return if (Build.VERSION.SDK_INT >= 29) {
            queryMediaStore(context, folderName)
        } else {
            queryLegacy(context, folderName)
        }
    }

    fun delete(context: Context, uriString: String): Boolean {
        val uri = Uri.parse(uriString)
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                context.contentResolver.delete(uri, null, null) > 0
            } else {
                val file = File(uri.path ?: return false)
                file.delete()
            }
        } catch (e: Exception) {
            false
        }
    }

    fun rename(context: Context, uriString: String, newTitle: String): Boolean {
        val uri = Uri.parse(uriString)
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, "$newTitle.pdf")
                }
                context.contentResolver.update(uri, values, null, null) > 0
            } else {
                val file = File(uri.path ?: return false)
                val newFile = File(file.parentFile, "$newTitle.pdf")
                file.renameTo(newFile)
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun saveViaMediaStore(context: Context, pdfFile: File, displayName: String, folderName: String): String? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, displayName)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + folderName)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { out -> pdfFile.inputStream().use { it.copyTo(out) } }
            uri.toString()
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            null
        }
    }

    private fun saveLegacy(context: Context, pdfFile: File, displayName: String, folderName: String): String? {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), folderName)
        if (!dir.exists() && !dir.mkdirs()) return null
        val target = File(dir, displayName)
        return try {
            pdfFile.copyTo(target, overwrite = true)
            Uri.fromFile(target).toString()
        } catch (e: Exception) {
            null
        }
    }

    private fun queryMediaStore(context: Context, folderName: String): List<PdfItem> {
        val resolver = context.contentResolver
        val projection = arrayOf(
            MediaStore.Downloads._ID,
            MediaStore.Downloads.DISPLAY_NAME,
            MediaStore.Downloads.SIZE,
            MediaStore.Downloads.DATE_ADDED,
        )
        val selection = "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("%$folderName%")
        val items = mutableListOf<PdfItem>()
        resolver.query(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            args,
            "${MediaStore.Downloads.DATE_ADDED} DESC",
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Downloads._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.Downloads.DATE_ADDED)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val name = c.getString(nameCol) ?: continue
                val size = c.getLong(sizeCol)
                val date = c.getLong(dateCol)
                val uri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id).toString()
                items.add(PdfItem(name.removeSuffix(".pdf"), uri, date, size))
            }
        }
        return items
    }

    private fun queryLegacy(context: Context, folderName: String): List<PdfItem> {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), folderName)
        return dir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() == "pdf" }
            ?.map { PdfItem(it.nameWithoutExtension, Uri.fromFile(it).toString(), it.lastModified(), it.length()) }
            ?.sortedByDescending { it.timestamp }
            ?: emptyList()
    }
}
