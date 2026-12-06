package com.acrofree.pdfstudio.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
    onCompressTargetKbReady: (Int) -> Unit,
    onProtectPdfReady: (String) -> Unit,
    onUnlockPdfReady: (String) -> Unit,
    onScrubMetadataReady: () -> Unit,
    onPickQrGalleryClick: () -> Unit,
    onTakeQrCameraClick: () -> Unit,
    onBackupVaultClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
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
    var showUnlockDialog by remember { mutableStateOf(false) }
    var showPrivacyScrubberDialog by remember { mutableStateOf(false) }
    var showStudyNotebookDialog by remember { mutableStateOf(false) }
    var showQuickRecipesDialog by remember { mutableStateOf(false) }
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
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.showStatus(null)
        }
    }

    LaunchedEffect(state.photoDrafts.size) {
        if (state.photoDrafts.isNotEmpty()) showPhotoToPdfDialog = true
    }

    fun requestEnterEditMode() {
        if (!state.isEditLockEnabled) {
            viewModel.enterEditMode()
        } else if (viewModel.lockManager.canUseBiometrics(context)) {
            viewModel.lockManager.promptBiometric(
                activity = activity,
                title = "Unlock Edit Mode",
                subtitle = "Authenticate to modify this PDF",
                onSuccess = { viewModel.enterEditMode() },
                onError = { pinError = null; pinDialogMode = "edit_unlock" }
            )
        } else {
            pinError = null
            pinDialogMode = "edit_unlock"
        }
    }

    fun requestSavePdf() {
        if (!state.isEditLockEnabled) {
            onSavePdfClick()
        } else if (viewModel.lockManager.canUseBiometrics(context)) {
            viewModel.lockManager.promptBiometric(
                activity = activity,
                title = "Confirm Save Changes",
                subtitle = "Authenticate to save your edited PDF",
                onSuccess = { onSavePdfClick() },
                onError = { pinError = null; pinDialogMode = "save_unlock" }
            )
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
        if (!state.hasVaultPinConfigured) {
            pinError = null
            pinDialogMode = "vault_setup"
        } else if (viewModel.lockManager.canUseBiometrics(context)) {
            viewModel.lockManager.promptBiometric(
                activity = activity,
                title = "Unlock BOSS Mode Vault",
                subtitle = "Enter your Private Parallel Space",
                onSuccess = { viewModel.unlockAndEnterMeMode(); showMeVaultDialog = true },
                onError = { pinError = null; pinDialogMode = "vault_unlock" }
            )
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
                    onOpenHistory = { h -> viewModel.openHistoryEntry(h); scope.launch { drawerState.close() } },
                    onToggleFavorite = { path -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); viewModel.toggleFavoriteHistory(path) }
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                Column {
                    if (state.isEditMode) {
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
                        // Adaptive Ambient Glass Header (Safe Reader / Translate / BOSS Mode)
                        val headerBg by animateColorAsState(
                            targetValue = when {
                                state.isTranslateReaderMode -> Color(0xFF062B28)
                                state.isInMeMode -> Color(0xFF0B1633)
                                else -> Color(0xFF090D16)
                            },
                            label = "headerBg"
                        )
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = headerBg, titleContentColor = Color(0xFFFAFAFA), actionIconContentColor = Color(0xFFFAFAFA), navigationIconContentColor = Color(0xFFFAFAFA)),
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
                                    Text("${state.fileName} · p.${state.currentPage + 1}/${state.pageCount.coerceAtLeast(1)}", fontSize = 11.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                }
                            },
                            actions = {
                                IconButton(onClick = { showShareDialog = true }) {
                                    Icon(Icons.Default.Share, "Share")
                                }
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
                                IconButton(
                                    onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); viewModel.toggleToolbarCollapsed() },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        if (state.isToolbarCollapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Focus Mode",
                                        tint = Color(0xFF22D3EE),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Button(
                                    colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); requestEnterEditMode() }
                                ) { Text("Edit PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            }
                        )
                    }

                    // Multi-Tab PDF Switcher
                    if (state.openTabs.size > 1) {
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

                    // Razor-Thin Animated Reading Progress Line (matches DocCraft Cyan / Crimson mood)
                    val progressFraction by animateFloatAsState(
                        targetValue = ((state.currentPage + 1f) / state.pageCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                        label = "readProgress"
                    )
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier.fillMaxWidth().height(2.5.dp),
                        color = when {
                            state.isEditMode -> AcroRed
                            state.isTranslateReaderMode -> Color(0xFF34D399)
                            else -> Color(0xFF22D3EE)
                        },
                        trackColor = Color(0xFF1F2937)
                    )

                    // Top-Anchored Spotify-Style Mini Audio Player (when Read Aloud is active)
                    AnimatedVisibility(visible = state.isSpeaking) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF111827))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.GraphicEq, "Speaking", tint = Color(0xFF22D3EE), modifier = Modifier.size(16.dp))
                                Text(
                                    if (state.isTranslateReaderMode) "Listening (${state.translateTargetLang.displayName} · p.${state.currentPage + 1})"
                                    else "Listening · Page ${state.currentPage + 1}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = Color(0xFF1F2937),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); viewModel.cycleTtsSpeechRate() }
                                ) {
                                    Text("${state.ttsSpeechRate}x", color = Color(0xFF22D3EE), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                }
                                Surface(
                                    color = AcroRed.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); viewModel.toggleReadAloud() }
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Default.Stop, "Stop", tint = Color(0xFFF87171), modifier = Modifier.size(12.dp))
                                        Text("Stop", color = Color(0xFFF87171), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Secondary Top Toolbar (All Controls at Top — Auto-Collapses in Focus Mode)
                    AnimatedVisibility(visible = !state.isToolbarCollapsed || state.isEditMode) {
                    Surface(tonalElevation = 4.dp) {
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
                                IconButton(onClick = onOpenPdfClick, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.FolderOpen, "Open", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { showSearchBar = !showSearchBar }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Search, "Search", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { showTranslateDialog = true }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Translate, "Translate PDF", tint = if (state.isTranslateReaderMode) Color(0xFF34D399) else LocalContentColor.current, modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { viewModel.toggleReadAloud() }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.VolumeUp, "Speak", tint = if (state.isSpeaking) AcroRed else LocalContentColor.current, modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { viewModel.cycleReadingTheme() }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Visibility, "Theme", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { viewModel.toggleReadingRuler() }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.CenterFocusStrong, "Focus Ruler", tint = if (state.isReadingRulerEnabled) Color(0xFF34D399) else LocalContentColor.current, modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { viewModel.toggleGestureMode() }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Gesture, "Quick Gestures", tint = if (state.isGestureModeEnabled) Color(0xFFFACC15) else LocalContentColor.current, modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { showQuickRecipesDialog = true }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Bolt, "Quick Recipes", tint = Color(0xFFFB923C), modifier = Modifier.size(18.dp)) }
                                Surface(
                                    color = Color(0xFFEA580C).copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable { showStudyNotebookDialog = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Default.LocalFireDepartment, "Streak", tint = Color(0xFFFB923C), modifier = Modifier.size(13.dp))
                                        Text("${state.readingStats.streakDays}d", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFB923C))
                                    }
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
                                Button(colors = ButtonDefaults.buttonColors(containerColor = accentColor), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp), onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); showToolsSheet = true }) {
                                    Text("All Tools", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    }

                    if (showSearchBar) {
                        Row(
                            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 12.dp, vertical = 6.dp),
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
                                            if (kotlin.math.abs(zoomChange - 1f) > 0.01f) viewModel.setZoom(state.zoom * zoomChange)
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
                            val indices = if (state.viewMode == ViewMode.SINGLE_PAGE) listOf(state.currentPage) else (0 until state.pageCount).toList()
                            items(indices.size) { i ->
                                val pageIdx = indices[i]
                                PdfPageCard(
                                    pageWidth = targetPageWidth,
                                    pageIndex = pageIdx,
                                    pageCount = state.pageCount,
                                    bitmap = state.renderedPages[pageIdx],
                                    state = state,
                                    onAddAnnotation = { viewModel.addAnnotation(it) },
                                    onRequestText = { x, y -> pendingTextPlacement = Triple(pageIdx, x, y) },
                                    onRequestSticky = { x, y -> pendingStickyPlacement = Triple(pageIdx, x, y) },
                                    onDoubleTapZoom = { viewModel.setZoom(if (state.zoom > 1.3f) 1.0f else 2.0f) },
                                    onWordTapped = { wIdx -> viewModel.toggleWordSelection(pageIdx, wIdx) },
                                    onSuggestedCaptureTap = { outline -> viewModel.openSmartCaptureForRegion(pageIdx, outline.x, outline.y, outline.width, outline.height) }
                                )
                            }
                        }
                    }
                }

                // Optional Reading Focus Ruler Overlay (dims above/below center reading band)
                if (state.isReadingRulerEnabled && !state.isEditMode) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxWidth().weight(0.38f).background(Color.Black.copy(alpha = 0.36f)))
                        Box(modifier = Modifier.fillMaxWidth().weight(0.24f).border(1.dp, Color(0xFF34D399).copy(alpha = 0.5f)))
                        Box(modifier = Modifier.fillMaxWidth().weight(0.38f).background(Color.Black.copy(alpha = 0.36f)))
                    }
                }

                // Top-Anchored Floating Glass Undo Pill Toast (Zero Bottom UI)
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp, start = 14.dp, end = 14.dp),
                    snackbar = { data ->
                        Surface(
                            color = Color(0xFF0F172A).copy(alpha = 0.94f),
                            shape = RoundedCornerShape(14.dp),
                            shadowElevation = 10.dp,
                            modifier = Modifier.border(1.dp, Color(0xFF22D3EE).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(data.visuals.message, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f, fill = false))
                                if (state.canUndo) {
                                    Text(
                                        "UNDO",
                                        color = Color(0xFF22D3EE),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.undo()
                                            data.dismiss()
                                        }
                                    )
                                }
                            }
                        }
                    }
                )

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
            onUnlockPdf = { showToolsSheet = false; showUnlockDialog = true },
            onPrivacyScrubber = { showToolsSheet = false; viewModel.scanCurrentPageForPii(); showPrivacyScrubberDialog = true },
            onQuickRecipes = { showToolsSheet = false; showQuickRecipesDialog = true },
            onExportStudyNotes = { showToolsSheet = false; showStudyNotebookDialog = true },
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
                            "vault_unlock" -> { viewModel.unlockAndEnterMeMode(); showMeVaultDialog = true }
                        }
                    },
                    onError = { msg -> pinError = msg }
                )
            },
            onPinEntered = { entered ->
                when (mode) {
                    "edit_setup" -> { viewModel.setupEditPin(entered); pinDialogMode = null }
                    "vault_setup" -> { viewModel.setupVaultPinAndUnlock(entered); pinDialogMode = null; showMeVaultDialog = true }
                    "edit_unlock" -> if (viewModel.lockManager.verifyEditPin(entered)) { pinDialogMode = null; viewModel.enterEditMode() } else pinError = "Incorrect PIN"
                    "save_unlock" -> if (viewModel.lockManager.verifyEditPin(entered)) { pinDialogMode = null; onSavePdfClick() } else pinError = "Incorrect PIN"
                    "vault_unlock" -> if (viewModel.lockManager.verifyVaultPin(entered)) { pinDialogMode = null; viewModel.unlockAndEnterMeMode(); showMeVaultDialog = true } else pinError = "Incorrect Vault PIN"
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
            onApplySignature = { bytes -> showSignDialog = false; viewModel.saveAndSetSignature(bytes) },
            onUseSavedSignature = { bytes -> showSignDialog = false; viewModel.setPendingSignature(bytes) },
            onDeleteSavedSignature = { path -> viewModel.deleteSavedSignature(path) },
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
            googleAccountEmail = state.geminiApiKey,
            onDismiss = { showOnlineAiDialog = false },
            onSignInWithGoogle = {
                val acc = android.accounts.AccountManager.get(context).getAccountsByType("com.google").firstOrNull()?.name
                    ?: "Google Account Connected"
                viewModel.updateOnlineAiSettings(true, acc)
            },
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
            onSharePdf = { showShareDialog = false; viewModel.shareCurrentPdf(context) },
            onShareCompressedPdf = { showShareDialog = false; viewModel.shareCompressedPdf(context) },
            onShareProtectedPdf = { pw -> showShareDialog = false; viewModel.shareProtectedPdf(context, pw) },
            onSharePageImage = { showShareDialog = false; viewModel.shareCurrentPageAsPng(context) },
            onSharePageText = { showShareDialog = false; viewModel.shareCurrentPageText(context) }
        )
    }

    if (showCompressDialog) {
        CompressPdfDialog(
            onDismiss = { showCompressDialog = false },
            onCompress = { lvl -> showCompressDialog = false; onCompressPdfReady(lvl) },
            onCompressTargetKb = { kb -> showCompressDialog = false; onCompressTargetKbReady(kb) }
        )
    }
    if (showProtectDialog) {
        ProtectPdfDialog(onDismiss = { showProtectDialog = false }, onProtect = { pw -> showProtectDialog = false; onProtectPdfReady(pw) })
    }
    if (showUnlockDialog) {
        UnlockPdfDialog(onDismiss = { showUnlockDialog = false }, onUnlock = { pw -> showUnlockDialog = false; onUnlockPdfReady(pw) })
    }
    if (showPrivacyScrubberDialog) {
        PrivacyScrubberDialog(
            matches = state.detectedPiiMatches,
            onDismiss = { showPrivacyScrubberDialog = false },
            onRedactAllPii = { showPrivacyScrubberDialog = false; viewModel.redactDetectedPii() },
            onScrubMetadata = { showPrivacyScrubberDialog = false; onScrubMetadataReady() }
        )
    }
    if (showStudyNotebookDialog) {
        StudyNotesDialog(
            summary = viewModel.buildStudyNotesSummary(),
            noteLinks = viewModel.getStudyNoteLinks(),
            flashcards = viewModel.buildFlashcards(),
            readingStats = state.readingStats,
            onJumpToPage = { pageIdx ->
                showStudyNotebookDialog = false
                viewModel.setCurrentPage(pageIdx)
            },
            onDismiss = { showStudyNotebookDialog = false }
        )
    }
    if (showQuickRecipesDialog) {
        QuickRecipesDialog(
            onDismiss = { showQuickRecipesDialog = false },
            onPortal200Kb = { showQuickRecipesDialog = false; onCompressTargetKbReady(200) },
            onPortal100Kb = { showQuickRecipesDialog = false; onCompressTargetKbReady(100) },
            onScrubAndShare = { showQuickRecipesDialog = false; viewModel.runScrubAndShareRecipe(context) },
            onScanSearchable = { showQuickRecipesDialog = false; showPhotoToPdfDialog = true },
            onUnlockPdf = { showQuickRecipesDialog = false; showUnlockDialog = true },
            onTranslateRead = { showQuickRecipesDialog = false; showTranslateDialog = true }
        )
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
    onSuggestedCaptureTap: (SuggestedOutline) -> Unit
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
                                } else if (state.meConfig.showVirtualOutlines) {
                                    val outlines = state.suggestedOutlinesByPage[pageIndex].orEmpty()
                                    outlines.firstOrNull { o -> nx in o.x..(o.x + o.width) && ny in o.y..(o.y + o.height) }?.let {
                                        onSuggestedCaptureTap(it)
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
                .pointerInput(state.isEditMode, state.isGestureModeEnabled, state.activeTool, state.activeColorArgb) {
                    if (!state.isEditMode && state.isGestureModeEnabled) {
                        detectDragGestures(
                            onDragStart = { start -> dragStart = start; dragCurrent = start },
                            onDrag = { change, _ -> change.consume(); dragCurrent = change.position },
                            onDragEnd = {
                                val s = dragStart; val e = dragCurrent
                                if (s != null && e != null) {
                                    val w = boxSize.width.coerceAtLeast(1).toFloat()
                                    val h = boxSize.height.coerceAtLeast(1).toFloat()
                                    val nx = minOf(s.x, e.x) / w
                                    val ny = minOf(s.y, e.y) / h
                                    val nw = kotlin.math.abs(e.x - s.x) / w
                                    val nh = kotlin.math.abs(e.y - s.y) / h
                                    if (nw > 0.08f && nh < 0.06f) {
                                        onAddAnnotation(PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.HIGHLIGHT, x = nx, y = (ny - 0.01f).coerceAtLeast(0f), width = nw, height = nh.coerceAtLeast(0.025f), colorArgb = 0xFFFACC15.toInt()))
                                    } else if (nw >= 0.08f && nh >= 0.06f) {
                                        onSuggestedCaptureTap(SuggestedOutline("Gesture Capture", nx, ny, nw, nh))
                                    }
                                }
                                dragStart = null; dragCurrent = null
                            }
                        )
                    } else if (state.isEditMode && state.activeTool in listOf(AnnotationTool.HIGHLIGHT, AnnotationTool.DRAW, AnnotationTool.RECT, AnnotationTool.REDACT, AnnotationTool.UNDERLINE, AnnotationTool.STRIKE)) {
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

                // 3. Annotations
                state.annotations.filter { it.pageIndex == pageIndex }.forEach { a ->
                    val col = Color(a.colorArgb)
                    when (a.tool) {
                        AnnotationTool.HIGHLIGHT -> drawRect(col.copy(alpha = 0.36f), Offset(a.x * w, a.y * h), Size(a.width * w, a.height * h))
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
private fun DrawerSidebarContent(
    state: PdfUiState,
    onJumpToPage: (Int) -> Unit,
    onAddBookmark: () -> Unit,
    onDeleteAnnot: (String) -> Unit,
    onOpenHistory: (HistoryEntry) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val hist = if (state.isInMeMode) state.meHistory else state.normalHistory
    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text(if (state.isInMeMode) "BOSS Mode Navigation" else "Navigation & History", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Pages", fontSize = 11.sp) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("History", fontSize = 11.sp) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Marks", fontSize = 11.sp) })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Notes", fontSize = 11.sp) })
        }
        Spacer(Modifier.height(10.dp))
        when (selectedTab) {
            0 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val sortedHist = hist.sortedWith(compareByDescending<HistoryEntry> { it.isFavorite }.thenByDescending { it.timestamp })
                items(sortedHist.size) { i ->
                    val h = sortedHist[i]
                    val pct = ((h.lastPage + 1f) / h.totalPages.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    Surface(
                        color = Color.Gray.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(if (h.isFavorite) 1.dp else 0.dp, Color(0xFFFACC15).copy(alpha = 0.6f), RoundedCornerShape(10.dp)).clickable { onOpenHistory(h) }
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(38.dp, 48.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0F172A)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PictureAsPdf, null, tint = Color(0xFF22D3EE), modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(h.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("Page ${h.lastPage + 1} of ${h.totalPages.coerceAtLeast(1)}  ·  ${(pct * 100).toInt()}%", fontSize = 10.sp, color = Color.Gray)
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                                    color = if (h.isFavorite) Color(0xFFFACC15) else Color(0xFF22D3EE)
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(h.sourcePath) }, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    if (h.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "Favorite",
                                    tint = if (h.isFavorite) Color(0xFFFACC15) else Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            2 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onAddBookmark, modifier = Modifier.fillMaxWidth()) { Text("Bookmark Page ${state.currentPage + 1}") }
                state.bookmarks.forEach { b ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(b.pageIndex) }.padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(b.title, fontSize = 13.sp); Text("p.${b.pageIndex + 1}", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
            3 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.annotations.size) { i ->
                    val a = state.annotations[i]
                    Row(modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(a.pageIndex) }.padding(6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${a.tool.label} (p.${a.pageIndex + 1})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            if (a.text.isNotBlank()) Text(a.text, fontSize = 11.sp, maxLines = 1)
                        }
                        IconButton(onClick = { onDeleteAnnot(a.id) }) { Icon(Icons.Default.Delete, "Delete", tint = AcroRed, modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }
    }
}
