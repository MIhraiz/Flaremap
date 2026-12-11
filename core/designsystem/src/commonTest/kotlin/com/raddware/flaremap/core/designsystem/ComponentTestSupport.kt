package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.math.abs
import kotlin.math.roundToInt

/** How far a channel may be from the expected colour at an antialiased edge, such as a ring or a thin line. */
internal const val EDGE_TOLERANCE = 0.06f

/** How far a flat fill may be from the expected colour; neighbouring tokens differ by about 0.024. */
internal const val FILL_TOLERANCE = 0.01f

/** The tag of the surface a focus test frames its control in, so the ring outside the control is captured. */
internal const val FRAME_TAG = "frame"

internal const val LONG_LABEL = "A label long enough to need more than one line at twice the font size"

/**
 * [content] in the app theme, at [fontScale] and in [language], which sets the direction: a test asks for Arabic to see
 * right to left, as the app does (ADR 0012, S135).
 */
@Composable
internal fun Themed(
    fontScale: Float = 1f,
    language: AppLanguage = AppLanguage.English,
    reducedMotion: Boolean = false,
    appDensity: AppDensity = AppDensity.Default,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
        AppTheme(
            darkTheme = false,
            reducedMotion = reducedMotion,
            density = appDensity,
            language = language,
            content = content,
        )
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

/** Whether each colour channel is within [tolerance] of [other]'s, and the pixel is mostly opaque. */
internal fun Color.isNear(other: Color, tolerance: Float): Boolean = abs(red - other.red) < tolerance &&
    abs(green - other.green) < tolerance &&
    abs(blue - other.blue) < tolerance &&
    alpha > 0.5f

/** How far [inner]'s start edge is from [outer]'s, in [direction]. */
internal fun fromStart(outer: DpRect, inner: DpRect, direction: LayoutDirection): Dp = when (direction) {
    LayoutDirection.Ltr -> inner.left - outer.left
    LayoutDirection.Rtl -> outer.right - inner.right
}

/** How far [inner]'s end edge is from [outer]'s, in [direction]. */
internal fun fromEnd(outer: DpRect, inner: DpRect, direction: LayoutDirection): Dp = when (direction) {
    LayoutDirection.Ltr -> outer.right - inner.right
    LayoutDirection.Rtl -> inner.left - outer.left
}

/**
 * Whether the light `onSurface` is painted [FocusRingOffset] plus half the ring outside the start edge of the node
 * tagged [controlTag], at its vertical middle, inside the surface tagged [FRAME_TAG] (left to right only).
 */
internal fun ComposeUiTest.ringIsDrawn(controlTag: String): Boolean {
    val frame = onNodeWithTag(FRAME_TAG).getBoundsInRoot()
    val control = onNodeWithTag(controlTag).getBoundsInRoot()
    val pixels = onNodeWithTag(FRAME_TAG).captureToImage().toPixelMap()
    val scale = pixels.width / frame.width.value
    val ringCentre = control.left - frame.left - FocusRingOffset - FocusRingWidth / 2
    val x = (ringCentre.value * scale).roundToInt()
    val y = ((control.top - frame.top + control.height / 2).value * scale).roundToInt()
    return pixels[x, y].isNear(AppThemeSpec.light.colors.onSurface, EDGE_TOLERANCE)
}

/** The language a test asks for to lay out in this direction: Arabic for right to left, English for left to right. */
internal val LayoutDirection.language: AppLanguage
    get() = when (this) {
        LayoutDirection.Ltr -> AppLanguage.English
        LayoutDirection.Rtl -> AppLanguage.Arabic
    }
