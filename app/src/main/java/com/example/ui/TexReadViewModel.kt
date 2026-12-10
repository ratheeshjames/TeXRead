package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.VaultDatabase
import com.example.data.local.VaultDocumentEntity
import com.example.data.local.VaultDocumentWithFolder
import com.example.data.local.VaultFolderEntity
import com.example.data.prefs.ReaderPreferences
import com.example.data.repository.VaultRepository
import com.example.domain.parser.LatexReflowParser
import com.example.domain.parser.ParsedLatexDocument
import com.example.ui.theme.ReaderFontFamily
import com.example.ui.theme.ReaderSettings
import com.example.ui.theme.ReadingTheme
import com.example.ui.theme.SpacingPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface VaultFilter {
    data object All : VaultFilter
    data object Favorites : VaultFilter
    data class Folder(val folderId: Long) : VaultFilter
}

sealed interface AppScreen {
    data object Vault : AppScreen
    data class Reader(val documentId: Long) : AppScreen
    data class Editor(val editingDocumentId: Long? = null, val returnToReader: Boolean = false) : AppScreen
}

data class ActiveReaderContent(
    val document: VaultDocumentEntity,
    val folderName: String?,
    val rawLatex: String,
    val parsed: ParsedLatexDocument,
    val renderVersion: Long
)

sealed interface UiMessage {
    data class Toast(val message: String) : UiMessage
    data class ShareTex(val uri: Uri, val title: String) : UiMessage
}

class TexReadViewModel(application: Application) : AndroidViewModel(application) {

    private val database = VaultDatabase.getInstance(application)
    private val preferences = ReaderPreferences(application)
    private val repository = VaultRepository(application, database.vaultDao(), preferences)

