package com.raddware.flaremap.feature.treatments.impl.asneeded

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.treatments.Dose
import com.raddware.flaremap.core.data.treatments.DoseStatus
import com.raddware.flaremap.core.data.treatments.TreatmentRepository
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.testing.FakeTreatmentRepository
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.testing.TestClock
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.feature.treatments.impl.ArabicTreatmentsStrings
import com.raddware.flaremap.feature.treatments.impl.EnglishTreatmentsStrings
import com.raddware.flaremap.feature.treatments.impl.RecordingToaster
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

private val USE = NewUse("t1", Instant.parse("2026-12-23T08:00:00Z"), "Asia/Amman", "Itch")
private val LOGGED = Outcome.Success(Dose("d1", "p1", "t1", 1L, null, DoseStatus.Taken, USE.at, USE.zoneId, USE.reason))

/** What is told of a use whose log was taken away before the save ended (MVI-11). */
@OptIn(ExperimentalCoroutinesApi::class)
class UseSavesTest {
    private val toaster = RecordingToaster()
    private val lost = mutableListOf<Throwable>()
    private val asked = mutableListOf<NewUse>()

    private fun TestScope.saves(answer: suspend () -> Outcome<Dose>): UseSaves {
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val answering = object : TreatmentRepository by FakeTreatmentRepository(TestClock(USE.at)) {
            override suspend fun logAsNeeded(
                treatmentId: String,
                at: Instant,
                zoneId: String,
                reason: String?,
            ): Outcome<Dose> {
                asked += NewUse(treatmentId, at, zoneId, reason.orEmpty())
                return answer()
            }
        }
        val application = ApplicationScope(scope) { lost += it }
        return UseSaves(answering, application, TestAppDispatchers(testScheduler), toaster)
    }

    /** Logs, takes the caller away while the save runs and only then lets [answer] end it. */
    private fun TestScope.leaveThenAnswer(answer: () -> Outcome<Dose>) {
        val gate = CompletableDeferred<Unit>()
        val saves = saves {
            gate.await()
            answer()
        }
        val caller = Job()
        CoroutineScope(caller + StandardTestDispatcher(testScheduler)).launch { saves.log(USE) }
        advanceUntilIdle()
        val told = toaster.shown
        caller.cancel()
        advanceUntilIdle()
        assertEquals(told, toaster.shown)
        gate.complete(Unit)
        advanceUntilIdle()
    }

    private val messages get() = toaster.shown.map { it.message }

    @Test
    fun aCallerThatWaitsGetsTheAnswerAndNoFailureIsTold() = runTest {
        for (answer in listOf(Outcome.Failure(AppError.Storage), Outcome.Failure(AppError.NotFound))) {
            assertEquals(answer, saves { answer }.log(USE))
        }
        advanceUntilIdle()

        assertEquals(emptyList(), toaster.shown)
    }

    @Test
    fun aUseLoggedAfterTheLogLeftIsStillOfferedForUndo() = runTest {
        leaveThenAnswer { LOGGED }

        assertEquals(UseMessage.Logged, assertIs<Toast.Undo>(toaster.shown.single()).message)
    }

    /** UI-16: each refusal in its own words, with nothing to try again. */
    @Test
    fun aRefusalIsToldWithNothingToTryAgain() = runTest {
        leaveThenAnswer { Outcome.Failure(AppError.NotFound) }
        leaveThenAnswer { Outcome.Failure(AppError.Invalid) }

        assertEquals(
            listOf<Toast>(Toast.Error(UseMessage.TreatmentGone), Toast.Error(UseMessage.NotInUse)),
            toaster.shown,
        )
    }

    /** "Try again" logs the very same use, tells a second failure too and offers Undo once it is logged. */
    @Test
    fun aFailureIsToldAndTryAgainLogsTheSameUse() = runTest {
        val answers = mutableListOf(Outcome.Failure(AppError.Storage), Outcome.Failure(AppError.Unexpected), LOGGED)
        leaveThenAnswer { answers.removeAt(0) }
        assertEquals(listOf(UseMessage.NotSaved), messages)

        tryAgain()
        assertEquals(listOf(UseMessage.NotSaved, UseMessage.NotSaved), messages)
        tryAgain()

        assertEquals(listOf(UseMessage.NotSaved, UseMessage.NotSaved, UseMessage.Logged), messages)
        assertEquals(List(3) { USE }, asked)
    }

    /** A bug in the save is told like a failure, and the application scope reports it. */
    @Test
    fun aThrowIsToldAndReported() = runTest {
        leaveThenAnswer { error("a bug") }
        assertEquals(listOf(UseMessage.NotSaved), messages)
        assertEquals(1, lost.size)

        tryAgain()
        assertEquals(2, messages.size)
        assertEquals(2, lost.size)
    }

    @Test
    fun theToastsAreInTheAppsLanguage() {
        val english = UseMessage.entries.map { it.resolve(AppLanguage.English) }
        val arabic = UseMessage.entries.map { it.resolve(AppLanguage.Arabic) }

        with(EnglishTreatmentsStrings) {
            assertEquals(listOf(logged, notSavedTitle, notInUse, removed, notRemoved, tryAgain), english)
        }
        with(ArabicTreatmentsStrings) {
            assertEquals(listOf(logged, notSavedTitle, notInUse, removed, notRemoved, tryAgain), arabic)
        }
    }

    private fun TestScope.tryAgain() {
        checkNotNull((toaster.shown.last() as Toast.Error).action).onAction()
        advanceUntilIdle()
    }
}
