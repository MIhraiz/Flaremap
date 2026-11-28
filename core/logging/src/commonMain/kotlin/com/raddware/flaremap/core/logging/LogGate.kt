package com.raddware.flaremap.core.logging

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Single

/** Log lines held while the logging choice is unknown, oldest dropped first (ADR 0008). */
internal const val BUFFER_CAPACITY: Int = 200

internal enum class LogMode { Unknown, Unreadable, On, Off }

internal enum class LogLevel { Debug, Info, Warn, Error }

internal data class LogLine(val level: LogLevel, val tag: LogTag, val text: String)

/** [buffer] is empty in every mode but [LogMode.Unknown]. */
internal data class GateState(val mode: LogMode, val buffer: List<LogLine>)

/**
 * The three-state logging switch of ADR 0008. The state is one immutable value swapped atomically, so it may be called
 * from any thread: common Kotlin has no lock, and the standard library's atomics need an opt-in (KT-02).
 *
 * - Unknown (start of every run): lines are held, at most [BUFFER_CAPACITY].
 * - Unreadable (`settingUnreadable()` while unknown): the buffer is discarded and later lines dropped.
 * - On (`setEnabled(true)`): the buffer is written, then every line.
 * - Off (`setEnabled(false)`): the buffer is discarded and later lines dropped.
 *
 * Assumptions for the owner (PROC-01): `setEnabled` may move between On and Off at any time, also from Unreadable;
 * `settingUnreadable()` once the choice is known changes nothing. A line logged while the buffer is being written may
 * reach the file before older buffered lines. After `setEnabled(false)` returns, a line can still reach the file
 * from an [offer] that had already seen On, or from a buffer flush still in progress.
 */
@Single
internal class LogGate(private val sink: LogSink) : LogControl {
    private val current = MutableStateFlow(GateState(LogMode.Unknown, emptyList()))

    val state: StateFlow<GateState> = current.asStateFlow()

    val mode: LogMode get() = current.value.mode

    /**
     * Holds or writes the line [build] makes. It is built only while the state is Unknown or On, so a run with logging
     * off or unreadable never formats or masks a message.
     */
    fun offer(build: () -> LogLine) {
        val mode = current.value.mode
        if (mode != LogMode.Unknown && mode != LogMode.On) return
        val line = build()
        val before = current.getAndUpdate { it.holding(line) }
        if (before.mode == LogMode.On) sink.write(line)
    }

    override fun setEnabled(enabled: Boolean) {
        val before = current.getAndUpdate { GateState(if (enabled) LogMode.On else LogMode.Off, emptyList()) }
        if (enabled) before.buffer.forEach(sink::write)
    }

    override fun settingUnreadable() {
        current.update { state ->
            if (state.mode == LogMode.Unknown) GateState(LogMode.Unreadable, emptyList()) else state
        }
    }

    /** While unknown, [line] joins the buffer and the oldest line beyond the capacity goes; otherwise unchanged. */
    private fun GateState.holding(line: LogLine): GateState =
        if (mode == LogMode.Unknown) copy(buffer = (buffer + line).takeLast(BUFFER_CAPACITY)) else this
}
