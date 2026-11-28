package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.data.local.AppDesignStyle
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode

object ActiveAppTheme {
    var currentMode by mutableStateOf(AppThemeMode.AMOLED)
    var currentDesignStyle by mutableStateOf(AppDesignStyle.WARM_EDITORIAL)
    var currentLanguage by mutableStateOf(AppLanguage.ARABIC)
}

val isMidnightGlass: Boolean
    get() = ActiveAppTheme.currentDesignStyle == AppDesignStyle.MIDNIGHT_GLASS

// Canvas background
val AmoledBlack: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF000000)
            AppThemeMode.DARK -> Color(0xFF101722) // Deep warm editorial navy
            AppThemeMode.LIGHT -> Color(0xFFF6EFE2) // Warm parchment cream
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF000000)
            AppThemeMode.DARK -> Color(0xFF0A1120) // Deep twilight midnight navy
            AppThemeMode.LIGHT -> Color(0xFFEEF3FA) // Crisp frost ice blue
        }
    }

val CanvasGradientBottom: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF080A0E)
            AppThemeMode.DARK -> Color(0xFF151E2B)
            AppThemeMode.LIGHT -> Color(0xFFEDE3D1)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF070E1B)
            AppThemeMode.DARK -> Color(0xFF131F38)
            AppThemeMode.LIGHT -> Color(0xFFE1EBF7)
        }
    }

val ObsidianSurface: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF10141B)
            AppThemeMode.DARK -> Color(0xFF192230)
            AppThemeMode.LIGHT -> Color(0xFFFFFDF8) // Ivory paper card
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xCC10192B) // Frosted dark glass
            AppThemeMode.DARK -> Color(0xCC16223A)
            AppThemeMode.LIGHT -> Color(0xE6FFFFFF) // Frosted bright glass
        }
    }

val ObsidianSurfaceVariant: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF181F29)
            AppThemeMode.DARK -> Color(0xFF222D3D)
            AppThemeMode.LIGHT -> Color(0xFFEEE5D5)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xCC162236)
            AppThemeMode.DARK -> Color(0xCC1E2D4A)
            AppThemeMode.LIGHT -> Color(0xDCE3EDF8)
        }
    }

val ObsidianElevated: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF212936)
            AppThemeMode.DARK -> Color(0xFF2A3649)
            AppThemeMode.LIGHT -> Color(0xFFE5D9C3)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xE01D2D48)
            AppThemeMode.DARK -> Color(0xE025385A)
            AppThemeMode.LIGHT -> Color(0xF0D7E5F5)
        }
    }

val ObsidianOutline: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF2C3442)
            AppThemeMode.DARK -> Color(0xFF344154)
            AppThemeMode.LIGHT -> Color(0xFFDFD3BE)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0x4064B5F6) // Luminous cyan glass hairline
            AppThemeMode.DARK -> Color(0x4574B9FF)
            AppThemeMode.LIGHT -> Color(0x402B6CB0)
        }
    }

// Primary Accent: Warm Copper Terracotta (Style 1) vs Luminous Sky Cyan (Style 2)
val EmeraldPrimary: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFFE2966B) // Warm Terracotta Copper
            AppThemeMode.DARK -> Color(0xFFDC8D61)
            AppThemeMode.LIGHT -> Color(0xFFB36038)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF64B5F6) // Luminous Sky Cyan
            AppThemeMode.DARK -> Color(0xFF6BC0FF)
            AppThemeMode.LIGHT -> Color(0xFF1B6CA8)
        }
    }

val EmeraldBright: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFFF0B38E)
            AppThemeMode.DARK -> Color(0xFFECA982)
            AppThemeMode.LIGHT -> Color(0xFF8F4926)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFFA78BFA) // Soft Lavender Glow
            AppThemeMode.DARK -> Color(0xFFB39DFF)
            AppThemeMode.LIGHT -> Color(0xFF6344C6)
        }
    }

