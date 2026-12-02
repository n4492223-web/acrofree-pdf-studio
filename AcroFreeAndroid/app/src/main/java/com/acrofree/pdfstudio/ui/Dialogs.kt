package com.acrofree.pdfstudio.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acrofree.pdfstudio.engine.PdfEngine
import com.acrofree.pdfstudio.model.*
import com.acrofree.pdfstudio.ui.theme.AcroRed
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllToolsBottomSheet(
    isEditMode: Boolean,
    isInMeMode: Boolean,
    isEditLockEnabled: Boolean,
    isOnlineAiEnabled: Boolean,
    onDismiss: () -> Unit,
    onOpenMeMode: () -> Unit,
    onPhotoToPdf: () -> Unit,
    onSecurityLock: () -> Unit,
    onOnlineAiSettings: () -> Unit,
    onOrganize: () -> Unit,
    onMerge: () -> Unit,
    onSplit: () -> Unit,
    onSign: () -> Unit,
    onStamp: () -> Unit,
    onWatermark: () -> Unit,
    onHeaderFooter: () -> Unit,
    onTranslatePdf: () -> Unit,
    onExtractText: () -> Unit,
    onExportPng: () -> Unit,
    onCompressPdf: () -> Unit,
    onProtectPdf: () -> Unit,
    onFlattenPdf: () -> Unit,
    onFillForm: () -> Unit,
    hasFormFields: Boolean,
    onQrScanner: () -> Unit,
    onProperties: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("All PDF Tools", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Surface(color = Color(0xFF059669).copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                    Text("100% FREE", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
            ToolSheetRow(Icons.Default.Shield, if (isInMeMode) "BOSS Mode Vault & Customizer" else "Enter BOSS Mode (Private Vault)", "Separate PIN, Hidden PDFs & Custom UI", onOpenMeMode, Color(0xFF6366F1))
            ToolSheetRow(Icons.Default.CameraAlt, "Photo / Camera to PDF", "Enhanced Scan, 4-Edge Crop & AI Font", onPhotoToPdf, Color(0xFF06B6D4))
            ToolSheetRow(Icons.Default.Lock, "Edit & Save PIN Lock (${if (isEditLockEnabled) "ON" else "OFF"})", "4-Digit PIN & Biometric protection for edits", onSecurityLock, Color(0xFFF59E0B))
            ToolSheetRow(Icons.Default.Translate, "Translate & Read PDF", "Offline Hindi, English, Urdu, Bengali, Marathi, French, Telugu & Tamil", onTranslatePdf, Color(0xFF10B981))
            ToolSheetRow(Icons.Default.AutoAwesome, "AI Mode: ${if (isOnlineAiEnabled) "Online Gemini" else "Built-in Offline"}", "Toggle Internet Gemini AI for enhanced redrafting", onOnlineAiSettings, Color(0xFF8B5CF6))
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            ToolSheetRow(Icons.Default.GridView, "Organize Pages", "Reorder, rotate, duplicate, delete, insert blank", onOrganize, Color(0xFF0EA5E9))
            ToolSheetRow(Icons.Default.CallMerge, "Combine / Merge PDFs", "Join multiple PDF files into one document", onMerge, Color(0xFF14B8A6))
            ToolSheetRow(Icons.Default.ContentCut, "Split / Extract Pages", "Save selected page ranges to a new PDF", onSplit, Color(0xFFF43F5E))
            if (isEditMode) {
                ToolSheetRow(Icons.Default.Draw, "Fill & Sign (Draw or Photo)", "3-Slot Saved Tray, Draw or Clean Photo", onSign, Color(0xFFE1251B))
                ToolSheetRow(Icons.Default.Verified, "Add Stamp", "Approved, Confidential, Draft, Reviewed, Paid", onStamp, Color(0xFF22C55E))
            }
            ToolSheetRow(Icons.Default.Compress, "Compress PDF Size", "100% offline Low / Medium / High compression", onCompressPdf, Color(0xFFF97316))
            ToolSheetRow(Icons.Default.VpnKey, "Password-Protect PDF", "Encrypt & export PDF with a password", onProtectPdf, Color(0xFFEF4444))
            ToolSheetRow(Icons.Default.VerifiedUser, "Save Flattened (Non-Editable) PDF", "Permanently lock annotations & signatures for legal sharing", onFlattenPdf, Color(0xFF059669))
            ToolSheetRow(Icons.Default.EditNote, if (hasFormFields) "Fill Interactive PDF Form (Detected)" else "Fill Interactive PDF Form", "Fill native PDF text inputs & checkboxes directly", onFillForm, Color(0xFF3B82F6))
            ToolSheetRow(Icons.Default.QrCodeScanner, "QR & Barcode Scanner", "Scan QR or barcode from camera/gallery offline", onQrScanner, Color(0xFFA855F7))
            ToolSheetRow(Icons.Default.WaterDrop, "Add Watermark", "Apply diagonal watermark to all pages", onWatermark, Color(0xFF06B6D4))
            ToolSheetRow(Icons.Default.FormatListNumbered, "Header, Footer & Page Numbers", "Auto-number every page", onHeaderFooter, Color(0xFF6366F1))
            ToolSheetRow(Icons.Default.Description, "Extract All Text", "Read, copy, or export plain text", onExtractText, Color(0xFF64748B))
            ToolSheetRow(Icons.Default.Image, "Export Current Page as PNG", "Save high-resolution page image", onExportPng, Color(0xFFEC4899))
            ToolSheetRow(Icons.Default.Info, "Document Properties", "View and edit PDF metadata", onProperties, Color(0xFF3B82F6))
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ToolSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    badgeColor: Color = AcroRed
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = badgeColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(icon, contentDescription = title, tint = badgeColor, modifier = Modifier.size(21.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        }
    }
}

@Composable
fun PinLockDialog(
    title: String,
    subtitle: String,
    isSetupMode: Boolean,
    showBiometricButton: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onBiometricClick: () -> Unit,
    onPinEntered: (String) -> Unit
) {
    var digits by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = AcroRed)
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, fontSize = 12.sp, color = AcroRed, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (idx < digits.length) AcroRed else Color.Transparent)
                                .border(2.dp, if (idx < digits.length) AcroRed else Color.Gray, CircleShape)
                        )
                    }
                }
                val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { d ->
                                OutlinedButton(
                                    onClick = {
                                        if (digits.length < 4) {
                                            digits += d
                                            if (digits.length == 4) {
                                                val completed = digits
                                                digits = ""
                                                onPinEntered(completed)
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(60.dp, 46.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) { Text(d, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (showBiometricButton && !isSetupMode) {
                            OutlinedButton(onClick = onBiometricClick, modifier = Modifier.size(60.dp, 46.dp), contentPadding = PaddingValues(0.dp)) {
                                Icon(Icons.Default.Fingerprint, contentDescription = "Biometric", tint = Color(0xFF34D399))
                            }
                        } else {
                            Spacer(Modifier.size(60.dp, 46.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                if (digits.length < 4) {
                                    digits += "0"
                                    if (digits.length == 4) {
                                        val completed = digits
                                        digits = ""
                                        onPinEntered(completed)
                                    }
                                }
                            },
                            modifier = Modifier.size(60.dp, 46.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("0", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = { if (digits.isNotEmpty()) digits = digits.dropLast(1) },
                            modifier = Modifier.size(60.dp, 46.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) { Icon(Icons.Default.Backspace, contentDescription = "Backspace", modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SignaturePadDialog(
    savedSignatures: List<ByteArray>,
    onDismiss: () -> Unit,
    onApplySignature: (ByteArray, Float) -> Unit,
    onSaveSignatureToTray: (ByteArray) -> Unit,
    onDeleteSignatureFromTray: (Int) -> Unit,
    onUploadPhotoSignature: (Int) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var inkColorArgb by remember { mutableStateOf(0xFF111827.toInt()) }
    var sigWidthFrac by remember { mutableStateOf(0.28f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fill & Sign (Draw or Photo)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (savedSignatures.isNotEmpty()) {
                    Text("Saved Signatures (Tap to reuse)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        savedSignatures.forEachIndexed { idx, bytes ->
                            val bmp = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.Gray.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f).height(46.dp).clickable { onApplySignature(bytes, sigWidthFrac) }
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (bmp != null) {
                                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "Saved sig ${idx + 1}", modifier = Modifier.fillMaxSize().padding(4.dp))
                                    }
                                    Text(
                                        "✕",
                                        color = AcroRed,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.align(Alignment.TopEnd).clickable { onDeleteSignatureFromTray(idx) }.padding(3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, Color.Gray, RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset -> currentStroke = listOf(offset) },
                                onDrag = { change, _ -> change.consume(); currentStroke = currentStroke + change.position },
                                onDragEnd = {
                                    if (currentStroke.size > 1) strokes.add(currentStroke)
                                    currentStroke = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        (strokes + listOf(currentStroke)).forEach { pts ->
                            if (pts.size > 1) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(path, Color(inkColorArgb), style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0xFF111827.toInt(), 0xFF1D4ED8.toInt(), 0xFFDC2626.toInt()).forEach { col ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(if (inkColorArgb == col) 2.dp else 1.dp, Color.White, CircleShape)
                                    .clickable { inkColorArgb = col }
                            )
                        }
                    }
                    TextButton(onClick = { strokes.clear(); currentStroke = emptyList() }) { Text("Clear Pad") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("Small" to 0.18f, "Medium" to 0.28f, "Large" to 0.40f).forEach { (lbl, w) ->
                        FilterChip(selected = sigWidthFrac == w, onClick = { sigWidthFrac = w }, label = { Text(lbl, fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                    }
                }
                OutlinedButton(
                    onClick = { onUploadPhotoSignature(inkColorArgb) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Upload Signature Photo (Auto-Clean)", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                enabled = strokes.isNotEmpty(),
                onClick = {
                    val bmp = Bitmap.createBitmap(600, 220, Bitmap.Config.ARGB_8888)
                    val canvas = AndroidCanvas(bmp)
                    val paint = Paint().apply {
                        color = inkColorArgb
                        style = Paint.Style.STROKE
                        strokeWidth = 7f
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                        isAntiAlias = true
                    }
                    strokes.forEach { pts ->
                        if (pts.size > 1) {
                            val p = AndroidPath().apply {
                                moveTo(pts.first().x, pts.first().y)
                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            canvas.drawPath(p, paint)
                        }
                    }
                    val baos = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
                    bmp.recycle()
                    val sigBytes = baos.toByteArray()
                    onSaveSignatureToTray(sigBytes)
                    onApplySignature(sigBytes, sigWidthFrac)
                }
            ) { Text("Place Drawn Signature") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SmartCaptureDialog(
    draft: CaptureDraft,
    onDismiss: () -> Unit,
    onRedraftTone: (String) -> Unit,
    onTextChanged: (String) -> Unit,
    onShareImage: () -> Unit,
    onSharePdf: () -> Unit
) {
    var activeTab by remember { mutableStateOf(0) } // 0=Image, 1=PDF, 2=AI Text
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Crop, contentDescription = null, tint = AcroRed)
                Text("Smart Capture & Share", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = activeTab == 0, onClick = { activeTab = 0 }, label = { Text("Image", fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = activeTab == 1, onClick = { activeTab = 1 }, label = { Text("PDF", fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = activeTab == 2, onClick = { activeTab = 2 }, label = { Text("AI Text", fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                }
                if (activeTab < 2) {
                    Image(
                        bitmap = draft.croppedBitmap.asImageBitmap(),
                        contentDescription = "Captured crop",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("summary" to "Summary", "email" to "Email", "bullets" to "Bullets", "raw" to "Original").forEach { (tone, label) ->
                            FilterChip(selected = false, onClick = { onRedraftTone(tone) }, label = { Text(label, fontSize = 10.sp) })
                        }
                    }
                    OutlinedTextField(
                        value = draft.redraftedText,
                        onValueChange = onTextChanged,
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                    )
                }
            }
        },
        confirmButton = {
            when (activeTab) {
                0 -> Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onShareImage) { Text("Share Image") }
                1 -> Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onSharePdf) { Text("Share Separate PDF") }
                else -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(draft.redraftedText)) }) { Text("Copy") }
                    Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = {
                        PdfEngine.shareText(context, draft.redraftedText, "Share AI Text via")
                    }) { Text("Share Text") }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun PhotoToPdfDialog(
    drafts: List<PhotoPageDraft>,
    aiChanges: List<AiReviewChange>,
    onDismiss: () -> Unit,
    onPickPhotos: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onUpdateDraft: (String, (PhotoPageDraft) -> PhotoPageDraft) -> Unit,
    onApplyColorFilter: (String, ScanColorFilter) -> Unit,
    onSetChangeKeep: (Int, Boolean) -> Unit,
    onSetAllKeep: (Boolean) -> Unit,
    onRotateDraft: (String) -> Unit,
    onMoveDraft: (String, Int) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onCompile: (AiCompileChoice) -> Unit
) {
    var selectedIdx by remember { mutableStateOf(0) }
    var showCompileStep by remember { mutableStateOf(false) }
    var showInPdfReview by remember { mutableStateOf(false) }
    var compileChoice by remember { mutableStateOf(AiCompileChoice.REVIEWED_CHANGES) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    showInPdfReview -> "In-PDF AI Review (Page by Page)"
                    showCompileStep -> "Compile Final PDF (${drafts.size} Pages)"
                    else -> "Photo / Camera to PDF"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (drafts.isEmpty()) {
                    Text("Capture a document with your camera or pick photos from your gallery to start.", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onTakeCameraPhoto, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Camera", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onPickPhotos, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gallery", fontSize = 12.sp)
                        }
                    }
                } else if (showInPdfReview) {
                    val curPage = selectedIdx.coerceIn(0, drafts.lastIndex) + 1
                    val ch = aiChanges.find { it.pageNumber == curPage }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selectedIdx = (selectedIdx - 1 + drafts.size) % drafts.size }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Prev") }
                        Text("Page $curPage / ${drafts.size}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        IconButton(onClick = { selectedIdx = (selectedIdx + 1) % drafts.size }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Next") }
                    }
                    if (ch != null) {
                        Surface(
                            color = if (ch.keepAiRecommended) Color(0xFF059669).copy(alpha = 0.14f) else Color(0xFFD97706).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().border(2.dp, if (ch.keepAiRecommended) Color(0xFF059669) else Color(0xFFD97706), RoundedCornerShape(10.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(ch.title, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(if (ch.keepAiRecommended) ch.aiPreview else ch.originalPreview, fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = ch.keepAiRecommended, onClick = { onSetChangeKeep(curPage, true) }, label = { Text("AI Recommended", fontSize = 11.sp) })
                                    FilterChip(selected = !ch.keepAiRecommended, onClick = { onSetChangeKeep(curPage, false) }, label = { Text("Original", fontSize = 11.sp) })
                                }
                            }
                        }
                    }
                } else if (showCompileStep) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(selected = compileChoice == AiCompileChoice.VISUAL_POLISH_ONLY, onClick = { compileChoice = AiCompileChoice.VISUAL_POLISH_ONLY }, label = { Text("1. AI Visual Polish", fontSize = 11.sp) })
                        FilterChip(selected = compileChoice == AiCompileChoice.REVIEWED_CHANGES, onClick = { compileChoice = AiCompileChoice.REVIEWED_CHANGES }, label = { Text("2. Review Changes", fontSize = 11.sp) })
                    }
                    if (compileChoice == AiCompileChoice.VISUAL_POLISH_ONLY) {
                        Text("AI enhances page-by-page layout, margins, and clarity with zero changes to your words or language.", fontSize = 12.sp)
                    } else {
                        aiChanges.forEach { ch ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ch.title, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onSetChangeKeep(ch.pageNumber, !ch.keepAiRecommended) }) {
                                    Text(if (ch.keepAiRecommended) "Keep" else "Reject", color = if (ch.keepAiRecommended) Color(0xFF34D399) else AcroRed, fontSize = 11.sp)
                                }
                            }
                        }
                        OutlinedButton(onClick = { showInPdfReview = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Preview Highlighted Changes in PDF", fontSize = 12.sp)
                        }
                    }
                } else {
                    val safeIdx = selectedIdx.coerceIn(0, drafts.lastIndex)
                    val cur = drafts[safeIdx]
                    // Doc Scanner-style Scan Mode (Document / ID Card / Book) + Page Pager
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScanDocType.entries.forEach { dt ->
                            FilterChip(
                                selected = cur.scanDocType == dt,
                                onClick = { onUpdateDraft(cur.id) { it.copy(scanDocType = dt) } },
                                label = { Text(dt.label, fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    // Top Version Toggle + Page Navigation
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (drafts.size > 1) selectedIdx = (selectedIdx - 1 + drafts.size) % drafts.size }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.ChevronLeft, "Prev", modifier = Modifier.size(16.dp)) }
                            Text("${safeIdx + 1}/${drafts.size}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            IconButton(onClick = { if (drafts.size > 1) selectedIdx = (selectedIdx + 1) % drafts.size }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.ChevronRight, "Next", modifier = Modifier.size(16.dp)) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(selected = cur.useEnhanced, onClick = { onUpdateDraft(cur.id) { it.copy(useEnhanced = true, canUndo = true) } }, label = { Text("AI Recommended", fontSize = 10.sp) })
                            FilterChip(selected = !cur.useEnhanced, onClick = { onApplyColorFilter(cur.id, ScanColorFilter.ORIGINAL) }, label = { Text("Original", fontSize = 10.sp) })
                        }
                    }
                    // Doc Scanner Magic Color Filters
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        ScanColorFilter.entries.forEach { flt ->
                            FilterChip(
                                selected = cur.colorFilter == flt,
                                onClick = { onApplyColorFilter(cur.id, flt) },
                                label = { Text(flt.label, fontSize = 9.sp) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = cur.scanMode == PhotoScanMode.ENHANCED_PHOTO, onClick = { onUpdateDraft(cur.id) { it.copy(scanMode = PhotoScanMode.ENHANCED_PHOTO) } }, label = { Text("Enhanced Photo", fontSize = 10.sp) })
                        FilterChip(selected = cur.scanMode == PhotoScanMode.AI_EDITABLE_FONT, onClick = { onUpdateDraft(cur.id) { it.copy(scanMode = PhotoScanMode.AI_EDITABLE_FONT, useEnhanced = true) } }, label = { Text("AI Editable Font", fontSize = 10.sp) })
                    }
                    if (cur.scanMode == PhotoScanMode.AI_EDITABLE_FONT) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AiDocFont.entries.forEach { f ->
                                FilterChip(selected = cur.aiFont == f, onClick = { onUpdateDraft(cur.id) { it.copy(aiFont = f) } }, label = { Text(f.name, fontSize = 10.sp) })
                            }
                        }
                    }
                    val bytes = if (cur.useEnhanced) cur.enhancedBytes else cur.originalBytes
                    val previewBmp = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                    var showManualCrop by remember(cur.id) { mutableStateOf(false) }
                    if (previewBmp != null) {
                        Box(modifier = Modifier.fillMaxWidth().height(155.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black)) {
                            Image(bitmap = previewBmp.asImageBitmap(), contentDescription = "Scan preview", modifier = Modifier.fillMaxSize())
                            if (cur.cropLeft > 0.005f || cur.cropTop > 0.005f || cur.cropRight < 0.995f || cur.cropBottom < 0.995f || showManualCrop) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val l = cur.cropLeft * size.width
                                    val t = cur.cropTop * size.height
                                    val r = cur.cropRight * size.width
                                    val b = cur.cropBottom * size.height
                                    drawRect(Color(0xFFE1251B), topLeft = Offset(l, t), size = androidx.compose.ui.geometry.Size((r - l).coerceAtLeast(8f), (b - t).coerceAtLeast(8f)), style = Stroke(width = 3f))
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(selected = showManualCrop, onClick = { showManualCrop = !showManualCrop }, label = { Text("Manual 4-Edge Crop", fontSize = 10.sp) })
                        if (cur.cropLeft > 0f || cur.cropTop > 0f || cur.cropRight < 1f || cur.cropBottom < 1f) {
                            TextButton(onClick = { onUpdateDraft(cur.id) { it.copy(cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f) } }) { Text("Reset Crop", fontSize = 10.sp) }
                        }
                    }
                    if (showManualCrop) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Left ${(cur.cropLeft * 100).toInt()}% · Right ${(cur.cropRight * 100).toInt()}%", fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Slider(value = cur.cropLeft, onValueChange = { v -> onUpdateDraft(cur.id) { it.copy(cropLeft = v.coerceAtMost(it.cropRight - 0.1f)) } }, valueRange = 0f..0.45f, modifier = Modifier.weight(1f))
                                Slider(value = cur.cropRight, onValueChange = { v -> onUpdateDraft(cur.id) { it.copy(cropRight = v.coerceAtLeast(it.cropLeft + 0.1f)) } }, valueRange = 0.55f..1f, modifier = Modifier.weight(1f))
                            }
                            Text("Top ${(cur.cropTop * 100).toInt()}% · Bottom ${(cur.cropBottom * 100).toInt()}%", fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Slider(value = cur.cropTop, onValueChange = { v -> onUpdateDraft(cur.id) { it.copy(cropTop = v.coerceAtMost(it.cropBottom - 0.1f)) } }, valueRange = 0f..0.45f, modifier = Modifier.weight(1f))
                                Slider(value = cur.cropBottom, onValueChange = { v -> onUpdateDraft(cur.id) { it.copy(cropBottom = v.coerceAtLeast(it.cropTop + 0.1f)) } }, valueRange = 0.55f..1f, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onRotateDraft(cur.id) }) { Text("Rotate ${cur.rotationDeg}°", fontSize = 10.sp) }
                        if (drafts.size > 1) {
                            TextButton(onClick = { onMoveDraft(cur.id, -1) }) { Text("↑ Up", fontSize = 10.sp) }
                            TextButton(onClick = { onMoveDraft(cur.id, 1) }) { Text("↓ Down", fontSize = 10.sp) }
                        }
                        TextButton(onClick = { onDeleteDraft(cur.id) }) { Text("Delete", color = AcroRed, fontSize = 10.sp) }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { onUpdateDraft(cur.id) { it.copy(useEnhanced = false, canRedo = true) } }) { Text("Undo", fontSize = 11.sp) }
                        TextButton(onClick = { onUpdateDraft(cur.id) { it.copy(useEnhanced = true) } }) { Text("Redo", fontSize = 11.sp) }
                        TextButton(onClick = { onUpdateDraft(cur.id) { it.copy(useEnhanced = false, scanMode = PhotoScanMode.ENHANCED_PHOTO) } }) { Text("Original", fontSize = 11.sp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onTakeCameraPhoto, modifier = Modifier.weight(1f)) { Text("+ Camera", fontSize = 11.sp) }
                        OutlinedButton(onClick = onPickPhotos, modifier = Modifier.weight(1f)) { Text("+ Gallery", fontSize = 11.sp) }
                    }
                }
            }
        },
        confirmButton = {
            if (drafts.isNotEmpty()) {
                when {
                    showInPdfReview -> Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onCompile(AiCompileChoice.REVIEWED_CHANGES) }) { Text("Compile Final PDF") }
                    showCompileStep -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (compileChoice == AiCompileChoice.REVIEWED_CHANGES) {
                            TextButton(onClick = { onSetAllKeep(true); onCompile(compileChoice) }) { Text("Keep All & Compile") }
                        }
                        Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onCompile(compileChoice) }) {
                            Text(if (compileChoice == AiCompileChoice.VISUAL_POLISH_ONLY) "Compile PDF" else "Keep Selected")
                        }
                    }
                    else -> Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { showCompileStep = true }) { Text("Compile All (${drafts.size})") }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (showInPdfReview) showInPdfReview = false
                else if (showCompileStep) showCompileStep = false
                else onDismiss()
            }) { Text(if (showInPdfReview || showCompileStep) "Back" else "Close") }
        }
    )
}

@Composable
fun MeModeVaultDialog(
    state: PdfUiState,
    onDismiss: () -> Unit,
    onLockNow: () -> Unit,
    onOpenVaultFile: (String) -> Unit,
    onDeleteVaultFile: (String) -> Unit,
    onImportToVault: () -> Unit,
    onMoveCurrentPdfToVault: () -> Unit,
    onChangeVaultPin: () -> Unit,
    onOpenAnyPdfInMeMode: () -> Unit,
    onBackupVault: () -> Unit,
    onOpenHistory: (HistoryEntry) -> Unit,
    onUpdateConfig: (MeModeConfig) -> Unit
) {
    var tab by remember { mutableStateOf(0) } // 0=Vault, 1=History, 2=Customize UI
    var draftCfg by remember(state.meConfig) { mutableStateOf(state.meConfig) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("BOSS Mode Vault", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                TextButton(onClick = onLockNow) { Text("Lock Now", color = AcroRed, fontSize = 12.sp) }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Vault", fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("History", fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("Customize", fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                }
                when (tab) {
                    0 -> {
                        Button(colors = ButtonDefaults.buttonColors(containerColor = Color(draftCfg.accentColorArgb)), onClick = onImportToVault, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Lock, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Hide PDF in Private Parallel Space", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onOpenAnyPdfInMeMode, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Any PDF from Device", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onMoveCurrentPdfToVault, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Shield, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Move Current Open PDF to Vault", fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onBackupVault, modifier = Modifier.weight(1f)) {
                                Text("Backup (.zip)", fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = onChangeVaultPin, modifier = Modifier.weight(1f)) {
                                Text("Change PIN", fontSize = 11.sp)
                            }
                        }
                        if (state.vaultFiles.isEmpty()) {
                            Text("No hidden PDFs yet. Import private PDFs here—they are invisible outside BOSS Mode.", fontSize = 12.sp, color = Color.Gray)
                        } else {
                            state.vaultFiles.forEach { vf ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenVaultFile(vf.path) }.padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(vf.name, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteVaultFile(vf.path) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Delete, "Delete", tint = AcroRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (state.meHistory.isEmpty()) {
                            Text("No BOSS Mode reading history yet.", fontSize = 12.sp, color = Color.Gray)
                        } else {
                            state.meHistory.forEach { h ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenHistory(h) }.padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(h.name, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Text("Page ${h.lastPage + 1}", fontSize = 11.sp, color = Color(draftCfg.accentColorArgb), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    else -> {
                        // Samsung-style Live Mini-Preview
                        Surface(
                            color = if (draftCfg.isDarkUi) Color(0xFF1A1D24) else Color(0xFFF3F4F6),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, Color(draftCfg.accentColorArgb), RoundedCornerShape(10.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Live Preview (${draftCfg.uiFontStyle.name})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(draftCfg.accentColorArgb))
                                Text(if (draftCfg.oneHandedBottomBar) "One-Handed Bottom Toolbar Active" else "Standard Top & Bottom Bars", fontSize = 10.sp)
                            }
                        }
                        Text("Accent Color", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(0xFF1E3A8A.toInt(), 0xFFE1251B.toInt(), 0xFF059669.toInt(), 0xFF7C3AED.toInt()).forEach { col ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(col))
                                        .border(if (draftCfg.accentColorArgb == col) 2.dp else 0.dp, Color.White, CircleShape)
                                        .clickable { draftCfg = draftCfg.copy(accentColorArgb = col) }
                                )
                            }
                        }
                        Text("Workspace Wallpaper", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            WorkspaceWallpaper.entries.take(3).forEach { wp ->
                                FilterChip(
                                    selected = draftCfg.wallpaper == wp,
                                    onClick = { draftCfg = draftCfg.copy(wallpaper = wp) },
                                    label = { Text(wp.label, fontSize = 9.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            WorkspaceWallpaper.entries.drop(3).forEach { wp ->
                                FilterChip(
                                    selected = draftCfg.wallpaper == wp,
                                    onClick = { draftCfg = draftCfg.copy(wallpaper = wp) },
                                    label = { Text(wp.label, fontSize = 9.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Text("UI Font Style", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            UiFontStyle.entries.forEach { fs ->
                                FilterChip(
                                    selected = draftCfg.uiFontStyle == fs,
                                    onClick = { draftCfg = draftCfg.copy(uiFontStyle = fs) },
                                    label = { Text(fs.name, fontSize = 10.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Dark Interface", fontSize = 12.sp)
                            Switch(checked = draftCfg.isDarkUi, onCheckedChange = { draftCfg = draftCfg.copy(isDarkUi = it) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Stylus Palm Rejection (Pen-Only Draw)", fontSize = 12.sp)
                            Switch(checked = draftCfg.stylusOnlyDraw, onCheckedChange = { draftCfg = draftCfg.copy(stylusOnlyDraw = it) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Smart Capture Suggestions", fontSize = 12.sp)
                            Switch(checked = draftCfg.showVirtualOutlines, onCheckedChange = { draftCfg = draftCfg.copy(showVirtualOutlines = it) })
                        }
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = Color(draftCfg.accentColorArgb)),
                            onClick = { onUpdateConfig(draftCfg) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Apply BOSS Mode Theme") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun StampPickerDialog(onDismiss: () -> Unit, onSelect: (String, Int) -> Unit) {
    val todayLabel = remember { java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date()) }
    val stamps = listOf(
        "DATE: $todayLabel" to 0xFF0F172A.toInt(),
        "APPROVED" to 0xFF16A34A.toInt(), "CONFIDENTIAL" to 0xFFDC2626.toInt(),
        "DRAFT" to 0xFFD97706.toInt(), "REVIEWED" to 0xFF2563EB.toInt(),
        "FINAL" to 0xFF9333EA.toInt(), "PAID" to 0xFF059669.toInt()
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose Stamp", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stamps.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { (label, argb) ->
                            OutlinedButton(onClick = { onSelect(label, argb) }, modifier = Modifier.weight(1f)) {
                                Text(label, color = Color(argb), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun OrganizePagesDialog(pageCount: Int, thumbnails: Map<Int, Bitmap>, onDismiss: () -> Unit, onApply: (List<OrganizePageItem>) -> Unit) {
    val items = remember { mutableStateListOf<OrganizePageItem>().apply { for (i in 0 until pageCount) add(OrganizePageItem(i, 0)) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Organize Pages", fontWeight = FontWeight.Bold)
                TextButton(onClick = { items.add(OrganizePageItem(-1, 0)) }) { Text("+ Blank") }
            }
        },
        text = {
            LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(items) { idx, item ->
                    Card {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            val bmp = if (item.sourcePageIndex >= 0) thumbnails[item.sourcePageIndex] else null
                            if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = "Page ${idx + 1}", modifier = Modifier.height(90.dp).fillMaxWidth())
                            else Box(Modifier.height(90.dp).fillMaxWidth().background(Color.White), contentAlignment = Alignment.Center) { Text("Blank", color = Color.Gray, fontSize = 12.sp) }
                            Text("Page ${idx + 1}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row {
                                IconButton(onClick = { if (idx > 0) { val tmp = items[idx - 1]; items[idx - 1] = items[idx]; items[idx] = tmp } }, modifier = Modifier.size(28.dp)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Left", modifier = Modifier.size(16.dp)) }
                                IconButton(onClick = { items[idx] = item.copy(extraRotation = (item.extraRotation + 90) % 360) }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.RotateRight, "Rotate", modifier = Modifier.size(16.dp)) }
                                IconButton(onClick = { if (items.size > 1) items.removeAt(idx) }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Delete, "Delete", tint = AcroRed, modifier = Modifier.size(16.dp)) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onApply(items.toList()) }) { Text("Apply") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun TextPromptDialog(title: String, initialValue: String = "", onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { OutlinedTextField(value = value, onValueChange = { value = it }, modifier = Modifier.fillMaxWidth(), minLines = 2) },
        confirmButton = { Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onConfirm(value) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun WatermarkDialog(current: WatermarkConfig?, onDismiss: () -> Unit, onApply: (WatermarkConfig?) -> Unit) {
    var text by remember { mutableStateOf(current?.text ?: "CONFIDENTIAL") }
    var opacity by remember { mutableStateOf(current?.opacity ?: 0.25f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Watermark", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Watermark Text") }, modifier = Modifier.fillMaxWidth())
                Text("Opacity: ${(opacity * 100).toInt()}%", fontSize = 12.sp)
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.08f..0.75f)
            }
        },
        confirmButton = { Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onApply(if (text.isBlank()) null else WatermarkConfig(text = text.trim(), opacity = opacity)) }) { Text("Apply") } },
        dismissButton = { TextButton(onClick = { onApply(null) }) { Text("Remove") } }
    )
}

@Composable
fun HeaderFooterDialog(current: HeaderFooterConfig?, onDismiss: () -> Unit, onApply: (HeaderFooterConfig?) -> Unit) {
    var header by remember { mutableStateOf(current?.header ?: "") }
    var footer by remember { mutableStateOf(current?.footer ?: "") }
    var pageNums by remember { mutableStateOf(current?.includePageNumbers ?: true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Header, Footer & Page Numbers", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = header, onValueChange = { header = it }, label = { Text("Header Text") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text("Footer Text") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = pageNums, onCheckedChange = { pageNums = it })
                    Text("Include automatic page numbers", fontSize = 13.sp)
                }
            }
        },
        confirmButton = { Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onApply(HeaderFooterConfig(header.trim(), footer.trim(), pageNums)) }) { Text("Apply") } },
        dismissButton = { TextButton(onClick = { onApply(null) }) { Text("Clear") } }
    )
}

@Composable
fun ExtractTextDialog(
    text: String,
    isOnlineAiEnabled: Boolean,
    onDismiss: () -> Unit,
    onAiAction: (action: String, roleContext: String, onDone: (String) -> Unit) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var displayText by remember(text) { mutableStateOf(text) }
    var roleContext by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Extract & AI Studio", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Surface(color = (if (isOnlineAiEnabled) Color(0xFF2563EB) else Color(0xFF059669)).copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                    Text(if (isOnlineAiEnabled) "ONLINE AI" else "OFFLINE AI", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isOnlineAiEnabled) Color(0xFF60A5FA) else Color(0xFF34D399), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = roleContext,
                    onValueChange = { roleContext = it },
                    label = { Text("Role / Context (e.g. CFO, Student, Legal)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = false, onClick = {
                        isProcessing = true
                        onAiAction("redraft", roleContext) { displayText = it; isProcessing = false }
                    }, label = { Text("Redraft", fontSize = 10.sp) })
                    FilterChip(selected = false, onClick = {
                        isProcessing = true
                        onAiAction("summary", roleContext) { displayText = it; isProcessing = false }
                    }, label = { Text("Role Summary", fontSize = 10.sp) })
                    FilterChip(selected = false, onClick = {
                        isProcessing = true
                        onAiAction("rephrase", roleContext) { displayText = it; isProcessing = false }
                    }, label = { Text("Rephrase", fontSize = 10.sp) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    if (isOnlineAiEnabled) {
                        FilterChip(selected = false, onClick = {
                            isProcessing = true
                            onAiAction("ppt", roleContext) { displayText = it; isProcessing = false }
                        }, label = { Text("PPT / Animation Deck", fontSize = 10.sp) })
                    }
                    FilterChip(selected = false, onClick = { displayText = text }, label = { Text("Original", fontSize = 10.sp) })
                }
                if (isProcessing) {
                    LinearProgressIndicator(color = AcroRed, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(
                    value = displayText,
                    onValueChange = { displayText = it },
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { PdfEngine.shareText(context, displayText, "Share AI Output") }) { Text("Share") }
                Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { clipboard.setText(AnnotatedString(displayText)); onDismiss() }) { Text("Copy") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun PropertiesDialog(state: PdfUiState, onDismiss: () -> Unit, onSave: (PdfMetadata) -> Unit) {
    var title by remember { mutableStateOf(state.metadata.title) }
    var author by remember { mutableStateOf(state.metadata.author) }
    var subject by remember { mutableStateOf(state.metadata.subject) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Document Properties", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pages: ${state.pageCount}  ·  Size: ${state.fileSizeBytes / 1024} KB  ·  Annotations: ${state.annotations.size}", fontSize = 12.sp)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onSave(PdfMetadata(title.trim(), author.trim(), subject.trim())) }) { Text("Update") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun OnlineAiDialog(
    enabled: Boolean,
    apiKey: String,
    onDismiss: () -> Unit,
    onTestAndSaveKey: (String, (Boolean, String) -> Unit) -> Unit,
    onAskGemini: (String, (String) -> Unit) -> Unit,
    onShareReply: (String) -> Unit,
    onToggleOnline: (Boolean) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var isOn by remember { mutableStateOf(enabled) }
    val cleanSaved = apiKey.replace(Regex("[\\s\"']"), "")
    var keyInput by remember(apiKey) { mutableStateOf(if (cleanSaved.length >= 10 && !cleanSaved.contains("@")) cleanSaved else "") }
    var showKeySettings by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<String?>(null) }
    var testSuccess by remember { mutableStateOf(cleanSaved.length >= 10 && !cleanSaved.contains("@")) }
    var isTesting by remember { mutableStateOf(false) }
    var question by remember { mutableStateOf("") }
    var geminiReply by remember { mutableStateOf<String?>(null) }
    var isAsking by remember { mutableStateOf(false) }

    fun runPrompt(promptText: String) {
        if (promptText.isBlank()) return
        isAsking = true
        geminiReply = if (isOn && keyInput.replace(Regex("[\\s\"']"), "").length >= 10) "Asking Google Gemini 2.5 Flash in background..." else "Analyzing PDF with Built-in Offline AI..."
        onAskGemini(promptText.trim()) { ans ->
            isAsking = false
            geminiReply = ans
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF8B5CF6))
                    Text("DocCraft AI Assistant", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                TextButton(onClick = { showKeySettings = !showKeySettings }) {
                    Text(if (showKeySettings) "Hide Key" else "API Key", fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 450.dp).verticalScroll(rememberScrollState())) {
                Text(
                    if (isOn && testSuccess) "Engine: Live Google Gemini 2.5 Flash (100% In-App)" else "Engine: Built-In Offline Smart AI (100% In-App · Zero App Switching)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isOn && testSuccess) Color(0xFF34D399) else Color(0xFF60A5FA)
                )

                // 4 One-Tap Quick Prompt Presets (100% In-App!)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = false, onClick = { question = "Summarize this PDF clearly"; runPrompt(question) }, label = { Text("Summarize", fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = false, onClick = { question = "List key action items & risks"; runPrompt(question) }, label = { Text("Action Items", fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = false, onClick = { question = "Explain this document in simple language"; runPrompt(question) }, label = { Text("Explain Simply", fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = false, onClick = { question = "Draft a polite professional reply email"; runPrompt(question) }, label = { Text("Reply Email", fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                }

                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    placeholder = { Text("Ask anything about this PDF...", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    enabled = !isAsking && question.isNotBlank(),
                    onClick = { runPrompt(question) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isAsking) "Processing In-App..." else "Ask AI (Stay In App)", fontSize = 12.sp, fontWeight = FontWeight.Bold) }

                if (!geminiReply.isNullOrBlank()) {
                    Surface(color = Color.Gray.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(geminiReply!!, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(geminiReply!!)) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Copy", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = { onShareReply(geminiReply!!) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Share", fontSize = 11.sp) }
                            }
                        }
                    }
                }

                if (showKeySettings) {
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Use Online Gemini 2.5 Flash", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Switch(checked = isOn, onCheckedChange = { isOn = it; onToggleOnline(it) })
                    }
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it; testStatus = null },
                        label = { Text("Paste Gemini API Key (optional)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        enabled = !isTesting && keyInput.trim().isNotEmpty(),
                        onClick = {
                            isTesting = true
                            testStatus = "Verifying live Gemini 2.5 Flash in background..."
                            onTestAndSaveKey(keyInput.trim()) { ok, msg ->
                                isTesting = false
                                testSuccess = ok
                                testStatus = msg
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isTesting) "Verifying..." else "Connect & Verify In-App", fontSize = 12.sp) }
                    if (!testStatus.isNullOrBlank()) {
                        Text(testStatus!!, color = if (testSuccess) Color(0xFF34D399) else AcroRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun CompressPdfDialog(fileSizeBytes: Long, onDismiss: () -> Unit, onCompress: (CompressionLevel) -> Unit) {
    var selected by remember { mutableStateOf(CompressionLevel.MEDIUM) }
    val curKb = (fileSizeBytes / 1024L).coerceAtLeast(1L)
    val estPct = when (selected) { CompressionLevel.LOW -> 75; CompressionLevel.MEDIUM -> 45; CompressionLevel.HIGH -> 25 }
    val estKb = (curKb * estPct / 100L).coerceAtLeast(1L)
    val fmt = { kb: Long -> if (kb >= 1024L) String.format("%.2f MB", kb / 1024f) else "$kb KB" }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compress PDF Size (Offline)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Current: ${fmt(curKb)}  →  Estimated: ~${fmt(estKb)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF34D399))
                CompressionLevel.entries.forEach { lvl ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { selected = lvl }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == lvl, onClick = { selected = lvl })
                        Text(lvl.label, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = { Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onCompress(selected) }) { Text("Compress & Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ProtectPdfDialog(onDismiss: () -> Unit, onProtect: (String) -> Unit) {
    var pw by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Password-Protect PDF", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Encrypt this PDF with a password before sharing:", fontSize = 12.sp)
                OutlinedTextField(value = pw, onValueChange = { pw = it }, label = { Text("Enter PDF Password") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onProtect(pw) }) { Text("Encrypt & Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun QrScannerDialog(
    resultText: String?,
    onDismiss: () -> Unit,
    onPickImage: () -> Unit,
    onTakePhoto: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("QR & Barcode Scanner", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onTakePhoto, modifier = Modifier.weight(1f)) { Text("Camera", fontSize = 12.sp) }
                    OutlinedButton(onClick = onPickImage, modifier = Modifier.weight(1f)) { Text("Gallery", fontSize = 12.sp) }
                }
                if (!resultText.isNullOrBlank()) {
                    OutlinedTextField(value = resultText, onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth().height(120.dp))
                }
            }
        },
        confirmButton = {
            if (!resultText.isNullOrBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { PdfEngine.shareText(context, resultText, "Share Scanned Code") }) { Text("Share") }
                    Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { clipboard.setText(AnnotatedString(resultText)); onDismiss() }) { Text("Copy") }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ShareOptionsDialog(
    fileName: String,
    currentPageNumber: Int,
    onDismiss: () -> Unit,
    onSharePdf: (String) -> Unit,
    onShareFlattenedPdf: (String) -> Unit,
    onShareCompressedPdf: (String) -> Unit,
    onShareProtectedPdf: (String, String) -> Unit,
    onSharePageImage: () -> Unit,
    onSharePageText: () -> Unit
) {
    var showPasswordInput by remember { mutableStateOf(false) }
    var sharePassword by remember { mutableStateOf("") }
    var exportName by remember(fileName) { mutableStateOf(fileName.removeSuffix(".pdf")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Share, contentDescription = null, tint = AcroRed)
                Text("Share Document", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = exportName,
                    onValueChange = { exportName = it },
                    label = { Text("Export File Name (.pdf)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showPasswordInput) {
                    OutlinedTextField(
                        value = sharePassword,
                        onValueChange = { sharePassword = it },
                        label = { Text("Set Password to Encrypt & Share") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showPasswordInput = false }, modifier = Modifier.weight(1f)) { Text("Back") }
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                            onClick = { onShareProtectedPdf(sharePassword, exportName) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Encrypt & Share") }
                    }
                } else {
                    ToolSheetRow(Icons.Default.PictureAsPdf, "Share PDF", "Send full PDF via WhatsApp, Gmail, Drive", { onSharePdf(exportName) })
                    ToolSheetRow(Icons.Default.VerifiedUser, "Share Flattened (Non-Editable) PDF", "Lock signatures & edits permanently before sending", { onShareFlattenedPdf(exportName) })
                    ToolSheetRow(Icons.Default.Compress, "Share Compressed PDF", "Reduce size first for fast WhatsApp/email", { onShareCompressedPdf(exportName) })
                    ToolSheetRow(Icons.Default.VpnKey, "Share Password-Protected PDF", "Encrypt with a password before sharing", { showPasswordInput = true })
                    ToolSheetRow(Icons.Default.Image, "Share Page $currentPageNumber as Image (PNG)", "Send current page as a crisp image", onSharePageImage)
                    ToolSheetRow(Icons.Default.TextFields, "Share Page $currentPageNumber as Text", "Send extracted text to Mail, Notes, or Chat", onSharePageText)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}


@Composable
fun TranslatePickerDialog(
    currentSource: AppTranslateLanguage,
    currentTarget: AppTranslateLanguage,
    downloadedCodes: Set<String>,
    downloadingCodes: Set<String>,
    onDismiss: () -> Unit,
    onDownloadPack: (AppTranslateLanguage) -> Unit,
    onDeletePack: (AppTranslateLanguage) -> Unit,
    onDownloadAllPacks: () -> Unit,
    onStartTranslate: (AppTranslateLanguage, AppTranslateLanguage) -> Unit
) {
    var activeTab by remember { mutableStateOf(0) } // 0=Translate, 1=Offline Packs
    var source by remember { mutableStateOf(currentSource) }
    var target by remember { mutableStateOf(currentTarget) }
    val langs = AppTranslateLanguage.entries
    val installedCount = langs.count { downloadedCodes.contains(it.bcp47) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Translate, contentDescription = null, tint = AcroRed)
                Text("Translate & Offline Packs", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        label = { Text("Translate PDF", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        label = { Text("Offline Packs ($installedCount/${langs.size})", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (activeTab == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("PDF Language (From)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { val tmp = source; source = target; target = tmp }) {
                            Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Swap", fontSize = 11.sp)
                        }
                    }
                    langs.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { lang ->
                                val ready = downloadedCodes.contains(lang.bcp47)
                                FilterChip(
                                    selected = source == lang,
                                    onClick = { source = lang },
                                    label = {
                                        Text(
                                            "${if (ready) "✓ " else ""}${lang.displayName} (${lang.nativeName})",
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 2.dp))
                    Text("Read In (To)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    langs.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { lang ->
                                val ready = downloadedCodes.contains(lang.bcp47)
                                FilterChip(
                                    selected = target == lang,
                                    onClick = { target = lang },
                                    label = {
                                        Text(
                                            "${if (ready) "✓ " else ""}${lang.displayName} (${lang.nativeName})",
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        "Pre-download language packs once (~30 MB each) so all 8 languages translate instantly with zero internet.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    )
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                        enabled = downloadingCodes.isEmpty() && installedCount < langs.size,
                        onClick = onDownloadAllPacks,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (installedCount == langs.size) "All 8 Offline Packs Installed ✓"
                            else if (downloadingCodes.isNotEmpty()) "Downloading Packs..."
                            else "Download All ${langs.size - installedCount} Missing Packs",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    langs.forEach { lang ->
                        val isDownloaded = downloadedCodes.contains(lang.bcp47)
                        val isDownloading = downloadingCodes.contains(lang.bcp47)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Gray.copy(alpha = 0.1f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${lang.displayName} (${lang.nativeName})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    when {
                                        isDownloading -> "Downloading..."
                                        isDownloaded -> "Offline Ready"
                                        else -> "Not downloaded"
                                    },
                                    fontSize = 10.sp,
                                    color = if (isDownloaded) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                            when {
                                isDownloading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = AcroRed)
                                isDownloaded -> TextButton(onClick = { onDeletePack(lang) }) {
                                    Text("Remove", color = AcroRed, fontSize = 11.sp)
                                }
                                else -> OutlinedButton(
                                    onClick = { onDownloadPack(lang) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text("Download", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (activeTab == 0) {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                    onClick = { onStartTranslate(source, target) }
                ) { Text("Translate & Read") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}


@Composable
fun UnlockPdfPasswordDialog(
    fileName: String,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onUnlock: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = AcroRed)
                Text("Unlock Protected PDF", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text(fileName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), maxLines = 1)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Enter PDF Password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = AcroRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                enabled = password.isNotEmpty(),
                onClick = { onUnlock(password) }
            ) { Text("Unlock PDF") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun JumpToPageDialog(
    currentPage: Int,
    pageCount: Int,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit
) {
    val safeCount = pageCount.coerceAtLeast(1)
    var sliderVal by remember { mutableStateOf((currentPage + 1).coerceIn(1, safeCount).toFloat()) }
    var textVal by remember { mutableStateOf(((currentPage + 1).coerceIn(1, safeCount)).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.MenuBook, contentDescription = null, tint = AcroRed)
                Text("Jump to Page (1 - $safeCount)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (safeCount > 1) {
                    Slider(
                        value = sliderVal,
                        onValueChange = { v ->
                            sliderVal = v
                            textVal = v.toInt().coerceIn(1, safeCount).toString()
                        },
                        valueRange = 1f..safeCount.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = AcroRed, activeTrackColor = AcroRed)
                    )
                }
                OutlinedTextField(
                    value = textVal,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }
                        textVal = digits
                        digits.toIntOrNull()?.let { n ->
                            sliderVal = n.coerceIn(1, safeCount).toFloat()
                        }
                    },
                    label = { Text("Page Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                onClick = {
                    val target = (textVal.toIntOrNull() ?: sliderVal.toInt()).coerceIn(1, safeCount) - 1
                    onJump(target)
                }
            ) { Text("Go to Page") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}


@Composable
fun DisplayComfortDialog(
    brightness: Float,
    blueLightFilter: Float,
    volumeKeyPaging: Boolean,
    onBrightnessChange: (Float) -> Unit,
    onBlueLightChange: (Float) -> Unit,
    onToggleVolumePaging: (Boolean) -> Unit,
    onApplyNightPreset: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Brightness6, contentDescription = null, tint = AcroRed)
                Text("Reading Comfort & Controls", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Brightness (${if (brightness < 0f) "Auto" else "${(brightness * 100).toInt()}%"})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { onBrightnessChange(-1f) }) { Text("System Auto", fontSize = 11.sp) }
                }
                Slider(
                    value = if (brightness < 0f) 0.5f else brightness,
                    onValueChange = { onBrightnessChange(it.coerceIn(0.05f, 1.0f)) },
                    valueRange = 0.05f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = AcroRed, activeTrackColor = AcroRed)
                )
                Text("Warm Blue-Light Filter (${(blueLightFilter * 100 / 0.45f).toInt()}%)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Slider(
                    value = blueLightFilter,
                    onValueChange = { onBlueLightChange(it) },
                    valueRange = 0f..0.45f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFD97706), activeTrackColor = Color(0xFFD97706))
                )
                OutlinedButton(onClick = onApplyNightPreset, modifier = Modifier.fillMaxWidth()) {
                    Text("1-Tap Night Comfort Preset (Dark + Warm)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Volume-Key Page Turning", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Flip pages one-handed with hardware volume keys", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                    }
                    Switch(checked = volumeKeyPaging, onCheckedChange = onToggleVolumePaging)
                }
            }
        },
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun FormFillerDialog(
    fields: List<PdfFormField>,
    onDismiss: () -> Unit,
    onSave: (List<PdfFormField>, Boolean) -> Unit
) {
    val editable = remember(fields) { mutableStateListOf<PdfFormField>().apply { addAll(fields) } }
    var flattenAfter by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.EditNote, contentDescription = null, tint = AcroRed)
                Text("Fill PDF Form (${editable.size} Fields)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            if (editable.isEmpty()) {
                Text("This PDF has no interactive AcroForm fields. You can use Edit PDF → Add Text or Checkmark to fill flat forms.", fontSize = 13.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    editable.forEachIndexed { idx, f ->
                        if (f.isCheckbox) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(f.label, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Checkbox(checked = f.isChecked, onCheckedChange = { chk -> editable[idx] = f.copy(isChecked = chk, value = if (chk) "Yes" else "Off") })
                            }
                        } else {
                            OutlinedTextField(
                                value = f.value,
                                onValueChange = { v -> editable[idx] = f.copy(value = v) },
                                label = { Text(f.label, fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (editable.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        for (i in editable.indices) editable[i] = editable[i].copy(value = "", isChecked = false)
                    }) { Text("Reset", fontSize = 11.sp) }
                    Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onSave(editable.toList(), flattenAfter) }) {
                        Text(if (flattenAfter) "Apply & Lock" else "Apply", fontSize = 12.sp)
                    }
                }
            }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (editable.isNotEmpty()) {
                    Checkbox(checked = flattenAfter, onCheckedChange = { flattenAfter = it })
                    Text("Flatten", fontSize = 11.sp)
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
