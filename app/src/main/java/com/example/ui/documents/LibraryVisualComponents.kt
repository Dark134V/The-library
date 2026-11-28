package com.example.ui.documents

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppDesignStyle
import com.example.data.local.BookStateEntity
import com.example.data.saf.SafBookShelf
import com.example.data.saf.SafDocumentItem
import com.example.system.LocalPdfEngine
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassGlowBorder
import com.example.ui.theme.HeroNavyDeep
import com.example.ui.theme.HeroNavyMid
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGoldAccent
import com.example.ui.theme.WarmGoldContainer
import com.example.ui.theme.appStrings
import com.example.ui.theme.bookCoverStyleFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
internal fun BookCoverThumbnail(
    uriString: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit
) {
    val pdfEngine = LocalPdfEngine.current
    val initialCover = remember(uriString, pdfEngine) {
        pdfEngine?.getCachedBookCoverBitmap(uriString)?.asImageBitmap()
    }
    val coverBitmap by produceState<ImageBitmap?>(
        initialValue = initialCover,
        key1 = uriString,
        key2 = pdfEngine
    ) {
        if (value == null && pdfEngine != null) {
            value = pdfEngine.loadOrGenerateBookCover(uriString)?.asImageBitmap()
        }
    }

    Box(modifier = modifier) {
        val img = coverBitmap
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            fallback()
        }
    }
}

private object HeroBannerBitmapCache {
    @Volatile
    private var cached: ImageBitmap? = null

    fun getCached(): ImageBitmap? = cached

    suspend fun loadScaled(context: Context): ImageBitmap? {
        cached?.let { return it }
        return withContext(Dispatchers.IO) {
            cached?.let { return@withContext it }
            try {
                val res = context.resources
                val boundsOpts = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeResource(res, R.drawable.img_library_hero_banner_1795351138871, boundsOpts)
                var sampleSize = 1
                val reqWidth = 1080
                while (boundsOpts.outWidth / sampleSize > reqWidth) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val bmp = BitmapFactory.decodeResource(
                    res,
                    R.drawable.img_library_hero_banner_1795351138871,
                    decodeOpts
                )?.asImageBitmap()
                if (bmp != null) cached = bmp
                bmp
            } catch (_: Exception) {
                null
            }
        }
    }
}

private val SculpturalSpineBrush = Brush.horizontalGradient(
    listOf(
        Color.Black.copy(alpha = 0.34f),
        Color.White.copy(alpha = 0.10f),
        Color.Transparent
    )
)

private val FeaturedHeroNavyBrush = Brush.horizontalGradient(
    listOf(HeroNavyDeep, HeroNavyMid, Color(0xFF2D3C4E))
)

private val CoverOverlayScrimBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to Color(0x9910151E),
        0.38f to Color(0x5210151E),
        0.72f to Color(0xBD0D121A),
        1.0f to Color(0xEC090D14)
    )
)

/**
 * Style 1 (Warm Editorial): Full-bleed warm literary hero illustration header
 * with overlaid title, gold streak pill, and quick backup/refresh/settings actions.
 */
@Composable
internal fun WarmEditorialHeroHeader(
    dailyStreakDays: Int,
    hasBackupConfigured: Boolean,
    onOpenBackup: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = appStrings()
    val context = LocalContext.current
    val heroBitmap by produceState<ImageBitmap?>(initialValue = HeroBannerBitmapCache.getCached()) {
        if (value == null) {
            value = HeroBannerBitmapCache.loadScaled(context)
        }
    }
    val scrimBrush = remember(AmoledBlack) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color(0x99121B28),
                0.48f to Color(0x66121B28),
                0.82f to AmoledBlack.copy(alpha = 0.85f),
                1.0f to AmoledBlack
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .background(HeroNavyDeep)
    ) {
        heroBitmap?.let { img ->
            Image(
                bitmap = img,
                contentDescription = strings.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Rich warm top-to-bottom scrim for crisp readability across Light, Dark, and AMOLED
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBrush)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xCC19283B),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.85.dp, Color(0xFFE5BD79).copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFE5BD79),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = strings.readingStreakDays(dailyStreakDays),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDF4E3)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onOpenBackup,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("backup_folder_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xB819283B))
                                .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Backup,
                                contentDescription = strings.backup,
                                tint = if (hasBackupConfigured) Color(0xFFE5BD79) else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("refresh_shelves_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xB819283B))
                                .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = strings.refresh,
                                tint = Color(0xFFF5E6C8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_settings_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC19283B))
                                .border(0.85.dp, Color(0xFFE5BD79).copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = strings.tabSettings,
                                tint = Color(0xFFFDF4E3),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.appName,
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFF8EC)
                )
                Text(
                    text = strings.librarySubtitleWarm,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE7DEC9)
                )
            }
        }
    }
}

