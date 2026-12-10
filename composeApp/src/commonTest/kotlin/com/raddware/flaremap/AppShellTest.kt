package com.raddware.flaremap

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.shell_exit_hint
import org.koin.core.Koin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The shell on the whole root: the pill and the quick-log button on a compact window (plan S3). */
@OptIn(ExperimentalTestApi::class)
class AppShellTest {
    private lateinit var koin: Koin

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        stopKoin()
    }

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun withApp(
        widthDp: Int = COMPACT_WIDTH,
        entries: EntryProviderScope<NavKey>.() -> Unit = appEntries,
        block: ComposeUiTest.() -> Unit,
    ) = runComposeUiTest {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            val window = object : WindowInfo {
                override val isWindowFocused: Boolean = true
                override val containerSize: IntSize = IntSize((widthDp * density.density).toInt(), HEIGHT_PX)
            }
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppRoot(entries)
            }
        }
        block()
    }

    private fun ComposeUiTest.untilDestination(root: NavKey) {
        val navigator = koin.get<AppNavigator>()
        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.activeDestination.value == root }
    }

    private fun ComposeUiTest.untilPill() {
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(isTab).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Owner, 2026-12-07/10: the proof list that starts the app is full screen with no pill. */
    @Test
    fun theProofListShowsNoPill() = withApp {
        onAllNodes(isTab).assertCountEquals(0)
        onAllNodes(hasContentDescription("Quick log")).assertCountEquals(0)
    }

    @Test
    fun aDestinationRootShowsThePillWithItsTabSelectedAndTheQuickLogButton() = withApp {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()

        onNode(isTab and hasText("Today")).assertIsSelected()
        onNodeWithContentDescription("Illnesses").assertIsDisplayed()
        onNodeWithContentDescription("Quick log").assertIsDisplayed()
    }

    @Test
    fun pickingATabSwitchesTheDestination() = withApp {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()

        onNodeWithContentDescription("Illnesses").performClick()

        untilDestination(IllnessesRoute)
        waitForIdle()
        onNode(isTab and hasText("Illnesses")).assertIsSelected()
    }

    @Test
    fun theQuickLogOpensTheCheckInFullScreenWithNoPill() = withApp {
        val navigator = koin.get<AppNavigator>()
        navigator.switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()

        onNodeWithContentDescription("Quick log").performClick()

        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.backStack.lastOrNull() is CheckInRoute }
        waitForIdle()
        assertIs<CheckInRoute>(navigator.backStack.last())
        onAllNodes(isTab).assertCountEquals(0)
    }

    /** Owner, 2026-12-10: nothing on medium and wider windows until the rails (S4). */
    @Test
    fun aMediumWindowShowsNoPill() = withApp(widthDp = MEDIUM_WIDTH) {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        waitForIdle()

        onAllNodes(isTab).assertCountEquals(0)
    }

    /** What each screen reads as the space under the pill, on a root, a pushed screen and a medium window. */
    private val probeEntries: EntryProviderScope<NavKey>.() -> Unit = {
        entry<TodayRoute> { InsetProbe("today") }
        entry<CheckInRoute> { InsetProbe("checkin") }
        entry<DemoListRoute> { InsetProbe("start") }
    }

    @Composable
    private fun InsetProbe(name: String) {
        BasicText("$name inset ${AppTheme.shellBottomInset.value}", Modifier.testTag(name))
    }

    private fun ComposeUiTest.inset(name: String): String {
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodesWithTag(name).fetchSemanticsNodes().isNotEmpty() }
        return onNodeWithTag(name).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
    }

    @Test
    fun aRootAtCompactGivesItsScreenThePillsSpace() = withApp(entries = probeEntries) {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        waitUntil(timeoutMillis = WAIT_MILLIS) { inset("today") == "today inset 76.0" }

        assertEquals("today inset 76.0", inset("today"))
    }

    @Test
    fun aPushedScreenGetsNoSpaceForAPillThatIsNotThere() = withApp(entries = probeEntries) {
        val navigator = koin.get<AppNavigator>()
        navigator.switchTo(TodayRoute)
        untilDestination(TodayRoute)
        onNodeWithContentDescription("Quick log").performClick()
        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.backStack.lastOrNull() is CheckInRoute }

        waitUntil(timeoutMillis = WAIT_MILLIS) { inset("checkin") == "checkin inset 0.0" }
        assertEquals("checkin inset 0.0", inset("checkin"))
    }

    @Test
    fun theStartScreenAndAMediumWindowGetNoSpace() {
        withApp(entries = probeEntries) { assertEquals("start inset 0.0", inset("start")) }
        withApp(widthDp = MEDIUM_WIDTH, entries = probeEntries) {
            koin.get<AppNavigator>().switchTo(TodayRoute)
            untilDestination(TodayRoute)
            waitForIdle()

            assertEquals("today inset 0.0", inset("today"))
        }
    }

    /** The shell places the window's toast host (ADR 0011), above the pill. */
    @Test
    fun aToastShowsInTheWindow() = withApp {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()

        koin.get<Toaster>().show(Toast.Info(Res.string.shell_exit_hint))

        waitUntil(timeoutMillis = WAIT_MILLIS) {
            onAllNodes(hasText("Press Back again to exit")).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, onAllNodes(hasText("Press Back again to exit")).fetchSemanticsNodes().size)
        onNodeWithText("Press Back again to exit").assertIsDisplayed()
    }

    private companion object {
        const val COMPACT_WIDTH = 400
        const val MEDIUM_WIDTH = 700
        const val HEIGHT_PX = 1600
        const val WAIT_MILLIS = 5_000L
    }
}
