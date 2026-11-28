package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.backup.BackupJsonManager
import com.example.data.backup.FullBackupPayload
import com.example.data.local.AppDao
import com.example.data.local.AppDesignStyle
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.data.local.BookStateEntity
import com.example.data.local.FolderKind
import com.example.data.local.HighlightEntity
import com.example.data.local.InkStrokeEntity
import com.example.data.local.InsertedPageEntity
import com.example.data.local.LinkedFolderEntity
import com.example.data.local.ManualTocEntity
import com.example.data.local.ReadingSessionEntity
import com.example.data.local.StickyNoteEntity
import com.example.data.saf.SafBookShelf
import com.example.data.saf.SafFolderScanner
import com.example.pdf.PdfEngine
import com.example.system.BookShortcutsManager
import com.example.ui.theme.ActiveAppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.settingsDataStore by preferencesDataStore(name = "almaktaba_prefs")

fun formatReadingDuration(totalMinutes: Int, language: AppLanguage): String {
    val safe = totalMinutes.coerceAtLeast(0)
    if (safe == 0) return if (language == AppLanguage.ENGLISH) "0m" else "0 د"
    val hours = safe / 60
    val remMinutes = safe % 60
    return if (language == AppLanguage.ENGLISH) {
        when {
            hours == 0 -> "${remMinutes}m"
            remMinutes == 0 -> "${hours}h"
            else -> "${hours}h ${remMinutes}m"
        }
    } else {
        when {
            hours == 0 -> "$remMinutes د"
            remMinutes == 0 -> "$hours س"
            else -> "$hours س $remMinutes د"
        }
    }
}