    val readerSettings: StateFlow<ReaderSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReaderSettings())

    val folders: StateFlow<List<VaultFolderEntity>> = repository.allFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allDocuments: StateFlow<List<VaultDocumentWithFolder>> = repository.allDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFilter = MutableStateFlow<VaultFilter>(VaultFilter.All)
    val activeFilter: StateFlow<VaultFilter> = _activeFilter.asStateFlow()

    val filteredDocuments: StateFlow<List<VaultDocumentWithFolder>> = combine(
        allDocuments,
        _searchQuery,
        _activeFilter
    ) { docs, query, filter ->
        val trimmedQuery = query.trim().lowercase()
        docs.filter { item ->
            val matchesFilter = when (filter) {
                VaultFilter.All -> true
                VaultFilter.Favorites -> item.document.isFavorite
                is VaultFilter.Folder -> item.document.folderId == filter.folderId
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                item.document.title.lowercase().contains(trimmedQuery) ||
                    item.document.searchableText.lowercase().contains(trimmedQuery) ||
                    (item.folder?.name?.lowercase()?.contains(trimmedQuery) == true)
            }
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Vault)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _activeReader = MutableStateFlow<ActiveReaderContent?>(null)
    val activeReader: StateFlow<ActiveReaderContent?> = _activeReader.asStateFlow()

    private val _isLoadingDocument = MutableStateFlow(false)
    val isLoadingDocument: StateFlow<Boolean> = _isLoadingDocument.asStateFlow()

    private val _editingDraft = MutableStateFlow<EditorDraft>(EditorDraft())
    val editingDraft: StateFlow<EditorDraft> = _editingDraft.asStateFlow()

    private val _uiMessages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val uiMessages: SharedFlow<UiMessage> = _uiMessages.asSharedFlow()

    private var saveProgressJob: Job? = null

    init {
        viewModelScope.launch {
            repository.seedStarterDocumentIfNeeded()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: VaultFilter) {
        _activeFilter.value = filter
    }

    fun openDocument(docId: Long) {
        viewModelScope.launch {
            _isLoadingDocument.value = true
            _currentScreen.value = AppScreen.Reader(docId)
            val docWithFolder = repository.getDocument(docId)
            if (docWithFolder == null) {
                _isLoadingDocument.value = false
                _currentScreen.value = AppScreen.Vault
                _uiMessages.tryEmit(UiMessage.Toast("Document not found in vault"))
                return@launch
            }
            val rawLatex = repository.readRawLatex(docWithFolder.document.fileName)
            val parsed = withContext(Dispatchers.Default) {
                LatexReflowParser.parse(rawLatex)
            }
            _activeReader.value = ActiveReaderContent(
                document = docWithFolder.document,
                folderName = docWithFolder.folder?.name,
                rawLatex = rawLatex,
                parsed = parsed,
                renderVersion = System.currentTimeMillis()
            )
            _isLoadingDocument.value = false
        }
    }

    fun navigateBackToVault() {
        _currentScreen.value = AppScreen.Vault
    }

    fun openPasteStudio() {
        val preselectedFolder = (activeFilter.value as? VaultFilter.Folder)?.folderId
        _editingDraft.value = EditorDraft(
            documentId = null,
            title = "",
            rawLatex = "",
            folderId = preselectedFolder
        )
        _currentScreen.value = AppScreen.Editor(editingDocumentId = null, returnToReader = false)
    }

    fun openEditSource(docId: Long, fromReader: Boolean) {
        viewModelScope.launch {
            val item = repository.getDocument(docId) ?: return@launch
            val raw = repository.readRawLatex(item.document.fileName)
            _editingDraft.value = EditorDraft(
                documentId = item.document.id,
                title = item.document.title,
                rawLatex = raw,
                folderId = item.document.folderId
            )
            _currentScreen.value = AppScreen.Editor(editingDocumentId = docId, returnToReader = fromReader)
        }
    }

    fun closeEditor() {
        val screen = _currentScreen.value as? AppScreen.Editor
        if (screen != null && screen.returnToReader && screen.editingDocumentId != null) {
            _currentScreen.value = AppScreen.Reader(screen.editingDocumentId)
        } else {
            _currentScreen.value = AppScreen.Vault
        }
    }

    fun saveEditorDocument(title: String, rawLatex: String, folderId: Long?) {
        if (rawLatex.isBlank()) {
            _uiMessages.tryEmit(UiMessage.Toast("Please paste or enter LaTeX content first"))
            return
        }
        val currentEditor = _currentScreen.value as? AppScreen.Editor
        viewModelScope.launch {
            val editingId = currentEditor?.editingDocumentId
            if (editingId != null) {
                repository.updateDocumentSource(editingId, title, rawLatex, folderId)
                _uiMessages.tryEmit(UiMessage.Toast("Source updated & reflowed"))
                openDocument(editingId)
            } else {
                val newId = repository.savePastedDocument(title, rawLatex, folderId)
                _uiMessages.tryEmit(UiMessage.Toast("Saved to offline vault"))
                openDocument(newId)
            }
        }
    }

    fun importTexFile(uri: Uri) {
        val targetFolderId = (activeFilter.value as? VaultFilter.Folder)?.folderId
        viewModelScope.launch {
            val result = repository.importDocumentFromUri(uri, targetFolderId)
            result.onSuccess { newId ->
                _uiMessages.tryEmit(UiMessage.Toast("Imported into offline vault"))
                openDocument(newId)
            }.onFailure { err ->
                _uiMessages.tryEmit(UiMessage.Toast(err.message ?: "Failed to import file"))
            }
        }
    }

    fun createFolder(name: String, accentHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFolder(name, accentHex)
            _uiMessages.tryEmit(UiMessage.Toast("Folder \"$name\" created"))
        }
    }

    fun deleteFolder(folder: VaultFolderEntity) {
        viewModelScope.launch {
            if ((_activeFilter.value as? VaultFilter.Folder)?.folderId == folder.id) {
                _activeFilter.value = VaultFilter.All
            }
            repository.deleteFolder(folder.id)
            _uiMessages.tryEmit(UiMessage.Toast("Folder removed"))
        }
    }

    fun renameDocument(docId: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameDocument(docId, newTitle)
            _activeReader.value?.let { active ->
                if (active.document.id == docId) {
                    _activeReader.value = active.copy(document = active.document.copy(title = newTitle.trim()))
                }
            }
        }
    }

    fun moveDocumentToFolder(docId: Long, folderId: Long?) {
        viewModelScope.launch {
            repository.moveDocumentToFolder(docId, folderId)
        }
    }

    fun toggleFavorite(doc: VaultDocumentEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(doc.id, !doc.isFavorite)
        }
    }

    fun deleteDocument(doc: VaultDocumentEntity) {
        viewModelScope.launch {
            repository.deleteDocument(doc)
            if (_activeReader.value?.document?.id == doc.id) {
                _activeReader.value = null
                _currentScreen.value = AppScreen.Vault
            }
            _uiMessages.tryEmit(UiMessage.Toast("Deleted \"${doc.title}\""))
        }
    }

    fun exportDocument(doc: VaultDocumentEntity) {
        viewModelScope.launch {
            repository.prepareShareableTexUri(doc)
                .onSuccess { uri ->
                    _uiMessages.tryEmit(UiMessage.ShareTex(uri, doc.title))
                }
                .onFailure {
                    _uiMessages.tryEmit(UiMessage.Toast("Unable to export .tex file"))
                }
        }
    }

    /**
     * Debounced persistence of exact scroll percentage & active section ID into Room.
     */
    fun onReaderScrollChanged(docId: Long, progress: Float, activeSectionId: String?) {
        val clamped = progress.coerceIn(0f, 1f)
        _activeReader.value?.let { current ->
            if (current.document.id == docId) {
                _activeReader.value = current.copy(
                    document = current.document.copy(
                        readingProgress = clamped,
                        lastSectionId = activeSectionId ?: current.document.lastSectionId
                    )
                )
            }
        }
        saveProgressJob?.cancel()
        saveProgressJob = viewModelScope.launch {
            delay(350)
            repository.updateReadingPosition(docId, clamped, activeSectionId)
        }
    }

    fun flushReadingProgressNow(docId: Long, progress: Float, activeSectionId: String?) {
        saveProgressJob?.cancel()
        viewModelScope.launch {
            repository.updateReadingPosition(docId, progress.coerceIn(0f, 1f), activeSectionId)
        }
    }

    // Reader Typography & Theme Controls (saved immediately to DataStore)
    fun setTheme(theme: ReadingTheme) = viewModelScope.launch { preferences.setTheme(theme) }
    fun setFontSize(sizeSp: Float) = viewModelScope.launch { preferences.setFontSize(sizeSp) }
    fun setLineHeight(multiplier: Float) = viewModelScope.launch { preferences.setLineHeight(multiplier) }
    fun setSpacingPreset(preset: SpacingPreset) = viewModelScope.launch { preferences.setSpacingPreset(preset) }
    fun setFontFamily(family: ReaderFontFamily) = viewModelScope.launch { preferences.setFontFamily(family) }
    fun setHorizontalMargin(marginDp: Int) = viewModelScope.launch { preferences.setHorizontalMargin(marginDp) }
}

data class EditorDraft(
    val documentId: Long? = null,
    val title: String = "",
    val rawLatex: String = "",
    val folderId: Long? = null
)
