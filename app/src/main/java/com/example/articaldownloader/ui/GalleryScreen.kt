package com.example.articaldownloader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.articaldownloader.scraper.DownloadedNote
import com.example.articaldownloader.scraper.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(vm: DownloadViewModel) {
    var fullImage by remember { mutableStateOf<File?>(null) }
    var showExitDialog by remember { mutableStateOf(false) }

    // 退出时提示内容丢失
    BackHandler { showExitDialog = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("图片筛选") },
                navigationIcon = { TextButton(onClick = { showExitDialog = true }) { Text("返回") } },
            )
        },
        bottomBar = {
            Surface(modifier = Modifier.navigationBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { vm.selectAll() }, enabled = vm.currentNote?.files?.isNotEmpty() == true) { Text("全选") }
                    TextButton(onClick = { vm.invertSelection() }, enabled = vm.currentNote?.files?.isNotEmpty() == true) { Text("反选") }
                    Button(
                        onClick = { vm.generatePdf() },
                        enabled = vm.selectedPaths.isNotEmpty(),
                    ) { Text("生成PDF(${vm.selectedPaths.size})") }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (vm.pendingNotes.size > 1) {
                NoteDropdown(
                    notes = vm.pendingNotes,
                    selectedIndex = vm.currentIndex,
                    onSelect = { vm.selectNote(it) },
                )
            }
            if (vm.pendingNotes.isNotEmpty()) {
                key(vm.pendingNotes) {
                    val pagerState = rememberPagerState(
                        initialPage = vm.currentIndex,
                        pageCount = { vm.pendingNotes.size },
                    )
                    // 滑动切换 → 同步 currentIndex
                    LaunchedEffect(pagerState.currentPage) {
                        if (pagerState.currentPage != vm.currentIndex) {
                            vm.selectNote(pagerState.currentPage)
                        }
                    }
                    // 下拉框切换 → 同步 pager
                    LaunchedEffect(vm.currentIndex) {
                        if (pagerState.currentPage != vm.currentIndex) {
                            pagerState.scrollToPage(vm.currentIndex)
                        }
                    }
                    HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                        val note = vm.pendingNotes.getOrNull(page)
                        val pageFiles = note?.files ?: emptyList()
                        val pageSelected = note?.let { vm.selectionFor(it) } ?: emptySet()
                        LazyColumn {
                            items(pageFiles, key = { it.absolutePath }) { file ->
                                val isSelected = file.absolutePath in pageSelected
                                ImageRow(
                                    file = file,
                                    selected = isSelected,
                                    onToggle = { vm.toggleSelection(file.absolutePath) },
                                    onOpen = { fullImage = file },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val img = fullImage
    if (img != null) {
        FullImageDialog(img, onDismiss = { fullImage = null })
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("确认退出") },
            text = { Text("退出后，未生成的下载结果将丢失，确定退出吗？") },
            confirmButton = {
                TextButton(onClick = { showExitDialog = false; vm.cancelGalleryAndExit() }) { Text("退出") }
            },
            dismissButton = { TextButton(onClick = { showExitDialog = false }) { Text("取消") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteDropdown(notes: List<DownloadedNote>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val fullTitle = notes.getOrNull(selectedIndex)?.title.orEmpty()
    val displayTitle = fullTitle.middleEllipsis()
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = displayTitle,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text("笔记") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            notes.forEachIndexed { i, n ->
                DropdownMenuItem(
                    text = { Text(n.title.middleEllipsis(), maxLines = 1) },
                    onClick = { onSelect(i); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun ImageRow(file: File, selected: Boolean, onToggle: () -> Unit, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = selected, onCheckedChange = { onToggle() })
        Spacer(Modifier.width(4.dp))
        val thumb by produceState<ImageBitmap?>(initialValue = null, file.absolutePath) {
            value = withContext(Dispatchers.IO) { ImageUtils.decodeThumbnail(file.absolutePath)?.asImageBitmap() }
        }
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { onOpen() },
            contentAlignment = Alignment.Center,
        ) {
            val b = thumb
            if (b != null) {
                Image(
                    bitmap = b,
                    contentDescription = file.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text("…", style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(file.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun FullImageDialog(file: File, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val bitmap by produceState<ImageBitmap?>(initialValue = null, file.absolutePath) {
            value = withContext(Dispatchers.IO) { ImageUtils.decodeSampled(file.absolutePath, 2048)?.asImageBitmap() }
        }
        var scale by remember(file.absolutePath) { mutableFloatStateOf(1f) }
        var offset by remember(file.absolutePath) { mutableStateOf(Offset.Zero) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            val b = bitmap
            if (b != null) {
                Image(
                    bitmap = b,
                    contentDescription = file.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y,
                        )
                        .pointerInput(file.absolutePath) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 6f)
                                scale = newScale
                                offset = if (newScale > 1f) offset + pan else Offset.Zero
                            }
                        },
                    contentScale = ContentScale.Fit,
                )
            } else {
                Text("加载失败", color = Color.White)
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            ) { Text("关闭", color = Color.White) }
        }
    }
}
