package com.raddware.flaremap

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Windows' unlock flow and its mapping, with a fake of the native calls (ADR 0013, "Windows"; TEST-01). */
class WindowsUnlockerTest {
    private class FakeOperation(var answer: WindowsAnswer, var polls: Int = 0, var endsOnCancel: Boolean = true) :
        WindowsOperation {
        var status = WindowsAsyncStatus.STARTED
        var cancelled = false
        var closed = false

        override fun status(): Int {
            if (status == WindowsAsyncStatus.STARTED && polls-- <= 0) status = WindowsAsyncStatus.COMPLETED
            return status
        }

        override fun result(): WindowsAnswer = answer

        override fun cancel() {
            cancelled = true
            if (endsOnCancel) status = CANCELED_STATUS
        }

        override fun close() {
            closed = true
        }
    }

    private class FakeSeam : WindowsLockSeam {
        var check: WindowsStart = started(HelloAvailability.AVAILABLE)
        var verification: WindowsStart = started(HelloResult.VERIFIED)
        val prompts = ArrayDeque<WindowsPrompt>()
        val logons = ArrayDeque<WindowsLogon>()
        val authErrors = mutableListOf<Int>()
        val loggedOn = mutableListOf<WindowsCredential>()
        val wiped = mutableListOf<WindowsCredential>()
        val verifiedWith = mutableListOf<Pair<Long, String>>()
        val promptedWith = mutableListOf<Triple<Long, String, String>>()
        var logonFailure: Exception? = null

        override fun startHelloCheck(): WindowsStart = check

        override fun startHelloVerification(window: Long, message: String): WindowsStart {
            verifiedWith += window to message
            return verification
        }

        override fun prompt(window: Long, caption: String, message: String, authError: Int): WindowsPrompt {
            promptedWith += Triple(window, caption, message)
            authErrors += authError
            return prompts.removeFirst()
        }

        override fun logOn(credential: WindowsCredential): WindowsLogon {
            loggedOn += credential
            logonFailure?.let { throw it }
            return logons.removeFirst()
        }

        override fun wipe(credential: WindowsCredential) {
            wiped += credential
        }
    }

    private fun unlocker(seam: FakeSeam) = WindowsUnlocker(seam) { CAPTION }

    private fun credential(number: Int) =
        WindowsCredential(address = number.toLong(), size = 64, authenticationPackage = 7)

    private fun case(expected: UnlockResult, setup: FakeSeam.() -> Unit) = setup to expected

    private fun failed(): WindowsAnswer = WindowsAnswer.Failed(E_FAIL)

    private fun FakeSeam.noHello() {
        check = started(HelloAvailability.NOT_CONFIGURED_FOR_USER)
    }

    @Test
    fun availabilityIsAlwaysAvailableWithNoNativeCall() = runTest {
        assertEquals(LockAvailability.Available, unlocker(FakeSeam()).availability())
    }

    @Test
    fun helloVerifiedUnlocksOverTheWindowWithTheReason() = runTest {
        val seam = FakeSeam()

        assertEquals(UnlockResult.Unlocked, unlocker(seam).unlock("reason", WINDOW))
        assertEquals(listOf(WINDOW to "reason"), seam.verifiedWith)
        assertTrue(seam.promptedWith.isEmpty())
    }

    @Test
    fun helloResultsMapAsTheAdrSays() = runTest {
        val expected = mapOf(
            HelloResult.VERIFIED to UnlockResult.Unlocked,
            HelloResult.DEVICE_BUSY to UnlockResult.Cancelled,
            HelloResult.RETRIES_EXHAUSTED to UnlockResult.Cancelled,
            HelloResult.CANCELED to UnlockResult.Cancelled,
            UNKNOWN to UnlockResult.NotAvailable,
        )
        expected.forEach { (result, unlock) ->
            val seam = FakeSeam().apply { verification = started(result) }
            assertEquals(unlock, unlocker(seam).unlock("reason", WINDOW), "Hello result $result")
        }
    }

