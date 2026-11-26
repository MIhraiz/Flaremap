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
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The desktop app as `main` starts it: the real graph and the Swing main dispatcher (KMP-04). The demo's
 * Processor navigates through `DemoNavigation`, which `:composeApp` implements over `AppNavigator`.
 */
class DesktopAppTest {
    @AfterTest
    fun stop() {
        stopKoin()
    }

    @Test
    fun theDemoOpensItsDetailAndGoesBackThroughTheAppNavigation() = runComposeUiTest {
        startFlaremap()
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { App() }
        }

        onNodeWithText("Open detail").performClick()
        awaitText("Detail 1")

        onNodeWithText("Back").performClick()
        awaitText("Open detail")
    }

    private fun ComposeUiTest.awaitText(text: String) {
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
