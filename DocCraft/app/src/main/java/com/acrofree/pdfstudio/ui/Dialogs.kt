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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
    onUnlockPdf: () -> Unit,
    onPrivacyScrubber: () -> Unit,
    onQuickRecipes: () -> Unit,
    onExportStudyNotes: () -> Unit,
    onQrScanner: () -> Unit,
    onProperties: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("All PDF Tools", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Surface(color = Color(0xFF059669).copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                Text("100% FREE", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                        }
                    }
            ToolSheetRow(Icons.Default.Shield, if (isInMeMode) "BOSS Mode Vault & Customizer" else "Enter BOSS Mode (Private Vault)", "Separate PIN, Hidden PDFs & Samsung-style UI", onOpenMeMode)
            ToolSheetRow(Icons.Default.CameraAlt, "Photo / Camera to PDF", "Enhanced Scan or AI Editable Font + Review Mode", onPhotoToPdf)
            ToolSheetRow(Icons.Default.Lock, "Edit & Save PIN Lock (${if (isEditLockEnabled) "ON" else "OFF"})", "4-Digit PIN & Biometric protection for edits", onSecurityLock)
            ToolSheetRow(Icons.Default.Translate, "Translate & Read PDF", "Read directly in Hindi, English, Urdu, Bengali, Marathi, French, Telugu & Tamil", onTranslatePdf)
            ToolSheetRow(Icons.Default.AutoAwesome, "AI Mode: ${if (isOnlineAiEnabled) "Online Gemini" else "Built-in Offline"}", "Toggle Internet Gemini AI for enhanced redrafting", onOnlineAiSettings)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            ToolSheetRow(Icons.Default.GridView, "Organize Pages", "Reorder, rotate, duplicate, delete, insert blank", onOrganize)
            ToolSheetRow(Icons.Default.CallMerge, "Combine / Merge PDFs", "Join multiple PDF files into one document", onMerge)
            ToolSheetRow(Icons.Default.ContentCut, "Split / Extract Pages", "Save selected page ranges to a new PDF", onSplit)
            if (isEditMode) {
                ToolSheetRow(Icons.Default.Draw, "Fill & Sign (Draw or Photo)", "Draw signature or upload clean photo", onSign)
                ToolSheetRow(Icons.Default.Verified, "Add Stamp", "Approved, Confidential, Draft, Reviewed, Paid", onStamp)
            }
            ToolSheetRow(Icons.Default.Compress, "Compress PDF / Exact KB", "Low/Med/High or exact 100 KB / 200 KB / 1 MB portal limit", onCompressPdf)
            ToolSheetRow(Icons.Default.VpnKey, "Password-Protect PDF", "Encrypt & export PDF with a password", onProtectPdf)
            ToolSheetRow(Icons.Default.LockOpen, "Unlock / Remove PDF Password", "Remove password from e-Aadhaar, bank statements & ITRs", onUnlockPdf)
            ToolSheetRow(Icons.Default.PrivacyTip, "Privacy & PII Scrubber", "Auto-detect & redact emails, phones, IDs + strip metadata", onPrivacyScrubber)
            ToolSheetRow(Icons.Default.Bolt, "Smart Quick Recipes", "One-tap pipelines: <200KB portal, Scrub & Share, Scan OCR", onQuickRecipes)
            ToolSheetRow(Icons.Default.MenuBook, "Study Notebook, Flashcards & Streak", "Tap-to-jump notes, active recall quiz & study export", onExportStudyNotes)
            ToolSheetRow(Icons.Default.QrCodeScanner, "QR & Barcode Scanner", "Scan QR or barcode from camera/gallery offline", onQrScanner)
            ToolSheetRow(Icons.Default.WaterDrop, "Add Watermark", "Apply diagonal watermark to all pages", onWatermark)
            ToolSheetRow(Icons.Default.FormatListNumbered, "Header, Footer & Page Numbers", "Auto-number every page", onHeaderFooter)
            ToolSheetRow(Icons.Default.Description, "Extract All Text", "Read, copy, or export plain text", onExtractText)
            ToolSheetRow(Icons.Default.Image, "Export Current Page as PNG", "Save high-resolution page image", onExportPng)
            ToolSheetRow(Icons.Default.Info, "Document Properties", "View and edit PDF metadata", onProperties)
            Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun ToolSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = title, tint = AcroRed, modifier = Modifier.size(22.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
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
    savedSignatures: List<SavedSignatureItem>,
    onDismiss: () -> Unit,
    onApplySignature: (ByteArray) -> Unit,
    onUseSavedSignature: (ByteArray) -> Unit,
    onDeleteSavedSignature: (String) -> Unit,
    onUploadPhotoSignature: (Int) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var inkColorArgb by remember { mutableStateOf(0xFF111827.toInt()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fill & Sign (Draw or Photo)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (savedSignatures.isNotEmpty()) {
                    Text("Saved Signatures (Tap to reuse)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        savedSignatures.take(3).forEach { item ->
                            val bmp = remember(item.path) { BitmapFactory.decodeByteArray(item.pngBytes, 0, item.pngBytes.size) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                                    .clickable { onUseSavedSignature(item.pngBytes) }
                            ) {
                                if (bmp != null) {
                                    Image(bitmap = bmp.asImageBitmap(), contentDescription = item.name, modifier = Modifier.fillMaxSize().padding(4.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteSavedSignature(item.path) },
                                    modifier = Modifier.align(Alignment.TopEnd).size(20.dp)
                                ) {
                                    Icon(Icons.Default.Close, "Delete", tint = AcroRed, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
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
                    onApplySignature(baos.toByteArray())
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
                        IconButton(onClick = { selectedIdx = (selectedIdx - 1 + drafts.size) % drafts.size }) { Icon(Icons.Default.ArrowBack, "Prev") }
                        Text("Page $curPage / ${drafts.size}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        IconButton(onClick = { selectedIdx = (selectedIdx + 1) % drafts.size }) { Icon(Icons.Default.ArrowForward, "Next") }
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
                    if (previewBmp != null) {
                        Image(bitmap = previewBmp.asImageBitmap(), contentDescription = "Scan preview", modifier = Modifier.fillMaxWidth().height(150.dp))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { onUpdateDraft(cur.id) { it.copy(useEnhanced = false, canRedo = true) } }) { Text("Undo", fontSize = 11.sp) }
                        TextButton(onClick = { onUpdateDraft(cur.id) { it.copy(useEnhanced = true) } }) { Text("Redo", fontSize = 11.sp) }
                        TextButton(onClick = { onUpdateDraft(cur.id) { it.copy(useEnhanced = false, scanMode = PhotoScanMode.ENHANCED_PHOTO) } }) { Text("Back to Original", fontSize = 11.sp) }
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
                        OutlinedButton(onClick = onBackupVault, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Backup Vault to Drive / Storage (.zip)", fontSize = 12.sp)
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
                                Text("All-Top Toolbar Active (Zero Bottom UI)", fontSize = 10.sp)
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
    val today = remember { java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US).format(java.util.Date()) }
    var includeDate by remember { mutableStateOf(true) }
    var customText by remember { mutableStateOf("") }
    val stamps = listOf(
        "APPROVED" to 0xFF16A34A.toInt(), "CONFIDENTIAL" to 0xFFDC2626.toInt(),
        "DRAFT" to 0xFFD97706.toInt(), "REVIEWED" to 0xFF2563EB.toInt(),
        "RECEIVED" to 0xFF9333EA.toInt(), "PAID" to 0xFF059669.toInt()
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stamps & Auto-Date Seals", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Include Today's Date ($today)", fontSize = 12.sp)
                    Switch(checked = includeDate, onCheckedChange = { includeDate = it })
                }
                stamps.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { (label, argb) ->
                            OutlinedButton(
                                onClick = {
                                    val finalText = if (includeDate) "$label - $today" else label
                                    onSelect(finalText, argb)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(label, color = Color(argb), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = customText,
                    onValueChange = { customText = it },
                    label = { Text("Custom / Hanko / Company Seal Text", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (customText.isNotBlank()) {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                    onClick = {
                        val finalText = if (includeDate) "${customText.trim()} - $today" else customText.trim()
                        onSelect(finalText, 0xFFDC2626.toInt())
                    }
                ) { Text("Use Custom Stamp") }
            }
        },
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
                                IconButton(onClick = { if (idx > 0) { val tmp = items[idx - 1]; items[idx - 1] = items[idx]; items[idx] = tmp } }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.ArrowBack, "Left", modifier = Modifier.size(16.dp)) }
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
    googleAccountEmail: String,
    onDismiss: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onToggleOnline: (Boolean) -> Unit
) {
    var isOn by remember { mutableStateOf(enabled) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Google & Gemini AI", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Built-in offline AI & ML Kit OCR always work with zero setup. Turn on Online Gemini to connect with your Google account—no API keys needed.",
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Online Gemini AI", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Switch(checked = isOn, onCheckedChange = { isOn = it; onToggleOnline(it) })
                }
                if (isOn) {
                    if (googleAccountEmail.isNotBlank()) {
                        Surface(
                            color = Color(0xFF059669).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                                Text("Signed in: $googleAccountEmail", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    } else {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                            onClick = onSignInWithGoogle,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AccountCircle, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign in with Google", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun CompressPdfDialog(
    onDismiss: () -> Unit,
    onCompress: (CompressionLevel) -> Unit,
    onCompressTargetKb: (Int) -> Unit
) {
    var useTargetKb by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(CompressionLevel.MEDIUM) }
    var targetKbInput by remember { mutableStateOf("200") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compress PDF / Exact KB", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = !useTargetKb, onClick = { useTargetKb = false }, label = { Text("Quality Presets", fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = useTargetKb, onClick = { useTargetKb = true }, label = { Text("Exact KB Limit", fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                }
                if (!useTargetKb) {
                    Text("Reduce PDF file size for fast sharing on WhatsApp or email:", fontSize = 12.sp)
                    CompressionLevel.entries.forEach { lvl ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { selected = lvl }.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected == lvl, onClick = { selected = lvl })
                            Text(lvl.label, fontSize = 13.sp)
                        }
                    }
                } else {
                    Text("Auto-fit PDF under an exact upload portal limit (Exam, Govt, Job, Visa):", fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(100, 200, 500, 1024).forEach { kb ->
                            FilterChip(
                                selected = targetKbInput == kb.toString(),
                                onClick = { targetKbInput = kb.toString() },
                                label = { Text(if (kb >= 1024) "1 MB" else "${kb}KB", fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = targetKbInput,
                        onValueChange = { s -> targetKbInput = s.filter { it.isDigit() } },
                        label = { Text("Custom Target Size (KB)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                onClick = {
                    if (useTargetKb) onCompressTargetKb((targetKbInput.toIntOrNull() ?: 200).coerceAtLeast(30))
                    else onCompress(selected)
                }
            ) { Text("Compress & Save") }
        },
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
    onSharePdf: () -> Unit,
    onShareCompressedPdf: () -> Unit,
    onShareProtectedPdf: (String) -> Unit,
    onSharePageImage: () -> Unit,
    onSharePageText: () -> Unit
) {
    var showPasswordInput by remember { mutableStateOf(false) }
    var sharePassword by remember { mutableStateOf("") }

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
                Text(fileName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), maxLines = 1)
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
                            onClick = { onShareProtectedPdf(sharePassword) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Encrypt & Share") }
                    }
                } else {
                    ToolSheetRow(Icons.Default.PictureAsPdf, "Share PDF", "Send full PDF via WhatsApp, Gmail, Drive", onSharePdf)
                    ToolSheetRow(Icons.Default.Compress, "Share Compressed PDF", "Reduce size first for fast WhatsApp/email", onShareCompressedPdf)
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
fun UnlockPdfDialog(onDismiss: () -> Unit, onUnlock: (String) -> Unit) {
    var pw by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unlock / Remove PDF Password", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter the current password once (e.g., e-Aadhaar, bank statement, or payslip) to save a permanent unlocked copy offline:", fontSize = 12.sp)
                OutlinedTextField(
                    value = pw,
                    onValueChange = { pw = it },
                    label = { Text("Current PDF Password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onUnlock(pw) }) {
                Text("Unlock & Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PrivacyScrubberDialog(
    matches: List<PiiMatch>,
    onDismiss: () -> Unit,
    onRedactAllPii: () -> Unit,
    onScrubMetadata: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = AcroRed)
                Text("Privacy & PII Scrubber", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Text("100% offline privacy scan on the current page (emails, phones, PAN, Aadhaar, SSN, cards, IBAN):", fontSize = 12.sp)
                if (matches.isEmpty()) {
                    Text("No sensitive PII detected on this page.", fontSize = 12.sp, color = Color(0xFF34D399), fontWeight = FontWeight.SemiBold)
                } else {
                    matches.take(10).forEach { m ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color.Gray.copy(alpha = 0.12f)).padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(m.category, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AcroRed)
                            Text(m.maskedPreview, fontSize = 12.sp)
                        }
                    }
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                        onClick = onRedactAllPii,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Redact All ${matches.size} Detected Item(s)") }
                }
                HorizontalDivider()
                OutlinedButton(onClick = onScrubMetadata, modifier = Modifier.fillMaxWidth()) {
                    Text("Strip Hidden Metadata & Save Clean PDF", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun StudyNotesDialog(
    summary: String,
    noteLinks: List<StudyNoteLink>,
    flashcards: List<FlashcardItem>,
    readingStats: ReadingStats,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) } // 0=Notebook, 1=Flashcards, 2=Export
    val haptic = LocalHapticFeedback.current
    var cardIndex by remember { mutableStateOf(0) }
    var reviewedCount by remember { mutableStateOf(0) }
    var showAnswer by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Study Hub", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Surface(color = Color(0xFFEA580C).copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.LocalFireDepartment, null, tint = Color(0xFFFB923C), modifier = Modifier.size(14.dp))
                        Text("${readingStats.streakDays}d · ${readingStats.totalPagesRead}p", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFB923C))
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Notebook", fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Quiz (${flashcards.size})", fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("Export", fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                }
                when (tab) {
                    0 -> {
                        if (noteLinks.isEmpty()) {
                            Text("Highlight text, add sticky notes, or bookmark pages—every item appears here with one-tap Jump-to-Page links.", fontSize = 12.sp, color = Color.Gray)
                        } else {
                            noteLinks.forEach { item ->
                                Surface(
                                    color = Color.Gray.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(item.pageIndex) }
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${item.kind} · Page ${item.pageIndex + 1}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AcroRed)
                                            Text(item.text, fontSize = 12.sp, maxLines = 3)
                                        }
                                        Icon(Icons.Default.ArrowForward, "Jump", tint = AcroRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (flashcards.isEmpty()) {
                            Text("Open any readable PDF page or add bookmarks/notes to auto-generate active-recall flashcards.", fontSize = 12.sp, color = Color.Gray)
                        } else {
                            val safeIdx = cardIndex.coerceIn(0, flashcards.lastIndex)
                            val card = flashcards[safeIdx]
                            if (reviewedCount >= flashcards.size) {
                                Surface(color = Color(0xFF059669).copy(alpha = 0.18f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text("Quiz Complete! Reviewed all ${flashcards.size} card(s).", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                                }
                            }
                            Surface(
                                color = Color(0xFF1E3A8A).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF3B82F6), RoundedCornerShape(12.dp)).clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showAnswer = !showAnswer
                                }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Card ${safeIdx + 1} / ${flashcards.size}  ·  Page ${card.pageIndex + 1}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF60A5FA))
                                    Text(card.prompt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    if (showAnswer) {
                                        HorizontalDivider()
                                        Text(card.answer, fontSize = 12.sp)
                                    } else {
                                        Text("Tap card to reveal answer", fontSize = 11.sp, color = Color.Gray)
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = { onJumpToPage(card.pageIndex) }) { Text("Jump to Page ${card.pageIndex + 1}", fontSize = 11.sp) }
                                Button(
                                    colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        reviewedCount += 1
                                        cardIndex = (safeIdx + 1) % flashcards.size
                                        showAnswer = false
                                    }
                                ) { Text("Next Card", fontSize = 11.sp) }
                            }
                        }
                    }
                    else -> {
                        OutlinedTextField(
                            value = summary,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth().height(230.dp),
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { PdfEngine.shareText(context, summary, "Share Study Notes") }) { Text("Share") }
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AcroRed),
                    onClick = { clipboard.setText(AnnotatedString(summary)); onDismiss() }
                ) { Text("Copy") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun QuickRecipesDialog(
    onDismiss: () -> Unit,
    onPortal200Kb: () -> Unit,
    onPortal100Kb: () -> Unit,
    onScrubAndShare: () -> Unit,
    onScanSearchable: () -> Unit,
    onUnlockPdf: () -> Unit,
    onTranslateRead: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFFFB923C))
                Text("Smart Quick Recipes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Text("One-tap workflows for everyday document tasks:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f))
                ToolSheetRow(Icons.Default.Compress, "Portal Ready (< 200 KB)", "Auto-fit PDF under 200 KB for DigiLocker / job portals", onPortal200Kb)
                ToolSheetRow(Icons.Default.Compress, "Strict Exam Limit (< 100 KB)", "Auto-fit PDF under 100 KB for govt & exam uploads", onPortal100Kb)
                ToolSheetRow(Icons.Default.PrivacyTip, "Scrub PII + Metadata & Share", "Auto-redact sensitive data, strip metadata & share now", onScrubAndShare)
                ToolSheetRow(Icons.Default.CameraAlt, "Scan to Searchable PDF", "Camera/gallery scan with invisible OCR text layer", onScanSearchable)
                ToolSheetRow(Icons.Default.LockOpen, "Unlock Password-Protected PDF", "Remove password from e-Aadhaar / bank statements", onUnlockPdf)
                ToolSheetRow(Icons.Default.Translate, "Translate & Read Aloud", "Read directly in 9 languages with offline packs", onTranslateRead)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
