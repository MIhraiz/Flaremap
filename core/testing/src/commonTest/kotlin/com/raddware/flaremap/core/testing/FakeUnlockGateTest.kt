package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeUnlockGateTest {
    /** The hook runs once the reason is recorded and before the answer. */
    @Test
    fun itRecordsTheReasonRunsTheHookAndAnswers() = runTest {
        val gate = FakeUnlockGate()
        assertEquals(UnlockResult.Unlocked, gate.ask("first"))

        gate.whileAsked = { gate.nextAnswer = if (gate.reasons.size == 2) null else UnlockResult.Cancelled }

        assertEquals(null, gate.ask("second"))
        assertEquals(listOf("first", "second"), gate.reasons)
    }

    @Test
    fun theDevicesQuestionHasItsOwnReasonsAndAnswer() = runTest {
        val gate = FakeUnlockGate()
        gate.nextAnswer = null
        gate.whileAsked = { gate.nextDeviceAnswer = UnlockResult.Cancelled }

        assertEquals(UnlockResult.Cancelled, gate.askDevice("copy"))
        assertEquals(listOf("copy"), gate.deviceReasons)
        assertEquals(emptyList(), gate.reasons)
    }
}
