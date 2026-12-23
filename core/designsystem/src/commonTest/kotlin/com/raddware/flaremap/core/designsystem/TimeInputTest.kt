package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val EVENING = 20 * 60
private const val OUTER = "outer"

/** The time input of onboarding's reminder step (UI-17, S923, S1019). */
class TimeInputTest {
    /** The time given is not sent back; a typed minute is sent with the hour, in minutes after midnight. */
    @Test
    fun itSendsEachChangeAsMinutesAfterMidnight() = runComposeUiTest {
        val changes = mutableListOf<Int>()
        setContent { Themed { AppTimeInput(minuteOfDay = EVENING, onChange = { changes += it }) } }
        waitForIdle()

        // The second field is the minute's, at either clock.
        onAllNodes(hasSetTextAction())[1].performTextReplacement("30")
        waitForIdle()

        assertEquals(listOf(EVENING + 30), changes)
    }

    /**
     * S922, A11Y-01, for the owner's decision (`UNVERIFIED.md`): Material draws AM and PM 52 x 34dp, and Compose widens
     * each one's touch area to 48dp high, centred on it, so the two touch areas overlap. In English at the 12 hour
     * clock, which the desktop test locale uses.
     */
    @Test
    fun amAndPmAre34HighWithTouchAreas48High() = runComposeUiTest {
        setContent { Themed { AppTimeInput(minuteOfDay = EVENING, onChange = {}) } }
        waitForIdle()

        for (label in listOf("AM", "PM")) {
            val node = onNodeWithText(label).fetchSemanticsNode()
            val drawn = with(density) { node.boundsInRoot.height.toDp() }
            val touch = with(density) { node.touchBoundsInRoot.height.toDp() }
            assertTrue(abs((drawn - 34.dp).value) < 1f, "$label is drawn $drawn high")
            assertTrue(touch >= 48.dp, "$label is touched over $touch")
            assertTrue(with(density) { node.touchBoundsInRoot.width.toDp() } >= 48.dp, "$label's touch width")
        }
    }

    @Test
    fun theBoxesAreCentredInTheWidthGiven() = runComposeUiTest {
        setContent {
            Themed {
                Box(Modifier.width(600.dp)) {
                    AppTimeInput(minuteOfDay = EVENING, onChange = {}, modifier = Modifier.testTag(OUTER))
                }
            }
        }

        val outer = onNodeWithTag(OUTER).getUnclippedBoundsInRoot()
        val boxes = onNodeWithTag(TIME_INPUT_TAG).getUnclippedBoundsInRoot()
        assertEquals(600.dp, outer.right - outer.left)
        val offCentre = (boxes.left - outer.left) - (outer.right - boxes.right)
        assertTrue(abs(offCentre.value) < 1f, "off centre by $offCentre")
    }
}
