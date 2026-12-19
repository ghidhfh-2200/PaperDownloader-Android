package com.example.articaldownloader.scraper

import android.graphics.BitmapFactory
import java.io.File

/**
 * 图片尺寸过滤：按「少数服从多数」原则，筛掉与总体尺寸偏差大的图片
 * （通常是公众号头像、广告快照等）。
 */
object ImageSizeFilter {

    fun filter(files: List<File>): List<File> {
        if (files.size <= 2) return files
        val withArea = files.mapNotNull { f ->
            val b = decodeBounds(f) ?: return@mapNotNull null
            f to (b.first.toLong() * b.second)
        }
        if (withArea.size <= 2) return files

        val sorted = withArea.sortedBy { it.second }
        val median = sorted[sorted.size / 2].second
        // 保留面积在中位数 [1/2, 2] 倍范围内的图片（主体内容图），其余视为异常尺寸
        return withArea
            .filter { (_, area) -> area in median / 2..median * 2 }
            .map { it.first }
    }

    private fun decodeBounds(file: File): Pair<Int, Int>? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else null
        } catch (e: Exception) {
            null
        }
    }
}
