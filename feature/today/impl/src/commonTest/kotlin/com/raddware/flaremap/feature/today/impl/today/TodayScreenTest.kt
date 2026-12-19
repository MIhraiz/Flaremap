package com.raddware.flaremap.feature.today.impl.today

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import com.raddware.flaremap.core.designsystem.AppDensity
import com.raddware.flaremap.core.designsystem.AppNavigationPillDefaults
import com.raddware.flaremap.core.designsystem.AppNavigationRailDefaults
import com.raddware.flaremap.core.designsystem.AppShellInsetProvider
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.today.impl.EnglishTodayStrings
import com.raddware.flaremap.feature.today.impl.todayStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private val sam = TodayPerson("Sam", Accent.Blue, IdentityShape.Square)

/** How far the avatar is from the window's start edge when the shell's rail takes [railSpace]. */
private fun avatarStart(language: AppLanguage, railSpace: @Composable () -> Dp): Dp {
    var start: Dp? = null
    runComposeUiTest {
        setContent {
            AppTheme(darkTheme = false, language = language) {
                AppShellInsetProvider(bottom = AppNavigationPillDefaults.None, start = railSpace()) {
                    TodayScreen(TodayState(ScreenPhase.Content(), sam), onIntent = {})
                }
            }
        }
        val root = onRoot().getBoundsInRoot()
        val avatar = onNodeWithContentDescription(todayStrings(language).switchPerson("Sam")).getBoundsInRoot()
        start = when (language) {
            AppLanguage.English -> avatar.left - root.left
            AppLanguage.Arabic -> root.right - avatar.right
        }
    }
    return assertNotNull(start)
}

/** Today draws its bar in every phase and sends its intents (UI-06, UI-16); the texts are the English strings. */
class TodayScreenTest {
    private val avatar = EnglishTodayStrings.switchPerson("Sam")
    private val intents = mutableListOf<TodayIntent>()

    @Test
    fun theBarHasTheAvatarThenTheTitleThenSettingsAtBothDensities() {
        for (density in AppDensity.entries) {
            runComposeUiTest {
                show(TodayState(ScreenPhase.Content(), sam), density)

                val start = onNodeWithContentDescription(avatar).getBoundsInRoot()
                val title = onNodeWithText(EnglishTodayStrings.title).getBoundsInRoot()
                val settings = onNodeWithContentDescription(EnglishTodayStrings.settings).getBoundsInRoot()
                assertTrue(start.right <= title.left, "$density: the avatar before the title")
                assertTrue(title.right <= settings.left, "$density: the title before Settings")
            }
        }
    }

    /** S120: on a wider window the rail is at the start edge, and the bar moves beside it in both directions. */
    @Test
    fun theBarStandsBesideTheShellsRail() {
        for (language in AppLanguage.entries) {
            var railSpace = AppNavigationPillDefaults.None
            val alone = avatarStart(language) { AppNavigationPillDefaults.None }
            val besideTheRail = avatarStart(language) {
                AppNavigationRailDefaults.FloatingStartInset.also { railSpace = it }
            }

            assertNotEquals(AppNavigationPillDefaults.None, railSpace)
            assertEquals(railSpace, besideTheRail - alone, "$language")
        }
    }

    @Test
    fun theAvatarAndSettingsAreButtonsThatSendTheirIntents() = runComposeUiTest {
        show(TodayState(ScreenPhase.Content(), sam))

        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        onNodeWithContentDescription(avatar).assert(button).performClick()
        onNodeWithContentDescription(EnglishTodayStrings.settings).assert(button).performClick()

        assertEquals(listOf(TodayIntent.OpenPersonSwitcher, TodayIntent.OpenSettings), intents.toList())
    }

    /** S930: nobody in the app is a bar with Settings and no avatar, and nothing else to tap. */
    @Test
    fun withNobodyTheBarHasTheTitleAndSettingsOnly() = runComposeUiTest {
        show(TodayState(ScreenPhase.Content()))

        onNodeWithText(EnglishTodayStrings.title).assertIsDisplayed()
        onAllNodes(hasClickAction()).assertCountEquals(1)
        onNodeWithContentDescription(EnglishTodayStrings.settings).performClick()

        assertEquals(listOf<TodayIntent>(TodayIntent.OpenSettings), intents)
    }

    @Test
    fun whileLoadingTheBarHasSettingsAndNoAvatar() = runComposeUiTest {
        show(TodayState())

        onNodeWithText(EnglishTodayStrings.title).assertIsDisplayed()
        onAllNodes(hasClickAction()).assertCountEquals(1)
        onNodeWithContentDescription(EnglishTodayStrings.settings).assertIsDisplayed()
    }

    /** The person's own failure has its own message, "Try again" is Retry (UI-16), and Settings is still there. */
    @Test
    fun thePersonsOwnFailureIsWordedAndTryAgainIsRetry() = runComposeUiTest {
        show(TodayState(ScreenPhase.Error(TodayFailure.DidNotLoad)))

        onNodeWithText(EnglishTodayStrings.didNotLoad).assertIsDisplayed()
        onNodeWithText(EnglishTodayStrings.tryAgain).performClick()
        onNodeWithContentDescription(EnglishTodayStrings.settings).performClick()

        assertEquals(listOf(TodayIntent.Retry, TodayIntent.OpenSettings), intents.toList())
    }

    @Test
    fun anUnknownFailureIsNotWordedAsThePersonsOwnAndStillRetries() = runComposeUiTest {
        show(TodayState(ScreenPhase.Error(ScreenError.Unexpected)))

        onNodeWithText(EnglishTodayStrings.didNotLoad).assertDoesNotExist()
        // Settings and the default slot's retry: the only two buttons.
        onAllNodes(hasClickAction()).assertCountEquals(2)
    }

    private fun ComposeUiTest.show(state: TodayState, density: AppDensity = AppDensity.Default) {
        setContent {
            AppTheme(darkTheme = false, density = density) { TodayScreen(state, onIntent = { intents += it }) }
        }
        waitForIdle()
    }
}
