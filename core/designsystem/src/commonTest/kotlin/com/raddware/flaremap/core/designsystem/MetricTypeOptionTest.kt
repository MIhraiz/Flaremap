package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SCALE = "Scale 0 to 10"
private const val COUNT = "Count"
private val IsRadio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

/** A11Y-01, A11Y-03, A11Y-04 and UI-15 for the metric editor's type tile (S854). */
@OptIn(ExperimentalTestApi::class)
class MetricTypeOptionTest {
    private fun ComposeUiTest.heightOf(text: String): Dp =
        onNode(IsRadio and hasText(text)).getUnclippedBoundsInRoot().let { it.bottom - it.top }

    @Test
    fun anOptionIsOneRadioButtonNamedByItsLabelThatIsChosenByAClick() = runComposeUiTest {
        var chosen by mutableStateOf(SCALE)
        setContent {
            Themed {
                AppRadioGroup {
                    Row {
                        for ((label, icon) in listOf(SCALE to AppIcons.Scale, COUNT to AppIcons.Count)) {
                            AppMetricTypeOption(
                                icon,
                                label,
                                chosen == label,
                                { chosen = label },
                                Modifier.width(160.dp),
                            )
                        }
                    }
                }
            }
        }

        onNode(IsRadio and hasText(SCALE)).assertIsSelected()
        onNode(IsRadio and hasText(COUNT)).assertIsNotSelected().performClick()
        onNode(IsRadio and hasText(COUNT)).assertIsSelected()
        onNode(IsRadio and hasText(SCALE)).assertIsNotSelected()
    }

    @Test
    fun theChosenTileHasA3dpPrimaryRingAndACheckAndTheOtherHasNeither() = runComposeUiTest {
        var colors: AppColors? = null
        setContent {
            Themed {
                colors = AppTheme.colors
                Row {
                    AppMetricTypeOption(AppIcons.Scale, SCALE, true, {}, Modifier.width(160.dp))
                    AppMetricTypeOption(AppIcons.Count, COUNT, false, {}, Modifier.width(160.dp))
                }
            }
        }
        val theme = colors ?: error("no theme")

        val chosen = onNode(IsRadio and hasText(SCALE)).captureToImage().toPixelMap()
        val other = onNode(IsRadio and hasText(COUNT)).captureToImage().toPixelMap()
        assertTrue(chosen[chosen.width / 2, 2].isNear(theme.primary, EDGE_TOLERANCE), "a ring 3dp thick")
        assertFalse(other[other.width / 2, 2].isNear(theme.primary, EDGE_TOLERANCE), "no ring")
        // The check ends 12dp from the tile's end and is drawn in the middle of its height.
        val checked = { map: androidx.compose.ui.graphics.PixelMap ->
            (map.width - 28..map.width - 13).any { x ->
                (map.height / 2 - 8..map.height / 2 + 8).any { y -> map[x, y].isNear(theme.onSurface, EDGE_TOLERANCE) }
            }
        }
        assertTrue(checked(chosen), "a check at the end")
        assertFalse(checked(other), "no check")
    }

    @Test
    fun theTileIsAtLeast56dpAnd40AtCompactAndGrowsWithItsLabel() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(appDensity = density, fontScale = scale) {
                AppMetricTypeOption(AppIcons.Scale, SCALE, true, {}, Modifier.width(160.dp))
            }
        }

        assertEquals(56.dp, heightOf(SCALE))
        density = AppDensity.Compact
        waitForIdle()
        assertEquals(40.dp, heightOf(SCALE), "Compact")
        scale = 2f
        waitForIdle()
        assertTrue(heightOf(SCALE) > 40.dp, "200% text: ${heightOf(SCALE)}")
    }
}
