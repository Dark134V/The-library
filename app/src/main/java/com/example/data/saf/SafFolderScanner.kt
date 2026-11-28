package com.example.data.saf

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class SafDocumentItem(
    val uriString: String,
    val name: String,
    val shelfName: String,
    val rootFolderUri: String,
    val sizeBytes: Long,
    val lastModified: Long
)

data class SafBookShelf(
    val shelfId: String,
    val shelfName: String,
    val rootFolderUri: String,
    val books: List<SafDocumentItem>
)

class SafFolderScanner(private val context: Context) {

    fun takePersistableReadWritePermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
        }
    }

    fun resolveFolderDisplayName(uri: Uri): String {
        return DocumentFile.fromTreeUri(context, uri)?.name?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast(':') ?: "مجلد محلي"
    }

    fun isTechnicalDocumentName(name: String?): Boolean {
        val trimmed = name?.trim().orEmpty()
        if (trimmed.isBlank()) return true
        val lower = trimmed.lowercase()
        if (lower == "untitled" || lower == "مستند pdf" || lower == "document" || lower == "pdf") {
            return true
        }
        if (lower.startsWith("document:") ||
            lower.startsWith("msf:") ||
            lower.startsWith("raw:") ||
            lower.startsWith("primary:") ||
            lower.startsWith("content:") ||
            lower.startsWith("image:") ||
            lower.startsWith("video:") ||
            lower.startsWith("audio:")
        ) {
            return true
        }
        if (Regex("^(document|msf|doc|file|id)?[:_\\-\\s]*\\d{4,}$", RegexOption.IGNORE_CASE).matches(trimmed)) {
            return true
        }
        return false
    }

    fun extractPdfEmbeddedTitle(uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                PDDocument.load(input).use { doc ->
                    val metaTitle = doc.documentInformation?.title
                        ?.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
                        ?.trim()
                        .orEmpty()
                    if (metaTitle.length >= 2 && !isTechnicalDocumentName(metaTitle)) {
                        return@use metaTitle
                    }
                    if (doc.numberOfPages > 0) {
                        val stripper = PDFTextStripper().apply {
                            startPage = 1
                            endPage = 1
                            sortByPosition = true
                        }
                        val firstPageText = stripper.getText(doc).orEmpty()
                        val firstHeading = firstPageText.lineSequence()
                            .map { it.trim() }
                            .firstOrNull { line ->
                                line.length in 3..90 &&
                                    !line.all { ch -> ch.isDigit() || ch.isWhitespace() || ch == '-' || ch == '.' } &&
                                    !isTechnicalDocumentName(line)
                            }
                        if (!firstHeading.isNullOrBlank()) {
                            return@use firstHeading
                        }
                    }
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun resolveSingleDocumentTitle(uri: Uri): String {
        var displayName: String? = null
        val columns = arrayOf(
            OpenableColumns.DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            MediaStore.MediaColumns.TITLE
        )
        for (colName in columns) {
            try {
                context.contentResolver.query(
                    uri,
                    arrayOf(colName),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(colName)
                        if (idx >= 0) {
                            val candidate = cursor.getString(idx)
                                ?.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
                                ?.trim()
                            if (!candidate.isNullOrBlank() && !isTechnicalDocumentName(candidate)) {
                                displayName = candidate
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
            if (!displayName.isNullOrBlank()) break
        }

        if (displayName.isNullOrBlank()) {
            val docFileName = try {
                DocumentFile.fromSingleUri(context, uri)?.name
                    ?.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
                    ?.trim()
            } catch (_: Exception) {
                null
            }
            if (!docFileName.isNullOrBlank() && !isTechnicalDocumentName(docFileName)) {
                displayName = docFileName
            }
        }

        if (displayName.isNullOrBlank()) {
            val decodedLast = Uri.decode(uri.lastPathSegment.orEmpty())
                .substringAfterLast('/')
                .substringAfterLast(':')
                .replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
                .trim()
            if (decodedLast.isNotBlank() && !isTechnicalDocumentName(decodedLast)) {
                displayName = decodedLast
            }
        }

        if (displayName.isNullOrBlank() || isTechnicalDocumentName(displayName)) {
            val embedded = extractPdfEmbeddedTitle(uri)
            if (!embedded.isNullOrBlank()) {
                displayName = embedded
            }
        }

        val cleaned = displayName
            ?.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
            ?.trim()
            .orEmpty()
        return if (cleaned.isNotBlank() && !isTechnicalDocumentName(cleaned)) {
            cleaned
        } else {
            "كتاب PDF"
        }
    }

    suspend fun prepareDurableSinglePdf(uri: Uri): Pair<String, String> = withContext(Dispatchers.IO) {
        takePersistableReadWritePermission(uri)
        val resolvedTitle = resolveSingleDocumentTitle(uri)

        if (uri.scheme == "file") {
            return@withContext uri.toString() to resolvedTitle
        }

        // Copy into app-private durable storage (atomic tmp->rename) so external Open-With URIs
        // (e.g. WhatsApp / Downloads / Mail) stay permanently readable in library history.
        try {
            val savedDir = File(context.filesDir, "opened_pdfs").apply { mkdirs() }
            val uriHash = uri.toString().hashCode().toUInt().toString(16)
            val safeStem = resolvedTitle
                .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
                .take(48)
                .ifBlank { "doc" }
            val destFile = File(savedDir, "${safeStem}_$uriHash.pdf")
            if (!destFile.exists() || destFile.length() == 0L) {
                val tmpFile = File(savedDir, "${safeStem}_${uriHash}.tmp")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmpFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (tmpFile.exists() && tmpFile.length() > 0L) {
                    if (destFile.exists()) destFile.delete()
                    if (!tmpFile.renameTo(destFile)) {
                        tmpFile.copyTo(destFile, overwrite = true)
                        tmpFile.delete()
                    }
                } else {
                    tmpFile.delete()
                }
            }
            if (destFile.exists() && destFile.length() > 0L) {
                return@withContext Uri.fromFile(destFile).toString() to resolvedTitle
            }
        } catch (_: Exception) {
        }

        uri.toString() to resolvedTitle
    }

    private data class FastSafChild(
        val docId: String,
        val uri: Uri,
        val displayName: String,
        val mimeType: String,
        val isDirectory: Boolean,
        val sizeBytes: Long,
        val lastModified: Long
    )

    private fun queryChildDocumentsFast(treeUri: Uri, parentDocId: String): List<FastSafChild>? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        return try {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                if (idCol < 0 || nameCol < 0) return@use null
                val out = ArrayList<FastSafChild>(cursor.count.coerceAtLeast(8))
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idCol)?.takeIf { it.isNotBlank() } ?: continue
                    val name = cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: continue
                    if (name.startsWith(".")) continue
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
                    val modified = if (modCol >= 0 && !cursor.isNull(modCol)) cursor.getLong(modCol) else 0L
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    out.add(
                        FastSafChild(
                            docId = docId,
                            uri = docUri,
                            displayName = name,
                            mimeType = mime,
                            isDirectory = isDir,
                            sizeBytes = size,
                            lastModified = modified
                        )
                    )
                }
                out
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveTreeRootDisplayName(treeUri: Uri, rootDocId: String, fallback: String): String {
        try {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = c.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        } catch (_: Exception) {
        }
        return fallback
    }

    suspend fun scanDocumentShelves(folderUris: List<Pair<String, String>>): List<SafBookShelf> =
        withContext(Dispatchers.IO) {
            val shelvesMap = linkedMapOf<String, MutableList<SafDocumentItem>>()
            val shelfMeta = mutableMapOf<String, Pair<String, String>>() // shelfId -> (shelfName, rootUri)

            for ((rootUriStr, rootName) in folderUris) {
                val treeUri = Uri.parse(rootUriStr)
                val treeDocId = try {
                    DocumentsContract.getTreeDocumentId(treeUri)
                } catch (_: Exception) {
                    null
                }
                if (treeDocId != null) {
                    val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
                    val baseName = resolveTreeRootDisplayName(treeUri, treeDocId, rootName)
                    val usedFast = collectPdfsFastRecursive(
                        treeUri = treeUri,
                        parentDocId = treeDocId,
                        currentShelfName = baseName,
                        currentShelfId = "$rootUriStr|$rootDocUri",
                        rootUriStr = rootUriStr,
                        shelvesMap = shelvesMap,
                        shelfMeta = shelfMeta,
                        depth = 0
                    )
                    if (usedFast) continue
                }

                val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: continue
                if (!rootDoc.exists()) continue
                val baseName = rootDoc.name?.takeIf { it.isNotBlank() } ?: rootName
                collectPdfsRecursive(
                    dir = rootDoc,
                    currentShelfName = baseName,
                    currentShelfId = "$rootUriStr|${rootDoc.uri}",
                    rootUriStr = rootUriStr,
                    shelvesMap = shelvesMap,
                    shelfMeta = shelfMeta,
                    depth = 0
                )
            }

            shelvesMap.entries
                .filter { it.value.isNotEmpty() }
                .map { (shelfId, items) ->
                    val (shelfName, rootUri) = shelfMeta[shelfId] ?: (shelfId to "")
                    SafBookShelf(
                        shelfId = shelfId,
                        shelfName = shelfName,
                        rootFolderUri = rootUri,
                        books = items.sortedBy { it.name.lowercase() }
                    )
                }
        }

    private fun collectPdfsFastRecursive(
        treeUri: Uri,
        parentDocId: String,
        currentShelfName: String,
        currentShelfId: String,
        rootUriStr: String,
        shelvesMap: MutableMap<String, MutableList<SafDocumentItem>>,
        shelfMeta: MutableMap<String, Pair<String, String>>,
        depth: Int
    ): Boolean {
        if (depth > 4) return true
        val children = queryChildDocumentsFast(treeUri, parentDocId) ?: return false
        for (child in children) {
            if (child.isDirectory) {
                collectPdfsFastRecursive(
                    treeUri = treeUri,
                    parentDocId = child.docId,
                    currentShelfName = child.displayName,
                    currentShelfId = "$rootUriStr|${child.uri}",
                    rootUriStr = rootUriStr,
                    shelvesMap = shelvesMap,
                    shelfMeta = shelfMeta,
                    depth = depth + 1
                )
            } else {
                val isPdf = child.displayName.endsWith(".pdf", ignoreCase = true) ||
                    child.mimeType == "application/pdf"
                if (isPdf) {
                    val list = shelvesMap.getOrPut(currentShelfId) { mutableListOf() }
                    shelfMeta[currentShelfId] = currentShelfName to rootUriStr
                    list.add(
                        SafDocumentItem(
                            uriString = child.uri.toString(),
                            name = child.displayName.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), ""),
                            shelfName = currentShelfName,
                            rootFolderUri = rootUriStr,
                            sizeBytes = child.sizeBytes,
                            lastModified = child.lastModified
                        )
                    )
                }
            }
        }
        return true
    }

    private fun collectPdfsRecursive(
        dir: DocumentFile,
        currentShelfName: String,
        currentShelfId: String,
        rootUriStr: String,
        shelvesMap: MutableMap<String, MutableList<SafDocumentItem>>,
        shelfMeta: MutableMap<String, Pair<String, String>>,
        depth: Int
    ) {
        if (depth > 4) return
        val children = try {
            dir.listFiles()
        } catch (_: Exception) {
            emptyArray()
        }

        for (file in children) {
            val fileName = file.name ?: continue
            if (fileName.startsWith(".")) continue
            if (file.isDirectory) {
                collectPdfsRecursive(
                    dir = file,
                    currentShelfName = fileName,
                    currentShelfId = "$rootUriStr|${file.uri}",
                    rootUriStr = rootUriStr,
                    shelvesMap = shelvesMap,
                    shelfMeta = shelfMeta,
                    depth = depth + 1
                )
            } else if (file.isFile) {
                val isPdf = fileName.endsWith(".pdf", ignoreCase = true) ||
                    file.type == "application/pdf"
                if (isPdf) {
                    val list = shelvesMap.getOrPut(currentShelfId) { mutableListOf() }
                    shelfMeta[currentShelfId] = currentShelfName to rootUriStr
                    list.add(
                        SafDocumentItem(
                            uriString = file.uri.toString(),
                            name = fileName.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), ""),
                            shelfName = currentShelfName,
                            rootFolderUri = rootUriStr,
                            sizeBytes = file.length(),
                            lastModified = file.lastModified()
                        )
                    )
                }
            }
        }
    }
}
