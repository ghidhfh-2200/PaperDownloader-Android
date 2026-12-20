package com.example.articledownloader.ui

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.articledownloader.BrowserActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: DownloadViewModel) {
    val context = LocalContext.current

    var showAddLinkDialog by remember { mutableStateOf(false) }
    var addLinkInput by remember { mutableStateOf("") }
    var showSourceDialog by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    val browserLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringExtra("urls")?.let { urls ->
                urls.lines().forEach { url ->
                    val trimmed = url.trim()
                    if (trimmed.isNotEmpty()) {
                        vm.addLinkFromUrl(trimmed)
                    }
                }
            }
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
                OutlinedButton(onClick = { vm.refreshHistory(); showHistorySheet = true }, modifier = Modifier.fillMaxWidth()) { Text("下载历史") }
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
        SourceSelectionBottomSheet(
            vm = vm,
            onSourceSelected = { source ->
                showSourceDialog = false
                browserLauncher.launch(
                    Intent(context, BrowserActivity::class.java).putExtra("url", source.url)
                )
            },
            onManageClick = {
                showSourceDialog = false
                vm.openSettings()
            },
            onDismiss = { showSourceDialog = false }
        )
    }
    
    // 下载历史抽屉
    if (showHistorySheet) {
        HistoryBottomSheet(
            vm = vm,
            onDismiss = { showHistorySheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceSelectionBottomSheet(
    vm: DownloadViewModel,
    onSourceSelected: (com.example.articledownloader.scraper.ExamSource) -> Unit,
    onManageClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                    text = "选择试卷源",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onManageClick) {
                    Text("管理")
                }
            }
            
            Spacer(Modifier.height(8.dp))
            
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.weight(1f, fill = false)
            ) {
                items(vm.examSources, key = { it.url }) { source ->
                    androidx.compose.material3.Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSourceSelected(source) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = source.name,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = source.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryBottomSheet(vm: DownloadViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val history by vm.history.collectAsState()
    var renameItem by remember { mutableStateOf<com.example.articledownloader.scraper.PdfItem?>(null) }
    var deleteItem by remember { mutableStateOf<com.example.articledownloader.scraper.PdfItem?>(null) }
    var batchMode by remember { mutableStateOf(false) }
    var selectedItems by remember { mutableStateOf(setOf<String>()) }
    
    // 支持上滑全屏，不跳过部分展开状态
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    
    ModalBottomSheet(
        onDismissRequest = {
            batchMode = false
            selectedItems = emptySet()
            onDismiss()
        },
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            // 标题栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (batchMode) "已选择 ${selectedItems.size}" else "下载历史",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                
                if (history.isNotEmpty()) {
                    if (batchMode) {
                        TextButton(onClick = {
                            batchMode = false
                            selectedItems = emptySet()
                        }) {
                            Text("取消")
                        }
                    } else {
                        TextButton(onClick = { batchMode = true }) {
                            Text("批量操作")
                        }
                    }
                }
            }
            
            Spacer(Modifier.height(8.dp))
            
            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "还没有生成 PDF",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(history, key = { it.uri }) { item ->
                        val isSelected = item.uri in selectedItems
                        
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) 
                                    MaterialTheme.colorScheme.primary 
                                else 
                                    MaterialTheme.colorScheme.outlineVariant
                            ),
                        ) {
                            PdfRowInSheet(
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
                                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW)
                                            .setDataAndType(android.net.Uri.parse(item.uri), "application/pdf")
                                            .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        runCatching { context.startActivity(intent) }
                                    }
                                },
                                onPrint = { com.example.articledownloader.PdfPrinter.printFromUri(context, item.uri) },
                                onRename = { renameItem = item },
                                onDelete = { deleteItem = item },
                            )
                        }
                    }
                }
            }
            
            Spacer(Modifier.height(8.dp))
            
            // 批量操作按钮
            if (batchMode && selectedItems.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            selectedItems.forEach { uri ->
                                history.find { it.uri == uri }?.let { vm.deletePdf(it) }
                            }
                            selectedItems = emptySet()
                            batchMode = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null
                        )
                        Spacer(Modifier.padding(4.dp))
                        Text("删除 (${selectedItems.size})")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            
            Spacer(Modifier.height(16.dp))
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
private fun PdfRowInSheet(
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
            androidx.compose.material3.Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() }
            )
            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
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
            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
            TextButton(onClick = onPrint) { Text("打印") }
            androidx.compose.foundation.layout.Box {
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
