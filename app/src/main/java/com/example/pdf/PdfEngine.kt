package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.LruCache
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.HighlightCategory
import com.example.data.local.HighlightEntity
import com.example.data.local.InkStrokeEntity
import com.example.data.local.InsertedPageEntity
import com.example.data.local.InsertedPageStyle
import com.example.data.local.ReaderThemeMode
import com.example.data.local.StickyNoteEntity
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.security.MessageDigest
import java.util.Collections
import kotlin.coroutines.resume

object PdfRenderQuality {
    const val DEFAULT_BASE_WIDTH_PX = 1920
    const val MIN_BASE_WIDTH_PX = 1600
    const val MAX_BASE_WIDTH_PX = 2400
    const val MAX_ZOOM_RENDER_WIDTH_PX = 3072
    const val ZOOM_SUPERSAMPLE_THRESHOLD = 1.55f

    fun computeBaseRenderWidth(viewportWidthPx: Int): Int {
        if (viewportWidthPx <= 0) return DEFAULT_BASE_WIDTH_PX
        val scaled = (viewportWidthPx * 1.75f).toInt()
        return scaled.coerceIn(MIN_BASE_WIDTH_PX, MAX_BASE_WIDTH_PX)
    }

    fun computeTargetRenderWidth(
        viewportWidthPx: Int,
        zoomScale: Float,
        isSplitDouble: Boolean
    ): Int {
        val base = computeBaseRenderWidth(viewportWidthPx)
        val effectiveBase = if (isSplitDouble) (base * 1.45f).toInt().coerceAtMost(2800) else base
        val safeZoom = if (zoomScale.isFinite()) zoomScale else 1f
        return if (safeZoom > ZOOM_SUPERSAMPLE_THRESHOLD) {
            val factor = (safeZoom.coerceIn(1f, 2.5f) * 0.72f).coerceAtLeast(1f)
            (effectiveBase * factor).toInt().coerceIn(effectiveBase, MAX_ZOOM_RENDER_WIDTH_PX)
        } else {
            effectiveBase
        }
    }
}

data class EmbeddedTocItem(
    val title: String,
    val pageIndex: Int,
    val level: Int
)

data class PdfSearchHit(
    val pageIndex: Int,
    val snippet: String
)

data class PageTextExtractionResult(
    val text: String,
    val usedOcr: Boolean
)

enum class PdfErrorReason(val messageAr: String) {
    PERMISSION_DENIED("فقد التطبيق صلاحية الوصول إلى هذا الملف. أعد فتحه من الرف أو اختره مجدداً."),
    FILE_NOT_FOUND("الملف غير موجود أو تم نقله من مكانه على الذاكرة."),
    CORRUPTED_OR_ENCRYPTED("تعذر فتح المستند؛ قد يكون تالفاً أو محمياً بكلمة مرور.")
}

sealed class PdfOpenResult {
    data class Success(val pageCount: Int) : PdfOpenResult()
    data class Failure(val reason: PdfErrorReason) : PdfOpenResult()
}

class PdfEngine(private val context: Context) {

    private val renderMutex = Mutex()
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var activeSessionUri: String? = null
    private var activePfd: ParcelFileDescriptor? = null
    private var activeRenderer: PdfRenderer? = null

    private val pageBitmapCache: LruCache<String, Bitmap> by lazy {
        val maxKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 6L).toInt().coerceIn(12 * 1024, 48 * 1024)
        object : LruCache<String, Bitmap>(maxKb) {
            override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    private val thumbnailCache = LruCache<String, Bitmap>(48)
    private val coverMemoryCache = LruCache<String, Bitmap>(72)
    private val pageTextCache = LruCache<String, String>(40)
    private val ocrTextKeySet = Collections.synchronizedSet(mutableSetOf<String>())
    private val vaultCopyingUris = Collections.synchronizedSet(mutableSetOf<String>())
    private val coverSemaphore = Semaphore(2)
    private val failedCoverUris = Collections.synchronizedSet(mutableSetOf<String>())
    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    fun getVaultFileForUri(uri: Uri): File {
        val vaultDir = File(context.filesDir, "pdf_vault").apply { mkdirs() }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(uri.toString().toByteArray(Charsets.UTF_8))
        val hex = digest.take(12).joinToString("") { b -> "%02x".format(b) }
        return File(vaultDir, "doc_$hex.pdf")
    }

