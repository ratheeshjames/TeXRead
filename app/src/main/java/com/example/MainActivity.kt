package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.TexReadViewModel
import com.example.ui.UiMessage
import com.example.ui.editor.PasteTexSheet
import com.example.ui.reader.ReaderScreen
import com.example.ui.theme.TeXReadTheme
import com.example.ui.vault.VaultScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: TexReadViewModel = viewModel()
            val context = LocalContext.current

            val readerSettings by viewModel.readerSettings.collectAsStateWithLifecycle()
            val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
            val documents by viewModel.filteredDocuments.collectAsStateWithLifecycle()
            val folders by viewModel.folders.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
            val activeFilter by viewModel.activeFilter.collectAsStateWithLifecycle()
            val activeReader by viewModel.activeReader.collectAsStateWithLifecycle()
            val isLoadingDoc by viewModel.isLoadingDocument.collectAsStateWithLifecycle()
            val editingDraft by viewModel.editingDraft.collectAsStateWithLifecycle()

            // Storage Access Framework launcher for .tex, .ltx, and .txt files
            val openDocumentLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.importTexFile(uri)
                }
            }

            LaunchedEffect(Unit) {
                viewModel.uiMessages.collect { event ->
                    when (event) {
                        is UiMessage.Toast -> {
                            Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                        }
                        is UiMessage.ShareTex -> {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_STREAM, event.uri)
                                putExtra(Intent.EXTRA_SUBJECT, "${event.title}.tex")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Export LaTeX Source")
                            )
                        }
                    }
                }
            }

            TeXReadTheme(readingTheme = readerSettings.theme) {
                when (currentScreen) {
                    is AppScreen.Vault -> {
                        VaultScreen(
                            documents = documents,
                            folders = folders,
                            searchQuery = searchQuery,
                            activeFilter = activeFilter,
                            readerSettings = readerSettings,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSelectFilter = viewModel::selectFilter,
                            onOpenDocument = viewModel::openDocument,
                            onOpenPasteStudio = viewModel::openPasteStudio,
                            onImportTexClick = {
                                openDocumentLauncher.launch(
                                    arrayOf(
                                        "text/plain",
                                        "text/x-tex",
                                        "application/x-tex",
                                        "application/x-latex",
                                        "application/octet-stream"
                                    )
                                )
                            },
                            onCreateFolder = viewModel::createFolder,
                            onDeleteFolder = viewModel::deleteFolder,
                            onEditSource = { docId -> viewModel.openEditSource(docId, fromReader = false) },
                            onRenameDocument = viewModel::renameDocument,
                            onMoveDocument = viewModel::moveDocumentToFolder,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onExportDocument = viewModel::exportDocument,
                            onDeleteDocument = viewModel::deleteDocument,
                            onSelectTheme = viewModel::setTheme
                        )
                    }

                    is AppScreen.Editor -> {
                        PasteTexSheet(
                            draft = editingDraft,
                            folders = folders,
                            onClose = viewModel::closeEditor,
                            onCreateFolder = viewModel::createFolder,
                            onSaveAndOpen = viewModel::saveEditorDocument
                        )
                    }

                    is AppScreen.Reader -> {
                        ReaderScreen(
                            content = activeReader,
                            isLoading = isLoadingDoc,
                            settings = readerSettings,
                            onBack = viewModel::navigateBackToVault,
                            onEditSource = { docId -> viewModel.openEditSource(docId, fromReader = true) },
                            onScrollChanged = viewModel::onReaderScrollChanged,
                            onFlushProgress = viewModel::flushReadingProgressNow,
                            onSelectTheme = viewModel::setTheme,
                            onFontSizeChange = viewModel::setFontSize,
                            onLineHeightChange = viewModel::setLineHeight,
                            onSpacingPresetChange = viewModel::setSpacingPreset,
                            onFontFamilyChange = viewModel::setFontFamily,
                            onHorizontalMarginChange = viewModel::setHorizontalMargin
                        )
                    }
                }
            }
        }
    }
}
