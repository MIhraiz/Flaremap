package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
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
 * is the gap demo, whose ViewModel and application scope come from the real graph.
 */
class DesktopAppTest {
    @AfterTest
    fun stop() {
        stopKoin()
    }

    @Test
    fun theGapDemoRunsACaseOnTheRealGraphAndTheSwingMainDispatcher() = runComposeUiTest {
        assertIs<TestDirectories>(startTestApp().get<AppDirectories>())
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { App() }
        }

        awaitText("1. Processor throws")
        onNodeWithText("1. Processor throws").performClick()
        awaitText("Store stopped: IllegalStateException")

        onNodeWithText("Candidate").performClick()
        awaitText("Not run")
        onNodeWithText("1. Processor throws").performClick()
        awaitText("Failure reported · still working")
    }

    private fun ComposeUiTest.awaitText(text: String) {
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
