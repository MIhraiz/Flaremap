package com.raddware.flaremap.core.logging

import org.koin.core.annotation.Single

/** [AppLogger] that builds each line from its typed parts, only once the [LogGate] admits it. */
@Single
internal class GatedLogger(private val gate: LogGate, private val frames: ThrowableFrames) : AppLogger {
    override fun debug(tag: LogTag, event: LogEvent, id: Long?) {
        gate.offer { LogLine(LogLevel.Debug, tag, text(event, id, cause = null)) }
    }

    override fun info(tag: LogTag, event: LogEvent, id: Long?) {
        gate.offer { LogLine(LogLevel.Info, tag, text(event, id, cause = null)) }
    }

    override fun warn(tag: LogTag, event: LogEvent, cause: Throwable?, id: Long?) {
        gate.offer { LogLine(LogLevel.Warn, tag, text(event, id, cause)) }
    }

    override fun error(tag: LogTag, event: LogEvent, cause: Throwable?, id: Long?) {
        gate.offer { LogLine(LogLevel.Error, tag, text(event, id, cause)) }
    }

    /** The masker runs on each message while it is captured, never on the composed line. */
    private fun text(event: LogEvent, id: Long?, cause: Throwable?): String = buildString {
        append(event.name)
        id?.let { append(" id=").append(it) }
        cause?.let { appendExceptions(exceptionRecords(it, frames)) }
    }
}
