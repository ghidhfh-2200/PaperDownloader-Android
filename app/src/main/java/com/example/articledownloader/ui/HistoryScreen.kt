package com.example.articledownloader.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(vm: DownloadViewModel) {
    val context = LocalContext.current
    val history by vm.history.collectAsState()
    var batchMode by remember { mutableStateOf(false) }
    var selectedItems by remember { mutableStateOf(setOf<String>()) }
    var renameItem by remember { mutableStateOf<com.example.articledownloader.scraper.PdfItem?>(null) }
    var deleteItem by remember { mutableStateOf<com.example.articledownloader.scraper.PdfItem?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (batchMode && selectedItems.isNotEmpty()) {
                        Text("已选择 ${selectedItems.size}")
                    } else {
                        Text("下载历史")
                    }
                },
                navigationIcon = {
                    TextButton(onClick = {
                        if (batchMode) {
                            batchMode = false
                            selectedItems = emptySet()
                        } else {
                            vm.backHome()
                        }
                    }) {
                        Text(if (batchMode) "取消" else "返回")
                    }
                },
                actions = {
                    if (!batchMode) {
                        TextButton(onClick = { batchMode = true }) {
                            Text("批量操作")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (batchMode && selectedItems.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        selectedItems.forEach { uri ->
                            history.find { it.uri == uri }?.let { vm.deletePdf(it) }
                        }
                        selectedItems = emptySet()
                        batchMode = false
                    }
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "批量删除")
                }
            }
        }
    ) { padding ->
        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无下载历史", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp)
            ) {
                items(history, key = { it.uri }) { item ->
                    val isSelected = selectedItems.contains(item.uri)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                    ) {
                        PdfRow(
                            item = item,
                            batchMode = batchMode,
                            isSelected = isSelected,
                            onToggleSelect = {
                                selectedItems = if (isSelected) {
                                    selectedItems - item.uri
                                } else {
                                    selectedItems + item.uri
                                }
                            },
                            onOpen = {
                                if (batchMode) {
                                    selectedItems = if (isSelected) {
                                        selectedItems - item.uri
                                    } else {
                                        selectedItems + item.uri
                                    }
                                } else {
                                    val intent = Intent(Intent.ACTION_VIEW)
                                        .setDataAndType(android.net.Uri.parse(item.uri), "application/pdf")
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    runCatching { context.startActivity(intent) }
                                }
                            },
                            onPrint = { com.example.articledownloader.PdfPrinter.printFromUri(context, item.uri) },
                            onRename = { renameItem = item },
                            onDelete = { deleteItem = item },
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.padding(80.dp))
                }
            }
        }
    }

    // 重命名对话框
    renameItem?.let { item ->
        var newName by remember(item.uri) { mutableStateOf(item.title) }
        AlertDialog(
            onDismissRequest = { renameItem = null },
            title = { Text("重命名") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("新名称") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    renameItem = null
                    val name = newName.trim()
                    if (name.isNotBlank()) vm.renamePdf(item, name)
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { renameItem = null }) { Text("取消") } },
        )
    }

    // 删除确认对话框
    deleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteItem = null },
            title = { Text("删除") },
            text = { Text("确定删除「${item.title}.pdf」吗？") },
            confirmButton = {
                TextButton(onClick = {
                    deleteItem = null
                    vm.deletePdf(item)
                }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { deleteItem = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun PdfRow(
    item: com.example.articledownloader.scraper.PdfItem,
    batchMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onOpen: () -> Unit,
    onPrint: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 批量模式下显示复选框
        if (batchMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() }
            )
            Spacer(Modifier.width(8.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(item.title.middleEllipsis(), style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            Text(
                text = "${formatDate(item.timestamp)} · ${formatSize(item.sizeBytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // 非批量模式下显示操作按钮
        if (!batchMode) {
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onPrint) { Text("打印") }
            Box {
                TextButton(onClick = { menuExpanded = true }) { Text("⋮") }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("重命名") },
                        onClick = { menuExpanded = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text("删除") },
                        onClick = { menuExpanded = false; onDelete() },
                    )
                }
            }
        }
    }
}

private fun formatDate(seconds: Long): String =
    runCatching { java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(seconds * 1000)) }
        .getOrDefault("")

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1048576.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
