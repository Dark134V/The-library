package com.example.ui.documents

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppDesignStyle
import com.example.data.local.AppThemeMode
import com.example.data.local.BookStateEntity
import com.example.data.saf.SafBookShelf
import com.example.data.saf.SafDocumentItem
import com.example.ui.theme.ActiveAppTheme
import com.example.ui.theme.AdaptiveWindowSpec
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassGlowBorder
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGoldAccent
import com.example.ui.theme.WarmGoldContainer
import com.example.ui.theme.appStrings
import com.example.ui.theme.editorialHairlineBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DocumentsShelfScreen(
    viewModel: LibraryViewModel,
    onOpenPdf: (uriString: String, title: String, folderName: String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var renamePdfTarget by remember { mutableStateOf<PdfRenameTarget?>(null) }
    var showHistoryManager by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var useGridViewInWarm by remember { mutableStateOf(true) }

    val designStyle = ActiveAppTheme.currentDesignStyle
    val isGlass = designStyle == AppDesignStyle.MIDNIGHT_GLASS
    val strings = appStrings()

    val linkFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) viewModel.linkFolder(uri)
    }

    val backupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) viewModel.setBackupFolder(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) viewModel.restoreBackup(uri)
    }

    val openSinglePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.openSinglePdf(uri) { durableUri, title, folder ->
                onOpenPdf(durableUri, title, folder)
            }
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val windowSpec = AdaptiveWindowSpec.fromDimensions(maxWidth, maxHeight)
        val warmGridCols = when {
            !useGridViewInWarm -> 1
            windowSpec.isTwoPane && maxWidth >= 1060.dp -> 3
            else -> 2
        }

        if (windowSpec.isTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Tablet Start Control Pane
                LazyColumn(
                    modifier = Modifier
                        .width(332.dp)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        MidnightGlassLibraryHeader(
                            dailyStreakDays = state.dailyStreakDays,
                            hasBackupConfigured = state.backupTreeUri != null || state.lastBackupTimeMs != null,
                            onOpenBackup = { showBackupDialog = true },
                            onRefresh = { viewModel.refreshShelves() },
                            onOpenSettings = onOpenSettings
                        )
                    }
                    item {
                        DocumentsSearchField(
                            query = state.searchQuery,
                            isGlass = isGlass,
                            onQueryChange = viewModel::updateSearchQuery
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { linkFolderLauncher.launch(null) },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("link_pdf_folder_btn")
                            ) {
                                Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.linkFolder, maxLines = 1)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { openSinglePdfLauncher.launch(arrayOf("application/pdf")) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = ObsidianSurfaceVariant,
                                        contentColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_single_pdf_btn")
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.openPdf, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                FilledTonalButton(
                                    onClick = { showHistoryManager = true },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = ObsidianSurfaceVariant,
                                        contentColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_pdf_history_btn")
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (state.historyBooks.isNotEmpty()) "${state.historyBooks.size}" else strings.readingHistory,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    if (state.linkedFolders.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = strings.linkedFolders,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                                state.linkedFolders.forEach { folder ->
                                    LinkedFolderChip(
                                        name = folder.displayName,
                                        onUnlink = { viewModel.unlinkFolder(folder.uriString) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    item {
                        CompactBackupCard(
                            lastBackupTimeMs = state.lastBackupTimeMs,
                            onSaveManual = { viewModel.triggerManualBackup() },
                            onRestore = {
                                if (state.lastBackupTimeMs != null || state.backupTreeUri != null) {
                                    viewModel.restoreBackup(null)
                                } else {
                                    restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                }
                            }
                        )
                    }
                    item { Spacer(Modifier.height(48.dp)) }
                }

                VerticalDivider(thickness = 0.75.dp, color = ObsidianOutline.copy(alpha = 0.75f))

                // Tablet End Books Pane
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (state.recentBooks.isNotEmpty() && state.searchQuery.isBlank()) {
                        item(key = "tablet_recent", contentType = "recent_books") {
                            val topBook = state.recentBooks.first()
                            if (!isGlass) {
                                WarmFeaturedContinueCard(
                                    book = topBook,
                                    onClick = { onOpenPdf(topBook.uriString, topBook.title, topBook.folderName) },
                                    onManageHistory = { showHistoryManager = true },
                                    onRename = {
                                        renamePdfTarget = PdfRenameTarget(
                                            uriString = topBook.uriString,
                                            currentTitle = topBook.title,
                                            originalTitle = topBook.originalTitle.ifBlank { topBook.title },
                                            folderName = topBook.folderName,
                                            isInHistory = true
                                        )
                                    },
                                    onRemove = { viewModel.removeBookFromHistory(topBook.uriString) }
                                )
                            } else {
                                RecentBooksSection(
                                    recentBooks = state.recentBooks,
                                    isGlass = true,
                                    onOpenPdf = onOpenPdf,
                                    onManageHistory = { showHistoryManager = true },
                                    onClearHistory = { viewModel.clearBookHistory() },
                                    onRename = { book ->
                                        renamePdfTarget = PdfRenameTarget(
                                            uriString = book.uriString,
                                            currentTitle = book.title,
                                            originalTitle = book.originalTitle.ifBlank { book.title },
                                            folderName = book.folderName,
                                            isInHistory = true
                                        )
                                    },
                                    onRemoveFromHistory = { viewModel.removeBookFromHistory(it.uriString) }
                                )
                            }
                        }
                    }

                    if (state.isScanning && state.shelves.isEmpty()) {
                        item(key = "tablet_scanning", contentType = "scanning") {
                            Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = EmeraldPrimary)
                            }
                        }
                    }

                    if (!state.isScanning && state.shelves.isEmpty()) {
                        item(key = "tablet_empty", contentType = "empty_state") {
                            EmptyDocumentsState(
                                hasLinkedFolders = state.linkedFolders.isNotEmpty(),
                                onLinkFolder = { linkFolderLauncher.launch(null) },
                                onOpenSingleFile = { openSinglePdfLauncher.launch(arrayOf("application/pdf")) }
                            )
                        }
                    }

                    if (isGlass) {
                        items(
                            items = state.shelves,
                            key = { it.shelfId },
                            contentType = { "glass_shelf" }
                        ) { shelf ->
                            MidnightGlassHorizontalShelf(
                                shelf = shelf,
                                bookStates = state.bookStates,
                                onOpenPdf = onOpenPdf,
                                onRenameBook = { item, saved ->
                                    renamePdfTarget = buildRenameTarget(item, saved, shelf.shelfName)
                                }
                            )
                        }
                    } else {
                        state.shelves.forEach { shelf ->
                            warmShelfItems(
                                shelf = shelf,
                                bookStates = state.bookStates,
                                gridColumns = warmGridCols,
                                horizontalPadding = 0.dp,
                                onOpenPdf = onOpenPdf,
                                onRenameBook = { item, saved ->
                                    renamePdfTarget = buildRenameTarget(item, saved, shelf.shelfName)
                                }
                            )
                        }
                    }

                    item(key = "tablet_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(64.dp)) }
                }
            }
        } else {
            // PHONE LAYOUT: Dramatically distinct between Design Style 1 (Warm Editorial) & Design Style 2 (Midnight Glass)
            val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = navBottomPadding + 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isGlass) {
                    // STYLE 1: Full-Bleed Illustrated Warm Literary Hero Banner
                    item(key = "warm_hero", contentType = "hero_header") {
                        WarmEditorialHeroHeader(
                            dailyStreakDays = state.dailyStreakDays,
                            hasBackupConfigured = state.backupTreeUri != null || state.lastBackupTimeMs != null,
                            onOpenBackup = { showBackupDialog = true },
                            onRefresh = { viewModel.refreshShelves() },
                            onOpenSettings = onOpenSettings
                        )
                    }
                } else {
                    // STYLE 2: Luminous Midnight Glass Masthead
                    item(key = "glass_hero", contentType = "hero_header") {
                        Box(modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp)) {
                            MidnightGlassLibraryHeader(
                                dailyStreakDays = state.dailyStreakDays,
                                hasBackupConfigured = state.backupTreeUri != null || state.lastBackupTimeMs != null,
                                onOpenBackup = { showBackupDialog = true },
                                onRefresh = { viewModel.refreshShelves() },
                                onOpenSettings = onOpenSettings
                            )
                        }
                    }
                }

                // Style 1 Featured Deep Navy Continue Reading Hero Card directly beneath the banner
                if (!isGlass && state.recentBooks.isNotEmpty() && state.searchQuery.isBlank()) {
                    item(key = "warm_featured", contentType = "featured_continue") {
                        val topBook = state.recentBooks.first()
                        Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)) {
                            WarmFeaturedContinueCard(
                                book = topBook,
                                onClick = { onOpenPdf(topBook.uriString, topBook.title, topBook.folderName) },
                                onManageHistory = { showHistoryManager = true },
                                onRename = {
                                    renamePdfTarget = PdfRenameTarget(
                                        uriString = topBook.uriString,
                                        currentTitle = topBook.title,
                                        originalTitle = topBook.originalTitle.ifBlank { topBook.title },
                                        folderName = topBook.folderName,
                                        isInHistory = true
                                    )
                                },
                                onRemove = { viewModel.removeBookFromHistory(topBook.uriString) }
                            )
                        }
                    }
                }

                // Search Bar
                item(key = "search_bar", contentType = "search_field") {
                    Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                        DocumentsSearchField(
                            query = state.searchQuery,
                            isGlass = isGlass,
                            onQueryChange = viewModel::updateSearchQuery
                        )
                    }
                }

                // Primary Actions + Grid/List Toggle (in Style 1)
                item(key = "action_bar", contentType = "action_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { linkFolderLauncher.launch(null) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("link_pdf_folder_btn")
                        ) {
                            Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.linkFolder, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        FilledTonalButton(
                            onClick = { openSinglePdfLauncher.launch(arrayOf("application/pdf")) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ObsidianSurface,
                                contentColor = TextPrimary
                            ),
                            border = if (isGlass) BorderStroke(1.dp, GlassGlowBorder) else editorialHairlineBorder(0.7f),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("open_single_pdf_btn")
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.openPdf, maxLines = 1)
                        }

                        Surface(
                            onClick = { showHistoryManager = true },
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = if (isGlass) BorderStroke(1.dp, GlassGlowBorder) else editorialHairlineBorder(0.7f),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("open_pdf_history_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = strings.readingHistory,
                                    tint = if (state.historyBooks.isNotEmpty()) EmeraldPrimary else TextSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                                if (state.historyBooks.isNotEmpty()) {
                                    Text(
                                        text = "${state.historyBooks.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                        }

                        if (!isGlass) {
                            Surface(
                                onClick = { useGridViewInWarm = !useGridViewInWarm },
                                color = ObsidianSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = editorialHairlineBorder(0.7f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("toggle_library_grid_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (useGridViewInWarm) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                                        contentDescription = if (useGridViewInWarm) strings.listView else strings.gridView,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.linkedFolders.isNotEmpty()) {
                    item(key = "linked_folders", contentType = "linked_folders") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp)
                        ) {
                            items(
                                items = state.linkedFolders,
                                key = { it.uriString },
                                contentType = { "linked_folder_chip" }
                            ) { folder ->
                                LinkedFolderChip(
                                    name = folder.displayName,
                                    onUnlink = { viewModel.unlinkFolder(folder.uriString) }
                                )
                            }
                        }
                    }
                }

                // Style 2 Glass Recent Books Horizontal Strip
                if (isGlass && state.recentBooks.isNotEmpty() && state.searchQuery.isBlank()) {
                    item(key = "glass_recent", contentType = "recent_books") {
                        Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                            RecentBooksSection(
                                recentBooks = state.recentBooks,
                                isGlass = true,
                                onOpenPdf = onOpenPdf,
                                onManageHistory = { showHistoryManager = true },
                                onClearHistory = { viewModel.clearBookHistory() },
                                onRename = { book ->
                                    renamePdfTarget = PdfRenameTarget(
                                        uriString = book.uriString,
                                        currentTitle = book.title,
                                        originalTitle = book.originalTitle.ifBlank { book.title },
                                        folderName = book.folderName,
                                        isInHistory = true
                                    )
                                },
                                onRemoveFromHistory = { viewModel.removeBookFromHistory(it.uriString) }
                            )
                        }
                    }
                }

                if (state.isScanning && state.shelves.isEmpty()) {
                    item(key = "phone_scanning", contentType = "scanning") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = EmeraldPrimary)
                        }
                    }
                }

                if (!state.isScanning && state.shelves.isEmpty()) {
                    item(key = "phone_empty", contentType = "empty_state") {
                        Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                            EmptyDocumentsState(
                                hasLinkedFolders = state.linkedFolders.isNotEmpty(),
                                onLinkFolder = { linkFolderLauncher.launch(null) },
                                onOpenSingleFile = { openSinglePdfLauncher.launch(arrayOf("application/pdf")) }
                            )
                        }
                    }
                }

                if (isGlass) {
                    items(
                        items = state.shelves,
                        key = { it.shelfId },
                        contentType = { "glass_shelf" }
                    ) { shelf ->
                        Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                            MidnightGlassHorizontalShelf(
                                shelf = shelf,
                                bookStates = state.bookStates,
                                onOpenPdf = onOpenPdf,
                                onRenameBook = { item, saved ->
                                    renamePdfTarget = buildRenameTarget(item, saved, shelf.shelfName)
                                }
                            )
                        }
                    }
                } else {
                    state.shelves.forEach { shelf ->
                        warmShelfItems(
                            shelf = shelf,
                            bookStates = state.bookStates,
                            gridColumns = warmGridCols,
                            horizontalPadding = 18.dp,
                            onOpenPdf = onOpenPdf,
                            onRenameBook = { item, saved ->
                                renamePdfTarget = buildRenameTarget(item, saved, shelf.shelfName)
                            }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
        )
    }

    if (showBackupDialog) {
        QuickBackupDialog(
            lastBackupTimeMs = state.lastBackupTimeMs,
            hasFolderLinked = state.backupTreeUri != null,
            onSaveManual = {
                viewModel.triggerManualBackup()
                showBackupDialog = false
            },
            onRestore = {
                showBackupDialog = false
                if (state.lastBackupTimeMs != null || state.backupTreeUri != null) {
                    viewModel.restoreBackup(null)
                } else {
                    restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
                }
            },
            onPickBackupFolder = {
                showBackupDialog = false
                backupFolderLauncher.launch(null)
            },
            onDismiss = { showBackupDialog = false }
        )
    }

    if (showHistoryManager) {
        PdfHistoryManagerDialog(
            historyBooks = state.historyBooks,
            onOpenBook = { book -> onOpenPdf(book.uriString, book.title, book.folderName) },
            onRenameBook = { book, newTitle ->
                viewModel.renameBook(
                    uriString = book.uriString,
                    newTitle = newTitle,
                    fallbackOriginal = book.originalTitle.ifBlank { book.title },
                    folderName = book.folderName
                )
            },
            onRestoreOriginalTitle = { book -> viewModel.restoreOriginalBookTitle(book.uriString) },
            onRemoveSingle = { book -> viewModel.removeBookFromHistory(book.uriString) },
            onRemoveSelected = { uris -> viewModel.removeBooksFromHistory(uris) },
            onClearAll = { viewModel.clearBookHistory() },
            onDismiss = { showHistoryManager = false }
        )
    }

    renamePdfTarget?.let { target ->
        RenamePdfDialog(
            initialTitle = target.currentTitle,
            originalTitle = target.originalTitle,
            canRemoveFromHistory = target.isInHistory,
            onConfirm = { newTitle ->
                viewModel.renameBook(target.uriString, newTitle, target.originalTitle, target.folderName)
            },
            onRestoreOriginal = { viewModel.restoreOriginalBookTitle(target.uriString) },
            onRemoveFromHistory = { viewModel.removeBookFromHistory(target.uriString) },
            onDismiss = { renamePdfTarget = null }
        )
    }
}

