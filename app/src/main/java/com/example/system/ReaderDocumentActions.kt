package com.example.system

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.pdf.PdfEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReaderDocumentActions {

    const val HIGH_RES_EXPORT_WIDTH_PX = 2400

    fun sanitizeExportFileName(title: String, suffix: String, extension: String): String {
        val base = title.trim()
            .replace(Regex("[^\\p{L}\\p{N}_\\-]+"), "_")
            .trim('_')
            .take(48)
            .ifBlank { "almaktaba_doc" }
        val cleanSuffix = suffix.trim()
            .replace(Regex("[^\\p{L}\\p{N}_\\-]+"), "_")
            .trim('_')
        val cleanExt = extension.trim().trimStart('.').ifBlank { "bin" }
        return if (cleanSuffix.isNotEmpty()) {
            "${base}_${cleanSuffix}.$cleanExt"
        } else {
            "$base.$cleanExt"
        }
    }

    private fun shareCacheDir(context: Context): File {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        // Keep share cache lean by removing stale files older than 2 hours
        val cutoffMs = System.currentTimeMillis() - (2 * 60 * 60 * 1000L)
        dir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoffMs) {
                file.delete()
            }
        }
        return dir
    }

    fun copyTextToClipboard(context: Context, label: String, text: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        manager.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareTextViaSystemChooser(
        context: Context,
        text: String,
        subject: String,
        chooserTitle: String
    ) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareFileViaSystemChooser(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    suspend fun exportPageToSharePngFile(
        context: Context,
        pdfEngine: PdfEngine,
        bookUri: Uri,
        pageIndex: Int,
        title: String,
        autoCrop: Boolean
    ): File? = withContext(Dispatchers.IO) {
        val bmp = pdfEngine.renderPageBitmap(
            uri = bookUri,
            pageIndex = pageIndex,
            targetWidthPx = HIGH_RES_EXPORT_WIDTH_PX,
            autoCrop = autoCrop,
            splitDoubleHalf = null
        ) ?: return@withContext null

        val fileName = sanitizeExportFileName(title, "p${pageIndex + 1}", "png")
        val outFile = File(shareCacheDir(context), fileName)
        return@withContext try {
            outFile.outputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (outFile.exists() && outFile.length() > 0L) outFile else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun exportPagePngToOutputUri(
        context: Context,
        pdfEngine: PdfEngine,
        bookUri: Uri,
        pageIndex: Int,
        autoCrop: Boolean,
        outputUri: Uri
    ): Boolean = withContext(Dispatchers.IO) {
        val bmp = pdfEngine.renderPageBitmap(
            uri = bookUri,
            pageIndex = pageIndex,
            targetWidthPx = HIGH_RES_EXPORT_WIDTH_PX,
            autoCrop = autoCrop,
            splitDoubleHalf = null
        ) ?: return@withContext false

        return@withContext try {
            context.contentResolver.openOutputStream(outputUri, "wt")?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun preparePdfShareFile(
        context: Context,
        pdfEngine: PdfEngine,
        bookUri: Uri,
        title: String
    ): File? = withContext(Dispatchers.IO) {
        val fileName = sanitizeExportFileName(title, "", "pdf")
        val outFile = File(shareCacheDir(context), fileName)
        return@withContext try {
            pdfEngine.openBookInputStream(bookUri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            if (outFile.exists() && outFile.length() > 0L) outFile else null
        } catch (_: Exception) {
            null
        }
    }

    fun printPdfDocument(
        context: Context,
        pdfEngine: PdfEngine,
        bookUri: Uri,
        jobTitle: String
    ): Boolean {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val safeName = sanitizeExportFileName(jobTitle, "", "pdf")
        val adapter = PdfStreamPrintDocumentAdapter(
            pdfEngine = pdfEngine,
            bookUri = bookUri,
            documentName = safeName
        )
        printManager.print(jobTitle.ifBlank { "PDF Document" }, adapter, PrintAttributes.Builder().build())
        return true
    }

    private class PdfStreamPrintDocumentAdapter(
        private val pdfEngine: PdfEngine,
        private val bookUri: Uri,
        private val documentName: String
    ) : PrintDocumentAdapter() {

        private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private var writeJob: Job? = null

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback?,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(documentName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback?
        ) {
            if (destination == null) {
                callback?.onWriteFailed("Missing destination descriptor")
                return
            }
            writeJob?.cancel()
            writeJob = ioScope.launch {
                cancellationSignal?.setOnCancelListener {
                    writeJob?.cancel()
                }
                try {
                    val copied = pdfEngine.openBookInputStream(bookUri)?.use { input ->
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                if (cancellationSignal?.isCanceled == true) {
                                    return@use false
                                }
                                val read = input.read(buf)
                                if (read <= 0) break
                                out.write(buf, 0, read)
                            }
                            out.flush()
                            true
                        }
                    } ?: false

                    withContext(Dispatchers.Main) {
                        if (cancellationSignal?.isCanceled == true) {
                            callback?.onWriteCancelled()
                        } else if (copied) {
                            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                        } else {
                            callback?.onWriteFailed("Unable to read PDF source")
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        if (cancellationSignal?.isCanceled == true) {
                            callback?.onWriteCancelled()
                        } else {
                            callback?.onWriteFailed(e.message ?: "Print failed")
                        }
                    }
                }
            }
        }

        override fun onFinish() {
            writeJob?.cancel()
            super.onFinish()
        }
    }
}
