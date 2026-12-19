package com.example.articledownloader.ui

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.articledownloader.BrowserActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: DownloadViewModel) {
    val context = LocalContext.current

    var showAddLinkDialog by remember { mutableStateOf(false) }
    var addLinkInput by remember { mutableStateOf("") }
    var showSourceDialog by remember { mutableStateOf(false) }

    val browserLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringExtra("url")?.let { vm.addLinkFromUrl(it) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("试卷下载") },
                actions = {
                    TextButton(onClick = { vm.openSettings() }) { Text("设置") }
                    TextButton(onClick = { addLinkInput = ""; showAddLinkDialog = true }) {
                        Text("+", style = MaterialTheme.typography.headlineSmall)
                    }
                },
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Button(onClick = { vm.startDownload() }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) { Text("下载") }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { showSourceDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("挑选试卷") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { vm.openHistory() }, modifier = Modifier.fillMaxWidth()) { Text("下载历史") }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .animateContentSize(),
        ) {
            vm.links.forEachIndexed { i, link ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val empty = link.url.isBlank()
                    Text(
                        text = if (empty) "（空）" else link.title.middleEllipsis(),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        color = if (empty) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { vm.removeLink(i) }) { Text("✕") }
                }
            }
        }
    }

    if (showAddLinkDialog) {
        AlertDialog(
            onDismissRequest = { showAddLinkDialog = false },
            title = { Text("添加链接") },
            text = {
                OutlinedTextField(
                    value = addLinkInput,
                    onValueChange = { addLinkInput = it },
                    placeholder = { Text("https://mp.weixin.qq.com/s/xxx") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAddLinkDialog = false; vm.addLinkFromUrl(addLinkInput) }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showAddLinkDialog = false }) { Text("取消") } },
        )
    }

    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            title = { Text("选择试卷源") },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    vm.examSources.forEach { src ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showSourceDialog = false
                                    browserLauncher.launch(
                                        Intent(context, BrowserActivity::class.java).putExtra("url", src.url)
                                    )
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = src.name.middleEllipsis(),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { showSourceDialog = false; vm.openAddSource() }) { Text("+ 添加自定义试卷源") }
                }
            },
            confirmButton = { TextButton(onClick = { showSourceDialog = false }) { Text("关闭") } },
        )
    }
}
