package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AppTest {
    @Test
    fun rootFillsTheSpaceItIsGiven() = runComposeUiTest {
        setContent {
            Box(Modifier.fillMaxSize().testTag("parent")) {
                App(Modifier.testTag("root"))
            }
        }

        val root = onNodeWithTag("root").assertIsDisplayed()
        assertEquals(onNodeWithTag("parent").getBoundsInRoot(), root.getBoundsInRoot())
    }
}