    @Test
    fun helloWithNoDeviceNoSetupOrAPolicySendsTheFlowToThePassword() = runTest {
        val routes = listOf(
            HelloAvailability.DEVICE_NOT_PRESENT,
            HelloAvailability.NOT_CONFIGURED_FOR_USER,
            HelloAvailability.DISABLED_BY_POLICY,
        )
        routes.forEach { availability ->
            val seam = FakeSeam().apply {
                check = started(availability)
                prompts += WindowsPrompt.Entered(credential(1))
                logons += WindowsLogon(WindowsError.SUCCESS, sameAccount = true)
            }
            assertEquals(UnlockResult.Unlocked, unlocker(seam).unlock("reason", WINDOW), "availability $availability")
            assertTrue(seam.verifiedWith.isEmpty())
            assertEquals(listOf(Triple(WINDOW, CAPTION, "reason")), seam.promptedWith)
        }
        listOf(
            HelloResult.DEVICE_NOT_PRESENT,
            HelloResult.NOT_CONFIGURED_FOR_USER,
            HelloResult.DISABLED_BY_POLICY,
        ).forEach { result ->
            val seam = FakeSeam().apply {
                verification = started(result)
                prompts += WindowsPrompt.Entered(credential(1))
                logons += WindowsLogon(WindowsError.SUCCESS, sameAccount = true)
            }
            assertEquals(UnlockResult.Unlocked, unlocker(seam).unlock("reason", WINDOW), "result $result")
            assertEquals(1, seam.promptedWith.size)
        }
    }

    @Test
    fun helloMissingOnThisWindowsSendsTheFlowToThePassword() = runTest {
        listOf<FakeSeam.() -> Unit>({ check = WindowsStart.Missing }, { verification = WindowsStart.Missing })
            .forEach { missing ->
                val seam = FakeSeam().apply {
                    missing()
                    prompts += WindowsPrompt.Entered(credential(1))
                    logons += WindowsLogon(WindowsError.SUCCESS, sameAccount = true)
                }
                assertEquals(UnlockResult.Unlocked, unlocker(seam).unlock("reason", WINDOW))
                assertEquals(1, seam.promptedWith.size)
            }
    }

    @Test
    fun helloBusyAtTheCheckIsCancelledAndAnyOtherAnswerOrFailureIsNotAvailable() = runTest {
        val cases = listOf(
            case(UnlockResult.Cancelled) { check = started(HelloAvailability.DEVICE_BUSY) },
            case(UnlockResult.NotAvailable) { check = started(UNKNOWN) },
            case(UnlockResult.NotAvailable) { check = WindowsStart.Failed(E_FAIL) },
            case(UnlockResult.NotAvailable) { check = WindowsStart.Started(FakeOperation(failed())) },
            case(UnlockResult.NotAvailable) { verification = WindowsStart.Failed(E_FAIL) },
            case(UnlockResult.NotAvailable) { verification = WindowsStart.Started(FakeOperation(failed())) },
        )
        cases.forEach { (case, expected) ->
            val seam = FakeSeam().apply(case)
            assertEquals(expected, unlocker(seam).unlock("reason", WINDOW))
            assertTrue(seam.promptedWith.isEmpty())
        }
    }

    @Test
    fun anOperationIsPolledUntilItEndsAndThenClosed() = runTest {
        val operation = FakeOperation(WindowsAnswer.Value(HelloResult.VERIFIED), polls = 3)
        val seam = FakeSeam().apply { verification = WindowsStart.Started(operation) }

        val result = async { unlocker(seam).unlock("reason", WINDOW) }
        runCurrent()
        assertTrue(!result.isCompleted)
        advanceTimeBy(WINDOWS_POLL_INTERVAL * 3)
        runCurrent()

        assertEquals(UnlockResult.Unlocked, result.await())
        assertTrue(operation.closed)
        assertTrue(!operation.cancelled)
    }

