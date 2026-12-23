package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

private const val QUARTER_PAST_NINE = 21 * 60 + 15

/** The reminder step on a real Store with the data fakes (ADR 0014, decisions 2 and 6; S911, S924, S929, S1018). */
class OnboardingReminderStepTest : OnboardingStoreTest() {
    @Test
    fun withNoTimeStoredItShows8PM() = runTest {
        stoppedAt(OnboardingStep.Reminder)
        val store = harness()
        advanceUntilIdle()

        assertEquals(ReminderAnswer(20 * 60), store.state.answers.reminder)
    }

    @Test
    fun aStoredTimeIsShown() = runTest {
        val person = stoppedAt(OnboardingStep.Reminder)
        evening.set(person.id, QUARTER_PAST_NINE)
        val store = harness()
        advanceUntilIdle()

        assertEquals(ReminderAnswer(QUARTER_PAST_NINE), store.state.answers.reminder)
    }

    /** S924: "Start" saves the time typed with the person, and onboarding is finished. */
    @Test
    fun startSavesTheTimeTyped() = runTest {
        val person = stoppedAt(OnboardingStep.Reminder)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.ReminderTimeChanged(QUARTER_PAST_NINE))
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Reminder))
        advanceUntilIdle()

        assertEquals(mapOf(person.id to QUARTER_PAST_NINE), evening.minutes)
        assertEquals(StartPoint.App, stored())
        assertEquals(1, navigation.finished.size)
    }

    /** S911, S929: "Skip" sets no reminder and clears a time saved earlier. */
    @Test
    fun skipClearsASavedTime() = runTest {
        val person = stoppedAt(OnboardingStep.Reminder)
        evening.set(person.id, QUARTER_PAST_NINE)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Skip(OnboardingStep.Reminder))
        advanceUntilIdle()

        assertEquals(emptyMap(), evening.minutes)
        assertEquals(StartPoint.App, stored())
        assertEquals(1, navigation.finished.size)
    }

    /** A failed save keeps the step and the time typed, toasts, and finishes nothing, though the reads succeed. */
    @Test
    fun aFailedSaveKeepsTheStep() = runTest {
        stoppedAt(OnboardingStep.Reminder)
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.ReminderTimeChanged(QUARTER_PAST_NINE))
        eveningWriteFailure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Reminder))
        advanceUntilIdle()

        assertEquals(OnboardingStep.Reminder, store.state.step)
        assertFalse(store.state.isMoving)
        assertEquals(ReminderAnswer(QUARTER_PAST_NINE), store.state.answers.reminder)
        assertEquals(StartPoint.Onboarding(OnboardingStep.Reminder, nobody = false), stored())
        assertEquals(emptyList(), navigation.finished)
        assertEquals(1, toaster.shown.size)
    }
}
