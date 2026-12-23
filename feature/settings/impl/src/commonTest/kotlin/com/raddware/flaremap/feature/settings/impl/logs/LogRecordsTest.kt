package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.testing.FakeReportMail
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What [LogRecords] runs on the application scope (MVI-11). */
class LogRecordsTest {
    /** A screen left while the crash record is being deleted does not stop the delete. */
    @Test
    fun theCrashRecordIsDeletedToTheEndWhenTheScreenIsLeft() = runTest {
        val crashes = FakeCrashReports()
        val records = logRecords(FakeLogArchive(), crashes, FakeReportMail(), RecordingToaster())
        val deleting = CompletableDeferred<Unit>()
        crashes.whileDismissing = { deleting.await() }
        val screen = Job()
        CoroutineScope(screen + StandardTestDispatcher(testScheduler)).launch { records.forgetCrash() }
        advanceUntilIdle()

        screen.cancel()
        advanceUntilIdle()
        deleting.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, crashes.dismissed)
    }
}