private fun buildRenameTarget(
    item: SafDocumentItem,
    saved: BookStateEntity?,
    shelfName: String
): PdfRenameTarget {
    val curTitle = saved?.title?.ifBlank { item.name } ?: item.name
    val origTitle = saved?.originalTitle?.ifBlank { item.name } ?: item.name
    return PdfRenameTarget(
        uriString = item.uriString,
        currentTitle = curTitle,
        originalTitle = origTitle,
        folderName = shelfName,
        isInHistory = saved?.inHistory == true
    )
}

@Composable
private fun DocumentsSearchField(
    query: String,
    isGlass: Boolean,
    onQueryChange: (String) -> Unit
) {
    val strings = appStrings()
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = strings.searchBooksHint,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        },
        leadingIcon = {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = strings.close, tint = TextSecondary)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(22.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmeraldPrimary.copy(alpha = 0.8f),
            unfocusedBorderColor = if (isGlass) GlassGlowBorder else ObsidianOutline.copy(alpha = 0.65f),
            focusedContainerColor = ObsidianSurface,
            unfocusedContainerColor = ObsidianSurface,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_books_input")
    )
}

@Composable
private fun LinkedFolderChip(
    name: String,
    onUnlink: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = appStrings()
    AssistChip(
        onClick = {},
        label = {
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                Icons.Filled.FolderOpen,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = EmeraldPrimary
            )
        },
        trailingIcon = {
            Icon(
                Icons.Filled.Close,
                contentDescription = strings.unlinkFolder,
                tint = TextSecondary,
                modifier = Modifier
                    .size(15.dp)
                    .clickable(onClick = onUnlink)
            )
        },
        shape = RoundedCornerShape(999.dp),
        colors = AssistChipDefaults.assistChipColors(containerColor = ObsidianSurface),
        border = editorialHairlineBorder(0.75f),
        modifier = modifier
    )
}

