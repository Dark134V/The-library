package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.AppDesignStyle
import com.example.data.local.AppThemeMode

// Style 1: Warm Editorial (Copper Terracotta + Deep Navy + Antique Gold)
private val WarmAmoledScheme = darkColorScheme(
    primary = Color(0xFFE2966B),
    onPrimary = Color(0xFF231107),
    primaryContainer = Color(0xFF332219),
    onPrimaryContainer = Color(0xFFFCE7D8),
    secondary = Color(0xFF93B8D4),
    onSecondary = Color(0xFF0C1A26),
    secondaryContainer = Color(0xFF1B2B3D),
    onSecondaryContainer = Color(0xFFEAF2F8),
    tertiary = Color(0xFFE5BD79),
    onTertiary = Color(0xFF261C0B),
    tertiaryContainer = Color(0xFF2D2415),
    onTertiaryContainer = Color(0xFFF7E7C9),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F0E6),
    surface = Color(0xFF10141B),
    onSurface = Color(0xFFF5F0E6),
    surfaceVariant = Color(0xFF181F29),
    onSurfaceVariant = Color(0xFFA7B0BC),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF10141B),
    surfaceContainer = Color(0xFF181F29),
    surfaceContainerHigh = Color(0xFF212936),
    surfaceContainerHighest = Color(0xFF2B3545),
    outline = Color(0xFF2C3442),
    outlineVariant = Color(0xFF1E2530),
    error = Color(0xFFE57373),
    onError = Color(0xFF3B0909)
)

private val WarmDarkScheme = darkColorScheme(
    primary = Color(0xFFDC8D61),
    onPrimary = Color(0xFF231107),
    primaryContainer = Color(0xFF3A271D),
    onPrimaryContainer = Color(0xFFFCE7D8),
    secondary = Color(0xFF8EB4D0),
    onSecondary = Color(0xFF0C1A26),
    secondaryContainer = Color(0xFF203247),
    onSecondaryContainer = Color(0xFFEAF2F8),
    tertiary = Color(0xFFDFB56E),
    onTertiary = Color(0xFF261C0B),
    tertiaryContainer = Color(0xFF352B19),
    onTertiaryContainer = Color(0xFFF7E7C9),
    background = Color(0xFF101722),
    onBackground = Color(0xFFF3EEE4),
    surface = Color(0xFF192230),
    onSurface = Color(0xFFF3EEE4),
    surfaceVariant = Color(0xFF222D3D),
    onSurfaceVariant = Color(0xFFA4AFBC),
    surfaceContainerLowest = Color(0xFF0D131C),
    surfaceContainerLow = Color(0xFF192230),
    surfaceContainer = Color(0xFF222D3D),
    surfaceContainerHigh = Color(0xFF2A3649),
    surfaceContainerHighest = Color(0xFF344257),
    outline = Color(0xFF344154),
    outlineVariant = Color(0xFF263242),
    error = Color(0xFFE57373),
    onError = Color(0xFF3B0909)
)

private val WarmLightScheme = lightColorScheme(
    primary = Color(0xFFB36038),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF5E1D3),
    onPrimaryContainer = Color(0xFF4A220F),
    secondary = Color(0xFF223A54),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDAE4EE),
    onSecondaryContainer = Color(0xFF15273B),
    tertiary = Color(0xFF9F7332),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF3E4C6),
    onTertiaryContainer = Color(0xFF3F2B0D),
    background = Color(0xFFF6EFE2),
    onBackground = Color(0xFF1B232E),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF1B232E),
    surfaceVariant = Color(0xFFEEE5D5),
    onSurfaceVariant = Color(0xFF5C636D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6EFE2),
    surfaceContainer = Color(0xFFEEE5D5),
    surfaceContainerHigh = Color(0xFFE5D9C3),
    surfaceContainerHighest = Color(0xFFDCCEB5),
    outline = Color(0xFFDFD3BE),
    outlineVariant = Color(0xFFE8DFCE),
    error = Color(0xFFB84242),
    onError = Color(0xFFFFFFFF)
)

