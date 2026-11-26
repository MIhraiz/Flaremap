package com.raddware.flaremap

import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.demo.api.DemoDetailRoute
import com.raddware.flaremap.feature.demo.api.DemoRoute
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals

class AppNavHostTest {
    private val navigator = SnapshotNavigator(First)
    private val cleared = mutableListOf<String>()

    @Test
    fun showsTheRouteOnTopOfTheStack() = runComposeUiTest {
        show()

        onNodeWithTag(FIRST).assertIsDisplayed()

        navigator.navigate(Second(id = "2"))

        onNodeWithTag(SECOND).assertIsDisplayed()
        onNodeWithTag(FIRST).assertDoesNotExist()
    }

    @Test
    fun aNewRouteReplacesTheOldOneWithinAFewFramesBecauseTransitionsAreOff() = runComposeUiTest {
        show()
        mainClock.autoAdvance = false

        navigator.navigate(Second(id = "2"))
        // Without transitions the old route is gone within these frames. The library's iOS default would keep it
        // for 500 ms; its desktop default has no transition, so on the JVM this cannot tell the two apart.
        repeat(FRAMES_WITHOUT_TRANSITION) { mainClock.advanceTimeByFrame() }

        onNodeWithTag(SECOND).assertExists()
        onNodeWithTag(FIRST).assertDoesNotExist()
    }

    @Test
    fun theViewModelOfAnEntryIsClearedWhenTheEntryLeavesTheStack() = runComposeUiTest {
        show()
        navigator.navigate(Second(id = "2"))
        onNodeWithTag(SECOND).assertIsDisplayed()
        assertEquals(emptyList(), cleared)

        navigator.goBack()

        onNodeWithTag(FIRST).assertIsDisplayed()
        runOnIdle { assertEquals(listOf("2"), cleared) }
    }

    @Test
    fun theSavedStateOfAnEntryOutlivesAnEntryShownOnTopOfIt() = runComposeUiTest {
        show()
        onNodeWithTag(FIRST).performClick().assertTextEquals("1")

        navigator.navigate(Second(id = "2"))
        onNodeWithTag(SECOND).assertIsDisplayed()
        navigator.goBack()

        onNodeWithTag(FIRST).assertTextEquals("1")
    }

    @Test
    fun theHostFollowsTheAppNavigatorBecauseItsStackIsSnapshotState() = runComposeUiTest {
        val appNavigator = AppNavigator(ImmediateMainDispatchers)
        show(appNavigator) {
            entry<DemoRoute> { BasicText("root", Modifier.testTag(FIRST)) }
            entry<DemoDetailRoute> { route -> BasicText(route.itemId, Modifier.testTag(SECOND)) }
        }
        onNodeWithTag(FIRST).assertIsDisplayed()

        appNavigator.navigate(DemoDetailRoute(itemId = "2"))

        onNodeWithTag(SECOND).assertTextEquals("2")

        appNavigator.goBack()

        onNodeWithTag(FIRST).assertIsDisplayed()
    }

    private fun ComposeUiTest.show(
        shown: Navigator = navigator,
        entries: EntryProviderScope<NavKey>.() -> Unit = { testEntries() },
    ) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                AppNavHost(navigator = shown, entries = entries)
            }
        }
    }

    private fun EntryProviderScope<NavKey>.testEntries() {
        entry<First> {
            var taps by rememberSaveable { mutableIntStateOf(0) }
            BasicText("$taps", Modifier.testTag(FIRST).clickable { taps++ })
        }
        entry<Second> { route ->
            viewModel { RecordingViewModel(route.id, cleared) }
            BasicText(route.id, Modifier.testTag(SECOND))
        }
    }

    private companion object {
        const val FIRST = "first"
        const val SECOND = "second"
        const val FRAMES_WITHOUT_TRANSITION = 10
    }
}

private data object First : NavKey

private data class Second(val id: String) : NavKey

private class RecordingViewModel(private val id: String, private val cleared: MutableList<String>) : ViewModel() {
    override fun onCleared() {
        cleared += id
    }
}

/** Runs each block at once, on the calling thread, which is the test's UI thread here. */
private object ImmediateMainDispatchers : AppDispatchers {
    private val immediate = object : CoroutineDispatcher() {
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            block.run()
        }
    }
    override val main: CoroutineDispatcher = immediate
    override val default: CoroutineDispatcher = immediate
    override val io: CoroutineDispatcher = immediate
}

/** Applies each call at once, into snapshot state, as `AppNavigator` does on the main dispatcher. */
private class SnapshotNavigator(root: NavKey) : Navigator {
    private val stack = mutableStateListOf(root)

    override val backStack: List<NavKey> get() = stack

    override val canGoBack: Boolean get() = stack.size > 1

    override fun navigate(route: NavKey) {
        stack += route
    }

    override fun goBack() {
        if (canGoBack) stack.removeAt(stack.lastIndex)
    }
}
