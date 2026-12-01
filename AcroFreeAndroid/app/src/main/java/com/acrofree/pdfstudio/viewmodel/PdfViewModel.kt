package com.acrofree.pdfstudio.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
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
import com.acrofree.pdfstudio.security.LockManager
import com.acrofree.pdfstudio.security.VaultAndHistoryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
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

    val lockManager = LockManager(application)
    private val vaultHistory = VaultAndHistoryManager(application)

    private val _uiState = MutableStateFlow(
        PdfUiState(
            isEditLockEnabled = lockManager.isEditLockEnabled(),
            hasEditPinConfigured = lockManager.hasEditPin(),
            hasVaultPinConfigured = lockManager.hasVaultPin(),
            meConfig = vaultHistory.loadMeConfig(),
            isOnlineAiEnabled = vaultHistory.loadMeConfig().isOnlineAiEnabled,
            geminiApiKey = vaultHistory.loadMeConfig().geminiApiKey,
            normalHistory = vaultHistory.getHistory(false),
            meHistory = vaultHistory.getHistory(true),
            vaultFiles = vaultHistory.getVaultFiles()
        )
    )
    val uiState: StateFlow<PdfUiState> = _uiState.asStateFlow()

    private var workingFile: File = File(application.cacheDir, "current_working.pdf")
    private val undoStack = ArrayDeque<List<PdfAnnotation>>()
    private val redoStack = ArrayDeque<List<PdfAnnotation>>()
    private var tts: TextToSpeech? = null
    private var loadJob: Job? = null
    private var renderJob: Job? = null
    private var hasLoadedAny = false

    init {
        runCatching {
            tts = TextToSpeech(application) { status ->
                if (status == TextToSpeech.SUCCESS) runCatching { tts?.language = Locale.getDefault() }
            }
        }
    }

    fun loadSampleIfEmpty() {
        if (!hasLoadedAny) loadSampleDocument()
    }

    fun loadSampleDocument() {
        hasLoadedAny = true
        loadJob?.cancel()
        renderJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val tmp = File(getApplication<Application>().cacheDir, "sample_tmp.pdf")
                withContext(Dispatchers.IO) {
                    PdfEngine.createSamplePdf(tmp)
                    tmp.copyTo(workingFile, overwrite = true)
                }
                openWorkingFile("AcroFree_Welcome_Guide.pdf", workingFile.absolutePath, isVault = false, resetState = true)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoading = false, statusMessage = "Startup error: ${t.message ?: "Error"}") }
            }
        }
    }

    fun openUri(uri: Uri, targetPage: Int = 0, targetZoom: Float = 1f, targetLiquid: Boolean = false, targetTheme: ReadingTheme = ReadingTheme.NORMAL) {
        hasLoadedAny = true
        loadJob?.cancel()
        renderJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                runCatching {
                    getApplication<Application>().contentResolver.takePersistableUriPermission(
                        uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val name = resolveFileName(uri) ?: "Document.pdf"
                val tmp = File(getApplication<Application>().cacheDir, "incoming_tmp.pdf")
                val copied = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tmp).use { output -> input.copyTo(output) }
                        true
                    } ?: false
                }
                if (!copied || tmp.length() == 0L) {
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Could not read selected PDF") }
                    return@launch
                }
                withContext(Dispatchers.IO) { tmp.copyTo(workingFile, overwrite = true) }
                val savedMatch = vaultHistory.getHistory(_uiState.value.isInMeMode).find { it.sourcePath == uri.toString() }
                val startPage = savedMatch?.lastPage ?: targetPage
                val startZoom = savedMatch?.zoom ?: targetZoom
                val startLiquid = savedMatch?.isLiquidMode ?: targetLiquid
                val startTheme = savedMatch?.readingTheme ?: targetTheme
                openWorkingFile(name, uri.toString(), isVault = false, resetState = true, startPage = startPage, startZoom = startZoom, startLiquid = startLiquid, startTheme = startTheme)
                showStatus("Opened $name" + if (startPage > 0) " at Page ${startPage + 1}" else "")
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoading = false, statusMessage = "Unable to open PDF: ${t.message ?: "Error"}") }
            }
        }
    }

    fun openVaultFile(filePath: String, startPage: Int = 0, startZoom: Float = 1f, startLiquid: Boolean = false, startTheme: ReadingTheme = ReadingTheme.NORMAL) {
        val f = File(filePath)
        if (!f.exists()) {
            showStatus("Vault file not found")
            return
        }
        hasLoadedAny = true
        loadJob?.cancel()
        renderJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            withContext(Dispatchers.IO) { f.copyTo(workingFile, overwrite = true) }
            val saved = vaultHistory.getHistory(true).find { it.sourcePath == filePath }
            openWorkingFile(
                name = f.name,
                sourcePath = filePath,
                isVault = true,
                resetState = true,
                startPage = saved?.lastPage ?: startPage,
                startZoom = saved?.zoom ?: startZoom,
                startLiquid = saved?.isLiquidMode ?: startLiquid,
                startTheme = saved?.readingTheme ?: startTheme
            )
        }
    }

    fun openHistoryEntry(entry: HistoryEntry) {
        if (entry.isVaultFile) {
            openVaultFile(entry.sourcePath, entry.lastPage, entry.zoom, entry.isLiquidMode, entry.readingTheme)
        } else if (entry.sourcePath.startsWith("content://") || entry.sourcePath.startsWith("file://")) {
            openUri(Uri.parse(entry.sourcePath), entry.lastPage, entry.zoom, entry.isLiquidMode, entry.readingTheme)
        } else if (File(entry.sourcePath).exists()) {
            openVaultFile(entry.sourcePath, entry.lastPage, entry.zoom, entry.isLiquidMode, entry.readingTheme)
        } else {
            showStatus("File permission expired — please reopen via Open")
        }
    }

    private suspend fun openWorkingFile(
        name: String,
        sourcePath: String,
        isVault: Boolean,
        resetState: Boolean,
        startPage: Int = 0,
        startZoom: Float = 1f,
        startLiquid: Boolean = false,
        startTheme: ReadingTheme = ReadingTheme.NORMAL
    ) {
        val count = withContext(Dispatchers.IO) { PdfEngine.getPageCount(workingFile) }
        val meta = withContext(Dispatchers.IO) { PdfEngine.readMetadata(workingFile) }
        if (resetState) {
            undoStack.clear()
            redoStack.clear()
        }
        val clampedPage = startPage.coerceIn(0, (count - 1).coerceAtLeast(0))
        _uiState.update { cur ->
            cur.copy(
                fileName = name,
                currentSourcePath = sourcePath,
                isCurrentVaultFile = isVault,
                fileSizeBytes = workingFile.length(),
                pageCount = count,
                currentPage = clampedPage,
                zoom = startZoom.coerceIn(0.75f, 4.0f),
                isLiquidMode = startLiquid,
                readingTheme = startTheme,
                isEditMode = false,
                activeTool = AnnotationTool.SELECT,
                selectedWordIndices = null,
                annotations = if (resetState) emptyList() else cur.annotations,
                pageRotations = if (resetState) emptyMap() else cur.pageRotations,
                bookmarks = if (resetState) listOf(BookmarkItem(title = "Page 1 - Start", pageIndex = 0)) else cur.bookmarks,
                watermark = if (resetState) null else cur.watermark,
                headerFooter = if (resetState) null else cur.headerFooter,
                metadata = meta,
                renderedPages = emptyMap(),
                thumbnails = emptyMap(),
                wordBoxesByPage = emptyMap(),
                suggestedOutlinesByPage = emptyMap(),
                extractedPagesText = emptyMap(),
                isLoading = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        persistCurrentHistory()
        renderAllBitmapsAndText()
    }

    private fun persistCurrentHistory() {
        val s = _uiState.value
        if (s.currentSourcePath.isBlank() || s.pageCount == 0) return
        val entry = HistoryEntry(
            name = s.fileName,
            sourcePath = s.currentSourcePath,
            isVaultFile = s.isCurrentVaultFile,
            lastPage = s.currentPage,
            zoom = s.zoom,
            isLiquidMode = s.isLiquidMode,
            readingTheme = s.readingTheme,
            timestamp = System.currentTimeMillis()
        )
        vaultHistory.saveHistoryEntry(s.isInMeMode, entry)
        _uiState.update {
            it.copy(
                normalHistory = vaultHistory.getHistory(false),
                meHistory = vaultHistory.getHistory(true)
            )
        }
    }

    private fun renderAllBitmapsAndText() {
        renderJob?.cancel()
        renderJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val count = _uiState.value.pageCount
                val rotations = _uiState.value.pageRotations
                val maxFullPages = minOf(count, 25)
                val allText = runCatching { PdfEngine.extractAllText(workingFile) }.getOrDefault(emptyList())

                for (i in 0 until count) {
                    ensureActive()
                    val rot = rotations[i] ?: 0
                    val bmp = if (i < maxFullPages) {
                        runCatching { PdfEngine.renderPageBitmap(workingFile, i, scale = 2.6f, extraRotation = rot) }.getOrNull()
                    } else null
                    val thumb = runCatching { PdfEngine.renderPageBitmap(workingFile, i, scale = 0.32f, extraRotation = rot) }.getOrNull()
                    val words = if (i < maxFullPages) {
                        runCatching { PdfEngine.extractWordBoxes(workingFile, i) }.getOrDefault(emptyList())
                    } else emptyList()
                    val outlines = PdfEngine.computeSuggestedOutlines(words)

                    _uiState.update { s ->
                        s.copy(
                            renderedPages = if (bmp != null) s.renderedPages + (i to bmp) else s.renderedPages,
                            thumbnails = if (thumb != null) s.thumbnails + (i to thumb) else s.thumbnails,
                            wordBoxesByPage = s.wordBoxesByPage + (i to words),
                            suggestedOutlinesByPage = s.suggestedOutlinesByPage + (i to outlines),
                            extractedPagesText = if (i < allText.size) s.extractedPagesText + (i to allText[i]) else s.extractedPagesText
                        )
                    }
                }
            } catch (_: Throwable) {}
        }
    }

    // --- Me Mode & Private Parallel Space ---
    fun setupVaultPinAndUnlock(pin: String) {
        lockManager.setVaultPin(pin)
        _uiState.update { it.copy(hasVaultPinConfigured = true) }
        unlockAndEnterMeMode()
    }

    fun unlockAndEnterMeMode() {
        val meHist = vaultHistory.getHistory(true)
        val vaultList = vaultHistory.getVaultFiles()
        _uiState.update {
            it.copy(
                isInMeMode = true,
                isMeUnlocked = true,
                isEditMode = false,
                meHistory = meHist,
                vaultFiles = vaultList,
                statusMessage = "Me Mode Vault unlocked"
            )
        }
        val lastPrivate = meHist.firstOrNull()
        if (lastPrivate != null) {
            openHistoryEntry(lastPrivate)
        } else if (vaultList.isNotEmpty()) {
            openVaultFile(vaultList.first().path)
        }
    }

    fun lockMeModeNow() {
        if (_uiState.value.isInMeMode || _uiState.value.isMeUnlocked) {
            persistCurrentHistory()
            _uiState.update {
                it.copy(
                    isInMeMode = false,
                    isMeUnlocked = false,
                    isEditMode = false,
                    statusMessage = "Me Mode Vault locked"
                )
            }
            val normalLast = vaultHistory.getHistory(false).firstOrNull()
            if (normalLast != null) {
                openHistoryEntry(normalLast)
            } else {
                loadSampleDocument()
            }
        }
    }

    fun importPdfToVault(uri: Uri) {
        viewModelScope.launch {
            val name = resolveFileName(uri) ?: "Private_Document.pdf"
            val savedFile = withContext(Dispatchers.IO) { vaultHistory.importUriToVault(uri, name) }
            if (savedFile != null) {
                _uiState.update { it.copy(vaultFiles = vaultHistory.getVaultFiles(), statusMessage = "Hidden in Private Vault: ${savedFile.name}") }
                openVaultFile(savedFile.absolutePath)
            } else {
                showStatus("Could not import file to Private Vault")
            }
        }
    }

    fun deleteFromVault(path: String) {
        vaultHistory.deleteVaultFile(path)
        _uiState.update { it.copy(vaultFiles = vaultHistory.getVaultFiles(), statusMessage = "Removed from Private Vault") }
    }

    fun updateOnlineAiSettings(enabled: Boolean, apiKey: String) {
        val updated = _uiState.value.meConfig.copy(isOnlineAiEnabled = enabled, geminiApiKey = apiKey.trim())
        vaultHistory.saveMeConfig(updated)
        _uiState.update {
            it.copy(
                meConfig = updated,
                isOnlineAiEnabled = enabled,
                geminiApiKey = apiKey.trim(),
                statusMessage = if (enabled) "Online Gemini AI enabled" else "Switched to 100% Offline AI"
            )
        }
    }

    fun updateMeConfig(cfg: MeModeConfig) {
        vaultHistory.saveMeConfig(cfg)
        _uiState.update { it.copy(meConfig = cfg, statusMessage = "Me Mode layout & theme saved") }
    }

    // --- Reader / Edit Mode & Security ---
    fun enterEditMode() {
        _uiState.update {
            it.copy(isEditMode = true, isLiquidMode = false, selectedWordIndices = null, statusMessage = "Edit Mode active")
        }
    }

    fun exitEditMode() {
        _uiState.update {
            it.copy(isEditMode = false, activeTool = AnnotationTool.SELECT, selectedAnnotationId = null, statusMessage = "Read-Only Safe Mode")
        }
    }

    fun setupEditPin(pin: String) {
        lockManager.setEditPin(pin)
        _uiState.update { it.copy(isEditLockEnabled = true, hasEditPinConfigured = true, statusMessage = "Edit & Save PIN enabled") }
    }

    fun disableEditLock() {
        lockManager.disableEditLock()
        _uiState.update { it.copy(isEditLockEnabled = false, statusMessage = "Edit & Save Lock disabled") }
    }

    // --- Liquid Mode & Word Selection ---
    fun toggleLiquidMode() {
        _uiState.update {
            val next = !it.isLiquidMode
            it.copy(isLiquidMode = next, isEditMode = if (next) false else it.isEditMode, selectedWordIndices = null)
        }
        persistCurrentHistory()
    }

    fun adjustLiquidFontSize(delta: Int) {
        _uiState.update { it.copy(liquidFontSize = (it.liquidFontSize + delta).coerceIn(12, 26)) }
    }

    fun toggleWordSelection(pageIndex: Int, wordIdx: Int) {
        _uiState.update { cur ->
            val currentSel = cur.selectedWordIndices
            val newSet = if (currentSel != null && currentSel.first == pageIndex) {
                val mutable = currentSel.second.toMutableSet()
                if (mutable.contains(wordIdx)) mutable.remove(wordIdx)
                else if (mutable.isNotEmpty()) {
                    for (k in minOf(mutable.min(), wordIdx)..maxOf(mutable.max(), wordIdx)) mutable.add(k)
                } else mutable.add(wordIdx)
                mutable
            } else setOf(wordIdx)
            cur.copy(selectedWordIndices = if (newSet.isEmpty()) null else pageIndex to newSet)
        }
    }

    fun clearWordSelection() = _uiState.update { it.copy(selectedWordIndices = null) }

    fun getSelectedText(): String {
        val sel = _uiState.value.selectedWordIndices ?: return ""
        val words = _uiState.value.wordBoxesByPage[sel.first] ?: return ""
        return sel.second.sorted().mapNotNull { words.getOrNull(it)?.text }.joinToString(" ")
    }

    // --- Smart Capture & Share ---
    fun openSmartCaptureForRegion(pageIndex: Int, normX: Float, normY: Float, normW: Float, normH: Float) {
        val bmp = _uiState.value.renderedPages[pageIndex] ?: return
        val cx = (normX * bmp.width).toInt().coerceIn(0, bmp.width - 10)
        val cy = (normY * bmp.height).toInt().coerceIn(0, bmp.height - 10)
        val cw = (normW * bmp.width).toInt().coerceIn(20, bmp.width - cx)
        val ch = (normH * bmp.height).toInt().coerceIn(20, bmp.height - cy)
        val cropped = Bitmap.createBitmap(bmp, cx, cy, cw, ch)
        val words = _uiState.value.wordBoxesByPage[pageIndex].orEmpty()
            .filter { w -> w.x + w.width >= normX && w.x <= normX + normW && w.y + w.height >= normY && w.y <= normY + normH }
            .joinToString(" ") { it.text }
            .ifBlank { _uiState.value.extractedPagesText[pageIndex].orEmpty().take(280) }
        _uiState.update {
            it.copy(activeCaptureDraft = CaptureDraft(pageIndex, cropped, words, PdfEngine.aiRedraftText(words, "summary")))
        }
    }

    fun redraftCaptureText(tone: String) {
        val draft = _uiState.value.activeCaptureDraft ?: return
        val online = _uiState.value.isOnlineAiEnabled
        val key = _uiState.value.geminiApiKey
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                if (online && key.isNotBlank()) PdfEngine.geminiRedraftText(key, draft.extractedText, tone)
                else PdfEngine.aiRedraftText(draft.extractedText, tone)
            }
            _uiState.update { it.copy(activeCaptureDraft = it.activeCaptureDraft?.copy(redraftedText = result)) }
        }
    }

    fun updateCaptureRedraftText(newText: String) {
        val draft = _uiState.value.activeCaptureDraft ?: return
        _uiState.update { it.copy(activeCaptureDraft = draft.copy(redraftedText = newText)) }
    }

    fun dismissCaptureDraft() {
        _uiState.update { it.copy(activeCaptureDraft = null) }
    }

    fun shareCaptureAsImage(context: Context) {
        val draft = _uiState.value.activeCaptureDraft ?: return
        val out = File(context.cacheDir, "acrofree_capture.png")
        FileOutputStream(out).use { draft.croppedBitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        PdfEngine.shareFile(context, out, "image/png", "Share Captured Image")
    }

    fun shareCaptureAsPdf(context: Context) {
        val draft = _uiState.value.activeCaptureDraft ?: return
        val out = File(context.cacheDir, "acrofree_capture.pdf")
        PdfEngine.buildSinglePagePdfFromBitmap(draft.croppedBitmap, out)
        PdfEngine.shareFile(context, out, "application/pdf", "Share Captured PDF")
    }

    // --- Photo / Camera -> PDF Workflow ---
    fun addPhotoDraftFromUri(uri: Uri) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } ?: return@launch
            val enhanced = withContext(Dispatchers.IO) { PdfEngine.enhanceDocumentPhoto(bytes) }
            val pageNum = _uiState.value.photoDrafts.size + 1
            val draft = PhotoPageDraft(
                originalBytes = bytes,
                enhancedBytes = enhanced,
                ocrText = withContext(Dispatchers.IO) { PdfEngine.recognizeTextOffline(enhanced) }.ifBlank { "Scanned Page $pageNum\nNo readable text detected in photo." }
            )
            val newChange = AiReviewChange(
                pageNumber = pageNum,
                title = "Page $pageNum: Whiten paper, sharpen ink & balance margins",
                originalPreview = "Original Camera/Gallery Photo (Untouched)",
                aiPreview = "AI Enhanced & Balanced Page $pageNum"
            )
            _uiState.update {
                it.copy(
                    photoDrafts = it.photoDrafts + draft,
                    aiReviewChanges = it.aiReviewChanges + newChange,
                    statusMessage = "Added Photo Page $pageNum"
                )
            }
        }
    }

    fun updatePhotoDraft(id: String, transform: (PhotoPageDraft) -> PhotoPageDraft) {
        _uiState.update { s -> s.copy(photoDrafts = s.photoDrafts.map { if (it.id == id) transform(it) else it }) }
    }

    fun setAiChangeKeep(pageNumber: Int, keepAi: Boolean) {
        _uiState.update { s ->
            s.copy(aiReviewChanges = s.aiReviewChanges.map { if (it.pageNumber == pageNumber) it.copy(keepAiRecommended = keepAi) else it })
        }
    }

    fun setAllAiChangesKeep(keepAi: Boolean) {
        _uiState.update { s ->
            s.copy(aiReviewChanges = s.aiReviewChanges.map { it.copy(keepAiRecommended = keepAi) })
        }
    }

    fun compilePhotoDraftsToPdf(choice: AiCompileChoice) {
        val drafts = _uiState.value.photoDrafts
        if (drafts.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val out = File(getApplication<Application>().cacheDir, "compiled_photos.pdf")
            withContext(Dispatchers.IO) {
                PdfEngine.buildPdfFromPhotoDrafts(drafts, _uiState.value.aiReviewChanges, choice, out)
                out.copyTo(workingFile, overwrite = true)
            }
            _uiState.update { it.copy(photoDrafts = emptyList(), aiReviewChanges = emptyList()) }
            openWorkingFile("Scanned_Document.pdf", workingFile.absolutePath, isVault = false, resetState = true)
            showStatus("Compiled ${drafts.size}-page PDF!")
        }
    }


    fun setPhotoFilter(id: String, filter: ScanColorFilter) {
        viewModelScope.launch {
            val target = _uiState.value.photoDrafts.find { it.id == id } ?: return@launch
            val filtered = withContext(Dispatchers.IO) { PdfEngine.applyScanFilter(target.originalBytes, filter) }
            updatePhotoDraft(id) {
                it.copy(
                    enhancedBytes = filtered,
                    colorFilter = filter,
                    useEnhanced = filter != ScanColorFilter.ORIGINAL,
                    canUndo = true
                )
            }
        }
    }

    fun compressCurrentPdfToUri(level: CompressionLevel, destUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val tempOut = File(getApplication<Application>().cacheDir, "compressed.pdf")
                withContext(Dispatchers.IO) {
                    PdfEngine.compressPdf(workingFile, level, tempOut)
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        FileInputStream(tempOut).use { inp -> inp.copyTo(out) }
                    }
                }
                val savedKb = tempOut.length() / 1024
                _uiState.update { it.copy(isLoading = false, statusMessage = "Compressed PDF saved ($savedKb KB)!") }
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoading = false, statusMessage = "Compress failed: ${t.message}") }
            }
        }
    }

    fun protectCurrentPdfToUri(password: String, destUri: Uri) {
        if (password.isBlank()) { showStatus("Enter a password"); return }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val tempOut = File(getApplication<Application>().cacheDir, "protected.pdf")
                withContext(Dispatchers.IO) {
                    PdfEngine.protectPdfWithPassword(workingFile, password, tempOut)
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        FileInputStream(tempOut).use { inp -> inp.copyTo(out) }
                    }
                }
                _uiState.update { it.copy(isLoading = false, statusMessage = "Password-protected PDF saved!") }
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoading = false, statusMessage = "Password export failed: ${t.message}") }
            }
        }
    }

    fun scanQrFromUri(uri: Uri) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } ?: return@launch
            val result = withContext(Dispatchers.IO) { PdfEngine.scanQrOrBarcodeOffline(bytes) }
            _uiState.update { it.copy(scannedQrResult = result) }
        }
    }

    fun dismissQrResult() {
        _uiState.update { it.copy(scannedQrResult = null) }
    }

    fun clearPhotoDrafts() {
        _uiState.update { it.copy(photoDrafts = emptyList(), aiReviewChanges = emptyList()) }
    }

    // --- Signature Photo Upload ---
    fun processSignaturePhotoUri(uri: Uri, inkArgb: Int) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } ?: return@launch
            val cleanPng = withContext(Dispatchers.IO) { PdfEngine.processSignaturePhoto(raw, inkArgb) }
            setPendingSignature(cleanPng)
        }
    }

    // --- Standard Viewer & Markup Controls ---
    fun setCurrentPage(pageIndex: Int) {
        val clamped = pageIndex.coerceIn(0, (_uiState.value.pageCount - 1).coerceAtLeast(0))
        _uiState.update { it.copy(currentPage = clamped) }
        persistCurrentHistory()
        if (!_uiState.value.renderedPages.containsKey(clamped)) {
            viewModelScope.launch(Dispatchers.IO) {
                val rot = _uiState.value.pageRotations[clamped] ?: 0
                val bmp = runCatching { PdfEngine.renderPageBitmap(workingFile, clamped, scale = 2.6f, extraRotation = rot) }.getOrNull()
                val words = runCatching { PdfEngine.extractWordBoxes(workingFile, clamped) }.getOrDefault(emptyList())
                _uiState.update { s ->
                    s.copy(
                        renderedPages = if (bmp != null) s.renderedPages + (clamped to bmp) else s.renderedPages,
                        wordBoxesByPage = s.wordBoxesByPage + (clamped to words),
                        suggestedOutlinesByPage = s.suggestedOutlinesByPage + (clamped to PdfEngine.computeSuggestedOutlines(words))
                    )
                }
            }
        }
    }

    fun setZoom(zoom: Float) {
        _uiState.update { it.copy(zoom = zoom.coerceIn(0.75f, 4.0f)) }
        persistCurrentHistory()
    }
    fun zoomIn() = setZoom(_uiState.value.zoom + 0.35f)
    fun zoomOut() = setZoom(_uiState.value.zoom - 0.35f)
    fun resetZoom() = setZoom(1.0f)

    fun cycleReadingTheme() {
        _uiState.update {
            val next = when (it.readingTheme) {
                ReadingTheme.NORMAL -> ReadingTheme.DARK
                ReadingTheme.DARK -> ReadingTheme.SEPIA
                ReadingTheme.SEPIA -> ReadingTheme.NORMAL
            }
            it.copy(readingTheme = next, statusMessage = "Reading mode: ${next.name}")
        }
        persistCurrentHistory()
    }

    fun rotateCurrentPage() {
        val page = _uiState.value.currentPage
        val nextRot = ((_uiState.value.pageRotations[page] ?: 0) + 90) % 360
        _uiState.update { it.copy(pageRotations = it.pageRotations + (page to nextRot)) }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val bmp = PdfEngine.renderPageBitmap(workingFile, page, scale = 2.6f, extraRotation = nextRot)
                val thumb = PdfEngine.renderPageBitmap(workingFile, page, scale = 0.32f, extraRotation = nextRot)
                _uiState.update { s -> s.copy(renderedPages = s.renderedPages + (page to bmp), thumbnails = s.thumbnails + (page to thumb)) }
            }
        }
    }

    fun setActiveTool(tool: AnnotationTool) = _uiState.update { it.copy(activeTool = tool, selectedAnnotationId = null) }
    fun setActiveColor(argb: Int) = _uiState.update { it.copy(activeColorArgb = argb) }
    fun setPendingStamp(text: String, colorArgb: Int) = _uiState.update {
        it.copy(activeTool = AnnotationTool.STAMP, pendingStampText = text, pendingStampColor = colorArgb, statusMessage = "Tap page to place '$text' stamp")
    }
    fun setPendingSignature(pngBytes: ByteArray) = _uiState.update {
        it.copy(activeTool = AnnotationTool.SIGNATURE, pendingSignatureBytes = pngBytes, statusMessage = "Tap page to place signature")
    }

    fun addAnnotation(annot: PdfAnnotation) {
        undoStack.addLast(_uiState.value.annotations)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
        _uiState.update { it.copy(annotations = it.annotations + annot, canUndo = true, canRedo = false) }
    }

    fun deleteAnnotation(id: String) {
        undoStack.addLast(_uiState.value.annotations)
        redoStack.clear()
        _uiState.update { it.copy(annotations = it.annotations.filterNot { a -> a.id == id }, selectedAnnotationId = null, canUndo = true, canRedo = false) }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(_uiState.value.annotations)
        _uiState.update { it.copy(annotations = undoStack.removeLast(), canUndo = undoStack.isNotEmpty(), canRedo = true) }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(_uiState.value.annotations)
        _uiState.update { it.copy(annotations = redoStack.removeLast(), canUndo = true, canRedo = redoStack.isNotEmpty()) }
    }

    fun addBookmark(title: String) {
        val page = _uiState.value.currentPage
        _uiState.update { it.copy(bookmarks = it.bookmarks + BookmarkItem(title = title.ifBlank { "Page ${page + 1}" }, pageIndex = page), statusMessage = "Bookmark added") }
    }

    fun applyWatermark(config: WatermarkConfig?) = _uiState.update { it.copy(watermark = config, statusMessage = if (config != null) "Watermark applied" else "Watermark removed") }
    fun applyHeaderFooter(config: HeaderFooterConfig?) = _uiState.update { it.copy(headerFooter = config, statusMessage = if (config != null) "Header & page numbers applied" else "Cleared") }
    fun updateMetadata(meta: PdfMetadata) = _uiState.update { it.copy(metadata = meta, statusMessage = "Metadata updated") }

    fun search(query: String) {
        viewModelScope.launch {
            try {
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
            } catch (t: Throwable) { showStatus("Search failed: ${t.message ?: "Error"}") }
        }
    }

    fun stepSearch(delta: Int) {
        val matches = _uiState.value.searchMatches
        if (matches.isEmpty()) return
        val next = (_uiState.value.currentSearchIndex + delta + matches.size) % matches.size
        _uiState.update { it.copy(currentSearchIndex = next, currentPage = matches[next].pageIndex) }
    }

    fun speakText(text: String) {
        if (text.isBlank()) return
        runCatching {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "acrofree_sel_tts")
            _uiState.update { it.copy(isSpeaking = true, statusMessage = "Reading selected text aloud...") }
        }
    }

    fun toggleReadAloud() {
        if (_uiState.value.isSpeaking) {
            runCatching { tts?.stop() }
            _uiState.update { it.copy(isSpeaking = false, statusMessage = "Stopped reading aloud") }
            return
        }
        viewModelScope.launch {
            val page = _uiState.value.currentPage
            val txt = _uiState.value.extractedPagesText[page]
                ?: withContext(Dispatchers.IO) { PdfEngine.extractAllText(workingFile).getOrNull(page).orEmpty() }
            if (txt.isBlank()) showStatus("No readable text on Page ${page + 1}")
            else {
                tts?.speak(txt, TextToSpeech.QUEUE_FLUSH, null, "acrofree_tts")
                _uiState.update { it.copy(isSpeaking = true, statusMessage = "Reading Page ${page + 1} aloud...") }
            }
        }
    }

    fun transformExtractedText(rawText: String, action: String, roleContext: String, onResult: (String) -> Unit) {
        val online = _uiState.value.isOnlineAiEnabled
        val key = _uiState.value.geminiApiKey
        viewModelScope.launch {
            val out = withContext(Dispatchers.IO) {
                PdfEngine.aiTransformText(rawText, action, roleContext, online, key)
            }
            onResult(out)
        }
    }

    fun extractAllTextAsync(onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val pages = withContext(Dispatchers.IO) { PdfEngine.extractAllText(workingFile) }
                onResult(pages.mapIndexed { idx, s -> "--- PAGE ${idx + 1} ---\n$s" }.joinToString("\n\n"))
            } catch (t: Throwable) { showStatus("Text extraction failed: ${t.message ?: "Error"}") }
        }
    }

    fun saveEditedPdfToUri(destUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val state = _uiState.value
                val tempOut = File(getApplication<Application>().cacheDir, "export_edited.pdf")
                withContext(Dispatchers.IO) {
                    PdfEngine.saveEditedPdf(workingFile, tempOut, state.annotations, state.pageRotations, state.watermark, state.headerFooter, state.metadata)
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        FileInputStream(tempOut).use { inp -> inp.copyTo(out) }
                    }
                }
                _uiState.update { it.copy(isLoading = false, statusMessage = "Saved edited PDF successfully!") }
            } catch (t: Throwable) { _uiState.update { it.copy(isLoading = false, statusMessage = "Save failed: ${t.message ?: "Error"}") } }
        }
    }

    fun mergeWithUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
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
                openWorkingFile("Merged_Document.pdf", workingFile.absolutePath, isVault = false, resetState = true)
                showStatus("Merged ${tempFiles.size} PDFs!")
            } catch (t: Throwable) { _uiState.update { it.copy(isLoading = false, statusMessage = "Merge failed: ${t.message ?: "Error"}") } }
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
                if (start != null && end != null) for (p in start.coerceAtLeast(1)..end.coerceAtMost(total)) indices.add(p - 1)
            } else trimmed.toIntOrNull()?.let { p -> if (p in 1..total) indices.add(p - 1) }
        }
        if (indices.isEmpty()) { showStatus("Enter a valid page range (e.g. 1-2, 4)"); return }
        viewModelScope.launch {
            try {
                val tempOut = File(getApplication<Application>().cacheDir, "split_out.pdf")
                withContext(Dispatchers.IO) {
                    PdfEngine.splitPdf(workingFile, indices, tempOut)
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        FileInputStream(tempOut).use { inp -> inp.copyTo(out) }
                    }
                }
                showStatus("Extracted ${indices.distinct().size} page(s)!")
            } catch (t: Throwable) { showStatus("Split failed: ${t.message ?: "Error"}") }
        }
    }

    fun applyOrganizePages(plan: List<OrganizePageItem>) {
        if (plan.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val tempOut = File(getApplication<Application>().cacheDir, "organized_out.pdf")
                withContext(Dispatchers.IO) {
                    PdfEngine.organizePages(workingFile, plan, tempOut)
                    tempOut.copyTo(workingFile, overwrite = true)
                }
                openWorkingFile(_uiState.value.fileName, workingFile.absolutePath, _uiState.value.isCurrentVaultFile, resetState = true)
                showStatus("Page organization applied!")
            } catch (t: Throwable) { _uiState.update { it.copy(isLoading = false, statusMessage = "Organize failed: ${t.message ?: "Error"}") } }
        }
    }

    fun exportCurrentPagePng(destUri: Uri) {
        viewModelScope.launch {
            try {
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
            } catch (t: Throwable) { showStatus("Export PNG failed: ${t.message ?: "Error"}") }
        }
    }

    fun printDocument(context: Context) {
        runCatching {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val jobName = _uiState.value.fileName
            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(oldA: PrintAttributes?, newA: PrintAttributes?, cs: CancellationSignal?, cb: LayoutResultCallback?, ex: android.os.Bundle?) {
                    if (cs?.isCanceled == true) { cb?.onLayoutCancelled(); return }
                    cb?.onLayoutFinished(PrintDocumentInfo.Builder(jobName).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(_uiState.value.pageCount).build(), true)
                }
                override fun onWrite(pages: Array<out PageRange>?, dest: ParcelFileDescriptor?, cs: CancellationSignal?, cb: WriteResultCallback?) {
                    try {
                        FileInputStream(workingFile).use { inp -> FileOutputStream(dest?.fileDescriptor).use { out -> inp.copyTo(out) } }
                        cb?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) { cb?.onWriteFailed(e.message) }
                }
            }
            printManager.print(jobName, adapter, null)
        }.onFailure { showStatus("Print failed: ${it.message}") }
    }
    fun shareCurrentPdf(context: Context) {
        viewModelScope.launch {
            val out = File(context.cacheDir, _uiState.value.fileName.ifBlank { "Document.pdf" })
            withContext(Dispatchers.IO) {
                val state = _uiState.value
                if (state.annotations.isNotEmpty() || state.watermark != null || state.headerFooter != null || state.pageRotations.isNotEmpty()) {
                    PdfEngine.saveEditedPdf(workingFile, out, state.annotations, state.pageRotations, state.watermark, state.headerFooter, state.metadata)
                } else {
                    workingFile.copyTo(out, overwrite = true)
                }
            }
            PdfEngine.shareFile(context, out, "application/pdf", "Share PDF via")
        }
    }

    fun shareCompressedPdf(context: Context, level: CompressionLevel = CompressionLevel.MEDIUM) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val out = File(context.cacheDir, _uiState.value.fileName.removeSuffix(".pdf") + "_compressed.pdf")
            withContext(Dispatchers.IO) { PdfEngine.compressPdf(workingFile, level, out) }
            _uiState.update { it.copy(isLoading = false) }
            PdfEngine.shareFile(context, out, "application/pdf", "Share Compressed PDF via")
        }
    }

    fun shareProtectedPdf(context: Context, password: String) {
        if (password.isBlank()) { showStatus("Enter a password"); return }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val out = File(context.cacheDir, _uiState.value.fileName.removeSuffix(".pdf") + "_protected.pdf")
            withContext(Dispatchers.IO) { PdfEngine.protectPdfWithPassword(workingFile, password, out) }
            _uiState.update { it.copy(isLoading = false) }
            PdfEngine.shareFile(context, out, "application/pdf", "Share Password-Protected PDF via")
        }
    }

    fun shareCurrentPageAsPng(context: Context) {
        viewModelScope.launch {
            val page = _uiState.value.currentPage
            val rot = _uiState.value.pageRotations[page] ?: 0
            val out = File(context.cacheDir, "page_${page + 1}.png")
            withContext(Dispatchers.IO) { PdfEngine.exportPageAsPng(workingFile, page, rot, out) }
            PdfEngine.shareFile(context, out, "image/png", "Share Page ${page + 1} as Image")
        }
    }

    fun shareCurrentPageText(context: Context) {
        viewModelScope.launch {
            val page = _uiState.value.currentPage
            val txt = _uiState.value.extractedPagesText[page]
                ?: withContext(Dispatchers.IO) { PdfEngine.extractAllText(workingFile).getOrNull(page).orEmpty() }
            if (txt.isBlank()) showStatus("No readable text on Page ${page + 1}")
            else PdfEngine.shareText(context, txt, "Share Page Text via")
        }
    }

    fun showStatus(msg: String?) { _uiState.update { it.copy(statusMessage = msg) } }

    private fun resolveFileName(uri: Uri): String? = runCatching {
        getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        uri.lastPathSegment
    }.getOrNull()

    override fun onCleared() {
        runCatching { tts?.shutdown() }
        super.onCleared()
    }
}
