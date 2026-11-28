package com.raddware.flaremap.core.logging

/**
 * The only way to log. There is no text parameter: a line is the [LogEvent]'s name, an optional numeric [id] and,
 * for a [cause], each exception's type, its message with emails and numbers masked, and its stack frames (ADR 0008).
 */
public interface AppLogger {
    public fun debug(tag: LogTag, event: LogEvent, id: Long? = null)

    public fun info(tag: LogTag, event: LogEvent, id: Long? = null)

    public fun warn(tag: LogTag, event: LogEvent, cause: Throwable? = null, id: Long? = null)

    public fun error(tag: LogTag, event: LogEvent, cause: Throwable? = null, id: Long? = null)
}