class LibraryRepository(
    private val context: Context,
    private val dao: AppDao,
    val safScanner: SafFolderScanner,
    val backupManager: BackupJsonManager,
    private val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val pdfEngine: PdfEngine? = null
) {
    private val backupTreeUriKey = stringPreferencesKey("backup_tree_uri")
    private val appThemeModeKey = stringPreferencesKey("app_theme_mode")
    private val appDesignStyleKey = stringPreferencesKey("app_design_style")
    private val appLanguageKey = stringPreferencesKey("app_language")
    private val defaultContinuousScrollKey = booleanPreferencesKey("default_continuous_scroll")
    private val defaultAutoCropKey = booleanPreferencesKey("default_auto_crop")

    // Reading Comfort Preferences
    private val defaultWarmthLevelKey = floatPreferencesKey("default_warmth_level_v2")
    private val defaultDimmerLevelKey = floatPreferencesKey("default_dimmer_level_v2")
    private val defaultFocusAutoHideKey = booleanPreferencesKey("default_focus_auto_hide")
    private val eyeRestIntervalMinutesKey = intPreferencesKey("eye_rest_interval_minutes")

    // System & Hardware Integration Preferences
    private val volumeButtonsPageTurnKey = booleanPreferencesKey("volume_buttons_page_turn")
    private val volumeScrollStepFractionKey = floatPreferencesKey("volume_scroll_step_fraction")
    private val adaptiveAmbientComfortKey = booleanPreferencesKey("adaptive_ambient_comfort_v2")
    private val keepScreenOnKey = booleanPreferencesKey("keep_screen_on")

    val backupTreeUriFlow: Flow<String?> = context.settingsDataStore.data.map { it[backupTreeUriKey] }

    val appThemeModeFlow: Flow<AppThemeMode> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[appThemeModeKey]
        val mode = try {
            if (raw != null) AppThemeMode.valueOf(raw) else AppThemeMode.AMOLED
        } catch (_: Exception) {
            AppThemeMode.AMOLED
        }
        ActiveAppTheme.currentMode = mode
        mode
    }

    val appDesignStyleFlow: Flow<AppDesignStyle> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[appDesignStyleKey]
        val style = try {
            if (raw != null) AppDesignStyle.valueOf(raw) else AppDesignStyle.WARM_EDITORIAL
        } catch (_: Exception) {
            AppDesignStyle.WARM_EDITORIAL
        }
        ActiveAppTheme.currentDesignStyle = style
        style
    }

    val appLanguageFlow: Flow<AppLanguage> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[appLanguageKey]
        val lang = try {
            if (raw != null) AppLanguage.valueOf(raw) else AppLanguage.ARABIC
        } catch (_: Exception) {
            AppLanguage.ARABIC
        }
        ActiveAppTheme.currentLanguage = lang
        lang
    }

    val defaultContinuousScrollFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[defaultContinuousScrollKey] ?: false
    }

    val defaultAutoCropFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[defaultAutoCropKey] ?: true
    }

    val defaultWarmthLevelFlow: Flow<Float> = context.settingsDataStore.data.map { prefs ->
        (prefs[defaultWarmthLevelKey] ?: 0f).coerceIn(0f, 0.65f)
    }

    val defaultDimmerLevelFlow: Flow<Float> = context.settingsDataStore.data.map { prefs ->
        (prefs[defaultDimmerLevelKey] ?: 0f).coerceIn(0f, 0.70f)
    }

    val defaultFocusAutoHideFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[defaultFocusAutoHideKey] ?: true
    }

    val eyeRestIntervalMinutesFlow: Flow<Int> = context.settingsDataStore.data.map { prefs ->
        prefs[eyeRestIntervalMinutesKey] ?: 20
    }

    val volumeButtonsPageTurnFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[volumeButtonsPageTurnKey] ?: true
    }

    val volumeScrollStepFractionFlow: Flow<Float> = context.settingsDataStore.data.map { prefs ->
        (prefs[volumeScrollStepFractionKey] ?: 0.22f).coerceIn(0.08f, 0.85f)
    }

    val adaptiveAmbientComfortFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[adaptiveAmbientComfortKey] ?: false
    }

    val keepScreenOnFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[keepScreenOnKey] ?: true
    }

    init {
        appScope.launch {
            appThemeModeFlow.first()
            appDesignStyleFlow.first()
            appLanguageFlow.first()
        }
    }

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        ActiveAppTheme.currentMode = mode
        context.settingsDataStore.edit { it[appThemeModeKey] = mode.name }
        dao.updateAllBooksThemeMode(mode.toReaderThemeMode().name)
    }

    suspend fun setAppDesignStyle(style: AppDesignStyle) {
        ActiveAppTheme.currentDesignStyle = style
        context.settingsDataStore.edit { it[appDesignStyleKey] = style.name }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        ActiveAppTheme.currentLanguage = language
        context.settingsDataStore.edit { it[appLanguageKey] = language.name }
    }

    suspend fun setDefaultContinuousScroll(enabled: Boolean) {
        context.settingsDataStore.edit { it[defaultContinuousScrollKey] = enabled }
        dao.updateAllBooksContinuousScroll(enabled)
    }

    suspend fun setDefaultAutoCrop(enabled: Boolean) {
        context.settingsDataStore.edit { it[defaultAutoCropKey] = enabled }
        dao.updateAllBooksAutoCrop(enabled)
    }

    suspend fun setDefaultWarmthLevel(level: Float) {
        context.settingsDataStore.edit { it[defaultWarmthLevelKey] = level.coerceIn(0f, 0.65f) }
    }

    suspend fun setDefaultDimmerLevel(level: Float) {
        context.settingsDataStore.edit { it[defaultDimmerLevelKey] = level.coerceIn(0f, 0.70f) }
    }

    suspend fun setDefaultFocusAutoHide(enabled: Boolean) {
        context.settingsDataStore.edit { it[defaultFocusAutoHideKey] = enabled }
    }

    suspend fun setEyeRestIntervalMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[eyeRestIntervalMinutesKey] = minutes.coerceIn(0, 60) }
    }

    suspend fun setVolumeButtonsPageTurn(enabled: Boolean) {
        context.settingsDataStore.edit { it[volumeButtonsPageTurnKey] = enabled }
    }

    suspend fun setVolumeScrollStepFraction(fraction: Float) {
        context.settingsDataStore.edit { it[volumeScrollStepFractionKey] = fraction.coerceIn(0.08f, 0.85f) }
    }

    suspend fun setAdaptiveAmbientComfort(enabled: Boolean) {
        context.settingsDataStore.edit { it[adaptiveAmbientComfortKey] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.settingsDataStore.edit { it[keepScreenOnKey] = enabled }
    }

    suspend fun setBackupTreeUri(uri: Uri) {
        safScanner.takePersistableReadWritePermission(uri)
        context.settingsDataStore.edit { it[backupTreeUriKey] = uri.toString() }
    }

    fun observeFolders(kind: FolderKind): Flow<List<LinkedFolderEntity>> =
        dao.observeFoldersByKind(kind)

    suspend fun linkSafFolder(uri: Uri, kind: FolderKind) {
        safScanner.takePersistableReadWritePermission(uri)
        val displayName = safScanner.resolveFolderDisplayName(uri)
        dao.upsertFolder(
            LinkedFolderEntity(
                uriString = uri.toString(),
                displayName = displayName,
                kind = kind
            )
        )
    }

    suspend fun unlinkSafFolder(uriString: String) {
        dao.deleteFolder(uriString)
    }

    suspend fun scanDocumentShelves(): List<SafBookShelf> {
        val folders = dao.getFoldersByKind(FolderKind.DOCUMENTS).map { it.uriString to it.displayName }
        return safScanner.scanDocumentShelves(folders)
    }

    fun resolveSingleDocumentTitle(uri: Uri): String = safScanner.resolveSingleDocumentTitle(uri)

    suspend fun prepareAndRegisterSinglePdf(uri: Uri): Pair<String, String> {
        val (durableUri, resolvedTitle) = safScanner.prepareDurableSinglePdf(uri)
        getOrInitBookState(
            uri = durableUri,
            title = resolvedTitle,
            folderName = "المستندات المفتوحة"
        )
        return durableUri to resolvedTitle
    }

    // Books & Reading
    fun observeAllBookStates(): Flow<List<BookStateEntity>> = dao.observeAllBookStates()

    fun observeBookState(uri: String): Flow<BookStateEntity?> = dao.observeBookState(uri)

    suspend fun getOrInitBookState(uri: String, title: String, folderName: String): BookStateEntity {
        val existing = dao.getBookState(uri)
        val cleanIncoming = title.takeIf { !safScanner.isTechnicalDocumentName(it) }
            ?: safScanner.resolveSingleDocumentTitle(Uri.parse(uri))
        if (existing != null) {
            val resolvedOrig = existing.originalTitle
                .takeIf { !safScanner.isTechnicalDocumentName(it) }
                ?: cleanIncoming
            val resolvedTitle = existing.title
                .takeIf { !safScanner.isTechnicalDocumentName(it) }
                ?: resolvedOrig
            val updated = existing.copy(
                title = resolvedTitle,
                originalTitle = resolvedOrig,
                folderName = existing.folderName.ifBlank { folderName },
                splitDoublePage = false,
                inHistory = true,
                lastOpenedAt = System.currentTimeMillis()
            )
            dao.upsertBookState(updated)
            return updated
        }
        val defaultContinuous = defaultContinuousScrollFlow.first()
        val defaultCrop = defaultAutoCropFlow.first()
        val syncedTheme = ActiveAppTheme.currentMode.toReaderThemeMode().name
        return BookStateEntity(
            uriString = uri,
            title = cleanIncoming,
            originalTitle = cleanIncoming,
            folderName = folderName,
            themeMode = syncedTheme,
            autoCrop = defaultCrop,
            isContinuousScroll = defaultContinuous,
            splitDoublePage = false,
            inHistory = true
        ).also {
            dao.upsertBookState(it)
            syncLauncherShortcutsAsync()
        }
    }

    fun syncLauncherShortcutsAsync() {
        appScope.launch {
            try {
                val recent = dao.observeAllBookStates().first().filter { it.inHistory }
                BookShortcutsManager.syncRecentBookShortcuts(context, recent, pdfEngine)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun saveBookState(state: BookStateEntity) {
        dao.upsertBookState(state.copy(splitDoublePage = false, lastOpenedAt = System.currentTimeMillis()))
    }

    suspend fun renameBook(uriString: String, newTitle: String, fallbackOriginal: String, folderName: String = "") {
        val clean = newTitle.trim()
        if (clean.isBlank()) return
        val existing = dao.getBookState(uriString)
        if (existing != null) {
            val orig = existing.originalTitle.ifBlank { fallbackOriginal.ifBlank { existing.title } }
            dao.upsertBookState(existing.copy(title = clean, originalTitle = orig))
        } else {
            dao.upsertBookState(
                BookStateEntity(
                    uriString = uriString,
                    title = clean,
                    originalTitle = fallbackOriginal.ifBlank { clean },
                    folderName = folderName,
                    inHistory = false
                )
            )
        }
    }

    suspend fun restoreOriginalBookTitle(uriString: String): String? {
        val existing = dao.getBookState(uriString) ?: return null
        val orig = existing.originalTitle.ifBlank { existing.title }
        dao.upsertBookState(existing.copy(title = orig))
        return orig
    }

    suspend fun removeBookFromHistory(uriString: String) {
        dao.removeBookFromHistory(uriString)
        syncLauncherShortcutsAsync()
    }

    suspend fun removeBooksFromHistory(uriStrings: List<String>) {
        if (uriStrings.isEmpty()) return
        dao.removeBooksFromHistory(uriStrings)
        syncLauncherShortcutsAsync()
    }

    suspend fun clearBookHistory() {
        dao.clearBookHistory()
        syncLauncherShortcutsAsync()
    }

    fun persistCloseSessionInBackground(
        bookState: BookStateEntity,
        minutesDelta: Int,
        pagesDelta: Int
    ) {
        appScope.launch {
            try {
                dao.upsertBookState(bookState.copy(lastOpenedAt = System.currentTimeMillis()))
                recordReadingActivity(minutesDelta = minutesDelta, pagesDelta = pagesDelta)
                triggerSilentBackup()
                val recent = dao.observeAllBookStates().first().filter { it.inHistory }
                BookShortcutsManager.syncRecentBookShortcuts(context, recent, pdfEngine)
            } catch (_: Exception) {
            }
        }
    }

    fun observeHighlights(bookUri: String): Flow<List<HighlightEntity>> = dao.observeHighlights(bookUri)
    suspend fun getLastThreeHighlights(bookUri: String): List<HighlightEntity> = dao.getLastThreeHighlights(bookUri)
    suspend fun addHighlight(highlight: HighlightEntity) = dao.insertHighlight(highlight)
    suspend fun removeHighlight(id: Long) = dao.deleteHighlight(id)

    fun observeStickyNotes(bookUri: String): Flow<List<StickyNoteEntity>> = dao.observeStickyNotes(bookUri)
    suspend fun upsertStickyNote(note: StickyNoteEntity) = dao.upsertStickyNote(note)
    suspend fun removeStickyNote(id: Long) = dao.deleteStickyNote(id)

    fun observeManualToc(bookUri: String): Flow<List<ManualTocEntity>> = dao.observeManualToc(bookUri)
    suspend fun addManualToc(entry: ManualTocEntity) = dao.insertManualToc(entry)
    suspend fun removeManualToc(id: Long) = dao.deleteManualToc(id)

    fun observeInkStrokes(bookUri: String): Flow<List<InkStrokeEntity>> = dao.observeInkStrokes(bookUri)
    suspend fun addInkStroke(stroke: InkStrokeEntity) = dao.insertInkStroke(stroke)
    suspend fun removeInkStroke(id: Long) = dao.deleteInkStroke(id)
    suspend fun clearInkForPage(bookUri: String, pageIndex: Int) = dao.clearInkForPage(bookUri, pageIndex)

    fun observeInsertedPages(bookUri: String): Flow<List<InsertedPageEntity>> = dao.observeInsertedPages(bookUri)
    suspend fun upsertInsertedPage(page: InsertedPageEntity) = dao.upsertInsertedPage(page)
    suspend fun removeInsertedPage(id: Long) = dao.deleteInsertedPage(id)

    // Reading Sessions & Daily Streak
    fun observeRecentSessions(): Flow<List<ReadingSessionEntity>> = dao.observeRecentSessions()
    fun observeTotalMinutesRead(): Flow<Int> = dao.observeTotalMinutesRead()
    fun observeTotalPagesRead(): Flow<Int> = dao.observeTotalPagesRead()

    suspend fun resetReadingStats() {
        dao.clearReadingSessions()
    }

    suspend fun recordReadingActivity(minutesDelta: Int, pagesDelta: Int) {
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val existing = dao.getSessionByDate(todayIso)
        dao.upsertSession(
            ReadingSessionEntity(
                dateIso = todayIso,
                minutesRead = (existing?.minutesRead ?: 0) + minutesDelta,
                pagesTurned = (existing?.pagesTurned ?: 0) + pagesDelta
            )
        )
    }

    // Silent Backup & Export
    suspend fun triggerSilentBackup(): File {
        val books = dao.observeAllBookStates().first()
        val highlights = books.flatMap { dao.getHighlightsForBook(it.uriString) }
        val notes = books.flatMap { dao.getStickyNotesForBook(it.uriString) }
        val tocs = books.flatMap { dao.getManualTocForBook(it.uriString) }
        val strokes = books.flatMap { dao.getInkStrokesForBook(it.uriString) }
        val inserted = books.flatMap { dao.getInsertedPagesForBook(it.uriString) }
        val sessions = dao.observeRecentSessions().first()

        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        val payload = FullBackupPayload(
            exportedAtIso = nowIso,
            books = books,
            highlights = highlights,
            stickyNotes = notes,
            manualToc = tocs,
            inkStrokes = strokes,
            insertedPages = inserted,
            readingSessions = sessions
        )
        val customTree = backupTreeUriFlow.first()
        return backupManager.writeSilentBackup(payload, customTree)
    }

    suspend fun restoreFromBackup(explicitJsonUri: Uri? = null): Result<Int> {
        val customTree = backupTreeUriFlow.first()
        val payload = backupManager.readBackupPayload(customTree, explicitJsonUri)
            ?: return Result.failure(IllegalStateException("لم يتم العثور على ملف backup.json صالح"))

        for (book in payload.books) {
            dao.upsertBookState(book)
            dao.deleteHighlightsForBook(book.uriString)
            dao.deleteStickyNotesForBook(book.uriString)
            dao.deleteManualTocForBook(book.uriString)
            dao.deleteInkStrokesForBook(book.uriString)
            dao.deleteInsertedPagesForBook(book.uriString)
        }
        payload.highlights.forEach { dao.insertHighlight(it.copy(id = 0)) }
        payload.stickyNotes.forEach { dao.upsertStickyNote(it.copy(id = 0)) }
        payload.manualToc.forEach { dao.insertManualToc(it.copy(id = 0)) }
        payload.inkStrokes.forEach { dao.insertInkStroke(it.copy(id = 0)) }
        payload.insertedPages.forEach { dao.upsertInsertedPage(it.copy(id = 0)) }
        payload.readingSessions.forEach { dao.upsertSession(it) }

        return Result.success(payload.books.size)
    }

    suspend fun exportBookNotes(bookUri: String, bookTitle: String, asJson: Boolean, targetUri: Uri?): File {
        val chapters = dao.getManualTocForBook(bookUri)
        val highlights = dao.getHighlightsForBook(bookUri)
        val notes = dao.getStickyNotesForBook(bookUri)
        val content = if (asJson) {
            backupManager.buildBookNotesJson(bookTitle, bookUri, chapters, highlights, notes)
        } else {
            backupManager.buildBookNotesMarkdown(bookTitle, chapters, highlights, notes)
        }
        val safeTitle = bookTitle.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").ifBlank { "notes" }
        val ext = if (asJson) "json" else "md"
        return backupManager.saveExportTextToLocalAndOptionalUri("${safeTitle}_notes.$ext", content, targetUri)
    }
}
