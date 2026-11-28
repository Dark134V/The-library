package com.example.ui.documents

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookStateEntity
import com.example.data.local.FolderKind
import com.example.data.local.LinkedFolderEntity
import com.example.data.local.ReadingSessionEntity
import com.example.data.repository.LibraryRepository
import com.example.data.saf.SafBookShelf
import com.example.data.saf.SafDocumentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DocumentsLibraryUiState(
    val linkedFolders: List<LinkedFolderEntity> = emptyList(),
    val shelves: List<SafBookShelf> = emptyList(),
    val bookStates: Map<String, BookStateEntity> = emptyMap(),
    val recentBooks: List<BookStateEntity> = emptyList(),
    val historyBooks: List<BookStateEntity> = emptyList(),
    val dailyStreakDays: Int = 0,
    val totalMinutesToday: Int = 0,
    val searchQuery: String = "",
    val isScanning: Boolean = false,
    val backupTreeUri: String? = null,
    val lastBackupTimeMs: Long? = null,
    val statusMessage: String? = null
)

class LibraryViewModel(
    private val repository: LibraryRepository
) : ViewModel() {

    private val _shelves = MutableStateFlow<List<SafBookShelf>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    private val _isScanning = MutableStateFlow(false)
    private val _lastBackupTimeMs = MutableStateFlow(repository.backupManager.getLastBackupTimestamp())
    private val _statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DocumentsLibraryUiState> = combine(
        repository.observeFolders(FolderKind.DOCUMENTS),
        _shelves,
        repository.observeAllBookStates(),
        repository.observeRecentSessions(),
        repository.backupTreeUriFlow,
        _searchQuery,
        _isScanning,
        _lastBackupTimeMs,
        _statusMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val folders = values[0] as List<LinkedFolderEntity>
        @Suppress("UNCHECKED_CAST")
        val shelves = values[1] as List<SafBookShelf>
        @Suppress("UNCHECKED_CAST")
        val statesList = values[2] as List<BookStateEntity>
        @Suppress("UNCHECKED_CAST")
        val sessions = values[3] as List<ReadingSessionEntity>
        val backupUri = values[4] as String?
        val query = values[5] as String
        val scanning = values[6] as Boolean
        val lastBackup = values[7] as Long?
        val msg = values[8] as String?

        val bookStatesMap = statesList.associateBy { it.uriString }
        val fullHistory = statesList.filter { it.inHistory }

        // Keep every opened PDF permanently visible in a dedicated shelf if not already in a linked folder shelf
        val folderBookUris = shelves.asSequence()
            .flatMap { it.books.asSequence() }
            .map { it.uriString }
            .toHashSet()

        val standaloneOpenedBooks = fullHistory
            .filter { it.uriString !in folderBookUris }
            .map { state ->
                SafDocumentItem(
                    uriString = state.uriString,
                    name = state.title,
                    shelfName = "المستندات المفتوحة",
                    rootFolderUri = "opened://documents",
                    sizeBytes = 0L,
                    lastModified = state.lastOpenedAt
                )
            }

        val combinedShelves = if (standaloneOpenedBooks.isNotEmpty()) {
            listOf(
                SafBookShelf(
                    shelfId = "opened_documents_shelf",
                    shelfName = "المستندات المفتوحة",
                    rootFolderUri = "opened://documents",
                    books = standaloneOpenedBooks
                )
            ) + shelves
        } else {
            shelves
        }

        val filteredShelves = if (query.isBlank()) {
            combinedShelves
        } else {
            combinedShelves.mapNotNull { shelf ->
                val matchedBooks = shelf.books.filter { item ->
                    val savedTitle = bookStatesMap[item.uriString]?.title.orEmpty()
                    item.name.contains(query, ignoreCase = true) ||
                        savedTitle.contains(query, ignoreCase = true) ||
                        shelf.shelfName.contains(query, ignoreCase = true)
                }
                if (matchedBooks.isEmpty()) null else shelf.copy(books = matchedBooks)
            }
        }

        val todayMinutes = sessions.firstOrNull()?.minutesRead ?: 0
        val streak = sessions.count { it.minutesRead > 0 || it.pagesTurned > 0 }

        DocumentsLibraryUiState(
            linkedFolders = folders,
            shelves = filteredShelves,
            bookStates = bookStatesMap,
            recentBooks = fullHistory,
            historyBooks = fullHistory,
            dailyStreakDays = streak,
            totalMinutesToday = todayMinutes,
            searchQuery = query,
            isScanning = scanning,
            backupTreeUri = backupUri,
            lastBackupTimeMs = lastBackup,
            statusMessage = msg
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DocumentsLibraryUiState()
    )

    init {
        refreshShelves()
        upgradeTechnicalBookTitles()
        repository.syncLauncherShortcutsAsync()
    }

    private fun upgradeTechnicalBookTitles() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val allBooks = repository.observeAllBookStates().first()
                for (book in allBooks) {
                    if (repository.safScanner.isTechnicalDocumentName(book.title) ||
                        repository.safScanner.isTechnicalDocumentName(book.originalTitle)
                    ) {
                        val resolved = repository.resolveSingleDocumentTitle(Uri.parse(book.uriString))
                        val newTitle = if (repository.safScanner.isTechnicalDocumentName(book.title)) resolved else book.title
                        repository.renameBook(
                            uriString = book.uriString,
                            newTitle = newTitle,
                            fallbackOriginal = resolved,
                            folderName = book.folderName.ifBlank { "المستندات المفتوحة" }
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun refreshShelves() {
        viewModelScope.launch {
            _isScanning.update { true }
            val result = repository.scanDocumentShelves()
            _shelves.update { result }
            _isScanning.update { false }
        }
    }

    fun linkFolder(uri: Uri) {
        viewModelScope.launch {
            repository.linkSafFolder(uri, FolderKind.DOCUMENTS)
            refreshShelves()
            _statusMessage.update { "تم ربط المجلد كرف كتب مباشر بدون نسخ الملفات" }
        }
    }

    fun unlinkFolder(uriString: String) {
        viewModelScope.launch {
            repository.unlinkSafFolder(uriString)
            refreshShelves()
        }
    }

    fun setBackupFolder(uri: Uri) {
        viewModelScope.launch {
            repository.setBackupTreeUri(uri)
            val file = repository.triggerSilentBackup()
            _lastBackupTimeMs.update { file.lastModified() }
            _statusMessage.update { "تم تفعيل مجلد النسخ الاحتياطي الصامت (backup.json)" }
        }
    }

    fun triggerManualBackup() {
        viewModelScope.launch {
            val file = repository.triggerSilentBackup()
            _lastBackupTimeMs.update { file.lastModified() }
            _statusMessage.update { "تم حفظ نسخة backup.json الصامتة" }
        }
    }

    fun restoreBackup(explicitJsonUri: Uri? = null) {
        viewModelScope.launch {
            val result = repository.restoreFromBackup(explicitJsonUri)
            result.onSuccess { count ->
                refreshShelves()
                _lastBackupTimeMs.update { repository.backupManager.getLastBackupTimestamp() }
                _statusMessage.update { "تمت استعادة النسخة الاحتياطية بنجاح ($count سجل)" }
            }.onFailure { err ->
                _statusMessage.update { err.message ?: "تعذرت استعادة النسخة الاحتياطية" }
            }
        }
    }

    fun resolveSingleDocumentTitle(uri: Uri): String = repository.resolveSingleDocumentTitle(uri)

    fun openSinglePdf(
        uri: Uri,
        onReady: (uriString: String, title: String, folderName: String) -> Unit
    ) {
        viewModelScope.launch {
            val (durableUri, resolvedTitle) = repository.prepareAndRegisterSinglePdf(uri)
            onReady(durableUri, resolvedTitle, "المستندات المفتوحة")
        }
    }

    fun renameBook(uriString: String, newTitle: String, fallbackOriginal: String, folderName: String = "") {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.renameBook(uriString, newTitle, fallbackOriginal, folderName)
            _statusMessage.update { "تم تعديل عنوان المستند" }
        }
    }

    fun restoreOriginalBookTitle(uriString: String) {
        viewModelScope.launch {
            val orig = repository.restoreOriginalBookTitle(uriString)
            if (orig != null) {
                _statusMessage.update { "تمت استعادة العنوان الافتراضي: $orig" }
            }
        }
    }

    fun removeBookFromHistory(uriString: String) {
        viewModelScope.launch {
            repository.removeBookFromHistory(uriString)
            _statusMessage.update { "تمت إزالة الملف من سجل القارئ" }
        }
    }

    fun removeBooksFromHistory(uriStrings: List<String>) {
        if (uriStrings.isEmpty()) return
        viewModelScope.launch {
            repository.removeBooksFromHistory(uriStrings)
            _statusMessage.update { "تمت إزالة ${uriStrings.size} ملف من سجل القارئ" }
        }
    }

    fun clearBookHistory() {
        viewModelScope.launch {
            repository.clearBookHistory()
            _statusMessage.update { "تم مسح سجل قارئ PDF" }
        }
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.update { q }
    }

    fun clearStatusMessage() {
        _statusMessage.update { null }
    }

    class Factory(private val repository: LibraryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LibraryViewModel(repository) as T
        }
    }
}
