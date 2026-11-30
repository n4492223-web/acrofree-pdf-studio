package com.acrofree.pdfstudio.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acrofree.pdfstudio.model.*
import com.acrofree.pdfstudio.ui.theme.AcroRed
import com.acrofree.pdfstudio.viewmodel.PdfViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcroFreeScreen(
    viewModel: PdfViewModel,
    onOpenPdfClick: () -> Unit,
    onSavePdfClick: () -> Unit,
    onMergePdfsClick: () -> Unit,
    onSplitRangeReady: (String) -> Unit,
    onExportPngClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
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
    var extractedText by remember { mutableStateOf<String?>(null) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchInput by remember { mutableStateOf("") }
    var pendingTextPlacement by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var pendingStickyPlacement by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.showStatus(null)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(290.dp)) {
                DrawerSidebarContent(
                    state = state,
                    onJumpToPage = { idx ->
                        viewModel.setCurrentPage(idx)
                        scope.launch { drawerState.close() }
                    },
                    onAddBookmark = { viewModel.addBookmark("Page ${state.currentPage + 1}") },
                    onDeleteAnnot = { viewModel.deleteAnnotation(it) }
                )
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Pages & Bookmarks")
                            }
                        },
                        title = {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("AcroFree", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Surface(color = Color(0xFF059669).copy(alpha = 0.22f), shape = RoundedCornerShape(4.dp)) {
                                        Text("FREE PRO", color = Color(0xFF34D399), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                    }
                                }
                                Text(state.fileName, fontSize = 11.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                            }
                        },
                        actions = {
                            IconButton(onClick = onOpenPdfClick) { Icon(Icons.Default.FolderOpen, "Open PDF") }
                            IconButton(onClick = { showSearchBar = !showSearchBar }) { Icon(Icons.Default.Search, "Find") }
                            IconButton(onClick = { viewModel.toggleReadAloud() }) {
                                Icon(Icons.Default.VolumeUp, "Read Aloud", tint = if (state.isSpeaking) AcroRed else LocalContentColor.current)
                            }
                            IconButton(onClick = { viewModel.cycleReadingTheme() }) { Icon(Icons.Default.Visibility, "Reading Mode") }
                            IconButton(onClick = { viewModel.printDocument(context) }) { Icon(Icons.Default.Print, "Print") }
                            IconButton(onClick = onSavePdfClick) { Icon(Icons.Default.Download, "Save PDF", tint = AcroRed) }
                        }
                    )
                    if (showSearchBar) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = searchInput,
                                onValueChange = { searchInput = it },
                                placeholder = { Text("Find in PDF...", fontSize = 13.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { viewModel.search(searchInput) }) {
                                Text("Find", fontSize = 12.sp)
                            }
                            if (state.searchMatches.isNotEmpty()) {
                                IconButton(onClick = { viewModel.stepSearch(-1) }) { Icon(Icons.Default.KeyboardArrowUp, "Prev") }
                                IconButton(onClick = { viewModel.stepSearch(1) }) { Icon(Icons.Default.KeyboardArrowDown, "Next") }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                Surface(tonalElevation = 4.dp) {
                    Column {
                        // Quick Annotation Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 6.dp),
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
                                    leadingIcon = { Icon(icon, contentDescription = tool.label, modifier = Modifier.size(15.dp)) }
                                )
                            }
                            FilterChip(
                                selected = state.activeTool == AnnotationTool.SIGNATURE,
                                onClick = { showSignDialog = true },
                                label = { Text("Sign", fontSize = 11.sp) },
                                leadingIcon = { Icon(Icons.Default.Draw, contentDescription = "Sign", modifier = Modifier.size(15.dp)) }
                            )
                            FilterChip(
                                selected = state.activeTool == AnnotationTool.STAMP,
                                onClick = { showStampDialog = true },
                                label = { Text("Stamp", fontSize = 11.sp) },
                                leadingIcon = { Icon(Icons.Default.Verified, contentDescription = "Stamp", modifier = Modifier.size(15.dp)) }
                            )
                        }

                        // Color Swatches + Undo/Redo + All Tools Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                listOf(0xFFFACC15, 0xFFEF4444, 0xFF3B82F6, 0xFF22C55E, 0xFF111827).forEach { hex ->
                                    val argb = hex.toInt()
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .border(
                                                width = if (state.activeColorArgb == argb) 2.dp else 1.dp,
                                                color = if (state.activeColorArgb == argb) Color.White else Color.Gray,
                                                shape = CircleShape
                                            )
                                            .clickable { viewModel.setActiveColor(argb) }
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.undo() }, enabled = state.canUndo) { Icon(Icons.Default.Undo, "Undo", modifier = Modifier.size(19.dp)) }
                                IconButton(onClick = { viewModel.redo() }, enabled = state.canRedo) { Icon(Icons.Default.Redo, "Redo", modifier = Modifier.size(19.dp)) }
                                IconButton(onClick = { viewModel.rotateCurrentPage() }) { Icon(Icons.Default.RotateRight, "Rotate", modifier = Modifier.size(19.dp)) }
                                Button(
                                    colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    onClick = { showToolsSheet = true }
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("All Tools", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(color = AcroRed, modifier = Modifier.align(Alignment.Center))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val indices = if (state.viewMode == ViewMode.SINGLE_PAGE) listOf(state.currentPage) else (0 until state.pageCount).toList()
                        items(indices.size) { i ->
                            val pageIdx = indices[i]
                            PdfPageCard(
                                pageIndex = pageIdx,
                                pageCount = state.pageCount,
                                bitmap = state.renderedPages[pageIdx],
                                state = state,
                                onAddAnnotation = { viewModel.addAnnotation(it) },
                                onRequestText = { x, y -> pendingTextPlacement = Triple(pageIdx, x, y) },
                                onRequestSticky = { x, y -> pendingStickyPlacement = Triple(pageIdx, x, y) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialogs & Bottom Sheets
    if (showToolsSheet) {
        AllToolsBottomSheet(
            onDismiss = { showToolsSheet = false },
            onOrganize = { showToolsSheet = false; showOrganizeDialog = true },
            onMerge = { showToolsSheet = false; onMergePdfsClick() },
            onSplit = { showToolsSheet = false; showSplitDialog = true },
            onSign = { showToolsSheet = false; showSignDialog = true },
            onStamp = { showToolsSheet = false; showStampDialog = true },
            onWatermark = { showToolsSheet = false; showWatermarkDialog = true },
            onHeaderFooter = { showToolsSheet = false; showHeaderFooterDialog = true },
            onExtractText = {
                showToolsSheet = false
                viewModel.extractAllTextAsync { extractedText = it }
            },
            onExportPng = { showToolsSheet = false; onExportPngClick() },
            onProperties = { showToolsSheet = false; showPropertiesDialog = true }
        )
    }

    if (showSignDialog) {
        SignaturePadDialog(
            onDismiss = { showSignDialog = false },
            onApplySignature = { bytes ->
                showSignDialog = false
                viewModel.setPendingSignature(bytes)
            }
        )
    }

    if (showStampDialog) {
        StampPickerDialog(
            onDismiss = { showStampDialog = false },
            onSelect = { text, color ->
                showStampDialog = false
                viewModel.setPendingStamp(text, color)
            }
        )
    }

    if (showOrganizeDialog) {
        OrganizePagesDialog(
            pageCount = state.pageCount,
            thumbnails = state.thumbnails,
            onDismiss = { showOrganizeDialog = false },
            onApply = { plan ->
                showOrganizeDialog = false
                viewModel.applyOrganizePages(plan)
            }
        )
    }

    if (showSplitDialog) {
        TextPromptDialog(
            title = "Split / Extract Pages (e.g. 1-2, 4)",
            initialValue = "1",
            onDismiss = { showSplitDialog = false },
            onConfirm = { range ->
                showSplitDialog = false
                onSplitRangeReady(range)
            }
        )
    }

    if (showWatermarkDialog) {
        WatermarkDialog(
            current = state.watermark,
            onDismiss = { showWatermarkDialog = false },
            onApply = { cfg -> showWatermarkDialog = false; viewModel.applyWatermark(cfg) }
        )
    }

    if (showHeaderFooterDialog) {
        HeaderFooterDialog(
            current = state.headerFooter,
            onDismiss = { showHeaderFooterDialog = false },
            onApply = { cfg -> showHeaderFooterDialog = false; viewModel.applyHeaderFooter(cfg) }
        )
    }

    extractedText?.let { txt ->
        ExtractTextDialog(text = txt, onDismiss = { extractedText = null })
    }

    if (showPropertiesDialog) {
        PropertiesDialog(
            state = state,
            onDismiss = { showPropertiesDialog = false },
            onSave = { meta -> showPropertiesDialog = false; viewModel.updateMetadata(meta) }
        )
    }

    pendingTextPlacement?.let { (pageIdx, nx, ny) ->
        TextPromptDialog(
            title = "Add Text (Page ${pageIdx + 1})",
            onDismiss = { pendingTextPlacement = null },
            onConfirm = { txt ->
                if (txt.isNotBlank()) {
                    viewModel.addAnnotation(
                        PdfAnnotation(
                            pageIndex = pageIdx,
                            tool = AnnotationTool.TEXT,
                            x = nx,
                            y = ny,
                            colorArgb = if (state.activeColorArgb == 0xFFFACC15.toInt()) 0xFF111827.toInt() else state.activeColorArgb,
                            text = txt.trim()
                        )
                    )
                }
                pendingTextPlacement = null
            }
        )
    }

    pendingStickyPlacement?.let { (pageIdx, nx, ny) ->
        TextPromptDialog(
            title = "Add Sticky Note (Page ${pageIdx + 1})",
            onDismiss = { pendingStickyPlacement = null },
            onConfirm = { txt ->
                if (txt.isNotBlank()) {
                    viewModel.addAnnotation(
                        PdfAnnotation(
                            pageIndex = pageIdx,
                            tool = AnnotationTool.STICKY_NOTE,
                            x = nx,
                            y = ny,
                            colorArgb = 0xFFFACC15.toInt(),
                            text = txt.trim()
                        )
                    )
                }
                pendingStickyPlacement = null
            }
        )
    }
}

@Composable
private fun PdfPageCard(
    pageIndex: Int,
    pageCount: Int,
    bitmap: Bitmap?,
    state: PdfUiState,
    onAddAnnotation: (PdfAnnotation) -> Unit,
    onRequestText: (Float, Float) -> Unit,
    onRequestSticky: (Float, Float) -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    val drawPoints = remember { mutableStateListOf<NormPoint>() }

    val colorFilter = when (state.readingTheme) {
        ReadingTheme.NORMAL -> null
        ReadingTheme.DARK -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 235f,
                    0f, -1f, 0f, 0f, 235f,
                    0f, 0f, -1f, 0f, 235f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ReadingTheme.SEPIA -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.95f, 0f, 0f, 0f, 12f,
                    0f, 0.90f, 0f, 0f, 8f,
                    0f, 0f, 0.78f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (bitmap != null) bitmap.width.toFloat() / bitmap.height.toFloat() else 0.77f)
                .background(Color.White)
                .onSizeChanged { boxSize = it }
                .pointerInput(state.activeTool, state.activeColorArgb, state.pendingStampText, state.pendingSignatureBytes) {
                    detectTapGestures { offset ->
                        val nx = (offset.x / boxSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = (offset.y / boxSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        when (state.activeTool) {
                            AnnotationTool.TEXT -> onRequestText(nx, ny)
                            AnnotationTool.STICKY_NOTE -> onRequestSticky(nx, ny)
                            AnnotationTool.CHECKMARK -> onAddAnnotation(
                                PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.CHECKMARK, x = nx, y = ny, colorArgb = 0xFF16A34A.toInt(), text = "✓")
                            )
                            AnnotationTool.STAMP -> state.pendingStampText?.let { stamp ->
                                onAddAnnotation(
                                    PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.STAMP, x = nx, y = ny, colorArgb = state.pendingStampColor, text = stamp)
                                )
                            }
                            AnnotationTool.SIGNATURE -> state.pendingSignatureBytes?.let { sig ->
                                onAddAnnotation(
                                    PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.SIGNATURE, x = (nx - 0.14f).coerceAtLeast(0.02f), y = (ny - 0.04f).coerceAtLeast(0.02f), width = 0.28f, signaturePngBytes = sig)
                                )
                            }
                            else -> Unit
                        }
                    }
                }
                .pointerInput(state.activeTool, state.activeColorArgb) {
                    if (state.activeTool in listOf(AnnotationTool.HIGHLIGHT, AnnotationTool.DRAW, AnnotationTool.RECT, AnnotationTool.REDACT, AnnotationTool.UNDERLINE, AnnotationTool.STRIKE)) {
                        detectDragGestures(
                            onDragStart = { start ->
                                dragStart = start
                                dragCurrent = start
                                drawPoints.clear()
                                drawPoints.add(NormPoint(start.x / boxSize.width, start.y / boxSize.height))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                dragCurrent = change.position
                                if (state.activeTool == AnnotationTool.DRAW) {
                                    drawPoints.add(NormPoint(change.position.x / boxSize.width, change.position.y / boxSize.height))
                                }
                            },
                            onDragEnd = {
                                val s = dragStart
                                val e = dragCurrent
                                if (s != null && e != null) {
                                    val w = boxSize.width.coerceAtLeast(1).toFloat()
                                    val h = boxSize.height.coerceAtLeast(1).toFloat()
                                    if (state.activeTool == AnnotationTool.DRAW) {
                                        onAddAnnotation(
                                            PdfAnnotation(pageIndex = pageIndex, tool = AnnotationTool.DRAW, colorArgb = state.activeColorArgb, points = drawPoints.toList())
                                        )
                                    } else {
                                        val x = minOf(s.x, e.x) / w
                                        val y = minOf(s.y, e.y) / h
                                        val bw = kotlin.math.abs(e.x - s.x) / w
                                        val bh = kotlin.math.abs(e.y - s.y) / h
                                        onAddAnnotation(
                                            PdfAnnotation(
                                                pageIndex = pageIndex,
                                                tool = state.activeTool,
                                                x = x,
                                                y = y,
                                                width = bw,
                                                height = bh,
                                                x2 = e.x / w,
                                                y2 = e.y / h,
                                                colorArgb = if (state.activeTool == AnnotationTool.REDACT) 0xFF000000.toInt() else state.activeColorArgb
                                            )
                                        )
                                    }
                                }
                                dragStart = null
                                dragCurrent = null
                                drawPoints.clear()
                            }
                        )
                    }
                }
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "PDF Page ${pageIndex + 1}",
                    contentScale = ContentScale.FillBounds,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Live Vector Annotations Overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                state.annotations.filter { it.pageIndex == pageIndex }.forEach { a ->
                    val col = Color(a.colorArgb)
                    when (a.tool) {
                        AnnotationTool.HIGHLIGHT -> drawRect(col.copy(alpha = 0.36f), Offset(a.x * w, a.y * h), Size(a.width * w, a.height * h))
                        AnnotationTool.REDACT -> drawRect(Color.Black, Offset(a.x * w, a.y * h), Size(a.width * w, a.height * h))
                        AnnotationTool.RECT -> drawRect(col, Offset(a.x * w, a.y * h), Size(a.width * w, a.height * h), style = Stroke(width = 4f))
                        AnnotationTool.DRAW -> if (a.points.size > 1) {
                            val p = Path().apply {
                                moveTo(a.points.first().x * w, a.points.first().y * h)
                                a.points.drop(1).forEach { lineTo(it.x * w, it.y * h) }
                            }
                            drawPath(p, col, style = Stroke(width = 5f))
                        }
                        AnnotationTool.STICKY_NOTE -> drawCircle(Color(0xFFFACC15), radius = 14f, center = Offset(a.x * w, a.y * h))
                        else -> Unit
                    }
                }
            }

            // Live Watermark Preview
            state.watermark?.let { wm ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = wm.text,
                        color = Color(wm.colorArgb).copy(alpha = wm.opacity),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Live Header/Footer Preview
            state.headerFooter?.let { hf ->
                if (hf.header.isNotBlank()) {
                    Text(hf.header, fontSize = 10.sp, color = Color.DarkGray, modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp))
                }
                val footerTxt = buildList {
                    if (hf.footer.isNotBlank()) add(hf.footer)
                    if (hf.includePageNumbers) add("Page ${pageIndex + 1} of $pageCount")
                }.joinToString(" · ")
                if (footerTxt.isNotBlank()) {
                    Text(footerTxt, fontSize = 10.sp, color = Color.DarkGray, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun DrawerSidebarContent(
    state: PdfUiState,
    onJumpToPage: (Int) -> Unit,
    onAddBookmark: () -> Unit,
    onDeleteAnnot: (String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text("Navigation", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Pages", fontSize = 12.sp) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Bookmarks", fontSize = 12.sp) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Notes", fontSize = 12.sp) })
        }
        Spacer(Modifier.height(10.dp))
        when (selectedTab) {
            0 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.pageCount) { idx ->
                    val bmp = state.thumbnails[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(if (idx == state.currentPage) 2.dp else 1.dp, if (idx == state.currentPage) AcroRed else Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .clickable { onJumpToPage(idx) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (bmp != null) {
                            Image(bitmap = bmp.asImageBitmap(), contentDescription = "Thumb ${idx + 1}", modifier = Modifier.size(48.dp, 64.dp))
                        }
                        Text("Page ${idx + 1}", fontWeight = FontWeight.Medium)
                    }
                }
            }
            1 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onAddBookmark, modifier = Modifier.fillMaxWidth()) {
                    Text("Bookmark Page ${state.currentPage + 1}")
                }
                state.bookmarks.forEach { b ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(b.pageIndex) }.padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(b.title, fontSize = 13.sp)
                        Text("p.${b.pageIndex + 1}", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
            2 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.annotations.size) { i ->
                    val a = state.annotations[i]
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(a.pageIndex) }.padding(6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