val EmeraldContainer: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF332219)
            AppThemeMode.DARK -> Color(0xFF3A271D)
            AppThemeMode.LIGHT -> Color(0xFFF5E1D3)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF152A44)
            AppThemeMode.DARK -> Color(0xFF1A3454)
            AppThemeMode.LIGHT -> Color(0xFFD6E9FB)
        }
    }

val OnEmeraldContainer: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFFFCE7D8)
            AppThemeMode.DARK -> Color(0xFFFCE7D8)
            AppThemeMode.LIGHT -> Color(0xFF4A220F)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFFE0F2FE)
            AppThemeMode.DARK -> Color(0xFFE0F2FE)
            AppThemeMode.LIGHT -> Color(0xFF0E3554)
        }
    }

// Secondary / Tertiary Accent: Antique Gold (Style 1) vs Soft Lavender (Style 2)
val WarmGoldAccent: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFFE5BD79)
            AppThemeMode.DARK -> Color(0xFFDFB56E)
            AppThemeMode.LIGHT -> Color(0xFF9F7332)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFFA78BFA)
            AppThemeMode.DARK -> Color(0xFFB29BFF)
            AppThemeMode.LIGHT -> Color(0xFF6B4ED6)
        }
    }

val WarmGoldContainer: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF2D2415)
            AppThemeMode.DARK -> Color(0xFF352B19)
            AppThemeMode.LIGHT -> Color(0xFFF3E4C6)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF211B3C)
            AppThemeMode.DARK -> Color(0xFF28214A)
            AppThemeMode.LIGHT -> Color(0xFFE7E0FC)
        }
    }

// Hero Gradient & Studio Colors (Distinct & Vivid across ALL modes including AMOLED)
val HeroNavyDeep: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> Color(0xFF19283B)
        AppDesignStyle.MIDNIGHT_GLASS -> Color(0xFF111D35)
    }

val HeroNavyMid: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> Color(0xFF263B54)
        AppDesignStyle.MIDNIGHT_GLASS -> Color(0xFF1A2D4F)
    }

val StudioGradientStart: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> Color(0xFF9E5331) // Rich Warm Copper
        AppDesignStyle.MIDNIGHT_GLASS -> Color(0xFF132645) // Deep Indigo Glass
    }

val StudioGradientEnd: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> Color(0xFF1A2B40) // Deep Editorial Navy
        AppDesignStyle.MIDNIGHT_GLASS -> Color(0xFF231C42) // Twilight Violet Glass
    }

val GlassGlowBorder: Color
    get() = when (ActiveAppTheme.currentMode) {
        AppThemeMode.LIGHT -> Color(0x661B6CA8)
        else -> Color(0x7064B5F6)
    }

// Floating Dock Surface
val FloatingDockSurface: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF141B25)
            AppThemeMode.DARK -> Color(0xFF1E2939)
            AppThemeMode.LIGHT -> Color(0xFFFFFBF3)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xEB0E182B)
            AppThemeMode.DARK -> Color(0xEB14223B)
            AppThemeMode.LIGHT -> Color(0xF0FFFFFF)
        }
    }

val TextPrimary: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFFF5F0E6)
            AppThemeMode.DARK -> Color(0xFFF3EEE4)
            AppThemeMode.LIGHT -> Color(0xFF1B232E)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFFF0F6FF)
            AppThemeMode.DARK -> Color(0xFFEFF5FF)
            AppThemeMode.LIGHT -> Color(0xFF0F1B2E)
        }
    }

val TextSecondary: Color
    get() = when (ActiveAppTheme.currentDesignStyle) {
        AppDesignStyle.WARM_EDITORIAL -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFFA7B0BC)
            AppThemeMode.DARK -> Color(0xFFA4AFBC)
            AppThemeMode.LIGHT -> Color(0xFF5C636D)
        }
        AppDesignStyle.MIDNIGHT_GLASS -> when (ActiveAppTheme.currentMode) {
            AppThemeMode.AMOLED -> Color(0xFF93ADC9)
            AppThemeMode.DARK -> Color(0xFF97B2CF)
            AppThemeMode.LIGHT -> Color(0xFF4A607A)
        }
    }