@Composable
private fun CompactBackupCard(
    lastBackupTimeMs: Long?,
    onSaveManual: () -> Unit,
    onRestore: () -> Unit
) {
    val strings = appStrings()
    val dateStr = remember(lastBackupTimeMs) {
        lastBackupTimeMs?.let { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(it)) }
    }
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(18.dp),
        border = editorialHairlineBorder(0.75f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (dateStr != null) "${strings.backup}: $dateStr" else "backup.json",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onSaveManual,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = EmeraldContainer,
                        contentColor = EmeraldPrimary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.save, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onRestore,
                    shape = RoundedCornerShape(12.dp),
                    border = editorialHairlineBorder(0.9f),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("restore_backup_btn")
                ) {
                    Text(strings.restore, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun QuickBackupDialog(
    lastBackupTimeMs: Long?,
    hasFolderLinked: Boolean,
    onSaveManual: () -> Unit,
    onRestore: () -> Unit,
    onPickBackupFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = appStrings()
    val dateStr = remember(lastBackupTimeMs, strings.isEnglish) {
        lastBackupTimeMs?.let { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(it)) }
            ?: if (strings.isEnglish) "Not created yet" else "لم يُنشأ بعد"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Backup, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                }
                Text(strings.backupSectionTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = ObsidianSurfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("backup.json", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text(dateStr, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                }
                Button(
                    onClick = onSaveManual,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.runBackupNow)
                }
                OutlinedButton(
                    onClick = onRestore,
                    shape = RoundedCornerShape(14.dp),
                    border = editorialHairlineBorder(0.95f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("restore_backup_btn")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.restoreFromJson, color = TextPrimary)
                }
                TextButton(
                    onClick = onPickBackupFolder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (hasFolderLinked) strings.backupFolderLinked else strings.chooseBackupFolder,
                        color = EmeraldPrimary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = TextSecondary)
            }
        }
    )
}

