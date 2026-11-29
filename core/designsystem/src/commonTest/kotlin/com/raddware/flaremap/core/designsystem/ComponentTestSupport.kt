package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