    @Test
    fun aCancelledCallerCancelsHelloAndClosesItOnceItHasEnded() = runTest {
        val operation = FakeOperation(WindowsAnswer.Value(HelloResult.VERIFIED), polls = 100, endsOnCancel = false)
        val seam = FakeSeam().apply { verification = WindowsStart.Started(operation) }

        val result = async { unlocker(seam).unlock("reason", WINDOW) }
        runCurrent()
        result.cancel()
        runCurrent()
        assertTrue(operation.cancelled)
        assertTrue(!operation.closed, "closed while the prompt is still open")

        operation.status = CANCELED_STATUS
        advanceTimeBy(WINDOWS_POLL_INTERVAL)
        runCurrent()
        assertTrue(operation.closed)
        assertFailsWith<CancellationException> { result.await() }
    }

    @Test
    fun aWrongPasswordAsksAgainWithItsErrorAndThreeAreCancelled() = runTest {
        val seam = FakeSeam().apply {
            noHello()
            repeat(3) { number -> prompts += WindowsPrompt.Entered(credential(number)) }
            repeat(3) { logons += WindowsLogon(WindowsError.LOGON_FAILURE, sameAccount = false) }
        }

        assertEquals(UnlockResult.Cancelled, unlocker(seam).unlock("reason", WINDOW))
        assertEquals(listOf(0, WindowsError.LOGON_FAILURE, WindowsError.LOGON_FAILURE), seam.authErrors)
        assertEquals(seam.loggedOn, seam.wiped)
        assertEquals(3, seam.wiped.size)
    }

    @Test
    fun aRightPasswordAfterAWrongOneUnlocks() = runTest {
        val seam = FakeSeam().apply {
            noHello()
            prompts += WindowsPrompt.Entered(credential(1))
            prompts += WindowsPrompt.Entered(credential(2))
            logons += WindowsLogon(WindowsError.LOGON_FAILURE, sameAccount = false)
            logons += WindowsLogon(WindowsError.SUCCESS, sameAccount = true)
        }

        assertEquals(UnlockResult.Unlocked, unlocker(seam).unlock("reason", WINDOW))
        assertEquals(listOf(credential(1).address, credential(2).address), seam.wiped.map { it.address })
    }

    @Test
    fun anotherAccountsCredentialIsCancelled() = runTest {
        val seam = FakeSeam().apply {
            noHello()
            prompts += WindowsPrompt.Entered(credential(1))
            logons += WindowsLogon(WindowsError.SUCCESS, sameAccount = false)
        }

        assertEquals(UnlockResult.Cancelled, unlocker(seam).unlock("reason", WINDOW))
        assertEquals(1, seam.wiped.size)
    }

    @Test
    fun theLogonAndThePromptMapAsTheAdrSays() = runTest {
        val logons = mapOf(
            WindowsError.ACCOUNT_RESTRICTION to UnlockResult.NoCredential,
            UNKNOWN to UnlockResult.NotAvailable,
        )
        logons.forEach { (error, expected) ->
            val seam = FakeSeam().apply {
                noHello()
                prompts += WindowsPrompt.Entered(credential(1))
                this.logons += WindowsLogon(error, sameAccount = false)
            }
            assertEquals(expected, unlocker(seam).unlock("reason", WINDOW), "logon error $error")
            assertEquals(1, seam.wiped.size)
        }
        val prompts = mapOf(WindowsError.CANCELLED to UnlockResult.Cancelled, UNKNOWN to UnlockResult.NotAvailable)
        prompts.forEach { (code, expected) ->
            val seam = FakeSeam().apply {
                noHello()
                this.prompts += WindowsPrompt.Ended(code)
            }
            assertEquals(expected, unlocker(seam).unlock("reason", WINDOW), "prompt code $code")
            assertTrue(seam.loggedOn.isEmpty())
        }
    }

    @Test
    fun theCredentialIsWipedWhenTheLogonThrows() = runTest {
        val seam = FakeSeam().apply {
            noHello()
            prompts += WindowsPrompt.Entered(credential(1))
            logonFailure = IllegalStateException("closed")
        }

        assertFailsWith<IllegalStateException> { unlocker(seam).unlock("reason", WINDOW) }
        assertEquals(listOf(credential(1).address), seam.wiped.map { it.address })
    }

