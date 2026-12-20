package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import kotlin.test.Test
import kotlin.test.assertTrue

private const val ROW = "count-row"

/** The count row (settings design, "What is stored"; A11Y-03). */
class CountRowTest {
    @Test
    fun theTitleAndTheCountAreReadAsOneTextWithNoAction() = runComposeUiTest {
        setContent { Themed { AppCountRow("Check-ins", "2,100", AppIcons.Scale, Modifier.testTag(ROW)) } }

        onNodeWithTag(ROW).assertTextEquals("Check-ins", "2,100").assertHasNoClickAction()
        assertTrue(onNodeWithTag(ROW).getBoundsInRoot().height >= 56.dp)
    }
}
