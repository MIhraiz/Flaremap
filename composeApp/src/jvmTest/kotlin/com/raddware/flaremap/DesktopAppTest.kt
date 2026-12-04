package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.raddware.flaremap.core.common.AppDirectories
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertIs

/**
 * The desktop app as `main` starts it: the real graph, over test directories instead of the user's, and the Swing
 * main dispatcher (KMP-04). The root follows the stored logging setting from the real Room database. The start screen
 * is the proof slice's list (C34 step 23), whose ViewModel, and the detail's, come from the real graph.
 */
class DesktopAppTest {
    @AfterTest
    fun stop() {
        stopKoin()
    }

    @Test
    fun theAppStartsOnTheProofListAndOpensAnItemOnTheRealGraphAndTheSwingMainDispatcher() = runComposeUiTest {
        assertIs<TestDirectories>(startTestApp().get<AppDirectories>())
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { App() }
        }

        awaitText("Sample items")
        awaitText("Dune sample")
        onNode(hasText("Dune sample", substring = true) and hasClickAction()).performClick()
        // Dune sample has no text, so its detail shows the empty state (L2), which only the detail draws.
        awaitText("No text yet")
    }

    private fun ComposeUiTest.awaitText(text: String) {
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
