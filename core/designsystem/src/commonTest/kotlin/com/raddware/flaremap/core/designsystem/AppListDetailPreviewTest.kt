package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The preview of two panes draws what the scene draws: the list 320dp wide, 16dp in, and the detail 16dp after it. */
class AppListDetailPreviewTest {
    @Test
    fun theDetailIsBesideTheList() = runComposeUiTest {
        setContent {
            AppListDetailPreview(
                config = PreviewConfig.Light,
                list = { BasicText("list", Modifier.fillMaxSize().testTag("list")) },
                detail = { BasicText("detail", Modifier.fillMaxSize().testTag("detail")) },
            )
        }

        val list = onNodeWithTag("list").getUnclippedBoundsInRoot()
        assertEquals(16f, list.left.value)
        assertEquals(336f, list.right.value)
        assertEquals(352f, onNodeWithTag("detail").getUnclippedBoundsInRoot().left.value)
    }
}
