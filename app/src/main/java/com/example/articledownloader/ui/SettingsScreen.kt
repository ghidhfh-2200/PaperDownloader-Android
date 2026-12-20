package com.example.articledownloader.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
fun SettingsScreen(vm: DownloadViewModel) {
    val context = LocalContext.current
    var showSourceManagement by remember { mutableStateOf(false) }
    var showSizeFilterInfo by remember { mutableStateOf(false) }
    var showColorFilterInfo by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var cacheSize by remember { mutableStateOf("计算中...") }
    
    LaunchedEffect(Unit) {
        cacheSize = calculateCacheSize(context)
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = { TextButton(onClick = { vm.backHome() }) { Text("返回") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            // 下载设置
            Text(
                text = "下载设置",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            // 尺寸过滤
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("尺寸过滤", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { showSizeFilterInfo = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Info, contentDescription = "说明", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = vm.filterBySize, onCheckedChange = { vm.toggleFilterBySize() })
            }
            Spacer(Modifier.height(8.dp))
            
            // 颜色过滤
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("颜色过滤", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { showColorFilterInfo = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Info, contentDescription = "说明", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = vm.filterByColor, onCheckedChange = { vm.toggleFilterByColor() })
            }
            
            // 颜色过滤阈值滑块（仅在颜色过滤启用时显示）
            if (vm.filterByColor) {
                Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "过滤严格度",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(100 - vm.colorThreshold * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = 1f - vm.colorThreshold / 0.30f,  // 反转滑块值
                        onValueChange = { vm.updateColorThreshold((1f - it) * 0.30f) },
                        valueRange = 0f..1f,
                        steps = 24,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            
            Spacer(Modifier.height(8.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("多线程下载", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = vm.multithreaded, onCheckedChange = { vm.toggleMultithreaded() })
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = vm.saveFolder,
                onValueChange = vm::updateSaveFolder,
                label = { Text("下载保存位置") },
                placeholder = { Text("ArticleDownloader") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "PDF 将保存到 Download/${vm.saveFolder.ifBlank { "ArticleDownloader" }}/",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            
            Spacer(Modifier.height(32.dp))
            
            // 主题配色
            Text(
                text = "主题配色",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                items(com.example.articledownloader.ui.theme.AppTheme.values().toList()) { theme ->
                    ThemeColorItem(
                        theme = theme,
                        isSelected = vm.appTheme == theme,
                        onClick = { vm.updateAppTheme(theme) }
                    )
                }
            }
            
            Spacer(Modifier.height(32.dp))
            
            // 缓存管理
            var showCacheInfo by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "缓存管理",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showCacheInfo = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Info, contentDescription = "说明", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            
            OutlinedButton(
                onClick = { showClearCacheDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("清除缓存")
                    Text(
                        text = cacheSize,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            if (showCacheInfo) {
                AlertDialog(
                    onDismissRequest = { showCacheInfo = false },
                    title = { Text("缓存管理") },
                    text = { Text("清除浏览器和下载缓存，可加快速度并节省空间。\n\n缓存会在浏览和下载时自动积累，重复访问同一页面时会更快。") },
                    confirmButton = {
                        TextButton(onClick = { showCacheInfo = false }) { Text("知道了") }
                    }
                )
            }
            
            if (showClearCacheDialog) {
                AlertDialog(
                    onDismissRequest = { showClearCacheDialog = false },
                    title = { Text("清除缓存") },
                    text = { Text("确定要清除所有缓存吗？这将删除浏览器缓存和下载的临时文件。") },
                    confirmButton = {
                        TextButton(onClick = {
                            clearCache(context)
                            cacheSize = calculateCacheSize(context)
                            showClearCacheDialog = false
                        }) { Text("清除") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearCacheDialog = false }) { Text("取消") }
                    }
                )
            }
            
            Spacer(Modifier.height(32.dp))
            
            // 试卷源管理
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "试卷源管理",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { showSourceManagement = true }) {
                    Text("管理")
                }
            }
            
            Text(
                text = "管理自定义试卷源",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    
    if (showSourceManagement) {
        SourceManagementDialog(
            vm = vm,
            onDismiss = { showSourceManagement = false }
        )
    }
    
    // 尺寸过滤说明
    if (showSizeFilterInfo) {
        AlertDialog(
            onDismissRequest = { showSizeFilterInfo = false },
            title = { Text("尺寸过滤") },
            text = { Text("自动过滤异常尺寸的图片，如头像、小图标、广告等。") },
            confirmButton = {
                TextButton(onClick = { showSizeFilterInfo = false }) { Text("知道了") }
            }
        )
    }
    
    // 颜色过滤说明
    if (showColorFilterInfo) {
        AlertDialog(
            onDismissRequest = { showColorFilterInfo = false },
            title = { Text("颜色过滤") },
            text = { Text("自动过滤彩色图片，保留黑白试卷图片。\n\n严格度：数值越高过滤越严格，保留的图片越少。") },
            confirmButton = {
                TextButton(onClick = { showColorFilterInfo = false }) { Text("知道了") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceManagementDialog(vm: DownloadViewModel, onDismiss: () -> Unit) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSource by remember { mutableStateOf<com.example.articledownloader.scraper.ExamSource?>(null) }
    var deleteConfirmSource by remember { mutableStateOf<com.example.articledownloader.scraper.ExamSource?>(null) }
    
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    
    androidx.compose.material3.ModalBottomSheet(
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
                    text = "试卷源管理",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "添加")
                }
            }
            
            Spacer(Modifier.height(8.dp))
            
            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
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
                                .padding(12.dp),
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
                                    maxLines = 1
                                )
                            }
                            
                            // 只有自定义源可以编辑和删除（跳过第一个默认源）
                            if (vm.examSources.indexOf(source) > 0) {
                                IconButton(onClick = { editingSource = source }) {
                                    Icon(Icons.Default.Edit, contentDescription = "编辑")
                                }
                                IconButton(onClick = { deleteConfirmSource = source }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "删除",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            Spacer(Modifier.height(16.dp))
        }
    }
    
    // 添加对话框
    if (showAddDialog) {
        AddEditSourceDialog(
            source = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, url ->
                vm.addExamSource(name, url)
                showAddDialog = false
            }
        )
    }
    
    // 编辑对话框
    editingSource?.let { source ->
        AddEditSourceDialog(
            source = source,
            onDismiss = { editingSource = null },
            onConfirm = { name, url ->
                vm.updateExamSource(source, name, url)
                editingSource = null
            }
        )
    }
    
    // 删除确认
    deleteConfirmSource?.let { source ->
        AlertDialog(
            onDismissRequest = { deleteConfirmSource = null },
            title = { Text("删除试卷源") },
            text = { Text("确定删除「${source.name}」吗？") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteExamSource(source)
                    deleteConfirmSource = null
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmSource = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun AddEditSourceDialog(
    source: com.example.articledownloader.scraper.ExamSource?,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(source?.name ?: "") }
    var url by remember { mutableStateOf(source?.url ?: "") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (source == null) "添加试卷源" else "编辑试卷源") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("链接") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim(), url.trim()) },
                enabled = name.isNotBlank() && url.isNotBlank()
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun ThemeColorItem(
    theme: com.example.articledownloader.ui.theme.AppTheme,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.size(48.dp)) {
                drawCircle(
                    color = theme.primary,
                    radius = size.minDimension / 2
                )
            }
            if (isSelected) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Check,
                    contentDescription = "已选中",
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = theme.themeName,
            style = MaterialTheme.typography.bodySmall,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun calculateCacheSize(context: android.content.Context): String {
    return try {
        val cacheDir = context.cacheDir
        val totalSize = cacheDir.walkTopDown()
            .filter { it.isFile }
            .map { it.length() }
            .sum()
        formatSize(totalSize)
    } catch (e: Exception) {
        "未知"
    }
}

private fun clearCache(context: android.content.Context) {
    try {
        // 清除应用缓存
        context.cacheDir.deleteRecursively()
        
        // 清除 WebView 缓存
        android.webkit.WebView(context).apply {
            clearCache(true)
            clearFormData()
            clearHistory()
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_073_741_824 -> "%.2f GB".format(bytes / 1073741824.0)
    bytes >= 1_048_576 -> "%.2f MB".format(bytes / 1048576.0)
    bytes >= 1024 -> "%.2f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
