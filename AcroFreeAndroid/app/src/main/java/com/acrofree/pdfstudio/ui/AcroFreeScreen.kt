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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.input.pointer.PointerType
import kotlinx.coroutines.delay
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
    onFlattenPdfClick: () -> Unit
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
            scope.launch { delay(120); showMeVaultDialog = true }
            return
        }
        if (!state.hasVaultPinConfigured) {
            pinError = null
            pinDialogMode = "vault_setup"
        } else {
            pinError = null
            pinDialogMode = "vault_unlock"
        }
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
                    onOpenHistory = { h -> viewModel.openHistoryEntry(h); scope.launch { drawerState.close() } }, onCloseDrawer = { scope.launch { drawerState.close() } }, onBossMode = { requestEnterMeMode() }, onPhotoToPdf = { showPhotoToPdfDialog = true }, onTranslatePdf = { showTranslateDialog = true }, onEditLock = { if (state.isEditLockEnabled) viewModel.disableEditLock() else { pinError = null; pinDialogMode = "edit_setup" } }, onAiMode = { showOnlineAiDialog = true }, onOrganizePages = { showOrganizeDialog = true }, onMerge = onMergePdfsClick, onSplit = { showSplitDialog = true }, onCompress = { showCompressDialog = true }, onProtect = { showProtectDialog = true }, onFlatten = onFlattenPdfClick, onFillForm = { showFormFillerDialog = true }, onQrScanner = { showQrDialog = true }, onWatermark = { showWatermarkDialog = true }, onHeaderFooter = { showHeaderFooterDialog = true }, onExtractText = { viewModel.extractAllTextAsync { extractedText = it } }, onExportPng = onExportPngClick, onProperties = { showPropertiesDialog = true }, onReadingComfort = { showComfortDialog = true }, onSetBasicMode = { basic -> viewModel.updateMeConfig(state.meConfig.copy(isBasicMode = basic)) }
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
                                IconButton(onClick = { viewModel.undo() }, enabled = state.canUndo) { Icon(Icons.Default.Undo, "Undo", tint = Color.White) }
                                IconButton(onClick = { viewModel.redo() }, enabled = state.canRedo) { Icon(Icons.Default.Redo, "Redo", tint = Color.White) }
                                Button(
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF991B1B)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    onClick = { viewModel.exitEditMode() }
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
                                        Surface(color = (if (state.isInMeMode) accentColor else Color(0xFF059669)).copy(alpha = 0.22f), shape = RoundedCornerShape(4.dp)) {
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
                                    Icon(Icons.Default.WaterDrop, "Liquid Mode", tint = if (state.isLiquidMode) Color(0xFF22D3EE) else LocalContentColor.current)
                                }
                                IconButton(onClick = { viewModel.openSmartCaptureForRegion(state.currentPage, 0.08f, 0.12f, 0.84f, 0.5f) }) {
                                    Icon(Icons.Default.Crop, "Smart Capture")
                                }
                                IconButton(onClick = { requestEnterMeMode() }) {
                                    Icon(Icons.Default.Shield, "BOSS Mode Vault", tint = if (state.isInMeMode) accentColor else LocalContentColor.current)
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
                                IconButton(onClick = onOpenPdfClick, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.FolderOpen, "Open", modifier = Modifier.size(18.dp), tint = Color(0xFF38BDF8)) }
                                IconButton(onClick = { showSearchBar = !showSearchBar }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Search, "Search", modifier = Modifier.size(18.dp), tint = Color(0xFFFBBF24)) }
                                IconButton(onClick = { viewModel.cycleReadingTheme() }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Visibility, "Theme", modifier = Modifier.size(18.dp), tint = Color(0xFFA78BFA)) }
                                IconButton(onClick = { showJumpPageDialog = true }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.MenuBook, "Jump to Page", modifier = Modifier.size(18.dp), tint = Color(0xFF34D399)) }
                                if (!state.meConfig.isBasicMode) {
                                IconButton(onClick = { showTranslateDialog = true }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Translate, "Translate PDF", tint = if (state.isTranslateReaderMode) Color(0xFF34D399) else LocalContentColor.current, modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { viewModel.toggleReadAloud() }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.VolumeUp, "Speak", tint = if (state.isSpeaking) AcroRed else LocalContentColor.current, modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { viewModel.toggleImmersiveMode() }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Fullscreen, "Immersive Mode", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { viewModel.cycleViewMode() }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.AutoStories, "View Mode (Scroll / 2-Page / Single)", tint = if (state.viewMode == ViewMode.TWO_PAGE_SPREAD) AcroRed else LocalContentColor.current, modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { showComfortDialog = true }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Brightness6, "Brightness & Comfort", tint = if (state.blueLightFilter > 0.01f) Color(0xFFF59E0B) else LocalContentColor.current, modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { viewModel.toggleHideAnnotations() }, modifier = Modifier.size(32.dp)) { Icon(if (state.hideAnnotations) Icons.Default.LayersClear else Icons.Default.Layers, "Hide/Show Annotations", tint = if (state.hideAnnotations) AcroRed else LocalContentColor.current, modifier = Modifier.size(18.dp)) }
                                if (state.formFields.isNotEmpty()) {
                                    FilterChip(selected = true, onClick = { showFormFillerDialog = true }, label = { Text("Fill Form (${state.formFields.size})", fontSize = 10.sp) })
                                }
                                IconButton(onClick = { viewModel.zoomOut() }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.ZoomOut, "Zoom Out", modifier = Modifier.size(16.dp)) }
                                Text("${(state.zoom * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { viewModel.resetZoom() }.padding(horizontal = 2.dp))
                                IconButton(onClick = { viewModel.zoomIn() }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.ZoomIn, "Zoom In", modifier = Modifier.size(16.dp)) }
                                IconButton(onClick = { viewModel.toggleAutoScroll() }, modifier = Modifier.size(30.dp)) {
                                    Icon(if (state.isAutoScrolling) Icons.Default.PauseCircle else Icons.Default.PlayCircle, "Auto Scroll", tint = if (state.isAutoScrolling) AcroRed else LocalContentColor.current, modifier = Modifier.size(18.dp))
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
                                Surface(shape = RoundedCornerShape(12.dp), color = if (state.meConfig.isBasicMode) Color(0xFF334155) else accentColor.copy(alpha = 0.2f), modifier = Modifier.clickable { viewModel.updateMeConfig(state.meConfig.copy(isBasicMode = !state.meConfig.isBasicMode)) }) { Text(if (state.meConfig.isBasicMode) "Basic" else "Pro", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (state.meConfig.isBasicMode) Color.White else accentColor, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                            }
                        }
                    }

                    if (showSearchBar) {
                        Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(value = searchInput, onValueChange = { searchInput = it }, placeholder = { Text("Find in PDF...", fontSize = 13.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                                Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { viewModel.search(searchInput) }) { Text("Find", fontSize = 12.sp) }
                                if (state.searchMatches.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.stepSearch(-1) }) { Icon(Icons.Default.KeyboardArrowUp, "Prev") }
                                    IconButton(onClick = { viewModel.stepSearch(1) }) { Icon(Icons.Default.KeyboardArrowDown, "Next") }
                                }
                            }
                            if (state.searchMatches.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 125.dp).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text("${state.searchMatches.size} matches — tap any result to jump:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                                    state.searchMatches.take(15).forEachIndexed { idx, m ->
                                        val isCur = idx == state.currentSearchIndex
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(if (isCur) AcroRed.copy(alpha = 0.18f) else Color.Gray.copy(alpha = 0.1f)).clickable { viewModel.setCurrentPage(m.pageIndex) }.padding(horizontal = 8.dp, vertical = 4.dp),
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.adjustLiquidFontSize(-2) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("A-", fontSize = 12.sp) }
                                OutlinedButton(onClick = { viewModel.adjustLiquidFontSize(2) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("A+", fontSize = 12.sp) }
                            }
                        }
                        SelectionContainer {
                            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                val text = state.extractedPagesText[state.currentPage].orEmpty().ifBlank { "No reflowable text detected on this page." }
                                Text(text, color = txtColor, fontSize = state.liquidFontSize.sp, lineHeight = (state.liquidFontSize * 1.45f).sp)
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
                                                onToggleImmersive = { viewModel.toggleImmersiveMode() }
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
                                        onToggleImmersive = { viewModel.toggleImmersiveMode() }
                                    )
                                }
                            }
                        }
                    }
                

                // Warm Blue-Light Reading Comfort Overlay
                if (state.blueLightFilter > 0.01f) {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFF9800).copy(alpha = state.blueLightFilter)))
                }
                if (state.pageCount > 1) { var isScrubbing by remember { mutableStateOf(false) }; var scrubberHeightPx by remember { mutableStateOf(1f) }; Box(modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(0.75f).width(28.dp).onSizeChanged { scrubberHeightPx = it.height.toFloat().coerceAtLeast(1f) }.pointerInput(state.pageCount) { detectVerticalDragGestures(onDragStart = { isScrubbing = true }, onDragEnd = { isScrubbing = false }, onDragCancel = { isScrubbing = false }, onVerticalDrag = { change, _ -> change.consume(); val fraction = (change.position.y / scrubberHeightPx).coerceIn(0f, 1f); val targetPage = (fraction * (state.pageCount - 1)).toInt().coerceIn(0, state.pageCount - 1); scope.launch { vListState.scrollToItem(targetPage) } }) }) { val progress = state.currentPage.toFloat() / (state.pageCount - 1).toFloat(); Box(modifier = Modifier.align(Alignment.TopEnd).padding(end = 4.dp, top = (progress * 200).dp).width(if (isScrubbing) 8.dp else 4.dp).height(36.dp).clip(RoundedCornerShape(4.dp)).background(if (isScrubbing) Color(0xFF3B82F6) else Color.White.copy(alpha = 0.45f))); if (isScrubbing) { Surface(color = Color(0xEE18181B), shape = RoundedCornerShape(8.dp), modifier = Modifier.align(Alignment.CenterEnd).padding(end = 34.dp)) { Text("Page ${state.currentPage + 1} / ${state.pageCount}", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) } } } }
                }
                if (state.searchMatches.isNotEmpty()) { Surface(color = Color(0xFF18181B), shape = RoundedCornerShape(12.dp), shadowElevation = 8.dp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)) { Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { val total = state.searchMatches.size; val current = (state.currentSearchIndex + 1).coerceIn(1, total); Text("Match $current / $total", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium); TextButton(onClick = { val idx = if (state.currentSearchIndex > 0) state.currentSearchIndex - 1 else total - 1; viewModel.jumpToSearchMatch(idx) }) { Text("Prev", color = Color(0xFF60A5FA), fontSize = 12.sp) }; TextButton(onClick = { val idx = (state.currentSearchIndex + 1) % total; viewModel.jumpToSearchMatch(idx) }) { Text("Next", color = Color(0xFF60A5FA), fontSize = 12.sp) }; IconButton(onClick = { viewModel.clearSearch() }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Close, contentDescription = "Close search", tint = Color.White) } } } }
                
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
            onApplySignature = { bytes -> showSignDialog = false; viewModel.setPendingSignature(bytes) },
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
onSendPdfToGeminiApp = { showOnlineAiDialog = false; viewModel.openCurrentPdfInGeminiApp(context) },
onOpenGeminiWebWithText = { showOnlineAiDialog = false; viewModel.openGeminiWebWithPdfText(context) },
onOpenAiStudio = { runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://aistudio.google.com/apikey"))) } },
onTestAndSaveKey = { key, cb -> viewModel.testGeminiApiKey(key, cb) },
onAskGemini = { q, cb -> viewModel.askGeminiAboutPdf(q, cb) },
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
        CompressPdfDialog(onDismiss = { showCompressDialog = false }, onCompress = { lvl -> showCompressDialog = false; onCompressPdfReady(lvl) })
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
            onDismiss = { showComfortDialog = false }
        )
    }

    if (showFormFillerDialog) {
        FormFillerDialog(
            fields = state.formFields,
            onDismiss = { showFormFillerDialog = false },
            onSave = { updated -> showFormFillerDialog = false; viewModel.applyFormFields(updated) }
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
    onToggleImmersive: () -> Unit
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

                            if (!state.isEditMode) {
                                // Check if user tapped a Suggested Capture outline first, else select word
                                val words = state.wordBoxesByPage[pageIndex].orEmpty()
                                val hitWordIdx = words.indexOfFirst { w -> nx in w.x..(w.x + w.width) && ny in w.y..(w.y + w.height) }
                                if (hitWordIdx >= 0) {
                                    onWordTapped(hitWordIdx)
                                } else {
                                    val hitOutline = if (state.meConfig.showVirtualOutlines) {
                                        state.suggestedOutlinesByPage[pageIndex].orEmpty().firstOrNull { o -> nx in o.x..(o.x + o.width) && ny in o.y..(o.y + o.height) }
                                    } else null
                                    if (hitOutline != null) {
                                        onSuggestedCaptureTap(hitOutline)
                                    } else {
                                        onToggleImmersive()
                                    }
                                }
                                return@detectTapGestures
                            }

                            when (state.activeTool) {
                                AnnotationTool.TEXT -> onRequestText(nx, ny)
                                AnnotationTool.STICKY_NOTE -> onRequestSticky(nx, ny)
                                AnnotationTool.CHECKMARK -> onAddAnnotation(PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.CHECKMARK, x = nx, y = ny, colorArgb = 0xFF16A34A.toInt(), text = "✓"))
                                AnnotationTool.STAMP -> state.pendingStampText?.let { stamp -> onAddAnnotation(PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.STAMP, x = nx, y = ny, colorArgb = state.pendingStampColor, text = stamp)) }
                                AnnotationTool.SIGNATURE -> state.pendingSignatureBytes?.let { sig -> onAddAnnotation(PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.SIGNATURE, x = (nx - 0.14f).coerceAtLeast(0.02f), y = (ny - 0.04f).coerceAtLeast(0.02f), width = 0.28f, signaturePngBytes = sig)) }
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

                // 1b. Highlight Live Search Matches directly on the page
                if (state.searchQuery.length >= 2) {
                    val q = state.searchQuery.lowercase()
                    state.wordBoxesByPage[pageIndex].orEmpty().forEach { wb ->
                        if (wb.text.lowercase().contains(q)) {
                            drawRect(Color(0xFFF59E0B).copy(alpha = 0.45f), Offset(wb.x * w, wb.y * h), Size(wb.width * w, wb.height * h))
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
                                val p = Path().apply { moveTo(a.points.first().x * w, a.points.first().y * h); a.points.drop(1).forEach { lineTo(it.x * w, it.y * h) } }
                                drawPath(p, col, style = Stroke(width = 5f))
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
                            fontSize = 12.sp,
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
@Composable
private fun DrawerSidebarContent(state: PdfUiState, onJumpToPage: (Int) -> Unit, onAddBookmark: () -> Unit, onDeleteAnnot: (String) -> Unit, onOpenHistory: (HistoryEntry) -> Unit, onCloseDrawer: () -> Unit, onBossMode: () -> Unit, onPhotoToPdf: () -> Unit, onTranslatePdf: () -> Unit, onEditLock: () -> Unit, onAiMode: () -> Unit, onOrganizePages: () -> Unit, onMerge: () -> Unit, onSplit: () -> Unit, onCompress: () -> Unit, onProtect: () -> Unit, onFlatten: () -> Unit, onFillForm: () -> Unit, onQrScanner: () -> Unit, onWatermark: () -> Unit, onHeaderFooter: () -> Unit, onExtractText: () -> Unit, onExportPng: () -> Unit, onProperties: () -> Unit, onReadingComfort: () -> Unit, onSetBasicMode: (Boolean) -> Unit) {
var selectedTab by remember { mutableStateOf(0) }; val hist = if (state.isInMeMode) state.meHistory else state.normalHistory
    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) { Text(if (state.isInMeMode) "BOSS Mode Studio" else "AcroFree Studio", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp)); TabRow(selectedTabIndex = selectedTab) { Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Tools", fontSize = 11.sp) }); Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Pages", fontSize = 11.sp) }); Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("History", fontSize = 11.sp) }); Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Settings", fontSize = 11.sp) }) }; Spacer(Modifier.height(10.dp)); when (selectedTab) {
     0 -> Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) { ToolSheetRow(icon = Icons.Default.List, title = "Organize Pages", subtitle = "Reorder, rotate & delete pages", badgeColor = Color(0xFF1E88E5), onClick = { onCloseDrawer(); onOrganizePages() }); ToolSheetRow(icon = Icons.Default.Add, title = "Merge PDFs", subtitle = "Combine multiple PDF files", badgeColor = Color(0xFF43A047), onClick = { onCloseDrawer(); onMerge() }); ToolSheetRow(icon = Icons.Default.Menu, title = "Split PDF", subtitle = "Extract page ranges", badgeColor = Color(0xFFFB8C00), onClick = { onCloseDrawer(); onSplit() }); ToolSheetRow(icon = Icons.Default.Refresh, title = "Compress PDF", subtitle = "Reduce file size", badgeColor = Color(0xFF8E24AA), onClick = { onCloseDrawer(); onCompress() }); ToolSheetRow(icon = Icons.Default.Lock, title = "Protect PDF", subtitle = "Add password encryption", badgeColor = Color(0xFFE53935), onClick = { onCloseDrawer(); onProtect() }); ToolSheetRow(icon = Icons.Default.CheckCircle, title = "Flatten PDF", subtitle = "Bake annotations permanently", badgeColor = Color(0xFF00ACC1), onClick = { onCloseDrawer(); onFlatten() }); ToolSheetRow(icon = Icons.Default.Edit, title = "Fill Form", subtitle = "Complete PDF form fields", badgeColor = Color(0xFF3949AB), onClick = { onCloseDrawer(); onFillForm() }); ToolSheetRow(icon = Icons.Default.Search, title = "QR Scanner", subtitle = "Scan QR & barcodes", badgeColor = Color(0xFFD81B60), onClick = { onCloseDrawer(); onQrScanner() }); ToolSheetRow(icon = Icons.Default.Create, title = "Watermark", subtitle = "Add custom watermark", badgeColor = Color(0xFF00897B), onClick = { onCloseDrawer(); onWatermark() }); ToolSheetRow(icon = Icons.Default.DateRange, title = "Header & Footer", subtitle = "Add page numbers & headers", badgeColor = Color(0xFFF4511E), onClick = { onCloseDrawer(); onHeaderFooter() }); ToolSheetRow(icon = Icons.Default.Send, title = "Extract Text", subtitle = "Copy all text from PDF", badgeColor = Color(0xFF7CB342), onClick = { onCloseDrawer(); onExtractText() }); ToolSheetRow(icon = Icons.Default.Share, title = "Export as PNG", subtitle = "Save pages as images", badgeColor = Color(0xFF5E35B1), onClick = { onCloseDrawer(); onExportPng() }); ToolSheetRow(icon = Icons.Default.Add, title = "Photo to PDF", subtitle = "Convert images to PDF", badgeColor = Color(0xFFFFB300), onClick = { onCloseDrawer(); onPhotoToPdf() }); ToolSheetRow(icon = Icons.Default.Info, title = "Translate PDF", subtitle = "Translate document text", badgeColor = Color(0xFF039BE5), onClick = { onCloseDrawer(); onTranslatePdf() }); ToolSheetRow(icon = Icons.Default.Info, title = "Properties", subtitle = "View document metadata", badgeColor = Color(0xFF6D4C41), onClick = { onCloseDrawer(); onProperties() }); ToolSheetRow(icon = Icons.Default.Lock, title = "Edit Lock", subtitle = "Toggle read-only mode", badgeColor = Color(0xFFC0CA33), onClick = { onCloseDrawer(); onEditLock() }); ToolSheetRow(icon = Icons.Default.Face, title = "BOSS Mode", subtitle = "Switch private workspace", badgeColor = Color(0xFF546E7A), onClick = { onCloseDrawer(); onBossMode() }); ToolSheetRow(icon = Icons.Default.Star, title = "AI Assistant", subtitle = "Ask AI about this PDF", badgeColor = Color(0xFFEC407A), onClick = { onCloseDrawer(); onAiMode() }) }
     1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(state.pageCount) { idx -> val bmp = state.thumbnails[idx]; Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).border(if (idx == state.currentPage) 2.dp else 1.dp, if (idx == state.currentPage) AcroRed else Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(8.dp)).clickable { onJumpToPage(idx) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = "Thumb ${idx + 1}", modifier = Modifier.size(48.dp, 64.dp)); Text("Page ${idx + 1}", fontWeight = FontWeight.Medium) } } }
     2 -> Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) { Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onAddBookmark, modifier = Modifier.fillMaxWidth()) { Text("Bookmark Page ${state.currentPage + 1}") }; if (state.bookmarks.isNotEmpty()) { Text("Bookmarks", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)); state.bookmarks.forEach { b -> Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color.Gray.copy(alpha = 0.08f)).clickable { onJumpToPage(b.pageIndex) }.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(b.title); Text("P.${b.pageIndex + 1}", color = AcroRed) } } }; if (hist.isNotEmpty()) { Text("Recent History", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)); hist.forEach { h -> Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color.Gray.copy(alpha = 0.08f)).clickable { onOpenHistory(h) }.padding(10.dp)) { Text(h.name, fontWeight = FontWeight.Medium, maxLines = 1); Text("Page ${h.lastPage + 1}", fontSize = 11.sp, color = Color.Gray) } } }; if (state.annotations.isNotEmpty()) { Text("Annotations", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)); state.annotations.forEach { a -> Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color.Gray.copy(alpha = 0.08f)).padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("${a.tool.label} (P.${a.pageIndex + 1})", fontSize = 12.sp, modifier = Modifier.weight(1f).clickable { onJumpToPage(a.pageIndex) }); IconButton(onClick = { onDeleteAnnot(a.id) }) { Icon(Icons.Default.Delete, contentDescription = "Del", tint = AcroRed) } } } } }
     3 -> Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text("Workspace Mode", fontWeight = FontWeight.SemiBold, fontSize = 13.sp); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChip(selected = state.meConfig.isBasicMode, onClick = { onSetBasicMode(true) }, label = { Text("Basic Mode") }); FilterChip(selected = !state.meConfig.isBasicMode, onClick = { onSetBasicMode(false) }, label = { Text("Pro Studio") }) }; Spacer(Modifier.height(4.dp)); ToolSheetRow(icon = Icons.Default.Info, title = "Reading Comfort", subtitle = "Brightness, sepia & night filter", badgeColor = Color(0xFF00897B), onClick = { onCloseDrawer(); onReadingComfort() }); ToolSheetRow(icon = Icons.Default.Lock, title = "Edit Lock", subtitle = "Toggle read-only protection", badgeColor = Color(0xFFE53935), onClick = { onCloseDrawer(); onEditLock() }); ToolSheetRow(icon = Icons.Default.Face, title = "BOSS Mode", subtitle = "Switch private workspace", badgeColor = Color(0xFF3949AB), onClick = { onCloseDrawer(); onBossMode() }); ToolSheetRow(icon = Icons.Default.Star, title = "AI Assistant", subtitle = "Ask AI about this PDF", badgeColor = Color(0xFF8E24AA), onClick = { onCloseDrawer(); onAiMode() }) } } } }
