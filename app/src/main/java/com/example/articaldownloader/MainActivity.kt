package com.example.articaldownloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.articaldownloader.ui.AddSourceScreen
import com.example.articaldownloader.ui.DownloadingScreen
import com.example.articaldownloader.ui.DownloadViewModel
import com.example.articaldownloader.ui.GalleryScreen
import com.example.articaldownloader.ui.HistoryScreen
import com.example.articaldownloader.ui.HomeScreen
import com.example.articaldownloader.ui.Screen
import com.example.articaldownloader.ui.SettingsScreen
import com.example.articaldownloader.ui.theme.ArticalDownloaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val vm = ViewModelProvider(this)[DownloadViewModel::class.java]
        setContent {
            ArticalDownloaderTheme {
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