    @Test
    fun aCredentialEnteredAfterTheCallerWasCancelledIsWipedWithNoLogon() = runTest {
        val fake = FakeSeam().apply { noHello() }
        lateinit var cancelOwnCaller: () -> Unit
        val cancelling = object : WindowsLockSeam by fake {
            override fun prompt(window: Long, caption: String, message: String, authError: Int): WindowsPrompt {
                cancelOwnCaller()
                return WindowsPrompt.Entered(credential(1))
            }
        }

        val result = async { WindowsUnlocker(cancelling) { CAPTION }.unlock("reason", WINDOW) }
        cancelOwnCaller = { result.cancel() }
        runCurrent()

        assertFailsWith<CancellationException> { result.await() }
        assertTrue(fake.loggedOn.isEmpty())
        assertEquals(listOf(credential(1).address), fake.wiped.map { it.address })
    }

    @Test
    fun aCallerCancelledDuringHellosCheckSeesNoHello() = runTest {
        val fake = FakeSeam()
        lateinit var cancelOwnCaller: () -> Unit
        val cancelling = object : WindowsLockSeam by fake {
            override fun startHelloCheck(): WindowsStart {
                cancelOwnCaller()
                return started(HelloAvailability.AVAILABLE)
            }
        }

        val result = async { WindowsUnlocker(cancelling) { CAPTION }.unlock("reason", WINDOW) }
        cancelOwnCaller = { result.cancel() }
        runCurrent()

        assertFailsWith<CancellationException> { result.await() }
        assertTrue(fake.verifiedWith.isEmpty())
        assertTrue(fake.promptedWith.isEmpty())
    }

    @Test
    fun aCallerCancelledBeforeThePasswordPromptSeesNoPrompt() = runTest {
        val routes = listOf<FakeSeam.() -> WindowsStart>(
            { started(HelloAvailability.NOT_CONFIGURED_FOR_USER) },
            { WindowsStart.Missing },
        )
        routes.forEach { route ->
            val fake = FakeSeam().apply {
                prompts += WindowsPrompt.Entered(credential(1))
                logons += WindowsLogon(WindowsError.SUCCESS, sameAccount = true)
            }
            lateinit var cancelOwnCaller: () -> Unit
            val cancelling = object : WindowsLockSeam by fake {
                override fun startHelloCheck(): WindowsStart {
                    cancelOwnCaller()
                    return fake.route()
                }
            }

            val result = async { WindowsUnlocker(cancelling) { CAPTION }.unlock("reason", WINDOW) }
            cancelOwnCaller = { result.cancel() }
            runCurrent()

            assertFailsWith<CancellationException> { result.await() }
            assertTrue(fake.promptedWith.isEmpty())
        }
    }

    @Test
    fun aCallerCancelledDuringAWrongPasswordsLogonIsNotAskedAgain() = runTest {
        val fake = FakeSeam().apply {
            noHello()
            repeat(2) { number -> prompts += WindowsPrompt.Entered(credential(number)) }
        }
        lateinit var cancelOwnCaller: () -> Unit
        val cancelling = object : WindowsLockSeam by fake {
            override fun logOn(credential: WindowsCredential): WindowsLogon {
                fake.loggedOn += credential
                cancelOwnCaller()
                return WindowsLogon(WindowsError.LOGON_FAILURE, sameAccount = false)
            }
        }

        val result = async { WindowsUnlocker(cancelling) { CAPTION }.unlock("reason", WINDOW) }
        cancelOwnCaller = { result.cancel() }
        runCurrent()

        assertFailsWith<CancellationException> { result.await() }
        assertEquals(1, fake.promptedWith.size)
        assertEquals(listOf(credential(0).address), fake.wiped.map { it.address })
    }

    private companion object {
        const val WINDOW = 4242L
        const val CAPTION = "Flaremap"
        const val UNKNOWN = 99
        const val E_FAIL = 0x80004005.toInt()
        const val CANCELED_STATUS = 2

        fun started(value: Int): WindowsStart = WindowsStart.Started(FakeOperation(WindowsAnswer.Value(value)))
    }
}