val ErrorCrimson: Color
    get() = when (ActiveAppTheme.currentMode) {
        AppThemeMode.LIGHT -> Color(0xFFB84242)
        else -> Color(0xFFE57373)
    }

// Sepia Reading Palette
val SepiaBackground = Color(0xFFF4ECD8)
val SepiaSurface = Color(0xFFEDE2C8)
val SepiaText = Color(0xFF3B2F2F)

// 4 Soft Natural Semantic Highlight Colors
val HighlightYellow = Color(0xFFE9C46A)
val HighlightGreen = Color(0xFF8AB17D)
val HighlightBlue = Color(0xFF7CA1B8)
val HighlightRed = Color(0xFFE07A7A)

// Curated Rich Book Cover Gradients (auto-assigned deterministically per book URI/title)
data class BookCoverStyle(
    val top: Color,
    val bottom: Color,
    val accent: Color
)

val EditorialBookCoverPalette: List<BookCoverStyle> = listOf(
    BookCoverStyle(Color(0xFF1D3557), Color(0xFF102036), Color(0xFFE5BD79)), // Royal Navy + Gold
    BookCoverStyle(Color(0xFF9E4B2E), Color(0xFF5D2918), Color(0xFFF3D5B5)), // Warm Terracotta
    BookCoverStyle(Color(0xFF1F4E46), Color(0xFF102B27), Color(0xFFD8B87E)), // Deep Forest Emerald
    BookCoverStyle(Color(0xFF6B2D3E), Color(0xFF3B1621), Color(0xFFF0C9A0)), // Burgundy Wine
    BookCoverStyle(Color(0xFF3E4C5E), Color(0xFF212B37), Color(0xFFA9CDE0)), // Slate Indigo
    BookCoverStyle(Color(0xFF8C6239), Color(0xFF4D331B), Color(0xFFF7E2B8)), // Antique Bronze
    BookCoverStyle(Color(0xFF2B4A6F), Color(0xFF162940), Color(0xFF8CC4E8)), // Aegean Blue
    BookCoverStyle(Color(0xFF4E3D5C), Color(0xFF2A2033), Color(0xFFDCC6F2))  // Royal Plum
)

val GlassBookCoverPalette: List<BookCoverStyle> = listOf(
    BookCoverStyle(Color(0xFF1B4F8A), Color(0xFF0E2647), Color(0xFF64B5F6)), // Electric Sapphire
    BookCoverStyle(Color(0xFF4B2E83), Color(0xFF221442), Color(0xFFA78BFA)), // Twilight Amethyst
    BookCoverStyle(Color(0xFF0E5A6A), Color(0xFF072C36), Color(0xFF4DD0E1)), // Deep Teal Cyan
    BookCoverStyle(Color(0xFF8A3E2B), Color(0xFF441B12), Color(0xFFFFAB91)), // Sunset Amber
    BookCoverStyle(Color(0xFF1C5E48), Color(0xFF0B2F23), Color(0xFF69F0AE)), // Aurora Jade
    BookCoverStyle(Color(0xFF702854), Color(0xFF381129), Color(0xFFF48FB1)), // Nebula Rose
    BookCoverStyle(Color(0xFF28417A), Color(0xFF122042), Color(0xFF82B1FF)), // Cobalt Night
    BookCoverStyle(Color(0xFF5E471C), Color(0xFF2E220B), Color(0xFFFFD54F))  // Starlight Gold
)

fun bookCoverStyleFor(key: String, designStyle: AppDesignStyle = ActiveAppTheme.currentDesignStyle): BookCoverStyle {
    val palette = if (designStyle == AppDesignStyle.MIDNIGHT_GLASS) {
        GlassBookCoverPalette
    } else {
        EditorialBookCoverPalette
    }
    val hash = (key.hashCode() and 0x7FFFFFFF)
    return palette[hash % palette.size]
}
