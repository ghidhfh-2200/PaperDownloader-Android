package com.example.articledownloader

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import com.example.articledownloader.scraper.BrowserHost

/**
 * 内嵌浏览器：加载网页后注入一个「复制链接并跳转」悬浮按钮，
 * 点击时通过浏览器原生的 scheme 能力（articledownloader://）回跳到 App，
 * 把当前 URL 复制到剪贴板并作为结果返回，由主界面自动填入链接框。
 */
class BrowserActivity : ComponentActivity() {

    private val schemePrefix = "articledownloader://"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val url = intent.getStringExtra("url") ?: "https://mp.weixin.qq.com/"

        val webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.userAgentString = BrowserHost.DEFAULT_UA
        webView.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val u = request?.url?.toString() ?: return false
                if (u.startsWith(schemePrefix)) {
                    val target = Uri.parse(u).getQueryParameter("url")
                    if (!target.isNullOrBlank()) {
                        copyToClipboard(target)
                        setResult(Activity.RESULT_OK, Intent().putExtra("url", target))
                    }
                    finish()
                    return true
                }
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                view?.evaluateJavascript(INJECT_SCRIPT, null)
            }
        }

        setContentView(webView)
        webView.loadUrl(url)
    }

    private fun copyToClipboard(text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("url", text))
    }

    companion object {
        private const val INJECT_SCRIPT = """
            (function(){
              if (window.__ad_injected) return;
              window.__ad_injected = true;
              function addBtn(){
                if (document.getElementById('__ad_download_btn')) return;
                var btn = document.createElement('div');
                btn.id = '__ad_download_btn';
                btn.textContent = '复制链接并跳转';
                btn.style.cssText = 'position:fixed;bottom:24px;right:16px;z-index:2147483647;background:#07c160;color:#fff;padding:12px 18px;border-radius:24px;font-size:15px;line-height:1;box-shadow:0 2px 10px rgba(0,0,0,.3);';
                btn.addEventListener('click', function(){
                  location.href = 'articledownloader://download?url=' + encodeURIComponent(location.href);
                });
                document.body.appendChild(btn);
              }
              if (document.body) addBtn();
              else document.addEventListener('DOMContentLoaded', addBtn);
            })();
        """
    }
}
