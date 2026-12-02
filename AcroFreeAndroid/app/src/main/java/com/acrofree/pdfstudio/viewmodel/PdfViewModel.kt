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
            vaultFiles = vaultHistory.getVaultFiles(),
            savedSignatures = vaultHistory.loadSavedSignatures(),
            openTabs = vaultHistory.loadOpenTabs().first,
            activeTabId = vaultHistory.loadOpenTabs().second,
            readerBrightness = vaultHistory.loadMeConfig().savedBrightness,
            blueLightFilter = vaultHistory.loadMeConfig().savedBlueLight
        )
    )
    val uiState: StateFlow<PdfUiState> = _uiState.asStateFlow()

    private var workingFile: File = File(application.cacheDir, "current_working.pdf")
    private val pendingEncryptedFile: File get() = File(getApplication<Application>().cacheDir, "doccraft_locked_incoming.pdf")
    private var pendingEncryptedName: String = "Document.pdf"
    private var pendingEncryptedSourcePath: String = ""
    private var pendingEncryptedIsVault: Boolean = false
    private val undoStack = ArrayDeque<List<PdfAnnotation>>()
    private val redoStack = ArrayDeque<List<PdfAnnotation>>()
    private var tts: TextToSpeech? = null
    private var loadJob: Job? = null
    private var renderJob: Job? = null
    private var translateJob: Job? = null
    private var hasLoadedAny = false

    init {
        runCatching {
            tts = TextToSpeech(application) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    runCatching {
                        tts?.language = Locale.getDefault()
                        tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {}
                            override fun onError(utteranceId: String?) {
                                _uiState.update { it.copy(isSpeaking = false, isPreparingTts = false) }
                            }
                            override fun onDone(utteranceId: String?) {
                                if (utteranceId == "doccraft_page_tts") {
                                    val st = _uiState.value
                                    if (st.isSpeaking && st.ttsAutoAdvance && st.currentPage + 1 < st.pageCount) {
                                        val nextPg = st.currentPage + 1
                                        viewModelScope.launch {
                                            setCurrentPage(nextPg)
                                            speakPageWithOptions(nextPg)
                                        }
                                    } else {
                                        _uiState.update { it.copy(isSpeaking = false) }
                                    }
                                }
                            }
                        })
                    }
                }
            }
        }
        refreshDownloadedLanguagePacks()
    }

    fun loadSampleIfEmpty() {
        if (hasLoadedAny) return
        val tabs = _uiState.value.openTabs
        val target = tabs.find { it.id == _uiState.value.activeTabId } ?: tabs.lastOrNull()
        if (target != null && File(target.cacheFilePath).exists()) {
            hasLoadedAny = true
            switchTab(target.id)
        } else {
            loadSampleDocument()
        }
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
                openWorkingFile("DocCraft_Welcome_Guide.pdf", workingFile.absolutePath, isVault = false, resetState = true)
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
                val lowerName = name.lowercase()
                val isConverted = lowerName.endsWith(".epub") || lowerName.endsWith(".txt")
                if (!isConverted) {
                    val encrypted = withContext(Dispatchers.IO) { PdfEngine.isPdfEncrypted(tmp) }
                    if (encrypted) {
                        withContext(Dispatchers.IO) { tmp.copyTo(pendingEncryptedFile, overwrite = true) }
                        pendingEncryptedName = name
                        pendingEncryptedSourcePath = uri.toString()
                        pendingEncryptedIsVault = false
                        _uiState.update { it.copy(isLoading = false, pendingPasswordFileName = name, pendingPasswordError = null) }
                        return@launch
                    }
                }
                withContext(Dispatchers.IO) {
                    if (isConverted) {
                        val rawBytes = tmp.readBytes()
                        PdfEngine.convertTextOrEpubToPdf(rawBytes, isEpub = lowerName.endsWith(".epub"), destFile = workingFile)
                    } else {
                        tmp.copyTo(workingFile, overwrite = true)
                    }
                }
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
            val encrypted = withContext(Dispatchers.IO) { PdfEngine.isPdfEncrypted(f) }
            if (encrypted) {
                withContext(Dispatchers.IO) { f.copyTo(pendingEncryptedFile, overwrite = true) }
                pendingEncryptedName = f.name
                pendingEncryptedSourcePath = filePath
                pendingEncryptedIsVault = true
                _uiState.update { it.copy(isLoading = false, pendingPasswordFileName = f.name, pendingPasswordError = null) }
                return@launch
            }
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
        val forms = withContext(Dispatchers.IO) { PdfEngine.extractFormFields(workingFile) }
        if (resetState) {
            undoStack.clear()
            redoStack.clear()
        }
        val clampedPage = startPage.coerceIn(0, (count - 1).coerceAtLeast(0))
        val initialBookmarks = if (resetState) {
            withContext(Dispatchers.IO) { PdfEngine.extractTableOfContents(workingFile) }
                .ifEmpty { listOf(BookmarkItem(title = "Page 1 - Start", pageIndex = 0)) }
        } else null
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
                bookmarks = initialBookmarks ?: cur.bookmarks,
                watermark = if (resetState) null else cur.watermark,
                headerFooter = if (resetState) null else cur.headerFooter,
                metadata = meta,
                formFields = forms,
                renderedPages = emptyMap(),
                thumbnails = emptyMap(),
                wordBoxesByPage = emptyMap(),
                suggestedOutlinesByPage = emptyMap(),
                extractedPagesText = emptyMap(),
                translatedPages = emptyMap(),
                isTranslateReaderMode = false,
                isTranslatingPage = false,
                translateError = null,
                isLoading = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        val tabFile = File(getApplication<Application>().cacheDir, "tab_${name.hashCode()}.pdf")
        withContext(Dispatchers.IO) { workingFile.copyTo(tabFile, overwrite = true) }
        val existingTab = _uiState.value.openTabs.find { it.sourcePath == sourcePath && it.fileName == name }
        val activeId = existingTab?.id ?: java.util.UUID.randomUUID().toString()
        val newTab = PdfTabSession(
            id = activeId,
            fileName = name,
            cacheFilePath = tabFile.absolutePath,
            sourcePath = sourcePath,
            isVaultFile = isVault,
            currentPage = clampedPage,
            zoom = startZoom,
            isLiquidMode = startLiquid
        )
        _uiState.update { cur ->
            val updatedTabs = if (existingTab != null) {
                cur.openTabs.map { if (it.id == activeId) newTab else it }
            } else {
                (cur.openTabs + newTab).takeLast(8)
            }
            vaultHistory.saveOpenTabs(updatedTabs, activeId)
            cur.copy(openTabs = updatedTabs, activeTabId = activeId)
        }
        persistCurrentHistory()
        renderWindowAroundPage(clampedPage)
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

    private fun renderWindowAroundPage(centerPage: Int) {
        renderJob?.cancel()
        renderJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val count = _uiState.value.pageCount
                val rotations = _uiState.value.pageRotations
                val startIdx = (centerPage - 2).coerceAtLeast(0)
                val endIdx = (centerPage + 3).coerceAtMost(count - 1)

                for (i in startIdx..endIdx) {
                    ensureActive()
                    if (!_uiState.value.renderedPages.containsKey(i)) {
                        val rot = rotations[i] ?: 0
                        val bmp = runCatching { PdfEngine.renderPageBitmap(workingFile, i, scale = 2.6f, extraRotation = rot) }.getOrNull()
                        val words = runCatching { PdfEngine.extractWordBoxes(workingFile, i) }.getOrDefault(emptyList())
                        val outlines = PdfEngine.computeSuggestedOutlines(words)
                        val pageText = words.joinToString(" ") { it.text }
                        _uiState.update { s ->
                            val trimmed = s.renderedPages.filterKeys { kotlin.math.abs(it - centerPage) <= 3 }
                            s.copy(
                                renderedPages = if (bmp != null) trimmed + (i to bmp) else trimmed,
                                wordBoxesByPage = s.wordBoxesByPage + (i to words),
                                suggestedOutlinesByPage = s.suggestedOutlinesByPage + (i to outlines),
                                extractedPagesText = if (pageText.isNotBlank()) s.extractedPagesText + (i to pageText) else s.extractedPagesText
                            )
                        }
                    }
                }
                // Lazy thumbnails (up to first 40 pages)
                val thumbLimit = minOf(count, 40)
                for (i in 0 until thumbLimit) {
                    ensureActive()
                    if (!_uiState.value.thumbnails.containsKey(i)) {
                        val rot = rotations[i] ?: 0
                        val thumb = runCatching { PdfEngine.renderPageBitmap(workingFile, i, scale = 0.32f, extraRotation = rot) }.getOrNull()
                        if (thumb != null) _uiState.update { s -> s.copy(thumbnails = s.thumbnails + (i to thumb)) }
                    }
                }
            } catch (_: Throwable) {}
        }
    }

    fun switchTab(tabId: String) {
        val tab = _uiState.value.openTabs.find { it.id == tabId } ?: return
        val f = File(tab.cacheFilePath)
        if (!f.exists()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { f.copyTo(workingFile, overwrite = true) }
            openWorkingFile(tab.fileName, tab.sourcePath, tab.isVaultFile, resetState = true, startPage = tab.currentPage, startZoom = tab.zoom, startLiquid = tab.isLiquidMode)
        }
    }

    fun closeTab(tabId: String) {
        val remaining = _uiState.value.openTabs.filterNot { it.id == tabId }
        _uiState.update {
            vaultHistory.saveOpenTabs(remaining, it.activeTabId)
            it.copy(openTabs = remaining)
        }
        if (_uiState.value.activeTabId == tabId && remaining.isNotEmpty()) {
            switchTab(remaining.last().id)
        }
    }

    fun toggleAutoScroll() {
        _uiState.update { it.copy(isAutoScrolling = !it.isAutoScrolling) }
    }

    fun cycleAutoScrollSpeed() {
        _uiState.update {
            val next = when (it.autoScrollSpeed) {
                1.0f -> 1.5f
                1.5f -> 2.0f
                else -> 1.0f
            }
            it.copy(autoScrollSpeed = next, statusMessage = "Auto-Scroll speed: ${next}x")
        }
    }

    fun backupVaultToUri(destUri: Uri) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                    PdfEngine.exportVaultZip(vaultHistory.getVaultDir(), out)
                }
            }
            showStatus("BOSS Mode Vault backed up!")
        }
    }

    // --- Me Mode & Private Parallel Space ---
    fun setupVaultPinAndUnlock(pin: String) {
        lockManager.setVaultPin(pin)
        _uiState.update { it.copy(hasVaultPinConfigured = true) }
        unlockAndEnterMeMode()
    }

    fun unlockAndEnterMeMode() {
        runCatching {
            val meHist = vaultHistory.getHistory(true)
            val vaultList = vaultHistory.getVaultFiles()
            _uiState.update {
                it.copy(
                    isInMeMode = true,
                    isMeUnlocked = true,
                    isEditMode = false,
                    meHistory = meHist,
                    vaultFiles = vaultList,
                    statusMessage = "BOSS Mode Vault unlocked"
                )
            }
            val lastBoss = vaultHistory.loadLastBossVaultSession()
            if (lastBoss != null && File(lastBoss.first).exists()) {
                openVaultFile(lastBoss.first, startPage = lastBoss.second)
            }
        }.onFailure {
            showStatus("Vault ready")
        }
    }

    fun lockMeModeNow() {
        runCatching {
            if (_uiState.value.isInMeMode || _uiState.value.isMeUnlocked) {
                val cur = _uiState.value
                if (cur.isCurrentVaultFile && cur.currentSourcePath.isNotBlank() && File(cur.currentSourcePath).exists()) {
                    vaultHistory.saveLastBossVaultSession(cur.currentSourcePath, cur.currentPage)
                }
                persistCurrentHistory()
                _uiState.update {
                    it.copy(
                        isInMeMode = false,
                        isMeUnlocked = false,
                        isEditMode = false,
                        statusMessage = "BOSS Mode Vault locked"
                    )
                }
                val normalLast = vaultHistory.getHistory(false).firstOrNull()
                if (normalLast != null && (normalLast.isVaultFile || File(normalLast.sourcePath).exists())) {
                    openHistoryEntry(normalLast)
                } else {
                    loadSampleDocument()
                }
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

    fun testGeminiApiKey(apiKey: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { PdfEngine.testGeminiConnection(apiKey) }
            res.fold(
                onSuccess = { reply ->
                    updateOnlineAiSettings(true, apiKey.trim())
                    onResult(true, reply)
                },
                onFailure = { err ->
                    onResult(false, err.message ?: "Connection failed")
                }
            )
        }
    }

    fun openCurrentPdfInGeminiApp(context: Context) {
        viewModelScope.launch {
            val out = File(context.cacheDir, sanitizePdfName(null, _uiState.value.fileName.ifBlank { "Document.pdf" }))
            withContext(Dispatchers.IO) { workingFile.copyTo(out, overwrite = true) }
            PdfEngine.sendPdfToGeminiApp(context, out)
            showStatus("Opening PDF in Google Gemini...")
        }
    }

    fun openGeminiWebWithPdfText(context: Context) {
        viewModelScope.launch {
            val page = _uiState.value.currentPage
            val txt = withContext(Dispatchers.IO) {
                val all = runCatching { PdfEngine.extractAllText(workingFile).joinToString("\n\n") }.getOrDefault("")
                if (all.isNotBlank()) all else PdfEngine.extractTextWithAiFallback(workingFile, page)
            }
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("DocCraft PDF", "Analyze and summarize this PDF:\n\n${txt.take(15000)}"))
            showStatus("PDF text copied! Paste directly into Google Gemini")
            runCatching {
                context.startActivity(
                    android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://gemini.google.com/app"))
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    fun askGeminiAboutPdf(question: String, onResult: (String) -> Unit) {
        val st = _uiState.value
        val key = st.geminiApiKey.replace(Regex("[\\s\"']"), "")
        viewModelScope.launch {
            val page = st.currentPage
            val pdfText = withContext(Dispatchers.IO) {
                val all = runCatching { PdfEngine.extractAllText(workingFile).joinToString("\n\n") }.getOrDefault("")
                if (all.isNotBlank()) all else PdfEngine.extractTextWithAiFallback(workingFile, page)
            }
            if (st.isOnlineAiEnabled && key.length >= 10) {
                val res = withContext(Dispatchers.IO) { PdfEngine.askGemini(key, pdfText, question) }
                res.fold(
                    onSuccess = { onResult(it) },
                    onFailure = { err ->
                        val fallback = withContext(Dispatchers.IO) { PdfEngine.offlineSmartAiAnswer(pdfText, question) }
                        onResult("Online Gemini unreachable (${err.message ?: "offline"}) — Built-in AI answer:\n\n$fallback")
                    }
                )
            } else {
                val ans = withContext(Dispatchers.IO) { PdfEngine.offlineSmartAiAnswer(pdfText, question) }
                onResult(ans)
            }
        }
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

    fun toggleSmartCaptureSuggestions() {
        val cur = _uiState.value.meConfig
        val updated = cur.copy(showVirtualOutlines = !cur.showVirtualOutlines)
        vaultHistory.saveMeConfig(updated)
        _uiState.update {
            it.copy(
                meConfig = updated,
                statusMessage = if (updated.showVirtualOutlines) "Smart Capture Suggestions ON" else "Smart Capture Suggestions OFF"
            )
        }
    }

    fun updateMeConfig(cfg: MeModeConfig) {
        vaultHistory.saveMeConfig(cfg)
        _uiState.update { it.copy(meConfig = cfg, statusMessage = "BOSS Mode theme & wallpaper saved") }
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
    // --- Offline Language Pack Manager & PDF Translator ---
    fun refreshDownloadedLanguagePacks() {
        viewModelScope.launch {
            val codes = withContext(Dispatchers.IO) { PdfEngine.getDownloadedLanguageCodes() }
            _uiState.update { it.copy(downloadedLanguageCodes = codes) }
        }
    }

    fun downloadLanguagePack(lang: AppTranslateLanguage) {
        if (_uiState.value.downloadingLanguageCodes.contains(lang.bcp47)) return
        viewModelScope.launch {
            _uiState.update { it.copy(downloadingLanguageCodes = it.downloadingLanguageCodes + lang.bcp47) }
            val res = withContext(Dispatchers.IO) { PdfEngine.downloadLanguagePack(lang.bcp47) }
            val codes = withContext(Dispatchers.IO) { PdfEngine.getDownloadedLanguageCodes() }
            _uiState.update {
                it.copy(
                    downloadedLanguageCodes = codes,
                    downloadingLanguageCodes = it.downloadingLanguageCodes - lang.bcp47,
                    statusMessage = if (res.isSuccess) "${lang.displayName} offline pack ready!" else "Download failed: ${res.exceptionOrNull()?.message ?: "Check internet"}"
                )
            }
        }
    }

    fun deleteLanguagePack(lang: AppTranslateLanguage) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { PdfEngine.deleteLanguagePack(lang.bcp47) }
            val codes = withContext(Dispatchers.IO) { PdfEngine.getDownloadedLanguageCodes() }
            _uiState.update {
                it.copy(
                    downloadedLanguageCodes = codes,
                    statusMessage = "Removed ${lang.displayName} pack"
                )
            }
        }
    }

    fun downloadAllLanguagePacks() {
        viewModelScope.launch {
            val allLangs = AppTranslateLanguage.entries
            val needed = allLangs.filter { !_uiState.value.downloadedLanguageCodes.contains(it.bcp47) }
            if (needed.isEmpty()) {
                showStatus("All 8 offline language packs are already installed!")
                return@launch
            }
            showStatus("Downloading ${needed.size} offline language pack(s)...")
            for (lang in needed) {
                _uiState.update { it.copy(downloadingLanguageCodes = it.downloadingLanguageCodes + lang.bcp47) }
                withContext(Dispatchers.IO) { PdfEngine.downloadLanguagePack(lang.bcp47) }
                val codes = withContext(Dispatchers.IO) { PdfEngine.getDownloadedLanguageCodes() }
                _uiState.update {
                    it.copy(
                        downloadedLanguageCodes = codes,
                        downloadingLanguageCodes = it.downloadingLanguageCodes - lang.bcp47
                    )
                }
            }
            showStatus("Offline language packs download finished!")
        }
    }

    // --- PDF Translator & Direct Translated Reader ---
    fun openTranslatedReader(source: AppTranslateLanguage, target: AppTranslateLanguage) {
        val prev = _uiState.value
        val pairChanged = prev.translateSourceLang != source || prev.translateTargetLang != target
        _uiState.update {
            it.copy(
                isTranslateReaderMode = true,
                isLiquidMode = false,
                isEditMode = false,
                selectedWordIndices = null,
                translateSourceLang = source,
                translateTargetLang = target,
                translatedPages = if (pairChanged) emptyMap() else it.translatedPages,
                translateError = null
            )
        }
        translateCurrentPage(_uiState.value.currentPage)
    }

    fun exitTranslatedReader() {
        translateJob?.cancel()
        if (_uiState.value.isSpeaking) {
            runCatching { tts?.stop() }
        }
        _uiState.update {
            it.copy(
                isTranslateReaderMode = false,
                isTranslatingPage = false,
                translateError = null,
                isSpeaking = false
            )
        }
    }

    fun swapTranslationLanguages() {
        val s = _uiState.value
        openTranslatedReader(s.translateTargetLang, s.translateSourceLang)
    }

    fun translateCurrentPage(pageIndex: Int = _uiState.value.currentPage, forceRefresh: Boolean = false) {
        val state = _uiState.value
        if (!forceRefresh && !state.translatedPages[pageIndex].isNullOrBlank()) return
        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            _uiState.update { it.copy(isTranslatingPage = true, translateError = null) }
            val rawText = state.extractedPagesText[pageIndex]?.takeIf { it.isNotBlank() }
                ?: withContext(Dispatchers.IO) { PdfEngine.extractTextWithAiFallback(workingFile, pageIndex) }
            if (rawText.isNotBlank()) {
                _uiState.update { s -> s.copy(extractedPagesText = s.extractedPagesText + (pageIndex to rawText)) }
            }
            if (rawText.isBlank()) {
                _uiState.update {
                    it.copy(
                        isTranslatingPage = false,
                        translatedPages = it.translatedPages + (pageIndex to "No readable text found on Page ${pageIndex + 1}.")
                    )
                }
                return@launch
            }
            val src = _uiState.value.translateSourceLang
            val dst = _uiState.value.translateTargetLang
            val result = withContext(Dispatchers.IO) {
                PdfEngine.translateTextOnDevice(rawText, src.bcp47, dst.bcp47)
            }
            result.onSuccess { translated ->
                val codes = withContext(Dispatchers.IO) { PdfEngine.getDownloadedLanguageCodes() }
                _uiState.update { s ->
                    s.copy(
                        isTranslatingPage = false,
                        translateError = null,
                        translatedPages = s.translatedPages + (pageIndex to translated),
                        downloadedLanguageCodes = codes
                    )
                }
            }.onFailure { err ->
                _uiState.update { s ->
                    s.copy(
                        isTranslatingPage = false,
                        translateError = err.message ?: "Translation failed. Connect to internet once to download the ${dst.displayName} language pack."
                    )
                }
            }
        }
    }

    fun ensureLiquidTextForPage(page: Int) {
        if (_uiState.value.extractedPagesText[page].isNullOrBlank()) {
            viewModelScope.launch {
                val aiText = withContext(Dispatchers.IO) { PdfEngine.extractTextWithAiFallback(workingFile, page) }
                if (aiText.isNotBlank()) {
                    _uiState.update { s -> s.copy(extractedPagesText = s.extractedPagesText + (page to aiText)) }
                }
            }
        }
    }

    fun toggleLiquidMode() {
        val page = _uiState.value.currentPage
        if (!_uiState.value.isLiquidMode && _uiState.value.extractedPagesText[page].isNullOrBlank()) {
            viewModelScope.launch {
                val aiText = withContext(Dispatchers.IO) { PdfEngine.extractTextWithAiFallback(workingFile, page) }
                if (aiText.isNotBlank()) {
                    _uiState.update { s -> s.copy(extractedPagesText = s.extractedPagesText + (page to aiText)) }
                }
            }
        }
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
        val out = File(context.cacheDir, "doccraft_capture.png")
        FileOutputStream(out).use { draft.croppedBitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        PdfEngine.shareFile(context, out, "image/png", "Share Captured Image")
    }

    fun shareCaptureAsPdf(context: Context) {
        val draft = _uiState.value.activeCaptureDraft ?: return
        val out = File(context.cacheDir, "doccraft_capture.pdf")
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
    fun unlockPendingPdf(password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, pendingPasswordError = null) }
            val unlocked = withContext(Dispatchers.IO) {
                PdfEngine.unlockEncryptedPdf(pendingEncryptedFile, password, workingFile)
            }
            if (unlocked) {
                _uiState.update { it.copy(pendingPasswordFileName = null, pendingPasswordError = null, wasUnlockedFromPassword = true) }
                openWorkingFile(
                    name = pendingEncryptedName,
                    sourcePath = pendingEncryptedSourcePath,
                    isVault = pendingEncryptedIsVault,
                    resetState = true
                )
                showStatus("Unlocked $pendingEncryptedName")
            } else {
                _uiState.update { it.copy(isLoading = false, pendingPasswordError = "Incorrect password — please try again") }
            }
        }
    }

    fun dismissPasswordPrompt() {
        _uiState.update { it.copy(pendingPasswordFileName = null, pendingPasswordError = null) }
    }

    fun toggleImmersiveMode() {
        _uiState.update { it.copy(isImmersiveMode = !it.isImmersiveMode) }
    }

    fun cycleViewMode() {
        _uiState.update {
            val next = when (it.viewMode) {
                ViewMode.CONTINUOUS -> ViewMode.TWO_PAGE_SPREAD
                ViewMode.TWO_PAGE_SPREAD -> ViewMode.SINGLE_PAGE
                ViewMode.SINGLE_PAGE -> ViewMode.CONTINUOUS
            }
            val label = when (next) {
                ViewMode.CONTINUOUS -> "Continuous Scroll"
                ViewMode.TWO_PAGE_SPREAD -> "2-Page Book Spread"
                ViewMode.SINGLE_PAGE -> "Single Page"
            }
            it.copy(viewMode = next, statusMessage = "View: $label")
        }
    }

    fun setReaderBrightness(value: Float) {
        val updatedCfg = _uiState.value.meConfig.copy(savedBrightness = value)
        vaultHistory.saveMeConfig(updatedCfg)
        _uiState.update { it.copy(readerBrightness = value, meConfig = updatedCfg) }
    }

    fun setBlueLightFilter(value: Float) {
        val clamped = value.coerceIn(0f, 0.45f)
        val updatedCfg = _uiState.value.meConfig.copy(savedBlueLight = clamped)
        vaultHistory.saveMeConfig(updatedCfg)
        _uiState.update { it.copy(blueLightFilter = clamped, meConfig = updatedCfg) }
    }

    fun applyNightComfortPreset() {
        val updatedCfg = _uiState.value.meConfig.copy(savedBlueLight = 0.24f)
        vaultHistory.saveMeConfig(updatedCfg)
        _uiState.update { it.copy(readingTheme = ReadingTheme.DARK, blueLightFilter = 0.24f, meConfig = updatedCfg, statusMessage = "Night Comfort preset active") }
        persistCurrentHistory()
    }

    fun cycleLiquidFontStyle() {
        _uiState.update {
            val next = when (it.liquidFontStyle) {
                UiFontStyle.SANS -> UiFontStyle.SERIF
                UiFontStyle.SERIF -> UiFontStyle.MONO
                UiFontStyle.MONO -> UiFontStyle.SANS
            }
            it.copy(liquidFontStyle = next)
        }
    }

    fun cycleEditSizeLevel() {
        _uiState.update {
            val next = (it.editSizeLevel + 1) % 3
            val lbl = when (next) { 0 -> "Small"; 1 -> "Medium"; else -> "Large" }
            it.copy(editSizeLevel = next, statusMessage = "Tool size: $lbl")
        }
    }

    fun selectAnnotation(id: String?) {
        _uiState.update { it.copy(selectedAnnotationId = id) }
    }

    fun updateAnnotationText(id: String, newText: String) {
        _uiState.update { st ->
            st.copy(annotations = st.annotations.map { if (it.id == id) it.copy(text = newText) else it }, statusMessage = "Note updated")
        }
    }

    fun setPendingSignatureWithWidth(pngBytes: ByteArray, widthFrac: Float) {
        _uiState.update {
            it.copy(
                pendingSignatureBytes = pngBytes,
                pendingSignatureWidth = widthFrac.coerceIn(0.16f, 0.45f),
                activeTool = AnnotationTool.SIGNATURE,
                statusMessage = "Tap on the PDF to place your signature"
            )
        }
    }

    fun toggleStarHistoryEntry(sourcePath: String) {
        val isMe = _uiState.value.isInMeMode
        val updated = vaultHistory.toggleStarHistory(isMe, sourcePath)
        _uiState.update {
            if (isMe) it.copy(meHistory = updated) else it.copy(normalHistory = updated)
        }
    }

    fun saveCurrentPdfToVault() {
        viewModelScope.launch {
            val name = _uiState.value.fileName.ifBlank { "Private_Document.pdf" }
            val saved = withContext(Dispatchers.IO) { vaultHistory.copyFileToVault(workingFile, name) }
            if (saved != null) {
                vaultHistory.saveLastBossVaultSession(saved.absolutePath, _uiState.value.currentPage)
                _uiState.update { it.copy(vaultFiles = vaultHistory.getVaultFiles(), statusMessage = "Saved '$name' to BOSS Mode Vault") }
            } else {
                showStatus("Could not move PDF to Vault")
            }
        }
    }

    fun saveUnlockedCopyToUri(destUri: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        workingFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                }
                showStatus("Saved permanent unlocked PDF copy")
            }.onFailure { showStatus("Save failed: ${it.message}") }
        }
    }

    fun rotatePhotoDraft(id: String) {
        _uiState.update { st ->
            st.copy(photoDrafts = st.photoDrafts.map { if (it.id == id) it.copy(rotationDeg = (it.rotationDeg + 90) % 360) else it })
        }
    }

    fun movePhotoDraft(id: String, delta: Int) {
        _uiState.update { st ->
            val list = st.photoDrafts.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            val target = idx + delta
            if (idx in list.indices && target in list.indices) {
                val item = list.removeAt(idx)
                list.add(target, item)
            }
            st.copy(photoDrafts = list)
        }
    }

    fun deletePhotoDraft(id: String) {
        _uiState.update { st -> st.copy(photoDrafts = st.photoDrafts.filterNot { it.id == id }) }
    }

    fun saveSignatureToTray(pngBytes: ByteArray) {
        val updated = vaultHistory.saveSignatureToTray(pngBytes)
        _uiState.update { it.copy(savedSignatures = updated, statusMessage = "Signature saved to tray") }
    }

    fun deleteSignatureFromTray(index: Int) {
        val updated = vaultHistory.deleteSignatureFromTray(index)
        _uiState.update { it.copy(savedSignatures = updated) }
    }

    fun applyFormFields(updatedFields: List<PdfFormField>, flattenAfter: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val st = _uiState.value
                val outTmp = File(getApplication<Application>().cacheDir, "form_filled_tmp.pdf")
                withContext(Dispatchers.IO) {
                    PdfEngine.fillFormFields(workingFile, updatedFields, outTmp)
                    if (flattenAfter) {
                        val flatTmp = File(getApplication<Application>().cacheDir, "form_flat_tmp.pdf")
                        PdfEngine.flattenPdf(outTmp, st.annotations, st.pageRotations, st.watermark, st.headerFooter, st.metadata, flatTmp)
                        flatTmp.copyTo(workingFile, overwrite = true)
                        runCatching { flatTmp.delete() }
                    } else {
                        outTmp.copyTo(workingFile, overwrite = true)
                    }
                    runCatching { outTmp.delete() }
                }
                _uiState.update {
                    it.copy(
                        formFields = if (flattenAfter) emptyList() else updatedFields,
                        renderedPages = emptyMap(),
                        isLoading = false,
                        statusMessage = if (flattenAfter) "Form filled & permanently flattened!" else "Form fields updated"
                    )
                }
                renderWindowAroundPage(_uiState.value.currentPage)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoading = false, statusMessage = "Form update failed: ${t.message}") }
            }
        }
    }

    fun toggleHideAnnotations() {
        _uiState.update {
            val next = !it.hideAnnotations
            it.copy(hideAnnotations = next, statusMessage = if (next) "Annotations hidden (clean view)" else "Annotations visible")
        }
    }

    fun onVisiblePageChanged(pageIndex: Int) {
        val maxIdx = (_uiState.value.pageCount - 1).coerceAtLeast(0)
        val clamped = pageIndex.coerceIn(0, maxIdx)
        if (clamped == _uiState.value.currentPage) return
        _uiState.update { it.copy(currentPage = clamped) }
        persistCurrentHistory()
        renderWindowAroundPage(clamped)
    }

    fun setCurrentPage(pageIndex: Int) {
        val clamped = pageIndex.coerceIn(0, (_uiState.value.pageCount - 1).coerceAtLeast(0))
        _uiState.update { it.copy(currentPage = clamped, pageJumpTrigger = it.pageJumpTrigger + 1) }
        persistCurrentHistory()
        renderWindowAroundPage(clamped)
        if (_uiState.value.isTranslateReaderMode) {
            translateCurrentPage(clamped)
        }
        if (_uiState.value.isLiquidMode) {
            ensureLiquidTextForPage(clamped)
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
        val cur = _uiState.value.annotations
        val removed = cur.find { it.id == id }
        undoStack.addLast(cur)
        redoStack.clear()
        _uiState.update { it.copy(annotations = cur.filterNot { a -> a.id == id }, selectedAnnotationId = null, lastDeletedAnnotation = removed, canUndo = true, canRedo = false, statusMessage = "Annotation deleted") }
    }

    fun undoLastDeletedAnnotation() {
        val removed = _uiState.value.lastDeletedAnnotation ?: return
        _uiState.update { it.copy(annotations = it.annotations + removed, lastDeletedAnnotation = null, statusMessage = "Annotation restored") }
    }

    fun clearLastDeletedAnnotation() {
        _uiState.update { it.copy(lastDeletedAnnotation = null) }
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
        if (query.isBlank()) {
            clearSearch()
            return
        }
        viewModelScope.launch {
            try {
                val matches = withContext(Dispatchers.IO) { PdfEngine.searchText(workingFile, query.trim()) }
                _uiState.update {
                    it.copy(
                        searchQuery = query.trim(),
                        searchMatches = matches,
                        currentSearchIndex = if (matches.isNotEmpty()) 0 else -1,
                        statusMessage = if (matches.isEmpty()) "No matches found" else "Found ${matches.size} match(es) — Match 1/${matches.size}"
                    )
                }
                matches.firstOrNull()?.let { setCurrentPage(it.pageIndex) }
            } catch (t: Throwable) { showStatus("Search failed: ${t.message ?: "Error"}") }
        }
    }

    fun stepSearch(delta: Int) {
        val matches = _uiState.value.searchMatches
        if (matches.isEmpty()) return
        val cur = _uiState.value.currentSearchIndex.coerceAtLeast(0)
        val next = (cur + delta + matches.size) % matches.size
        _uiState.update { it.copy(currentSearchIndex = next) }
        setCurrentPage(matches[next].pageIndex)
    }

    fun jumpToSearchMatch(index: Int) {
        val matches = _uiState.value.searchMatches
        if (index !in matches.indices) return
        _uiState.update { it.copy(currentSearchIndex = index) }
        setCurrentPage(matches[index].pageIndex)
    }

    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "", searchMatches = emptyList(), currentSearchIndex = -1) }
    }

    fun speakText(text: String) {
        if (text.isBlank()) return
        runCatching {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "doccraft_sel_tts")
            _uiState.update { it.copy(isSpeaking = true, statusMessage = "Reading selected text aloud...") }
        }
    }

    fun cycleSpeechRate() {
        val next = when (_uiState.value.speechRate) {
            0.75f -> 1.0f
            1.0f -> 1.25f
            1.25f -> 1.5f
            1.5f -> 2.0f
            else -> 0.75f
        }
        _uiState.update { it.copy(speechRate = next, statusMessage = "Read Aloud speed: ${next}x") }
        if (_uiState.value.isSpeaking) speakPageWithOptions(_uiState.value.currentPage)
    }

    fun toggleTtsAutoAdvance() {
        _uiState.update { it.copy(ttsAutoAdvance = !it.ttsAutoAdvance) }
    }

    fun setTtsSpokenLanguage(lang: AppTranslateLanguage?) {
        _uiState.update { it.copy(ttsSpokenLanguage = lang, statusMessage = if (lang == null) "Read Aloud: Original language" else "Read Aloud audio: ${lang.displayName} (background translate)") }
        if (_uiState.value.isSpeaking) speakPageWithOptions(_uiState.value.currentPage)
    }

    fun toggleReadAloud() {
        if (_uiState.value.isSpeaking || _uiState.value.isPreparingTts) {
            runCatching { tts?.stop() }
            _uiState.update { it.copy(isSpeaking = false, isPreparingTts = false, statusMessage = "Stopped reading aloud") }
            return
        }
        speakPageWithOptions(_uiState.value.currentPage)
    }

    fun speakPageWithOptions(pageIndex: Int) {
        viewModelScope.launch {
            val s = _uiState.value
            _uiState.update { it.copy(isPreparingTts = true) }
            val rawTxt = if (s.isTranslateReaderMode) {
                s.translatedPages[pageIndex].orEmpty()
            } else {
                s.extractedPagesText[pageIndex]?.takeIf { it.isNotBlank() }
                    ?: withContext(Dispatchers.IO) { PdfEngine.extractTextWithAiFallback(workingFile, pageIndex) }
            }
            if (rawTxt.isBlank()) {
                _uiState.update { it.copy(isPreparingTts = false, isSpeaking = false, statusMessage = "No readable text on Page ${pageIndex + 1}") }
                return@launch
            }
            val targetLang = s.ttsSpokenLanguage
            var speakText = rawTxt
            if (targetLang != null && targetLang != AppTranslateLanguage.ENGLISH) {
                val tr = withContext(Dispatchers.IO) {
                    PdfEngine.translateTextOnDevice(rawTxt.take(3500), AppTranslateLanguage.ENGLISH.bcp47, targetLang.bcp47)
                }
                tr.onSuccess { speakText = it }
            }
            runCatching {
                val loc = if (targetLang != null) Locale.forLanguageTag(targetLang.bcp47)
                          else if (s.isTranslateReaderMode) Locale.forLanguageTag(s.translateTargetLang.bcp47)
                          else Locale.getDefault()
                tts?.language = loc
                tts?.setSpeechRate(_uiState.value.speechRate)
                tts?.speak(speakText.take(3800), TextToSpeech.QUEUE_FLUSH, null, "doccraft_page_tts")
                val langNote = targetLang?.let { " in ${it.displayName}" } ?: ""
                _uiState.update { it.copy(isPreparingTts = false, isSpeaking = true, statusMessage = "Reading Page ${pageIndex + 1}$langNote (${it.speechRate}x)") }
            }.onFailure {
                _uiState.update { it.copy(isPreparingTts = false, isSpeaking = false, statusMessage = "Read Aloud unavailable") }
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
                val count = _uiState.value.pageCount
                val pages = withContext(Dispatchers.IO) {
                    (0 until count).map { idx -> PdfEngine.extractTextWithAiFallback(workingFile, idx) }
                }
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
                        val fd = dest?.fileDescriptor ?: run {
                            cb?.onWriteFailed("Invalid print destination")
                            return
                        }
                        FileInputStream(workingFile).use { inp -> FileOutputStream(fd).use { out -> inp.copyTo(out) } }
                        cb?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) { cb?.onWriteFailed(e.message) }
                }
            }
            printManager.print(jobName, adapter, null)
        }.onFailure { showStatus("Print failed: ${it.message}") }
    }


    private fun sanitizePdfName(raw: String?, fallback: String): String {
        val base = (raw?.trim()?.takeIf { it.isNotBlank() } ?: fallback).replace(Regex("[^a-zA-Z0-9._ -]"), "_")
        return if (base.endsWith(".pdf", ignoreCase = true)) base else "$base.pdf"
    }

    fun shareCurrentPdf(context: Context, customName: String? = null) {
        viewModelScope.launch {
            val out = File(context.cacheDir, sanitizePdfName(customName, _uiState.value.fileName.ifBlank { "Document.pdf" }))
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

    fun shareCompressedPdf(context: Context, level: CompressionLevel = CompressionLevel.MEDIUM, customName: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val out = File(context.cacheDir, sanitizePdfName(customName, _uiState.value.fileName.removeSuffix(".pdf") + "_compressed.pdf"))
            withContext(Dispatchers.IO) { PdfEngine.compressPdf(workingFile, level, out) }
            _uiState.update { it.copy(isLoading = false) }
            PdfEngine.shareFile(context, out, "application/pdf", "Share Compressed PDF via")
        }
    }

    fun shareProtectedPdf(context: Context, password: String, customName: String? = null) {
        if (password.isBlank()) { showStatus("Enter a password"); return }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val out = File(context.cacheDir, sanitizePdfName(customName, _uiState.value.fileName.removeSuffix(".pdf") + "_protected.pdf"))
            withContext(Dispatchers.IO) { PdfEngine.protectPdfWithPassword(workingFile, password, out) }
            _uiState.update { it.copy(isLoading = false) }
            PdfEngine.shareFile(context, out, "application/pdf", "Share Password-Protected PDF via")
        }
    }

    fun saveFlattenedPdfToUri(destUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val st = _uiState.value
                val outTmp = File(getApplication<Application>().cacheDir, "flattened_export.pdf")
                withContext(Dispatchers.IO) {
                    PdfEngine.flattenPdf(workingFile, st.annotations, st.pageRotations, st.watermark, st.headerFooter, st.metadata, outTmp)
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        outTmp.inputStream().use { inp -> inp.copyTo(out) }
                    }
                }
                _uiState.update { it.copy(isLoading = false) }
                showStatus("Saved flattened (non-editable) PDF")
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoading = false) }
                showStatus("Flatten failed: ${t.message}")
            }
        }
    }

    fun shareFlattenedPdf(context: Context, customName: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val st = _uiState.value
                val shareFile = File(getApplication<Application>().cacheDir, sanitizePdfName(customName, st.fileName.removeSuffix(".pdf") + "_flattened.pdf"))
                withContext(Dispatchers.IO) {
                    PdfEngine.flattenPdf(workingFile, st.annotations, st.pageRotations, st.watermark, st.headerFooter, st.metadata, shareFile)
                }
                _uiState.update { it.copy(isLoading = false) }
                PdfEngine.shareFile(context, shareFile, "application/pdf", "Share Flattened PDF")
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoading = false) }
                showStatus("Share flattened failed: ${t.message}")
            }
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
            val txt = _uiState.value.extractedPagesText[page]?.takeIf { it.isNotBlank() }
                ?: withContext(Dispatchers.IO) { PdfEngine.extractTextWithAiFallback(workingFile, page) }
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
