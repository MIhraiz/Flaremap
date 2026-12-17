package com.raddware.flaremap.feature.settings.impl.trackers

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Trackers draws a switch for each tracker and sends a change for each tap (UI-06, UI-16); English texts. */
class TrackersScreenTest {
    private val strings = EnglishSettingsStrings
    private val names = dataStrings(AppLanguage.English).trackers
    private val sam = TrackersPerson("sam", "Sam")
    private val content = TrackersState(
        phase = ScreenPhase.Content(),
        person = sam,
        trackers = listOf(
            TrackerKey.Water,
            TrackerKey.Stress,
            TrackerKey.Exercise,
            TrackerKey.Caffeine,
            TrackerKey.Alcohol,
        ),
        enabled = setOf(TrackerKey.Stress, TrackerKey.Water),
    )
    private val intents = mutableListOf<TrackersIntent>()

    private fun name(key: TrackerKey) = names.tracker(key)

    @Test
    fun theTitleNamesThePersonAndTheLineExplainsTheSwitches() = runComposeUiTest {
        show(content)

        onNodeWithText(strings.trackersOf("Sam")).assertIsDisplayed()
        onNodeWithText(strings.trackersLine).assertIsDisplayed()
    }

    @Test
    fun withNoPersonTheTitleIsJustTrackers() = runComposeUiTest {
        show(content.copy(person = null))

        onNodeWithText(strings.trackers).assertIsDisplayed()
    }

    /** One row for each tracker, in the order the state gives (the definition file's), and nothing else to press. */
    @Test
    fun oneSwitchRowForEachTrackerInOrderAndNoSaveButton() = runComposeUiTest {
        show(content)

        val tops = content.trackers.map { key ->
            onNodeWithText(name(key)).assertIsDisplayed()
            onNodeWithText(name(key)).fetchSemanticsNode().boundsInRoot.top
        }
        assertEquals(tops.sorted(), tops)
        assertEquals(tops.distinct(), tops)
        // Back and the five switch rows: no Save.
        onAllNodes(hasClickAction()).assertCountEquals(6)
    }

    @Test
    fun eachSwitchShowsItsStoredPosition() = runComposeUiTest {
        show(content)

        onNodeWithText(name(TrackerKey.Stress)).assertIsOn()
        onNodeWithText(name(TrackerKey.Exercise)).assertIsOff()
        onNodeWithText(name(TrackerKey.Caffeine)).assertIsOff()
        onNodeWithText(name(TrackerKey.Alcohol)).assertIsOff()
        onNodeWithText(name(TrackerKey.Water)).assertIsOn()
    }

    /** S520: while the failure toast is open a switch keeps the position the user chose, not the stored one. */
    @Test
    fun aKeptPositionIsShownInsteadOfTheStoredOne() = runComposeUiTest {
        show(
            content.copy(
                kept = keptOf(TrackerChange("sam", TrackerKey.Exercise, on = true)) +
                    keptOf(TrackerChange("sam", TrackerKey.Stress, on = false)),
            ),
        )

        onNodeWithText(name(TrackerKey.Exercise)).assertIsOn()
        onNodeWithText(name(TrackerKey.Stress)).assertIsOff()
        onNodeWithText(name(TrackerKey.Water)).assertIsOn()
    }

    /** A position kept for another person is not this person's switch. */
    @Test
    fun aKeptPositionOfAnotherPersonIsNotShown() = runComposeUiTest {
        show(content.copy(kept = keptOf(TrackerChange("ann", TrackerKey.Exercise, on = true))))

        onNodeWithText(name(TrackerKey.Exercise)).assertIsOff()
    }

    @Test
    fun aTapSendsTheOppositeOfTheShownPositionForThisPerson() = runComposeUiTest {
        show(content.copy(kept = keptOf(TrackerChange("sam", TrackerKey.Water, on = false))))

        onNodeWithText(name(TrackerKey.Stress)).performClick()
        onNodeWithText(name(TrackerKey.Exercise)).performClick()
        onNodeWithText(name(TrackerKey.Water)).performClick()

        assertEquals(
            listOf<TrackersIntent>(
                TrackersIntent.Switch(TrackerChange("sam", TrackerKey.Stress, on = false)),
                TrackersIntent.Switch(TrackerChange("sam", TrackerKey.Exercise, on = true)),
                TrackersIntent.Switch(TrackerChange("sam", TrackerKey.Water, on = true)),
            ),
            intents.toList(),
        )
    }

    @Test
    fun backGoesBack() = runComposeUiTest {
        show(content)

        onNodeWithContentDescription(strings.back).performClick()

        assertEquals(listOf<TrackersIntent>(TrackersIntent.Back), intents.toList())
    }

    @Test
    fun whileLoadingTheBarStaysAndNoRowShows() = runComposeUiTest {
        show(TrackersState(phase = ScreenPhase.Loading))

        onNodeWithText(strings.trackers).assertIsDisplayed()
        onNodeWithText(name(TrackerKey.Stress)).assertDoesNotExist()
    }

    /** Trackers' own failure has its own message, and "Try again" is Retry (UI-16). */
    @Test
    fun theOwnFailureIsWordedAndTryAgainIsRetry() = runComposeUiTest {
        show(TrackersState(phase = ScreenPhase.Error(TrackersFailure.DidNotLoad)))

        onNodeWithText(strings.trackersDidNotLoad).assertIsDisplayed()
        onNodeWithText(name(TrackerKey.Stress)).assertDoesNotExist()
        onNodeWithText(strings.tryAgain).performClick()

        assertEquals(listOf<TrackersIntent>(TrackersIntent.Retry), intents.toList())
    }

    @Test
    fun anUnknownFailureIsNotWordedAsTheOwnAndStillRetries() = runComposeUiTest {
        show(TrackersState(phase = ScreenPhase.Error(ScreenError.Unexpected)))

        onNodeWithText(strings.trackersDidNotLoad).assertDoesNotExist()
        // Back and the default slot's retry: the only two buttons.
        onAllNodes(hasClickAction()).assertCountEquals(2)
        assertTrue(intents.isEmpty())
    }

    private fun ComposeUiTest.show(state: TrackersState) {
        setContent {
            AppTheme(darkTheme = false) { TrackersScreen(state, onIntent = { intents += it }) }
        }
        waitForIdle()
    }
}
