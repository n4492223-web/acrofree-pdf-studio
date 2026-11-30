package com.acrofree.pdfstudio.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.acrofree.pdfstudio.model.*
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix as PdfMatrix
import java.io.File
import java.io.FileOutputStream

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
            val fillPaint = android.graphics.Paint()
            val p1 = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, 1).create())
            val c1 = p1.canvas
            fillPaint.color = Color.rgb(30, 34, 42); c1.drawRect(0f, 0f, 612f, 102f, fillPaint)
            fillPaint.color = Color.rgb(225, 37, 27); c1.drawRect(0f, 102f, 612f, 108f, fillPaint)
            c1.drawText("ACROFREE PDF STUDIO", 48f, 52f, titlePaint)
            c1.drawText("Free Android PDF Reader, Viewer & Editor - All Pro Tools Unlocked", 48f, 78f, subPaint)
            c1.drawText("All Features Free Forever (No Subscription)", 48f, 152f, headingPaint)
            c1.drawText("Tap the folder icon at top-right to open any PDF on your phone.", 48f, 200f, bodyPaint)
            c1.drawText("Use the toolbar below to Highlight, Draw, Add Text, Redact, Sign & Stamp.", 48f, 230f, bodyPaint)
            c1.drawText("Tap All Tools for Organize, Merge, Split, Watermark, Page Numbers & Export.", 48f, 260f, bodyPaint)
            doc.finishPage(p1)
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
            PdfRenderer(pfd).use { renderer ->
                return renderer.pageCount
            }
        }
    }

    fun renderPageBitmap(file: File, pageIndex: Int, scale: Float, extraRotation: Int = 0): Bitmap {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                renderer.openPage(pageIndex).use { page ->
                      val maxDim = if (scale > 1.0f) 1440 else 320
                    val rawW = (page.width * scale).toInt().coerceAtLeast(64)
                    val rawH = (page.height * scale).toInt().coerceAtLeast(64)
                    val ratio = minOf(1f, maxDim.toFloat() / maxOf(rawW, rawH))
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
                if (extraRot != 0) {
                    page.rotation = (page.rotation + extraRot) % 360
                }
                val box = page.mediaBox
                val width = box.width
                val height = box.height

                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    // 1. Watermark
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

                    // 2. Header / Footer / Page Numbers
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

                    // 3. Page Annotations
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
                            AnnotationTool.DRAW -> {
                                if (a.points.size > 1) {
                                    cs.setStrokingColor(r, g, b)
                                    cs.setLineWidth(a.strokeWidth.coerceAtLeast(1.5f) * 0.7f)
                                    cs.moveTo(a.points.first().x * width, height - a.points.first().y * height)
                                    a.points.drop(1).forEach { pt ->
                                        cs.lineTo(pt.x * width, height - pt.y * height)
                                    }
                                    cs.stroke()
                                }
                            }
                            AnnotationTool.RECT, AnnotationTool.CIRCLE -> {
                                cs.setStrokingColor(r, g, b)
                                cs.setLineWidth(a.strokeWidth.coerceAtLeast(1.5f) * 0.7f)
                                cs.addRect(a.x * width, height - (a.y + a.height) * height, a.width * width, a.height * height)
                                cs.stroke()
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
                for (i in 0 until src.numberOfPages) {
                    merged.importPage(src.getPage(i))
                }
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
                    if (idx in 0 until src.numberOfPages) {
                        out.importPage(src.getPage(idx))
                    }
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
                        if (item.extraRotation != 0) {
                            imported.rotation = (imported.rotation + item.extraRotation) % 360
                        }
                    }
                }
                out.save(destFile)
            }
        }
    }

    fun exportPageAsPng(sourceFile: File, pageIndex: Int, extraRotation: Int, destPng: File) {
        val bmp = renderPageBitmap(sourceFile, pageIndex, scale = 2.5f, extraRotation = extraRotation)
        FileOutputStream(destPng).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bmp.recycle()
    }
}
