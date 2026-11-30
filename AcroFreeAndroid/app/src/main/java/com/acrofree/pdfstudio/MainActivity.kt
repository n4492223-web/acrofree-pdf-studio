package com.acrofree.pdfstudio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import com.acrofree.pdfstudio.ui.AcroFreeScreen
import com.acrofree.pdfstudio.ui.theme.AcroFreeTheme
import com.acrofree.pdfstudio.viewmodel.PdfViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: PdfViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val incomingUri = if (intent?.action == Intent.ACTION_VIEW) intent.data else null
        if (incomingUri != null) {
            viewModel.openUri(incomingUri)
        } else {
            viewModel.loadSampleIfEmpty()
        }

        setContent {
            val state by viewModel.uiState.collectAsState()
            var pendingSplitRange by remember { mutableStateOf("1") }

            val openPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                uri?.let { viewModel.openUri(it) }
            }
            val savePdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
                uri?.let { viewModel.saveEditedPdfToUri(it) }
            }
            val mergePdfsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                if (uris.isNotEmpty()) viewModel.mergeWithUris(uris)
            }
            val splitSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
                uri?.let { viewModel.splitPagesToUri(pendingSplitRange, it) }
            }
            val exportPngLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
                uri?.let { viewModel.exportCurrentPagePng(it) }
            }

            AcroFreeTheme(darkTheme = state.isDarkUi) {
                AcroFreeScreen(
                    viewModel = viewModel,
                    onOpenPdfClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                    onSavePdfClick = { savePdfLauncher.launch(state.fileName.removeSuffix(".pdf") + "_edited.pdf") },
                    onMergePdfsClick = { mergePdfsLauncher.launch(arrayOf("application/pdf")) },
                    onSplitRangeReady = { range ->
                        pendingSplitRange = range
                        splitSaveLauncher.launch(state.fileName.removeSuffix(".pdf") + "_extracted.pdf")
                    },
                    onExportPngClick = { exportPngLauncher.launch(state.fileName.removeSuffix(".pdf") + "_page_${state.currentPage + 1}.png") }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_VIEW) {
            intent.data?.let { viewModel.openUri(it) }
        }
    }
}
