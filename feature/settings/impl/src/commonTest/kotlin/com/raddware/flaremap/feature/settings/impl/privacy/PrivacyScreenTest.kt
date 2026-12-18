package com.raddware.flaremap.feature.settings.impl.privacy

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import kotlin.test.Test
import kotlin.test.assertEquals

/** Privacy draws each state of the settings design and sends its intents (UI-06, UI-16); English texts. */
class PrivacyScreenTest {
    private val strings = EnglishSettingsStrings
    private val privacy = strings.privacy
    private val sam = PrivacyPerson("sam", "Sam", Accent.Rose, IdentityShape.Arch, isMe = true, hidden = false)
    private val noor = PrivacyPerson("noor", "Noor", Accent.Olive, IdentityShape.Pill, isMe = false, hidden = true)
    private val ann = PrivacyPerson("ann", "Ann", Accent.Blue, IdentityShape.Square, isMe = false, hidden = false)
    private val off = PrivacyState(
        phase = ScreenPhase.Content(),
        lock = LockAvailability.Available,
        masking = MaskingCoverage.AppSwitcherAndScreenshots,
        people = listOf(sam, noor, ann),
    )
    private val on = off.copy(lockOn = true)
    private val intents = mutableListOf<PrivacyIntent>()

    /** `privacy-off`: the lock with its line and the masking switch; no chips, no people. */
    @Test
    fun withTheLockOffOnlyTheTwoSwitchesShow() = runComposeUiTest {
        show(off)

        onNodeWithText(privacy.title).assertIsDisplayed()
        onNodeWithText(privacy.appLock).assertIsOff()
        onNodeWithText(privacy.appLockLine).assertIsDisplayed()
        onNodeWithText(privacy.maskPreview).assertIsOff()
        onNodeWithText(privacy.maskLineScreenshots).assertIsDisplayed()
        onAllNodesWithText(privacy.lockAfter).assertCountEquals(0)
        onAllNodesWithText(privacy.hiddenPeople).assertCountEquals(0)
        onAllNodesWithText("Noor").assertCountEquals(0)
    }

    /** `privacy-on`: the chips with the timeout selected, then each person; "Me" cannot be hidden (S762). */
    @Test
    fun withTheLockOnTheChipsAndThePeopleShow() = runComposeUiTest {
        show(on.copy(timeout = LockTimeout.FiveMinutes))

        onNodeWithText(privacy.appLock).assertIsOn()
        onNodeWithText(privacy.lockFiveMinutes).assertIsSelected()
        onNodeWithText(privacy.hiddenPeople).assertIsDisplayed()
        onNodeWithText(privacy.hiddenPeopleLine).assertIsDisplayed()
        onNodeWithText("Sam").assertIsOff().assertIsNotEnabled()
        onNodeWithText("Noor").assertIsOn()
        onNodeWithText(privacy.hidden).assertIsDisplayed()
        onNodeWithText("Ann").assertIsOff()
    }

    /**
     * S792: the chips and the people follow the stored lock. A failed lock-on keeps its switch on while its toast is
     * open, but shows neither; a failed lock-off keeps its switch off and still shows both.
     */
    @Test
    fun aKeptLockChoiceMovesOnlyItsSwitch() = runComposeUiTest {
        var state by mutableStateOf(off.copy(kept = keptOf(PrivacyChange.Lock(on = true))))
        show { state }

        onNodeWithText(privacy.appLock).assertIsOn()
        onAllNodesWithText(privacy.lockAfter).assertCountEquals(0)
        onAllNodesWithText(privacy.hiddenPeople).assertCountEquals(0)
        onAllNodesWithText("Noor").assertCountEquals(0)

        state = on.copy(kept = keptOf(PrivacyChange.Lock(on = false)))
        waitForIdle()

        onNodeWithText(privacy.appLock).assertIsOff()
        onNodeWithText(privacy.lockAfter).assertIsDisplayed()
        onNodeWithText(privacy.hiddenPeople).assertIsDisplayed()
    }

    @Test
    fun eachControlSendsItsChange() = runComposeUiTest {
        show(on)

        onNodeWithText(privacy.lockAtOnce).performClick()
        onNodeWithText(privacy.maskPreview).performClick()
        onNodeWithText("Ann").performClick()
        onNodeWithText("Sam").performClick()
        onNodeWithText(privacy.appLock).performClick()
        onNodeWithContentDescription(strings.back).performClick()

        assertEquals(
            listOf(
                PrivacyIntent.Change(PrivacyChange.Timeout(LockTimeout.AtOnce)),
                PrivacyIntent.Change(PrivacyChange.Mask(on = true)),
                PrivacyIntent.Change(PrivacyChange.Hide("ann", "Ann", hidden = true)),
                PrivacyIntent.AskLockOff,
                PrivacyIntent.Back,
            ),
            intents.toList(),
        )
    }

