package com.raddware.flaremap.core.logging

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The transitions of ADR 0008's state table, beyond the one test per row in [LogStateTableTest]. */
class LogGateTest {
    private val sink = RecordingSink()
    private val gate = LogGate(sink)

    @Test
    fun theBufferKeepsTheNewestLinesUpToItsCapacity() = runTest {
        val total = BUFFER_CAPACITY + 25
        (1..total).forEach { gate.offer { line("line $it") } }

        gate.setEnabled(true)

        assertEquals(((total - BUFFER_CAPACITY + 1)..total).map { line("line $it") }, sink.lines)
    }

    @Test
    fun bufferedLinesAreWrittenOnceInOrderAndThenLinesGoStraightThrough() = runTest {
        gate.offer { line("a") }
        gate.offer { line("b") }
        gate.setEnabled(true)
        gate.setEnabled(true)
        gate.offer { line("c") }

        assertEquals(listOf(line("a"), line("b"), line("c")), sink.lines)
    }

    @Test
    fun onThenOffDropsLaterLinesAndOffThenOnWritesLaterLines() = runTest {
        gate.setEnabled(true)
        gate.offer { line("written") }
        gate.setEnabled(false)
        gate.offer { line("dropped") }
        gate.setEnabled(true)
        gate.offer { line("written again") }

        assertEquals(listOf(line("written"), line("written again")), sink.lines)
    }

    @Test
    fun anUnreadableSettingAfterTheChoiceIsKnownChangesNothing() = runTest {
        gate.setEnabled(true)
        gate.settingUnreadable()
        gate.offer { line("still written") }

        assertEquals(LogMode.On, gate.mode)
        assertEquals(listOf(line("still written")), sink.lines)
    }

    @Test
    fun aChoiceAfterAnUnreadableSettingIsApplied() = runTest {
        gate.offer { line("discarded") }
        gate.settingUnreadable()
        gate.setEnabled(true)
        gate.offer { line("written") }

        assertEquals(listOf(line("written")), sink.lines)
    }

    private fun line(text: String) = LogLine(LogLevel.Info, LogTag.App, text)
}
