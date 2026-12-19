package com.example.articledownloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.articledownloader.ui.AddSourceScreen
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
        setContent {
            ArticleDownloaderTheme {
                when (vm.screen) {
                    is Screen.Home -> HomeScreen(vm)
                    is Screen.Downloading -> DownloadingScreen(vm)
                    is Screen.Gallery -> GalleryScreen(vm)
                    is Screen.History -> HistoryScreen(vm)
                    is Screen.AddSource -> AddSourceScreen(vm)
                    is Screen.Settings -> SettingsScreen(vm)
                }
            }
        }
    }
}
