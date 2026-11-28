package com.example.ui.documents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.BookStateEntity
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PdfHistoryManagerDialog(
    historyBooks: List<BookStateEntity>,
    onOpenBook: (BookStateEntity) -> Unit,
    onRenameBook: (book: BookStateEntity, newTitle: String) -> Unit,
    onRestoreOriginalTitle: (BookStateEntity) -> Unit,
    onRemoveSingle: (BookStateEntity) -> Unit,
    onRemoveSelected: (List<String>) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var renameTarget by remember { mutableStateOf<BookStateEntity?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    val filteredBooks = remember(historyBooks, searchQuery) {
        if (searchQuery.isBlank()) historyBooks
        else {
            historyBooks.filter { book ->
                book.title.contains(searchQuery, ignoreCase = true) ||
                    book.originalTitle.contains(searchQuery, ignoreCase = true) ||
                    book.folderName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val validSelected = remember(selectedUris, historyBooks) {
        val allSet = historyBooks.map { it.uriString }.toSet()
        selectedUris.intersect(allSet)
    }

    val allFilteredSelected = filteredBooks.isNotEmpty() &&
        filteredBooks.all { it.uriString in validSelected }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(AmoledBlack.copy(alpha = 0.96f))
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            val isWide = maxWidth >= 700.dp
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(if (isWide) 24.dp else 0.dp),
                border = if (isWide) BorderStroke(1.dp, ObsidianOutline) else null,
                modifier = Modifier
                    .then(
                        if (isWide) {
                            Modifier
                                .widthIn(max = 860.dp)
                                .fillMaxWidth(0.9f)
                                .padding(vertical = 24.dp)
                        } else {
                            Modifier.fillMaxSize()
                        }
                    )
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EmeraldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = EmeraldBright
                                )
                            }
                            Column {
                                Text(
                                    text = "إدارة سجل ملفات PDF",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${historyBooks.size} ملف في السجل • تعديل العنوان أو الحذف من السجل",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_pdf_history_btn")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "إغلاق إدارة السجل")
                        }
                    }

                    HorizontalDivider(color = ObsidianOutline)

                    // Search & Bulk Selection Controls
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("ابحث بالعنوان أو المجلد...") },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldPrimary)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "مسح البحث")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = ObsidianOutline,
                                focusedContainerColor = ObsidianElevated,
                                unfocusedContainerColor = ObsidianElevated
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_search_input")
                        )

                        if (historyBooks.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedUris = if (allFilteredSelected) {
                                                selectedUris - filteredBooks.map { it.uriString }.toSet()
                                            } else {
                                                selectedUris + filteredBooks.map { it.uriString }.toSet()
                                            }
                                        }
                                        .padding(end = 8.dp)
                                ) {
                                    Checkbox(
                                        checked = allFilteredSelected,
                                        onCheckedChange = { checked ->
                                            selectedUris = if (checked) {
                                                selectedUris + filteredBooks.map { it.uriString }.toSet()
                                            } else {
                                                selectedUris - filteredBooks.map { it.uriString }.toSet()
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
                                    )
                                    Text(
                                        text = if (validSelected.isEmpty()) "تحديد الكل" else "محدد (${validSelected.size})",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (validSelected.isNotEmpty()) {
                                        Button(
                                            onClick = {
                                                onRemoveSelected(validSelected.toList())
                                                selectedUris = emptySet()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson),
                                            modifier = Modifier.testTag("delete_selected_history_btn")
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("حذف المحدد (${validSelected.size})")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { showClearAllConfirm = true },
                                        border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.45f)),
                                        modifier = Modifier.testTag("clear_all_history_btn")
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteSweep,
                                            contentDescription = null,
                                            tint = ErrorCrimson,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("مسح الكل", color = ErrorCrimson)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = ObsidianOutline)

                    if (filteredBooks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(EmeraldContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = EmeraldBright,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Text(
                                    text = if (historyBooks.isEmpty()) "سجل قارئ PDF فارغ حالياً" else "لا توجد نتائج مطابقة للبحث",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "الملفات التي تفتحها في القارئ تظهر هنا للتحكم في سجلها وأسمائها دون حذف الملفات الأصلية من الجهاز.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredBooks, key = { it.uriString }) { book ->
                                val isChecked = book.uriString in validSelected
                                HistoryBookManagementCard(
                                    book = book,
                                    isSelected = isChecked,
                                    onToggleSelect = {
                                        selectedUris = if (isChecked) {
                                            selectedUris - book.uriString
                                        } else {
                                            selectedUris + book.uriString
                                        }
                                    },
                                    onOpen = {
                                        onOpenBook(book)
                                        onDismiss()
                                    },
                                    onRenameClick = { renameTarget = book },
                                    onRestoreOriginal = { onRestoreOriginalTitle(book) },
                                    onRemoveFromHistory = {
                                        selectedUris = selectedUris - book.uriString
                                        onRemoveSingle(book)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { book ->
        val orig = book.originalTitle.ifBlank { book.title }
        RenamePdfDialog(
            initialTitle = book.title,
            originalTitle = orig,
            canRemoveFromHistory = true,
            onConfirm = { newTitle -> onRenameBook(book, newTitle) },
            onRestoreOriginal = { onRestoreOriginalTitle(book) },
            onRemoveFromHistory = { onRemoveSingle(book) },
            onDismiss = { renameTarget = null }
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            containerColor = ObsidianSurface,
            title = { Text("مسح سجل القارئ بالكامل؟") },
            text = {
                Text("سيتم إزالة جميع الملفات من قائمة السجل فقط، مع بقاء ملفات PDF الأصلية وملاحظاتك محفوظة على جهازك.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                        selectedUris = emptySet()
                        showClearAllConfirm = false
                    }
                ) {
                    Text("مسح السجل", color = ErrorCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun HistoryBookManagementCard(
    book: BookStateEntity,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onOpen: () -> Unit,
    onRenameClick: () -> Unit,
    onRestoreOriginal: () -> Unit,
    onRemoveFromHistory: () -> Unit
) {
    val orig = book.originalTitle.ifBlank { book.title }
    val isRenamed = orig != book.title
    val progress = if (book.totalPages > 0) {
        ((book.currentPage + 1).toFloat() / book.totalPages.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val dateStr = remember(book.lastOpenedAt) {
        SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(book.lastOpenedAt))
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) EmeraldContainer.copy(alpha = 0.25f) else ObsidianElevated
        ),
        border = BorderStroke(
            1.dp,
            if (isSelected) EmeraldPrimary else ObsidianOutline
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianSurfaceVariant)
                        .clickable { onOpen() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = EmeraldBright
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpen() }
                ) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (book.folderName.isNotBlank()) {
                            Text(
                                text = book.folderName,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (book.totalPages > 0) {
                            Text(
                                text = "ص ${book.currentPage + 1}/${book.totalPages}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright
                            )
                        }
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (progress > 0f) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = EmeraldPrimary,
                    trackColor = ObsidianOutline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onOpen,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = EmeraldContainer,
                        contentColor = EmeraldBright
                    ),
                    modifier = Modifier.height(40.dp)
                ) {
                    Text("فتح")
                }

                OutlinedButton(
                    onClick = onRenameClick,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.height(40.dp)
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إعادة تسمية")
                }

                if (isRenamed) {
                    OutlinedButton(
                        onClick = onRestoreOriginal,
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(
                            Icons.Filled.Restore,
                            contentDescription = null,
                            tint = EmeraldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("افتراضي", color = EmeraldBright)
                    }
                }

                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = onRemoveFromHistory,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف من السجل",
                        tint = ErrorCrimson
                    )
                }
            }
        }
    }
}
