package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.testing.FakeReportMail
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Delete log" runs to its end on the application scope, and a screen that was left is told by the app (S1056). */
class LogDeletesTest {
    private val archive = FakeLogArchive()
    private val mail = FakeReportMail()
    private val toaster = RecordingToaster()
    private val lost = mutableListOf<Throwable>()

    /**
     * Starts a delete, leaves while it runs, and only then lets it end with [failure], or throw [thrown]; nothing is
     * shown before it ends.
     */
    private fun TestScope.leaveThenEnd(failure: AppError?, thrown: Throwable? = null) {
        val records = logDeletes(archive, mail, toaster, lost)
        val clearing = CompletableDeferred<Unit>()
        archive.whileClearing = {
            clearing.await()
            if (thrown != null) throw thrown
        }
        val screen = Job()
        CoroutineScope(screen + StandardTestDispatcher(testScheduler)).launch { records.delete() }
        advanceUntilIdle()
        screen.cancel()
        advanceUntilIdle()
        assertEquals(emptyList(), toaster.shown)

        archive.clearFailure = failure
        archive.whileClearing = {}
        clearing.complete(Unit)
        advanceUntilIdle()
    }

    @Test
    fun aCallerThatWaitsGetsTheAnswerAndTheAppShowsNothing() = runTest {
        val records = logDeletes(archive, mail, toaster, lost)
        archive.clearFailure = AppError.Storage

        assertEquals(Outcome.Failure(AppError.Storage), records.delete())
        advanceUntilIdle()

        assertEquals(emptyList(), toaster.shown)
    }

    @Test
    fun aReportFileLeftBehindIsADeleteThatDidNotFinish() = runTest {
        val deletes = logDeletes(archive, mail, toaster, lost)
        mail.clearAnswer = false

        assertEquals(Outcome.Failure(AppError.Storage), deletes.delete())

        assertEquals(1, archive.clears)
        assertEquals(1, mail.clears)
    }

    @Test
    fun aDeleteThatEndsAfterTheScreenWasLeftIsToldByTheApp() = runTest {
        leaveThenEnd(failure = null)

        assertEquals(1, archive.clears)
        assertEquals(1, mail.clears)
        assertEquals(listOf<Toast>(Toast.Info(LogsMessage.LogDeleted)), toaster.shown)
        assertEquals(emptyList(), lost)
    }

    @Test
    fun aDeleteThatFailsAfterTheScreenWasLeftOffersTryAgainWhichDeletes() = runTest {
        leaveThenEnd(failure = AppError.Storage)
        assertEquals(LogsMessage.LogNotDeleted, (toaster.shown.single() as Toast.Error).message)

        archive.clearFailure = null
        checkNotNull(toaster.action()).onAction()
        advanceUntilIdle()

        assertEquals(2, archive.clears)
        assertEquals(Toast.Info(LogsMessage.LogDeleted), toaster.shown.last())
    }

    /** A delete that throws once the screen was left is told as not finished, and its failure is handed on. */
    @Test
    fun aDeleteThatThrowsAfterTheScreenWasLeftIsToldAsNotDeleted() = runTest {
        val thrown = IllegalStateException("the disk went away")

        leaveThenEnd(failure = null, thrown = thrown)

        assertEquals(LogsMessage.LogNotDeleted, (toaster.shown.single() as Toast.Error).message)
        assertEquals(listOf<Throwable>(thrown), lost)
    }

    @Test
    fun aTryAgainThatFailsOffersItOnceMore() = runTest {
        leaveThenEnd(failure = AppError.Storage)

        checkNotNull(toaster.action()).onAction()
        advanceUntilIdle()

        assertEquals(2, archive.clears)
        assertEquals(LogsMessage.LogNotDeleted, (toaster.shown.last() as Toast.Error).message)
        checkNotNull(toaster.action(nth = 1)).onAction()
        advanceUntilIdle()
        assertEquals(3, archive.clears)
    }
}
