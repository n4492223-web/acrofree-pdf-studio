package com.acrofree.pdfstudio.model

import android.graphics.Bitmap
import java.util.UUID

enum class ReadingTheme { NORMAL, DARK, SEPIA }

enum class AppTranslateLanguage(
    val bcp47: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean = false
) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी"),
    URDU("ur", "Urdu", "اردو", isRtl = true),
    BENGALI("bn", "Bengali", "বাংলা"),
    MARATHI("mr", "Marathi", "मराठी"),
    FRENCH("fr", "French", "Français"),
    TELUGU("te", "Telugu", "తెలుగు"),
    TAMIL("ta", "Tamil", "தமிழ்")
}
enum class ViewMode { CONTINUOUS, TWO_PAGE_SPREAD, SINGLE_PAGE }
enum class UiFontStyle { SANS, SERIF, MONO }
enum class WorkspaceWallpaper(val label: String, val topArgb: Int, val bottomArgb: Int) {
    NONE("Solid Clean", 0xFF323639.toInt(), 0xFF323639.toInt()),
    NAVY_AURORA("Navy Aurora", 0xFF0B132B.toInt(), 0xFF1C2541.toInt()),
    CRIMSON_DUSK("Crimson Dusk", 0xFF2B090C.toInt(), 0xFF1B1D22.toInt()),
    EMERALD_MIST("Emerald Mist", 0xFF062C22.toInt(), 0xFF111827.toInt()),
    WARM_PARCHMENT("Parchment", 0xFFE6DEC8.toInt(), 0xFFD5C8AA.toInt()),
    AMOLED_PURE("AMOLED Black", 0xFF000000.toInt(), 0xFF09090B.toInt())
}
enum class PhotoScanMode { ENHANCED_PHOTO, AI_EDITABLE_FONT }
enum class ScanDocType(val label: String) { DOCUMENT("Document"), ID_CARD("ID Card"), BOOK("Book") }
enum class ScanColorFilter(val label: String) { ORIGINAL("Original"), MAGIC_COLOR("Magic Color"), BLACK_WHITE("B&W"), GRAYSCALE("Grayscale") }
enum class CompressionLevel(val label: String, val scale: Float, val quality: Int) { LOW("Low (Best Quality)", 1.8f, 82), MEDIUM("Medium (Balanced)", 1.3f, 62), HIGH("High (Smallest Size)", 0.9f, 42) }
enum class AiDocFont { SANS, SERIF, MONO }
enum class AiCompileChoice { VISUAL_POLISH_ONLY, REVIEWED_CHANGES }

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