    @Test
    fun turningTheLockOnIsAChange() = runComposeUiTest {
        show(off)

        onNodeWithText(privacy.appLock).performClick()

        assertEquals(listOf<PrivacyIntent>(PrivacyIntent.Change(PrivacyChange.Lock(on = true))), intents.toList())
    }

    /** S763 and `privacy-unavailable`: a note replaces the switch; desktop, which cannot mask, has no masking row. */
    @Test
    fun aLockThatCannotBeUsedIsANoteAndNothingToMaskIsNoRow() = runComposeUiTest {
        var state by mutableStateOf(off.copy(lock = LockAvailability.NoCredential))
        show { state }
        onNodeWithText(privacy.lockNoCredential).assertIsDisplayed()
        onAllNodesWithText(privacy.appLock).assertCountEquals(0)

        state = off.copy(lock = LockAvailability.NotAvailable, masking = MaskingCoverage.NotAvailable)
        waitForIdle()

        onNodeWithText(privacy.lockNotAvailable).assertIsDisplayed()
        onAllNodesWithText(privacy.maskPreview).assertCountEquals(0)
    }

    /** 16-b6: the masking line says what this platform covers. */
    @Test
    fun theMaskingLineFollowsWhatMaskingCovers() = runComposeUiTest {
        show(off.copy(masking = MaskingCoverage.AppSwitcher))

        onNodeWithText(privacy.maskLineSwitcher).assertIsDisplayed()
        onAllNodesWithText(privacy.maskLineScreenshots).assertCountEquals(0)
    }

    /** S520: a control shows the choice whose save failed while its toast is open. */
    @Test
    fun aKeptChoiceIsShown() = runComposeUiTest {
        val kept = keptOf(PrivacyChange.Mask(on = true)) + keptOf(PrivacyChange.Hide("noor", "Noor", hidden = false))
        show(on.copy(kept = kept))

        onNodeWithText(privacy.maskPreview).assertIsOn()
        onNodeWithText("Noor").assertIsOff()
    }

    /** F3, S765: the question names one or two people and counts more; its buttons send their intents. */
    @Test
    fun theQuestionNamesWhoShowsAgainAndSendsItsAnswers() = runComposeUiTest {
        var state by mutableStateOf(on.copy(lockOffQuestion = LockOffQuestion(listOf("Noor"))))
        show { state }
        onNodeWithText(privacy.lockOffTitle).assertIsDisplayed()
        onNodeWithText("${isolate("Noor")} will show again in the switcher and on Today.").assertIsDisplayed()

        onNodeWithText(privacy.keepLockOn).performClick()
        onNodeWithText(privacy.turnOffLock).performClick()
        onNodeWithContentDescription(strings.close).performClick()
        assertEquals(
            listOf(PrivacyIntent.KeepLockOn, PrivacyIntent.ConfirmLockOff, PrivacyIntent.KeepLockOn),
            intents.toList(),
        )

        state = on.copy(lockOffQuestion = LockOffQuestion(listOf("Noor", "Ann")))
        waitForIdle()
        onNodeWithText(privacy.lockOffTwo("Noor", "Ann")).assertIsDisplayed()

        state = on.copy(lockOffQuestion = LockOffQuestion(listOf("Noor", "Ann", "Lina")))
        waitForIdle()
        onNodeWithText("3 people will show again in the switcher and on Today.").assertIsDisplayed()
    }

    @Test
    fun itsOwnFailureIsWordedAndTryAgainRetries() = runComposeUiTest {
        show(PrivacyState(phase = ScreenPhase.Error(PrivacyFailure.DidNotLoad)))

        onNodeWithText(privacy.privacyDidNotLoad).assertIsDisplayed()
        onNodeWithText(strings.tryAgain).performClick()

        assertEquals(listOf<PrivacyIntent>(PrivacyIntent.Retry), intents.toList())
    }

    @Test
    fun anUnknownFailureKeepsTheDefaultSlot() = runComposeUiTest {
        show(PrivacyState(phase = ScreenPhase.Error(ScreenError.Unexpected)))

        onAllNodesWithText(privacy.privacyDidNotLoad).assertCountEquals(0)
    }

    private fun ComposeUiTest.show(state: PrivacyState) = show { state }

    private fun ComposeUiTest.show(state: () -> PrivacyState) {
        setContent {
            AppTheme(darkTheme = false) { PrivacyScreen(state(), onIntent = { intents += it }) }
        }
        waitForIdle()
    }
}
