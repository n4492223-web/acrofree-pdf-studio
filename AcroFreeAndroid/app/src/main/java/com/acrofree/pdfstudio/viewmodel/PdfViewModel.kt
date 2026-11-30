package com.acrofree.pdfstudio.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.acrofree.pdfstudio.engine.PdfEngine
import com.acrofree.pdfstudio.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

class PdfViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PdfUiState())
    val uiState: StateFlow<PdfUiState> = _uiState.asStateFlow()

    private var workingFile: File = File(application.cacheDir, "current_working.pdf")
    private val undoStack = ArrayDeque<List<PdfAnnotation>>()
    private val redoStack = ArrayDeque<List<PdfAnnotation>>()
    private var tts: TextToSpeech? = null

    private var hasLoadedAny = false

    init {
        runCatching {
            tts = TextToSpeech(application) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    runCatching { tts?.language = Locale.getDefault() }
                }
            }
        }
    }

    fun loadSampleIfEmpty() {
        if (!hasLoadedAny) loadSampleDocument()
    }

    fun loadSampleDocument() {
        hasLoadedAny = true
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                withContext(Dispatchers.IO) {
                    PdfEngine.createSamplePdf(workingFile)
                }
                openWorkingFile("AcroFree_Welcome_Guide.pdf", resetState = true)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoading = false) }
                showStatus("Failed to load sample: ${t.message ?: "Unknown error"}")
            }
        }
    }

    fun openUri(uri: Uri) {
        hasLoadedAny = true
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val name = resolveFileName(uri) ?: "Document.pdf"
                withContext(Dispatchers.IO) {
                    val tempFile = File(getApplication<Application>().cacheDir, "incoming_temp.pdf")
                    val copied = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                        true
                    } ?: false
                    if (!copied || tempFile.length() == 0L) {
                        error("Unable to read selected PDF")
                    }
                    tempFile.copyTo(workingFile, overwrite = true)
                    tempFile.delete()
                }
                openWorkingFile(name, resetState = true)
                showStatus("Opened $name")
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoading = false) }
                showStatus("Failed to open PDF: ${t.message ?: "Unknown error"}")
            }
        }
    }

    private suspend fun openWorkingFile(name: String, resetState: Boolean) {
        val count = withContext(Dispatchers.IO) { PdfEngine.getPageCount(workingFile) }
        val meta = withContext(Dispatchers.IO) { PdfEngine.readMetadata(workingFile) }
        if (resetState) {
            undoStack.clear()
            redoStack.clear()
        }
        _uiState.update { cur ->
            cur.copy(
                fileName = name,
                fileSizeBytes = workingFile.length(),
                pageCount = count,
                currentPage = 0,
                annotations = if (resetState) emptyList() else cur.annotations,
                pageRotations = if (resetState) emptyMap() else cur.pageRotations,
                bookmarks = if (resetState) listOf(BookmarkItem(title = "Page 1 — Start", pageIndex = 0)) else cur.bookmarks,
                watermark = if (resetState) null else cur.watermark,
                headerFooter = if (resetState) null else cur.headerFooter,
                metadata = meta,
                renderedPages = emptyMap(),
                thumbnails = emptyMap(),
                isLoading = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        renderAllBitmaps()
    }

    private fun renderAllBitmaps() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val count = _uiState.value.pageCount
                val rotations = _uiState.value.pageRotations
                val eagerLimit = minOf(count, 25)
                for (i in 0 until count) {
                    val rot = rotations[i] ?: 0
                    val bmp = if (i < eagerLimit) PdfEngine.renderPageBitmap(workingFile, i, scale = 2.6f, extraRotation = rot) else null
                    val thumb = PdfEngine.renderPageBitmap(workingFile, i, scale = 0.35f, extraRotation = rot)
                    _uiState.update { s ->
                        s.copy(
                            renderedPages = if (bmp != null) s.renderedPages + (i to bmp) else s.renderedPages,
                            thumbnails = s.thumbnails + (i to thumb)
                        )
                    }
                }
            } catch (t: Throwable) {
                _uiState.update { it.copy(statusMessage = "Render error: ${t.message ?: "Unknown"}") }
            }
        }
    }

    fun setCurrentPage(pageIndex: Int) {
        val clamped = pageIndex.coerceIn(0, (_uiState.value.pageCount - 1).coerceAtLeast(0))
        _uiState.update { it.copy(currentPage = clamped) }
    }

    fun setZoom(zoom: Float) {
        _uiState.update { it.copy(zoom = zoom.coerceIn(0.75f, 4.0f)) }
    }
    fun zoomIn() = setZoom(_uiState.value.zoom + 0.35f)
    fun zoomOut() = setZoom(_uiState.value.zoom - 0.35f)
    fun resetZoom() = setZoom(1.0f)

    fun toggleViewMode() {
        _uiState.update {
            it.copy(viewMode = if (it.viewMode == ViewMode.CONTINUOUS) ViewMode.SINGLE_PAGE else ViewMode.CONTINUOUS)
        }
    }

    fun cycleReadingTheme() {
        _uiState.update {
            val next = when (it.readingTheme) {
                ReadingTheme.NORMAL -> ReadingTheme.DARK
                ReadingTheme.DARK -> ReadingTheme.SEPIA
                ReadingTheme.SEPIA -> ReadingTheme.NORMAL
            }
            it.copy(readingTheme = next, statusMessage = "Reading mode: ${next.name}")
        }
    }

    fun toggleUiTheme() {
        _uiState.update { it.copy(isDarkUi = !it.isDarkUi) }
    }

    fun rotateCurrentPage() {
        val page = _uiState.value.currentPage
        val nextRot = ((_uiState.value.pageRotations[page] ?: 0) + 90) % 360
        _uiState.update { it.copy(pageRotations = it.pageRotations + (page to nextRot)) }
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = PdfEngine.renderPageBitmap(workingFile, page, scale = 2.0f, extraRotation = nextRot)
            val thumb = PdfEngine.renderPageBitmap(workingFile, page, scale = 0.35f, extraRotation = nextRot)
            _uiState.update { s ->
                s.copy(
                    renderedPages = s.renderedPages + (page to bmp),
                    thumbnails = s.thumbnails + (page to thumb)
                )
            }
        }
    }

    fun setActiveTool(tool: AnnotationTool) {
        _uiState.update { it.copy(activeTool = tool, selectedAnnotationId = null) }
    }

    fun setActiveColor(argb: Int) {
        _uiState.update { it.copy(activeColorArgb = argb) }
    }

    fun setPendingStamp(text: String, colorArgb: Int) {
        _uiState.update {
            it.copy(
                activeTool = AnnotationTool.STAMP,
                pendingStampText = text,
                pendingStampColor = colorArgb,
                statusMessage = "Tap page to place '$text' stamp"
            )
        }
    }

    fun setPendingSignature(pngBytes: ByteArray) {
        _uiState.update {
            it.copy(
                activeTool = AnnotationTool.SIGNATURE,
                pendingSignatureBytes = pngBytes,
                statusMessage = "Tap page to place your signature"
            )
        }
    }

    fun addAnnotation(annot: PdfAnnotation) {
        undoStack.addLast(_uiState.value.annotations)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
        _uiState.update {
            it.copy(
                annotations = it.annotations + annot,
                canUndo = true,
                canRedo = false
            )
        }
    }

    fun deleteAnnotation(id: String) {
        undoStack.addLast(_uiState.value.annotations)
        redoStack.clear()
        _uiState.update {
            it.copy(
                annotations = it.annotations.filterNot { a -> a.id == id },
                selectedAnnotationId = null,
                canUndo = true,
                canRedo = false
            )
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(_uiState.value.annotations)
        val prev = undoStack.removeLast()
        _uiState.update {
            it.copy(annotations = prev, canUndo = undoStack.isNotEmpty(), canRedo = true)
        }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(_uiState.value.annotations)
        val next = redoStack.removeLast()
        _uiState.update {
            it.copy(annotations = next, canUndo = true, canRedo = redoStack.isNotEmpty())
        }
    }

    fun addBookmark(title: String) {
        val page = _uiState.value.currentPage
        _uiState.update {
            it.copy(
                bookmarks = it.bookmarks + BookmarkItem(title = title.ifBlank { "Page ${page + 1}" }, pageIndex = page),
                statusMessage = "Bookmark added"
            )
        }
    }

    fun applyWatermark(config: WatermarkConfig?) {
        _uiState.update {
            it.copy(watermark = config, statusMessage = if (config != null) "Watermark applied" else "Watermark removed")
        }
    }

    fun applyHeaderFooter(config: HeaderFooterConfig?) {
        _uiState.update {
            it.copy(headerFooter = config, statusMessage = if (config != null) "Header & page numbers applied" else "Header & footer cleared")
        }
    }

    fun updateMetadata(meta: PdfMetadata) {
        _uiState.update { it.copy(metadata = meta, statusMessage = "Metadata updated") }
    }

    fun search(query: String) {
        viewModelScope.launch {
            val matches = withContext(Dispatchers.IO) { PdfEngine.searchText(workingFile, query) }
            _uiState.update {
                it.copy(
                    searchQuery = query,
                    searchMatches = matches,
                    currentSearchIndex = if (matches.isNotEmpty()) 0 else -1,
                    currentPage = matches.firstOrNull()?.pageIndex ?: it.currentPage,
                    statusMessage = if (matches.isEmpty()) "No matches found" else "Found ${matches.size} match(es)"
                )
            }
        }
    }

    fun stepSearch(delta: Int) {
        val matches = _uiState.value.searchMatches
        if (matches.isEmpty()) return
        val next = (_uiState.value.currentSearchIndex + delta + matches.size) % matches.size
        _uiState.update {
            it.copy(currentSearchIndex = next, currentPage = matches[next].pageIndex)
        }
    }

    fun toggleReadAloud() {
        if (_uiState.value.isSpeaking) {
            tts?.stop()
            _uiState.update { it.copy(isSpeaking = false, statusMessage = "Stopped reading aloud") }
            return
        }
        viewModelScope.launch {
            val page = _uiState.value.currentPage
            val pagesText = withContext(Dispatchers.IO) { PdfEngine.extractAllText(workingFile) }
            val txt = pagesText.getOrNull(page).orEmpty()
            if (txt.isBlank()) {
                showStatus("No readable text on Page ${page + 1}")
            } else {
                tts?.speak(txt, TextToSpeech.QUEUE_FLUSH, null, "acrofree_tts")
                _uiState.update { it.copy(isSpeaking = true, statusMessage = "Reading Page ${page + 1} aloud...") }
            }
        }
    }

    fun extractAllTextAsync(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val pages = withContext(Dispatchers.IO) { PdfEngine.extractAllText(workingFile) }
            val combined = pages.mapIndexed { idx, s -> "--- PAGE ${idx + 1} ---\n$s" }.joinToString("\n\n")
            onResult(combined)
        }
    }

    fun saveEditedPdfToUri(destUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val state = _uiState.value
            val tempOut = File(getApplication<Application>().cacheDir, "export_edited.pdf")
            withContext(Dispatchers.IO) {
                PdfEngine.saveEditedPdf(
                    sourceFile = workingFile,
                    destFile = tempOut,
                    annotations = state.annotations,
                    pageRotations = state.pageRotations,
                    watermark = state.watermark,
                    headerFooter = state.headerFooter,
                    metadata = state.metadata
                )
                getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                    FileInputStream(tempOut).use { inp -> inp.copyTo(out) }
                }
            }
            _uiState.update { it.copy(isLoading = false, statusMessage = "Saved edited PDF successfully!") }
        }
    }

    fun mergeWithUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val cacheDir = getApplication<Application>().cacheDir
            val tempFiles = mutableListOf(workingFile)
            withContext(Dispatchers.IO) {
                uris.forEachIndexed { idx, uri ->
                    val f = File(cacheDir, "merge_in_$idx.pdf")
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { inp ->
                        FileOutputStream(f).use { out -> inp.copyTo(out) }
                    }
                    tempFiles.add(f)
                }
                val mergedOut = File(cacheDir, "merged_result.pdf")
                PdfEngine.mergePdfs(tempFiles, mergedOut)
                mergedOut.copyTo(workingFile, overwrite = true)
            }
            openWorkingFile("Merged_Document.pdf", resetState = true)
            showStatus("Merged ${tempFiles.size} PDFs successfully!")
        }
    }

    fun splitPagesToUri(rangeExpr: String, destUri: Uri) {
        val total = _uiState.value.pageCount
        val indices = mutableListOf<Int>()
        rangeExpr.split(",").forEach { part ->
            val trimmed = part.trim()
            val dash = trimmed.split("-")
            if (dash.size == 2) {
                val start = dash[0].trim().toIntOrNull()
                val end = dash[1].trim().toIntOrNull()
                if (start != null && end != null) {
                    for (p in start.coerceAtLeast(1)..end.coerceAtMost(total)) indices.add(p - 1)
                }
            } else {
                trimmed.toIntOrNull()?.let { p -> if (p in 1..total) indices.add(p - 1) }
            }
        }
        if (indices.isEmpty()) {
            showStatus("Enter a valid page range (e.g. 1-2, 4)")
            return
        }
        viewModelScope.launch {
            val tempOut = File(getApplication<Application>().cacheDir, "split_out.pdf")
            withContext(Dispatchers.IO) {
                PdfEngine.splitPdf(workingFile, indices, tempOut)
                getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                    FileInputStream(tempOut).use { inp -> inp.copyTo(out) }
                }
            }
            showStatus("Extracted ${indices.distinct().size} page(s) to new PDF!")
        }
    }

    fun applyOrganizePages(plan: List<OrganizePageItem>) {
        if (plan.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val tempOut = File(getApplication<Application>().cacheDir, "organized_out.pdf")
            withContext(Dispatchers.IO) {
                PdfEngine.organizePages(workingFile, plan, tempOut)
                tempOut.copyTo(workingFile, overwrite = true)
            }
            openWorkingFile(_uiState.value.fileName, resetState = true)
            showStatus("Page organization applied!")
        }
    }

    fun exportCurrentPagePng(destUri: Uri) {
        viewModelScope.launch {
            val page = _uiState.value.currentPage
            val rot = _uiState.value.pageRotations[page] ?: 0
            val tempPng = File(getApplication<Application>().cacheDir, "page_export.png")
            withContext(Dispatchers.IO) {
                PdfEngine.exportPageAsPng(workingFile, page, rot, tempPng)
                getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                    FileInputStream(tempPng).use { inp -> inp.copyTo(out) }
                }
            }
            showStatus("Exported Page ${page + 1} as PNG!")
        }
    }

    fun printDocument(context: Context) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = _uiState.value.fileName
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(_uiState.value.pageCount)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(workingFile).use { inp ->
                        FileOutputStream(destination?.fileDescriptor).use { out -> inp.copyTo(out) }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    fun showStatus(msg: String?) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    private fun resolveFileName(uri: Uri): String? {
        getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment
    }

    override fun onCleared() {
        tts?.shutdown()
        super.onCleared()
    }
}
