package com.acrofree.pdfstudio.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import com.acrofree.pdfstudio.model.*
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import com.tom_roush.pdfbox.util.Matrix as PdfMatrix
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

object PdfEngine {

    fun createSamplePdf(outputFile: File) {
        val doc = android.graphics.pdf.PdfDocument()
        try {
            val titlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE; textSize = 22f; isFakeBoldText = true
            }
            val subPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(215, 220, 228); textSize = 11f
            }
            val headingPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 34, 42); textSize = 16f; isFakeBoldText = true
            }
            val bodyPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(55, 62, 74); textSize = 11f
            }
            val footerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(120, 125, 135); textSize = 9f
            }
            val fillPaint = android.graphics.Paint()
            val strokePaint = android.graphics.Paint().apply {
                style = android.graphics.Paint.Style.STROKE
                color = Color.rgb(180, 186, 196)
                strokeWidth = 1.2f
            }

            val p1 = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, 1).create())
            val c1 = p1.canvas
            fillPaint.color = Color.rgb(15, 29, 64); c1.drawRect(0f, 0f, 612f, 102f, fillPaint)
            fillPaint.color = Color.rgb(225, 37, 27); c1.drawRect(0f, 102f, 612f, 108f, fillPaint)
            c1.drawText("DOCCRAFT", 48f, 52f, titlePaint)
            c1.drawText("Free Android PDF Reader, Liquid Mode & Protected Editor", 48f, 78f, subPaint)
            c1.drawText("Welcome to Safe Reader Mode", 48f, 152f, headingPaint)

            val items = listOf(
                "1. Safe Reader Mode: Tap words to select & copy text, pinch-to-zoom, or use Liquid Mode.",
                "2. Liquid Mode: Reflows any PDF into clean mobile text with adjustable A-/A+ font sizes.",
                "3. Protected Edit Mode: Tap Edit PDF (with optional 4-digit PIN & Biometrics) to unlock edits.",
                "4. Photo Signature: Upload a photo of your signature on paper to extract clean transparent ink.",
                "5. Full Markup: Highlight, Underline, Freehand Draw, Text Boxes, Sticky Notes & Redact.",
                "6. Organize, Merge & Split: Reorder, rotate, delete, combine PDFs, or extract pages.",
                "7. Watermark, Page Numbers, Text-to-Speech & Native Android Print — 100% Free Forever."
            )
            items.forEachIndexed { idx, line ->
                c1.drawText(line, 48f, 192f + idx * 28f, bodyPaint)
            }
            c1.drawText("Page 1 - DocCraft Sample", 48f, 755f, footerPaint)
            doc.finishPage(p1)

            val p2 = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, 2).create())
            val c2 = p2.canvas
            c2.drawText("SAMPLE APPROVAL & SIGN-OFF FORM", 48f, 64f, headingPaint)
            fillPaint.color = Color.rgb(225, 37, 27); c2.drawRect(48f, 74f, 564f, 77f, fillPaint)
            c2.drawText("Enter Edit Mode to fill fields, place stamps, redact text, or upload your signature photo.", 48f, 104f, bodyPaint)
            listOf("Full Name:" to 160f, "Department:" to 215f, "Reference ID:" to 270f).forEach { (label, y) ->
                c2.drawText(label, 48f, y + 18f, bodyPaint)
                c2.drawRect(180f, y, 564f, y + 28f, strokePaint)
            }
            c2.drawText("Signature:", 48f, 360f, bodyPaint)
            c2.drawRect(48f, 375f, 348f, 465f, strokePaint)
            c2.drawText("Page 2 - DocCraft Sample", 48f, 755f, footerPaint)
            doc.finishPage(p2)

            FileOutputStream(outputFile).use { fos -> doc.writeTo(fos) }
        } finally {
            doc.close()
        }
    }

    private fun drawText(
        cs: PDPageContentStream,
        font: PDType1Font,
        size: Float,
        x: Float,
        y: Float,
        r: Int,
        g: Int,
        b: Int,
        text: String
    ) {
        val safe = text.map { if (it.code in 32..126) it else ' ' }.joinToString("")
        cs.beginText()
        cs.setFont(font, size)
        cs.setNonStrokingColor(r, g, b)
        cs.newLineAtOffset(x, y)
        cs.showText(safe)
        cs.endText()
    }

    fun getPageCount(file: File): Int {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer -> return renderer.pageCount }
        }
    }

    fun renderPageBitmap(file: File, pageIndex: Int, scale: Float, extraRotation: Int = 0): Bitmap {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                renderer.openPage(pageIndex).use { page ->
                    val maxDim = if (scale > 1.0f) 2400 else 360
                    val rawW = (page.width * scale).toInt().coerceAtLeast(64)
                    val rawH = (page.height * scale).toInt().coerceAtLeast(64)
                    val ratio = minOf(1f, maxDim.toFloat() / maxOf(rawW, rawH).toFloat())
                    val w = (rawW * ratio).toInt().coerceAtLeast(64)
                    val h = (rawH * ratio).toInt().coerceAtLeast(64)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    Canvas(bmp).drawColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    if (extraRotation % 360 == 0) return bmp
                    val matrix = Matrix().apply { postRotate(extraRotation.toFloat()) }
                    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                    bmp.recycle()
                    return rotated
                }
            }
        }
    }

    /**
     * Extracts normalized word bounding boxes for tap/drag text selection & copy in Reader Mode.
     */
    fun extractWordBoxes(file: File, pageIndex: Int): List<WordBox> {
        val boxes = mutableListOf<WordBox>()
        PDDocument.load(file).use { doc ->
            if (pageIndex !in 0 until doc.numberOfPages) return emptyList()
            val page = doc.getPage(pageIndex)
            val pageW = page.mediaBox.width.coerceAtLeast(1f)
            val pageH = page.mediaBox.height.coerceAtLeast(1f)

            val stripper = object : PDFTextStripper() {
                override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                    if (textPositions.isNullOrEmpty()) return
                    var wordStart = 0
                    for (i in 0..textPositions.size) {
                        val isBreak = i == textPositions.size || textPositions[i].unicode.isBlank()
                        if (isBreak) {
                            if (i > wordStart) {
                                val sub = textPositions.subList(wordStart, i)
                                val wordStr = sub.joinToString("") { it.unicode }.trim()
                                if (wordStr.isNotEmpty()) {
                                    val minX = sub.minOf { it.xDirAdj }
                                    val maxX = sub.maxOf { it.xDirAdj + it.widthDirAdj }
                                    val maxH = sub.maxOf { it.heightDir.coerceAtLeast(8f) }
                                    val baseY = sub.maxOf { it.yDirAdj }
                                    val topY = (baseY - maxH).coerceAtLeast(0f)
                                    boxes.add(
                                        WordBox(
                                            text = wordStr,
                                            x = (minX / pageW).coerceIn(0f, 1f),
                                            y = (topY / pageH).coerceIn(0f, 1f),
                                            width = ((maxX - minX) / pageW).coerceIn(0.01f, 1f),
                                            height = ((maxH * 1.25f) / pageH).coerceIn(0.01f, 0.2f)
                                        )
                                    )
                                }
                            }
                            wordStart = i + 1
                        }
                    }
                }
            }
            stripper.startPage = pageIndex + 1
            stripper.endPage = pageIndex + 1
            stripper.getText(doc)
        }
        return boxes
    }

    /**
     * Converts an uploaded photo of a handwritten signature on paper into a clean,
     * cropped, transparent-background PNG signature in the chosen ink color.
     */
    fun processSignaturePhoto(imageBytes: ByteArray, inkArgb: Int): ByteArray {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, opts)
        var sample = 1
        while (opts.outWidth / sample > 900 || opts.outHeight / sample > 900) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val src = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, decodeOpts)
            ?: return imageBytes

        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        src.recycle()

        // Estimate paper brightness using median/mean luminance
        var lumSum = 0L
        for (p in pixels) {
            val lum = (Color.red(p) * 299 + Color.green(p) * 587 + Color.blue(p) * 114) / 1000
            lumSum += lum
        }
        val avgLum = (lumSum / pixels.size.coerceAtLeast(1)).toInt()
        val threshold = (avgLum - 32).coerceIn(85, 195)

        val inkR = Color.red(inkArgb)
        val inkG = Color.green(inkArgb)
        val inkB = Color.blue(inkArgb)

        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0

        for (y in 0 until h) {
            for (x in 0 until w) {
                val p = pixels[y * w + x]
                val lum = (Color.red(p) * 299 + Color.green(p) * 587 + Color.blue(p) * 114) / 1000
                if (lum < threshold) {
                    val alpha = (((threshold - lum).toFloat() / threshold.coerceAtLeast(1)) * 340f)
                        .toInt()
                        .coerceIn(110, 255)
                    pixels[y * w + x] = Color.argb(alpha, inkR, inkG, inkB)
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                } else {
                    pixels[y * w + x] = Color.TRANSPARENT
                }
            }
        }

        val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBmp.setPixels(pixels, 0, w, 0, 0, w, h)

        val cropped = if (maxX > minX && maxY > minY) {
            val pad = 12
            val cx = (minX - pad).coerceAtLeast(0)
            val cy = (minY - pad).coerceAtLeast(0)
            val cw = (maxX - minX + pad * 2).coerceAtMost(w - cx)
            val ch = (maxY - minY + pad * 2).coerceAtMost(h - cy)
            Bitmap.createBitmap(outBmp, cx, cy, cw, ch).also { outBmp.recycle() }
        } else {
            outBmp
        }

        val baos = ByteArrayOutputStream()
        cropped.compress(Bitmap.CompressFormat.PNG, 100, baos)
        cropped.recycle()
        return baos.toByteArray()
    }

    fun readMetadata(file: File): PdfMetadata {
        return try {
            PDDocument.load(file).use { doc ->
                val info = doc.documentInformation
                PdfMetadata(
                    title = info.title ?: file.nameWithoutExtension,
                    author = info.author ?: "",
                    subject = info.subject ?: ""
                )
            }
        } catch (_: Exception) {
            PdfMetadata(title = file.nameWithoutExtension)
        }
    }

    fun extractAllText(file: File): List<String> {
        val pages = mutableListOf<String>()
        PDDocument.load(file).use { doc ->
            val stripper = PDFTextStripper()
            for (i in 1..doc.numberOfPages) {
                stripper.startPage = i
                stripper.endPage = i
                pages.add(stripper.getText(doc).trim())
            }
        }
        return pages
    }

    fun searchText(file: File, query: String): List<SearchMatch> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val matches = mutableListOf<SearchMatch>()
        val pages = extractAllText(file)
        pages.forEachIndexed { idx, text ->
            val lower = text.lowercase()
            val qLower = q.lowercase()
            var pos = 0
            while (true) {
                val found = lower.indexOf(qLower, pos)
                if (found == -1) break
                val start = (found - 24).coerceAtLeast(0)
                val end = (found + q.length + 36).coerceAtMost(text.length)
                matches.add(SearchMatch(idx, text.substring(start, end).replace('\n', ' ').replace('\r', ' ')))
                pos = found + q.length
            }
        }
        return matches
    }

    fun saveEditedPdf(
        sourceFile: File,
        destFile: File,
        annotations: List<PdfAnnotation>,
        pageRotations: Map<Int, Int>,
        watermark: WatermarkConfig?,
        headerFooter: HeaderFooterConfig?,
        metadata: PdfMetadata
    ) {
        PDDocument.load(sourceFile).use { doc ->
            doc.documentInformation.title = metadata.title
            doc.documentInformation.author = metadata.author
            doc.documentInformation.subject = metadata.subject

            val total = doc.numberOfPages
            for (i in 0 until total) {
                val page = doc.getPage(i)
                val extraRot = pageRotations[i] ?: 0
                if (extraRot != 0) page.rotation = (page.rotation + extraRot) % 360
                val box = page.mediaBox
                val width = box.width
                val height = box.height

                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    if (watermark != null && watermark.text.isNotBlank()) {
                        cs.saveGraphicsState()
                        val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = watermark.opacity }
                        cs.setGraphicsStateParameters(gs)
                        val r = Color.red(watermark.colorArgb)
                        val g = Color.green(watermark.colorArgb)
                        val b = Color.blue(watermark.colorArgb)
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA_BOLD, watermark.fontSize)
                        cs.setNonStrokingColor(r, g, b)
                        cs.setTextMatrix(PdfMatrix.getRotateInstance(Math.toRadians(38.0), width * 0.22f, height * 0.36f))
                        cs.showText(watermark.text.map { if (it.code in 32..126) it else ' ' }.joinToString(""))
                        cs.endText()
                        cs.restoreGraphicsState()
                    }

                    if (headerFooter != null) {
                        if (headerFooter.header.isNotBlank()) {
                            drawText(cs, PDType1Font.HELVETICA, 10f, width * 0.35f, height - 24f, 80, 85, 95, headerFooter.header)
                        }
                        val footerParts = buildList {
                            if (headerFooter.footer.isNotBlank()) add(headerFooter.footer)
                            if (headerFooter.includePageNumbers) add("Page ${i + 1} of $total")
                        }
                        if (footerParts.isNotEmpty()) {
                            drawText(cs, PDType1Font.HELVETICA, 10f, width * 0.35f, 18f, 80, 85, 95, footerParts.joinToString("  -  "))
                        }
                    }

                    annotations.filter { it.pageIndex == i }.forEach { a ->
                        val r = Color.red(a.colorArgb)
                        val g = Color.green(a.colorArgb)
                        val b = Color.blue(a.colorArgb)
                        when (a.tool) {
                            AnnotationTool.HIGHLIGHT -> {
                                cs.saveGraphicsState()
                                val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = 0.35f }
                                cs.setGraphicsStateParameters(gs)
                                cs.setNonStrokingColor(r, g, b)
                                cs.addRect(a.x * width, height - (a.y + a.height) * height, a.width * width, a.height * height)
                                cs.fill()
                                cs.restoreGraphicsState()
                            }
                            AnnotationTool.REDACT -> {
                                cs.setNonStrokingColor(0, 0, 0)
                                cs.addRect(a.x * width, height - (a.y + a.height) * height, a.width * width, a.height * height)
                                cs.fill()
                            }
                            AnnotationTool.UNDERLINE, AnnotationTool.STRIKE -> {
                                cs.setStrokingColor(r, g, b)
                                cs.setLineWidth(a.strokeWidth.coerceAtLeast(1.5f) * 0.6f)
                                val py = height - a.y * height
                                cs.moveTo(a.x * width, py)
                                cs.lineTo(a.x2 * width, py)
                                cs.stroke()
                            }
                            AnnotationTool.DRAW -> if (a.points.size > 1) {
                                cs.setStrokingColor(r, g, b)
                                cs.setLineWidth(a.strokeWidth.coerceAtLeast(1.5f) * 0.7f)
                                cs.moveTo(a.points.first().x * width, height - a.points.first().y * height)
                                a.points.drop(1).forEach { pt -> cs.lineTo(pt.x * width, height - pt.y * height) }
                                cs.stroke()
                            }
                            AnnotationTool.RECT -> {
                                cs.setStrokingColor(r, g, b)
                                cs.setLineWidth(a.strokeWidth.coerceAtLeast(1.5f) * 0.7f)
                                cs.addRect(a.x * width, height - (a.y + a.height) * height, a.width * width, a.height * height)
                                cs.stroke()
                            }
                            AnnotationTool.CIRCLE -> {
                                cs.setStrokingColor(r, g, b)
                                cs.setLineWidth(a.strokeWidth.coerceAtLeast(1.5f) * 0.7f)
                                val rx = (a.width * width) / 2f
                                val ry = (a.height * height) / 2f
                                val cx = a.x * width + rx
                                val cy = height - (a.y + a.height) * height + ry
                                val k = 0.55228475f
                                cs.moveTo(cx + rx, cy)
                                cs.curveTo(cx + rx, cy + k * ry, cx + k * rx, cy + ry, cx, cy + ry)
                                cs.curveTo(cx - k * rx, cy + ry, cx - rx, cy + k * ry, cx - rx, cy)
                                cs.curveTo(cx - rx, cy - k * ry, cx - k * rx, cy - ry, cx, cy - ry)
                                cs.curveTo(cx + k * rx, cy - ry, cx + rx, cy - k * ry, cx + rx, cy)
                                cs.closeAndStroke()
                            }
                            AnnotationTool.TEXT, AnnotationTool.CHECKMARK -> {
                                val content = if (a.tool == AnnotationTool.CHECKMARK) "X" else a.text
                                val font = if (a.tool == AnnotationTool.CHECKMARK) PDType1Font.HELVETICA_BOLD else PDType1Font.HELVETICA
                                drawText(cs, font, a.fontSize, a.x * width, height - a.y * height - a.fontSize, r, g, b, content)
                            }
                            AnnotationTool.STICKY_NOTE -> {
                                val sx = a.x * width
                                val sy = height - a.y * height
                                cs.setNonStrokingColor(250, 204, 21)
                                cs.addRect(sx - 7f, sy - 7f, 14f, 14f)
                                cs.fill()
                                drawText(cs, PDType1Font.HELVETICA, 9f, sx + 10f, sy - 3f, 80, 60, 10, "Note: ${a.text.take(60)}")
                            }
                            AnnotationTool.STAMP -> {
                                val sx = a.x * width
                                val sy = height - a.y * height - 20f
                                cs.setStrokingColor(r, g, b)
                                cs.setLineWidth(2f)
                                cs.addRect(sx - 6f, sy - 6f, (a.text.length * 10.5f) + 14f, 26f)
                                cs.stroke()
                                drawText(cs, PDType1Font.HELVETICA_BOLD, 15f, sx, sy + 2f, r, g, b, a.text)
                            }
                            AnnotationTool.SIGNATURE -> {
                                val bytes = a.signaturePngBytes
                                if (bytes != null) {
                                    val pdImg = PDImageXObject.createFromByteArray(doc, bytes, "sig_${a.id}")
                                    val imgW = (a.width.coerceAtLeast(0.24f)) * width
                                    val imgH = imgW * (pdImg.height.toFloat() / pdImg.width.toFloat())
                                    cs.drawImage(pdImg, a.x * width, height - a.y * height - imgH, imgW, imgH)
                                }
                            }
                            AnnotationTool.SELECT -> Unit
                        }
                    }
                }
            }
            doc.save(destFile)
        }
    }

    fun mergePdfs(inputFiles: List<File>, destFile: File) {
        val merged = PDDocument()
        val opened = mutableListOf<PDDocument>()
        try {
            inputFiles.forEach { file ->
                val src = PDDocument.load(file)
                opened.add(src)
                for (i in 0 until src.numberOfPages) merged.importPage(src.getPage(i))
            }
            merged.save(destFile)
        } finally {
            merged.close()
            opened.forEach { runCatching { it.close() } }
        }
    }

    fun splitPdf(sourceFile: File, zeroBasedIndices: List<Int>, destFile: File) {
        PDDocument.load(sourceFile).use { src ->
            PDDocument().use { out ->
                zeroBasedIndices.distinct().sorted().forEach { idx ->
                    if (idx in 0 until src.numberOfPages) out.importPage(src.getPage(idx))
                }
                out.save(destFile)
            }
        }
    }

    fun organizePages(sourceFile: File, plan: List<OrganizePageItem>, destFile: File) {
        PDDocument.load(sourceFile).use { src ->
            PDDocument().use { out ->
                plan.forEach { item ->
                    if (item.sourcePageIndex < 0) {
                        out.addPage(PDPage(PDRectangle.LETTER))
                    } else if (item.sourcePageIndex in 0 until src.numberOfPages) {
                        val imported = out.importPage(src.getPage(item.sourcePageIndex))
                        if (item.extraRotation != 0) imported.rotation = (imported.rotation + item.extraRotation) % 360
                    }
                }
                out.save(destFile)
            }
        }
    }

    fun exportPageAsPng(sourceFile: File, pageIndex: Int, extraRotation: Int, destPng: File) {
        val bmp = renderPageBitmap(sourceFile, pageIndex, scale = 2.6f, extraRotation = extraRotation)
        FileOutputStream(destPng).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }
        bmp.recycle()
    }

    fun computeSuggestedOutlines(words: List<WordBox>): List<SuggestedOutline> {
        if (words.isEmpty()) {
            return listOf(
                SuggestedOutline("Suggested Capture 1", 0.06f, 0.08f, 0.88f, 0.34f),
                SuggestedOutline("Suggested Capture 2", 0.06f, 0.46f, 0.88f, 0.38f)
            )
        }
        val sorted = words.sortedBy { it.y }
        val clusters = mutableListOf<MutableList<WordBox>>()
        for (w in sorted) {
            val last = clusters.lastOrNull()
            if (last != null && kotlin.math.abs(w.y - last.last().y) < 0.045f) {
                last.add(w)
            } else {
                clusters.add(mutableListOf(w))
            }
        }
        return clusters
            .filter { it.size >= 4 }
            .take(3)
            .mapIndexed { idx, group ->
                val minX = (group.minOf { it.x } - 0.015f).coerceAtLeast(0.02f)
                val minY = (group.minOf { it.y } - 0.015f).coerceAtLeast(0.02f)
                val maxX = (group.maxOf { it.x + it.width } + 0.015f).coerceAtMost(0.98f)
                val maxY = (group.maxOf { it.y + it.height } + 0.015f).coerceAtMost(0.98f)
                SuggestedOutline(
                    label = if (idx == 0) "Suggested Capture" else "Block ${idx + 1}",
                    x = minX,
                    y = minY,
                    width = (maxX - minX).coerceAtLeast(0.15f),
                    height = (maxY - minY).coerceAtLeast(0.06f)
                )
            }
    }

    fun enhanceDocumentPhoto(imageBytes: ByteArray): ByteArray {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, opts)
        var sample = 1
        while (opts.outWidth / sample > 1600 || opts.outHeight / sample > 1600) sample *= 2
        val src = BitmapFactory.decodeByteArray(
            imageBytes, 0, imageBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return imageBytes

        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        src.recycle()

        for (i in pixels.indices) {
            val p = pixels[i]
            val r = Color.red(p)
            val g = Color.green(p)
            val b = Color.blue(p)
            val lum = (r * 299 + g * 587 + b * 114) / 1000
            if (lum > 185) {
                pixels[i] = Color.rgb(252, 252, 252)
            } else {
                val nr = ((r - 20) * 1.18f).toInt().coerceIn(0, 255)
                val ng = ((g - 20) * 1.18f).toInt().coerceIn(0, 255)
                val nb = ((b - 20) * 1.18f).toInt().coerceIn(0, 255)
                pixels[i] = Color.rgb(nr, ng, nb)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        val baos = ByteArrayOutputStream()
        out.compress(Bitmap.CompressFormat.JPEG, 92, baos)
        out.recycle()
        return baos.toByteArray()
    }

    fun buildPdfFromPhotoDrafts(
        drafts: List<PhotoPageDraft>,
        aiChanges: List<AiReviewChange>,
        compileChoice: AiCompileChoice,
        destFile: File
    ) {
        val doc = android.graphics.pdf.PdfDocument()
        try {
            if (drafts.size >= 2 && drafts.first().scanDocType == ScanDocType.ID_CARD) {
                val pInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, 1).create()
                val page = doc.startPage(pInfo)
                page.canvas.drawColor(Color.WHITE)
                drafts.take(2).forEachIndexed { slot, d ->
                    val b = if (d.useEnhanced) d.enhancedBytes else d.originalBytes
                    val bmp = BitmapFactory.decodeByteArray(b, 0, b.size)
                    if (bmp != null) {
                        val topY = if (slot == 0) 70f else 420f
                        val scale = minOf(480f / bmp.width.toFloat(), 300f / bmp.height.toFloat())
                        val dw = bmp.width * scale; val dh = bmp.height * scale
                        val left = (612f - dw) / 2f
                        page.canvas.drawBitmap(bmp, null, android.graphics.RectF(left, topY, left + dw, topY + dh), null)
                        bmp.recycle()
                    }
                }
                doc.finishPage(page)
                FileOutputStream(destFile).use { fos -> doc.writeTo(fos) }
                return
            }
            drafts.forEachIndexed { idx, draft ->
                val pageNum = idx + 1
                val changeForPage = aiChanges.find { it.pageNumber == pageNum }
                val applyAi = compileChoice == AiCompileChoice.VISUAL_POLISH_ONLY || (changeForPage?.keepAiRecommended ?: true)

                val pInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, pageNum).create()
                val page = doc.startPage(pInfo)
                val canvas = page.canvas

                if (draft.scanMode == PhotoScanMode.AI_EDITABLE_FONT && applyAi) {
                    canvas.drawColor(Color.WHITE)
                    val tf = when (draft.aiFont) {
                        AiDocFont.SANS -> Typeface.SANS_SERIF
                        AiDocFont.SERIF -> Typeface.SERIF
                        AiDocFont.MONO -> Typeface.MONOSPACE
                    }
                    val headPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(20, 24, 32); textSize = 15f; typeface = Typeface.create(tf, Typeface.BOLD)
                    }
                    val bodyPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(42, 46, 56); textSize = 11.5f; typeface = tf
                    }
                    val lines = draft.ocrText.ifBlank { "Document Page $pageNum" }.split('\n')
                    var y = 64f
                    lines.forEachIndexed { li, line ->
                        if (y < 750f) {
                            canvas.drawText(line.take(78), 48f, y, if (li == 0) headPaint else bodyPaint)
                            y += if (li == 0) 26f else 18f
                        }
                    }
                } else {
                    val rawImgBytes = if (draft.useEnhanced && applyAi) draft.enhancedBytes else draft.originalBytes
                    val imgBytes = if (draft.cropLeft > 0.005f || draft.cropTop > 0.005f || draft.cropRight < 0.995f || draft.cropBottom < 0.995f) {
                        cropImageBytes(rawImgBytes, draft.cropLeft, draft.cropTop, draft.cropRight, draft.cropBottom)
                    } else rawImgBytes
                    val decodedBmp = BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
                    val bmp = if (decodedBmp != null && draft.rotationDeg % 360 != 0) {
                        val m = Matrix().apply { postRotate(draft.rotationDeg.toFloat()) }
                        val rot = Bitmap.createBitmap(decodedBmp, 0, 0, decodedBmp.width, decodedBmp.height, m, true)
                        if (rot !== decodedBmp) decodedBmp.recycle()
                        rot
                    } else decodedBmp
                    if (bmp != null) {
                        val margin = if (applyAi) 24f else 0f
                        val availW = 612f - margin * 2f
                        val availH = 792f - margin * 2f
                        val scale = minOf(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                        val dw = bmp.width * scale
                        val dh = bmp.height * scale
                        val left = (612f - dw) / 2f
                        val top = (792f - dh) / 2f
                        canvas.drawColor(Color.WHITE)
                        canvas.drawBitmap(bmp, null, android.graphics.RectF(left, top, left + dw, top + dh), null)
                        bmp.recycle()
                    }
                }
                doc.finishPage(page)
            }
            FileOutputStream(destFile).use { fos -> doc.writeTo(fos) }
        } finally {
            doc.close()
        }
    }

    fun buildSinglePagePdfFromBitmap(bitmap: Bitmap, destFile: File) {
        val doc = android.graphics.pdf.PdfDocument()
        try {
            val pInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(bitmap.width.coerceAtLeast(100), bitmap.height.coerceAtLeast(100), 1).create()
            val page = doc.startPage(pInfo)
            page.canvas.drawBitmap(bitmap, 0f, 0f, null)
            doc.finishPage(page)
            FileOutputStream(destFile).use { fos -> doc.writeTo(fos) }
        } finally {
            doc.close()
        }
    }

    fun aiRedraftText(rawText: String, tone: String): String {
        val clean = rawText.trim().replace('\n', ' ')
        if (clean.isEmpty()) return ""
        return when (tone) {
            "summary" -> {
                val sentences = clean.split(Regex("[.!?]+")).map { it.trim() }.filter { it.isNotEmpty() }
                "Summary: " + sentences.take(2).joinToString(". ") + if (sentences.isNotEmpty()) "." else ""
            }
            "email" -> "Hi,\n\nSharing this key excerpt from the PDF:\n\n$clean\n\nBest regards,"
            "bullets" -> {
                val parts = clean.split(Regex("[.;]+")).map { it.trim() }.filter { it.isNotEmpty() }
                parts.joinToString("\n") { "• $it" }
            }
            else -> clean
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String = "Share via") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "Share Text via") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }


    suspend fun recognizeTextOffline(imageBytes: ByteArray): String = suspendCancellableCoroutine { cont ->
        val bmp = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
        if (bmp == null) {
            cont.resume("")
            return@suspendCancellableCoroutine
        }
        val image = InputImage.fromBitmap(bmp, 0)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                bmp.recycle()
                val text = visionText.textBlocks.joinToString("\n\n") { block ->
                    block.lines.joinToString("\n") { it.text }
                }.trim()
                cont.resume(text)
            }
            .addOnFailureListener {
                bmp.recycle()
                cont.resume("")
            }
    }


    fun sendPdfToGeminiApp(context: Context, pdfFile: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
            val direct = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                setPackage("com.google.android.apps.bard")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (direct.resolveActivity(context.packageManager) != null) {
                context.startActivity(direct)
                true
            } else {
                val chooser = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    "Send PDF to Google Gemini"
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(chooser)
                true
            }
        }.getOrDefault(false)
    }

    private val latestGeminiModels = listOf(
        "gemini-4-hydrogen",
        "gemini-3.8-flash",
        "gemini-3.6-flash",
        "gemini-3.5-flash-lite"
    )

    private fun callGeminiModel(key: String, modelId: String, fullPrompt: String): Result<String> {
        return runCatching {
            val encKey = java.net.URLEncoder.encode(key, "UTF-8")
            val url = java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$encKey")
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("x-goog-api-key", key)
                connectTimeout = 10000
                readTimeout = 25000
                doOutput = true
            }
            val body = org.json.JSONObject().apply {
                put("contents", org.json.JSONArray().put(
                    org.json.JSONObject().put("parts", org.json.JSONArray().put(
                        org.json.JSONObject().put("text", fullPrompt)
                    ))
                ))
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val respText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val errMsg = runCatching {
                    org.json.JSONObject(respText).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "HTTP $code"
                throw RuntimeException("HTTP $code ($modelId): $errMsg")
            }
            val json = org.json.JSONObject(respText)
            val parts = json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val part = parts.getJSONObject(i)
                if (!part.optBoolean("thought", false)) {
                    val t = part.optString("text", "")
                    if (t.isNotBlank()) {
                        if (sb.isNotEmpty()) sb.append("\n")
                        sb.append(t)
                    }
                }
            }
            val out = sb.toString().trim()
            if (out.isEmpty()) throw RuntimeException("Empty reply from $modelId")
            out
        }
    }

    private fun discoverLatestGeminiModel(key: String): String? {
        return runCatching {
            val encKey = java.net.URLEncoder.encode(key, "UTF-8")
            val url = java.net.URL("https://generativelanguage.googleapis.com/v1beta/models?key=$encKey")
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("x-goog-api-key", key)
                connectTimeout = 8000
                readTimeout = 10000
            }
            if (conn.responseCode !in 200..299) return@runCatching null
            val resp = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = org.json.JSONObject(resp).optJSONArray("models") ?: return@runCatching null
            val candidates = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val m = arr.getJSONObject(i)
                val name = m.optString("name", "").removePrefix("models/")
                val methods = m.optJSONArray("supportedGenerationMethods")?.toString().orEmpty()
                if (name.startsWith("gemini-") && methods.contains("generateContent") &&
                    !name.contains("image") && !name.contains("tts") && !name.contains("live") && !name.contains("embedding")
                ) {
                    candidates.add(name)
                }
            }
            candidates.firstOrNull { it.contains("flash") } ?: candidates.firstOrNull()
        }.getOrNull()
    }