/**
 * Style 2 (Midnight Glass): Clean luminous glass masthead without illustrations.
 */
@Composable
internal fun MidnightGlassLibraryHeader(
    dailyStreakDays: Int,
    hasBackupConfigured: Boolean,
    onOpenBackup: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = appStrings()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = strings.librarySubtitleGlass,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = WarmGoldContainer,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.9.dp, WarmGoldAccent.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = WarmGoldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$dailyStreakDays",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = WarmGoldAccent
                    )
                }
            }

            IconButton(
                onClick = onOpenBackup,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("backup_folder_btn")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ObsidianSurface)
                        .border(1.dp, GlassGlowBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Backup,
                        contentDescription = strings.backup,
                        tint = if (hasBackupConfigured) EmeraldPrimary else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_shelves_btn")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ObsidianSurface)
                        .border(1.dp, GlassGlowBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = strings.refresh,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("open_settings_btn")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ObsidianSurface)
                        .border(1.dp, GlassGlowBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = strings.tabSettings,
                        tint = TextPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

/**
 * Style 1 Featured Deep-Navy "Continue Reading" Hero Card.
 */
@Composable
internal fun WarmFeaturedContinueCard(
    book: BookStateEntity,
    onClick: () -> Unit,
    onManageHistory: () -> Unit,
    onRename: () -> Unit,
    onRemove: () -> Unit
) {
    val strings = appStrings()
    val progress = if (book.totalPages > 0) {
        ((book.currentPage + 1).toFloat() / book.totalPages.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val cover = remember(book.uriString) {
        bookCoverStyleFor(book.uriString, AppDesignStyle.WARM_EDITORIAL)
    }
    val miniCoverBrush = remember(cover) {
        Brush.verticalGradient(listOf(cover.top, cover.bottom))
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0xFFE5BD79).copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_book_${book.title}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(FeaturedHeroNavyBrush)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0x33E5BD79),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = strings.continueReading,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF3D498),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onManageHistory,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.testTag("manage_pdf_history_btn")
                        ) {
                            Text(
                                text = strings.manageHistory,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE5BD79)
                            )
                        }
                        IconButton(onClick = onRename, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = strings.edit,
                                tint = Color(0xFFD5DEE8),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("remove_history_${book.title}")
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = strings.removeFromHistory,
                                tint = Color(0xFFD5DEE8),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Sculpted Mini Hardcover Thumbnail (real Page-1 cover with graceful fallback)
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(miniCoverBrush)
                            .border(0.75.dp, cover.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        BookCoverThumbnail(
                            uriString = book.uriString,
                            contentDescription = book.title,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = cover.accent,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(24.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(Color.Black.copy(alpha = 0.28f))
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = book.title,
                            fontFamily = AmiriFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFF9F0),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (book.totalPages > 0) {
                                strings.pageProgress(book.currentPage + 1, book.totalPages)
                            } else {
                                strings.resumeBook
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD6E2)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = Color(0xFFE2966B),
                    trackColor = Color.White.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

/**
 * Style 1 Sculptural Hardcover Book Card (2-Column Grid default).
 */
@Composable
internal fun SculpturalBookCoverCard(
    item: SafDocumentItem,
    savedState: BookStateEntity?,
    onClick: () -> Unit,
    onRenameClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = appStrings()
    val displayTitle = savedState?.title?.ifBlank { item.name } ?: item.name
    val cover = remember(item.uriString) {
        bookCoverStyleFor(item.uriString, AppDesignStyle.WARM_EDITORIAL)
    }
    val coverBrush = remember(cover) {
        Brush.verticalGradient(listOf(cover.top, cover.bottom))
    }
    val progress = if (savedState != null && savedState.totalPages > 0) {
        ((savedState.currentPage + 1).toFloat() / savedState.totalPages.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sizeMb = remember(item.sizeBytes) {
        if (item.sizeBytes > 0L) {
            String.format(Locale.US, "%.1f MB", item.sizeBytes / (1024f * 1024f))
        } else null
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cover.bottom),
        border = BorderStroke(0.9.dp, cover.accent.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(206.dp)
            .testTag("doc_card_${item.name}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(coverBrush)
        ) {
            BookCoverThumbnail(
                uriString = item.uriString,
                contentDescription = displayTitle,
                modifier = Modifier.fillMaxSize()
            ) {}
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CoverOverlayScrimBrush)
            )
            // Left/Start sculpted leather spine ridge
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(SculpturalSpineBrush)
            )

            // Decorative subtle inner frame
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 15.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
                    .border(0.6.dp, cover.accent.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (savedState != null && savedState.totalPages > 0) {
                                    "${savedState.currentPage + 1}/${savedState.totalPages}"
                                } else {
                                    sizeMb ?: "PDF"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = cover.accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }

                        IconButton(
                            onClick = onRenameClick,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = strings.edit,
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(cover.accent)
                        )
                        Text(
                            text = displayTitle,
                            fontFamily = AmiriFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFFAF2),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        LinearProgressIndicator(
                            progress = { if (progress > 0f) progress else 0.04f },
                            color = cover.accent,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            }
        }
    }
}

/**
 * Style 2 (Midnight Glass): Horizontal Bookshelf Row of luminous frosted book covers.
 */
@Composable
internal fun MidnightGlassHorizontalShelf(
    shelf: SafBookShelf,
    bookStates: Map<String, BookStateEntity>,
    onOpenPdf: (uriString: String, title: String, folderName: String) -> Unit,
    onRenameBook: (SafDocumentItem, BookStateEntity?) -> Unit
) {
    val strings = appStrings()
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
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
                        .background(
                            Brush.verticalGradient(listOf(EmeraldPrimary, EmeraldBright))
                        )
                )
                Text(
                    text = shelf.shelfName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.9.dp, GlassGlowBorder)
            ) {
                Text(
                    text = strings.booksCount(shelf.books.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(
                items = shelf.books,
                key = { it.uriString },
                contentType = { "glass_book_card" }
            ) { item ->
                val saved = bookStates[item.uriString]
                val openTitle = saved?.title?.ifBlank { item.name } ?: item.name
                val cover = remember(item.uriString) {
                    bookCoverStyleFor(item.uriString, AppDesignStyle.MIDNIGHT_GLASS)
                }
                val glassCoverBrush = remember(cover) {
                    Brush.verticalGradient(listOf(cover.top, cover.bottom))
                }
                val progress = if (saved != null && saved.totalPages > 0) {
                    ((saved.currentPage + 1).toFloat() / saved.totalPages.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Column(
                    modifier = Modifier
                        .width(142.dp)
                        .testTag("doc_card_${item.name}"),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(186.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(glassCoverBrush)
                            .border(1.1.dp, cover.accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            .clickable { onOpenPdf(item.uriString, openTitle, shelf.shelfName) }
                    ) {
                        BookCoverThumbnail(
                            uriString = item.uriString,
                            contentDescription = openTitle,
                            modifier = Modifier.fillMaxSize()
                        ) {}
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(CoverOverlayScrimBrush)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(11.dp)
                        ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color.White.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PictureAsPdf,
                                        contentDescription = null,
                                        tint = cover.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onRenameBook(item, saved) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = strings.edit,
                                        tint = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = openTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF3F8FF),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (saved != null && saved.totalPages > 0) {
                                    Text(
                                        text = "${saved.currentPage + 1} / ${saved.totalPages}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cover.accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        }
                    }

                    // Glowing progress bar directly beneath glass book cover
                    LinearProgressIndicator(
                        progress = { if (progress > 0f) progress else 0.08f },
                        color = cover.accent,
                        trackColor = ObsidianSurfaceVariant,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }
        }
    }
}
