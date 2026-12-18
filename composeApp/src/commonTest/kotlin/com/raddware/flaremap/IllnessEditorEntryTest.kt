package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.entryProvider
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The illness editor's entry finds its ViewModel in the application's graph, given its route (`@InjectedParam`,
 * ADR 0005): the editor of an illness that is not stored says so, which only the route it was given can tell it.
 */
@OptIn(ExperimentalTestApi::class)
class IllnessEditorEntryTest {
    @AfterTest
    fun stop() {
        stopTestApp()
    }

    @Test
    fun theEditorsViewModelIsResolvedWithTheEntrysRoute() = runComposeUiTest {
        startTestApp()
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val entry = entryProvider(builder = appEntries)(IllnessEditorRoute(illnessId = "not-stored"))
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                AppTheme(darkTheme = false) { entry.Content() }
            }
        }

        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(hasText(REMOVED)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(EDIT_TITLE).assertIsDisplayed()
        owner.viewModelStore.clear()
    }

    private companion object {
        const val WAIT_MILLIS = 5_000L

        /** The English editor's words for a saved illness and for one that is not stored. */
        const val EDIT_TITLE = "Edit illness"
        const val REMOVED = "This illness was removed"
    }
}
