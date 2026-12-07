package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.crash_banner_details
import flaremap.composeapp.generated.resources.crash_banner_title
import flaremap.composeapp.generated.resources.crash_record_title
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

    private val back = DirectNavigationEventInput()

    @Test
    fun aToldFailureShowsTheBannerOverTheAppOnlyWithTheDebugTools() = runComposeUiTest {
        showApp()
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

    /**
     * L6 across the root (plan step 34): with a detail open, Back (Escape on desktop) closes the crash record first and
     * leaves the detail; the next Back closes the detail. Only with the debug tools, which draw the record.
     */
    @Test
    fun backClosesTheOpenRecordBeforeTheOpenDetail() = runComposeUiTest {
        if (!DebugTools.IS_COMPILED_IN) return@runComposeUiTest
        val navigator = koin.get<Navigator>()
        showApp()
        koin.get<CrashSink>().tell(IllegalStateException("sample failure"))
        val details = hasText(getString(Res.string.crash_banner_details))
        waitUntil { onAllNodes(details).fetchSemanticsNodes().size == 1 }
        runOnIdle { navigator.navigate(DemoDetailRoute(itemId = "1")) }
        // The navigator queues its changes on the main dispatcher, which waiting for idle does not cover.
        waitUntil { navigator.backStack.toList() == listOf(DemoListRoute, DemoDetailRoute(itemId = "1")) }
        onNode(details).performClick()
        val record = hasText(getString(Res.string.crash_record_title))
        waitUntil { onAllNodes(record).fetchSemanticsNodes().size == 1 }

        runOnIdle { back.backCompleted() }
        // The banner's Store runs on the main dispatcher, which waiting for idle does not cover.
        waitUntil { onAllNodes(record).fetchSemanticsNodes().isEmpty() }

        assertEquals(listOf(DemoListRoute, DemoDetailRoute(itemId = "1")), navigator.backStack)

        runOnIdle { back.backCompleted() }
        waitUntil { navigator.backStack.toList() == listOf(DemoListRoute) }
    }

    /** The root as the platform entries show it, with [back] as the window's back input. */
    private fun ComposeUiTest.showApp() {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { App() }
        }
    }
}
