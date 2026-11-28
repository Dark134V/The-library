package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // Linked SAF Folders
    @Query("SELECT * FROM linked_folders WHERE kind = :kind ORDER BY addedAt DESC")
    fun observeFoldersByKind(kind: FolderKind): Flow<List<LinkedFolderEntity>>

    @Query("SELECT * FROM linked_folders WHERE kind = :kind")
    suspend fun getFoldersByKind(kind: FolderKind): List<LinkedFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: LinkedFolderEntity)

    @Query("DELETE FROM linked_folders WHERE uriString = :uriString")
    suspend fun deleteFolder(uriString: String)

    // Book States
    @Query("SELECT * FROM book_states ORDER BY lastOpenedAt DESC")
    fun observeAllBookStates(): Flow<List<BookStateEntity>>

    @Query("SELECT * FROM book_states WHERE uriString = :uriString LIMIT 1")
    fun observeBookState(uriString: String): Flow<BookStateEntity?>

    @Query("SELECT * FROM book_states WHERE uriString = :uriString LIMIT 1")
    suspend fun getBookState(uriString: String): BookStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookState(state: BookStateEntity)

    @Query("UPDATE book_states SET inHistory = 0 WHERE uriString = :uriString")
    suspend fun removeBookFromHistory(uriString: String)

    @Query("UPDATE book_states SET inHistory = 0 WHERE uriString IN (:uriStrings)")
    suspend fun removeBooksFromHistory(uriStrings: List<String>)

    @Query("UPDATE book_states SET inHistory = 0")
    suspend fun clearBookHistory()

    @Query("UPDATE book_states SET title = :newTitle WHERE uriString = :uriString")
    suspend fun updateBookTitle(uriString: String, newTitle: String)

    @Query("UPDATE book_states SET themeMode = :themeMode")
    suspend fun updateAllBooksThemeMode(themeMode: String)

    @Query("UPDATE book_states SET isContinuousScroll = :continuous")
    suspend fun updateAllBooksContinuousScroll(continuous: Boolean)

    @Query("UPDATE book_states SET autoCrop = :autoCrop")
    suspend fun updateAllBooksAutoCrop(autoCrop: Boolean)

    // Highlights
    @Query("SELECT * FROM highlights WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt DESC")
    fun observeHighlights(bookUri: String): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt DESC")
    suspend fun getHighlightsForBook(bookUri: String): List<HighlightEntity>

    @Query("SELECT * FROM highlights WHERE bookUri = :bookUri ORDER BY createdAt DESC LIMIT 3")
    suspend fun getLastThreeHighlights(bookUri: String): List<HighlightEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlight(highlight: HighlightEntity): Long

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteHighlight(id: Long)

    @Query("DELETE FROM highlights WHERE bookUri = :bookUri")
    suspend fun deleteHighlightsForBook(bookUri: String)

    // Sticky Notes & Free Text Boxes
    @Query("SELECT * FROM sticky_notes WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    fun observeStickyNotes(bookUri: String): Flow<List<StickyNoteEntity>>

    @Query("SELECT * FROM sticky_notes WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getStickyNotesForBook(bookUri: String): List<StickyNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStickyNote(note: StickyNoteEntity): Long

    @Query("DELETE FROM sticky_notes WHERE id = :id")
    suspend fun deleteStickyNote(id: Long)

    @Query("DELETE FROM sticky_notes WHERE bookUri = :bookUri")
    suspend fun deleteStickyNotesForBook(bookUri: String)

    // Manual TOC
    @Query("SELECT * FROM manual_toc WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    fun observeManualToc(bookUri: String): Flow<List<ManualTocEntity>>

    @Query("SELECT * FROM manual_toc WHERE bookUri = :bookUri ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getManualTocForBook(bookUri: String): List<ManualTocEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertManualToc(entry: ManualTocEntity): Long

    @Query("DELETE FROM manual_toc WHERE id = :id")
    suspend fun deleteManualToc(id: Long)

    @Query("DELETE FROM manual_toc WHERE bookUri = :bookUri")
    suspend fun deleteManualTocForBook(bookUri: String)

    // Ink Strokes
    @Query("SELECT * FROM ink_strokes WHERE bookUri = :bookUri ORDER BY createdAt ASC")
    fun observeInkStrokes(bookUri: String): Flow<List<InkStrokeEntity>>

    @Query("SELECT * FROM ink_strokes WHERE bookUri = :bookUri ORDER BY createdAt ASC")
    suspend fun getInkStrokesForBook(bookUri: String): List<InkStrokeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInkStroke(stroke: InkStrokeEntity): Long

    @Query("DELETE FROM ink_strokes WHERE id = :id")
    suspend fun deleteInkStroke(id: Long)

    @Query("DELETE FROM ink_strokes WHERE bookUri = :bookUri AND pageIndex = :pageIndex")
    suspend fun clearInkForPage(bookUri: String, pageIndex: Int)

    @Query("DELETE FROM ink_strokes WHERE bookUri = :bookUri")
    suspend fun deleteInkStrokesForBook(bookUri: String)

    // Inserted Blank/Lined Pages
    @Query("SELECT * FROM inserted_pages WHERE bookUri = :bookUri ORDER BY afterOriginalPageIndex ASC, createdAt ASC")
    fun observeInsertedPages(bookUri: String): Flow<List<InsertedPageEntity>>

    @Query("SELECT * FROM inserted_pages WHERE bookUri = :bookUri ORDER BY afterOriginalPageIndex ASC, createdAt ASC")
    suspend fun getInsertedPagesForBook(bookUri: String): List<InsertedPageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInsertedPage(page: InsertedPageEntity): Long

    @Query("DELETE FROM inserted_pages WHERE id = :id")
    suspend fun deleteInsertedPage(id: Long)

    @Query("DELETE FROM inserted_pages WHERE bookUri = :bookUri")
    suspend fun deleteInsertedPagesForBook(bookUri: String)

    // Reading Sessions (Daily Streak & Analytics)
    @Query("SELECT * FROM reading_sessions ORDER BY dateIso DESC LIMIT 30")
    fun observeRecentSessions(): Flow<List<ReadingSessionEntity>>

    @Query("SELECT COALESCE(SUM(minutesRead), 0) FROM reading_sessions")
    fun observeTotalMinutesRead(): Flow<Int>

    @Query("SELECT COALESCE(SUM(pagesTurned), 0) FROM reading_sessions")
    fun observeTotalPagesRead(): Flow<Int>

    @Query("SELECT * FROM reading_sessions WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getSessionByDate(dateIso: String): ReadingSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ReadingSessionEntity)

    @Query("DELETE FROM reading_sessions")
    suspend fun clearReadingSessions()
}
