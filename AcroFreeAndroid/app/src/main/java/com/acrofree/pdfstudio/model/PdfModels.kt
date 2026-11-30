package com.acrofree.pdfstudio.model

import android.graphics.Bitmap
import java.util.UUID

enum class ReadingTheme { NORMAL, DARK, SEPIA }

enum class ViewMode { CONTINUOUS, SINGLE_PAGE }

enum class AnnotationTool(val label: String) {
    SELECT("Select"),
    HIGHLIGHT("Highlight"),
    UNDERLINE("Underline"),
    STRIKE("Strike"),
    DRAW("Draw"),
    TEXT("Add Text"),
    STICKY_NOTE("Comment"),
    RECT("Rectangle"),
    CIRCLE("Circle"),
    REDACT("Redact"),
    CHECKMARK("Check"),
    SIGNATURE("Sign"),
    STAMP("Stamp")
}

data class NormPoint(val x: Float, val y: Float)

data class PdfAnnotation(
    val id: String = UUID.randomUUID().toString(),
    val pageIndex: Int,
    val tool: AnnotationTool,
    val x: Float = 0f,
    val y: Float = 0f,
    val width: Float = 0f,
    val height: Float = 0f,
    val x2: Float = 0f,
    val y2: Float = 0f,
    val colorArgb: Int = 0xFFFACC15.toInt(),
    val strokeWidth: Float = 4f,
    val text: String = "",
    val fontSize: Float = 16f,
    val points: List<NormPoint> = emptyList(),
    val signaturePngBytes: ByteArray? = null
)

data class BookmarkItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val pageIndex: Int
)

data class WatermarkConfig(
    val text: String = "CONFIDENTIAL",
    val opacity: Float = 0.25f,
    val fontSize: Float = 54f,
    val colorArgb: Int = 0xFFDC2626.toInt()
)

data class HeaderFooterConfig(
    val header: String = "",
    val footer: String = "",
    val includePageNumbers: Boolean = true
)

data class PdfMetadata(
    val title: String = "",
    val author: String = "",
    val subject: String = ""
)

data class SearchMatch(
    val pageIndex: Int,
    val snippet: String
)

data class OrganizePageItem(
    val sourcePageIndex: Int, // -1 means blank page
    val extraRotation: Int = 0
)

data class PdfUiState(
    val fileName: String = "AcroFree_Welcome_Guide.pdf",
    val fileSizeBytes: Long = 0L,
    val pageCount: Int = 0,
    val currentPage: Int = 0,
    val zoom: Float = 1f,
    val viewMode: ViewMode = ViewMode.CONTINUOUS,
    val readingTheme: ReadingTheme = ReadingTheme.NORMAL,
    val isDarkUi: Boolean = true,
    val activeTool: AnnotationTool = AnnotationTool.SELECT,
    val activeColorArgb: Int = 0xFFFACC15.toInt(),
    val strokeWidth: Float = 4f,
    val annotations: List<PdfAnnotation> = emptyList(),
    val selectedAnnotationId: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val pageRotations: Map<Int, Int> = emptyMap(),
    val bookmarks: List<BookmarkItem> = emptyList(),
    val watermark: WatermarkConfig? = null,
    val headerFooter: HeaderFooterConfig? = null,
    val metadata: PdfMetadata = PdfMetadata(),
    val searchQuery: String = "",
    val searchMatches: List<SearchMatch> = emptyList(),
    val currentSearchIndex: Int = -1,
    val isSpeaking: Boolean = false,
    val isLoading: Boolean = true,
    val statusMessage: String? = null,
    val pendingStampText: String? = null,
    val pendingStampColor: Int = 0xFF16A34A.toInt(),
    val pendingSignatureBytes: ByteArray? = null,
    val renderedPages: Map<Int, Bitmap> = emptyMap(),
    val thumbnails: Map<Int, Bitmap> = emptyMap()
)
