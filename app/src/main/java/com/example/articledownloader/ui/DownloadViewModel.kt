package com.example.articledownloader.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.articledownloader.scraper.DownloadedNote
import com.example.articledownloader.scraper.Downloader
import com.example.articledownloader.scraper.ExamSource
import com.example.articledownloader.scraper.ImageColorFilter
import com.example.articledownloader.scraper.ImageFilter
import com.example.articledownloader.scraper.LinkItem
import com.example.articledownloader.scraper.PdfBuilder
import com.example.articledownloader.scraper.PdfItem
import com.example.articledownloader.scraper.PdfStorage
import com.example.articledownloader.scraper.Platform
import com.example.articledownloader.scraper.TitleFetcher
import com.example.articledownloader.ui.theme.AppTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

sealed interface Screen {
    data object Home : Screen
    data object Downloading : Screen
    data object Gallery : Screen
    data object History : Screen
    data object Settings : Screen
}

class DownloadViewModel(app: Application) : AndroidViewModel(app) {

    private val downloader = Downloader(app)
    private val prefs = app.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    private val defaultSource = ExamSource("学教有方", "https://mp.weixin.qq.com/s/LeJ48LG-z9AMEqghewZRRQ")

    var links by mutableStateOf(listOf(LinkItem("", "")))
        private set
    var filterBySize by mutableStateOf(true)
        private set
    var filterByColor by mutableStateOf(true)
        private set
    var colorThreshold by mutableStateOf(ImageColorFilter.DEFAULT_COLOR_THRESHOLD)
        private set
    var multithreaded by mutableStateOf(true)
        private set
    var saveFolder by mutableStateOf("ArticleDownloader")
        private set
    var appTheme by mutableStateOf(AppTheme.BLUE)
        private set
    var busy by mutableStateOf(false)
        private set
    var screen by mutableStateOf<Screen>(Screen.Home)
        private set

    var examSources by mutableStateOf(listOf(defaultSource))
        private set

    var pendingNotes by mutableStateOf(listOf<DownloadedNote>())
        private set
    var currentIndex by mutableStateOf(0)
        private set
    var selectedPaths by mutableStateOf(setOf<String>())
        private set

    private val selections = mutableStateOf(mapOf<String, Set<String>>())

    private var downloadJob: Job? = null

    private val _log = MutableStateFlow("")
    val log: StateFlow<String> = _log.asStateFlow()

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _history = MutableStateFlow<List<PdfItem>>(emptyList())
    val history: StateFlow<List<PdfItem>> = _history.asStateFlow()

    init {
        loadSettings()
        refreshHistory()
        loadExamSources()
    }

    val currentNote: DownloadedNote?
        get() = pendingNotes.getOrNull(currentIndex)

    fun selectionFor(note: DownloadedNote): Set<String> =
        selections.value[note.folder.absolutePath] ?: emptySet()

