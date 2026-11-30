package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

internal const val LONG_LABEL = "A label long enough to need more than one line at twice the font size"

/** [content] in the app theme, at [fontScale] and in [direction]. */
@Composable
internal fun Themed(
    fontScale: Float = 1f,
    direction: LayoutDirection = LayoutDirection.Ltr,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, fontScale),
        LocalLayoutDirection provides direction,
    ) {
        AppTheme(darkTheme = false, reducedMotion = reducedMotion, content = content)
    }
}

/** The alpha-weighted horizontal centre of what is painted, as a share of the width from the left edge. */
internal fun PixelMap.inkCentreX(): Float {
    var ink = 0f
    var moment = 0f
    for (x in 0 until width) {
        for (y in 0 until height) {
            val alpha = this[x, y].alpha
            ink += alpha
            moment += alpha * (x + 0.5f)
        }
    }
    check(ink > 0f) { "nothing is painted" }
    return moment / ink / width
}
