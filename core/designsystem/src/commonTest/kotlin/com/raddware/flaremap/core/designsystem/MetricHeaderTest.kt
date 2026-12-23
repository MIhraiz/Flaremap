package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val HEADER = "header"
private const val NAME = "Itch"
private const val CLEAR = "Clear"
private const val CLEAR_NAMED = "Clear Itch"
private const val HELPER = "From the last entry"
private val IsButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

private fun texts(helper: String? = null) = AppMetricHeaderTexts(NAME, CLEAR, CLEAR_NAMED, helper)

/** A11Y-01, A11Y-03, A11Y-05, UI-05 and UI-15 for the metric header (`DESIGN_SYSTEM.md` section 11). */
class MetricHeaderTest {
    @Test
    fun clearShowsOnlyWithAValueAndReportsOneClear() = runComposeUiTest {
        var hasValue by mutableStateOf(false)
        var cleared = 0
        setContent { Themed { AppMetricHeader(texts(), hasValue, { cleared++ }) } }

        onNodeWithContentDescription(CLEAR_NAMED).assertDoesNotExist()
        onNodeWithText(CLEAR).assertDoesNotExist()
        hasValue = true
        waitForIdle()
        onNodeWithContentDescription(CLEAR_NAMED).performClick()

        assertEquals(1, cleared)
    }

    @Test
    fun withNoValueTheButtonIsSilentAndIgnoresTaps() = runComposeUiTest {
        var cleared = 0
        setContent { Themed { AppMetricHeader(texts(), false, { cleared++ }, Modifier.testTag(HEADER)) } }

        onNodeWithTag(HEADER).performTouchInput { click(Offset(right - 1f, centerY)) }

        assertEquals(0, cleared)
        onNodeWithTag(METRIC_CLEAR_TAG).assertDoesNotExist()
        onNodeWithContentDescription(CLEAR_NAMED).assertDoesNotExist()
    }

    @Test
    fun theLayoutDoesNotMoveWhenAValueAppears() = runComposeUiTest {
        var hasValue by mutableStateOf(false)
        setContent { Themed { AppMetricHeader(texts(HELPER), hasValue, {}, Modifier.testTag(HEADER)) } }

        fun name() = onNodeWithText(NAME).getUnclippedBoundsInRoot()
        fun header() = onNodeWithTag(HEADER).getUnclippedBoundsInRoot()
        val nameBefore = name()
        val headerBefore = header()
        hasValue = true
        waitForIdle()

        assertEquals(nameBefore, name())
        assertEquals(headerBefore, header())
    }

    @Test
    fun clearIsNamedForTheMetricAndReadAsAButton() = runComposeUiTest {
        setContent { Themed { AppMetricHeader(texts(), hasValue = true, onClear = {}) } }

        onNodeWithContentDescription(CLEAR_NAMED).assert(IsButton)
        onNodeWithText(CLEAR).assertExists()
    }

    @Test
    fun clearIsAtLeastTheThemesTargetAtBothDensities() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent { Themed(appDensity = density) { AppMetricHeader(texts(), hasValue = true, onClear = {}) } }

        for ((profile, target) in listOf(AppDensity.Default to 48.dp, AppDensity.Compact to 40.dp)) {
            density = profile
            waitForIdle()
            val bounds = onNodeWithContentDescription(CLEAR_NAMED).getUnclippedBoundsInRoot()
            assertTrue(bounds.bottom - bounds.top >= target, "$profile high: ${bounds.bottom - bounds.top}")
            assertTrue(bounds.right - bounds.left >= target, "$profile wide: ${bounds.right - bounds.left}")
        }
    }

    @Test
    fun theHelperLineShowsUnderTheNameOnlyWhenGiven() = runComposeUiTest {
        var helper by mutableStateOf<String?>(null)
        setContent { Themed { AppMetricHeader(texts(helper), hasValue = false, onClear = {}) } }

        onNodeWithText(HELPER).assertDoesNotExist()
        helper = HELPER
        waitForIdle()

        val name = onNodeWithText(NAME).getUnclippedBoundsInRoot()
        val line = onNodeWithText(HELPER).getUnclippedBoundsInRoot()
        assertTrue(line.top >= name.bottom, "The helper is under the name")
    }

    @Test
    fun theNameIsAtTheStartAndClearAtTheEndInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(language = direction.language) {
                Box(Modifier.width(WIDTH)) { AppMetricHeader(texts(), hasValue = true, onClear = {}) }
            }
        }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val name = onNodeWithText(NAME).getUnclippedBoundsInRoot().left
            val clear = onNodeWithContentDescription(CLEAR_NAMED).getUnclippedBoundsInRoot().left
            assertEquals(way == LayoutDirection.Ltr, name < clear, "$way")
        }
    }

    @Test
    fun aLongNameWrapsAtTwiceTheTextSizeAndClearStaysInsideTheRow() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        val long = AppMetricHeaderTexts("A metric with a rather long name to wrap", CLEAR, CLEAR_NAMED, HELPER)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(WIDTH).testTag(HEADER)) { AppMetricHeader(long, hasValue = true, onClear = {}) }
            }
        }

        scale = 2f
        waitForIdle()

        val row = onNodeWithTag(HEADER).getUnclippedBoundsInRoot()
        val clear = onNodeWithContentDescription(CLEAR_NAMED).getUnclippedBoundsInRoot()
        assertTrue(clear.right <= row.right && clear.left >= row.left, "Clear is inside the row: $clear in $row")
        val name = onNodeWithText(long.name).getUnclippedBoundsInRoot()
        assertTrue(name.right <= clear.left || name.left >= clear.right, "The name does not run under Clear")
    }

    @Test
    fun aDisabledHeaderIgnoresClear() = runComposeUiTest {
        var cleared = 0
        setContent { Themed { AppMetricHeader(texts(), hasValue = true, onClear = { cleared++ }, enabled = false) } }

        onNodeWithContentDescription(CLEAR_NAMED).assertIsNotEnabled().performClick()

        assertEquals(0, cleared)
    }
}

private val WIDTH = 320.dp
