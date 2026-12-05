package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.crash_banner_title
import org.jetbrains.compose.resources.getString
import org.koin.core.Koin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val DEBUG_PROPERTY = "flaremap.debug"

/**
 * The overlay as the root draws it, in a debug build as `:desktopApp:run` starts it: with the debug tools compiled in,
 * a failure told to the graph's sink shows the banner over the app; without them the overlay draws nothing (ADR 0010,
 * decision 3). A desktop test, because only the desktop's build kind is a system property a test can set.
 */
class DesktopCrashOverlayTest {
    private lateinit var koin: Koin

    @BeforeTest
    fun start() {
        System.setProperty(DEBUG_PROPERTY, "true")
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        stopKoin()
        System.clearProperty(DEBUG_PROPERTY)
    }

    @Test
    fun aToldFailureShowsTheBannerOverTheAppOnlyWithTheDebugTools() = runComposeUiTest {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { App() }
        }
        val title = hasText(getString(Res.string.crash_banner_title), substring = true)
        onNode(title).assertDoesNotExist()

        koin.get<CrashSink>().tell(IllegalStateException("sample failure"))

        if (DebugTools.IS_COMPILED_IN) {
            waitUntil { onAllNodes(title).fetchSemanticsNodes().size == 1 }
            onNodeWithText("IllegalStateException: sample failure", substring = true).assertExists()
        } else {
            waitForIdle()
            assertEquals(0, onAllNodes(title).fetchSemanticsNodes().size)
        }
    }
}
