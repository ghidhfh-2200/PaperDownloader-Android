package com.example.articledownloader

import android.app.Application
import android.webkit.WebView

class ArticleDownloaderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // 全局启用 WebView 缓存
        // 这个设置会被 WebView 和 WebDroid 共享
        try {
            WebView.setWebContentsDebuggingEnabled(false)
            
            // 设置缓存目录（可选，默认已经有了）
            // WebView 会自动使用 Context.getCacheDir() 下的 webviewCacheChromium 目录
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
