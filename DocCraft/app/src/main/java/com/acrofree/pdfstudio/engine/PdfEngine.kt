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
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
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
            val page = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, 1).create())
            val c = page.canvas

            // Warm ceremonial parchment background
            val bgPaint = android.graphics.Paint().apply { color = Color.rgb(251, 247, 236) }
            c.drawRect(0f, 0f, 612f, 792f, bgPaint)

            // Outer ornate frame (Deep Navy + Gold + Tricolor top/bottom accents)
            val navyBorder = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = Color.rgb(15, 29, 64)
                strokeWidth = 3.5f
            }
            val goldBorder = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = Color.rgb(196, 148, 42)
                strokeWidth = 1.6f
            }
            c.drawRect(28f, 28f, 584f, 764f, navyBorder)
            c.drawRect(36f, 36f, 576f, 756f, goldBorder)

            // Subtle tricolor accent ribbon at top & bottom inside border
            val saffronPaint = android.graphics.Paint().apply { color = Color.rgb(255, 153, 51) }
            val whitePaint = android.graphics.Paint().apply { color = Color.WHITE }
            val greenPaint = android.graphics.Paint().apply { color = Color.rgb(19, 136, 8) }
            c.drawRect(56f, 54f, 224f, 59f, saffronPaint)
            c.drawRect(224f, 54f, 388f, 59f, whitePaint)
            c.drawRect(388f, 54f, 556f, 59f, greenPaint)

            val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            val serifReg = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            val serifItalic = Typeface.create(Typeface.SERIF, Typeface.ITALIC)

            val superTitlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 29, 64)
                textSize = 16f
                typeface = serifBold
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val preambleTitlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(156, 108, 22)
                textSize = 26f
                typeface = serifBold
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val bodyBoldPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(18, 24, 38)
                textSize = 14f
                typeface = serifBold
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val bodyPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(34, 40, 52)
                textSize = 13.5f
                typeface = serifReg
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val pillarPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 29, 64)
                textSize = 14.5f
                typeface = serifBold
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val footerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(110, 116, 128)
                textSize = 9.5f
                typeface = serifItalic
                textAlign = android.graphics.Paint.Align.CENTER
            }

            val cx = 306f
            c.drawText("THE CONSTITUTION OF INDIA", cx, 96f, superTitlePaint)
            c.drawText("PREAMBLE", cx, 134f, preambleTitlePaint)
            c.drawLine(176f, 148f, 436f, 148f, goldBorder)

            var y = 192f
            c.drawText("WE, THE PEOPLE OF INDIA,", cx, y, bodyBoldPaint); y += 26f
            c.drawText("having solemnly resolved to constitute India into a", cx, y, bodyPaint); y += 28f
            c.drawText("SOVEREIGN SOCIALIST SECULAR", cx, y, pillarPaint); y += 24f
            c.drawText("DEMOCRATIC REPUBLIC", cx, y, pillarPaint); y += 26f
            c.drawText("and to secure to all its citizens:", cx, y, bodyPaint); y += 38f

            c.drawText("JUSTICE,", cx, y, pillarPaint); y += 22f
            c.drawText("social, economic and political;", cx, y, bodyPaint); y += 34f

            c.drawText("LIBERTY", cx, y, pillarPaint); y += 22f
            c.drawText("of thought, expression, belief, faith and worship;", cx, y, bodyPaint); y += 34f

            c.drawText("EQUALITY", cx, y, pillarPaint); y += 22f
            c.drawText("of status and of opportunity;", cx, y, bodyPaint); y += 22f
            c.drawText("and to promote among them all", cx, y, bodyPaint); y += 34f

            c.drawText("FRATERNITY", cx, y, pillarPaint); y += 22f
            c.drawText("assuring the dignity of the individual and the", cx, y, bodyPaint); y += 22f
            c.drawText("unity and integrity of the Nation;", cx, y, bodyPaint); y += 42f

            c.drawText("IN OUR CONSTITUENT ASSEMBLY", cx, y, bodyBoldPaint); y += 24f
            c.drawText("this twenty-sixth day of November, 1949, do", cx, y, bodyPaint); y += 24f
            c.drawText("HEREBY ADOPT, ENACT AND GIVE TO OURSELVES", cx, y, bodyBoldPaint); y += 24f
            c.drawText("THIS CONSTITUTION.", cx, y, bodyBoldPaint)

            c.drawLine(156f, 708f, 456f, 708f, goldBorder)
            c.drawText("Page 1 of 4  ·  DocCraft  ·  The Constitution of India (Preamble)", cx, 734f, footerPaint)
            doc.finishPage(page)

            // PAGE 2: Fundamental Rights (Part III, Articles 12-35)
            val page2 = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, 2).create())
            val c2 = page2.canvas
            c2.drawRect(0f, 0f, 612f, 792f, bgPaint)
            c2.drawRect(28f, 28f, 584f, 764f, navyBorder)
            c2.drawRect(36f, 36f, 576f, 756f, goldBorder)
            c2.drawRect(56f, 54f, 224f, 59f, saffronPaint)
            c2.drawRect(224f, 54f, 388f, 59f, whitePaint)
            c2.drawRect(388f, 54f, 556f, 59f, greenPaint)

            c2.drawText("THE CONSTITUTION OF INDIA  ·  PART III", cx, 92f, superTitlePaint)
            c2.drawText("FUNDAMENTAL RIGHTS", cx, 126f, preambleTitlePaint)
            c2.drawLine(146f, 140f, 466f, 140f, goldBorder)

            val leftTitlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 29, 64)
                textSize = 12.5f
                typeface = serifBold
                textAlign = android.graphics.Paint.Align.LEFT
            }
            val leftBodyPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(42, 48, 60)
                textSize = 10.5f
                typeface = serifReg
                textAlign = android.graphics.Paint.Align.LEFT
            }

            val rights = listOf(
                Triple("1. Right to Equality (Articles 14 - 18)",
                    "Equality before law and equal protection of laws; no discrimination on religion,",
                    "race, caste, sex, or place of birth; equal opportunity & abolition of untouchability."),
                Triple("2. Right to Freedom (Articles 19 - 22)",
                    "Freedom of speech & expression, peaceful assembly, movement, residence, and",
                    "profession; protection of life & personal liberty (Art. 21) and Education (Art. 21A)."),
                Triple("3. Right against Exploitation (Articles 23 - 24)",
                    "Prohibition of human trafficking and forced labour (begar); bans employment",
                    "of children below 14 years in factories, mines, or any hazardous occupations."),
                Triple("4. Right to Freedom of Religion (Articles 25 - 28)",
                    "Freedom of conscience and the right to freely profess, practice, and propagate",
                    "any religion, along with the freedom to manage religious affairs and institutions."),
                Triple("5. Cultural and Educational Rights (Articles 29 - 30)",
                    "Protection of distinct language, script, and culture of all sections of citizens,",
                    "and the right of minorities to establish and administer educational institutions."),
                Triple("6. Right to Constitutional Remedies (Article 32)",
                    "Right to move the Supreme Court directly to enforce Fundamental Rights via",
                    "writs (Habeas Corpus, Mandamus, Prohibition, Quo Warranto, and Certiorari).")
            )

            var y2 = 176f
            rights.forEach { (heading, line1, line2) ->
                c2.drawText(heading, 56f, y2, leftTitlePaint)
                c2.drawText(line1, 68f, y2 + 18f, leftBodyPaint)
                c2.drawText(line2, 68f, y2 + 34f, leftBodyPaint)
                c2.drawLine(56f, y2 + 48f, 556f, y2 + 48f, goldBorder)
                y2 += 84f
            }

            c2.drawText("Page 2 of 4  ·  DocCraft  ·  Fundamental Rights (Part III)", cx, 734f, footerPaint)
            doc.finishPage(page2)

            // PAGE 3: Fundamental Duties (Part IVA, Article 51A)
            val page3 = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, 3).create())
            val c3 = page3.canvas
            c3.drawRect(0f, 0f, 612f, 792f, bgPaint)
            c3.drawRect(28f, 28f, 584f, 764f, navyBorder)
            c3.drawRect(36f, 36f, 576f, 756f, goldBorder)
            c3.drawRect(56f, 54f, 224f, 59f, saffronPaint)
            c3.drawRect(224f, 54f, 388f, 59f, whitePaint)
            c3.drawRect(388f, 54f, 556f, 59f, greenPaint)

            c3.drawText("THE CONSTITUTION OF INDIA  ·  ARTICLE 51A", cx, 92f, superTitlePaint)
            c3.drawText("FUNDAMENTAL DUTIES", cx, 126f, preambleTitlePaint)
            c3.drawLine(146f, 140f, 466f, 140f, goldBorder)

            val duties = listOf(
                "1. Abide by the Constitution and respect its ideals, institutions, the National Flag & National Anthem.",
                "2. Cherish and follow the noble ideals that inspired our national struggle for freedom.",
                "3. Uphold and protect the sovereignty, unity, and integrity of India.",
                "4. Defend the country and render national service when called upon to do so.",
                "5. Promote harmony and common brotherhood; renounce practices derogatory to the dignity of women.",
                "6. Value and preserve the rich heritage of our composite culture.",
                "7. Protect and improve the natural environment (forests, lakes, rivers, wildlife) with compassion.",
                "8. Develop scientific temper, humanism, and the spirit of inquiry and reform.",
                "9. Safeguard public property and abjure violence.",
                "10. Strive towards excellence in all spheres of individual and collective activity.",
                "11. Provide opportunities for education to children between the age of 6 and 14 years."
            )
            var y3 = 178f
            duties.forEach { duty ->
                if (duty.length > 76) {
                    val splitAt = duty.lastIndexOf(' ', 76).takeIf { it > 20 } ?: 76
                    c3.drawText(duty.substring(0, splitAt), 56f, y3, leftBodyPaint)
                    c3.drawText("    " + duty.substring(splitAt).trim(), 56f, y3 + 15f, leftBodyPaint)
                    y3 += 46f
                } else {
                    c3.drawText(duty, 56f, y3, leftBodyPaint)
                    y3 += 36f
                }
            }
            c3.drawText("Page 3 of 4  ·  DocCraft  ·  Fundamental Duties (Article 51A)", cx, 734f, footerPaint)
            doc.finishPage(page3)

            // PAGE 4: Warm Thank-You Note for Using DocCraft
            val page4 = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(612, 792, 4).create())
            val c4 = page4.canvas
            c4.drawRect(0f, 0f, 612f, 792f, bgPaint)
            c4.drawRect(28f, 28f, 584f, 764f, navyBorder)
            c4.drawRect(36f, 36f, 576f, 756f, goldBorder)
            c4.drawRect(56f, 54f, 224f, 59f, saffronPaint)
            c4.drawRect(224f, 54f, 388f, 59f, whitePaint)
            c4.drawRect(388f, 54f, 556f, 59f, greenPaint)

            c4.drawText("A NOTE OF GRATITUDE", cx, 118f, superTitlePaint)
            c4.drawText("THANK YOU", cx, 166f, preambleTitlePaint)
            c4.drawText("for choosing DocCraft", cx, 198f, bodyBoldPaint)
            c4.drawLine(176f, 218f, 436f, 218f, goldBorder)

            val noteLines = listOf(
                "Thank you for welcoming DocCraft onto your device.",
                "",
                "DocCraft was crafted with a simple promise: your documents",
                "belong to you—100% private, offline-first, ad-free, and",
                "built to keep every essential tool cleanly at your fingertips.",
                "",
                "Whether you are reading, translating across 9 languages,",
                "studying with flashcards, scanning crisp searchable pages,",
                "unlocking statements, or signing important paperwork,",
                "we hope DocCraft saves you time and brings calm clarity",
                "to every single document you open.",
                "",
                "Keep reading. Keep learning. Keep creating."
            )
            var y4 = 266f
            noteLines.forEach { ln ->
                if (ln.isBlank()) {
                    y4 += 16f
                } else {
                    val p = if (ln.startsWith("Keep reading")) pillarPaint else bodyPaint
                    c4.drawText(ln, cx, y4, p)
                    y4 += 26f
                }
            }

            c4.drawLine(176f, 648f, 436f, 648f, goldBorder)
            c4.drawText("With warmest regards,", cx, 678f, footerPaint)
            c4.drawText("Team DocCraft", cx, 700f, bodyBoldPaint)
            c4.drawText("Page 4 of 4  ·  DocCraft", cx, 734f, footerPaint)
            doc.finishPage(page4)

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
                    val imgBytes = if (draft.useEnhanced && applyAi) draft.enhancedBytes else draft.originalBytes
                    val bmp = BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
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


    fun geminiRedraftText(apiKey: String, rawText: String, tone: String): String {
        if (apiKey.isBlank() || tone == "raw") return aiRedraftText(rawText, tone)
        return runCatching {
            val instruction = when (tone) {
                "summary" -> "Summarize this excerpt concisely in 2 clear sentences:"
                "email" -> "Redraft this excerpt as a polite, concise professional email:"
                "bullets" -> "Convert this excerpt into clean, scannable bullet points:"
                else -> "Polish and clarify this text without changing its meaning:"
            }
            val url = java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey.trim()}")
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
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
                val url = java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey.trim()}")
                val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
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

    /**
     * Unlocks a password-protected PDF (e.g., e-Aadhaar, bank statement, payslip, ITR)
     * and saves a permanent password-free copy completely offline.
     */
    fun unlockPdfWithPassword(sourceFile: File, password: String, destFile: File) {
        PDDocument.load(sourceFile, password).use { doc ->
            doc.isAllSecurityToBeRemoved = true
            doc.save(destFile)
        }
    }

    /**
     * Compresses a PDF to fit under an exact target size in KB (e.g., 100 KB, 200 KB, 500 KB, 1 MB)
     * for government, exam, visa, and job upload portals.
     */
    fun compressPdfToTargetKb(sourceFile: File, targetKb: Int, destFile: File): Long {
        val targetBytes = (targetKb.coerceAtLeast(30)).toLong() * 1024L
        val presets = listOf(
            1.6f to 80,
            1.4f to 68,
            1.2f to 56,
            1.0f to 46,
            0.85f to 38,
            0.72f to 30,
            0.60f to 24,
            0.50f to 18
        )
        var bestFileSize = Long.MAX_VALUE
        for ((scale, quality) in presets) {
            val doc = android.graphics.pdf.PdfDocument()
            try {
                ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            val bmp = renderer.openPage(i).use { page ->
                                val w = (page.width * scale).toInt().coerceAtLeast(80)
                                val h = (page.height * scale).toInt().coerceAtLeast(80)
                                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                                    Canvas(it).drawColor(Color.WHITE)
                                    page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                }
                            }
                            val baos = ByteArrayOutputStream()
                            bmp.compress(Bitmap.CompressFormat.JPEG, quality, baos)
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
            bestFileSize = destFile.length()
            if (bestFileSize <= targetBytes) break
        }
        return bestFileSize
    }

    /**
     * Strips all hidden PDF metadata (Author, Creator, Producer, Title, Subject, Keywords, Dates)
     * for clean privacy-first sharing.
     */
    fun scrubPdfMetadata(sourceFile: File, destFile: File) {
        PDDocument.load(sourceFile).use { doc ->
            val info = doc.documentInformation
            info.title = ""
            info.author = ""
            info.subject = ""
            info.keywords = ""
            info.creator = ""
            info.producer = ""
            info.creationDate = null
            info.modificationDate = null
            doc.save(destFile)
        }
    }

    /**
     * Offline regex scanner for sensitive PII (Email, Phone, PAN, Aadhaar, SSN, Card, IBAN)
     * on extracted page words so users can redact them in one tap.
     */
    fun detectSensitivePii(pageIndex: Int, words: List<WordBox>): List<PiiMatch> {
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        val panRegex = Regex("\\b[A-Z]{5}[0-9]{4}[A-Z]\\b")
        val ssnRegex = Regex("\\b\\d{3}-\\d{2}-\\d{4}\\b")
        val aadhaarFormattedRegex = Regex("^\\d{4}[-\\s]?\\d{4}[-\\s]?\\d{4}$")
        val cardRegex = Regex("^\\d{13,19}$")
        val intlPhoneRegex = Regex("^(\\+\\d{1,3}[-.\\s]?|\\d{2}[-.\\s])\\d{10}$")
        val localPhoneRegex = Regex("^\\d{10}$")
        val ibanRegex = Regex("\\b[A-Z]{2}\\d{2}[A-Z0-9]{11,30}\\b")

        val results = mutableListOf<PiiMatch>()
        words.forEach { w ->
            val t = w.text.trim()
            val digitsOnly = t.replace(Regex("[^0-9]"), "")
            val cat = when {
                emailRegex.matches(t) -> "Email"
                panRegex.containsMatchIn(t) -> "PAN ID"
                ssnRegex.containsMatchIn(t) -> "SSN"
                ibanRegex.containsMatchIn(t) -> "IBAN"
                intlPhoneRegex.matches(t) || localPhoneRegex.matches(t) -> "Phone"
                aadhaarFormattedRegex.matches(t) && digitsOnly.length == 12 -> "Aadhaar / 12-Digit ID"
                cardRegex.matches(digitsOnly) -> "Card Number"
                else -> null
            }
            if (cat != null) {
                val masked = if (t.length <= 4) "****" else t.take(2) + "****" + t.takeLast(2)
                results.add(PiiMatch(cat, masked, pageIndex, w.x, w.y, w.width, w.height))
            }
        }
        return results
    }

    /**
     * Embeds an invisible searchable OCR text layer behind scanned pages using PDFBox
     * so camera/gallery scans become searchable and copyable PDFs.
     */
    fun embedSearchableOcrLayer(sourcePdf: File, ocrTextByPage: List<String>, destPdf: File) {
        PDDocument.load(sourcePdf).use { doc ->
            val count = minOf(doc.numberOfPages, ocrTextByPage.size)
            for (i in 0 until count) {
                val raw = ocrTextByPage[i].trim()
                if (raw.isEmpty()) continue
                val page = doc.getPage(i)
                val height = page.mediaBox.height
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    cs.beginText()
                    cs.setRenderingMode(RenderingMode.NEITHER)
                    cs.setFont(PDType1Font.HELVETICA, 10f)
                    val lines = raw.split('\n').take(55)
                    var y = height - 36f
                    for (line in lines) {
                        val safe = line.map { if (it.code in 32..126) it else ' ' }.joinToString("").take(95)
                        if (safe.isNotBlank() && y > 24f) {
                            cs.setTextMatrix(PdfMatrix.getTranslateInstance(28f, y))
                            cs.showText(safe)
                            y -= 13f
                        }
                    }
                    cs.endText()
                }
            }
            doc.save(destPdf)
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

            val paragraphs = clean.split(Regex("\\n{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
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
