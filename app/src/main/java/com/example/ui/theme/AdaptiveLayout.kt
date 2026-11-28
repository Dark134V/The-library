package com.example.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AdaptiveLayoutTier {
    COMPACT,
    MEDIUM,
    EXPANDED
}

data class AdaptiveWindowSpec(
    val maxWidth: Dp,
    val maxHeight: Dp,
    val tier: AdaptiveLayoutTier,
    val useNavigationRail: Boolean,
    val isTwoPane: Boolean,
    val isWideSupportingPane: Boolean,
    val bookGridColumns: Int
) {
    companion object {
        fun fromDimensions(maxWidth: Dp, maxHeight: Dp): AdaptiveWindowSpec {
            val tier = when {
                maxWidth >= 840.dp -> AdaptiveLayoutTier.EXPANDED
                maxWidth >= 600.dp -> AdaptiveLayoutTier.MEDIUM
                else -> AdaptiveLayoutTier.COMPACT
            }
            val columns = when {
                maxWidth >= 1000.dp -> 3
                maxWidth >= 600.dp -> 2
                else -> 1
            }
            return AdaptiveWindowSpec(
                maxWidth = maxWidth,
                maxHeight = maxHeight,
                tier = tier,
                useNavigationRail = maxWidth >= 600.dp,
                isTwoPane = maxWidth >= 720.dp,
                isWideSupportingPane = maxWidth >= 840.dp,
                bookGridColumns = columns
            )
        }
    }
}
