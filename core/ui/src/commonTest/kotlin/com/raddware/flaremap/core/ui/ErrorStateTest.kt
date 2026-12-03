package com.raddware.flaremap.core.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ErrorStateTest {
    @Test
    fun showsItsIconAboveItsMessageAndItsOneAction() = runComposeUiTest {
        var taps = 0
        setContent {
            Themed {
                ErrorState(
                    message = "Items did not load",
                    action = ErrorStateAction("Try again", onClick = { taps++ }, icon = AppIcons.Retry),
                )
            }
        }

        assertIconAbove("Items did not load")
        onAllNodes(hasClickAction()).assertCountEquals(1)
        onNodeWithText("Try again").performClick()
        assertEquals(1, taps)
    }

    @Test
    fun anActionWithoutAnIconAndAnotherIconAreShown() = runComposeUiTest {
        var taps = 0
        setContent {
            Themed {
                ErrorState(
                    message = "This item was removed",
                    action = ErrorStateAction("Back", onClick = { taps++ }),
                    icon = AppIcons.Info,
                )
            }
        }

        assertIconAbove("This item was removed")
        onNodeWithText("Back").performClick()
        assertEquals(1, taps)
    }

    private fun ComposeUiTest.assertIconAbove(message: String) {
        val icon = onNodeWithTag(ERROR_ICON_TAG, useUnmergedTree = true).getBoundsInRoot()
        val text = onNodeWithText(message).getBoundsInRoot()
        assertTrue(icon.bottom <= text.top, "The icon sits above the message")
    }
}
