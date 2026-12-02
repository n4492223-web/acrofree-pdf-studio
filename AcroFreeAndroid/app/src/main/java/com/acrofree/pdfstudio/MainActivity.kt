package com.acrofree.pdfstudio

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.acrofree.pdfstudio.ui.AcroFreeScreen
import com.acrofree.pdfstudio.ui.theme.AcroFreeTheme
import com.acrofree.pdfstudio.viewmodel.PdfViewModel
import java.io.File

class MainActivity : AppCompatActivity() {
    private val viewModel: PdfViewModel by viewModels()
    private var screenOffReceiver: BroadcastReceiver? = null
    private var screenshotCallback: Any? = null
    private var suppressAutoLockForPicker = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Auto-lock Me Mode Vault whenever screen turns off or app goes to background
        screenOffReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    viewModel.lockMeModeNow()
                }
            }
        }
        ContextCompat.registerReceiver(this, screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)

        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                if (!suppressAutoLockForPicker) viewModel.lockMeModeNow()
            }
        })

        // Android 14+ System Screenshot Detection -> Auto-open Smart Capture & Crop popup
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val cb = Activity.ScreenCaptureCallback {
                val curPage = viewModel.uiState.value.currentPage
                viewModel.openSmartCaptureForRegion(curPage, 0.06f, 0.10f, 0.88f, 0.55f)
            }
            screenshotCallback = cb
            runCatching { registerScreenCaptureCallback(mainExecutor, cb) }
        }

        val incomingUri = if (intent?.action == Intent.ACTION_VIEW) intent.data else null
        if (incomingUri != null) viewModel.openUri(incomingUri) else viewModel.loadSampleIfEmpty()

        setContent {
            val state by viewModel.uiState.collectAsState()
            var pendingSplitRange by remember { mutableStateOf("1") }
            var pendingCompressLevel by remember { mutableStateOf(com.acrofree.pdfstudio.model.CompressionLevel.MEDIUM) }
            var pendingProtectPassword by remember { mutableStateOf("") }
            var pendingQrCamUri by remember { mutableStateOf<Uri?>(null) }
            var pendingSigInkArgb by remember { mutableStateOf(0xFF111827.toInt()) }
            var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

            val openPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> suppressAutoLockForPicker = false; uri?.let { viewModel.openUri(it) } }
            val savePdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> uri?.let { viewModel.saveEditedPdfToUri(it) } }
            val mergePdfsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> if (uris.isNotEmpty()) viewModel.mergeWithUris(uris) }
            val splitSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> uri?.let { viewModel.splitPagesToUri(pendingSplitRange, it) } }
            val exportPngLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri -> uri?.let { viewModel.exportCurrentPagePng(it) } }
            val sigPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let { viewModel.processSignaturePhotoUri(it, pendingSigInkArgb) } }
            val galleryScanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> uris.forEach { viewModel.addPhotoDraftFromUri(it) } }
            val cameraScanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) pendingCameraUri?.let { viewModel.addPhotoDraftFromUri(it) } }
            val vaultImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> suppressAutoLockForPicker = false; uri?.let { viewModel.importPdfToVault(it) } }
            val compressSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> uri?.let { viewModel.compressCurrentPdfToUri(pendingCompressLevel, it) } }
            val protectSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> uri?.let { viewModel.protectCurrentPdfToUri(pendingProtectPassword, it) } }
            val qrGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let { viewModel.scanQrFromUri(it) } }
            val qrCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) pendingQrCamUri?.let { viewModel.scanQrFromUri(it) } }
            val vaultBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri -> suppressAutoLockForPicker = false; uri?.let { viewModel.backupVaultToUri(it) } }
            val flattenSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> uri?.let { viewModel.saveFlattenedPdfToUri(it) } }
            val unlockedSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri -> uri?.let { viewModel.saveUnlockedCopyToUri(it) } }

            AcroFreeTheme(darkTheme = state.meConfig.isDarkUi) {
                AcroFreeScreen(
                    activity = this,
                    viewModel = viewModel,
                    onOpenPdfClick = { openPdfLauncher.launch(arrayOf("application/pdf", "text/plain", "application/epub+zip")) },
                    onSavePdfClick = { savePdfLauncher.launch(state.fileName.removeSuffix(".pdf") + "_edited.pdf") },
                    onMergePdfsClick = { mergePdfsLauncher.launch(arrayOf("application/pdf")) },
                    onSplitRangeReady = { range -> pendingSplitRange = range; splitSaveLauncher.launch(state.fileName.removeSuffix(".pdf") + "_extracted.pdf") },
                    onExportPngClick = { exportPngLauncher.launch(state.fileName.removeSuffix(".pdf") + "_page_${state.currentPage + 1}.png") },
                    onPickSignaturePhoto = { ink -> pendingSigInkArgb = ink; sigPhotoLauncher.launch("image/*") },
                    onPickGalleryPhotosForPdf = { galleryScanLauncher.launch("image/*") },
                    onTakeCameraPhotoForPdf = {
                        val photoFile = File(cacheDir, "cam_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", photoFile)
                        pendingCameraUri = uri
                        cameraScanLauncher.launch(uri)
                    },
                    onImportToVaultClick = { suppressAutoLockForPicker = true; vaultImportLauncher.launch(arrayOf("application/pdf")) },
                    onOpenAnyPdfInMeModeClick = { suppressAutoLockForPicker = true; openPdfLauncher.launch(arrayOf("application/pdf")) },
                    onCompressPdfReady = { lvl -> pendingCompressLevel = lvl; compressSaveLauncher.launch(state.fileName.removeSuffix(".pdf") + "_compressed.pdf") },
                    onProtectPdfReady = { pw -> pendingProtectPassword = pw; protectSaveLauncher.launch(state.fileName.removeSuffix(".pdf") + "_protected.pdf") },
                    onPickQrGalleryClick = { qrGalleryLauncher.launch("image/*") },
                    onBackupVaultClick = { suppressAutoLockForPicker = true; vaultBackupLauncher.launch("DocCraft_BOSS_Vault_Backup.zip") },
                    onFlattenPdfClick = { flattenSaveLauncher.launch(state.fileName.removeSuffix(".pdf") + "_flattened.pdf") },
                    onSaveUnlockedCopyClick = { unlockedSaveLauncher.launch(state.fileName.removeSuffix(".pdf") + "_unlocked.pdf") },
                    onTakeQrCameraClick = {
                        val f = File(cacheDir, "qr_${System.currentTimeMillis()}.jpg")
                        val u = FileProvider.getUriForFile(this, "${packageName}.fileprovider", f)
                        pendingQrCamUri = u
                        qrCameraLauncher.launch(u)
                    }
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        val st = viewModel.uiState.value
        if (st.meConfig.volumeKeyPaging && !st.isEditMode && st.pageCount > 1) {
            when (keyCode) {
                android.view.KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    viewModel.setCurrentPage((st.currentPage + 1).coerceAtMost(st.pageCount - 1))
                    return true
                }
                android.view.KeyEvent.KEYCODE_VOLUME_UP -> {
                    viewModel.setCurrentPage((st.currentPage - 1).coerceAtLeast(0))
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_VIEW) intent.data?.let { viewModel.openUri(it) }
    }

    override fun onDestroy() {
        runCatching { screenOffReceiver?.let { unregisterReceiver(it) } }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            (screenshotCallback as? Activity.ScreenCaptureCallback)?.let { runCatching { unregisterScreenCaptureCallback(it) } }
        }
        super.onDestroy()
    }
}
