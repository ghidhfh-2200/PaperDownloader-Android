package com.example.articaldownloader

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import com.example.articaldownloader.scraper.BrowserHost

/**
 * 用可见 WebView 打开小红书扫码登录页。
 *
 * CookieManager 是进程全局的，本页面登录产生的 cookie 会被 WebDroid 的无头
 * WebView 直接共享，无需额外同步。
 */
class LoginActivity : ComponentActivity() {

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.userAgentString = BrowserHost.DEFAULT_UA
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.webViewClient = WebViewClient()
        setContentView(webView)
        webView.loadUrl("https://www.xiaohongshu.com/")
    }
}
