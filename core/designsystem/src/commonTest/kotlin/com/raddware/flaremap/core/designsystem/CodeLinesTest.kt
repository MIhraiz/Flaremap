package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertTrue

private const val LABEL = "Log"
private const val PAGES = 20

/** Well over the lines the block shows at once, far under the lines twenty pages pass. */
private const val MOST_DRAWN = 60

/** The code block of a long text draws its lines as they come into view, and scrolls by page from the keyboard. */
class CodeLinesTest {
    private val lines = List(5_000) { "line $it" }

    @Test
    fun onlyTheLinesInViewAreDrawn() = runComposeUiTest {
        setContent { AppTheme(darkTheme = false) { AppCodeBlock(lines, LABEL, Modifier.width(328.dp)) } }

        onNodeWithText("line 0").assertExists()
        onNodeWithText("line 4999").assertDoesNotExist()
    }

    @Test
    fun pageDownAndPageUpScrollTheFocusedBlock() = runComposeUiTest {
        setContent { AppTheme(darkTheme = false) { AppCodeBlock(lines, LABEL, Modifier.width(328.dp)) } }
        val block = onNodeWithContentDescription(LABEL)
        block.requestFocus()
        block.assertIsFocused()

        block.performKeyInput { pressKey(Key.PageDown) }
        waitForIdle()
        // A line just scrolled past may stay composed, out of view.
        onNodeWithText("line 0").assertIsNotDisplayed()

        block.performKeyInput { pressKey(Key.PageUp) }
        waitForIdle()
        onNodeWithText("line 0").assertIsDisplayed()
    }

    @Test
    fun theLinesScrolledPastAreLetGo() = runComposeUiTest {
        setContent { AppTheme(darkTheme = false) { AppCodeBlock(lines, LABEL, Modifier.width(328.dp)) } }
        val block = onNodeWithContentDescription(LABEL)
        block.requestFocus()

        repeat(PAGES) {
            block.performKeyInput { pressKey(Key.PageDown) }
            waitForIdle()
        }

        onNodeWithText("line 0").assertDoesNotExist()
        val drawn = onAllNodes(hasText("line ", substring = true)).fetchSemanticsNodes().size
        assertTrue(drawn < MOST_DRAWN, "$drawn lines are composed after $PAGES pages")
    }
}