data class WordBox(
    val text: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

data class SuggestedOutline(
    val label: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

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

data class PdfTabSession(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val cacheFilePath: String,
    val sourcePath: String,
    val isVaultFile: Boolean,
    val currentPage: Int = 0,
    val zoom: Float = 1f,
    val isLiquidMode: Boolean = false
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

data class SearchMatch(val pageIndex: Int, val snippet: String)

data class OrganizePageItem(val sourcePageIndex: Int, val extraRotation: Int = 0)

data class HistoryEntry(
    val name: String,
    val sourcePath: String,
    val isVaultFile: Boolean,
    val lastPage: Int,
    val zoom: Float,
    val isLiquidMode: Boolean,
    val readingTheme: ReadingTheme,
    val timestamp: Long,
    val isStarred: Boolean = false
)

data class VaultFileItem(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val lastModified: Long
)

data class MeModeConfig(
    val accentColorArgb: Int = 0xFFE1251B.toInt(),
    val isDarkUi: Boolean = true,
    val isOnlineAiEnabled: Boolean = false,
    val geminiApiKey: String = "",
    val oneHandedBottomBar: Boolean = false,
    val showVirtualOutlines: Boolean = false,
    val savedBrightness: Float = -1f,
    val savedBlueLight: Float = 0f,
    val uiFontStyle: UiFontStyle = UiFontStyle.SANS,
    val wallpaper: WorkspaceWallpaper = WorkspaceWallpaper.AMOLED_PURE,
    val surfaceBgArgb: Int = 0xFF1B1D22.toInt(),
    val stylusOnlyDraw: Boolean = false,
    val volumeKeyPaging: Boolean = false,
    val isBasicMode: Boolean = false,
    val pinnedReaderTools: List<String> = listOf("Liquid", "Capture", "Search", "Speak", "Theme"),
    val pinnedEditTools: List<String> = listOf("Highlight", "Draw", "Add Text", "Redact", "Sign", "Stamp")
)

data class PhotoPageDraft(
    val id: String = UUID.randomUUID().toString(),
    val originalBytes: ByteArray,
    val enhancedBytes: ByteArray,
    val ocrText: String,
    val useEnhanced: Boolean = true,
    val scanMode: PhotoScanMode = PhotoScanMode.ENHANCED_PHOTO,
    val scanDocType: ScanDocType = ScanDocType.DOCUMENT,
    val colorFilter: ScanColorFilter = ScanColorFilter.MAGIC_COLOR,
    val aiFont: AiDocFont = AiDocFont.SANS,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val rotationDeg: Int = 0
)

data class PdfFormField(
    val name: String,
    val label: String,
    val value: String,
    val isCheckbox: Boolean = false,
    val isChecked: Boolean = false
)

data class AiReviewChange(
    val id: String = UUID.randomUUID().toString(),
    val pageNumber: Int,
    val title: String,
    val originalPreview: String,
    val aiPreview: String,
    val keepAiRecommended: Boolean = true
)

data class CaptureDraft(
    val pageIndex: Int,
    val croppedBitmap: Bitmap,
    val extractedText: String,
    val redraftedText: String
)

data class PdfUiState(
    val fileName: String = "DocCraft_Welcome_Guide.pdf",
    val currentSourcePath: String = "",
    val isCurrentVaultFile: Boolean = false,
    val fileSizeBytes: Long = 0L,
    val pageCount: Int = 0,
    val currentPage: Int = 0,
    val zoom: Float = 1f,
    val viewMode: ViewMode = ViewMode.CONTINUOUS,
    val readingTheme: ReadingTheme = ReadingTheme.NORMAL,
    val isEditMode: Boolean = false,
    val isLiquidMode: Boolean = false,
    val liquidFontSize: Int = 16,
    val isEditLockEnabled: Boolean = false,
    val hasEditPinConfigured: Boolean = false,
    val isInMeMode: Boolean = false,
    val isOnlineAiEnabled: Boolean = false,
    val geminiApiKey: String = "",
    val isMeUnlocked: Boolean = false,
    val hasVaultPinConfigured: Boolean = false,
    val meConfig: MeModeConfig = MeModeConfig(),
    val normalHistory: List<HistoryEntry> = emptyList(),
    val meHistory: List<HistoryEntry> = emptyList(),
    val vaultFiles: List<VaultFileItem> = emptyList(),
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
    val thumbnails: Map<Int, Bitmap> = emptyMap(),
    val wordBoxesByPage: Map<Int, List<WordBox>> = emptyMap(),
    val suggestedOutlinesByPage: Map<Int, List<SuggestedOutline>> = emptyMap(),
    val extractedPagesText: Map<Int, String> = emptyMap(),
    val selectedWordIndices: Pair<Int, Set<Int>>? = null,
    val photoDrafts: List<PhotoPageDraft> = emptyList(),
    val aiReviewChanges: List<AiReviewChange> = emptyList(),
    val activeCaptureDraft: CaptureDraft? = null,
    val scannedQrResult: String? = null,
    val openTabs: List<PdfTabSession> = emptyList(),
    val activeTabId: String? = null,
    val isAutoScrolling: Boolean = false,
    val autoScrollSpeed: Float = 1.0f,
    val isTranslateReaderMode: Boolean = false,
    val translateSourceLang: AppTranslateLanguage = AppTranslateLanguage.ENGLISH,
    val translateTargetLang: AppTranslateLanguage = AppTranslateLanguage.HINDI,
    val translatedPages: Map<Int, String> = emptyMap(),
    val isTranslatingPage: Boolean = false,
    val translateError: String? = null,
    val downloadedLanguageCodes: Set<String> = emptySet(),
    val downloadingLanguageCodes: Set<String> = emptySet(),
    val isImmersiveMode: Boolean = false,
    val hideAnnotations: Boolean = false,
    val pendingPasswordFileName: String? = null,
    val pendingPasswordError: String? = null,
    val pageJumpTrigger: Int = 0,
    val formFields: List<PdfFormField> = emptyList(),
    val savedSignatures: List<ByteArray> = emptyList(),
    val readerBrightness: Float = -1f,
    val blueLightFilter: Float = 0f,
    val lastDeletedAnnotation: PdfAnnotation? = null,
    val speechRate: Float = 1.0f,
    val ttsAutoAdvance: Boolean = true,
    val ttsSpokenLanguage: AppTranslateLanguage? = null,
    val isPreparingTts: Boolean = false,
    val liquidFontStyle: UiFontStyle = UiFontStyle.SANS,
    val editSizeLevel: Int = 1,
    val pendingSignatureWidth: Float = 0.28f,
    val wasUnlockedFromPassword: Boolean = false
)
