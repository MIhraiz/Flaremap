package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.logging.MessageMasker.NUMBER
import kotlin.test.Test
import kotlin.test.assertEquals

class ExceptionRecordsTest {
    @Test
    fun theThrowableComesFirstThenEachCauseWithMaskedMessagesAndUnmaskedFrames() {
        val throwable = IllegalStateException("step 1", IllegalArgumentException("value 22"))

        val records = exceptionRecords(throwable, FakeFrames)

        assertEquals(
            listOf(
                ExceptionRecord(
                    IllegalStateException::class.qualifiedName.orEmpty(),
                    "step $NUMBER",
                    FakeFrames.of(throwable),
                ),
                ExceptionRecord(
                    IllegalArgumentException::class.qualifiedName.orEmpty(),
                    "value $NUMBER",
                    FakeFrames.of(IllegalArgumentException()),
                ),
            ),
            records,
        )
    }

    @Test
    fun aCauseSeenBeforeEndsTheChain() {
        val first = CyclicException()
        val second = CyclicException(first)
        first.loop = second

        assertEquals(2, exceptionRecords(first, FakeFrames).size)
    }

    @Test
    fun aLongChainIsCut() {
        val chain = (1..MAX_EXCEPTIONS + 5).fold(IllegalStateException("root")) { cause, _ ->
            IllegalStateException(null, cause)
        }

        assertEquals(MAX_EXCEPTIONS, exceptionRecords(chain, FakeFrames).size)
    }

    @Test
    fun framesAreCut() {
        val many = object : ThrowableFrames {
            override fun of(throwable: Throwable): List<String> = (1..MAX_FRAMES + 10).map { "frame$it" }
        }

        val frames = exceptionRecords(IllegalStateException(), many).single().frames

        assertEquals((1..MAX_FRAMES).map { "frame$it" }, frames)
    }

    @Test
    fun aLongMessageIsCutBeforeItIsMasked() {
        val message = "7".repeat(MessageMasker.MAX_MESSAGE_LENGTH * 3)

        val record = exceptionRecords(IllegalStateException(message), FakeFrames).single()

        assertEquals(MessageMasker.NUMBER + MessageMasker.TRUNCATED_MESSAGE_NOTE, record.message)
    }

    @Test
    fun suppressedExceptionsAreLeftOut() {
        val throwable = IllegalStateException("main")
        throwable.addSuppressed(IllegalArgumentException("suppressed"))

        assertEquals(1, exceptionRecords(throwable, FakeFrames).size)
    }

    /** A throwable whose cause can be set after construction, to build a loop. */
    private class CyclicException(var loop: Throwable? = null) : RuntimeException() {
        override val cause: Throwable? get() = loop
    }
}
