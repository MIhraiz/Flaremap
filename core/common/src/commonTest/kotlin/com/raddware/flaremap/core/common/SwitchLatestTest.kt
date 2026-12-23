package com.raddware.flaremap.core.common

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SwitchLatestTest {
    @Test
    fun onlyTheLatestInnerFlowIsCollected() = runTest {
        val outer = Channel<Int>(Channel.UNLIMITED)
        val inners = List(2) { Channel<String>(Channel.UNLIMITED) }
        val seen = mutableListOf<String>()
        backgroundScope.launch { outer.receiveAsFlow().switchLatest { inners[it].receiveAsFlow() }.toList(seen) }

        outer.send(0)
        runCurrent()
        inners[0].trySend("first")
        runCurrent()
        outer.send(1)
        runCurrent()
        inners[0].trySend("late")
        inners[1].trySend("second")
        runCurrent()

        assertEquals(listOf("first", "second"), seen)
    }

    @Test
    fun aNewerValueCancelsTheEarlierInnerFlow() = runTest {
        val outer = Channel<Int>(Channel.UNLIMITED)
        var cancelled = false
        backgroundScope.launch {
            outer.receiveAsFlow()
                .switchLatest { value ->
                    flow<Int> {
                        try {
                            awaitCancellation()
                        } finally {
                            if (value == 0) cancelled = true
                        }
                    }
                }
                .collect {}
        }
        outer.send(0)
        runCurrent()
        assertFalse(cancelled)

        outer.send(1)
        runCurrent()

        assertTrue(cancelled)
    }

    @Test
    fun anInnerFailureFailsTheResult() = runTest {
        val outer = Channel<Int>(Channel.UNLIMITED)
        outer.send(0)

        val failure = assertFailsWith<IllegalStateException> {
            outer.receiveAsFlow().switchLatest { flow<Int> { error("inner failed") } }.collect {}
        }

        assertEquals("inner failed", failure.message)
    }

    @Test
    fun theLastInnerFlowGoesOnAfterTheOuterCompletes() = runTest {
        val outer = Channel<Int>(Channel.UNLIMITED)
        val inner = Channel<String>(Channel.UNLIMITED)
        val seen = mutableListOf<String>()
        val collecting = backgroundScope.launch {
            outer.receiveAsFlow().switchLatest { inner.receiveAsFlow() }.toList(seen)
        }
        outer.send(0)
        outer.close()
        runCurrent()

        inner.send("first")
        inner.send("second")
        runCurrent()
        assertEquals(listOf("first", "second"), seen)
        assertFalse(collecting.isCompleted)

        inner.close()
        runCurrent()

        assertTrue(collecting.isCompleted)
    }
}
