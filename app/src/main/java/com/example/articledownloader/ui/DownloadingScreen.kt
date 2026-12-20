package com.example.articledownloader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadingScreen(vm: DownloadViewModel) {
    var showLog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    val status by vm.status.collectAsState()

    // 下载中拦截系统返回键
    BackHandler(enabled = vm.busy) { showExitDialog = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("下载中") },
                navigationIcon = {
                    TextButton(onClick = {
                        if (vm.busy) showExitDialog = true else vm.backHome()
                    }) { Text("返回") }
                },
                actions = { TextButton(onClick = { showLog = !showLog }) { Text("日志") } },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (showLog) {
                if (vm.busy) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(Modifier.size(16.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("下载中", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = status.ifBlank { "准备中……" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val logText by vm.log.collectAsState()
                val scrollState = rememberScrollState()
                LaunchedEffect(logText) { scrollState.scrollTo(scrollState.maxValue) }
                Text(
                    text = logText.ifBlank { "（暂无日志）" },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (vm.busy) CircularProgressIndicator()
                        Spacer(Modifier.size(12.dp))
                        Text(status.ifBlank { "下载中……" }, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("确认退出") },
            text = { Text("退出后，所有下载结果将丢失，确定退出吗？") },
            confirmButton = {
                TextButton(onClick = { showExitDialog = false; vm.cancelDownloadAndExit() }) { Text("退出") }
            },
            dismissButton = { TextButton(onClick = { showExitDialog = false }) { Text("取消") } },
        )
    }
}
