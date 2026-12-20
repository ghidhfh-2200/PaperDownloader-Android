package com.example.articledownloader.scraper

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.File
import kotlin.math.sqrt

/**
 * 颜色过滤：筛掉带有大范围彩色的图片（广告、图标等），保留灰白色的试卷图片。
 * 
 * 算法原理：
 * 1. 使用 HSV 色彩空间分析图片
 * 2. 采样策略：降采样到 100x100 以提高性能
 * 3. 计算每个像素的饱和度（Saturation）
 * 4. 统计高饱和度像素的比例
 * 5. 阈值判断：饱和度 > 0.25 且占比超过用户设定阈值则视为彩色图片
 */
object ImageColorFilter {
    
    // 饱和度阈值：大于此值视为"有颜色"（降低到 0.25 更宽松）
    private const val SATURATION_THRESHOLD = 0.25f
    
    // 默认彩色像素占比阈值：超过此比例视为"彩色图片"（降低到 10%）
    const val DEFAULT_COLOR_THRESHOLD = 0.10f
    
    // 采样尺寸（性能优化）
    private const val SAMPLE_SIZE = 100
    
    /**
     * 过滤图片列表，只保留灰白色的图片（试卷）
     * @param threshold 彩色像素占比阈值（0.0-1.0），默认 0.10
     */
    fun filter(files: List<File>, threshold: Float = DEFAULT_COLOR_THRESHOLD): List<File> {
        if (files.size <= 2) return files
        
        return files.filter { file ->
            val colorfulness = calculateColorfulness(file)
            // 保留颜色度低于阈值的图片（灰白色试卷）
            colorfulness < threshold
        }
    }
    
    /**
     * 计算图片的颜色度（彩色像素占比）
     * 返回值范围：0.0（完全灰白）到 1.0（完全彩色）
     */
    private fun calculateColorfulness(file: File): Float {
        val bitmap = decodeSampledBitmap(file) ?: return 0f
        
        try {
            val width = bitmap.width
            val height = bitmap.height
            val totalPixels = width * height
            var colorfulPixels = 0
            
            val hsv = FloatArray(3)
            
            // 遍历所有像素（已降采样）
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val pixel = bitmap.getPixel(x, y)
                    
                    // 转换到 HSV 色彩空间
                    Color.colorToHSV(pixel, hsv)
                    
                    // hsv[0] = Hue (色相, 0-360)
                    // hsv[1] = Saturation (饱和度, 0-1)
                    // hsv[2] = Value (明度, 0-1)
                    
                    val saturation = hsv[1]
                    val value = hsv[2]
                    
                    // 高饱和度且不是太暗的像素视为"彩色"
                    // 排除太暗的像素避免噪点干扰
                    if (saturation > SATURATION_THRESHOLD && value > 0.1f) {
                        colorfulPixels++
                    }
                }
            }
            
            return colorfulPixels.toFloat() / totalPixels
        } finally {
            bitmap.recycle()
        }
    }
    
    /**
     * 降采样解码图片，只解码到指定尺寸以提高性能
     */
    private fun decodeSampledBitmap(file: File): Bitmap? {
        return try {
            // 第一步：获取原始尺寸
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(file.absolutePath, options)
            
            // 计算采样率
            val (width, height) = options.outWidth to options.outHeight
            var sampleSize = 1
            
            while (width / sampleSize > SAMPLE_SIZE || height / sampleSize > SAMPLE_SIZE) {
                sampleSize *= 2
            }
            
            // 第二步：按采样率解码
            options.inJustDecodeBounds = false
            options.inSampleSize = sampleSize
            options.inPreferredConfig = Bitmap.Config.RGB_565 // 节省内存
            
            BitmapFactory.decodeFile(file.absolutePath, options)
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * 分析单张图片的颜色信息（调试用）
     */
    fun analyzeImage(file: File): ColorAnalysis? {
        val bitmap = decodeSampledBitmap(file) ?: return null
        
        try {
            val width = bitmap.width
            val height = bitmap.height
            val totalPixels = width * height
            var colorfulPixels = 0
            var totalSaturation = 0f
            var totalValue = 0f
            
            val hsv = FloatArray(3)
            
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val pixel = bitmap.getPixel(x, y)
                    Color.colorToHSV(pixel, hsv)
                    
                    totalSaturation += hsv[1]
                    totalValue += hsv[2]
                    
                    if (hsv[1] > SATURATION_THRESHOLD && hsv[2] > 0.1f) {
                        colorfulPixels++
                    }
                }
            }
            
            return ColorAnalysis(
                colorfulPixelRatio = colorfulPixels.toFloat() / totalPixels,
                averageSaturation = totalSaturation / totalPixels,
                averageValue = totalValue / totalPixels,
                isColorful = (colorfulPixels.toFloat() / totalPixels) > DEFAULT_COLOR_THRESHOLD
            )
        } finally {
            bitmap.recycle()
        }
    }
    
    data class ColorAnalysis(
        val colorfulPixelRatio: Float,      // 彩色像素占比
        val averageSaturation: Float,        // 平均饱和度
        val averageValue: Float,             // 平均明度
        val isColorful: Boolean              // 是否为彩色图片
    )
}
