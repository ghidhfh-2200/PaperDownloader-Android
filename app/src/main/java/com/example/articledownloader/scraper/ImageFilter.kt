package com.example.articledownloader.scraper

import java.io.File

/**
 * 图片智能过滤器：组合尺寸过滤和颜色过滤
 */
object ImageFilter {
    
    /**
     * 应用过滤规则
     * @param files 原始图片列表
     * @param filterBySize 是否启用尺寸过滤
     * @param filterByColor 是否启用颜色过滤
     * @param colorThreshold 颜色过滤阈值（0.0-1.0）
     * @return 过滤后的图片列表
     */
    fun filter(
        files: List<File>,
        filterBySize: Boolean = true,
        filterByColor: Boolean = true,
        colorThreshold: Float = ImageColorFilter.DEFAULT_COLOR_THRESHOLD
    ): List<File> {
        if (files.isEmpty()) return files
        
        var result = files
        
        // 第一步：尺寸过滤（排除异常尺寸的图片：头像、广告等）
        if (filterBySize && result.size > 2) {
            result = ImageSizeFilter.filter(result)
        }
        
        // 第二步：颜色过滤（排除彩色图片：广告、图标等）
        if (filterByColor && result.size > 2) {
            result = ImageColorFilter.filter(result, colorThreshold)
        }
        
        return result
    }
}
