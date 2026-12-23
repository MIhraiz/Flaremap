package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.onboarding.OnboardingRules
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.toast.Toast
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The name step's writes (ADR 0014, decision 2; S912, S913, S918). */
class OnboardingNameStepTest : OnboardingStoreTest() {
    /** A failed write of a person already stored keeps the name step and the name typed, with the toast (UI-12). */
    @Test
    fun aFailedWriteOfAStoredPersonKeepsTheStep() = runTest {
        stoppedAt(OnboardingStep.Name)
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.NameChanged("Noor"))
        advanceUntilIdle()
        writes.failure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Name))
        advanceUntilIdle()

        assertEquals(OnboardingStep.Name, store.state.step)
        assertEquals("Noor", store.state.answers.name.name)
        assertEquals("Sam", people.people.single().name)
        assertEquals(1, toaster.shown.size)
    }

    @Test
    fun withNobodyTheMarkerIsStoredFirstAndAFailedPersonWriteKeepsTheStepUntilTryAgain() = runTest {
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.NameChanged("Sam"))
        advanceUntilIdle()
        people.failure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Name))
        advanceUntilIdle()

        // The marker is stored, the person is not: the start is still the name step, which is shown with its name.
        assertEquals(OnboardingRules.markerOf(OnboardingStep.Illnesses), settings.valueOf(SettingKey.OnboardingStep))
        assertEquals(OnboardingStep.Name, store.state.step)
        assertEquals(NameAnswer("Sam", Relation.Me), store.state.answers.name)
        assertEquals(OnboardingMessage.DidNotSave, assertIs<Toast.Error>(toaster.shown.single()).message)
        people.failure = null
        assertEquals(StartPoint.Onboarding(OnboardingStep.Name, nobody = true), stored())

        toaster.action()?.onAction?.invoke()
        store.dispatch(toasts.retries.first())
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Illnesses), store.state.withoutAnswers())
        assertEquals(StartPoint.Onboarding(OnboardingStep.Illnesses, nobody = false), stored())
        val sam = people.people.single()
        assertEquals(listOf("Sam", Relation.Me), listOf(sam.name, sam.relation))
        // The first person gets the first colour and shape (S913).
        assertEquals(Accent.entries.first() to IdentityShape.entries.first(), sam.accent to sam.shape)
    }

    @Test
    fun someoneICareForIsStoredAsChosen() = runTest {
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.RelationChosen(Relation.CaredFor))
        store.dispatch(OnboardingIntent.NameChanged("Noor"))
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Name))
        advanceUntilIdle()

        val noor = people.people.single()
        assertEquals(listOf("Noor", Relation.CaredFor), listOf(noor.name, noor.relation))
    }

    /** With the person there, the person is saved first: a failed marker leaves the new name and the name step. */
    @Test
    fun anEditedNameIsSavedBeforeTheMarkerAndKeepsTheColour() = runTest {
        stoppedAt(OnboardingStep.Name)
        val store = harness()
        advanceUntilIdle()
        assertEquals(NameAnswer("Sam", Relation.Me), store.state.answers.name)
        store.dispatch(OnboardingIntent.NameChanged("Samira"))
        store.dispatch(OnboardingIntent.RelationChosen(Relation.CaredFor))
        advanceUntilIdle()
        progress.writeFailure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Name))
        advanceUntilIdle()

        val samira = people.people.single()
        assertEquals(
            listOf("Samira", Relation.CaredFor, Accent.Blue),
            listOf(samira.name, samira.relation, samira.accent),
        )
        assertEquals(StartPoint.Onboarding(OnboardingStep.Name, nobody = false), stored())
        assertEquals(OnboardingStep.Name, store.state.step)
    }

    /** S912: "Next" without a name, as from a late "Try again", stores nothing. */
    @Test
    fun aBlankNameDoesNotMove() = runTest {
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.NameChanged("  "))
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Name))
        advanceUntilIdle()

        assertEquals(OnboardingStep.Name, store.state.step)
        assertEquals(emptyList(), settings.writes)
        assertEquals(emptyList(), people.people)
    }
}
