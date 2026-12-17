package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.AppMenuAnchor
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.appMenuAnchor
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.people.api.PersonSwitcherRoute
import com.raddware.flaremap.feature.people.impl.peopleEntries
import com.raddware.flaremap.feature.people.impl.peopleStrings
import kotlinx.coroutines.flow.first
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val COMPACT_WIDTH_DP = 400
private const val MEDIUM_WIDTH_DP = 700
private const val WINDOW_HEIGHT_DP = 800
private const val AVATAR = "avatar"

/**
 * How many design-system steps the marked avatar sits from the window's start and top, so not where a menu falls
 * back.
 */
private const val AVATAR_START_STEPS = 12
private const val AVATAR_TOP_STEPS = 5

/**
 * The person switcher on the app's own host (people row 3; ADR 0004, the menu role): from Medium up a menu under the
 * control marked as the person avatar, with no title, where a tap on a person makes them active and closes it (the
 * second of the two taps, A1); at Compact the sheet "People" with Close, which leaves only the switcher.
 */
class PersonSwitcherAppTest {
    private lateinit var koin: Koin
    private val strings = peopleStrings(AppLanguage.English)
    private val viewModels = ViewModelStore()

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        viewModels.clear()
        stopTestApp()
    }

    @Test
    fun fromMediumUpTheMenuOpensUnderTheAvatarAndATapSwitchesAndClosesIt() = runComposeUiTest {
        seed(SAM)
        val noor = seed(NOOR)
        show(MEDIUM_WIDTH_DP)
        waitUntil { onAllNodes(hasText(NOOR) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }

        onAllNodes(hasText(strings.title)).assertCountEquals(0)
        val avatar = onNodeWithTag(AVATAR).fetchSemanticsNode().boundsInWindow
        val row = onNode(hasText(SAM) and hasClickAction()).fetchSemanticsNode().boundsInWindow
        assertEquals(avatar.left, row.left, "the menu's start is the avatar's")

        onNode(hasText(NOOR) and hasClickAction()).performClick()

        waitUntil { runOnIdle { koin.get<AppNavigator>().backStack.toList() } == listOf<NavKey>(DemoListRoute) }
        assertEquals(noor.id, active()?.id)
    }

    @Test
    fun atCompactTheSheetIsPeopleWithCloseWhichLeavesOnlyTheSwitcher() = runComposeUiTest {
        seed(SAM)
        show(COMPACT_WIDTH_DP)
        waitUntil { onAllNodes(hasText(SAM) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }

        onNode(hasText(strings.title)).assertExists()
        onNode(hasContentDescription(strings.close) and hasClickAction()).performClick()

        waitUntil { runOnIdle { koin.get<AppNavigator>().backStack.toList() } == listOf<NavKey>(DemoListRoute) }
    }

    private suspend fun active(): Person? =
        assertIs<Outcome.Success<Person?>>(koin.get<ActivePerson>().observe().first()).value

    private suspend fun seed(name: String): Person {
        val details = PersonDetails(name, Accent.Blue, IdentityShape.Square, Relation.CaredFor)
        return assertIs<Outcome.Success<Person>>(koin.get<PersonRepository>().create(details)).value
    }

    /** The app's host over the start screen, drawn with a marked avatar, and the switcher, in a window [width] wide. */
    private fun ComposeUiTest.show(width: Int) {
        val navigator = koin.get<AppNavigator>()
        navigator.restore(NavigationSnapshot(listOf(listOf(DemoListRoute, PersonSwitcherRoute))))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        val window = SwitcherTestWindow(width, density.density)
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppTheme(darkTheme = false, reducedMotion = true) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = navigator, goBackFrom = navigator::goBackFrom) {
                            entry<DemoListRoute> {
                                Box(Modifier.fillMaxSize()) {
                                    BasicText(
                                        AVATAR,
                                        Modifier
                                            .padding(
                                                start = AppTheme.spacing.x6 * AVATAR_START_STEPS,
                                                top = AppTheme.spacing.x6 * AVATAR_TOP_STEPS,
                                            )
                                            .testTag(AVATAR)
                                            .appMenuAnchor(AppMenuAnchor.PersonAvatar),
                                    )
                                }
                            }
                            peopleEntries()
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    private companion object {
        const val SAM = "Sam"
        const val NOOR = "Noor"
    }
}

/** A window [widthDp] wide, in pixels at the test's density. */
private class SwitcherTestWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (WINDOW_HEIGHT_DP * density).toInt())
}
