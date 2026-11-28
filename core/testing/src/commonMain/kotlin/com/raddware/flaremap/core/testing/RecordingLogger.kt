package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag

/** An [AppLogger] for tests that keeps every call, in order, so a test asserts what was logged. Not thread-safe. */
public class RecordingLogger : AppLogger {
    public enum class Level { Debug, Info, Warn, Error }

    public data class Entry(
        public val level: Level,
        public val tag: LogTag,
        public val event: LogEvent,
        public val cause: Throwable? = null,
        public val id: Long? = null,
    )

    private val recorded = mutableListOf<Entry>()

    /** Every call so far, oldest first. */
    public val entries: List<Entry> get() = recorded.toList()

    override fun debug(tag: LogTag, event: LogEvent, id: Long?) {
        recorded += Entry(Level.Debug, tag, event, id = id)
    }

    override fun info(tag: LogTag, event: LogEvent, id: Long?) {
        recorded += Entry(Level.Info, tag, event, id = id)
    }

    override fun warn(tag: LogTag, event: LogEvent, cause: Throwable?, id: Long?) {
        recorded += Entry(Level.Warn, tag, event, cause, id)
    }

    override fun error(tag: LogTag, event: LogEvent, cause: Throwable?, id: Long?) {
        recorded += Entry(Level.Error, tag, event, cause, id)
    }
}