@Composable
private fun RecentBooksSection(
    recentBooks: List<BookStateEntity>,
    isGlass: Boolean,
    onOpenPdf: (uriString: String, title: String, folderName: String) -> Unit,
    onManageHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onRename: (BookStateEntity) -> Unit,
    onRemoveFromHistory: (BookStateEntity) -> Unit
) {
    val strings = appStrings()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 18.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(WarmGoldAccent)
                )
                Text(
                    text = strings.continueReading,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(
                    onClick = onManageHistory,
                    modifier = Modifier.testTag("manage_pdf_history_btn")
                ) {
                    Text(strings.manageHistory, style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                }
                TextButton(
                    onClick = onClearHistory,
                    modifier = Modifier.testTag("clear_pdf_history_btn")
                ) {
                    Text(strings.clearSelection, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(
                items = recentBooks,
                key = { it.uriString },
                contentType = { "recent_book_card" }
            ) { book ->
                RecentBookCard(
                    book = book,
                    isGlass = isGlass,
                    onClick = { onOpenPdf(book.uriString, book.title, book.folderName) },
                    onRename = { onRename(book) },
                    onRemoveFromHistory = { onRemoveFromHistory(book) }
                )
            }
        }
    }
}

private data class PdfRenameTarget(
    val uriString: String,
    val currentTitle: String,
    val originalTitle: String,
    val folderName: String,
    val isInHistory: Boolean
)

@Composable
private fun RecentBookCard(
    book: BookStateEntity,
    isGlass: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onRemoveFromHistory: () -> Unit
) {
    val strings = appStrings()
    val isLight = ActiveAppTheme.currentMode == AppThemeMode.LIGHT
    val progress = if (book.totalPages > 0) {
        ((book.currentPage + 1).toFloat() / book.totalPages.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = if (isGlass) BorderStroke(1.dp, GlassGlowBorder) else editorialHairlineBorder(if (isLight) 0.9f else 0.75f),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .width(264.dp)
            .testTag("recent_book_${book.title}")
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(106.dp)
                    .background(EmeraldPrimary)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 13.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 38.dp, height = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        BookCoverThumbnail(
                            uriString = book.uriString,
                            contentDescription = book.title,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(19.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (book.totalPages > 0) {
                                strings.pageProgress(book.currentPage + 1, book.totalPages)
                            } else strings.resumeBook,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Row {
                        IconButton(onClick = onRename, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = strings.edit,
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        IconButton(
                            onClick = onRemoveFromHistory,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("remove_history_${book.title}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.removeFromHistory,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = EmeraldPrimary,
                    trackColor = ObsidianSurfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

private fun LazyListScope.warmShelfItems(
    shelf: SafBookShelf,
    bookStates: Map<String, BookStateEntity>,
    gridColumns: Int,
    horizontalPadding: Dp,
    onOpenPdf: (uriString: String, title: String, folderName: String) -> Unit,
    onRenameBook: (SafDocumentItem, BookStateEntity?) -> Unit
) {
    val cols = gridColumns.coerceAtLeast(1)

    item(key = "header_${shelf.shelfId}", contentType = "warm_shelf_header") {
        val strings = appStrings()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 18.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(EmeraldPrimary)
                )
                Text(
                    text = shelf.shelfName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Surface(
                color = ObsidianSurfaceVariant,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = strings.booksCount(shelf.books.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (cols == 1) {
        items(
            items = shelf.books,
            key = { item -> "row_${shelf.shelfId}_${item.uriString}" },
            contentType = { "warm_book_list_row" }
        ) { item ->
            val saved = bookStates[item.uriString]
            val openTitle = saved?.title?.ifBlank { item.name } ?: item.name
            Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                DocumentRowCard(
                    item = item,
                    savedState = saved,
                    onClick = { onOpenPdf(item.uriString, openTitle, shelf.shelfName) },
                    onRenameClick = { onRenameBook(item, saved) }
                )
            }
        }
    } else {
        val rows = shelf.books.chunked(cols)
        items(
            items = rows,
            key = { row -> "grid_${shelf.shelfId}_${row.first().uriString}" },
            contentType = { "warm_book_grid_row" }
        ) { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (item in rowItems) {
                    val saved = bookStates[item.uriString]
                    val openTitle = saved?.title?.ifBlank { item.name } ?: item.name
                    SculpturalBookCoverCard(
                        item = item,
                        savedState = saved,
                        onClick = { onOpenPdf(item.uriString, openTitle, shelf.shelfName) },
                        onRenameClick = { onRenameBook(item, saved) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(cols - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DocumentRowCard(
    item: SafDocumentItem,
    savedState: BookStateEntity?,
    onClick: () -> Unit,
    onRenameClick: () -> Unit
) {
    val strings = appStrings()
    val isLight = ActiveAppTheme.currentMode == AppThemeMode.LIGHT
    val fallbackFolder = savedState?.folderName?.ifBlank { strings.openedDocumentsShelf } ?: strings.openedDocumentsShelf
    val sizeLabel = remember(item.sizeBytes, fallbackFolder) {
        if (item.sizeBytes > 0L) {
            String.format(Locale.US, "%.1f MB", item.sizeBytes / (1024f * 1024f))
        } else {
            fallbackFolder
        }
    }
    val progress = if (savedState != null && savedState.totalPages > 0) {
        ((savedState.currentPage + 1).toFloat() / savedState.totalPages.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val displayTitle = savedState?.title?.ifBlank { item.name } ?: item.name

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = editorialHairlineBorder(if (isLight) 0.85f else 0.65f),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doc_card_${item.name}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    BookCoverThumbnail(
                        uriString = item.uriString,
                        contentDescription = displayTitle,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .background(EmeraldPrimary.copy(alpha = 0.6f))
                            )
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = sizeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        if (savedState != null && savedState.totalPages > 0) {
                            Surface(
                                color = EmeraldContainer.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${savedState.currentPage + 1}/${savedState.totalPages}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onRenameClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = strings.edit,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (progress > 0f) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = EmeraldPrimary,
                    trackColor = ObsidianSurfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

@Composable
fun RenamePdfDialog(
    initialTitle: String,
    originalTitle: String,
    canRemoveFromHistory: Boolean,
    onConfirm: (String) -> Unit,
    onRestoreOriginal: () -> Unit,
    onRemoveFromHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = appStrings()
    var text by remember { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(strings.renameBookTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(strings.bookNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        onRestoreOriginal()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, EmeraldPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.restoreOriginalName, color = EmeraldPrimary)
                }
                if (canRemoveFromHistory) {
                    TextButton(
                        onClick = {
                            onRemoveFromHistory()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.removeFromHistory, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text); onDismiss() }) {
                Text(strings.save, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel, color = TextSecondary) }
        }
    )
}

@Composable
private fun EmptyDocumentsState(
    hasLinkedFolders: Boolean,
    onLinkFolder: () -> Unit,
    onOpenSingleFile: () -> Unit
) {
    val strings = appStrings()
    val isLight = ActiveAppTheme.currentMode == AppThemeMode.LIGHT
    val isGlass = ActiveAppTheme.currentDesignStyle == AppDesignStyle.MIDNIGHT_GLASS
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(26.dp),
        border = if (isGlass) BorderStroke(1.dp, GlassGlowBorder) else editorialHairlineBorder(if (isLight) 0.9f else 0.7f),
        shadowElevation = if (isLight) 2.dp else 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(WarmGoldContainer.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Text(
                text = if (hasLinkedFolders) strings.noSearchMatch else strings.noBooksTitle,
                fontFamily = AmiriFontFamily,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = strings.noBooksSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onLinkFolder,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.linkFolder)
                }
                OutlinedButton(
                    onClick = onOpenSingleFile,
                    shape = RoundedCornerShape(16.dp),
                    border = editorialHairlineBorder(0.95f),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.openPdf, color = TextPrimary)
                }
            }
        }
    }
}