    fun hasVaultCopy(uri: Uri): Boolean {
        val f = getVaultFileForUri(uri)
        return f.exists() && f.length() > 0L
    }

    fun ensureVaultCopyAsync(uri: Uri) {
        if (uri.scheme == "file") return
        val vaultFile = getVaultFileForUri(uri)
        if (vaultFile.exists() && vaultFile.length() > 0L) return
        val key = uri.toString()
        if (!vaultCopyingUris.add(key)) return
        cleanupScope.launch {
            try {
                copySourceUriToFile(uri, vaultFile)
            } catch (_: Exception) {
            } finally {
                vaultCopyingUris.remove(key)
            }
        }
    }

    suspend fun saveUriToVault(originalBookUri: Uri, pickedSourceUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val vaultFile = getVaultFileForUri(originalBookUri)
        val ok = copySourceUriToFile(pickedSourceUri, vaultFile)
        if (ok) {
            renderMutex.withLock {
                if (activeSessionUri == originalBookUri.toString()) {
                    closeSessionLocked()
                }
            }
        }
        ok
    }

    private fun copySourceUriToFile(sourceUri: Uri, destFile: File): Boolean {
        return try {
            destFile.parentFile?.mkdirs()
            val tmpFile = File(destFile.parentFile, "${destFile.name}.tmp")
            val inputStream: InputStream? = if (sourceUri.scheme == "file") {
                sourceUri.path?.let { File(it).takeIf { f -> f.exists() }?.inputStream() }
            } else {
                context.contentResolver.openInputStream(sourceUri)
            }
            inputStream?.use { input ->
                tmpFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return false
            if (tmpFile.exists() && tmpFile.length() > 0L) {
                if (destFile.exists()) destFile.delete()
                if (!tmpFile.renameTo(destFile)) {
                    tmpFile.copyTo(destFile, overwrite = true)
                    tmpFile.delete()
                }
                destFile.exists() && destFile.length() > 0L
            } else {
                tmpFile.delete()
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun openFileDescriptorWithFallback(uri: Uri): ParcelFileDescriptor? {
        if (uri.scheme == "file") {
            val filePath = uri.path ?: throw FileNotFoundException("Missing file path")
            val localFile = File(filePath)
            if (!localFile.exists() || localFile.length() == 0L) {
                throw FileNotFoundException("File does not exist: $filePath")
            }
            return ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
        }

        var primaryError: Throwable? = null
        try {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            if (pfd != null) {
                ensureVaultCopyAsync(uri)
                return pfd
            }
        } catch (t: Throwable) {
            primaryError = t
        }

        val vaultFile = getVaultFileForUri(uri)
        if (vaultFile.exists() && vaultFile.length() > 0L) {
            return ParcelFileDescriptor.open(vaultFile, ParcelFileDescriptor.MODE_READ_ONLY)
        }

        if (primaryError != null) throw primaryError
        return null
    }

    fun openBookInputStream(uri: Uri): InputStream? = openInputStreamWithFallback(uri)

    private fun openInputStreamWithFallback(uri: Uri): InputStream? {
        if (uri.scheme == "file") {
            val filePath = uri.path ?: return null
            val localFile = File(filePath)
            return if (localFile.exists() && localFile.length() > 0L) localFile.inputStream() else null
        }

        try {
            val stream = context.contentResolver.openInputStream(uri)
            if (stream != null) {
                ensureVaultCopyAsync(uri)
                return stream
            }
        } catch (_: Throwable) {
        }

        val vaultFile = getVaultFileForUri(uri)
        if (vaultFile.exists() && vaultFile.length() > 0L) {
            return vaultFile.inputStream()
        }
        return null
    }

    private fun getOrOpenRendererLocked(uri: Uri): PdfRenderer? {
        val uriKey = uri.toString()
        val existing = activeRenderer
        if (activeSessionUri == uriKey && existing != null) {
            return existing
        }
        closeSessionLocked()
        val pfd = openFileDescriptorWithFallback(uri) ?: return null
        return try {
            val renderer = PdfRenderer(pfd)
            activeSessionUri = uriKey
            activePfd = pfd
            activeRenderer = renderer
            renderer
        } catch (t: Throwable) {
            try {
                pfd.close()
            } catch (_: Exception) {
            }
            throw t
        }
    }

    private fun closeSessionLocked() {
        try {
            activeRenderer?.close()
        } catch (_: Exception) {
        }
        try {
            activePfd?.close()
        } catch (_: Exception) {
        }
        activeRenderer = null
        activePfd = null
        activeSessionUri = null
    }

    fun closeSessionAsync(uri: Uri? = null) {
        cleanupScope.launch {
            renderMutex.withLock {
                if (uri == null || activeSessionUri == uri.toString()) {
                    closeSessionLocked()
                }
            }
        }
    }

    suspend fun inspectPdf(uri: Uri): PdfOpenResult = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            try {
                val renderer = getOrOpenRendererLocked(uri)
                    ?: return@withContext PdfOpenResult.Failure(PdfErrorReason.FILE_NOT_FOUND)
                val count = renderer.pageCount
                if (count <= 0) {
                    closeSessionLocked()
                    PdfOpenResult.Failure(PdfErrorReason.CORRUPTED_OR_ENCRYPTED)
                } else {
                    PdfOpenResult.Success(count)
                }
            } catch (_: SecurityException) {
                closeSessionLocked()
                PdfOpenResult.Failure(PdfErrorReason.PERMISSION_DENIED)
            } catch (_: FileNotFoundException) {
                closeSessionLocked()
                PdfOpenResult.Failure(PdfErrorReason.FILE_NOT_FOUND)
            } catch (_: Exception) {
                closeSessionLocked()
                PdfOpenResult.Failure(PdfErrorReason.CORRUPTED_OR_ENCRYPTED)
            }
        }
    }

    suspend fun getPageCount(uri: Uri): Int {
        return when (val res = inspectPdf(uri)) {
            is PdfOpenResult.Success -> res.pageCount
            is PdfOpenResult.Failure -> 0
        }
    }

    fun getCachedPageBitmap(
        uri: Uri,
        pageIndex: Int,
        targetWidthPx: Int = PdfRenderQuality.DEFAULT_BASE_WIDTH_PX,
        autoCrop: Boolean = true,
        splitDoubleHalf: Int? = null
    ): Bitmap? {
        val key = "$uri|$pageIndex|$targetWidthPx|$autoCrop|$splitDoubleHalf"
        val bmp = pageBitmapCache.get(key)
        return if (bmp != null && !bmp.isRecycled) bmp else null
    }

    suspend fun renderPageBitmap(
        uri: Uri,
        pageIndex: Int,
        targetWidthPx: Int = PdfRenderQuality.DEFAULT_BASE_WIDTH_PX,
        autoCrop: Boolean = true,
        splitDoubleHalf: Int? = null // 0 = Right half (first in RTL), 1 = Left half
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "$uri|$pageIndex|$targetWidthPx|$autoCrop|$splitDoubleHalf"
        pageBitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }

        renderMutex.withLock {
            pageBitmapCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return@withLock cached
            }

            try {
                val renderer = getOrOpenRendererLocked(uri) ?: return@withLock null
                if (pageIndex !in 0 until renderer.pageCount) return@withLock null

                val page = renderer.openPage(pageIndex)
                val aspect = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                val renderWidth = targetWidthPx.coerceIn(200, PdfRenderQuality.MAX_ZOOM_RENDER_WIDTH_PX)
                val renderHeight = (renderWidth * aspect).toInt().coerceIn(200, 4400)

                val rawBitmap = Bitmap.createBitmap(renderWidth, renderHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(rawBitmap)
                canvas.drawColor(Color.WHITE)
                page.render(rawBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()

                var resultBitmap = rawBitmap

                if (splitDoubleHalf != null) {
                    val halfW = resultBitmap.width / 2
                    val startX = if (splitDoubleHalf == 0) halfW else 0
                    val croppedHalf = Bitmap.createBitmap(
                        resultBitmap,
                        startX,
                        0,
                        halfW.coerceAtLeast(1),
                        resultBitmap.height
                    )
                    if (croppedHalf !== resultBitmap) {
                        resultBitmap.recycle()
                        resultBitmap = croppedHalf
                    }
                }

                if (autoCrop) {
                    val bounds = detectNonWhiteBoundsFast(resultBitmap)
                    if (bounds != null && bounds.width() > 30 && bounds.height() > 30) {
                        val cropped = Bitmap.createBitmap(
                            resultBitmap,
                            bounds.left,
                            bounds.top,
                            bounds.width(),
                            bounds.height()
                        )
                        if (cropped !== resultBitmap) {
                            resultBitmap.recycle()
                            resultBitmap = cropped
                        }
                    }
                }

                resultBitmap.prepareToDraw()
                pageBitmapCache.put(cacheKey, resultBitmap)
                resultBitmap
            } catch (_: Exception) {
                closeSessionLocked()
                null
            }
        }
    }

    suspend fun renderThumbnailBitmap(uri: Uri, pageIndex: Int): Bitmap? = withContext(Dispatchers.IO) {
        val thumbKey = "$uri|thumb|$pageIndex"
        thumbnailCache.get(thumbKey)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }
        renderMutex.withLock {
            thumbnailCache.get(thumbKey)?.let { cached ->
                if (!cached.isRecycled) return@withLock cached
            }
            try {
                val renderer = getOrOpenRendererLocked(uri) ?: return@withLock null
                if (pageIndex !in 0 until renderer.pageCount) return@withLock null
                val page = renderer.openPage(pageIndex)
                val aspect = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                val w = 220
                val h = (w * aspect).toInt().coerceIn(160, 380)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                Canvas(bmp).drawColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                bmp.prepareToDraw()
                thumbnailCache.put(thumbKey, bmp)
                bmp
            } catch (_: Exception) {
                closeSessionLocked()
                null
            }
        }
    }

    fun getCoverFileForUri(uriString: String): File {
        val coversDir = File(context.filesDir, "book_covers").apply { mkdirs() }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(uriString.toByteArray(Charsets.UTF_8))
        val hex = digest.take(12).joinToString("") { "%02x".format(it) }
        return File(coversDir, "cov_$hex.jpg")
    }

    fun getCachedBookCoverBitmap(uriString: String): Bitmap? {
        val bmp = coverMemoryCache.get(uriString)
        return if (bmp != null && !bmp.isRecycled) bmp else null
    }

    fun getDiskCoverBitmapSync(uriString: String): Bitmap? {
        getCachedBookCoverBitmap(uriString)?.let { return it }
        val file = getCoverFileForUri(uriString)
        if (!file.exists() || file.length() <= 0L) return null
        return try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.also { bmp ->
                bmp.prepareToDraw()
                coverMemoryCache.put(uriString, bmp)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadOrGenerateBookCover(uriString: String): Bitmap? = withContext(Dispatchers.IO) {
        if (uriString.isBlank()) return@withContext null
        getCachedBookCoverBitmap(uriString)?.let { return@withContext it }

        val coverFile = getCoverFileForUri(uriString)
        if (coverFile.exists() && coverFile.length() > 0L) {
            getDiskCoverBitmapSync(uriString)?.let { return@withContext it }
        }
        if (uriString in failedCoverUris) return@withContext null

        coverSemaphore.withPermit {
            getCachedBookCoverBitmap(uriString)?.let { return@withPermit it }
            if (coverFile.exists() && coverFile.length() > 0L) {
                getDiskCoverBitmapSync(uriString)?.let { return@withPermit it }
            }

            renderMutex.withLock {
                getCachedBookCoverBitmap(uriString)?.let { return@withLock it }
                try {
                    val uri = Uri.parse(uriString)
                    val renderer = getOrOpenRendererLocked(uri) ?: run {
                        failedCoverUris.add(uriString)
                        return@withLock null
                    }
                    if (renderer.pageCount <= 0) {
                        failedCoverUris.add(uriString)
                        return@withLock null
                    }
                    val page = renderer.openPage(0)
                    val aspect = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                    val w = 240
                    val h = (w * aspect).toInt().coerceIn(220, 400)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    Canvas(bmp).drawColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()

                    // Save compact JPEG on disk so future Library openings never need PdfRenderer
                    val tmpFile = File(coverFile.parentFile, "${coverFile.name}.tmp")
                    tmpFile.outputStream().use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    }
                    if (coverFile.exists()) coverFile.delete()
                    if (!tmpFile.renameTo(coverFile)) {
                        tmpFile.copyTo(coverFile, overwrite = true)
                        tmpFile.delete()
                    }
                    bmp.prepareToDraw()
                    coverMemoryCache.put(uriString, bmp)
                    bmp
                } catch (_: Exception) {
                    failedCoverUris.add(uriString)
                    closeSessionLocked()
                    null
                }
            }
        }
    }

    internal fun detectNonWhiteBoundsFast(bitmap: Bitmap): Rect? {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return null
        val step = (minOf(w, h) / 140).coerceAtLeast(2)
        // Allocate a single row buffer (~8 KB) instead of the entire frame (15-35 MB)
        val rowPixels = IntArray(w)

        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0
        var found = false

        var y = 0
        while (y < h) {
            bitmap.getPixels(rowPixels, 0, w, 0, y, w, 1)
            var x = 0
            while (x < w) {
                val pixel = rowPixels[x]
                val r = (pixel ushr 16) and 0xFF
                val g = (pixel ushr 8) and 0xFF
                val b = pixel and 0xFF
                if (r < 242 || g < 242 || b < 242) {
                    found = true
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
                x += step
            }
            y += step
        }

        if (!found) return null
        val pad = (minOf(w, h) * 0.025f).toInt().coerceAtLeast(12)
        val left = (minX - pad).coerceAtLeast(0)
        val top = (minY - pad).coerceAtLeast(0)
        val right = (maxX + pad).coerceAtMost(w)
        val bottom = (maxY + pad).coerceAtMost(h)
        return Rect(left, top, right, bottom)
    }

    fun buildThemeColorFilter(mode: ReaderThemeMode): ColorMatrixColorFilter? {
        return when (mode) {
            ReaderThemeMode.ORIGINAL -> {
                // Gentle crisp contrast boost darkens thin antialiased font stems while keeping white paper pure
                val crispLight = ColorMatrix(
                    floatArrayOf(
                        1.14f, 0f, 0f, 0f, -16f,
                        0f, 1.14f, 0f, 0f, -16f,
                        0f, 0f, 1.14f, 0f, -16f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                ColorMatrixColorFilter(crispLight)
            }
            ReaderThemeMode.DARK -> {
                // Comfortable slate-dark paper (#141C18) with crisp warm off-white glyph stems
                val slateDark = ColorMatrix(
                    floatArrayOf(
                        0.32f, -0.64f, -0.64f, 0f, 265f,
                        -0.64f, 0.32f, -0.64f, 0f, 272f,
                        -0.64f, -0.64f, 0.32f, 0f, 268f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                ColorMatrixColorFilter(slateDark)
            }
            ReaderThemeMode.AMOLED -> {
                // Hue-preserving luminance inversion with crisp glyph contrast:
                // White paper (#FFFFFF) still maps cleanly to True Black (#000000),
                // antialiased text stems map noticeably brighter & sharper while images retain hues.
                val smartDark = ColorMatrix(
                    floatArrayOf(
                        0.3666f, -0.7333f, -0.7333f, 0f, 280.5f,
                        -0.7333f, 0.3666f, -0.7333f, 0f, 280.5f,
                        -0.7333f, -0.7333f, 0.3666f, 0f, 280.5f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                ColorMatrixColorFilter(smartDark)
            }
            ReaderThemeMode.SEPIA -> {
                val sepia = ColorMatrix(
                    floatArrayOf(
                        1.04f, 0f, 0f, 0f, -10f,
                        0f, 0.98f, 0f, 0f, -14f,
                        0f, 0f, 0.85f, 0f, -20f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                ColorMatrixColorFilter(sepia)
            }
        }
    }

    suspend fun extractPageText(uri: Uri, pageIndex: Int): String = withContext(Dispatchers.IO) {
        val textKey = "$uri|$pageIndex"
        pageTextCache.get(textKey)?.let { return@withContext it }
        try {
            val extracted = openInputStreamWithFallback(uri)?.use { input ->
                PDDocument.load(input).use { doc ->
                    if (pageIndex in 0 until doc.numberOfPages) {
                        val stripper = PDFTextStripper().apply {
                            startPage = pageIndex + 1
                            endPage = pageIndex + 1
                            sortByPosition = true
                        }
                        stripper.getText(doc).trim()
                    } else ""
                }
            } ?: ""
            if (extracted.isNotBlank()) {
                pageTextCache.put(textKey, extracted)
            }
            extracted
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun extractPageTextWithOcrFallback(
        uri: Uri,
        pageIndex: Int
    ): PageTextExtractionResult = withContext(Dispatchers.IO) {
        val textKey = "$uri|$pageIndex"
        pageTextCache.get(textKey)?.let { cached ->
            if (cached.isNotBlank()) {
                return@withContext PageTextExtractionResult(
                    text = cached,
                    usedOcr = ocrTextKeySet.contains(textKey)
                )
            }
        }

        val embeddedText = extractPageText(uri, pageIndex)
        if (embeddedText.isNotBlank()) {
            return@withContext PageTextExtractionResult(text = embeddedText, usedOcr = false)
        }

        val pageBmp = renderPageBitmap(
            uri = uri,
            pageIndex = pageIndex,
            targetWidthPx = 1400,
            autoCrop = false,
            splitDoubleHalf = null
        ) ?: return@withContext PageTextExtractionResult(text = "", usedOcr = false)

        val ocrText = recognizeBitmapTextOffline(pageBmp)
        if (ocrText.isNotBlank()) {
            pageTextCache.put(textKey, ocrText)
            ocrTextKeySet.add(textKey)
        }
        PageTextExtractionResult(text = ocrText, usedOcr = ocrText.isNotBlank())
    }

    private suspend fun recognizeBitmapTextOffline(bitmap: Bitmap): String {
        if (bitmap.isRecycled) return ""
        return suspendCancellableCoroutine { cont ->
            try {
                val image = InputImage.fromBitmap(bitmap, 0)
                textRecognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        if (cont.isActive) {
                            cont.resume(visionText.text.trim())
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) {
                            cont.resume("")
                        }
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) {
                            cont.resume("")
                        }
                    }
            } catch (_: Exception) {
                if (cont.isActive) {
                    cont.resume("")
                }
            }
        }
    }

    suspend fun extractEmbeddedToc(uri: Uri): List<EmbeddedTocItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<EmbeddedTocItem>()
        try {
            openInputStreamWithFallback(uri)?.use { input ->
                PDDocument.load(input).use { doc ->
                    val outline = doc.documentCatalog?.documentOutline ?: return@use
                    var child: PDOutlineItem? = outline.firstChild
                    while (child != null) {
                        collectOutlineRecursive(doc, child, 0, result)
                        child = child.nextSibling
                    }
                }
            }
        } catch (_: Exception) {
        }
        result
    }

    private fun collectOutlineRecursive(
        doc: PDDocument,
        item: PDOutlineItem,
        level: Int,
        out: MutableList<EmbeddedTocItem>
    ) {
        val title = item.title?.trim().orEmpty()
        if (title.isNotEmpty()) {
            val destPage = try {
                item.findDestinationPage(doc)
            } catch (_: Exception) {
                null
            }
            val index = if (destPage != null) doc.pages.indexOf(destPage).coerceAtLeast(0) else 0
            out.add(EmbeddedTocItem(title = title, pageIndex = index, level = level))
        }
        var sub: PDOutlineItem? = item.firstChild
        while (sub != null) {
            collectOutlineRecursive(doc, sub, level + 1, out)
            sub = sub.nextSibling
        }
    }

    suspend fun searchTextInPdf(uri: Uri, query: String): List<PdfSearchHit> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            val hits = mutableListOf<PdfSearchHit>()
            try {
                openInputStreamWithFallback(uri)?.use { input ->
                    PDDocument.load(input).use { doc ->
                        val stripper = PDFTextStripper()
                        for (i in 0 until doc.numberOfPages) {
                            stripper.startPage = i + 1
                            stripper.endPage = i + 1
                            val pageText = stripper.getText(doc)
                            pageTextCache.put("$uri|$i", pageText.trim())
                            val idx = pageText.indexOf(query, ignoreCase = true)
                            if (idx >= 0) {
                                val start = (idx - 35).coerceAtLeast(0)
                                val end = (idx + query.length + 55).coerceAtMost(pageText.length)
                                val snippet = pageText.substring(start, end).replace('\n', ' ').trim()
                                hits.add(PdfSearchHit(pageIndex = i, snippet = snippet))
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
            hits
        }

    fun buildBionicAnnotatedString(text: String): AnnotatedString {
        return buildAnnotatedString {
            var i = 0
            while (i < text.length) {
                val ch = text[i]
                if (ch.isLetterOrDigit()) {
                    val start = i
                    while (i < text.length && text[i].isLetterOrDigit()) {
                        i++
                    }
                    val word = text.substring(start, i)
                    val boldCount = when {
                        word.length <= 2 -> 1
                        word.length <= 5 -> 2
                        else -> (word.length * 0.45f).toInt().coerceIn(2, 4)
                    }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(word.substring(0, boldCount))
                    }
                    if (boldCount < word.length) {
                        append(word.substring(boldCount))
                    }
                } else {
                    append(ch)
                    i++
                }
            }
        }
    }

    suspend fun extractChapterPdf(
        sourceUri: Uri,
        pageIndices: List<Int>,
        outputUri: Uri?,
        fallbackName: String
    ): File? = withContext(Dispatchers.IO) {
        if (pageIndices.isEmpty()) return@withContext null
        try {
            val outDoc = PDDocument()
            openInputStreamWithFallback(sourceUri)?.use { input ->
                PDDocument.load(input).use { srcDoc ->
                    for (idx in pageIndices) {
                        if (idx in 0 until srcDoc.numberOfPages) {
                            outDoc.importPage(srcDoc.getPage(idx))
                        }
                    }
                    val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
                    val localFile = File(exportsDir, fallbackName)
                    outDoc.save(localFile)
                    outDoc.close()

                    if (outputUri != null) {
                        context.contentResolver.openOutputStream(outputUri, "wt")?.use { out ->
                            localFile.inputStream().use { it.copyTo(out) }
                        }
                    }
                    return@withContext localFile
                }
            }
            outDoc.close()
            null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun exportFlattenedPdf(
        sourceUri: Uri,
        pageOrder: List<Int>,
        deletedPages: Set<Int>,
        insertedPages: List<InsertedPageEntity>,
        highlights: List<HighlightEntity>,
        stickyNotes: List<StickyNoteEntity>,
        inkStrokes: List<InkStrokeEntity>,
        outputUri: Uri?,
        fallbackName: String
    ): File? = withContext(Dispatchers.IO) {
        val arabicTypeface: Typeface = try {
            ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }

        try {
            val outDoc = PDDocument()
            openInputStreamWithFallback(sourceUri)?.use { input ->
                PDDocument.load(input).use { srcDoc ->
                    val effectiveOrder = if (pageOrder.isNotEmpty()) {
                        pageOrder.filter { it !in deletedPages && it in 0 until srcDoc.numberOfPages }
                    } else {
                        (0 until srcDoc.numberOfPages).filter { it !in deletedPages }
                    }

                    for (origIdx in effectiveOrder) {
                        val imported = outDoc.importPage(srcDoc.getPage(origIdx))
                        val box = imported.mediaBox ?: PDRectangle.A4
                        val pageW = box.width
                        val pageH = box.height

                        val pageHighlights = highlights.filter { it.pageIndex == origIdx }
                        val pageStrokes = inkStrokes.filter { it.pageIndex == origIdx }
                        val pageNotes = stickyNotes.filter { it.pageIndex == origIdx }

                        if (pageHighlights.isNotEmpty() || pageStrokes.isNotEmpty() || pageNotes.isNotEmpty()) {
                            PDPageContentStream(
                                outDoc,
                                imported,
                                PDPageContentStream.AppendMode.APPEND,
                                true,
                                true
                            ).use { cs ->
                                // Bake semantic highlights
                                for (hl in pageHighlights) {
                                    val hex = HighlightCategory.entries.find { it.name == hl.category }?.colorHex ?: 0xFFFACC15
                                    val r = ((hex shr 16) and 0xFF).toInt()
                                    val g = ((hex shr 8) and 0xFF).toInt()
                                    val b = (hex and 0xFF).toInt()
                                    cs.setNonStrokingColor(r, g, b)
                                    val x = hl.rectLeft * pageW
                                    val h = (hl.rectBottom - hl.rectTop).coerceAtLeast(0.02f) * pageH
                                    val y = pageH - (hl.rectBottom * pageH)
                                    val w = (hl.rectRight - hl.rectLeft).coerceAtLeast(0.05f) * pageW
                                    cs.addRect(x, y, w, h)
                                    cs.fill()
                                }

                                // Bake ink strokes
                                for (stroke in pageStrokes) {
                                    val pts = SmartShapeSnap.decodePoints(stroke.pointsJson)
                                    if (pts.size >= 2) {
                                        val r = ((stroke.colorArgb shr 16) and 0xFF).toInt()
                                        val g = ((stroke.colorArgb shr 8) and 0xFF).toInt()
                                        val b = (stroke.colorArgb and 0xFF).toInt()
                                        cs.setStrokingColor(r, g, b)
                                        cs.setLineWidth(stroke.strokeWidth.coerceIn(1f, 12f))
                                        cs.moveTo(pts.first().x * pageW, pageH - pts.first().y * pageH)
                                        for (p in pts.drop(1)) {
                                            cs.lineTo(p.x * pageW, pageH - p.y * pageH)
                                        }
                                        cs.stroke()
                                    }
                                }

                                // Bake Arabic + English note cards via Android StaticLayout bitmap overlay
                                for (note in pageNotes) {
                                    val noteBmp = renderNoteBadgeBitmap(note, arabicTypeface)
                                    val pdNoteImage = LosslessFactory.createFromImage(outDoc, noteBmp)
                                    val drawW = (pageW * 0.34f).coerceIn(120f, 220f)
                                    val drawH = drawW * (noteBmp.height.toFloat() / noteBmp.width.toFloat().coerceAtLeast(1f))
                                    val nx = (note.xFraction * pageW).coerceIn(12f, (pageW - drawW - 12f).coerceAtLeast(12f))
                                    val ny = (pageH - (note.yFraction * pageH) - drawH).coerceIn(12f, (pageH - drawH - 12f).coerceAtLeast(12f))
                                    cs.drawImage(pdNoteImage, nx, ny, drawW, drawH)
                                    noteBmp.recycle()
                                }
                            }
                        }

                        // Append any inserted blank/lined note pages right after this page (including Arabic notesText)
                        val attachedPages = insertedPages.filter { it.afterOriginalPageIndex == origIdx }
                        for (ins in attachedPages) {
                            val newPage = PDPage(PDRectangle.A4)
                            outDoc.addPage(newPage)
                            PDPageContentStream(outDoc, newPage).use { cs ->
                                if (ins.style == InsertedPageStyle.LINED.name) {
                                    cs.setStrokingColor(200, 210, 205)
                                    cs.setLineWidth(0.75f)
                                    var y = 780f
                                    while (y >= 60f) {
                                        cs.moveTo(45f, y)
                                        cs.lineTo(550f, y)
                                        cs.stroke()
                                        y -= 28f
                                    }
                                }
                                if (ins.notesText.isNotBlank()) {
                                    val pageTextBmp = renderInsertedPageTextBitmap(ins.notesText, arabicTypeface)
                                    val pdTextImg = LosslessFactory.createFromImage(outDoc, pageTextBmp)
                                    cs.drawImage(pdTextImg, 36f, 48f, PDRectangle.A4.width - 72f, PDRectangle.A4.height - 96f)
                                    pageTextBmp.recycle()
                                }
                            }
                        }
                    }

                    val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
                    val localFile = File(exportsDir, fallbackName)
                    outDoc.save(localFile)
                    outDoc.close()

                    if (outputUri != null) {
                        context.contentResolver.openOutputStream(outputUri, "wt")?.use { out ->
                            localFile.inputStream().use { it.copyTo(out) }
                        }
                    }
                    return@withContext localFile
                }
            }
            outDoc.close()
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun renderNoteBadgeBitmap(note: StickyNoteEntity, typeface: Typeface): Bitmap {
        val width = 480
        val pad = 22
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            this.typeface = typeface
        }
        val content = note.markdownContent.ifBlank { "ملاحظة" }
        val layout = StaticLayout.Builder.obtain(content, 0, content.length, paint, width - pad * 2)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .build()
        val height = (layout.height + pad * 2).coerceIn(84, 520)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (note.isFreeTextBox) Color.argb(210, 14, 24, 20) else Color.argb(240, 16, 48, 36)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 185, 129)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val rect = RectF(2f, 2f, width - 2f, height - 2f)
        canvas.drawRoundRect(rect, 20f, 20f, bgPaint)
        canvas.drawRoundRect(rect, 20f, 20f, borderPaint)
        canvas.save()
        canvas.translate(pad.toFloat(), pad.toFloat())
        layout.draw(canvas)
        canvas.restore()
        return bmp
    }

    private fun renderInsertedPageTextBitmap(text: String, typeface: Typeface): Bitmap {
        val width = 960
        val height = 1360
        val pad = 32
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 26, 24)
            textSize = 34f
            this.typeface = typeface
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width - pad * 2)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(8f, 1.25f)
            .build()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.TRANSPARENT)
        canvas.save()
        canvas.translate(pad.toFloat(), pad.toFloat())
        layout.draw(canvas)
        canvas.restore()
        return bmp
    }
}