// Style 2: Midnight Glass (Twilight Navy + Luminous Sky Cyan + Soft Lavender)
private val GlassAmoledScheme = darkColorScheme(
    primary = Color(0xFF64B5F6),
    onPrimary = Color(0xFF061B2E),
    primaryContainer = Color(0xFF152A44),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF180C38),
    secondaryContainer = Color(0xFF211B3C),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = Color(0xFF4DD0E1),
    onTertiary = Color(0xFF042228),
    tertiaryContainer = Color(0xFF0E2C36),
    onTertiaryContainer = Color(0xFFD5F7FB),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF0F6FF),
    surface = Color(0xFF0E1728),
    onSurface = Color(0xFFF0F6FF),
    surfaceVariant = Color(0xFF152136),
    onSurfaceVariant = Color(0xFF93ADC9),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0E1728),
    surfaceContainer = Color(0xFF152136),
    surfaceContainerHigh = Color(0xFF1C2B46),
    surfaceContainerHighest = Color(0xFF253758),
    outline = Color(0xFF2B4366),
    outlineVariant = Color(0xFF1B2C45),
    error = Color(0xFFE57373),
    onError = Color(0xFF3B0909)
)

private val GlassDarkScheme = darkColorScheme(
    primary = Color(0xFF6BC0FF),
    onPrimary = Color(0xFF061B2E),
    primaryContainer = Color(0xFF1A3454),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFFB29BFF),
    onSecondary = Color(0xFF180C38),
    secondaryContainer = Color(0xFF28214A),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = Color(0xFF5CE1E6),
    onTertiary = Color(0xFF042228),
    tertiaryContainer = Color(0xFF123440),
    onTertiaryContainer = Color(0xFFD5F7FB),
    background = Color(0xFF0A1120),
    onBackground = Color(0xFFEFF5FF),
    surface = Color(0xFF142038),
    onSurface = Color(0xFFEFF5FF),
    surfaceVariant = Color(0xFF1B2B48),
    onSurfaceVariant = Color(0xFF97B2CF),
    surfaceContainerLowest = Color(0xFF080E1B),
    surfaceContainerLow = Color(0xFF142038),
    surfaceContainer = Color(0xFF1B2B48),
    surfaceContainerHigh = Color(0xFF233659),
    surfaceContainerHighest = Color(0xFF2D436B),
    outline = Color(0xFF334E78),
    outlineVariant = Color(0xFF223556),
    error = Color(0xFFE57373),
    onError = Color(0xFF3B0909)
)

private val GlassLightScheme = lightColorScheme(
    primary = Color(0xFF1B6CA8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E9FB),
    onPrimaryContainer = Color(0xFF0E3554),
    secondary = Color(0xFF6B4ED6),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7E0FC),
    onSecondaryContainer = Color(0xFF291663),
    tertiary = Color(0xFF0E7A8A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD2F1F5),
    onTertiaryContainer = Color(0xFF07363E),
    background = Color(0xFFEEF3FA),
    onBackground = Color(0xFF0F1B2E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F1B2E),
    surfaceVariant = Color(0xFFE2ECF7),
    onSurfaceVariant = Color(0xFF4A607A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF3FA),
    surfaceContainer = Color(0xFFE2ECF7),
    surfaceContainerHigh = Color(0xFFD7E5F5),
    surfaceContainerHighest = Color(0xFFCADBF0),
    outline = Color(0xFFC2D5EB),
    outlineVariant = Color(0xFFD5E3F2),
    error = Color(0xFFB84242),
    onError = Color(0xFFFFFFFF)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

fun editorialHairlineBorder(alpha: Float = 0.78f): BorderStroke {
    return if (ActiveAppTheme.currentDesignStyle == AppDesignStyle.MIDNIGHT_GLASS) {
        BorderStroke(1.dp, ObsidianOutline.copy(alpha = (alpha * 1.15f).coerceAtMost(1f)))
    } else {
        BorderStroke(0.75.dp, ObsidianOutline.copy(alpha = alpha))
    }
}

private fun resolveColorScheme(style: AppDesignStyle, mode: AppThemeMode): ColorScheme {
    return when (style) {
        AppDesignStyle.WARM_EDITORIAL -> when (mode) {
            AppThemeMode.LIGHT -> WarmLightScheme
            AppThemeMode.DARK -> WarmDarkScheme
            AppThemeMode.AMOLED -> WarmAmoledScheme
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (mode) {
            AppThemeMode.LIGHT -> GlassLightScheme
            AppThemeMode.DARK -> GlassDarkScheme
            AppThemeMode.AMOLED -> GlassAmoledScheme
        }
    }
}

@Composable
fun AlMaktabaTheme(
    themeMode: AppThemeMode = ActiveAppTheme.currentMode,
    designStyle: AppDesignStyle = ActiveAppTheme.currentDesignStyle,
    content: @Composable () -> Unit
) {
    val isLight = themeMode == AppThemeMode.LIGHT
    val colorScheme = resolveColorScheme(designStyle, themeMode)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLight
                controller.isAppearanceLightNavigationBars = isLight
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
