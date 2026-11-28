package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.local.BookStateEntity
import com.example.data.local.HighlightCategory
import com.example.data.local.HighlightEntity
import com.example.data.local.InkStrokeEntity
import com.example.data.local.InsertedPageEntity
import com.example.data.local.ManualTocEntity
import com.example.data.local.ReadingSessionEntity
import com.example.data.local.StickyNoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class FullBackupPayload(
    val exportedAtIso: String,
    val appVersion: String = "2.0",
    val books: List<BookStateEntity> = emptyList(),
    val highlights: List<HighlightEntity> = emptyList(),
    val stickyNotes: List<StickyNoteEntity> = emptyList(),
    val manualToc: List<ManualTocEntity> = emptyList(),
    val inkStrokes: List<InkStrokeEntity> = emptyList(),
    val insertedPages: List<InsertedPageEntity> = emptyList(),
    val readingSessions: List<ReadingSessionEntity> = emptyList()
)

@Serializable
data class BookNotesJsonExport(
    val bookTitle: String,
    val bookUri: String,
    val exportedAtIso: String,
    val chapters: List<ManualTocEntity>,
    val highlights: List<HighlightEntity>,
    val stickyNotes: List<StickyNoteEntity>
)

class BackupJsonManager(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun writeSilentBackup(
        payload: FullBackupPayload,
        customBackupTreeUri: String?
    ): File = withContext(Dispatchers.IO) {
        val content = json.encodeToString(payload)
        val backupsDir = File(context.filesDir, "backups").apply { mkdirs() }
        val localBackup = File(backupsDir, "backup.json")
        localBackup.writeText(content, Charsets.UTF_8)

        if (!customBackupTreeUri.isNullOrBlank()) {
            try {
                val treeDoc = DocumentFile.fromTreeUri(context, Uri.parse(customBackupTreeUri))
                if (treeDoc != null && treeDoc.canWrite()) {
                    val existing = treeDoc.findFile("backup.json")
                    val target = existing ?: treeDoc.createFile("application/json", "backup.json")
                    target?.uri?.let { outUri ->
                        context.contentResolver.openOutputStream(outUri, "wt")?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        localBackup
    }

    fun parseBackupPayload(rawJson: String): FullBackupPayload? {
        return try {
            json.decodeFromString<FullBackupPayload>(rawJson)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun readBackupPayload(
        customBackupTreeUri: String?,
        explicitJsonUri: Uri? = null
    ): FullBackupPayload? = withContext(Dispatchers.IO) {
        if (explicitJsonUri != null) {
            try {
                context.contentResolver.openInputStream(explicitJsonUri)?.bufferedReader(Charsets.UTF_8)?.use {
                    return@withContext parseBackupPayload(it.readText())
                }
            } catch (_: Exception) {
            }
        }

        if (!customBackupTreeUri.isNullOrBlank()) {
            try {
                val treeDoc = DocumentFile.fromTreeUri(context, Uri.parse(customBackupTreeUri))
                val target = treeDoc?.findFile("backup.json")
                if (target != null && target.canRead()) {
                    context.contentResolver.openInputStream(target.uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        val parsed = parseBackupPayload(it.readText())
                        if (parsed != null) return@withContext parsed
                    }
                }
            } catch (_: Exception) {
            }
        }

        val localBackup = File(context.filesDir, "backups/backup.json")
        if (localBackup.exists()) {
            return@withContext parseBackupPayload(localBackup.readText(Charsets.UTF_8))
        }
        null
    }

    fun getLastBackupTimestamp(): Long? {
        val file = File(context.filesDir, "backups/backup.json")
        return if (file.exists()) file.lastModified() else null
    }

    fun buildBookNotesMarkdown(
        bookTitle: String,
        chapters: List<ManualTocEntity>,
        highlights: List<HighlightEntity>,
        stickyNotes: List<StickyNoteEntity>
    ): String {
        val sb = StringBuilder()
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        sb.appendLine("# $bookTitle")
        sb.appendLine("_تاريخ التصدير: ${now}_")
        sb.appendLine()

        val sortedChapters = chapters.sortedBy { it.pageIndex }

        fun resolveChapterForPage(pageIndex: Int): String {
            return sortedChapters.lastOrNull { it.pageIndex <= pageIndex }?.title ?: "ملاحظات عامة"
        }

        if (sortedChapters.isNotEmpty()) {
            sb.appendLine("## الفهرس")
            for (ch in sortedChapters) {
                val indent = if (ch.level > 0) "  " else ""
                sb.appendLine("$indent- ${ch.title} (صفحة ${ch.pageIndex + 1})")
            }
            sb.appendLine()
        }

        val allPages = (highlights.map { it.pageIndex } + stickyNotes.map { it.pageIndex }).distinct().sorted()
        val groupedByChapter = allPages.groupBy { resolveChapterForPage(it) }

        for ((chapterName, pages) in groupedByChapter) {
            sb.appendLine("## $chapterName")
            sb.appendLine()
            for (page in pages) {
                val pageHighlights = highlights.filter { it.pageIndex == page }
                val pageNotes = stickyNotes.filter { it.pageIndex == page }
                sb.appendLine("### صفحة ${page + 1}")
                for (hl in pageHighlights) {
                    val label = HighlightCategory.entries.find { it.name == hl.category }?.labelAr ?: hl.category
                    sb.appendLine("- **[$label]** > ${hl.quoteText}")
                }
                for (note in pageNotes) {
                    val kind = if (note.isFreeTextBox) "نص على الصفحة" else "ملاحظة لاصقة"
                    sb.appendLine("- **[$kind]** ${note.markdownContent}")
                }
                sb.appendLine()
            }
        }
        return sb.toString()
    }

    fun buildBookNotesJson(
        bookTitle: String,
        bookUri: String,
        chapters: List<ManualTocEntity>,
        highlights: List<HighlightEntity>,
        stickyNotes: List<StickyNoteEntity>
    ): String {
        val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        return json.encodeToString(
            BookNotesJsonExport(
                bookTitle = bookTitle,
                bookUri = bookUri,
                exportedAtIso = now,
                chapters = chapters,
                highlights = highlights,
                stickyNotes = stickyNotes
            )
        )
    }

    suspend fun saveExportTextToLocalAndOptionalUri(
        fileName: String,
        content: String,
        targetUri: Uri?
    ): File = withContext(Dispatchers.IO) {
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val localFile = File(exportsDir, fileName)
        localFile.writeText(content, Charsets.UTF_8)

        if (targetUri != null) {
            context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
        }
        localFile
    }
}
