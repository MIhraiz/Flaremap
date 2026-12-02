package com.raddware.flaremap.core.common

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class ApplicationScopeTest {
    /** A scope that ends with the test, on its scheduler; a plain `Job`, so the supervision is the class's own. */
    private fun TestScope.applicationScope(): ApplicationScope {
        val job = Job(backgroundScope.coroutineContext.job)
        val application = CoroutineScope(job + StandardTestDispatcher(testScheduler))
        return ApplicationScope(application) { lost += it }
    }

    private val lost = mutableListOf<Throwable>()

    private fun TestScope.callerScope() =
        CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + StandardTestDispatcher(testScheduler))

    @Test
    fun aWriteFinishesWhenItsCallerIsCancelled() = runTest {
        val application = applicationScope()
        var written = false
        val caller = callerScope().launch {
            application.finish {
                delay(100.milliseconds)
                written = true
            }
        }
        runCurrent()

        caller.cancel()
        advanceUntilIdle()

        assertTrue(caller.isCancelled)
        assertTrue(written)
        assertEquals(emptyList(), lost)
    }

    @Test
    fun aFailureAfterTheCallerLeftIsReportedOnce() = runTest {
        val application = applicationScope()
        val failure = IllegalStateException("write failed")
        val caller = callerScope().launch {
            application.finish {
                delay(100.milliseconds)
                throw failure
            }
        }
        runCurrent()

        caller.cancel()
        advanceUntilIdle()

        assertEquals(listOf<Throwable>(failure), lost)
    }

    @Test
    fun aWriteCancelledAfterTheCallerLeftIsNotReported() = runTest {
        val job = Job(backgroundScope.coroutineContext.job)
        val application = ApplicationScope(CoroutineScope(job + StandardTestDispatcher(testScheduler))) { lost += it }
        val caller = callerScope().launch { application.finish { delay(100.milliseconds) } }
        runCurrent()

        caller.cancel()
        runCurrent()
        job.cancel()
        advanceUntilIdle()

        assertEquals(emptyList(), lost)
    }

    @Test
    fun aWaitingCallerGetsTheResult() = runTest {
        val application = applicationScope()

        assertEquals(42, application.finish { 42 })
    }

    @Test
    fun aWaitingCallerGetsTheFailureAndTheNextWriteStillRuns() = runTest {
        val application = applicationScope()

        assertFailsWith<IllegalStateException> { application.finish { error("write failed") } }
        assertEquals("next", application.finish { "next" })
        assertEquals(emptyList(), lost)
    }
}
