package com.acrofree.pdfstudio.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acrofree.pdfstudio.model.*
import com.acrofree.pdfstudio.ui.theme.AcroRed
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllToolsBottomSheet(
    onDismiss: () -> Unit,
    onOrganize: () -> Unit,
    onMerge: () -> Unit,
    onSplit: () -> Unit,
    onSign: () -> Unit,
    onStamp: () -> Unit,
    onWatermark: () -> Unit,
    onHeaderFooter: () -> Unit,
    onExtractText: () -> Unit,
    onExportPng: () -> Unit,
    onProperties: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("All PDF Tools", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Surface(color = Color(0xFF059669).copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                    Text("100% FREE", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
            ToolSheetRow(Icons.Default.GridView, "Organize Pages", "Reorder, rotate, duplicate, delete, insert blank", onOrganize)
            ToolSheetRow(Icons.Default.CallMerge, "Combine / Merge PDFs", "Join multiple PDF files into one document", onMerge)
            ToolSheetRow(Icons.Default.ContentCut, "Split / Extract Pages", "Save selected page ranges to a new PDF", onSplit)
            ToolSheetRow(Icons.Default.Draw, "Fill & Sign", "Draw your signature and place anywhere", onSign)
            ToolSheetRow(Icons.Default.Verified, "Add Stamp", "Approved, Confidential, Draft, Reviewed, Paid", onStamp)
            ToolSheetRow(Icons.Default.WaterDrop, "Add Watermark", "Apply diagonal watermark to all pages", onWatermark)
            ToolSheetRow(Icons.Default.FormatListNumbered, "Header, Footer & Page Numbers", "Auto-number every page", onHeaderFooter)
            ToolSheetRow(Icons.Default.Description, "Extract All Text", "Read, copy, or export plain text", onExtractText)
            ToolSheetRow(Icons.Default.Image, "Export Current Page as PNG", "Save high-resolution page image", onExportPng)
            ToolSheetRow(Icons.Default.Info, "Document Properties", "View and edit PDF title, author & subject", onProperties)
            Spacer(Modifier.height(24.dp))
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
            .padding(vertical = 10.dp, horizontal = 8.dp),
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
fun SignaturePadDialog(
    onDismiss: () -> Unit,
    onApplySignature: (ByteArray) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw Your Signature", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, Color.Gray, RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset -> currentStroke = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStroke = currentStroke + change.position
                                },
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
                                drawPath(path, Color(0xFF111827), style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                    }
                }
                TextButton(onClick = { strokes.clear(); currentStroke = emptyList() }) {
                    Text("Clear Pad")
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
                        color = android.graphics.Color.BLACK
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
            ) { Text("Place Signature") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StampPickerDialog(
    onDismiss: () -> Unit,
    onSelect: (String, Int) -> Unit
) {
    val stamps = listOf(
        "APPROVED" to 0xFF16A34A.toInt(),
        "CONFIDENTIAL" to 0xFFDC2626.toInt(),
        "DRAFT" to 0xFFD97706.toInt(),
        "REVIEWED" to 0xFF2563EB.toInt(),
        "FINAL" to 0xFF9333EA.toInt(),
        "PAID" to 0xFF059669.toInt()
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose Stamp", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stamps.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { (label, argb) ->
                            OutlinedButton(
                                onClick = { onSelect(label, argb) },
                                modifier = Modifier.weight(1f)
                            ) {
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
fun OrganizePagesDialog(
    pageCount: Int,
    thumbnails: Map<Int, Bitmap>,
    onDismiss: () -> Unit,
    onApply: (List<OrganizePageItem>) -> Unit
) {
    val items = remember {
        mutableStateListOf<OrganizePageItem>().apply {
            for (i in 0 until pageCount) add(OrganizePageItem(i, 0))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Organize Pages", fontWeight = FontWeight.Bold)
                TextButton(onClick = { items.add(OrganizePageItem(-1, 0)) }) { Text("+ Blank") }
            }
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(items) { idx, item ->
                    Card {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            val bmp = if (item.sourcePageIndex >= 0) thumbnails[item.sourcePageIndex] else null
                            if (bmp != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Page ${idx + 1}",
                                    modifier = Modifier.height(90.dp).fillMaxWidth()
                                )
                            } else {
                                Box(Modifier.height(90.dp).fillMaxWidth().background(Color.White), contentAlignment = Alignment.Center) {
                                    Text("Blank", color = Color.Gray, fontSize = 12.sp)
                                }
                            }
                            Text("Page ${idx + 1}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row {
                                IconButton(onClick = { if (idx > 0) { val tmp = items[idx - 1]; items[idx - 1] = items[idx]; items[idx] = tmp } }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.ArrowBack, "Left", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { items[idx] = item.copy(extraRotation = (item.extraRotation + 90) % 360) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.RotateRight, "Rotate", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { if (items.size > 1) items.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, "Delete", tint = AcroRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onApply(items.toList()) }) {
                Text("Apply")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun TextPromptDialog(
    title: String,
    initialValue: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
        },
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = { onConfirm(value) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun WatermarkDialog(
    current: WatermarkConfig?,
    onDismiss: () -> Unit,
    onApply: (WatermarkConfig?) -> Unit
) {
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
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = {
                onApply(if (text.isBlank()) null else WatermarkConfig(text = text.trim(), opacity = opacity))
            }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = { onApply(null) }) { Text("Remove") }
        }
    )
}

@Composable
fun HeaderFooterDialog(
    current: HeaderFooterConfig?,
    onDismiss: () -> Unit,
    onApply: (HeaderFooterConfig?) -> Unit
) {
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
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = {
                onApply(HeaderFooterConfig(header.trim(), footer.trim(), pageNums))
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = { onApply(null) }) { Text("Clear") } }
    )
}

@Composable
fun ExtractTextDialog(
    text: String,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Extracted Document Text", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth().height(280.dp)
            )
        },
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = {
                clipboard.setText(AnnotatedString(text))
                onDismiss()
            }) { Text("Copy All") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun PropertiesDialog(
    state: PdfUiState,
    onDismiss: () -> Unit,
    onSave: (PdfMetadata) -> Unit
) {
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
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = AcroRed), onClick = {
                onSave(PdfMetadata(title.trim(), author.trim(), subject.trim()))
            }) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
