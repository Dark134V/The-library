package com.example.system

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.BookStateEntity
import com.example.pdf.PdfEngine
import java.security.MessageDigest

object BookShortcutsManager {
    const val ACTION_OPEN_BOOK_SHORTCUT = "com.example.action.OPEN_BOOK_SHORTCUT"
    const val EXTRA_BOOK_URI = "extra_book_uri"
    const val EXTRA_BOOK_TITLE = "extra_book_title"
    const val EXTRA_BOOK_FOLDER = "extra_book_folder"

    fun syncRecentBookShortcuts(
        context: Context,
        recentBooks: List<BookStateEntity>,
        pdfEngine: PdfEngine? = null
    ) {
        try {
            val maxCount = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context)
                .coerceIn(1, 3)
            val topBooks = recentBooks
                .filter { it.inHistory && it.uriString.isNotBlank() }
                .take(maxCount)

            val shortcuts = topBooks.mapIndexed { idx, book ->
                val shortId = buildShortcutId(book.uriString)
                val title = book.title.ifBlank { "PDF" }.take(28)
                val longTitle = book.title.ifBlank { "PDF" }.take(64)
                val intent = Intent(context, MainActivity::class.java).apply {
                    action = ACTION_OPEN_BOOK_SHORTCUT
                    putExtra(EXTRA_BOOK_URI, book.uriString)
                    putExtra(EXTRA_BOOK_TITLE, book.title)
                    putExtra(EXTRA_BOOK_FOLDER, book.folderName)
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }

                val coverBmp = pdfEngine?.getDiskCoverBitmapSync(book.uriString)
                val icon = if (coverBmp != null && !coverBmp.isRecycled) {
                    IconCompat.createWithBitmap(coverBmp)
                } else {
                    IconCompat.createWithResource(context, R.mipmap.ic_launcher)
                }

                ShortcutInfoCompat.Builder(context, shortId)
                    .setShortLabel(title)
                    .setLongLabel(longTitle)
                    .setIcon(icon)
                    .setRank(idx)
                    .setIntent(intent)
                    .build()
            }

            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        } catch (_: Exception) {
        }
    }

    internal fun buildShortcutId(uriString: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(uriString.toByteArray(Charsets.UTF_8))
        val hex = digest.take(10).joinToString("") { "%02x".format(it) }
        return "book_$hex"
    }
}
