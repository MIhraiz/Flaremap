package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.trackers.TrackerKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The trackers and the work or school days steps' reads and writes (ADR 0014, decision 2; S902, S914, S928). */
class OnboardingWeekStepsTest : OnboardingStoreTest() {
    private suspend fun enabled(personId: String) = (trackers.observeEnabled(personId).first() as Outcome.Success).value

    private suspend fun days(personId: String) = (workDays.observe(personId).first() as Outcome.Success).value

    /** S914: nothing ticked at first; "Next" stores the ticks, and with none ticked stores that none is tracked. */
    @Test
    fun nextStoresTheTrackersTickedAndNoneTickedStoresNone() = runTest {
        val person = stoppedAt(OnboardingStep.Trackers)
        val store = harness()
        advanceUntilIdle()
        assertEquals(TrackersAnswer(TrackerKey.entries), store.state.answers.trackers)

        store.dispatch(OnboardingIntent.TrackerTicked(TrackerKey.Stress, ticked = true))
        store.dispatch(OnboardingIntent.TrackerTicked(TrackerKey.Water, ticked = true))
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        advanceUntilIdle()
        assertEquals(setOf("stress", "water"), enabled(person.id))
        assertEquals(OnboardingStep.WorkDays, store.state.step)

        store.dispatch(OnboardingIntent.Back(OnboardingStep.WorkDays))
        advanceUntilIdle()
        assertEquals(setOf(TrackerKey.Stress, TrackerKey.Water), store.state.answers.trackers.ticked)
        store.dispatch(OnboardingIntent.TrackerTicked(TrackerKey.Stress, ticked = false))
        store.dispatch(OnboardingIntent.TrackerTicked(TrackerKey.Water, ticked = false))
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        advanceUntilIdle()

        assertEquals(emptySet(), enabled(person.id))
    }

    /** S929: "Skip" leaves what is stored, and the step shows it again, not the skipped ticks. */
    @Test
    fun skipLeavesTheStoredTrackers() = runTest {
        val person = stoppedAt(OnboardingStep.Trackers)
        trackers.replaceEnabled(person.id, setOf("stress"))
        val store = harness()
        advanceUntilIdle()
        assertEquals(setOf(TrackerKey.Stress), store.state.answers.trackers.ticked)

        store.dispatch(OnboardingIntent.TrackerTicked(TrackerKey.Water, ticked = true))
        store.dispatch(OnboardingIntent.Skip(OnboardingStep.Trackers))
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.Back(OnboardingStep.WorkDays))
        advanceUntilIdle()

        assertEquals(setOf("stress"), enabled(person.id))
        assertEquals(setOf(TrackerKey.Stress), store.state.answers.trackers.ticked)
    }

    /** A failed write keeps the step and its ticks, with the toast (UI-12). */
    @Test
    fun aFailedTrackerWriteKeepsTheStep() = runTest {
        stoppedAt(OnboardingStep.Trackers)
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.TrackerTicked(TrackerKey.Water, ticked = true))
        advanceUntilIdle()
        writes.failure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        advanceUntilIdle()

        assertEquals(OnboardingStep.Trackers, store.state.step)
        assertEquals(setOf(TrackerKey.Water), store.state.answers.trackers.ticked)
        assertEquals(1, toaster.shown.size)
    }

    /** A failed write keeps the work days step and the days chosen, with the toast (UI-12). */
    @Test
    fun aFailedWorkDaysWriteKeepsTheStep() = runTest {
        stoppedAt(OnboardingStep.WorkDays)
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.DayTicked(Weekday.Monday, ticked = true))
        advanceUntilIdle()
        writes.failure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.WorkDays))
        advanceUntilIdle()

        assertEquals(OnboardingStep.WorkDays, store.state.step)
        assertEquals(setOf(Weekday.Monday), store.state.answers.workDays.chosen)
        assertEquals(1, toaster.shown.size)
    }

    /**
     * ADR 0012: the week starts as the device's region does, here Saturday in the English app. S902: "Next" stores
     * the days chosen, and with none chosen stores that every day is free, not "not set".
     */
    @Test
    fun theWeekStartsAsTheRegionDoesAndNoDayChosenIsStoredAsNone() = runTest {
        firstDay = 7
        val person = stoppedAt(OnboardingStep.WorkDays)
        val store = harness()
        advanceUntilIdle()
        assertEquals(Weekday.Saturday, store.state.answers.workDays.order.first())
        assertEquals(null, days(person.id))

        store.dispatch(OnboardingIntent.DayTicked(Weekday.Monday, ticked = true))
        store.dispatch(OnboardingIntent.DayTicked(Weekday.Friday, ticked = true))
        store.dispatch(OnboardingIntent.Next(OnboardingStep.WorkDays))
        advanceUntilIdle()
        assertEquals(setOf(Weekday.Monday, Weekday.Friday), days(person.id))
        assertEquals(OnboardingStep.Reminder, store.state.step)

        store.dispatch(OnboardingIntent.Back(OnboardingStep.Reminder))
        advanceUntilIdle()
        assertEquals(setOf(Weekday.Monday, Weekday.Friday), store.state.answers.workDays.chosen)
        store.dispatch(OnboardingIntent.DayTicked(Weekday.Monday, ticked = false))
        store.dispatch(OnboardingIntent.DayTicked(Weekday.Friday, ticked = false))
        store.dispatch(OnboardingIntent.Next(OnboardingStep.WorkDays))
        advanceUntilIdle()

        assertEquals(emptySet(), days(person.id))
    }

    /** The platforms count from Sunday; a number they never give starts on Monday. */
    @Test
    fun theWeekFromEachFirstDay() {
        val firsts = (0..8).associateWith { weekFrom(it).first() }

        assertEquals(
            mapOf(
                0 to Weekday.Monday,
                1 to Weekday.Sunday,
                2 to Weekday.Monday,
                3 to Weekday.Tuesday,
                4 to Weekday.Wednesday,
                5 to Weekday.Thursday,
                6 to Weekday.Friday,
                7 to Weekday.Saturday,
                8 to Weekday.Monday,
            ),
            firsts,
        )
        assertEquals(
            listOf(
                Weekday.Saturday,
                Weekday.Sunday,
                Weekday.Monday,
                Weekday.Tuesday,
                Weekday.Wednesday,
                Weekday.Thursday,
                Weekday.Friday,
            ),
            weekFrom(7),
        )
    }
}
