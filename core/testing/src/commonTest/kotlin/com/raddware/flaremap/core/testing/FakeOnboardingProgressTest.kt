package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeOnboardingProgressTest {
    private val people = FakePersonRepository()
    private val settings = FakeSettingsStore()
    private val progress = FakeOnboardingProgress(people, settings)

    private val nobody: Outcome<StartPoint> =
        Outcome.Success(StartPoint.Onboarding(OnboardingStep.Name, nobody = true))
    private val storage = Outcome.Failure(AppError.Storage)

    private fun at(step: OnboardingStep): Outcome<StartPoint> =
        Outcome.Success(StartPoint.Onboarding(step, nobody = false))

    private suspend fun addSam() = people.create(PersonDetails("Sam", Accent.Rose, IdentityShape.Arch, Relation.Me))

    @Test
    fun aGatedWriteWaitsForTheGateThenStores() = runTest {
        addSam()
        val gate = CompletableDeferred<Unit>()
        progress.writeGate = gate

        val write = async { progress.moveTo(OnboardingStep.Trackers) }
        advanceUntilIdle()
        assertEquals(false, write.isCompleted)
        assertEquals(emptyList<Pair<SettingKey, String?>>(), settings.writes)

        gate.complete(Unit)
        assertEquals(Outcome.Success(Unit), write.await())
        assertEquals(at(OnboardingStep.Trackers), progress.observeStart().first())
    }

    @Test
    fun theStartFollowsThePeopleAndTheStepAsTheRealOneDoes() = runTest {
        val seen = mutableListOf<Outcome<StartPoint>>()
        val observer = launch { progress.observeStart().collect { seen += it } }
        advanceUntilIdle()

        progress.moveTo(OnboardingStep.Illnesses)
        addSam()
        advanceUntilIdle()
        progress.moveTo(OnboardingStep.Reminder)
        advanceUntilIdle()
        progress.finish()
        advanceUntilIdle()
        people.deleteEveryone()
        advanceUntilIdle()
        observer.cancel()

        assertEquals(
            listOf(
                nobody,
                at(OnboardingStep.Illnesses),
                at(OnboardingStep.Reminder),
                Outcome.Success(StartPoint.App),
                nobody,
            ),
            seen,
        )
        assertEquals(
            listOf(
                SettingKey.OnboardingStep to "illnesses",
                SettingKey.OnboardingStep to "reminder",
                SettingKey.OnboardingStep to null,
            ),
            settings.writes,
        )
    }

    @Test
    fun aFailedReadIsEmittedOnceAndAFailedWriteChangesNothing() = runTest {
        addSam()
        progress.moveTo(OnboardingStep.Metrics)
        val reads = listOf<(AppError?) -> Unit>(
            { progress.readFailure = it },
            { people.failure = it },
            { settings.readFailure = it },
        )
        for ((index, fail) in reads.withIndex()) {
            fail(AppError.Storage)
            assertEquals(listOf<Outcome<StartPoint>>(storage), progress.observeStart().toList(), "$index")
            fail(null)
        }
        val writes = listOf<(AppError?) -> Unit>({ progress.writeFailure = it }, { settings.writeFailure = it })
        for ((index, fail) in writes.withIndex()) {
            fail(AppError.Storage)
            assertEquals(storage, progress.moveTo(OnboardingStep.Trackers), "$index")
            assertEquals(storage, progress.finish(), "$index")
            fail(null)
        }

        assertEquals(at(OnboardingStep.Metrics), progress.observeStart().first())
    }
}
