package com.example.ui.documents

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ReaderThemeMode
import com.example.pdf.PdfSearchHit
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SepiaBackground
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGoldAccent
import com.example.ui.theme.appStrings
import kotlin.math.roundToInt

@Composable
fun ResumeAnchorBanner(
    lastParagraph: String,
    estimatedMinutesLeft: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceVariant),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مرساة الاستئناف • متبقي ~$estimatedMinutesLeft د للفصل",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldBright
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق المرساة", tint = TextSecondary)
                }
            }
            if (lastParagraph.isNotBlank()) {
                Text(
                    text = "آخر فقرة: $lastParagraph",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TocSheet(
    tocEntries: List<UnifiedTocEntry>,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface
    ) {
        TocPanelContent(
            tocEntries = tocEntries,
            onJumpToPage = {
                onJumpToPage(it)
                onDismiss()
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun TocPanelContent(
    tocEntries: List<UnifiedTocEntry>,
    onJumpToPage: (Int) -> Unit,
    onCloseHeader: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = appStrings()
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.tableOfContents,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            if (onCloseHeader != null) {
                IconButton(onClick = onCloseHeader) {
                    Icon(Icons.Filled.Close, contentDescription = strings.close)
                }
            }
        }

        if (tocEntries.isEmpty()) {
            Text(
                text = if (strings.isEnglish) {
                    "This PDF does not contain an embedded table of contents."
                } else {
                    "لا يحتوي هذا المستند على فهرس مدمج."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(tocEntries) { entry ->
                    Surface(
                        color = ObsidianSurfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (entry.level * 16).dp)
                            .clickable { onJumpToPage(entry.pageIndex) }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = strings.pageLabel(entry.pageIndex + 1),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PdfSearchDialog(
    hits: List<PdfSearchHit>,
    isSearching: Boolean,
    onSearch: (String) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("البحث داخل المستند (PDF)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("كلمة البحث") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onSearch(query) }) {
                        Icon(Icons.Filled.Search, contentDescription = "بحث", tint = EmeraldPrimary)
                    }
                }
                if (isSearching) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                    }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(hits) { hit ->
                            Surface(
                                color = ObsidianSurfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable {
                                        onJumpToPage(hit.pageIndex)
                                        onDismiss()
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "صفحة ${hit.pageIndex + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = hit.snippet,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
fun EyeRestReminderBanner(
    onRested: () -> Unit,
    onTurnOff: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = appStrings()
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.97f)),
        border = BorderStroke(1.2.dp, WarmGoldAccent.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("eye_rest_reminder_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(WarmGoldAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.RemoveRedEye,
                        contentDescription = null,
                        tint = WarmGoldAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.eyeRestBannerTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = strings.eyeRestBannerBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onTurnOff) {
                    Text(strings.eyeRestOff, color = TextSecondary)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onRested,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text(strings.eyeRestDoneBtn)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingComfortSheet(
    state: PdfReaderUiState,
    currentBrightness: Float,
    onSelectTheme: (ReaderThemeMode) -> Unit,
    onWarmthChange: (Float) -> Unit,
    onDimmerChange: (Float) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onToggleFocusAutoHide: () -> Unit,
    onEnterFocusNow: () -> Unit,
    onSelectEyeRestInterval: (Int) -> Unit,
    onToggleVolumePageTurn: () -> Unit,
    onVolumeScrollStepChange: (Float) -> Unit,
    onToggleAdaptiveComfort: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = appStrings()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RemoveRedEye,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.eyeComfortTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = strings.eyeComfortSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                if (state.eyeRestIntervalMinutes > 0) {
                    val minsLeft = ((state.secondsUntilEyeRest + 59) / 60).coerceAtLeast(1)
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = strings.eyeRestMinutes(minsLeft),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 1. Paper & Lighting Themes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.readingThemeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val themes = listOf(
                        Triple(ReaderThemeMode.SEPIA, strings.themeSepia, SepiaBackground to Color(0xFF3E2D1A)),
                        Triple(ReaderThemeMode.DARK, strings.themeDark, Color(0xFF141C18) to Color(0xFFE5EEE9)),
                        Triple(ReaderThemeMode.AMOLED, strings.themeAmoled, Color(0xFF000000) to Color(0xFFF3F6F4)),
                        Triple(ReaderThemeMode.ORIGINAL, strings.themeOriginal, Color(0xFFF5F6F3) to Color(0xFF15201B))
                    )
                    themes.forEach { (mode, label, colors) ->
                        val selected = state.themeMode == mode
                        Surface(
                            onClick = { onSelectTheme(mode) },
                            color = colors.first,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) EmeraldPrimary else ObsidianOutline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .testTag("comfort_theme_${mode.name}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = colors.second,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.6f))

            // 2. Blue-Light Warmth Filter Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WbTwilight,
                            contentDescription = null,
                            tint = WarmGoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.warmthFilterTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "${((state.warmthFilterStrength / 0.65f) * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = WarmGoldAccent
                    )
                }
                Slider(
                    value = state.warmthFilterStrength,
                    onValueChange = onWarmthChange,
                    valueRange = 0f..0.65f,
                    colors = SliderDefaults.colors(
                        thumbColor = WarmGoldAccent,
                        activeTrackColor = WarmGoldAccent
                    ),
                    modifier = Modifier.testTag("comfort_warmth_slider")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0f to "0%", 0.16f to "25%", 0.34f to "50%", 0.55f to "85%").forEach { (valPreset, tag) ->
                        val active = kotlin.math.abs(state.warmthFilterStrength - valPreset) < 0.04f
                        FilterChip(
                            selected = active,
                            onClick = { onWarmthChange(valPreset) },
                            label = { Text(tag) }
                        )
                    }
                }
            }

            // 3. Calm Screen Dimmer Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BrightnessLow,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.dimmerLevelTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "${((state.readerDimmerAlpha / 0.70f) * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                }
                Slider(
                    value = state.readerDimmerAlpha,
                    onValueChange = onDimmerChange,
                    valueRange = 0f..0.70f,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPrimary,
                        activeTrackColor = EmeraldPrimary
                    ),
                    modifier = Modifier.testTag("comfort_dimmer_slider")
                )
            }

            // 4. Quick Hardware Screen Brightness
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val displayBrightness = if (currentBrightness < 0f) 0.5f else currentBrightness.coerceIn(0.05f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Brightness6,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.screenBrightnessTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "${(displayBrightness * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                }
                Slider(
                    value = displayBrightness,
                    onValueChange = onBrightnessChange,
                    valueRange = 0.05f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldBright,
                        activeTrackColor = EmeraldBright
                    )
                )
            }

            HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.6f))

            // 5. Full Focus Mode
            Surface(
                color = ObsidianSurfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                            Column {
                                Text(
                                    text = strings.focusModeTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = strings.focusModeDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = state.focusAutoHideEnabled,
                            onCheckedChange = { onToggleFocusAutoHide() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("comfort_focus_switch")
                        )
                    }
                    FilledTonalButton(
                        onClick = onEnterFocusNow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = EmeraldContainer,
                            contentColor = EmeraldPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.enterFocusNow, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 6. Gentle Eye-Rest Break Reminder
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.eyeRestIntervalTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 15, 20, 30, 45).forEach { mins ->
                        FilterChip(
                            selected = state.eyeRestIntervalMinutes == mins,
                            onClick = { onSelectEyeRestInterval(mins) },
                            label = {
                                Text(
                                    if (mins == 0) strings.eyeRestOff else strings.eyeRestMinutes(mins)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldPrimary
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.6f))

            // 7. System & Hardware Reading Controls
            Surface(
                color = ObsidianSurfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ComfortSwitchItem(
                        icon = Icons.Filled.BrightnessAuto,
                        title = strings.adaptiveComfortTitle,
                        description = strings.adaptiveComfortDesc,
                        checked = state.adaptiveAmbientComfortEnabled,
                        testTag = "comfort_adaptive_light_switch",
                        onToggle = onToggleAdaptiveComfort
                    )
                    HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                    ComfortSwitchItem(
                        icon = Icons.Filled.VolumeUp,
                        title = strings.volumePageTurnTitle,
                        description = strings.volumePageTurnDesc,
                        checked = state.volumeButtonsPageTurnEnabled,
                        testTag = "comfort_volume_turn_switch",
                        onToggle = onToggleVolumePageTurn
                    )
                    AnimatedVisibility(visible = state.volumeButtonsPageTurnEnabled) {
                        val stepPct = (state.volumeScrollStepFraction * 100f).roundToInt()
                        Column(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.volumeScrollStrengthTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = strings.volumeScrollStrengthLabel(stepPct),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                            }
                            Slider(
                                value = state.volumeScrollStepFraction,
                                onValueChange = onVolumeScrollStepChange,
                                valueRange = 0.08f..0.85f,
                                colors = SliderDefaults.colors(
                                    thumbColor = EmeraldPrimary,
                                    activeTrackColor = EmeraldPrimary
                                ),
                                modifier = Modifier.testTag("comfort_volume_step_slider")
                            )
                        }
                    }
                    HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                    ComfortSwitchItem(
                        icon = Icons.Filled.PhonelinkLock,
                        title = strings.keepScreenOnTitle,
                        description = strings.keepScreenOnDesc,
                        checked = state.keepScreenOnEnabled,
                        testTag = "comfort_keep_screen_switch",
                        onToggle = onToggleKeepScreenOn
                    )
                }
            }
        }
    }
}

@Composable
private fun ComfortSwitchItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(19.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = EmeraldPrimary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareDocumentSheet(
    bookTitle: String,
    pageNumberOneBased: Int,
    onSharePageText: () -> Unit,
    onSharePageImage: () -> Unit,
    onShareFullPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = appStrings()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.shareSheetTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "$bookTitle • ${strings.pageLabel(pageNumberOneBased)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            ShareActionCard(
                icon = Icons.Filled.TextFields,
                label = strings.shareTextOption,
                testTag = "share_option_text",
                onClick = {
                    onDismiss()
                    onSharePageText()
                }
            )
            ShareActionCard(
                icon = Icons.Filled.Image,
                label = strings.sharePageImageOption,
                testTag = "share_option_image",
                onClick = {
                    onDismiss()
                    onSharePageImage()
                }
            )
            ShareActionCard(
                icon = Icons.Filled.PictureAsPdf,
                label = strings.sharePdfFileOption,
                testTag = "share_option_pdf",
                onClick = {
                    onDismiss()
                    onShareFullPdf()
                }
            )
        }
    }
}

@Composable
private fun ShareActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = ObsidianSurfaceVariant,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.75.dp, ObsidianOutline.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
        }
    }
}
