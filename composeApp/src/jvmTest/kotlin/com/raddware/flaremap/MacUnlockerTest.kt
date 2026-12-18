package com.raddware.flaremap

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.lang.foreign.Arena
import java.lang.foreign.Linker
import java.lang.foreign.MemorySegment
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** macOS's unlock and its mapping with a fake of LocalAuthentication, and the reply block's upcall (ADR 0013). */
class MacUnlockerTest {
    private class FakeSeam(var check: MacCheck = MacCheck.Can) : MacLockSeam {
        var reply: ((MacReply) -> Unit)? = null
        val reasons = mutableListOf<String>()
        var invalidated = 0
        var released = 0

        override fun canEvaluate(): MacCheck = check

        override fun evaluate(reason: String, reply: (MacReply) -> Unit): MacEvaluation {
            reasons += reason
            this.reply = reply
            return object : MacEvaluation {
                override fun invalidate() {
                    invalidated++
                }

                override fun release() {
                    released++
                }
            }
        }

        fun answer(reply: MacReply) {
            this.reply?.invoke(reply)
        }
    }

    @AfterTest
    fun forgetPendingReply() {
        MacReplyUpcall.forget()
    }

    @Test
    fun availabilityFollowsCanEvaluatePolicy() = runTest {
        val expected = mapOf(
            MacCheck.Can to LockAvailability.Available,
            MacCheck.Cannot(MacLockError.PASSCODE_NOT_SET) to LockAvailability.NoCredential,
            MacCheck.Cannot(MacLockError.NOT_INTERACTIVE) to LockAvailability.NotAvailable,
            MacCheck.Cannot(null) to LockAvailability.NotAvailable,
        )
        expected.forEach { (check, availability) ->
            assertEquals(availability, MacUnlocker(FakeSeam(check)).availability(), "$check")
        }
    }

    @Test
    fun theReplyMapsAsTheAdrSays() = runTest {
        val expected = mapOf(
            MacReply(success = true, code = null) to UnlockResult.Unlocked,
            MacReply(false, MacLockError.USER_CANCEL) to UnlockResult.Cancelled,
            MacReply(false, MacLockError.SYSTEM_CANCEL) to UnlockResult.Cancelled,
            MacReply(false, MacLockError.APP_CANCEL) to UnlockResult.Cancelled,
            MacReply(false, MacLockError.AUTHENTICATION_FAILED) to UnlockResult.Cancelled,
            MacReply(false, MacLockError.USER_FALLBACK) to UnlockResult.Cancelled,
            MacReply(false, MacLockError.PASSCODE_NOT_SET) to UnlockResult.NoCredential,
            MacReply(false, MacLockError.NOT_INTERACTIVE) to UnlockResult.NotAvailable,
            MacReply(false, null) to UnlockResult.NotAvailable,
            MacReply(false, UNKNOWN) to UnlockResult.NotAvailable,
        )
        expected.forEach { (reply, result) ->
            val seam = FakeSeam()
            val unlock = async { MacUnlocker(seam).unlock("reason", 0) }
            runCurrent()
            seam.answer(reply)

            assertEquals(result, unlock.await(), "$reply")
            assertEquals(listOf("reason"), seam.reasons)
            assertEquals(0, seam.invalidated)
            assertEquals(1, seam.released)
        }
    }

    @Test
    fun aCancelledCallerInvalidatesAndReleasesOnlyAfterTheReply() = runTest {
        val seam = FakeSeam()
        val unlock = async { MacUnlocker(seam).unlock("reason", 0) }
        runCurrent()

        unlock.cancel()
        runCurrent()
        assertEquals(1, seam.invalidated)
        assertEquals(0, seam.released, "released before the framework replied")
        assertTrue(!unlock.isCompleted, "returned before the framework replied")

        seam.answer(MacReply(false, MacLockError.APP_CANCEL))
        runCurrent()
        assertEquals(1, seam.released)
        assertFailsWith<CancellationException> { unlock.await() }
    }

    @Test
    fun theUpcallStubHandsTheReplyToThePendingRequestOnce() {
        val replies = mutableListOf<Pair<Boolean, Long>>()
        MacReplyUpcall.expect { success, error -> replies += success to error.address() }

        Arena.ofConfined().use { arena ->
            val stub = MacReplyUpcall.stub(arena)
            val invoke = Linker.nativeLinker().downcallHandle(stub, MacReplyUpcall.descriptor)
            invoke.invokeWithArguments(MemorySegment.NULL, 1.toByte(), MemorySegment.ofAddress(ERROR_ADDRESS))
            invoke.invokeWithArguments(MemorySegment.NULL, 0.toByte(), MemorySegment.NULL)
        }

        assertEquals(listOf(true to ERROR_ADDRESS), replies, "the second reply had no request and is dropped")
    }

    @Test
    fun aForgottenRequestGetsNoReply() {
        val replies = mutableListOf<Boolean>()
        MacReplyUpcall.expect { success, _ -> replies += success }
        MacReplyUpcall.forget()

        Arena.ofConfined().use { arena ->
            val invoke = Linker.nativeLinker().downcallHandle(MacReplyUpcall.stub(arena), MacReplyUpcall.descriptor)
            invoke.invokeWithArguments(MemorySegment.NULL, 1.toByte(), MemorySegment.NULL)
        }

        assertTrue(replies.isEmpty())
    }

    private companion object {
        const val UNKNOWN = -999L
        const val ERROR_ADDRESS = 0x1234L
    }
}
