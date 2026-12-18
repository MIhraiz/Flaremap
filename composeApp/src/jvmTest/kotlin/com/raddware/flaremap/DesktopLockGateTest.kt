package com.raddware.flaremap

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.testing.RecordingLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import java.io.IOException
import java.lang.invoke.WrongMethodTypeException
import kotlin.coroutines.ContinuationInterceptor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The desktop unlock's thread, order and failures (ADR 0013, "Threading"; TEST-02). */
class DesktopLockGateTest {
    /**
     * A prompt that answers when the test says so. Its cancel, like a credential prompt's, does not close it: the call
     * returns only once [answer] is completed, cancelled or not.
     */
    private class HeldUnlocker : DesktopUnlocker {
        val asked = mutableListOf<String>()
        val windows = mutableListOf<Long>()
        val dispatchers = mutableListOf<ContinuationInterceptor?>()
        val answers = ArrayDeque<CompletableDeferred<UnlockResult>>()
        private val created = mutableListOf<CompletableDeferred<UnlockResult>>()

        /** Ends every prompt still open, so a failed assertion does not leave the test waiting on one. */
        fun endAll() {
            created.forEach { it.complete(UnlockResult.Cancelled) }
        }

        override suspend fun availability(): LockAvailability = LockAvailability.Available

        override suspend fun unlock(reason: String, window: Long): UnlockResult {
            asked += reason
            windows += window
            dispatchers += currentCoroutineContext()[ContinuationInterceptor]
            val answer = CompletableDeferred<UnlockResult>().also(answers::addLast).also(created::add)
            return withContext(NonCancellable) { answer.await() }
        }
    }

    private class ThrowingUnlocker(private val failure: () -> Exception) : DesktopUnlocker {
        override suspend fun availability(): LockAvailability = throw failure()

        override suspend fun unlock(reason: String, window: Long): UnlockResult = throw failure()
    }

    /** [test] with a [HeldUnlocker] whose open prompts all end when it returns or fails. */
    private fun runHeldTest(test: suspend TestScope.(HeldUnlocker) -> Unit) = runTest {
        val unlocker = HeldUnlocker()
        try {
            test(unlocker)
        } finally {
            unlocker.endAll()
        }
    }

    private fun TestScope.gate(
        unlocker: DesktopUnlocker?,
        logger: RecordingLogger = RecordingLogger(),
        dispatcher: CoroutineDispatcher = StandardTestDispatcher(testScheduler, name = "lock"),
    ) = DesktopLockGate(unlocker, dispatcher, logger) { WINDOW }

    @Test
    fun aSystemWithNoUnlockerIsNotAvailable() = runTest {
        val gate = gate(unlocker = null)

        assertEquals(LockAvailability.NotAvailable, gate.availability())
        assertEquals(UnlockResult.NotAvailable, gate.unlock("reason"))
    }

    @Test
    fun theUnlockerAnswersOnTheLockDispatcherWithTheWindow() = runHeldTest { unlocker ->
        val lockDispatcher = StandardTestDispatcher(testScheduler, name = "lock")
        val gate = gate(unlocker, dispatcher = lockDispatcher)

        val result = async { gate.unlock("reason") }
        runCurrent()
        unlocker.answers.single().complete(UnlockResult.Unlocked)

        assertEquals(UnlockResult.Unlocked, result.await())
        assertEquals(listOf("reason"), unlocker.asked)
        assertEquals(listOf(WINDOW), unlocker.windows)
        assertEquals(listOf<ContinuationInterceptor?>(lockDispatcher), unlocker.dispatchers)
    }

    @Test
    fun aSecondUnlockWaitsForTheFirstPrompt() = runHeldTest { unlocker ->
        val gate = gate(unlocker)

        val first = async { gate.unlock("first") }
        val second = async { gate.unlock("second") }
        runCurrent()
        assertEquals(listOf("first"), unlocker.asked)

        unlocker.answers.removeFirst().complete(UnlockResult.Cancelled)
        runCurrent()
        assertEquals(listOf("first", "second"), unlocker.asked)
        unlocker.answers.removeFirst().complete(UnlockResult.Unlocked)

        assertEquals(UnlockResult.Cancelled, first.await())
        assertEquals(UnlockResult.Unlocked, second.await())
    }

    @Test
    fun aCancelledCallerNeverGetsUnlockedAndTheNextPromptWaitsForTheOpenOne() = runHeldTest { unlocker ->
        val gate = gate(unlocker)

        val first = async { gate.unlock("first") }
        runCurrent()
        first.cancel()
        val second = async { gate.unlock("second") }
        runCurrent()
        assertEquals(listOf("first"), unlocker.asked, "a second prompt while the first is open")

        unlocker.answers.removeFirst().complete(UnlockResult.Unlocked)
        runCurrent()
        assertFailsWith<CancellationException> { first.await() }
        assertEquals(listOf("first", "second"), unlocker.asked)
        unlocker.answers.removeFirst().complete(UnlockResult.Cancelled)
        assertEquals(UnlockResult.Cancelled, second.await())
    }

    @Test
    fun availabilityDoesNotWaitForAPromptThatLeavesTheThreadFree() = runHeldTest { unlocker ->
        val gate = gate(unlocker)

        val open = async { gate.unlock("reason") }
        runCurrent()

        assertEquals(LockAvailability.Available, gate.availability())
        unlocker.answers.single().complete(UnlockResult.Cancelled)
        open.await()
    }

    @Test
    fun eachDocumentedFailureIsNotAvailableAndLoggedByItsType() = runTest {
        val failures = mapOf(
            IllegalArgumentException("x") to DesktopLockEvent.FailedIllegalArgument,
            IllegalCallerException("x") to DesktopLockEvent.FailedIllegalCaller,
            UnsupportedOperationException("x") to DesktopLockEvent.FailedUnsupportedOperation,
            WrongMethodTypeException("x") to DesktopLockEvent.FailedWrongMethodType,
            ClassCastException("x") to DesktopLockEvent.FailedClassCast,
            IOException("x") to DesktopLockEvent.FailedIo,
            SecurityException("x") to DesktopLockEvent.FailedSecurity,
            IllegalStateException("x") to DesktopLockEvent.FailedIllegalState,
            WrongThreadException("x") to DesktopLockEvent.FailedWrongThread,
            NoSuchMethodException("x") to DesktopLockEvent.FailedNoSuchMethod,
            IllegalAccessException("x") to DesktopLockEvent.FailedIllegalAccess,
        )
        failures.forEach { (failure, event) ->
            val logger = RecordingLogger()
            val gate = gate(ThrowingUnlocker { failure }, logger)

            assertEquals(LockAvailability.NotAvailable, gate.availability(), "$failure")
            assertEquals(UnlockResult.NotAvailable, gate.unlock("reason"), "$failure")
            assertEquals(listOf(event, event), logger.entries.map { it.event }, "$failure")
            assertTrue(logger.entries.all { it.cause == null }, "the exception is not logged")
        }
    }

    @Test
    fun anUndocumentedFailureIsPassedOn() = runTest {
        val gate = gate(ThrowingUnlocker { ArithmeticException("x") })

        assertFailsWith<ArithmeticException> { gate.unlock("reason") }
    }

    private companion object {
        const val WINDOW = 42L
    }
}
