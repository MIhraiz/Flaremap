package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.allDrawableResources
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ICON_TAG = "icon"
private const val ICONS_PER_ROW = 7

/** The icon grid, `DESIGN_SYSTEM.md` section 8.1. */
private const val GRID = 24f

/** Alpha at or below this is a clear pixel; at or above [PAINTED], a painted one. */
private const val CLEAR = 0.05f
private const val PAINTED = 0.5f

/** How far a painted channel may be from the tint, for antialiasing and colour conversion. */
private const val CHANNEL_TOLERANCE = 0.02f

/** The icons drawn for left-to-right reading that the app flips right to left (`DESIGN_SYSTEM.md` section 8.6). */
private val MIRRORED = setOf("ic_back", "ic_forward", "ic_coach", "ic_coach_filled", "ic_exercise")

/** UI-04 and UI-05 for the delivered set: every drawable is an icon, each loads and paints, the right ones mirror. */
class AppIconsTest {
    @Test
    fun everyDrawableIsOneIconAndOnlyTheDirectionalOnesMirror() {
        // Themed images (`<name>_light`, `<name>_dark`, ADR 0007) are not icons.
        val drawables = Res.allDrawableResources.filterKeys { it.startsWith("ic_") }
        val byResource = AppIcons.all.associateBy { it.resource }

        assertEquals(AppIcons.all.size, byResource.size, "an icon is listed twice")
        assertEquals(drawables.values.toSet(), byResource.keys, "AppIcons and the drawables differ")
        val mirrored = drawables.filterValues { byResource.getValue(it).mirrorsInRtl }.keys
        assertEquals(MIRRORED, mirrored)
    }

    @Test
    fun everyIconLoadsAndPaints() = runComposeUiTest {
        setContent {
            Themed {
                Column {
                    AppIcons.all.withIndex().chunked(ICONS_PER_ROW).forEach { row ->
                        Row {
                            row.forEach { (index, icon) ->
                                AppIcon(icon, contentDescription = null, Modifier.testTag("$ICON_TAG$index"))
                            }
                        }
                    }
                }
            }
        }

        val blank = AppIcons.all.indices.filter { index -> pixelsOf("$ICON_TAG$index").maxAlpha() < PAINTED }
        assertTrue(blank.isEmpty(), "icons at ${blank.joinToString()} of AppIcons.all paint nothing")
    }

    @Test
    fun theFilledCoachKeepsItsLinesKnockedOut() = runComposeUiTest {
        setContent { Themed { AppIcon(AppIcons.CoachFilled, contentDescription = null, Modifier.testTag(ICON_TAG)) } }
        val pixels = pixelsOf(ICON_TAG)

        // The first line runs from (8, 8) to (16, 10) on the 24 grid, inside the bubble; the bubble is filled below it.
        assertTrue(pixels.alphaAt(12f, 9f) <= CLEAR, "the line is filled; the even-odd fill type was lost")
        assertTrue(pixels.alphaAt(12f, 11f) >= PAINTED, "the bubble between the lines is not filled")
    }

    @Test
    fun theDotsOfInfoAndWarningPaint() = runComposeUiTest {
        setContent {
            Themed {
                Row {
                    AppIcon(AppIcons.Info, contentDescription = null, Modifier.testTag("info"))
                    AppIcon(AppIcons.Warning, contentDescription = null, Modifier.testTag("warning"))
                }
            }
        }

        // Each dot is a 0.01-long line with round caps: at (12, 8) in ic_info and (12, 16.25) in ic_warning.
        assertTrue(pixelsOf("info").alphaAt(12f, 8f) >= PAINTED, "the dot of ic_info is not painted")
        assertTrue(pixelsOf("warning").alphaAt(12f, 16.25f) >= PAINTED, "the dot of ic_warning is not painted")
    }

    @Test
    fun anIconTakesItsTintOrTheContentColourInBothThemes() {
        for (dark in listOf(false, true)) {
            assertPaints(dark, explicit = true)
            assertPaints(dark, explicit = false)
        }
    }

    /** `ic_add` in [dark] or light, tinted `primary` when [explicit], else under content colour `onSurfaceVariant`. */
    private fun assertPaints(dark: Boolean, explicit: Boolean) = runComposeUiTest {
        var expected = Color.Unspecified
        setContent {
            AppTheme(darkTheme = dark) {
                val colors = AppTheme.colors
                expected = if (explicit) colors.primary else colors.onSurfaceVariant
                CompositionLocalProvider(LocalContentColor provides colors.onSurfaceVariant) {
                    val tint = if (explicit) colors.primary else Color.Unspecified
                    AppIcon(AppIcons.Add, contentDescription = null, Modifier.testTag(ICON_TAG), tint = tint)
                }
            }
        }

        // The cross of ic_add: (11, 11) to (13, 13) on the grid is inside both 2px strokes.
        val pixels = pixelsOf(ICON_TAG)
        val painted = pixels[(11.5f * pixels.width / GRID).toInt(), (11.5f * pixels.height / GRID).toInt()]
        val theme = if (dark) "dark" else "light"
        assertTrue(painted.alpha >= PAINTED, "ic_add is not painted in the $theme theme")
        assertTrue(
            abs(painted.red - expected.red) <= CHANNEL_TOLERANCE &&
                abs(painted.green - expected.green) <= CHANNEL_TOLERANCE &&
                abs(painted.blue - expected.blue) <= CHANNEL_TOLERANCE,
            "ic_add is $painted in the $theme theme, not $expected (explicit tint: $explicit)",
        )
    }

    private fun ComposeUiTest.pixelsOf(tag: String): PixelMap = onNodeWithTag(tag).captureToImage().toPixelMap()
}

/** The alpha of the pixel whose top start corner is at ([x], [y]) on the icon's 24 x 24 grid. */
private fun PixelMap.alphaAt(x: Float, y: Float): Float =
    this[(x * width / GRID).toInt(), (y * height / GRID).toInt()].alpha

private fun PixelMap.maxAlpha(): Float {
    var max = 0f
    for (x in 0 until width) {
        for (y in 0 until height) max = maxOf(max, this[x, y].alpha)
    }
    return max
}
