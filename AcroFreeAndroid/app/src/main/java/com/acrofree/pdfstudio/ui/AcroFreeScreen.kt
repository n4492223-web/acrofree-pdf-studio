package com.acrofree.pdfstudio.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.input.pointer.PointerType
import kotlinx.coroutines.delay
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.acrofree.pdfstudio.model.*
import com.acrofree.pdfstudio.ui.theme.AcroRed
import com.acrofree.pdfstudio.viewmodel.PdfViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcroFreeScreen(
    activity: FragmentActivity,
    viewModel: PdfViewModel,
    onOpenPdfClick: () -> Unit,
    onSavePdfClick: () -> Unit,
    onMergePdfsClick: () -> Unit,
    onSplitRangeReady: (String) -> Unit,
    onExportPngClick: () -> Unit,
    onPickSignaturePhoto: (Int) -> Unit,
    onPickGalleryPhotosForPdf: () -> Unit,
    onTakeCameraPhotoForPdf: () -> Unit,
    onImportToVaultClick: () -> Unit,
    onOpenAnyPdfInMeModeClick: () -> Unit,
    onCompressPdfReady: (CompressionLevel) -> Unit,
    onProtectPdfReady: (String) -> Unit,
    onPickQrGalleryClick: () -> Unit,
    onTakeQrCameraClick: () -> Unit,
    onBackupVaultClick: () -> Unit,
    onFlattenPdfClick: () -> Unit,
    onSaveUnlockedCopyClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showToolsSheet by remember { mutableStateOf(false) }
    var showSignDialog by remember { mutableStateOf(false) }
    var showStampDialog by remember { mutableStateOf(false) }
    var showOrganizeDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var showHeaderFooterDialog by remember { mutableStateOf(false) }
    var showPropertiesDialog by remember { mutableStateOf(false) }
    var showPhotoToPdfDialog by remember { mutableStateOf(false) }
    var showMeVaultDialog by remember { mutableStateOf(false) }
    var showOnlineAiDialog by remember { mutableStateOf(false) }
    var showCompressDialog by remember { mutableStateOf(false) }
    var showProtectDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showTranslateDialog by remember { mutableStateOf(false) }
    var showJumpPageDialog by remember { mutableStateOf(false) }
    var showComfortDialog by remember { mutableStateOf(false) }
    var showFormFillerDialog by remember { mutableStateOf(false) }
    var showUnsavedExitDialog by remember { mutableStateOf(false) }
    var editingStickyNote by remember { mutableStateOf<PdfAnnotation?>(null) }

    // Keep Screen Awake while reading
    DisposableEffect(activity) {
        activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Apply Reader Brightness override
    LaunchedEffect(state.readerBrightness) {
        val lp = activity.window.attributes
        lp.screenBrightness = state.readerBrightness
        activity.window.attributes = lp
    }
    var extractedText by remember { mutableStateOf<String?>(null) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchInput by remember { mutableStateOf("") }
    var pendingTextPlacement by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var pendingStickyPlacement by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }

    // PIN / Biometric Dialog State: "edit_unlock", "edit_setup", "save_unlock", "vault_unlock", "vault_setup"
    var pinDialogMode by remember { mutableStateOf<String?>(null) }
    var pinError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            val canUndoDel = msg == "Annotation deleted" && state.lastDeletedAnnotation != null
            val res = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (canUndoDel) "Undo" else null,
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed && canUndoDel) {
                viewModel.undoLastDeletedAnnotation()
            } else if (canUndoDel) {
                viewModel.clearLastDeletedAnnotation()
            }
            viewModel.showStatus(null)
        }
    }

    LaunchedEffect(state.photoDrafts.size) {
        if (state.photoDrafts.isNotEmpty()) showPhotoToPdfDialog = true
    }

    fun requestEnterEditMode() {
        if (!state.isEditLockEnabled) {
            viewModel.enterEditMode()
        } else {
            pinError = null
            pinDialogMode = "edit_unlock"
        }
    }

    fun requestSavePdf() {
        if (!state.isEditLockEnabled) {
            onSavePdfClick()
        } else {
            pinError = null
            pinDialogMode = "save_unlock"
        }
    }

    fun requestEnterMeMode() {
        if (state.isInMeMode && state.isMeUnlocked) {
            showMeVaultDialog = true
            return
        }
        pinError = null
        pinDialogMode = if (!state.hasVaultPinConfigured) "vault_setup" else "vault_unlock"
    }

    val accentColor = Color(state.meConfig.accentColorArgb)

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(296.dp)) {
                DrawerSidebarContent(
                    state = state,
                    onJumpToPage = { idx -> viewModel.setCurrentPage(idx); scope.launch { drawerState.close() } },
                    onAddBookmark = { viewModel.addBookmark("Page ${state.currentPage + 1}") },
                    onDeleteAnnot = { viewModel.deleteAnnotation(it) },
                    onOpenHistory = { h -> viewModel.openHistoryEntry(h); scope.launch { drawerState.close() } },
                    onToggleBasicMode = { basic -> viewModel.updateMeConfig(state.meConfig.copy(isBasicMode = basic)) },
                    onOpenComfort = { scope.launch { drawerState.close() }; showComfortDialog = true },
                    onOpenBossMode = { scope.launch { drawerState.close() }; requestEnterMeMode() },
                    onPhotoToPdf = { scope.launch { drawerState.close() }; showPhotoToPdfDialog = true },
                    onSecurityLock = {
                        scope.launch { drawerState.close() }
                        if (state.isEditLockEnabled) viewModel.disableEditLock() else { pinError = null; pinDialogMode = "edit_setup" }
                    },
                    onOnlineAi = { scope.launch { drawerState.close() }; showOnlineAiDialog = true },
                    onOrganize = { scope.launch { drawerState.close() }; showOrganizeDialog = true },
                    onMerge = { scope.launch { drawerState.close() }; onMergePdfsClick() },
                    onSplit = { scope.launch { drawerState.close() }; showSplitDialog = true },
                    onCompress = { scope.launch { drawerState.close() }; showCompressDialog = true },
                    onProtect = { scope.launch { drawerState.close() }; showProtectDialog = true },
                    onFlatten = { scope.launch { drawerState.close() }; onFlattenPdfClick() },
                    onFillForm = { scope.launch { drawerState.close() }; showFormFillerDialog = true },
                    onQrScanner = { scope.launch { drawerState.close() }; showQrDialog = true },
                    onTranslate = { scope.launch { drawerState.close() }; showTranslateDialog = true },
                    onWatermark = { scope.launch { drawerState.close() }; showWatermarkDialog = true },
                    onHeaderFooter = { scope.launch { drawerState.close() }; showHeaderFooterDialog = true },
                    onExtractText = { scope.launch { drawerState.close() }; viewModel.extractAllTextAsync { extractedText = it } },
                    onExportPng = { scope.launch { drawerState.close() }; onExportPngClick() },
                    onProperties = { scope.launch { drawerState.close() }; showPropertiesDialog = true },
                    onSaveUnlockedCopy = { scope.launch { drawerState.close() }; onSaveUnlockedCopyClick() },
                    onToggleStarHistory = { srcPath -> viewModel.toggleStarHistoryEntry(srcPath) }
                )
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    if (state.isImmersiveMode && !state.isEditMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF09090B).copy(alpha = 0.92f)).padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color(0xFF27272A),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clickable { showJumpPageDialog = true }
                            ) {
                                Text(
                                    "Page ${state.currentPage + 1} / ${state.pageCount.coerceAtLeast(1)}  ▾",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.toggleHideAnnotations() }, modifier = Modifier.size(28.dp)) {
                                    Icon(if (state.hideAnnotations) Icons.Default.LayersClear else Icons.Default.Layers, "Toggle Annotations", tint = if (state.hideAnnotations) AcroRed else Color.White, modifier = Modifier.size(16.dp))
                                }
                                Surface(
                                    color = AcroRed,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.clickable { viewModel.toggleImmersiveMode() }
                                ) {
                                    Text("Exit Fullscreen", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    } else if (state.isEditMode) {
                        // Noticeable Crimson Edit Mode Header
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF3B1214), titleContentColor = Color.White),
                            navigationIcon = {
                                Surface(color = AcroRed, shape = RoundedCornerShape(6.dp), modifier = Modifier.padding(start = 8.dp)) {
                                    Text("EDITING", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                                }
                            },
                            title = { Text(state.fileName, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp)) },
                            actions = {
                                IconButton(onClick = { showShareDialog = true }) { Icon(Icons.Default.Share, "Share", tint = Color.White) }
                                IconButton(onClick = { viewModel.undo() }, enabled = state.canUndo) { Icon(Icons.AutoMirrored.Filled.Undo, "Undo", tint = Color.White) }
                                IconButton(onClick = { viewModel.redo() }, enabled = state.canRedo) { Icon(Icons.AutoMirrored.Filled.Redo, "Redo", tint = Color.White) }
                                Button(
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF991B1B)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    onClick = { if (state.annotations.isNotEmpty()) showUnsavedExitDialog = true else viewModel.exitEditMode() }
                                ) { Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            }
                        )
                    } else {
                        // Clean Safe Reader Mode Header
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF09090B), titleContentColor = Color(0xFFFAFAFA), actionIconContentColor = Color(0xFFFAFAFA), navigationIconContentColor = Color(0xFFFAFAFA)),
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = "Pages & History")
                                }
                            },
                            title = {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(if (state.isInMeMode) "BOSS Mode" else "DocCraft", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Surface(
                                            color = (if (state.isInMeMode) accentColor else Color(0xFF059669)).copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = if (state.isInMeMode) Modifier.clickable { viewModel.lockMeModeNow() } else Modifier
                                        ) {
                                            Text(
                                                if (state.isInMeMode) "BOSS VAULT" else "SAFE READER",
                                                color = if (state.isInMeMode) Color(0xFF93C5FD) else Color(0xFF34D399),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        "${state.fileName} · p.${state.currentPage + 1}/${state.pageCount.coerceAtLeast(1)} ▾",
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                        modifier = Modifier.clickable { showJumpPageDialog = true }
                                    )
                                }
                            },
                            actions = {
                                IconButton(onClick = { showShareDialog = true }) {
                                    Icon(Icons.Default.Share, "Share", tint = Color(0xFF38BDF8))
                                }
                                if (!state.meConfig.isBasicMode) {
                                    IconButton(onClick = { viewModel.toggleLiquidMode() }) {
                                        Icon(Icons.Default.WaterDrop, "Liquid Mode", tint = if (state.isLiquidMode) Color(0xFF22D3EE) else Color(0xFF94A3B8))
                                    }
                                    IconButton(onClick = { viewModel.openSmartCaptureForRegion(state.currentPage, 0.08f, 0.12f, 0.84f, 0.5f) }) {
                                        Icon(Icons.Default.Crop, "Smart Capture", tint = Color(0xFFF472B6))
                                    }
                                    IconButton(onClick = { requestEnterMeMode() }) {
                                        Icon(Icons.Default.Shield, "BOSS Mode Vault", tint = if (state.isInMeMode) Color(0xFF818CF8) else Color(0xFFA5B4FC))
                                    }
                                    Surface(
                                        color = (if (state.isOnlineAiEnabled) Color(0xFF2563EB) else Color(0xFF3F3F46)).copy(alpha = 0.9f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.clickable { showOnlineAiDialog = true }.padding(end = 4.dp)
                                    ) {
                                        Text(
                                            if (state.isOnlineAiEnabled) "AI: ON" else "AI: OFF",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Button(
                                    colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    onClick = { requestEnterEditMode() }
                                ) { Text("Edit PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            }
                        )
                    }

                    // Multi-Tab PDF Switcher
                    if (state.openTabs.size > 1 && (!state.isImmersiveMode || state.isEditMode)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF18181B)).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            state.openTabs.forEach { tab ->
                                val active = tab.id == state.activeTabId
                                Surface(
                                    color = if (active) accentColor else Color(0xFF27272A),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable { viewModel.switchTab(tab.id) }
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(tab.fileName.take(16), color = Color.White, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                                        Text("✕", color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp, modifier = Modifier.clickable { viewModel.closeTab(tab.id) })
                                    }
                                }
                            }
                        }
                    }

                    // Secondary Top Toolbar (All Controls at Top — Zero Bottom Bar)
                    if (!state.isImmersiveMode || state.isEditMode) Surface(tonalElevation = 4.dp) {
                        if (state.isEditMode) {
                            Column(modifier = Modifier.background(Color(0xFF2B1517))) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val quickTools = listOf(
                                        AnnotationTool.SELECT to Icons.Default.NearMe,
                                        AnnotationTool.HIGHLIGHT to Icons.Default.BorderColor,
                                        AnnotationTool.DRAW to Icons.Default.Edit,
                                        AnnotationTool.TEXT to Icons.Default.Title,
                                        AnnotationTool.STICKY_NOTE to Icons.Default.StickyNote2,
                                        AnnotationTool.RECT to Icons.Default.CropSquare,
                                        AnnotationTool.REDACT to Icons.Default.Block,
                                        AnnotationTool.CHECKMARK to Icons.Default.Check
                                    )
                                    quickTools.forEach { (tool, icon) ->
                                        FilterChip(
                                            selected = state.activeTool == tool,
                                            onClick = { viewModel.setActiveTool(tool) },
                                            label = { Text(tool.label, fontSize = 11.sp) },
                                            leadingIcon = { Icon(icon, contentDescription = tool.label, modifier = Modifier.size(14.dp)) }
                                        )
                                    }
                                    FilterChip(selected = state.activeTool == AnnotationTool.SIGNATURE, onClick = { showSignDialog = true }, label = { Text("Sign", fontSize = 11.sp) }, leadingIcon = { Icon(Icons.Default.Draw, null, Modifier.size(14.dp)) })
                                    FilterChip(selected = state.activeTool == AnnotationTool.STAMP, onClick = { showStampDialog = true }, label = { Text("Stamp", fontSize = 11.sp) }, leadingIcon = { Icon(Icons.Default.Verified, null, Modifier.size(14.dp)) })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        listOf(0xFFFACC15, 0xFFEF4444, 0xFF3B82F6, 0xFF22C55E, 0xFF111827).forEach { hex ->
                                            val argb = hex.toInt()
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(argb))
                                                    .border(if (state.activeColorArgb == argb) 2.dp else 1.dp, Color.White, CircleShape)
                                                    .clickable { viewModel.setActiveColor(argb) }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = Color(0xFF3F3F46),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.clickable { viewModel.cycleEditSizeLevel() }
                                        ) {
                                            Text(
                                                when (state.editSizeLevel) { 0 -> "S"; 1 -> "M"; else -> "L" },
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                            )
                                        }
                                        IconButton(onClick = { viewModel.rotateCurrentPage() }, modifier = Modifier.size(30.dp)) { Icon(Icons.Default.RotateRight, "Rotate", tint = Color.White, modifier = Modifier.size(17.dp)) }
                                        Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp), onClick = { requestSavePdf() }) {
                                            Text("Save PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Button(colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3F3F46)), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp), onClick = { showToolsSheet = true }) {
                                            Text("Tools", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(onClick = onOpenPdfClick, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.FolderOpen, "Open", tint = Color(0xFF38BDF8), modifier = Modifier.size(19.dp)) }
                                IconButton(onClick = { showSearchBar = !showSearchBar }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.Search, "Search", tint = Color(0xFFFBBF24), modifier = Modifier.size(19.dp)) }
                                IconButton(onClick = { viewModel.cycleReadingTheme() }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.Visibility, "Theme", tint = Color(0xFFA78BFA), modifier = Modifier.size(19.dp)) }
                                IconButton(onClick = { showJumpPageDialog = true }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.MenuBook, "Jump to Page", tint = Color(0xFF34D399), modifier = Modifier.size(19.dp)) }
                                if (!state.meConfig.isBasicMode) {
                                    IconButton(onClick = { showTranslateDialog = true }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.Translate, "Translate PDF", tint = if (state.isTranslateReaderMode) Color(0xFF10B981) else Color(0xFF6EE7B7), modifier = Modifier.size(19.dp)) }
                                    IconButton(onClick = { viewModel.toggleReadAloud() }, modifier = Modifier.size(34.dp)) { Icon(Icons.AutoMirrored.Filled.VolumeUp, "Speak", tint = if (state.isSpeaking) AcroRed else Color(0xFFFB7185), modifier = Modifier.size(19.dp)) }
                                    IconButton(onClick = { viewModel.toggleImmersiveMode() }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.Fullscreen, "Immersive Mode", tint = Color(0xFF94A3B8), modifier = Modifier.size(19.dp)) }
                                    IconButton(onClick = { viewModel.cycleViewMode() }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.AutoStories, "View Mode", tint = if (state.viewMode == ViewMode.TWO_PAGE_SPREAD) AcroRed else Color(0xFF60A5FA), modifier = Modifier.size(19.dp)) }
                                    IconButton(onClick = { showComfortDialog = true }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.Brightness6, "Brightness & Comfort", tint = if (state.blueLightFilter > 0.01f) Color(0xFFF59E0B) else Color(0xFFFCD34D), modifier = Modifier.size(19.dp)) }
                                    IconButton(onClick = { viewModel.toggleHideAnnotations() }, modifier = Modifier.size(34.dp)) { Icon(if (state.hideAnnotations) Icons.Default.LayersClear else Icons.Default.Layers, "Hide/Show Annotations", tint = if (state.hideAnnotations) AcroRed else Color(0xFFCBD5E1), modifier = Modifier.size(19.dp)) }
                                    if (state.formFields.isNotEmpty()) {
                                        FilterChip(selected = true, onClick = { showFormFillerDialog = true }, label = { Text("Fill Form (${state.formFields.size})", fontSize = 10.sp) })
                                    }
                                    IconButton(onClick = { viewModel.zoomOut() }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.ZoomOut, "Zoom Out", modifier = Modifier.size(16.dp)) }
                                    Text("${(state.zoom * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { viewModel.resetZoom() }.padding(horizontal = 2.dp))
                                    IconButton(onClick = { viewModel.zoomIn() }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.ZoomIn, "Zoom In", modifier = Modifier.size(16.dp)) }
                                    IconButton(onClick = { viewModel.toggleAutoScroll() }, modifier = Modifier.size(30.dp)) {
                                        Icon(if (state.isAutoScrolling) Icons.Default.PauseCircle else Icons.Default.PlayCircle, "Auto Scroll", tint = if (state.isAutoScrolling) AcroRed else Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                                    }
                                    if (state.isAutoScrolling) {
                                        Text("${state.autoScrollSpeed}x", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AcroRed, modifier = Modifier.clickable { viewModel.cycleAutoScrollSpeed() }.padding(horizontal = 2.dp))
                                    }
                                    FilterChip(
                                        selected = state.meConfig.showVirtualOutlines,
                                        onClick = { viewModel.toggleSmartCaptureSuggestions() },
                                        label = { Text(if (state.meConfig.showVirtualOutlines) "Hints: ON" else "Hints: OFF", fontSize = 10.sp) }
                                    )
                                }
                                Surface(
                                    color = if (state.meConfig.isBasicMode) Color(0xFF059669).copy(alpha = 0.22f) else accentColor.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable { viewModel.updateMeConfig(state.meConfig.copy(isBasicMode = !state.meConfig.isBasicMode)) }
                                ) {
                                    Text(
                                        if (state.meConfig.isBasicMode) "Basic" else "Pro",
                                        color = if (state.meConfig.isBasicMode) Color(0xFF34D399) else Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (state.isSpeaking || state.isPreparingTts) {
                        val spokenLabel = state.ttsSpokenLanguage?.displayName?.take(6) ?: "Orig"
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF1E1B4B)).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(if (state.isPreparingTts) "Translating audio..." else "Speaking p.${state.currentPage + 1}", color = Color(0xFFA5B4FC), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Surface(color = Color(0xFF312E81), shape = RoundedCornerShape(8.dp), modifier = Modifier.clickable { viewModel.cycleSpeechRate() }) {
                                Text("${state.speechRate}x", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                            Surface(
                                color = if (state.ttsSpokenLanguage != null) Color(0xFF059669) else Color(0xFF312E81),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable {
                                    val langs = listOf(null) + AppTranslateLanguage.entries
                                    val idx = langs.indexOf(state.ttsSpokenLanguage)
                                    viewModel.setTtsSpokenLanguage(langs[(idx + 1) % langs.size])
                                }
                            ) {
                                Text("Audio: $spokenLabel", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                            Surface(
                                color = if (state.ttsAutoAdvance) Color(0xFF2563EB) else Color(0xFF3F3F46),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { viewModel.toggleTtsAutoAdvance() }
                            ) {
                                Text(if (state.ttsAutoAdvance) "Auto-Next: ON" else "Auto-Next: OFF", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                            Surface(color = AcroRed, shape = RoundedCornerShape(8.dp), modifier = Modifier.clickable { viewModel.toggleReadAloud() }) {
                                Text("Stop", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                            }
                        }
                    }

                    if (showSearchBar) {
                        Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchInput,
                                    onValueChange = { searchInput = it },
                                    placeholder = { Text("Find in PDF...", fontSize = 13.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { viewModel.search(searchInput) }),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), onClick = { viewModel.search(searchInput) }) { Text("Find", fontSize = 12.sp) }
                                IconButton(onClick = { showSearchBar = false; searchInput = ""; viewModel.clearSearch() }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Close, "Close Search", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (state.searchMatches.isNotEmpty()) {
                                val curIdx = state.currentSearchIndex.coerceIn(0, state.searchMatches.lastIndex)
                                val curMatchPage = state.searchMatches[curIdx].pageIndex + 1
                                Row(
                                    modifier = Modifier.fillMaxWidth().background(Color(0xFF18181B)).padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Match ${curIdx + 1} / ${state.searchMatches.size} · Page $curMatchPage",
                                        color = Color(0xFFFBBF24),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(
                                            onClick = { viewModel.stepSearch(-1) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Icon(Icons.Default.KeyboardArrowUp, "Prev Match", modifier = Modifier.size(16.dp))
                                            Text("Prev", fontSize = 11.sp)
                                        }
                                        Button(
                                            colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                                            onClick = { viewModel.stepSearch(1) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text("Next", fontSize = 11.sp)
                                            Icon(Icons.Default.KeyboardArrowDown, "Next Match", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 115.dp).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 3.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    state.searchMatches.take(20).forEachIndexed { idx, m ->
                                        val isCur = idx == curIdx
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(if (isCur) AcroRed.copy(alpha = 0.22f) else Color.Gray.copy(alpha = 0.1f)).clickable { viewModel.jumpToSearchMatch(idx) }.padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("p.${m.pageIndex + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AcroRed)
                                            Text(m.snippet, fontSize = 11.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {}
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Brush.verticalGradient(listOf(Color(state.meConfig.wallpaper.topArgb), Color(state.meConfig.wallpaper.bottomArgb))))
                    .then(if (state.isEditMode) Modifier.border(2.dp, AcroRed.copy(alpha = 0.65f)) else Modifier)
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(color = AcroRed, modifier = Modifier.align(Alignment.Center))
                } else if (state.isTranslateReaderMode) {
                    // Direct Translated PDF Reader (Hindi, English, Urdu, Bengali, Marathi, French, Telugu, Tamil)
                    val bgColor = when (state.readingTheme) {
                        ReadingTheme.DARK -> Color(0xFF14161A)
                        ReadingTheme.SEPIA -> Color(0xFFF4ECD8)
                        ReadingTheme.NORMAL -> Color.White
                    }
                    val txtColor = when (state.readingTheme) {
                        ReadingTheme.DARK -> Color(0xFFE5E7EB)
                        ReadingTheme.SEPIA -> Color(0xFF3D2F1E)
                        ReadingTheme.NORMAL -> Color(0xFF111827)
                    }
                    val translatedText = state.translatedPages[state.currentPage].orEmpty()
                    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF18181B)).padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color(0xFF059669).copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { showTranslateDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Translate, null, tint = Color(0xFF34D399), modifier = Modifier.size(14.dp))
                                    Text(
                                        "${state.translateSourceLang.displayName} → ${state.translateTargetLang.nativeName}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF34D399)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.swapTranslationLanguages() }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.SwapHoriz, "Swap Languages", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                TextButton(onClick = { viewModel.adjustLiquidFontSize(-2) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                                    Text("A-", color = Color.White, fontSize = 11.sp)
                                }
                                TextButton(onClick = { viewModel.adjustLiquidFontSize(2) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                                    Text("A+", color = Color.White, fontSize = 11.sp)
                                }
                                IconButton(
                                    onClick = {
                                        if (translatedText.isNotBlank()) {
                                            clipboard.setText(AnnotatedString(translatedText))
                                            viewModel.showStatus("Copied translated page")
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, "Copy Translation", tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                                IconButton(onClick = { viewModel.exitTranslatedReader() }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Close, "Exit Translator", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        // Page-by-page navigation bar for reading the whole PDF directly in translated language
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.setCurrentPage(state.currentPage - 1) },
                                enabled = state.currentPage > 0,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) { Text("Prev", fontSize = 11.sp) }
                            Text(
                                "Page ${state.currentPage + 1} / ${state.pageCount.coerceAtLeast(1)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = txtColor
                            )
                            OutlinedButton(
                                onClick = { viewModel.setCurrentPage(state.currentPage + 1) },
                                enabled = state.currentPage < state.pageCount - 1,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) { Text("Next", fontSize = 11.sp) }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when {
                                state.isTranslatingPage -> {
                                    Column(
                                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(color = AcroRed)
                                        Text(
                                            "Translating Page ${state.currentPage + 1} to ${state.translateTargetLang.displayName}...",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = txtColor
                                        )
                                        Text(
                                            "First-time use downloads the offline ${state.translateTargetLang.displayName} language pack (~30 MB). Future translations work 100% offline.",
                                            fontSize = 11.sp,
                                            color = txtColor.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                                !state.translateError.isNullOrBlank() -> {
                                    Column(
                                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(state.translateError!!, color = AcroRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Button(
                                            colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                                            onClick = { viewModel.translateCurrentPage(state.currentPage, forceRefresh = true) }
                                        ) { Text("Retry Translation") }
                                    }
                                }
                                else -> {
                                    CompositionLocalProvider(
                                        LocalLayoutDirection provides if (state.translateTargetLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                                    ) {
                                        SelectionContainer {
                                            Column(
                                                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(
                                                    text = translatedText.ifBlank { "Tap Retry to translate this page." },
                                                    color = txtColor,
                                                    fontSize = state.liquidFontSize.sp,
                                                    lineHeight = (state.liquidFontSize * 1.55f).sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (state.isLiquidMode) {
                    // Liquid Mode Reflowable Reader
                    val bgColor = when (state.readingTheme) {
                        ReadingTheme.DARK -> Color(0xFF14161A)
                        ReadingTheme.SEPIA -> Color(0xFFF4ECD8)
                        ReadingTheme.NORMAL -> Color.White
                    }
                    val txtColor = when (state.readingTheme) {
                        ReadingTheme.DARK -> Color(0xFFE5E7EB)
                        ReadingTheme.SEPIA -> Color(0xFF3D2F1E)
                        ReadingTheme.NORMAL -> Color(0xFF111827)
                    }
                    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Liquid Mode · Page ${state.currentPage + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0284C7))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { if (state.currentPage > 0) viewModel.setCurrentPage(state.currentPage - 1) }, modifier = Modifier.size(30.dp)) { Icon(Icons.Default.ChevronLeft, "Prev", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { if (state.currentPage + 1 < state.pageCount) viewModel.setCurrentPage(state.currentPage + 1) }, modifier = Modifier.size(30.dp)) { Icon(Icons.Default.ChevronRight, "Next", modifier = Modifier.size(18.dp)) }
                                OutlinedButton(onClick = { viewModel.cycleLiquidFontStyle() }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text(state.liquidFontStyle.name.take(4), fontSize = 10.sp) }
                                OutlinedButton(onClick = { viewModel.adjustLiquidFontSize(-2) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text("A-", fontSize = 11.sp) }
                                OutlinedButton(onClick = { viewModel.adjustLiquidFontSize(2) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text("A+", fontSize = 11.sp) }
                            }
                        }
                        SelectionContainer {
                            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                val text = state.extractedPagesText[state.currentPage].orEmpty().ifBlank { "No reflowable text detected on this page." }
                                val liquidFamily = when (state.liquidFontStyle) {
                                    UiFontStyle.SERIF -> androidx.compose.ui.text.font.FontFamily.Serif
                                    UiFontStyle.MONO -> androidx.compose.ui.text.font.FontFamily.Monospace
                                    UiFontStyle.SANS -> androidx.compose.ui.text.font.FontFamily.SansSerif
                                }
                                Text(text, color = txtColor, fontFamily = liquidFamily, fontSize = state.liquidFontSize.sp, lineHeight = (state.liquidFontSize * 1.45f).sp)
                            }
                        }
                    }
                } else {
                    // Standard High-DPI Zoomable PDF View
                    val screenWidthDp = LocalConfiguration.current.screenWidthDp
                    val targetPageWidth: Dp = ((screenWidthDp - 24).coerceAtLeast(240) * state.zoom).dp
                    val hScrollState = rememberScrollState()
                    val vListState = rememberLazyListState()
                    LaunchedEffect(vListState, state.viewMode) {
                        if (state.viewMode == ViewMode.CONTINUOUS || state.viewMode == ViewMode.TWO_PAGE_SPREAD) {
                            snapshotFlow { vListState.firstVisibleItemIndex }.collect { idx ->
                                val actualPage = if (state.viewMode == ViewMode.TWO_PAGE_SPREAD) idx * 2 else idx
                                viewModel.onVisiblePageChanged(actualPage)
                            }
                        }
                    }
                    LaunchedEffect(state.pageJumpTrigger) {
                        if (state.pageJumpTrigger > 0) {
                            when (state.viewMode) {
                                ViewMode.CONTINUOUS -> runCatching { vListState.animateScrollToItem(state.currentPage.coerceIn(0, (state.pageCount - 1).coerceAtLeast(0))) }
                                ViewMode.TWO_PAGE_SPREAD -> runCatching { vListState.animateScrollToItem((state.currentPage / 2).coerceAtLeast(0)) }
                                ViewMode.SINGLE_PAGE -> Unit
                            }
                        }
                    }
                    LaunchedEffect(state.isAutoScrolling, state.autoScrollSpeed) {
                        while (state.isAutoScrolling) {
                            vListState.scrollBy(2.2f * state.autoScrollSpeed)
                            delay(16L)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (state.activeTool == AnnotationTool.SELECT) {
                                    Modifier.pointerInput(state.zoom) {
                                        detectTransformGestures { _, _, zoomChange, _ ->
                                            if (kotlin.math.abs(zoomChange - 1f) > 0.01f) {
                                                val raw = state.zoom * zoomChange
                                                val snapped = if (raw in 0.94f..1.06f && state.zoom !in 0.98f..1.02f) {
                                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                                    1.0f
                                                } else raw
                                                viewModel.setZoom(snapped)
                                            }
                                        }
                                    }
                                } else Modifier
                            )
                            .then(
                                if (state.viewMode == ViewMode.SINGLE_PAGE && state.zoom <= 1.02f && !state.isEditMode) {
                                    Modifier.pointerInput(state.currentPage, state.pageCount) {
                                        var totalDrag = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { totalDrag = 0f },
                                            onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                                            onDragEnd = {
                                                if (totalDrag < -70f && state.currentPage + 1 < state.pageCount) viewModel.setCurrentPage(state.currentPage + 1)
                                                else if (totalDrag > 70f && state.currentPage > 0) viewModel.setCurrentPage(state.currentPage - 1)
                                            }
                                        )
                                    }
                                } else Modifier
                            )
                            .horizontalScroll(hScrollState, enabled = state.zoom > 1.02f)
                    ) {
                        LazyColumn(
                            state = vListState,
                            modifier = Modifier.widthIn(min = screenWidthDp.dp).fillMaxHeight(),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (state.viewMode == ViewMode.TWO_PAGE_SPREAD) {
                                val pairs = (0 until state.pageCount).chunked(2)
                                val halfW = ((screenWidthDp - 32).coerceAtLeast(200) / 2f * state.zoom).dp
                                items(pairs.size) { pIdx ->
                                    val pair = pairs[pIdx]
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pair.forEach { pageIdx ->
                                            PdfPageCard(
                                                pageWidth = halfW,
                                                pageIndex = pageIdx,
                                                pageCount = state.pageCount,
                                                bitmap = state.renderedPages[pageIdx],
                                                state = state,
                                                onAddAnnotation = { haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); viewModel.addAnnotation(it) },
                                                onRequestText = { x, y -> pendingTextPlacement = Triple(pageIdx, x, y) },
                                                onRequestSticky = { x, y -> pendingStickyPlacement = Triple(pageIdx, x, y) },
                                                onDoubleTapZoom = { viewModel.setZoom(if (state.zoom > 1.3f) 1.0f else 2.0f) },
                                                onWordTapped = { wIdx -> viewModel.toggleWordSelection(pageIdx, wIdx) },
                                                onSuggestedCaptureTap = { outline -> viewModel.openSmartCaptureForRegion(pageIdx, outline.x, outline.y, outline.width, outline.height) },
                                                onToggleImmersive = { viewModel.toggleImmersiveMode() },
                                                onStickyNoteTap = { note -> editingStickyNote = note },
                                                onSelectAnnotation = { id -> viewModel.selectAnnotation(id) }
                                            )
                                        }
                                    }
                                }
                            } else {
                                val indices = if (state.viewMode == ViewMode.SINGLE_PAGE) listOf(state.currentPage) else (0 until state.pageCount).toList()
                                items(indices.size) { i ->
                                    val pageIdx = indices[i]
                                    PdfPageCard(
                                        pageWidth = targetPageWidth,
                                        pageIndex = pageIdx,
                                        pageCount = state.pageCount,
                                        bitmap = state.renderedPages[pageIdx],
                                        state = state,
                                        onAddAnnotation = { haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); viewModel.addAnnotation(it) },
                                        onRequestText = { x, y -> pendingTextPlacement = Triple(pageIdx, x, y) },
                                        onRequestSticky = { x, y -> pendingStickyPlacement = Triple(pageIdx, x, y) },
                                        onDoubleTapZoom = { viewModel.setZoom(if (state.zoom > 1.3f) 1.0f else 2.0f) },
                                        onWordTapped = { wIdx -> viewModel.toggleWordSelection(pageIdx, wIdx) },
                                        onSuggestedCaptureTap = { outline -> viewModel.openSmartCaptureForRegion(pageIdx, outline.x, outline.y, outline.width, outline.height) },
                                        onToggleImmersive = { viewModel.toggleImmersiveMode() },
                                        onStickyNoteTap = { note -> editingStickyNote = note },
                                        onSelectAnnotation = { id -> viewModel.selectAnnotation(id) }
                                    )
                                }
                            }
                        }
                    }

                    // Adobe Reader-Style Draggable Right-Edge Fast Vertical Scrubber
                    if (state.pageCount > 1 && state.viewMode != ViewMode.SINGLE_PAGE) {
                        var trackHeightPx by remember { mutableStateOf(1f) }
                        var isScrubbing by remember { mutableStateOf(false) }
                        var scrubFraction by remember { mutableStateOf(0f) }
                        var scrubberActive by remember { mutableStateOf(true) }
                        LaunchedEffect(state.currentPage, isScrubbing) {
                            scrubberActive = true
                            if (!isScrubbing) {
                                delay(2200L)
                                scrubberActive = false
                            }
                        }
                        val density = androidx.compose.ui.platform.LocalDensity.current
                        val maxPageIdx = (state.pageCount - 1).coerceAtLeast(1)
                        val displayFraction = if (isScrubbing) scrubFraction else (state.currentPage.toFloat() / maxPageIdx.toFloat()).coerceIn(0f, 1f)
                        val thumbHeightDp = 48.dp
                        val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
                        val usablePx = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
                        val thumbOffsetDp = with(density) { (displayFraction * usablePx).toDp() }
                        val displayPageNum = ((displayFraction * maxPageIdx).toInt().coerceIn(0, maxPageIdx)) + 1

                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(34.dp)
                                .padding(vertical = 12.dp)
                                .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                                .pointerInput(state.pageCount, state.viewMode) {
                                    detectTapGestures { offset ->
                                        val frac = ((offset.y - thumbHeightPx / 2f) / usablePx).coerceIn(0f, 1f)
                                        val targetPage = (frac * maxPageIdx).toInt().coerceIn(0, maxPageIdx)
                                        viewModel.setCurrentPage(targetPage)
                                    }
                                }
                                .pointerInput(state.pageCount, state.viewMode) {
                                    detectVerticalDragGestures(
                                        onDragStart = { offset ->
                                            isScrubbing = true
                                            val frac = ((offset.y - thumbHeightPx / 2f) / usablePx).coerceIn(0f, 1f)
                                            scrubFraction = frac
                                            val targetPage = (frac * maxPageIdx).toInt().coerceIn(0, maxPageIdx)
                                            val itemIdx = if (state.viewMode == ViewMode.TWO_PAGE_SPREAD) targetPage / 2 else targetPage
                                            scope.launch { runCatching { vListState.scrollToItem(itemIdx) } }
                                            viewModel.onVisiblePageChanged(targetPage)
                                        },
                                        onVerticalDrag = { change, _ ->
                                            change.consume()
                                            val frac = ((change.position.y - thumbHeightPx / 2f) / usablePx).coerceIn(0f, 1f)
                                            scrubFraction = frac
                                            val targetPage = (frac * maxPageIdx).toInt().coerceIn(0, maxPageIdx)
                                            val itemIdx = if (state.viewMode == ViewMode.TWO_PAGE_SPREAD) targetPage / 2 else targetPage
                                            scope.launch { runCatching { vListState.scrollToItem(itemIdx) } }
                                            viewModel.onVisiblePageChanged(targetPage)
                                        },
                                        onDragEnd = { isScrubbing = false },
                                        onDragCancel = { isScrubbing = false }
                                    )
                                }
                        ) {
                            // Subtle vertical rail track
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 5.dp)
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.Gray.copy(alpha = if (isScrubbing) 0.45f else 0.22f))
                            )
                            // Draggable Adobe-style Crimson handle pill
                            Surface(
                                color = if (isScrubbing) AcroRed else AcroRed.copy(alpha = if (scrubberActive) 0.82f else 0.22f),
                                shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                                shadowElevation = if (isScrubbing) 6.dp else 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(y = thumbOffsetDp)
                                    .width(if (isScrubbing) 24.dp else 18.dp)
                                    .height(thumbHeightDp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Text("⋮", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Floating Page Bubble to the left of the thumb while fast-scrubbing
                        if (isScrubbing) {
                            Surface(
                                color = Color(0xFF09090B).copy(alpha = 0.94f),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, AcroRed),
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(end = 42.dp, top = 12.dp)
                                    .offset(y = thumbOffsetDp)
                            ) {
                                Text(
                                    "Page $displayPageNum / ${state.pageCount}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Warm Blue-Light Reading Comfort Overlay
                if (state.blueLightFilter > 0.01f) {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFF9800).copy(alpha = state.blueLightFilter)))
                }

                // Floating Selected Annotation Action Bar in Edit Mode
                if (state.isEditMode && state.selectedAnnotationId != null) {
                    Surface(
                        color = Color(0xFF18181B),
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 8.dp,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Annotation Selected", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp), onClick = { viewModel.deleteAnnotation(state.selectedAnnotationId!!) }) {
                                Text("Delete", fontSize = 11.sp)
                            }
                            TextButton(onClick = { viewModel.selectAnnotation(null) }) { Text("Done", fontSize = 11.sp) }
                        }
                    }
                }

                // Floating Word Selection Copy / Speak Action Bar in Reader Mode
                if (state.selectedWordIndices != null && !state.isEditMode) {
                    Surface(
                        color = Color(0xFF18181B),
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 8.dp,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Copy", color = Color(0xFF60A5FA), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.clickable {
                                val selText = viewModel.getSelectedText()
                                if (selText.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(selText))
                                    viewModel.showStatus("Copied selected text")
                                }
                                viewModel.clearWordSelection()
                            })
                            Text("|", color = Color.Gray)
                            Text("Speak", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.clickable {
                                viewModel.speakText(viewModel.getSelectedText())
                                viewModel.clearWordSelection()
                            })
                            Text("|", color = Color.Gray)
                            Text("Clear", color = Color(0xFFF87171), fontSize = 12.sp, modifier = Modifier.clickable { viewModel.clearWordSelection() })
                        }
                    }
                }
            }
        }
    }

    // Dialogs & Bottom Sheets
    if (showToolsSheet) {
        AllToolsBottomSheet(
            isEditMode = state.isEditMode,
            isInMeMode = state.isInMeMode,
            isEditLockEnabled = state.isEditLockEnabled,
            isOnlineAiEnabled = state.isOnlineAiEnabled,
            onDismiss = { showToolsSheet = false },
            onOpenMeMode = { showToolsSheet = false; requestEnterMeMode() },
            onPhotoToPdf = { showToolsSheet = false; showPhotoToPdfDialog = true },
            onOnlineAiSettings = { showToolsSheet = false; showOnlineAiDialog = true },
            onSecurityLock = {
                showToolsSheet = false
                if (state.isEditLockEnabled) viewModel.disableEditLock() else { pinError = null; pinDialogMode = "edit_setup" }
            },
            onOrganize = { showToolsSheet = false; showOrganizeDialog = true },
            onMerge = { showToolsSheet = false; onMergePdfsClick() },
            onSplit = { showToolsSheet = false; showSplitDialog = true },
            onSign = { showToolsSheet = false; showSignDialog = true },
            onStamp = { showToolsSheet = false; showStampDialog = true },
            onWatermark = { showToolsSheet = false; showWatermarkDialog = true },
            onHeaderFooter = { showToolsSheet = false; showHeaderFooterDialog = true },
            onTranslatePdf = { showToolsSheet = false; showTranslateDialog = true },
            onExtractText = { showToolsSheet = false; viewModel.extractAllTextAsync { extractedText = it } },
            onExportPng = { showToolsSheet = false; onExportPngClick() },
            onCompressPdf = { showToolsSheet = false; showCompressDialog = true },
            onProtectPdf = { showToolsSheet = false; showProtectDialog = true },
            onFlattenPdf = { showToolsSheet = false; onFlattenPdfClick() },
            onFillForm = { showToolsSheet = false; showFormFillerDialog = true },
            hasFormFields = state.formFields.isNotEmpty(),
            onQrScanner = { showToolsSheet = false; showQrDialog = true },
            onProperties = { showToolsSheet = false; showPropertiesDialog = true }
        )
    }

    if (pinDialogMode != null) {
        val mode = pinDialogMode!!
        val isSetup = mode == "edit_setup" || mode == "vault_setup"
        val title = when (mode) {
            "edit_setup" -> "Set 4-Digit Edit Lock PIN"
            "vault_setup" -> "Create BOSS Mode Vault PIN"
            "vault_unlock" -> "Unlock BOSS Mode Vault"
            "save_unlock" -> "Confirm Save with PIN"
            else -> "Unlock Edit Mode"
        }
        val subtitle = when (mode) {
            "vault_setup" -> "Choose a separate 4-digit PIN for your Private Vault"
            "edit_setup" -> "Choose a 4-digit PIN to guard editing & saving"
            else -> "Enter your 4-digit PIN or use Fingerprint/Face"
        }
        PinLockDialog(
            title = title,
            subtitle = subtitle,
            isSetupMode = isSetup,
            showBiometricButton = viewModel.lockManager.canUseBiometrics(context),
            errorMessage = pinError,
            onDismiss = { pinDialogMode = null; pinError = null },
            onBiometricClick = {
                viewModel.lockManager.promptBiometric(
                    activity = activity,
                    title = title,
                    subtitle = "Authenticate with device biometrics",
                    onSuccess = {
                        val m = pinDialogMode
                        pinDialogMode = null
                        when (m) {
                            "edit_unlock" -> viewModel.enterEditMode()
                            "save_unlock" -> onSavePdfClick()
                            "vault_unlock" -> { viewModel.unlockAndEnterMeMode(); scope.launch { delay(120); showMeVaultDialog = true } }
                        }
                    },
                    onError = { msg -> pinError = msg }
                )
            },
            onPinEntered = { entered ->
                when (mode) {
                    "edit_setup" -> { viewModel.setupEditPin(entered); pinDialogMode = null }
                    "vault_setup" -> { viewModel.setupVaultPinAndUnlock(entered); pinDialogMode = null; scope.launch { delay(120); showMeVaultDialog = true } }
                    "edit_unlock" -> if (viewModel.lockManager.verifyEditPin(entered)) { pinDialogMode = null; viewModel.enterEditMode() } else pinError = "Incorrect PIN"
                    "save_unlock" -> if (viewModel.lockManager.verifyEditPin(entered)) { pinDialogMode = null; onSavePdfClick() } else pinError = "Incorrect PIN"
                    "vault_unlock" -> if (viewModel.lockManager.verifyVaultPin(entered)) { pinDialogMode = null; viewModel.unlockAndEnterMeMode(); scope.launch { delay(120); showMeVaultDialog = true } } else pinError = "Incorrect Vault PIN"
                }
            }
        )
    }

    state.activeCaptureDraft?.let { capDraft ->
        SmartCaptureDialog(
            draft = capDraft,
            onDismiss = { viewModel.dismissCaptureDraft() },
            onRedraftTone = { tone -> viewModel.redraftCaptureText(tone) },
            onTextChanged = { txt -> viewModel.updateCaptureRedraftText(txt) },
            onShareImage = { viewModel.shareCaptureAsImage(context) },
            onSharePdf = { viewModel.shareCaptureAsPdf(context) }
        )
    }

    if (showPhotoToPdfDialog) {
        PhotoToPdfDialog(
            drafts = state.photoDrafts,
            aiChanges = state.aiReviewChanges,
            onDismiss = { showPhotoToPdfDialog = false; viewModel.clearPhotoDrafts() },
            onPickPhotos = onPickGalleryPhotosForPdf,
            onTakeCameraPhoto = onTakeCameraPhotoForPdf,
            onUpdateDraft = { id, fn -> viewModel.updatePhotoDraft(id, fn) },
            onApplyColorFilter = { id, flt -> viewModel.setPhotoFilter(id, flt) },
            onSetChangeKeep = { pageNum, keep -> viewModel.setAiChangeKeep(pageNum, keep) },
            onSetAllKeep = { keep -> viewModel.setAllAiChangesKeep(keep) },
            onRotateDraft = { id -> viewModel.rotatePhotoDraft(id) },
            onMoveDraft = { id, d -> viewModel.movePhotoDraft(id, d) },
            onDeleteDraft = { id -> viewModel.deletePhotoDraft(id) },
            onCompile = { choice -> showPhotoToPdfDialog = false; viewModel.compilePhotoDraftsToPdf(choice) }
        )
    }

    if (showMeVaultDialog && state.isInMeMode) {
        MeModeVaultDialog(
            state = state,
            onDismiss = { showMeVaultDialog = false },
            onLockNow = { showMeVaultDialog = false; viewModel.lockMeModeNow() },
            onOpenVaultFile = { path -> showMeVaultDialog = false; viewModel.openVaultFile(path) },
            onDeleteVaultFile = { path -> viewModel.deleteFromVault(path) },
            onImportToVault = { showMeVaultDialog = false; onImportToVaultClick() },
            onMoveCurrentPdfToVault = { viewModel.saveCurrentPdfToVault() },
            onChangeVaultPin = { showMeVaultDialog = false; pinError = null; pinDialogMode = "vault_setup" },
            onOpenAnyPdfInMeMode = { showMeVaultDialog = false; onOpenAnyPdfInMeModeClick() },
            onBackupVault = { showMeVaultDialog = false; onBackupVaultClick() },
            onOpenHistory = { h -> showMeVaultDialog = false; viewModel.openHistoryEntry(h) },
            onUpdateConfig = { cfg -> viewModel.updateMeConfig(cfg) }
        )
    }

    if (showSignDialog) {
        SignaturePadDialog(
            savedSignatures = state.savedSignatures,
            onDismiss = { showSignDialog = false },
            onApplySignature = { bytes, w -> showSignDialog = false; viewModel.setPendingSignatureWithWidth(bytes, w) },
            onSaveSignatureToTray = { bytes -> viewModel.saveSignatureToTray(bytes) },
            onDeleteSignatureFromTray = { idx -> viewModel.deleteSignatureFromTray(idx) },
            onUploadPhotoSignature = { ink -> showSignDialog = false; onPickSignaturePhoto(ink) }
        )
    }

    if (showStampDialog) {
        StampPickerDialog(onDismiss = { showStampDialog = false }, onSelect = { text, color -> showStampDialog = false; viewModel.setPendingStamp(text, color) })
    }

    if (showOrganizeDialog) {
        OrganizePagesDialog(pageCount = state.pageCount, thumbnails = state.thumbnails, onDismiss = { showOrganizeDialog = false }, onApply = { plan -> showOrganizeDialog = false; viewModel.applyOrganizePages(plan) })
    }

    if (showSplitDialog) {
        TextPromptDialog(title = "Split / Extract Pages (e.g. 1-2, 4)", initialValue = "1", onDismiss = { showSplitDialog = false }, onConfirm = { range -> showSplitDialog = false; onSplitRangeReady(range) })
    }

    if (showWatermarkDialog) {
        WatermarkDialog(current = state.watermark, onDismiss = { showWatermarkDialog = false }, onApply = { cfg -> showWatermarkDialog = false; viewModel.applyWatermark(cfg) })
    }

    if (showHeaderFooterDialog) {
        HeaderFooterDialog(current = state.headerFooter, onDismiss = { showHeaderFooterDialog = false }, onApply = { cfg -> showHeaderFooterDialog = false; viewModel.applyHeaderFooter(cfg) })
    }

    extractedText?.let { txt ->
        ExtractTextDialog(
            text = txt,
            isOnlineAiEnabled = state.isOnlineAiEnabled,
            onDismiss = { extractedText = null },
            onAiAction = { action, roleCtx, onDone ->
                viewModel.transformExtractedText(txt, action, roleCtx, onDone)
            }
        )
    }

    if (showOnlineAiDialog) {
        OnlineAiDialog(
            enabled = state.isOnlineAiEnabled,
            apiKey = state.geminiApiKey,
            onDismiss = { showOnlineAiDialog = false },
            onTestAndSaveKey = { key, cb -> viewModel.testGeminiApiKey(key, cb) },
            onAskGemini = { q, cb -> viewModel.askGeminiAboutPdf(q, cb) },
            onShareReply = { reply -> com.acrofree.pdfstudio.engine.PdfEngine.shareText(context, reply, "Share AI Answer") },
            onToggleOnline = { on -> viewModel.updateOnlineAiSettings(on, state.geminiApiKey) }
        )
    }

    if (showTranslateDialog) {
        LaunchedEffect(Unit) { viewModel.refreshDownloadedLanguagePacks() }
        TranslatePickerDialog(
            currentSource = state.translateSourceLang,
            currentTarget = state.translateTargetLang,
            downloadedCodes = state.downloadedLanguageCodes,
            downloadingCodes = state.downloadingLanguageCodes,
            onDismiss = { showTranslateDialog = false },
            onDownloadPack = { lang -> viewModel.downloadLanguagePack(lang) },
            onDeletePack = { lang -> viewModel.deleteLanguagePack(lang) },
            onDownloadAllPacks = { viewModel.downloadAllLanguagePacks() },
            onStartTranslate = { src, dst ->
                showTranslateDialog = false
                viewModel.openTranslatedReader(src, dst)
            }
        )
    }

    if (showShareDialog) {
        ShareOptionsDialog(
            fileName = state.fileName,
            currentPageNumber = state.currentPage + 1,
            onDismiss = { showShareDialog = false },
            onSharePdf = { name -> showShareDialog = false; viewModel.shareCurrentPdf(context, name) },
            onShareFlattenedPdf = { name -> showShareDialog = false; viewModel.shareFlattenedPdf(context, name) },
            onShareCompressedPdf = { name -> showShareDialog = false; viewModel.shareCompressedPdf(context, customName = name) },
            onShareProtectedPdf = { pw, name -> showShareDialog = false; viewModel.shareProtectedPdf(context, pw, name) },
            onSharePageImage = { showShareDialog = false; viewModel.shareCurrentPageAsPng(context) },
            onSharePageText = { showShareDialog = false; viewModel.shareCurrentPageText(context) }
        )
    }

    if (showCompressDialog) {
        CompressPdfDialog(fileSizeBytes = state.fileSizeBytes, onDismiss = { showCompressDialog = false }, onCompress = { lvl -> showCompressDialog = false; onCompressPdfReady(lvl) })
    }
    if (showProtectDialog) {
        ProtectPdfDialog(onDismiss = { showProtectDialog = false }, onProtect = { pw -> showProtectDialog = false; onProtectPdfReady(pw) })
    }
    if (showQrDialog || state.scannedQrResult != null) {
        QrScannerDialog(
            resultText = state.scannedQrResult,
            onDismiss = { showQrDialog = false; viewModel.dismissQrResult() },
            onPickImage = onPickQrGalleryClick,
            onTakePhoto = onTakeQrCameraClick
        )
    }

    if (showPropertiesDialog) {
        PropertiesDialog(state = state, onDismiss = { showPropertiesDialog = false }, onSave = { meta -> showPropertiesDialog = false; viewModel.updateMetadata(meta) })
    }

    if (showComfortDialog) {
        DisplayComfortDialog(
            brightness = state.readerBrightness,
            blueLightFilter = state.blueLightFilter,
            volumeKeyPaging = state.meConfig.volumeKeyPaging,
            onBrightnessChange = { viewModel.setReaderBrightness(it) },
            onBlueLightChange = { viewModel.setBlueLightFilter(it) },
            onToggleVolumePaging = { enabled -> viewModel.updateMeConfig(state.meConfig.copy(volumeKeyPaging = enabled)) },
            onApplyNightPreset = { viewModel.applyNightComfortPreset() },
            onDismiss = { showComfortDialog = false }
        )
    }

    if (showFormFillerDialog) {
        FormFillerDialog(
            fields = state.formFields,
            onDismiss = { showFormFillerDialog = false },
            onSave = { updated, flatten -> showFormFillerDialog = false; viewModel.applyFormFields(updated, flatten) }
        )
    }

    if (showJumpPageDialog) {
        JumpToPageDialog(
            currentPage = state.currentPage,
            pageCount = state.pageCount,
            onDismiss = { showJumpPageDialog = false },
            onJump = { idx -> showJumpPageDialog = false; viewModel.setCurrentPage(idx) }
        )
    }

    state.pendingPasswordFileName?.let { lockedName ->
        UnlockPdfPasswordDialog(
            fileName = lockedName,
            errorMessage = state.pendingPasswordError,
            onDismiss = { viewModel.dismissPasswordPrompt() },
            onUnlock = { pw -> viewModel.unlockPendingPdf(pw) }
        )
    }

    pendingTextPlacement?.let { (pageIdx, nx, ny) ->
        TextPromptDialog(title = "Add Text (Page ${pageIdx + 1})", onDismiss = { pendingTextPlacement = null }, onConfirm = { txt ->
            if (txt.isNotBlank()) {
                viewModel.addAnnotation(PdfAnnotation(pageIndex = pageIdx, tool = AnnotationTool.TEXT, x = nx, y = ny, colorArgb = if (state.activeColorArgb == 0xFFFACC15.toInt()) 0xFF111827.toInt() else state.activeColorArgb, text = txt.trim()))
            }
            pendingTextPlacement = null
        })
    }

    if (showUnsavedExitDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedExitDialog = false },
            title = { Text("Save Your Edits?", fontWeight = FontWeight.Bold) },
            text = { Text("You have ${state.annotations.size} unsaved annotation(s). Save to a PDF before exiting Edit Mode?", fontSize = 13.sp) },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { showUnsavedExitDialog = false; requestSavePdf() }) { Text("Save PDF") }
            },
            dismissButton = {
                TextButton(onClick = { showUnsavedExitDialog = false; viewModel.exitEditMode() }) { Text("Exit Without Saving") }
            }
        )
    }

    editingStickyNote?.let { note ->
        var noteText by remember(note.id) { mutableStateOf(note.text) }
        AlertDialog(
            onDismissRequest = { editingStickyNote = null },
            title = { Text("Sticky Note (Page ${note.pageIndex + 1})", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(value = noteText, onValueChange = { noteText = it }, label = { Text("Note text") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { viewModel.updateAnnotationText(note.id, noteText.trim()); editingStickyNote = null }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { viewModel.deleteAnnotation(note.id); editingStickyNote = null }) { Text("Delete", color = AcroRed) }
                    TextButton(onClick = { editingStickyNote = null }) { Text("Close") }
                }
            }
        )
    }

    pendingStickyPlacement?.let { (pageIdx, nx, ny) ->
        TextPromptDialog(title = "Add Sticky Note (Page ${pageIdx + 1})", onDismiss = { pendingStickyPlacement = null }, onConfirm = { txt ->
            if (txt.isNotBlank()) {
                viewModel.addAnnotation(PdfAnnotation(pageIndex = pageIdx, tool = AnnotationTool.STICKY_NOTE, x = nx, y = ny, colorArgb = 0xFFFACC15.toInt(), text = txt.trim()))
            }
            pendingStickyPlacement = null
        })
    }
}

@Composable
private fun PdfPageCard(
    pageWidth: Dp,
    pageIndex: Int,
    pageCount: Int,
    bitmap: Bitmap?,
    state: PdfUiState,
    onAddAnnotation: (PdfAnnotation) -> Unit,
    onRequestText: (Float, Float) -> Unit,
    onRequestSticky: (Float, Float) -> Unit,
    onDoubleTapZoom: () -> Unit,
    onWordTapped: (Int) -> Unit,
    onSuggestedCaptureTap: (SuggestedOutline) -> Unit,
    onToggleImmersive: () -> Unit,
    onStickyNoteTap: (PdfAnnotation) -> Unit,
    onSelectAnnotation: (String?) -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    val drawPoints = remember { mutableStateListOf<NormPoint>() }

    val colorFilter = when (state.readingTheme) {
        ReadingTheme.NORMAL -> null
        ReadingTheme.DARK -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(-1f,0f,0f,0f,235f, 0f,-1f,0f,0f,235f, 0f,0f,-1f,0f,235f, 0f,0f,0f,1f,0f)))
        ReadingTheme.SEPIA -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(0.95f,0f,0f,0f,12f, 0f,0.90f,0f,0f,8f, 0f,0f,0.78f,0f,0f, 0f,0f,0f,1f,0f)))
    }

    Card(shape = RoundedCornerShape(8.dp), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp), modifier = Modifier.width(pageWidth)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (bitmap != null) bitmap.width.toFloat() / bitmap.height.toFloat() else 0.77f)
                .background(Color.White)
                .onSizeChanged { boxSize = it }
                .pointerInput(state.isEditMode, state.activeTool, state.activeColorArgb, state.pendingStampText, state.pendingSignatureBytes, state.wordBoxesByPage[pageIndex], state.suggestedOutlinesByPage[pageIndex]) {
                    detectTapGestures(
                        onDoubleTap = { if (!state.isEditMode || state.activeTool == AnnotationTool.SELECT) onDoubleTapZoom() },
                        onTap = { offset ->
                            val nx = (offset.x / boxSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (offset.y / boxSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)

                            if (!state.hideAnnotations) {
                                val hitSticky = state.annotations.firstOrNull { a ->
                                    a.pageIndex == pageIndex && a.tool == AnnotationTool.STICKY_NOTE &&
                                        kotlin.math.abs(nx - a.x) < 0.06f && kotlin.math.abs(ny - a.y) < 0.05f
                                }
                                if (hitSticky != null) {
                                    onStickyNoteTap(hitSticky)
                                    return@detectTapGestures
                                }
                            }

                            if (!state.isEditMode) {
                                if (state.meConfig.showVirtualOutlines) {
                                    val hitOutline = state.suggestedOutlinesByPage[pageIndex].orEmpty().firstOrNull { o -> nx in o.x..(o.x + o.width) && ny in o.y..(o.y + o.height) }
                                    if (hitOutline != null) {
                                        onSuggestedCaptureTap(hitOutline)
                                        return@detectTapGestures
                                    }
                                }
                                val words = state.wordBoxesByPage[pageIndex].orEmpty()
                                val hitWordIdx = words.indexOfFirst { w -> nx in w.x..(w.x + w.width) && ny in w.y..(w.y + w.height) }
                                if (hitWordIdx >= 0) {
                                    onWordTapped(hitWordIdx)
                                } else {
                                    onToggleImmersive()
                                }
                                return@detectTapGestures
                            }

                            when (state.activeTool) {
                                AnnotationTool.SELECT -> {
                                    val hitAnnot = state.annotations.lastOrNull { a ->
                                        a.pageIndex == pageIndex &&
                                            nx in (a.x - 0.04f)..(a.x + a.width.coerceAtLeast(0.14f) + 0.04f) &&
                                            ny in (a.y - 0.04f)..(a.y + a.height.coerceAtLeast(0.08f) + 0.04f)
                                    }
                                    onSelectAnnotation(hitAnnot?.id)
                                }
                                AnnotationTool.TEXT -> onRequestText(nx, ny)
                                AnnotationTool.STICKY_NOTE -> onRequestSticky(nx, ny)
                                AnnotationTool.CHECKMARK -> onAddAnnotation(PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.CHECKMARK, x = nx, y = ny, colorArgb = 0xFF16A34A.toInt(), text = "✓"))
                                AnnotationTool.STAMP -> state.pendingStampText?.let { stamp -> onAddAnnotation(PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.STAMP, x = nx, y = ny, colorArgb = state.pendingStampColor, text = stamp)) }
                                AnnotationTool.SIGNATURE -> state.pendingSignatureBytes?.let { sig ->
                                    val wFrac = state.pendingSignatureWidth
                                    onAddAnnotation(PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.SIGNATURE, x = (nx - wFrac / 2f).coerceAtLeast(0.02f), y = (ny - 0.04f).coerceAtLeast(0.02f), width = wFrac, signaturePngBytes = sig))
                                }
                                else -> Unit
                            }
                        }
                    )
                }
                .pointerInput(state.isEditMode, state.activeTool, state.activeColorArgb) {
                    if (state.isEditMode && state.activeTool in listOf(AnnotationTool.HIGHLIGHT, AnnotationTool.DRAW, AnnotationTool.RECT, AnnotationTool.REDACT, AnnotationTool.UNDERLINE, AnnotationTool.STRIKE)) {
                        detectDragGestures(
                            onDragStart = { start -> dragStart = start; dragCurrent = start; drawPoints.clear(); drawPoints.add(NormPoint(start.x / boxSize.width, start.y / boxSize.height)) },
                            onDrag = { change, _ ->
                                if (state.meConfig.stylusOnlyDraw && change.type != PointerType.Stylus) return@detectDragGestures
                                change.consume(); dragCurrent = change.position
                                if (state.activeTool == AnnotationTool.DRAW) drawPoints.add(NormPoint(change.position.x / boxSize.width, change.position.y / boxSize.height))
                            },
                            onDragEnd = {
                                val s = dragStart; val e = dragCurrent
                                if (s != null && e != null) {
                                    val w = boxSize.width.coerceAtLeast(1).toFloat(); val h = boxSize.height.coerceAtLeast(1).toFloat()
                                    if (state.activeTool == AnnotationTool.DRAW) {
                                        onAddAnnotation(PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.DRAW, colorArgb = state.activeColorArgb, points = drawPoints.toList()))
                                    } else {
                                        onAddAnnotation(PdfAnnotation(pageIndex = pageIndex, tool = state.activeTool, x = minOf(s.x, e.x) / w, y = minOf(s.y, e.y) / h, width = kotlin.math.abs(e.x - s.x) / w, height = kotlin.math.abs(e.y - s.y) / h, x2 = e.x / w, y2 = e.y / h, colorArgb = if (state.activeTool == AnnotationTool.REDACT) 0xFF000000.toInt() else state.activeColorArgb))
                                    }
                                }
                                dragStart = null; dragCurrent = null; drawPoints.clear()
                            }
                        )
                    }
                }
        ) {
            if (bitmap != null) {
                Image(bitmap = bitmap.asImageBitmap(), contentDescription = "PDF Page ${pageIndex + 1}", contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.High, colorFilter = colorFilter, modifier = Modifier.fillMaxSize())
            }

            // Virtual Capture Outlines, Word Selection Highlights, & Vector Annotations
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height

                // 1. Virtual Capture Outline Suggestions in Reader Mode
                if (!state.isEditMode && state.meConfig.showVirtualOutlines) {
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    state.suggestedOutlinesByPage[pageIndex].orEmpty().forEach { o ->
                        drawRect(
                            color = Color(0xFFEC4899).copy(alpha = 0.65f),
                            topLeft = Offset(o.x * w, o.y * h),
                            size = Size(o.width * w, o.height * h),
                            style = Stroke(width = 2.5f, pathEffect = dashEffect)
                        )
                    }
                }

                // 1b. Highlight Live Search Matches directly on the page (distinct color for active match page)
                if (state.searchQuery.length >= 2) {
                    val q = state.searchQuery.lowercase()
                    val activePage = state.searchMatches.getOrNull(state.currentSearchIndex)?.pageIndex
                    val hlColor = if (activePage == pageIndex) Color(0xFFEA580C).copy(alpha = 0.55f) else Color(0xFFFACC15).copy(alpha = 0.38f)
                    state.wordBoxesByPage[pageIndex].orEmpty().forEach { wb ->
                        if (wb.text.lowercase().contains(q)) {
                            drawRect(hlColor, Offset(wb.x * w, wb.y * h), Size(wb.width * w, wb.height * h))
                        }
                    }
                }

                // 2. Selected Words Highlight in Reader Mode
                val sel = state.selectedWordIndices
                if (sel != null && sel.first == pageIndex) {
                    val words = state.wordBoxesByPage[pageIndex].orEmpty()
                    sel.second.forEach { wIdx ->
                        words.getOrNull(wIdx)?.let { wb ->
                            drawRect(Color(0xFF3B82F6).copy(alpha = 0.32f), Offset(wb.x * w, wb.y * h), Size(wb.width * w, wb.height * h))
                        }
                    }
                }

                // 3. Annotations (respects 1-tap Hide/Show Annotations toggle)
                if (!state.hideAnnotations) {
                    state.annotations.filter { it.pageIndex == pageIndex }.forEach { a ->
                        val col = Color(a.colorArgb)
                        when (a.tool) {
                            AnnotationTool.HIGHLIGHT -> drawRect(col.copy(alpha = 0.36f), Offset(a.x * w, a.y * h), Size(a.width * w, a.height * h))
                            AnnotationTool.UNDERLINE -> drawLine(col, Offset(a.x * w, (a.y + a.height) * h), Offset((a.x + a.width) * w, (a.y + a.height) * h), strokeWidth = 4f)
                            AnnotationTool.STRIKE -> drawLine(col, Offset(a.x * w, (a.y + a.height * 0.5f) * h), Offset((a.x + a.width) * w, (a.y + a.height * 0.5f) * h), strokeWidth = 4f)
                            AnnotationTool.REDACT -> drawRect(Color.Black, Offset(a.x * w, a.y * h), Size(a.width * w, a.height * h))
                            AnnotationTool.RECT -> drawRect(col, Offset(a.x * w, a.y * h), Size(a.width * w, a.height * h), style = Stroke(width = 4f))
                            AnnotationTool.DRAW -> if (a.points.size > 1) {
                                val strokeW = when (state.editSizeLevel) { 0 -> 3f; 1 -> 5.5f; else -> 9f }
                                val p = Path().apply { moveTo(a.points.first().x * w, a.points.first().y * h); a.points.drop(1).forEach { lineTo(it.x * w, it.y * h) } }
                                drawPath(p, col, style = Stroke(width = strokeW))
                            }
                            AnnotationTool.STICKY_NOTE -> drawCircle(Color(0xFFFACC15), radius = 14f, center = Offset(a.x * w, a.y * h))
                            else -> Unit
                        }
                    }
                }
            }

            // Live Compose overlays for TEXT, STAMP, CHECKMARK, SIGNATURE (respects hideAnnotations)
            if (!state.hideAnnotations && boxSize.width > 1 && boxSize.height > 1) {
                val density = androidx.compose.ui.platform.LocalDensity.current
                state.annotations.filter { it.pageIndex == pageIndex }.forEach { a ->
                    val xDp = with(density) { (a.x * boxSize.width).toDp() }
                    val yDp = with(density) { (a.y * boxSize.height).toDp() }
                    when (a.tool) {
                        AnnotationTool.TEXT -> Text(
                            text = a.text,
                            color = Color(a.colorArgb),
                            fontSize = when (state.editSizeLevel) { 0 -> 10.sp; 1 -> 13.sp; else -> 17.sp },
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.offset(x = xDp, y = yDp)
                        )
                        AnnotationTool.CHECKMARK -> Text(
                            text = "✓",
                            color = Color(a.colorArgb),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.offset(x = xDp, y = yDp)
                        )
                        AnnotationTool.STAMP -> Surface(
                            color = Color(a.colorArgb).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(4.dp),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(a.colorArgb)),
                            modifier = Modifier.offset(x = xDp, y = yDp)
                        ) {
                            Text(a.text, color = Color(a.colorArgb), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        AnnotationTool.SIGNATURE -> a.signaturePngBytes?.let { bytes ->
                            val sigBmp = remember(bytes) { android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                            if (sigBmp != null) {
                                val wDp = with(density) { (a.width * boxSize.width).toDp() }
                                Image(
                                    bitmap = sigBmp.asImageBitmap(),
                                    contentDescription = "Signature",
                                    modifier = Modifier.offset(x = xDp, y = yDp).width(wDp)
                                )
                            }
                        }
                        else -> Unit
                    }
                }
            }

            state.watermark?.let { wm ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = wm.text, color = Color(wm.colorArgb).copy(alpha = wm.opacity), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            state.headerFooter?.let { hf ->
                if (hf.header.isNotBlank()) Text(hf.header, fontSize = 10.sp, color = Color.DarkGray, modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp))
                val footerTxt = buildList { if (hf.footer.isNotBlank()) add(hf.footer); if (hf.includePageNumbers) add("Page ${pageIndex + 1} of $pageCount") }.joinToString(" · ")
                if (footerTxt.isNotBlank()) Text(footerTxt, fontSize = 10.sp, color = Color.DarkGray, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DrawerSidebarContent(
    state: PdfUiState,
    onJumpToPage: (Int) -> Unit,
    onAddBookmark: () -> Unit,
    onDeleteAnnot: (String) -> Unit,
    onOpenHistory: (HistoryEntry) -> Unit,
    onToggleBasicMode: (Boolean) -> Unit,
    onOpenComfort: () -> Unit,
    onOpenBossMode: () -> Unit,
    onPhotoToPdf: () -> Unit,
    onSecurityLock: () -> Unit,
    onOnlineAi: () -> Unit,
    onOrganize: () -> Unit,
    onMerge: () -> Unit,
    onSplit: () -> Unit,
    onCompress: () -> Unit,
    onProtect: () -> Unit,
    onFlatten: () -> Unit,
    onFillForm: () -> Unit,
    onQrScanner: () -> Unit,
    onTranslate: () -> Unit,
    onWatermark: () -> Unit,
    onHeaderFooter: () -> Unit,
    onExtractText: () -> Unit,
    onExportPng: () -> Unit,
    onProperties: () -> Unit,
    onSaveUnlockedCopy: () -> Unit,
    onToggleStarHistory: (String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0=All Tools, 1=Pages, 2=History/Marks, 3=Settings
    val hist = if (state.isInMeMode) state.meHistory else state.normalHistory
    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (state.isInMeMode) "BOSS Menu" else "DocCraft Menu", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Surface(color = Color(0xFF059669).copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                Text("100% FREE", color = Color(0xFF34D399), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
            }
        }
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Tools", fontSize = 11.sp) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Pages", fontSize = 11.sp) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("History", fontSize = 11.sp) })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Settings", fontSize = 11.sp) })
        }
        Spacer(Modifier.height(10.dp))
        when (selectedTab) {
            0 -> Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ToolSheetRow(Icons.Default.Shield, if (state.isInMeMode) "BOSS Mode Vault" else "Enter BOSS Mode", "Separate PIN & Hidden Vault", onOpenBossMode, Color(0xFF6366F1))
                ToolSheetRow(Icons.Default.CameraAlt, "Photo / Camera to PDF", "Scan, 4-Edge Crop & AI Polish", onPhotoToPdf, Color(0xFF06B6D4))
                ToolSheetRow(Icons.Default.Translate, "Translate & Read PDF", "8 Offline Languages", onTranslate, Color(0xFF10B981))
                ToolSheetRow(Icons.Default.Lock, "Edit Lock (${if (state.isEditLockEnabled) "ON" else "OFF"})", "4-Digit PIN & Biometrics", onSecurityLock, Color(0xFFF59E0B))
                ToolSheetRow(Icons.Default.AutoAwesome, "AI Mode (${if (state.isOnlineAiEnabled) "Online" else "Offline"})", "Toggle Gemini AI redrafting", onOnlineAi, Color(0xFF8B5CF6))
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                ToolSheetRow(Icons.Default.GridView, "Organize Pages", "Reorder, rotate, delete, insert", onOrganize, Color(0xFF0EA5E9))
                ToolSheetRow(Icons.Default.CallMerge, "Merge PDFs", "Combine multiple PDFs", onMerge, Color(0xFF14B8A6))
                ToolSheetRow(Icons.Default.ContentCut, "Split Pages", "Extract page ranges", onSplit, Color(0xFFF43F5E))
                ToolSheetRow(Icons.Default.Compress, "Compress PDF", "100% offline size reduction", onCompress, Color(0xFFF97316))
                ToolSheetRow(Icons.Default.VpnKey, "Password-Protect", "Encrypt PDF with password", onProtect, Color(0xFFEF4444))
                if (state.wasUnlockedFromPassword) {
                    ToolSheetRow(Icons.Default.LockOpen, "Save Unlocked Copy", "Save decrypted PDF without password", onSaveUnlockedCopy, Color(0xFF10B981))
                }
                ToolSheetRow(Icons.Default.VerifiedUser, "Save Flattened PDF", "Non-editable legal copy", onFlatten, Color(0xFF059669))
                ToolSheetRow(Icons.Default.EditNote, if (state.formFields.isNotEmpty()) "Fill Form (${state.formFields.size})" else "Fill Interactive Form", "Native PDF form fields", onFillForm, Color(0xFF3B82F6))
                ToolSheetRow(Icons.Default.QrCodeScanner, "QR & Barcode Scanner", "Offline code scanner", onQrScanner, Color(0xFFA855F7))
                ToolSheetRow(Icons.Default.WaterDrop, "Add Watermark", "Diagonal watermark stamp", onWatermark, Color(0xFF06B6D4))
                ToolSheetRow(Icons.Default.FormatListNumbered, "Headers & Numbers", "Auto page numbers", onHeaderFooter, Color(0xFF6366F1))
                ToolSheetRow(Icons.Default.Description, "Extract All Text", "Copy or AI-summarize text", onExtractText, Color(0xFF64748B))
                ToolSheetRow(Icons.Default.Image, "Export Page as PNG", "High-resolution page image", onExportPng, Color(0xFFEC4899))
                ToolSheetRow(Icons.Default.Info, "Document Properties", "View & edit PDF metadata", onProperties, Color(0xFF3B82F6))
            }
            1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.pageCount) { idx ->
                    val bmp = state.thumbnails[idx]
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).border(if (idx == state.currentPage) 2.dp else 1.dp, if (idx == state.currentPage) AcroRed else Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(8.dp)).clickable { onJumpToPage(idx) }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = "Thumb ${idx + 1}", modifier = Modifier.size(48.dp, 64.dp))
                        Text("Page ${idx + 1}", fontWeight = FontWeight.Medium)
                    }
                }
            }
            2 -> Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onAddBookmark, modifier = Modifier.fillMaxWidth()) { Text("Bookmark Page ${state.currentPage + 1}") }
                if (state.bookmarks.isNotEmpty()) {
                    Text("Bookmarks", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                    state.bookmarks.forEach { b ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(b.pageIndex) }.padding(6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(b.title, fontSize = 12.sp); Text("p.${b.pageIndex + 1}", fontSize = 11.sp, color = AcroRed)
                        }
                    }
                }
                HorizontalDivider()
                Text("Recent Documents", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                hist.forEach { h ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (h.isStarred) Color(0xFFF59E0B).copy(alpha = 0.14f) else Color.Gray.copy(alpha = 0.12f)).clickable { onOpenHistory(h) }.padding(horizontal = 8.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (h.isStarred) "★" else "☆",
                            color = if (h.isStarred) Color(0xFFF59E0B) else Color.Gray,
                            fontSize = 15.sp,
                            modifier = Modifier.clickable { onToggleStarHistory(h.sourcePath) }.padding(end = 6.dp)
                        )
                        Text(h.name, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1)
                        Text("p.${h.lastPage + 1}", fontSize = 11.sp, color = AcroRed, fontWeight = FontWeight.Bold)
                    }
                }
                if (state.annotations.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Annotations (${state.annotations.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                    state.annotations.forEach { a ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(a.pageIndex) }.padding(4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${a.tool.label} (p.${a.pageIndex + 1})", fontSize = 12.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteAnnot(a.id) }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Delete, "Delete", tint = AcroRed, modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
            }
            else -> Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Interface Mode", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Choose Basic Mode for a clean, distraction-free everyday toolbar, or Pro Mode for all studio shortcuts at the top.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = state.meConfig.isBasicMode,
                        onClick = { onToggleBasicMode(true) },
                        label = { Text("Basic Mode", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !state.meConfig.isBasicMode,
                        onClick = { onToggleBasicMode(false) },
                        label = { Text("Pro Studio", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider()
                ToolSheetRow(Icons.Default.Brightness6, "Reading Comfort & Keys", "Brightness, Blue-Light Filter & Volume-Key Paging", onOpenComfort, Color(0xFFF59E0B))
                ToolSheetRow(Icons.Default.Lock, "Edit & Save PIN Lock", if (state.isEditLockEnabled) "Enabled (Tap to disable)" else "Disabled (Tap to set PIN)", onSecurityLock, Color(0xFFEF4444))
                ToolSheetRow(Icons.Default.Shield, "BOSS Mode Vault & Themes", "Wallpapers, Accents & Hidden PDFs", onOpenBossMode, Color(0xFF6366F1))
                ToolSheetRow(Icons.Default.AutoAwesome, "AI Assistant Settings", if (state.isOnlineAiEnabled) "Online Gemini Active" else "100% Offline Built-in", onOnlineAi, Color(0xFF8B5CF6))
            }
        }
    }
}
