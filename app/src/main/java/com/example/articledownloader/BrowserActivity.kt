package com.example.articledownloader

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.articledownloader.scraper.BrowserHost
import com.example.articledownloader.scraper.TitleFetcher
import com.example.articledownloader.ui.theme.ArticleDownloaderTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PendingLink(val url: String, val title: String)

/**
 * 内嵌浏览器：加载网页后注入一个「添加链接」悬浮按钮，
 * 点击时添加当前页面到待选列表。右上角显示已添加链接数量，
 * 点击可查看详情。用户可以连续添加多个链接，最后一起返回。
 */
class BrowserActivity : ComponentActivity() {

    private val schemePrefix = "articledownloader://"
    private var webView: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialUrl = intent.getStringExtra("url") ?: "https://mp.weixin.qq.com/"

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView?.canGoBack() == true) {
                    webView?.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        setContent {
            ArticleDownloaderTheme {
                BrowserScreen(
                    initialUrl = initialUrl,
                    onWebViewCreated = { webView = it },
                    onClose = { links ->
                        if (links.isNotEmpty()) {
                            val urls = links.joinToString("\n") { it.url }
                            setResult(Activity.RESULT_OK, Intent().putExtra("urls", urls))
                        }
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val schemePrefix = "articledownloader://"
        
        const val INJECT_SCRIPT = """
            (function(){
              if (window.__ad_injected) return;
              window.__ad_injected = true;
              function addBtn(){
                if (document.getElementById('__ad_download_btn')) return;
                var btn = document.createElement('div');
                btn.id = '__ad_download_btn';
                btn.textContent = '添加链接';
                btn.style.cssText = 'position:fixed;bottom:24px;right:16px;z-index:2147483647;background:#07c160;color:#fff;padding:12px 18px;border-radius:24px;font-size:15px;line-height:1;box-shadow:0 2px 10px rgba(0,0,0,.3);';
                btn.addEventListener('click', function(){
                  location.href = 'articledownloader://add?url=' + encodeURIComponent(location.href) + '&title=' + encodeURIComponent(document.title);
                });
                document.body.appendChild(btn);
              }
              if (document.body) addBtn();
              else document.addEventListener('DOMContentLoaded', addBtn);
            })();
        """
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowserScreen(
    initialUrl: String,
    onWebViewCreated: (WebView) -> Unit,
    onClose: (List<PendingLink>) -> Unit,
) {
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var title by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    
    val pendingLinks = remember { mutableStateListOf<PendingLink>() }
    var showLinkList by remember { mutableStateOf(false) }
    var pendingAddUrl by remember { mutableStateOf<Pair<String, String>?>(null) }
    
    val scope = rememberCoroutineScope()

    // 处理待添加的链接（抓取标题）
    LaunchedEffect(pendingAddUrl) {
        val pair = pendingAddUrl ?: return@LaunchedEffect
        val (url, pageTitle) = pair
        
        // 检查是否已存在
        if (pendingLinks.any { it.url == url }) {
            pendingAddUrl = null
            return@LaunchedEffect
        }
        
        // 尝试抓取更好的标题
        val fetchedTitle = withContext(Dispatchers.IO) {
            TitleFetcher.fetchTitle(url) ?: pageTitle.ifBlank { url }
        }
        
        pendingLinks.add(PendingLink(url, fetchedTitle))
        pendingAddUrl = null
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = title.ifBlank { "浏览器" },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { onClose(pendingLinks.toList()) }) {
                            Icon(
                                imageVector = if (pendingLinks.isEmpty()) Icons.Default.Close else Icons.Default.Check,
                                contentDescription = if (pendingLinks.isEmpty()) "关闭" else "完成"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { webViewInstance?.goBack() },
                            enabled = canGoBack
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "后退"
                            )
                        }
                        IconButton(
                            onClick = { webViewInstance?.goForward() },
                            enabled = canGoForward
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "前进"
                            )
                        }
                        IconButton(onClick = { webViewInstance?.reload() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "刷新"
                            )
                        }
                        
                        // 链接列表按钮（方框样式）
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(40.dp)
                                .clickable { showLinkList = true },
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Canvas(
                                modifier = Modifier.size(32.dp)
                            ) {
                                drawRoundRect(
                                    color = if (pendingLinks.isEmpty()) 
                                        androidx.compose.ui.graphics.Color.Gray.copy(alpha = 0.3f)
                                    else 
                                        androidx.compose.ui.graphics.Color(0xFF07C160),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                                )
                            }
                            Text(
                                text = pendingLinks.size.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (pendingLinks.isEmpty()) 
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                else 
                                    MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
                if (progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.userAgentString = BrowserHost.DEFAULT_UA
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        
                        // 启用缓存（使用新的 API）
                        settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url?.toString() ?: return false
                                if (url.startsWith(BrowserActivity.schemePrefix)) {
                                    val uri = Uri.parse(url)
                                    val targetUrl = uri.getQueryParameter("url")
                                    val pageTitle = uri.getQueryParameter("title")
                                    if (!targetUrl.isNullOrBlank()) {
                                        pendingAddUrl = targetUrl to (pageTitle ?: "")
                                    }
                                    return true
                                }
                                return false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                view?.evaluateJavascript(BrowserActivity.INJECT_SCRIPT, null)
                                currentUrl = url ?: ""
                                canGoBack = view?.canGoBack() ?: false
                                canGoForward = view?.canGoForward() ?: false
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }

                            override fun onReceivedTitle(view: WebView?, receivedTitle: String?) {
                                title = receivedTitle ?: ""
                            }
                        }

                        loadUrl(initialUrl)
                        webViewInstance = this
                        onWebViewCreated(this)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
    
    // 底部抽屉显示已添加的链接列表
    if (showLinkList) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showLinkList = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "已添加的链接 (${pendingLinks.size})",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (pendingLinks.isNotEmpty()) {
                        TextButton(onClick = { onClose(pendingLinks.toList()) }) {
                            Text("完成")
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                if (pendingLinks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "还没有添加链接\n点击页面上的「添加链接」按钮添加",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(pendingLinks, key = { it.url }) { link ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = link.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = link.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { pendingLinks.remove(link) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "删除",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                if (pendingLinks.isNotEmpty()) {
                    Button(
                        onClick = { onClose(pendingLinks.toList()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("完成并返回 (${pendingLinks.size})")
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
