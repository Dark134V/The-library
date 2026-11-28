package com.example.ui.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppDesignStyle
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.data.repository.LibraryRepository
import com.example.data.repository.formatReadingDuration
import com.example.ui.documents.LibraryViewModel
import com.example.ui.theme.ActiveAppTheme
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GlassGlowBorder
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGoldAccent
import com.example.ui.theme.appStrings
import com.example.ui.theme.editorialHairlineBorder
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    repository: LibraryRepository,
    libraryViewModel: LibraryViewModel,
    onNavigateBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val libState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by repository.appThemeModeFlow.collectAsStateWithLifecycle(
        initialValue = ActiveAppTheme.currentMode
    )
    val designStyle by repository.appDesignStyleFlow.collectAsStateWithLifecycle(
        initialValue = ActiveAppTheme.currentDesignStyle
    )
    val language by repository.appLanguageFlow.collectAsStateWithLifecycle(
        initialValue = ActiveAppTheme.currentLanguage
    )
    BackHandler(onBack = onNavigateBack)
    val defaultContinuous by repository.defaultContinuousScrollFlow.collectAsStateWithLifecycle(
        initialValue = false
    )
    val defaultAutoCrop by repository.defaultAutoCropFlow.collectAsStateWithLifecycle(
        initialValue = true
    )
    val defaultWarmth by repository.defaultWarmthLevelFlow.collectAsStateWithLifecycle(
        initialValue = 0f
    )
    val defaultDimmer by repository.defaultDimmerLevelFlow.collectAsStateWithLifecycle(
        initialValue = 0f
    )
    val defaultFocusAutoHide by repository.defaultFocusAutoHideFlow.collectAsStateWithLifecycle(
        initialValue = true
    )
    val eyeRestInterval by repository.eyeRestIntervalMinutesFlow.collectAsStateWithLifecycle(
        initialValue = 20
    )
    val volumeButtonsPageTurn by repository.volumeButtonsPageTurnFlow.collectAsStateWithLifecycle(
        initialValue = true
    )
    val volumeScrollStepFraction by repository.volumeScrollStepFractionFlow.collectAsStateWithLifecycle(
        initialValue = 0.22f
    )
    val adaptiveAmbientComfort by repository.adaptiveAmbientComfortFlow.collectAsStateWithLifecycle(
        initialValue = false
    )
    val keepScreenOn by repository.keepScreenOnFlow.collectAsStateWithLifecycle(
        initialValue = true
    )
    val totalMinutesRead by repository.observeTotalMinutesRead().collectAsStateWithLifecycle(
        initialValue = 0
    )
    val totalPagesRead by repository.observeTotalPagesRead().collectAsStateWithLifecycle(
        initialValue = 0
    )

    val strings = appStrings(language)
    val isLight = ActiveAppTheme.currentMode == AppThemeMode.LIGHT
    val isGlass = designStyle == AppDesignStyle.MIDNIGHT_GLASS
    var localMessage by remember { mutableStateOf<String?>(null) }
    var showResetCounterDialog by remember { mutableStateOf(false) }

    val backupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            libraryViewModel.setBackupFolder(uri)
            localMessage = strings.backupFolderLinked
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            libraryViewModel.restoreBackup(uri)
        }
    }

    LaunchedEffect(localMessage) {
        val msg = localMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            localMessage = null
        }
    }

    LaunchedEffect(libState.statusMessage) {
        val msg = libState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            libraryViewModel.clearStatusMessage()
        }
    }

    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = navBottomPadding + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Masthead with prominent Back Navigation
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_back_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ObsidianSurface)
                                .border(
                                    width = 0.9.dp,
                                    color = if (isGlass) GlassGlowBorder else ObsidianOutline.copy(alpha = 0.7f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.back,
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.settingsTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = strings.settingsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // 1. APP DESIGN STYLE SWITCHER (2 Complete Visual Styles)
            item {
                EditorialSettingsGroup(
                    title = strings.designStyleSectionTitle,
                    subtitle = strings.designStyleSectionDesc,
                    leadingIcon = Icons.Filled.Palette
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DesignStyleShowcaseCard(
                                style = AppDesignStyle.WARM_EDITORIAL,
                                language = language,
                                isSelected = designStyle == AppDesignStyle.WARM_EDITORIAL,
                                activeBadgeText = strings.activeBadge,
                                onClick = {
                                    scope.launch {
                                        repository.setAppDesignStyle(AppDesignStyle.WARM_EDITORIAL)
                                        localMessage = strings.styleSwitchedMsg(
                                            AppDesignStyle.WARM_EDITORIAL.label(language)
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            DesignStyleShowcaseCard(
                                style = AppDesignStyle.MIDNIGHT_GLASS,
                                language = language,
                                isSelected = designStyle == AppDesignStyle.MIDNIGHT_GLASS,
                                activeBadgeText = strings.activeBadge,
                                onClick = {
                                    scope.launch {
                                        repository.setAppDesignStyle(AppDesignStyle.MIDNIGHT_GLASS)
                                        localMessage = strings.styleSwitchedMsg(
                                            AppDesignStyle.MIDNIGHT_GLASS.label(language)
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            color = ObsidianSurfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "${designStyle.label(language)} — ${designStyle.subtitle(language)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 2. APP LANGUAGE SWITCHER (Arabic RTL <-> English LTR)
            item {
                EditorialSettingsGroup(
                    title = strings.languageSectionTitle,
                    subtitle = strings.languageSectionDesc,
                    leadingIcon = Icons.Filled.Translate
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ObsidianSurfaceVariant)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = language == lang
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) EmeraldPrimary else Color.Transparent,
                                    animationSpec = tween(220),
                                    label = "langBg_${lang.name}"
                                )
                                val txtColor by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else TextPrimary,
                                    animationSpec = tween(220),
                                    label = "langTxt_${lang.name}"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(pillBg)
                                        .clickable {
                                            scope.launch {
                                                repository.setAppLanguage(lang)
                                                val nextStrings = appStrings(lang)
                                                localMessage = nextStrings.languageSwitchedMsg(lang.nativeLabel)
                                            }
                                        }
                                        .testTag("language_btn_${lang.name}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = txtColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = lang.nativeLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = txtColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. DISPLAY MODE (Light / Dark / AMOLED adapted to active Design Style)
            item {
                val lightBg = if (isGlass) Color(0xFFEEF3FA) else Color(0xFFF6EFE2)
                val lightSurface = if (isGlass) Color(0xFFFFFFFF) else Color(0xFFFFFDF8)
                val lightAccent = if (isGlass) Color(0xFF1B6CA8) else Color(0xFFB36038)

                val darkBg = if (isGlass) Color(0xFF0A1120) else Color(0xFF101722)
                val darkSurface = if (isGlass) Color(0xFF16223A) else Color(0xFF192230)
                val darkAccent = if (isGlass) Color(0xFF6BC0FF) else Color(0xFFDC8D61)

                val amoledSurface = if (isGlass) Color(0xFF10192B) else Color(0xFF10141B)
                val amoledAccent = if (isGlass) Color(0xFF64B5F6) else Color(0xFFE2966B)

                EditorialSettingsGroup(
                    title = strings.displayModeSectionTitle,
                    subtitle = strings.displayModeSectionDesc
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ThemePreviewCard(
                                mode = AppThemeMode.LIGHT,
                                language = language,
                                isSelected = themeMode == AppThemeMode.LIGHT,
                                icon = Icons.Filled.LightMode,
                                previewBg = lightBg,
                                previewSurface = lightSurface,
                                previewText = Color(0xFF1B232E),
                                previewAccent = lightAccent,
                                onClick = {
                                    scope.launch {
                                        repository.setAppThemeMode(AppThemeMode.LIGHT)
                                        localMessage = strings.themeSwitchedMsg(AppThemeMode.LIGHT.label(language))
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            ThemePreviewCard(
                                mode = AppThemeMode.DARK,
                                language = language,
                                isSelected = themeMode == AppThemeMode.DARK,
                                icon = Icons.Filled.DarkMode,
                                previewBg = darkBg,
                                previewSurface = darkSurface,
                                previewText = Color(0xFFF3EEE4),
                                previewAccent = darkAccent,
                                onClick = {
                                    scope.launch {
                                        repository.setAppThemeMode(AppThemeMode.DARK)
                                        localMessage = strings.themeSwitchedMsg(AppThemeMode.DARK.label(language))
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            ThemePreviewCard(
                                mode = AppThemeMode.AMOLED,
                                language = language,
                                isSelected = themeMode == AppThemeMode.AMOLED,
                                icon = Icons.Filled.Contrast,
                                previewBg = Color(0xFF000000),
                                previewSurface = amoledSurface,
                                previewText = Color(0xFFF5F0E6),
                                previewAccent = amoledAccent,
                                onClick = {
                                    scope.launch {
                                        repository.setAppThemeMode(AppThemeMode.AMOLED)
                                        localMessage = strings.themeSwitchedMsg(AppThemeMode.AMOLED.label(language))
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            color = ObsidianSurfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "${themeMode.label(language)} — ${themeMode.subtitle(language)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 4. Reader & Reading Comfort Default Preferences
            item {
                EditorialSettingsGroup(
                    title = strings.readerPrefsSectionTitle,
                    subtitle = strings.readerPrefsSectionDesc,
                    leadingIcon = Icons.Filled.RemoveRedEye
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        SettingsSwitchRow(
                            icon = Icons.Filled.ViewDay,
                            title = strings.continuousScrollTitle,
                            description = strings.continuousScrollDesc,
                            checked = defaultContinuous,
                            testTag = "switch_continuous_scroll",
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.setDefaultContinuousScroll(enabled)
                                }
                            }
                        )

                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = ObsidianOutline.copy(alpha = 0.65f)
                        )

                        SettingsSwitchRow(
                            icon = Icons.Filled.Crop,
                            title = strings.autoCropTitle,
                            description = strings.autoCropDesc,
                            checked = defaultAutoCrop,
                            testTag = "switch_auto_crop",
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.setDefaultAutoCrop(enabled)
                                }
                            }
                        )

                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = ObsidianOutline.copy(alpha = 0.65f)
                        )

                        SettingsSwitchRow(
                            icon = Icons.Filled.VisibilityOff,
                            title = strings.focusModeTitle,
                            description = strings.focusModeDesc,
                            checked = defaultFocusAutoHide,
                            testTag = "switch_focus_auto_hide",
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.setDefaultFocusAutoHide(enabled)
                                }
                            }
                        )

                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = ObsidianOutline.copy(alpha = 0.65f)
                        )

                        SettingsSwitchRow(
                            icon = Icons.Filled.BrightnessAuto,
                            title = strings.adaptiveComfortTitle,
                            description = strings.adaptiveComfortDesc,
                            checked = adaptiveAmbientComfort,
                            testTag = "switch_adaptive_ambient",
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.setAdaptiveAmbientComfort(enabled)
                                }
                            }
                        )

                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = ObsidianOutline.copy(alpha = 0.65f)
                        )

                        SettingsSwitchRow(
                            icon = Icons.Filled.VolumeUp,
                            title = strings.volumePageTurnTitle,
                            description = strings.volumePageTurnDesc,
                            checked = volumeButtonsPageTurn,
                            testTag = "switch_volume_page_turn",
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.setVolumeButtonsPageTurn(enabled)
                                }
                            }
                        )

                        AnimatedVisibility(visible = volumeButtonsPageTurn) {
                            val stepPct = (volumeScrollStepFraction * 100f).roundToInt()
                            Column(
                                modifier = Modifier.padding(bottom = 8.dp),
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
                                    value = volumeScrollStepFraction,
                                    onValueChange = { valNext ->
                                        scope.launch { repository.setVolumeScrollStepFraction(valNext) }
                                    },
                                    valueRange = 0.08f..0.85f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = EmeraldPrimary,
                                        activeTrackColor = EmeraldPrimary
                                    ),
                                    modifier = Modifier.testTag("slider_volume_scroll_step")
                                )
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = ObsidianOutline.copy(alpha = 0.65f)
                        )

                        SettingsSwitchRow(
                            icon = Icons.Filled.PhonelinkLock,
                            title = strings.keepScreenOnTitle,
                            description = strings.keepScreenOnDesc,
                            checked = keepScreenOn,
                            testTag = "switch_keep_screen_on",
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.setKeepScreenOn(enabled)
                                }
                            }
                        )

                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = ObsidianOutline.copy(alpha = 0.65f)
                        )

                        // Default Blue-Light Warmth Filter Slider
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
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
                                    text = "${((defaultWarmth / 0.65f) * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmGoldAccent
                                )
                            }
                            Slider(
                                value = defaultWarmth,
                                onValueChange = { valNext ->
                                    scope.launch { repository.setDefaultWarmthLevel(valNext) }
                                },
                                valueRange = 0f..0.65f,
                                colors = SliderDefaults.colors(
                                    thumbColor = WarmGoldAccent,
                                    activeTrackColor = WarmGoldAccent
                                ),
                                modifier = Modifier.testTag("slider_default_warmth")
                            )
                        }

                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = ObsidianOutline.copy(alpha = 0.65f)
                        )

                        // Default Calm Dimmer Slider
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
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
                                    text = "${((defaultDimmer / 0.70f) * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                            }
                            Slider(
                                value = defaultDimmer,
                                onValueChange = { valNext ->
                                    scope.launch { repository.setDefaultDimmerLevel(valNext) }
                                },
                                valueRange = 0f..0.70f,
                                colors = SliderDefaults.colors(
                                    thumbColor = EmeraldPrimary,
                                    activeTrackColor = EmeraldPrimary
                                ),
                                modifier = Modifier.testTag("slider_default_dimmer")
                            )
                        }

                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = ObsidianOutline.copy(alpha = 0.65f)
                        )

                        // Default Eye-Rest Reminder Interval
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                Column {
                                    Text(
                                        text = strings.eyeRestIntervalTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = strings.eyeRestIntervalDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 15, 20, 30, 45).forEach { mins ->
                                    val selected = eyeRestInterval == mins
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            scope.launch { repository.setEyeRestIntervalMinutes(mins) }
                                        },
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
                    }
                }
            }

            // 5. Reading Statistics
            item {
                EditorialSettingsGroup(
                    title = strings.readingStatsSectionTitle,
                    subtitle = strings.readingStatsSectionDesc,
                    cardModifier = Modifier.testTag("settings_reading_stats_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            color = ObsidianSurfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EditorialStatColumn(
                                    value = formatReadingDuration(libState.totalMinutesToday, language),
                                    label = strings.readingToday,
                                    accent = EmeraldPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                VerticalDivider(
                                    thickness = 0.75.dp,
                                    color = ObsidianOutline,
                                    modifier = Modifier.height(38.dp)
                                )
                                EditorialStatColumn(
                                    value = formatReadingDuration(totalMinutesRead, language),
                                    label = strings.readingTotal,
                                    accent = WarmGoldAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                VerticalDivider(
                                    thickness = 0.75.dp,
                                    color = ObsidianOutline,
                                    modifier = Modifier.height(38.dp)
                                )
                                EditorialStatColumn(
                                    value = "$totalPagesRead",
                                    label = strings.pagesReadLabel,
                                    accent = EmeraldBright,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (totalMinutesRead > 0 || totalPagesRead > 0) {
                            OutlinedButton(
                                onClick = { showResetCounterDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                border = editorialHairlineBorder(0.9f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("settings_reset_reading_stats_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(strings.resetReadingStats, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // 6. Backup & Library Data
            item {
                val backupTimeText = remember(libState.lastBackupTimeMs, language) {
                    val ts = libState.lastBackupTimeMs
                    if (ts != null && ts > 0L) {
                        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                            .format(java.util.Date(ts))
                    } else {
                        if (language == AppLanguage.ENGLISH) "Auto-saved on reading" else "تلقائي عند القراءة"
                    }
                }

                EditorialSettingsGroup(
                    title = strings.backupSectionTitle,
                    subtitle = "${strings.backupSectionDesc} • $backupTimeText"
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = ObsidianSurfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EditorialStatColumn(
                                    value = "${libState.historyBooks.size}",
                                    label = if (strings.isEnglish) "Books" else "مستند محفوظ",
                                    accent = EmeraldPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                VerticalDivider(
                                    thickness = 0.75.dp,
                                    color = ObsidianOutline,
                                    modifier = Modifier.height(34.dp)
                                )
                                EditorialStatColumn(
                                    value = "${libState.linkedFolders.size}",
                                    label = if (strings.isEnglish) "Folders" else "مجلد مربوط",
                                    accent = EmeraldBright,
                                    modifier = Modifier.weight(1f)
                                )
                                VerticalDivider(
                                    thickness = 0.75.dp,
                                    color = ObsidianOutline,
                                    modifier = Modifier.height(34.dp)
                                )
                                EditorialStatColumn(
                                    value = "${libState.dailyStreakDays}",
                                    label = if (strings.isEnglish) "Streak" else "أيام قراءة",
                                    accent = WarmGoldAccent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { libraryViewModel.triggerManualBackup() },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_backup_now_btn")
                            ) {
                                Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.backupNow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            OutlinedButton(
                                onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                shape = RoundedCornerShape(14.dp),
                                border = editorialHairlineBorder(if (isLight) 1f else 0.85f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_restore_backup_btn")
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.restoreBackup, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { backupFolderLauncher.launch(null) },
                                shape = RoundedCornerShape(14.dp),
                                border = editorialHairlineBorder(if (isLight) 1f else 0.85f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.FolderSpecial, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (strings.isEnglish) "Backup Folder" else "مجلد النسخ",
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { libraryViewModel.clearBookHistory() },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.85.dp, ErrorCrimson.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    strings.clearAllHistory,
                                    color = ErrorCrimson,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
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

    if (showResetCounterDialog) {
        AlertDialog(
            onDismissRequest = { showResetCounterDialog = false },
            containerColor = ObsidianSurface,
            title = { Text(strings.resetCounterConfirmTitle, color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(strings.resetCounterConfirmBody, color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetCounterDialog = false
                        scope.launch {
                            repository.resetReadingStats()
                            localMessage = strings.counterResetMsg
                        }
                    }
                ) {
                    Text(strings.reset, color = ErrorCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetCounterDialog = false }) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DesignStyleShowcaseCard(
    style: AppDesignStyle,
    language: AppLanguage,
    isSelected: Boolean,
    activeBadgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWarm = style == AppDesignStyle.WARM_EDITORIAL
    val accentColor = if (isWarm) Color(0xFFD98254) else Color(0xFF64B5F6)
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accentColor else ObsidianOutline.copy(alpha = 0.7f),
        animationSpec = tween(220),
        label = "styleBorder_${style.name}"
    )

    Surface(
        color = if (isSelected) EmeraldContainer.copy(alpha = 0.45f) else ObsidianSurfaceVariant,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (isSelected) 2.dp else 0.85.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("design_style_card_${style.name}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Visual Miniature Layout Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isWarm) {
                            Brush.verticalGradient(listOf(Color(0xFFF6EFE2), Color(0xFFEDE2CE)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF0A1120), Color(0xFF162542)))
                        }
                    )
                    .border(
                        width = 0.85.dp,
                        color = if (isWarm) Color(0xFFDFD1B8) else Color(0x6664B5F6),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(8.dp)
            ) {
                if (isWarm) {
                    // Style 1 Mini Preview: Warm Hero Banner + 2-Column Book Covers
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFB36038), Color(0xFF1A2B40))
                                    )
                                )
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(
                                    Modifier
                                        .width(34.dp)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFFF5E6C8))
                                )
                                Box(
                                    Modifier
                                        .width(52.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color.White.copy(alpha = 0.6f))
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF1D3557))
                                    .padding(6.dp)
                            ) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth(0.75f)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0xFFE5BD79))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF9E4B2E))
                                    .padding(6.dp)
                            ) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth(0.6f)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0xFFF3D5B5))
                                )
                            }
                        }
                    }
                } else {
                    // Style 2 Mini Preview: Midnight Glass Masthead + Luminous Glass Book Shelf
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF152544))
                                .border(0.75.dp, Color(0x8864B5F6), RoundedCornerShape(9.dp))
                                .padding(horizontal = 7.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Box(
                                        Modifier
                                            .width(34.dp)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(0xFF90CAF9))
                                    )
                                    Box(
                                        Modifier
                                            .width(50.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color.White.copy(alpha = 0.55f))
                                    )
                                }
                                Box(
                                    Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF64B5F6))
                                )
                            }
                        }

                        // Horizontal glass book covers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            listOf(
                                Color(0xFF1B4F8A) to Color(0xFF64B5F6),
                                Color(0xFF4B2E83) to Color(0xFFA78BFA),
                                Color(0xFF0E5A6A) to Color(0xFF4DD0E1)
                            ).forEach { (bg, glow) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bg)
                                        .border(0.6.dp, glow.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                        .padding(5.dp)
                                ) {
                                    Box(
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(glow)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = style.label(language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) EmeraldPrimary else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Surface(
                        color = EmeraldPrimary,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = activeBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialSettingsGroup(
    title: String,
    subtitle: String,
    leadingIcon: ImageVector? = null,
    cardModifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isLight = ActiveAppTheme.currentMode == AppThemeMode.LIGHT
    val isGlass = ActiveAppTheme.currentDesignStyle == AppDesignStyle.MIDNIGHT_GLASS

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = if (isGlass) BorderStroke(1.dp, GlassGlowBorder) else editorialHairlineBorder(if (isLight) 0.9f else 0.7f),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp),
            shape = RoundedCornerShape(22.dp),
            modifier = cardModifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(EmeraldContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = EmeraldPrimary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ThemePreviewCard(
    mode: AppThemeMode,
    language: AppLanguage,
    isSelected: Boolean,
    icon: ImageVector,
    previewBg: Color,
    previewSurface: Color,
    previewText: Color,
    previewAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) EmeraldContainer.copy(alpha = 0.5f) else ObsidianSurfaceVariant,
        animationSpec = tween(220),
        label = "themeCardBg_${mode.name}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) EmeraldPrimary else ObsidianOutline.copy(alpha = 0.7f),
        animationSpec = tween(220),
        label = "themeCardBorder_${mode.name}"
    )

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (isSelected) 1.75.dp else 0.75.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_${mode.name}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(previewBg)
                    .border(0.75.dp, previewAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(7.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .fillMaxWidth(0.55f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(previewText.copy(alpha = 0.85f))
                        )
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(previewAccent)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(previewSurface)
                            .padding(horizontal = 5.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 3.dp, height = 14.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(previewAccent)
                            )
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .fillMaxWidth(0.72f)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(previewText.copy(alpha = 0.55f))
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .height(9.dp)
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(999.dp))
                            .background(previewSurface)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(previewAccent)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) EmeraldPrimary else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = mode.label(language),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) EmeraldPrimary else TextPrimary
                )
            }
        }
    }
}

@Composable
private fun EditorialStatColumn(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