fun offlineSmartAiAnswer(pdfText: String, question: String): String {
    val clean = pdfText.trim()
if (clean.isEmpty()) return "No readable text was found in this PDF to answer your question."
val q = question.trim().lowercase()
val sentences = clean.replace('\n', ' ')
    .split(Regex("(?<=[.!?])\\s+"))
    .map { it.trim() }
    .filter { it.length > 10 }
if (sentences.isEmpty()) return clean.take(600)

            if (q.contains("summar") || q.contains("overview") || q.contains("key")) {
            return buildString {
                append("Offline Summary:\n\n")
                sentences.take(5).forEachIndexed { idx, s -> append("${idx + 1}. $s\n") }
            }.trim()
        }
        val stopWords = setOf("what", "when", "where", "which", "about", "this", "that", "with", "from", "have", "does", "into", "your", "please", "explain", "tell")
        val keywords = q.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 && it !in stopWords }.toSet()
        val ranked = sentences.map { s ->
            val low = s.lowercase()
            val score = keywords.count { kw -> low.contains(kw) }
            s to score
        }.filter { it.second > 0 }.sortedByDescending { it.second }.take(4)
        return if (ranked.isNotEmpty()) {
            buildString {
                append("Relevant excerpts from this PDF:\n\n")
                ranked.forEach { (s, _) -> append("- $s\n") }
            }.trim()
        } else {
            buildString {
                append("No exact keyword match found offline. Key points from the document:\n\n")
                sentences.take(4).forEachIndexed { idx, s -> append("${idx + 1}. $s\n") }
            }.trim()
        }
}
    fun askGemini(apiKey: String, pdfContext: String, userPrompt: String): Result<String> {
        val key = apiKey.filter { !it.isWhitespace() && it != '"' && it != '\'' }
        if (key.length < 10) {
            return Result.failure(IllegalArgumentException("Please paste your Google Gemini API key first."))
        }
        val fullPrompt = if (pdfContext.isNotBlank()) {
            "You are DocCraft's integrated Google Gemini assistant. Answer using the PDF excerpt below clearly and concisely.\n\nPDF EXCERPT:\n${pdfContext.take(12000)}\n\nUSER REQUEST:\n$userPrompt"
        } else {
            userPrompt
        }
        var lastError: Throwable? = null
        for (modelId in latestGeminiModels) {
            val res = callGeminiModel(key, modelId, fullPrompt)
            if (res.isSuccess) return res
            lastError = res.exceptionOrNull()
            val msg = lastError?.message.orEmpty()
            if (msg.contains("API_KEY_INVALID", ignoreCase = true) || msg.contains("API key not valid", ignoreCase = true)) {
                return Result.failure(lastError ?: RuntimeException("Invalid API key"))
            }
        }
        val discovered = discoverLatestGeminiModel(key)
        if (discovered != null && discovered !in latestGeminiModels) {
            val res = callGeminiModel(key, discovered, fullPrompt)
            if (res.isSuccess) return res
            lastError = res.exceptionOrNull()
        }
        return Result.failure(lastError ?: RuntimeException("Unable to reach Google Gemini"))
    }

    fun testGeminiConnection(apiKey: String): Result<String> {
        val key = apiKey.filter { !it.isWhitespace() && it != '"' && it != '\'' }
        if (key.length < 10) {
            return Result.failure(IllegalArgumentException("Please paste your Google Gemini API key first."))
        }
        var lastError: Throwable? = null
        for (modelId in latestGeminiModels) {
            val res = callGeminiModel(key, modelId, "Reply with OK")
            if (res.isSuccess) return Result.success("Connected to Google Gemini ($modelId)!")
            lastError = res.exceptionOrNull()
            val msg = lastError?.message.orEmpty()
            if (msg.contains("API_KEY_INVALID", ignoreCase = true) || msg.contains("API key not valid", ignoreCase = true)) {
                return Result.failure(lastError ?: RuntimeException("Invalid API key"))
            }
        }
        val discovered = discoverLatestGeminiModel(key)
        if (discovered != null) {
            val res = callGeminiModel(key, discovered, "Reply with OK")
            if (res.isSuccess) return Result.success("Connected to Google Gemini ($discovered)!")
            lastError = res.exceptionOrNull()
        }
        return Result.failure(lastError ?: RuntimeException("Unable to reach Google Gemini"))
    }

    fun geminiRedraftText(apiKey: String, rawText: String, tone: String): String {
        if (apiKey.isBlank() || tone == "raw") return aiRedraftText(rawText, tone)
        return runCatching {
            val instruction = when (tone) {
                "summary" -> "Summarize this excerpt concisely in 2 clear sentences:"
                "email" -> "Redraft this excerpt as a polite, concise professional email:"
                "bullets" -> "Convert this excerpt into clean, scannable bullet points:"
                else -> "Polish and clarify this text without changing its meaning:"
            }
            val url = java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent")
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("x-goog-api-key", apiKey.trim())
                connectTimeout = 8000
                readTimeout = 12000
                doOutput = true
            }
            val body = org.json.JSONObject().apply {
                put("contents", org.json.JSONArray().put(
                    org.json.JSONObject().put("parts", org.json.JSONArray().put(
                        org.json.JSONObject().put("text", "$instruction\n\n$rawText")
                    ))
                ))
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val respText = conn.inputStream.bufferedReader().use { it.readText() }
            val json = org.json.JSONObject(respText)
            json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .trim()
        }.getOrElse { aiRedraftText(rawText, tone) }
    }


    fun aiTransformText(
        rawText: String,
        action: String,
        roleContext: String,
        onlineEnabled: Boolean,
        apiKey: String
    ): String {
        val clean = rawText.trim()
        if (clean.isEmpty()) return "No text available to process."
        val role = roleContext.trim().ifBlank { "General Reader" }

        if (onlineEnabled && apiKey.isNotBlank()) {
            val prompt = when (action) {
                "redraft" -> "Redraft this document text into polished, clear, professional prose:"
                "summary" -> "Summarize this document specifically for a $role. Highlight key takeaways, risks, and action items relevant to a $role:"
                "rephrase" -> "Rephrase this text using fresh, clear wording while preserving all facts:"
                "ppt" -> "Create a crisp 6-slide PowerPoint & Animation storyboard from this document (Slide Title, Bullet Points, Visual/Animation cue per slide):"
                else -> "Summarize this text clearly:"
            }
            val onlineResult = runCatching {
                val url = java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent")
                val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("x-goog-api-key", apiKey.trim())
                    connectTimeout = 8000
                    readTimeout = 15000
                    doOutput = true
                }
                val body = org.json.JSONObject().apply {
                    put("contents", org.json.JSONArray().put(
                        org.json.JSONObject().put("parts", org.json.JSONArray().put(
                            org.json.JSONObject().put("text", "$prompt\n\n${clean.take(12000)}")
                        ))
                    ))
                }
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val respText = conn.inputStream.bufferedReader().use { it.readText() }
                org.json.JSONObject(respText)
                    .getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getString("text").trim()
            }.getOrNull()
            if (!onlineResult.isNullOrBlank()) return onlineResult
        }

        // Built-in Offline AI Engine
        val sentences = clean.replace('\n', ' ').split(Regex("[.!?]+")).map { it.trim() }.filter { it.length > 8 }
        return when (action) {
            "redraft" -> "Redrafted Version (Offline AI):\n\n" + sentences.take(6).joinToString(". ") + if (sentences.isNotEmpty()) "." else clean
            "summary" -> buildString {
                append("Role-Focused Summary for $role (Offline AI):\n\n")
                sentences.take(4).forEachIndexed { idx, s -> append("${idx + 1}. $s.\n") }
            }.trim()
            "rephrase" -> "Rephrased Text (Offline AI):\n\n" + sentences.take(5).joinToString(" — ") { "In other words, $it" }
            "ppt" -> buildString {
                append("Presentation & Animation Outline (Generated from PDF):\n\n")
                val chunks = sentences.chunked(2).take(5)
                chunks.forEachIndexed { idx, grp ->
                    append("Slide ${idx + 1}: Key Point ${idx + 1} [Fade-In + Slide-Up]\n")
                    grp.forEach { append("  • $it\n") }
                    append("\n")
                }
            }.trim()
            else -> clean
        }
    }


    fun applyScanFilter(imageBytes: ByteArray, filter: ScanColorFilter): ByteArray {
        if (filter == ScanColorFilter.ORIGINAL) return imageBytes
        if (filter == ScanColorFilter.MAGIC_COLOR) return enhanceDocumentPhoto(imageBytes)
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, opts)
        var sample = 1
        while (opts.outWidth / sample > 1600 || opts.outHeight / sample > 1600) sample *= 2
        val src = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return imageBytes
        val w = src.width; val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        src.recycle()
        for (i in pixels.indices) {
            val p = pixels[i]
            val lum = (Color.red(p) * 299 + Color.green(p) * 587 + Color.blue(p) * 114) / 1000
            pixels[i] = if (filter == ScanColorFilter.BLACK_WHITE) {
                if (lum > 142) Color.WHITE else Color.rgb(18, 18, 18)
            } else {
                Color.rgb(lum, lum, lum)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        val baos = ByteArrayOutputStream()
        out.compress(Bitmap.CompressFormat.JPEG, 90, baos)
        out.recycle()
        return baos.toByteArray()
    }

    fun compressPdf(sourceFile: File, level: CompressionLevel, destFile: File) {
        val doc = android.graphics.pdf.PdfDocument()
        try {
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        val bmp = renderer.openPage(i).use { page ->
                            val w = (page.width * level.scale).toInt().coerceAtLeast(100)
                            val h = (page.height * level.scale).toInt().coerceAtLeast(100)
                            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                                Canvas(it).drawColor(Color.WHITE)
                                page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            }
                        }
                        val baos = ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.JPEG, level.quality, baos)
                        bmp.recycle()
                        val jpgBytes = baos.toByteArray()
                        val jpgBmp = BitmapFactory.decodeByteArray(jpgBytes, 0, jpgBytes.size)
                        val pInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, i + 1).create()
                        val outPage = doc.startPage(pInfo)
                        if (jpgBmp != null) {
                            outPage.canvas.drawBitmap(jpgBmp, null, android.graphics.RectF(0f, 0f, 612f, 792f), null)
                            jpgBmp.recycle()
                        }
                        doc.finishPage(outPage)
                    }
                }
            }
            FileOutputStream(destFile).use { fos -> doc.writeTo(fos) }
        } finally {
            doc.close()
        }
    }

    fun protectPdfWithPassword(sourceFile: File, password: String, destFile: File) {
        PDDocument.load(sourceFile).use { doc ->
            val ap = com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission()
            val spp = com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy(password, password, ap)
            spp.encryptionKeyLength = 128
            doc.protect(spp)
            doc.save(destFile)
        }
    }

    suspend fun scanQrOrBarcodeOffline(imageBytes: ByteArray): String = suspendCancellableCoroutine { cont ->
        val bmp = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
        if (bmp == null) { cont.resume("Could not decode image."); return@suspendCancellableCoroutine }
        val image = InputImage.fromBitmap(bmp, 0)
        BarcodeScanning.getClient().process(image)
            .addOnSuccessListener { barcodes ->
                bmp.recycle()
                val text = barcodes.mapNotNull { it.rawValue }.joinToString("\n").ifBlank { "No QR code or barcode found in image." }
                cont.resume(text)
            }
            .addOnFailureListener {
                bmp.recycle()
                cont.resume("QR/Barcode scan failed.")
            }
    }


    suspend fun extractTextWithAiFallback(file: File, pageIndex: Int): String {
        val raw = runCatching {
            PDDocument.load(file).use { doc ->
                if (pageIndex !in 0 until doc.numberOfPages) return@use ""
                val stripper = PDFTextStripper()
                stripper.startPage = pageIndex + 1
                stripper.endPage = pageIndex + 1
                stripper.getText(doc).trim()
            }
        }.getOrDefault("")
        if (raw.isNotBlank()) return raw

        // Automatic AI OCR fallback for scanned or image-only PDFs
        return runCatching {
            val bmp = renderPageBitmap(file, pageIndex, scale = 2.0f)
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, baos)
            bmp.recycle()
            recognizeTextOffline(baos.toByteArray())
        }.getOrDefault("")
    }


    fun extractTableOfContents(file: File): List<BookmarkItem> {
        return runCatching {
            PDDocument.load(file).use { doc ->
                val outline = doc.documentCatalog.documentOutline ?: return@use emptyList()
                val result = mutableListOf<BookmarkItem>()
                var item = outline.firstChild
                while (item != null && result.size < 60) {
                    val page = item.findDestinationPage(doc)
                    val idx = if (page != null) doc.pages.indexOf(page).coerceAtLeast(0) else 0
                    result.add(BookmarkItem(title = item.title ?: "Section ${result.size + 1}", pageIndex = idx))
                    item = item.nextSibling
                }
                result
            }
        }.getOrDefault(emptyList())
    }

    fun convertTextOrEpubToPdf(inputBytes: ByteArray, isEpub: Boolean, destFile: File) {
        val rawText = if (isEpub) {
            val sb = StringBuilder()
            java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(inputBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && (entry.name.endsWith(".html", true) || entry.name.endsWith(".xhtml", true) || entry.name.endsWith(".htm", true))) {
                        val html = zis.readBytes().toString(Charsets.UTF_8)
                        val plain = html.replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
                            .replace(Regex("<[^>]+>"), " ")
                            .replace("&nbsp;", " ")
                            .replace("&amp;", "&")
                            .replace(Regex("[ \\t]+"), " ")
                            .trim()
                        if (plain.isNotBlank()) sb.append(plain).append("\n\n")
                    }
                    entry = zis.nextEntry
                }
            }
            sb.toString().ifBlank { "Empty EPUB document." }
        } else {
            inputBytes.toString(Charsets.UTF_8)
        }

        val doc = android.graphics.pdf.PdfDocument()
        try {
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(28, 32, 38); textSize = 11.5f
            }
            val words = rawText.replace('\r', ' ').split(Regex("\\s+")).filter { it.isNotEmpty() }
            val lines = mutableListOf<String>()
            var curLine = StringBuilder()
            for (w in words) {
                if (curLine.length + w.length + 1 > 78) {
                    lines.add(curLine.toString())
                    curLine = StringBuilder(w)
                } else {
                    if (curLine.isNotEmpty()) curLine.append(' ')
                    curLine.append(w)
                }
            }
            if (curLine.isNotEmpty()) lines.add(curLine.toString())

            val linesPerPage = 38
            val chunks = lines.chunked(linesPerPage).ifEmpty { listOf(listOf("Empty Document")) }
            chunks.forEachIndexed { idx, pageLines ->
                val pInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, idx + 1).create()
                val page = doc.startPage(pInfo)
                page.canvas.drawColor(Color.WHITE)
                var y = 56f
                pageLines.forEach { ln ->
                    page.canvas.drawText(ln, 44f, y, paint)
                    y += 18f
                }
                doc.finishPage(page)
            }
            FileOutputStream(destFile).use { fos -> doc.writeTo(fos) }
        } finally {
            doc.close()
        }
    }

    suspend fun getDownloadedLanguageCodes(): Set<String> = suspendCancellableCoroutine { cont ->
        val manager = RemoteModelManager.getInstance()
        manager.getDownloadedModels(TranslateRemoteModel::class.java)
            .addOnSuccessListener { models ->
                if (cont.isActive) cont.resume(models.map { it.language }.toSet())
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(emptySet())
            }
    }

    suspend fun downloadLanguagePack(bcp47: String): Result<Unit> = suspendCancellableCoroutine { cont ->
        val tag = TranslateLanguage.fromLanguageTag(bcp47)
        if (tag == null) {
            cont.resume(Result.failure(IllegalArgumentException("Unsupported language: $bcp47")))
            return@suspendCancellableCoroutine
        }
        val model = TranslateRemoteModel.Builder(tag).build()
        val conditions = DownloadConditions.Builder().build()
        RemoteModelManager.getInstance().download(model, conditions)
            .addOnSuccessListener { if (cont.isActive) cont.resume(Result.success(Unit)) }
            .addOnFailureListener { e -> if (cont.isActive) cont.resume(Result.failure(e)) }
    }

    suspend fun deleteLanguagePack(bcp47: String): Result<Unit> = suspendCancellableCoroutine { cont ->
        val tag = TranslateLanguage.fromLanguageTag(bcp47)
        if (tag == null) {
            cont.resume(Result.failure(IllegalArgumentException("Unsupported language: $bcp47")))
            return@suspendCancellableCoroutine
        }
        val model = TranslateRemoteModel.Builder(tag).build()
        RemoteModelManager.getInstance().deleteDownloadedModel(model)
            .addOnSuccessListener { if (cont.isActive) cont.resume(Result.success(Unit)) }
            .addOnFailureListener { e -> if (cont.isActive) cont.resume(Result.failure(e)) }
    }

    suspend fun translateTextOnDevice(
        rawText: String,
        sourceBcp47: String,
        targetBcp47: String
    ): Result<String> {
        val clean = rawText.trim()
        if (clean.isEmpty()) return Result.success("")
        if (sourceBcp47 == targetBcp47) return Result.success(clean)

        val srcTag = TranslateLanguage.fromLanguageTag(sourceBcp47)
            ?: return Result.failure(IllegalArgumentException("Unsupported source language: $sourceBcp47"))
        val dstTag = TranslateLanguage.fromLanguageTag(targetBcp47)
            ?: return Result.failure(IllegalArgumentException("Unsupported target language: $targetBcp47"))

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(srcTag)
            .setTargetLanguage(dstTag)
            .build()
        val translator = Translation.getClient(options)
        return try {
            val downloadOk = suspendCancellableCoroutine<Result<Unit>> { cont ->
                val conditions = DownloadConditions.Builder().build()
                translator.downloadModelIfNeeded(conditions)
                    .addOnSuccessListener { if (cont.isActive) cont.resume(Result.success(Unit)) }
                    .addOnFailureListener { e -> if (cont.isActive) cont.resume(Result.failure(e)) }
            }
            if (downloadOk.isFailure) {
                return Result.failure(
                    downloadOk.exceptionOrNull()
                        ?: IllegalStateException("Could not download language pack. Check internet connection for first-time download.")
                )
            }

            val paragraphs = clean.split(Regex("\n{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
            val chunks = mutableListOf<String>()
            for (para in paragraphs) {
                if (para.length <= 900) {
                    chunks.add(para)
                } else {
                    var start = 0
                    while (start < para.length) {
                        val end = (start + 900).coerceAtMost(para.length)
                        chunks.add(para.substring(start, end))
                        start = end
                    }
                }
            }

            val translatedParts = mutableListOf<String>()
            for (chunk in chunks) {
                val res = suspendCancellableCoroutine<Result<String>> { cont ->
                    translator.translate(chunk)
                        .addOnSuccessListener { out -> if (cont.isActive) cont.resume(Result.success(out)) }
                        .addOnFailureListener { e -> if (cont.isActive) cont.resume(Result.failure(e)) }
                }
                if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Translation failed"))
                translatedParts.add(res.getOrDefault(""))
            }
            Result.success(translatedParts.joinToString("\n\n"))
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            runCatching { translator.close() }
        }
    }

    fun isPdfEncrypted(file: File): Boolean {
        return try {
            PDDocument.load(file).use { doc -> doc.isEncrypted }
        } catch (t: Throwable) {
            val name = t.javaClass.simpleName.lowercase()
            val msg = (t.message ?: "").lowercase()
            name.contains("password") || msg.contains("password") || msg.contains("encrypt")
        }
    }

    fun unlockEncryptedPdf(sourceFile: File, password: String, destFile: File): Boolean {
        return try {
            PDDocument.load(sourceFile, password).use { doc ->
                doc.setAllSecurityToBeRemoved(true)
                doc.save(destFile)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun flattenPdf(
        sourceFile: File,
        annotations: List<PdfAnnotation>,
        pageRotations: Map<Int, Int>,
        watermark: WatermarkConfig?,
        headerFooter: HeaderFooterConfig?,
        metadata: PdfMetadata,
        destFile: File
    ) {
        val bakedTmp = File(destFile.parentFile ?: sourceFile.parentFile, "flatten_baked_tmp.pdf")
        try {
            saveEditedPdf(sourceFile, bakedTmp, annotations, pageRotations, watermark, headerFooter, metadata)
            val count = getPageCount(bakedTmp)
            PDDocument().use { outDoc ->
                for (i in 0 until count) {
                    val bmp = renderPageBitmap(bakedTmp, i, scale = 2.0f, extraRotation = 0)
                    val baos = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, baos)
                    val pageRect = PDRectangle(bmp.width * 72f / 144f, bmp.height * 72f / 144f)
                    val page = PDPage(pageRect)
                    outDoc.addPage(page)
                    val img = PDImageXObject.createFromByteArray(outDoc, baos.toByteArray(), "flat_$i")
                    PDPageContentStream(outDoc, page).use { cs ->
                        cs.drawImage(img, 0f, 0f, pageRect.width, pageRect.height)
                    }
                    bmp.recycle()
                }
                outDoc.save(destFile)
            }
        } finally {
            runCatching { bakedTmp.delete() }
        }
    }

    fun cropImageBytes(imageBytes: ByteArray, left: Float, top: Float, right: Float, bottom: Float): ByteArray {
        val src = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size) ?: return imageBytes
        return try {
            val l = (left.coerceIn(0f, 0.9f) * src.width).toInt()
            val t = (top.coerceIn(0f, 0.9f) * src.height).toInt()
            val r = (right.coerceIn(left + 0.08f, 1f) * src.width).toInt().coerceAtMost(src.width)
            val b = (bottom.coerceIn(top + 0.08f, 1f) * src.height).toInt().coerceAtMost(src.height)
            val w = (r - l).coerceAtLeast(16)
            val h = (b - t).coerceAtLeast(16)
            val cropped = Bitmap.createBitmap(src, l, t, w, h)
            val baos = ByteArrayOutputStream()
            cropped.compress(Bitmap.CompressFormat.JPEG, 92, baos)
            cropped.recycle()
            baos.toByteArray()
        } catch (_: Throwable) {
            imageBytes
        } finally {
            src.recycle()
        }
    }

    fun extractFormFields(file: File): List<PdfFormField> {
        return runCatching {
            PDDocument.load(file).use { doc ->
                val acroForm = doc.documentCatalog.acroForm ?: return@use emptyList()
                acroForm.fieldTree.mapNotNull { field ->
                    val name = field.fullyQualifiedName ?: return@mapNotNull null
                    val label = field.alternateFieldName?.takeIf { it.isNotBlank() } ?: name
                    val isCb = field is com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
                    if (isCb) {
                        val cb = field as com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
                        PdfFormField(name = name, label = label, value = if (cb.isChecked) "Yes" else "Off", isCheckbox = true, isChecked = cb.isChecked)
                    } else if (field is com.tom_roush.pdfbox.pdmodel.interactive.form.PDTerminalField) {
                        PdfFormField(name = name, label = label, value = field.valueAsString ?: "", isCheckbox = false)
                    } else null
                }
            }
        }.getOrDefault(emptyList())
    }

    fun fillFormFields(sourceFile: File, fields: List<PdfFormField>, destFile: File) {
        PDDocument.load(sourceFile).use { doc ->
            val acroForm = doc.documentCatalog.acroForm
            if (acroForm != null) {
                fields.forEach { f ->
                    runCatching {
                        val pdField = acroForm.getField(f.name)
                        if (pdField is com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox) {
                            if (f.isChecked) pdField.check() else pdField.unCheck()
                        } else if (pdField != null) {
                            pdField.setValue(f.value)
                        }
                    }
                }
            }
            doc.save(destFile)
        }
    }

    fun exportVaultZip(vaultDir: File, outStream: java.io.OutputStream) {
        java.util.zip.ZipOutputStream(outStream).use { zos ->
            vaultDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                zos.putNextEntry(java.util.zip.ZipEntry(file.name))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }

}
