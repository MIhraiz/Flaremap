package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.flow.first
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val COMPACT_WIDTH_DP = 400
private const val MEDIUM_WIDTH_DP = 700
private const val WINDOW_HEIGHT_DP = 800
private const val WAIT_MILLIS = 5_000L

/**
 * Today as the app's start screen, on the app's own root, graph and entries (ADR 0014, build step 1): its bar opens the
 * person switcher and Settings, Back and the tabs return to it, and an app with nobody in it is usable (S930).
 */
class TodayAppTest {
    private lateinit var koin: Koin
    private val strings = EnglishAppStrings.today
    private val viewModels = ViewModelStore()
    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    private val settingsButton = hasContentDescription(strings.settings) and hasClickAction()
    private val settingsTitle = isHeading() and hasText(EnglishAppStrings.settings.title)

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        viewModels.clear()
        stopTestApp()
    }

    /** A first install until onboarding is built: Today with Settings and no avatar, and every way on still works. */
    @Test
    fun withNobodyTheAppStartsOnTodayAndSettingsAndTheTabsWork() = runComposeUiTest {
        show(COMPACT_WIDTH_DP)
        until(isTab)

        onNode(isHeading() and hasText(strings.title)).assertIsDisplayed()
        onNode(isTab and hasText(EnglishAppStrings.shell.navToday)).assertIsSelected()
        onAllNodes(hasContentDescription("Switch person", substring = true)).assertCountEquals(0)

        onNode(settingsButton).performClick()
        until(settingsTitle)
        back()
        until(settingsButton)

        onNode(hasContentDescription(EnglishAppStrings.shell.navIllnesses) and hasClickAction()).performClick()
        untilStack(TodayRoute, IllnessesRoute)
        back()
        untilStack(TodayRoute)
        until(settingsButton)
    }

    /** The two taps of SPEC A1 from Today: the avatar, then the person; the menu opens under the avatar (S732). */
    @Test
    fun theAvatarOpensTheSwitcherUnderItAndATapOnAPersonChangesTheAvatar() =
        switchFromTheAvatar(DISPLAY_SIZE_DEFAULT, target = 48)

    /** The same at Compact density, which Automatic gives on the desktop. */
    @Test
    fun theAvatarOpensTheSwitcherUnderItAtCompactDensityToo() = switchFromTheAvatar(DISPLAY_SIZE_COMPACT, target = 40)

    /** [target] is the avatar button's tap target in dp, centred on the button: the menu opens at its start. */
    private fun switchFromTheAvatar(displaySize: String, target: Int) = runComposeUiTest {
        seed(SAM)
        val noor = seed(NOOR)
        koin.get<SettingsStore>().put(SettingKey.DisplaySize, displaySize)
        show(MEDIUM_WIDTH_DP)
        val sams = hasContentDescription(strings.switchPerson(SAM))
        until(sams)
        val avatar = onNode(sams).fetchSemanticsNode().boundsInWindow
        val railItem = isTab and hasText(EnglishAppStrings.shell.navToday)
        until(railItem)
        val rail = onNode(railItem).fetchSemanticsNode().boundsInWindow
        assertTrue(rail.right <= avatar.left, "the bar stands beside the rail, not under it")

        onNode(sams).performClick()
        val row = hasText(NOOR) and hasClickAction()
        until(row)
        val menu = onNode(row).fetchSemanticsNode().boundsInWindow
        val targetStart = avatar.center.x - target * density.density / 2
        assertEquals(targetStart, menu.left, "the menu's start is the avatar's target's")

        onNode(row).performClick()

        until(hasContentDescription(strings.switchPerson(NOOR)))
        untilStack(TodayRoute)
        onAllNodes(sams).assertCountEquals(0)
        assertEquals(noor.id, active()?.id)
    }

    /** A stack saved by a version that started on the demo list opens on Today, with its tabs and nothing above it. */
    @Test
    fun aStackSavedOnTheDemoListComesBackOnToday() = runComposeUiTest {
        seed(SAM)
        koin.get<AppNavigator>()
            .restore(NavigationSnapshot(listOf(listOf(DemoListRoute, DemoDetailRoute(itemId = "1")))))
        show(COMPACT_WIDTH_DP)

        until(hasContentDescription(strings.switchPerson(SAM)))
        until(isTab)
        untilStack(TodayRoute)
    }

    /** Settings opened from Today covers it; Back leaves Today as it was. */
    @Test
    fun backFromSettingsReturnsToTodayWithItsPerson() = runComposeUiTest {
        seed(SAM)
        show(COMPACT_WIDTH_DP)
        until(hasContentDescription(strings.switchPerson(SAM)))

        onNode(settingsButton).performClick()
        until(settingsTitle)
        untilStack(TodayRoute, SettingsRoute)
        back()

        untilStack(TodayRoute)
        until(hasContentDescription(strings.switchPerson(SAM)))
    }

    private suspend fun active(): Person? =
        assertIs<Outcome.Success<Person?>>(koin.get<ActivePerson>().observe().first()).value

    private suspend fun seed(name: String): Person {
        val details = PersonDetails(name, Accent.Blue, IdentityShape.Square, Relation.CaredFor)
        return assertIs<Outcome.Success<Person>>(koin.get<PersonRepository>().create(details)).value
    }

    private fun ComposeUiTest.until(matcher: SemanticsMatcher) {
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ComposeUiTest.untilStack(vararg routes: NavKey) {
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.get<AppNavigator>().backStackFlow.value == routes.toList() }
    }

    private fun back() {
        koin.get<AppNavigator>().goBack()
    }

    private suspend fun ComposeUiTest.show(width: Int) {
        // The menu and the bar are judged in English, whatever the machine's language.
        koin.get<SettingsStore>().put(SettingKey.Language, storedTextOf(AppLanguage.English))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        val window = TodayTestWindow(width, density.density)
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppRoot(appEntries)
            }
        }
        // The first frame waits for the start-up read of the settings (owner, 2026-12-12).
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.get<StartupSettings>().isReady.value }
    }

    private companion object {
        const val SAM = "Sam"
        const val NOOR = "Noor"
    }
}

/** A window [widthDp] wide, in pixels at the test's density. */
private class TodayTestWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (WINDOW_HEIGHT_DP * density).toInt())
}
