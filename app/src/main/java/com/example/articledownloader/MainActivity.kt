package com.example.articledownloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.articledownloader.ui.DownloadingScreen
import com.example.articledownloader.ui.DownloadViewModel
import com.example.articledownloader.ui.GalleryScreen
import com.example.articledownloader.ui.HistoryScreen
import com.example.articledownloader.ui.HomeScreen
import com.example.articledownloader.ui.Screen
import com.example.articledownloader.ui.SettingsScreen
import com.example.articledownloader.ui.theme.ArticleDownloaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val vm = ViewModelProvider(this)[DownloadViewModel::class.java]
        
        // 处理返回键：非主页时返回主页，主页时退出应用
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (vm.screen) {
                    is Screen.Home -> {
                        // 主页时退出应用
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                    else -> {
                        // 其他页面返回主页
                        vm.backHome()
                    }
                }
            }
        })
        
        setContent {
            ArticleDownloaderTheme(appTheme = vm.appTheme) {
                when (vm.screen) {
                    is Screen.Home -> HomeScreen(vm)
                    is Screen.Downloading -> DownloadingScreen(vm)
                    is Screen.Gallery -> GalleryScreen(vm)
                    is Screen.History -> HistoryScreen(vm)
                    is Screen.Settings -> SettingsScreen(vm)
                }
            }
        }
    }
}
