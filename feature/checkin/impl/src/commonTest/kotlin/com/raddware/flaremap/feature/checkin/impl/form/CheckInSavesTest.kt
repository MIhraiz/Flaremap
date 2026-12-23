package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.CheckInRepository
import com.raddware.flaremap.core.data.checkin.CheckInSave
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.testing.FakeCheckInRepository
import com.raddware.flaremap.core.testing.FakeIllnessRepository
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.feature.checkin.impl.ArabicCheckInStrings
import com.raddware.flaremap.feature.checkin.impl.EnglishCheckInStrings
import com.raddware.flaremap.feature.checkin.impl.RecordingToaster
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

private val SHEET = CheckInDetails(
    time = Instant.parse("2026-12-20T08:00:00Z"),
    zoneId = "Asia/Amman",
    note = null,
    travel = false,
    stress = false,
    entries = emptyList(),
)
private val TAKEN = Outcome.Success(CheckInSave.EntryTaken("eczema", localDay = 1L, checkInId = "c1"))

/** What is told of a save whose check-in was taken away before it ended (MVI-11, S1135). */
class CheckInSavesTest {
    private val toaster = RecordingToaster()
    private val lost = mutableListOf<Throwable>()
    private val asked = mutableListOf<Pair<String, CheckInDetails>>()

    private fun TestScope.saves(answer: suspend () -> Outcome<CheckInSave>): CheckInSaves {
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val answering = object : CheckInRepository by FakeCheckInRepository(FakeIllnessRepository()) {
            override suspend fun create(personId: String, details: CheckInDetails): Outcome<CheckInSave> {
                asked += personId to details
                return answer()
            }
        }
        val application = ApplicationScope(scope) { lost += it }
        return CheckInSaves(answering, application, TestAppDispatchers(testScheduler), toaster)
    }

    /** Saves, takes the caller away while the save runs and only then lets [answer] end it. */
    private fun TestScope.leaveThenAnswer(answer: () -> Outcome<CheckInSave>) {
        val gate = CompletableDeferred<Unit>()
        val saves = saves {
            gate.await()
            answer()
        }
        val caller = Job()
        CoroutineScope(caller + StandardTestDispatcher(testScheduler)).launch { saves.create("p1", SHEET) }
        advanceUntilIdle()
        caller.cancel()
        advanceUntilIdle()
        assertEquals(emptyList(), toaster.shown)
        gate.complete(Unit)
        advanceUntilIdle()
    }

    private val messages get() = toaster.shown.map { it.message }

    @Test
    fun aCallerThatWaitsGetsTheAnswerAndNothingIsTold() = runTest {
        for (answer in listOf(TAKEN, Outcome.Failure(AppError.Storage), Outcome.Failure(AppError.NotFound))) {
            assertEquals(answer, saves { answer }.create("p1", SHEET))
        }
        advanceUntilIdle()

        assertEquals(emptyList(), toaster.shown)
    }

    @Test
    fun aSaveThatWorkedIsNotTold() = runTest {
        leaveThenAnswer { SAVED }

        assertEquals(emptyList(), toaster.shown)
    }

    /** UI-16: each failure in its own words, with "Try again" only where it can help. */
    @Test
    fun aRefusalIsToldWithNothingToTryAgain() = runTest {
        leaveThenAnswer { TAKEN }

        assertEquals(listOf<Toast>(Toast.Error(LateSaveMessage.EntryTaken)), toaster.shown)
    }

    @Test
    fun aDeletedPersonIsToldWithNothingToTryAgain() = runTest {
        leaveThenAnswer { Outcome.Failure(AppError.NotFound) }

        assertEquals(listOf<Toast>(Toast.Error(LateSaveMessage.PersonGone)), toaster.shown)
    }

    /** "Try again" saves the very same sheet, tells a second failure too and says nothing once it is saved. */
    @Test
    fun aFailureIsToldAndTryAgainSavesTheSameSheet() = runTest {
        val answers = mutableListOf(Outcome.Failure(AppError.Storage), Outcome.Failure(AppError.Unexpected), SAVED)
        leaveThenAnswer { answers.removeAt(0) }
        assertEquals(listOf(LateSaveMessage.NotSaved), messages)

        tryAgain()
        assertEquals(listOf(LateSaveMessage.NotSaved, LateSaveMessage.NotSaved), messages)
        tryAgain()

        assertEquals(2, toaster.shown.size)
        assertEquals(List(3) { "p1" to SHEET }, asked)
    }

    /** A bug in the save is told like a failure, and the application scope reports it. */
    @Test
    fun aThrowIsToldAndReported() = runTest {
        leaveThenAnswer { error("a bug") }
        assertEquals(listOf(LateSaveMessage.NotSaved), messages)
        assertEquals(1, lost.size)

        tryAgain()
        assertEquals(2, messages.size)
        assertEquals(2, lost.size)
    }

    @Test
    fun theToastsAreInTheAppsLanguage() {
        val english = LateSaveMessage.entries.map { it.resolve(AppLanguage.English) }
        val arabic = LateSaveMessage.entries.map { it.resolve(AppLanguage.Arabic) }

        with(EnglishCheckInStrings) {
            assertEquals(listOf(lateNotSaved, lateEntryTaken, latePersonGone, tryAgain), english)
        }
        with(ArabicCheckInStrings) {
            assertEquals(listOf(lateNotSaved, lateEntryTaken, latePersonGone, tryAgain), arabic)
        }
    }

    private fun TestScope.tryAgain() {
        checkNotNull((toaster.shown.last() as Toast.Error).action).onAction()
        advanceUntilIdle()
    }
}