    // ---- 链接列表 ----
    fun addLinkFromUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return
        // 若有空项则填充第一个空项，否则追加
        val emptyIndex = links.indexOfFirst { it.url.isBlank() }
        if (emptyIndex >= 0) {
            links = links.toMutableList().also { it[emptyIndex] = LinkItem(trimmed, trimmed) }
        } else {
            links = links + LinkItem(trimmed, trimmed)
        }
        val index = if (emptyIndex >= 0) emptyIndex else links.lastIndex
        viewModelScope.launch {
            val title = withContext(Dispatchers.IO) { TitleFetcher.fetchTitle(trimmed) }
            if (title != null) {
                links = links.toMutableList().also {
                    if (index in it.indices) it[index] = LinkItem(title, trimmed)
                }
            }
        }
    }

    fun removeLink(index: Int) {
        if (index !in links.indices) return
        links = links.filterIndexed { i, _ -> i != index }
        if (links.isEmpty()) links = listOf(LinkItem("", ""))
    }

    // ---- 试卷源 ----
    fun addExamSource(name: String, url: String) {
        examSources = examSources + ExamSource(name, url)
        persistCustomSources()
    }
    
    fun updateExamSource(oldSource: ExamSource, newName: String, newUrl: String) {
        examSources = examSources.map { 
            if (it == oldSource) ExamSource(newName, newUrl) else it 
        }
        persistCustomSources()
    }
    
    fun deleteExamSource(source: ExamSource) {
        examSources = examSources - source
        persistCustomSources()
    }

    private fun loadExamSources() {
        val custom = runCatching {
            val json = prefs.getString("exam_sources", null) ?: return@runCatching emptyList<ExamSource>()
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                ExamSource(obj.optString("name"), obj.optString("url"))
            }
        }.getOrDefault(emptyList())
        examSources = listOf(defaultSource) + custom
    }

    private fun persistCustomSources() {
        val custom = examSources.drop(1)
        val arr = JSONArray()
        custom.forEach { arr.put(JSONObject().put("name", it.name).put("url", it.url)) }
        prefs.edit().putString("exam_sources", arr.toString()).apply()
    }

    // ---- 下载 / 筛选 ----
    fun toggleFilterBySize() {
        filterBySize = !filterBySize
        prefs.edit().putBoolean("filter_by_size", filterBySize).apply()
    }
    
    fun toggleFilterByColor() {
        filterByColor = !filterByColor
        prefs.edit().putBoolean("filter_by_color", filterByColor).apply()
    }
    
    fun updateColorThreshold(value: Float) {
        colorThreshold = value
        prefs.edit().putFloat("color_threshold", value).apply()
    }

    fun toggleMultithreaded() {
        multithreaded = !multithreaded
        prefs.edit().putBoolean("multithreaded", multithreaded).apply()
    }

    fun updateSaveFolder(t: String) {
        saveFolder = t.trim()
        prefs.edit().putString("save_folder", saveFolder).apply()
    }

    fun openSettings() { screen = Screen.Settings }
    
    fun openHistory() { screen = Screen.History }
    
    fun updateAppTheme(theme: AppTheme) {
        appTheme = theme
        prefs.edit().putString("app_theme", theme.name).apply()
    }

    private fun loadSettings() {
        filterBySize = prefs.getBoolean("filter_by_size", true)
        filterByColor = prefs.getBoolean("filter_by_color", true)
        colorThreshold = prefs.getFloat("color_threshold", ImageColorFilter.DEFAULT_COLOR_THRESHOLD)
        multithreaded = prefs.getBoolean("multithreaded", true)
        saveFolder = prefs.getString("save_folder", "ArticleDownloader") ?: "ArticleDownloader"
        appTheme = AppTheme.fromName(prefs.getString("app_theme", AppTheme.BLUE.name) ?: AppTheme.BLUE.name)
    }

    fun backHome() { screen = Screen.Home }

    fun selectNote(index: Int) {
        if (index !in pendingNotes.indices) return
        currentIndex = index
        selectedPaths = selections.value[pendingNotes[index].folder.absolutePath] ?: emptySet()
    }

    fun toggleSelection(path: String) {
        selectedPaths = if (path in selectedPaths) selectedPaths - path else selectedPaths + path
        currentNote?.let { selections.value = selections.value + (it.folder.absolutePath to selectedPaths) }
    }

    fun selectAll() {
        val files = currentNote?.files ?: return
        selectedPaths = files.map { it.absolutePath }.toSet()
        currentNote?.let { selections.value = selections.value + (it.folder.absolutePath to selectedPaths) }
    }

    fun invertSelection() {
        val files = currentNote?.files ?: return
        selectedPaths = files.map { it.absolutePath }.toSet() - selectedPaths
        currentNote?.let { selections.value = selections.value + (it.folder.absolutePath to selectedPaths) }
    }

    fun startDownload() {
        if (busy) return
        val urls = links.map { it.url.trim() }.filter { it.isNotEmpty() }
        if (urls.isEmpty()) {
            appendLog("[x] 请先添加至少一个链接")
            return
        }
        busy = true
        screen = Screen.Downloading
        _log.value = ""
        _status.value = "准备中……"
        appendLog("[i] 共 ${urls.size} 个链接")
        appendLog("[i] 尺寸过滤：${if (filterBySize) "开" else "关"}，颜色过滤：${if (filterByColor) "开" else "关"}，多线程：${if (multithreaded) "开" else "关"}")
        downloadJob = viewModelScope.launch {
            try {
                val notes = downloader.downloadImages(
                    Platform.WECHAT,
                    urls,
                    workers = if (multithreaded) 2 else 1,
                    imageConcurrency = if (multithreaded) 4 else 1,
                    delayMillis = 1000,
                    log = ::appendLog,
                    onStatus = { _status.value = it },
                )
                pendingNotes = notes
                selections.value = emptyMap()
                currentIndex = 0
                notes.forEach { note ->
                    val filtered = ImageFilter.filter(
                        note.files,
                        filterBySize = filterBySize,
                        filterByColor = filterByColor,
                        colorThreshold = colorThreshold
                    )
                    selections.value = selections.value + (note.folder.absolutePath to filtered.map { it.absolutePath }.toSet())
                }
                selectedPaths = selections.value[notes.firstOrNull()?.folder?.absolutePath] ?: emptySet()
                if (notes.isNotEmpty()) screen = Screen.Gallery
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                appendLog("[x] 异常：${e.message ?: e.javaClass.simpleName}")
            } finally {
                busy = false
            }
        }
    }

    /** 下载中退出：取消任务并清理所有临时图片。 */
    fun cancelDownloadAndExit() {
        downloadJob?.cancel()
        downloadJob = null
        busy = false
        screen = Screen.Home
        viewModelScope.launch(Dispatchers.IO) {
            downloader.cleanupTemp()
        }
        appendLog("[x] 已取消下载，临时文件已清理")
    }

    /** 预览页退出：清理未生成的临时图片并回主页。 */
    fun cancelGalleryAndExit() {
        viewModelScope.launch(Dispatchers.IO) {
            downloader.cleanupTemp()
        }
        pendingNotes = emptyList()
        selections.value = emptyMap()
        selectedPaths = emptySet()
        screen = Screen.Home
        appendLog("[x] 已退出，未生成的图片已清理")
    }

    fun generatePdf() {
        val note = currentNote ?: return
        val selected = note.files.filter { it.absolutePath in selectedPaths }
        if (selected.isEmpty()) {
            appendLog("[x] 请至少选择一张图片")
            return
        }
        appendLog("[i] 正在生成 PDF（${selected.size} 张）……")
        viewModelScope.launch {
            val pdfFile = File(note.folder, "${note.folder.name}.pdf")
            val ok = withContext(Dispatchers.IO) {
                PdfBuilder.build(selected, pdfFile) &&
                    (PdfStorage.save(getApplication<Application>(), pdfFile, "${note.folder.name}.pdf", saveFolder) != null)
            }
            withContext(Dispatchers.IO) { runCatching { note.folder.deleteRecursively() } }
            if (ok) {
                appendLog("[✓] PDF 已保存：Download/$saveFolder/${note.folder.name}.pdf")
                removeCurrentNoteAndAdvance()
            } else {
                appendLog("[x] PDF 生成或保存失败")
            }
        }
    }

    fun refreshHistory() {
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) { PdfStorage.queryHistory(getApplication<Application>(), saveFolder) }
            _history.value = items
        }
    }

    fun deletePdf(item: PdfItem) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { PdfStorage.delete(getApplication<Application>(), item.uri) }
            if (ok) appendLog("[✓] 已删除：${item.title}")
            refreshHistory()
        }
    }

    fun renamePdf(item: PdfItem, newTitle: String) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { PdfStorage.rename(getApplication<Application>(), item.uri, newTitle) }
            if (ok) appendLog("[✓] 已重命名：${item.title} -> $newTitle")
            refreshHistory()
        }
    }

    fun clearLog() { _log.value = "" }

    private fun removeCurrentNoteAndAdvance() {
        val note = currentNote ?: return
        selections.value = selections.value - note.folder.absolutePath
        pendingNotes = pendingNotes.toMutableList().also { it.removeAt(currentIndex) }
        if (pendingNotes.isEmpty()) {
            selectedPaths = emptySet()
            refreshHistory()
            screen = Screen.Home
        } else {
            currentIndex = currentIndex.coerceAtMost(pendingNotes.size - 1)
            selectedPaths = selections.value[pendingNotes[currentIndex].folder.absolutePath] ?: emptySet()
        }
    }

    private fun appendLog(msg: String) { _log.update { it + msg + "\n" } }
}
