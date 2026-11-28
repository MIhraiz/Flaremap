package com.raddware.flaremap.core.logging

import kotlin.time.Instant

private const val HEADER = "flaremap-crash-record 1"
private const val TIME = "time"
private const val APP_VERSION = "appVersion"
private const val PLATFORM = "platform"
private const val EXCEPTION = "exception"
private const val MESSAGE = "message"
private const val FRAME = "frame"
private val HEADER_KEYS = listOf(TIME, APP_VERSION, PLATFORM)

/**
 * The crash marker's text: a header line, then one `key value` line each, in a fixed order. Values are escaped
 * (backslash, line feed and carriage return), so a message or frame with a line break stays on its line. Written by
 * hand, because no serialization format is approved.
 */
internal object CrashMarker {
    fun format(report: CrashReport): String = buildString {
        append(HEADER).append('\n')
        line(TIME, report.time.toEpochMilliseconds().toString())
        line(APP_VERSION, report.appVersion)
        line(PLATFORM, report.platform)
        report.exceptions.forEach { exception ->
            line(EXCEPTION, exception.type)
            exception.message?.let { line(MESSAGE, it) }
            exception.frames.forEach { line(FRAME, it) }
        }
    }

    /** The report, or `null` when [text] is not a marker in exactly the form [format] writes (ARCH-04). */
    fun parse(text: String): CrashReport? {
        val lines = text.removeSuffix("\n").split('\n')
        val fields = lines.drop(1).map { line ->
            Field(line.substringBefore(' '), unescape(line.substringAfter(' ', missingDelimiterValue = "")))
        }
        val keys = fields.take(HEADER_KEYS.size).map { it.key }
        val time = fields.firstOrNull()?.value?.toLongOrNull()?.let(Instant::fromEpochMilliseconds)
        val exceptions = exceptions(fields.drop(HEADER_KEYS.size))
        val complete = lines.first() == HEADER && keys == HEADER_KEYS && fields.all { it.value != null }
        return if (complete && time != null && exceptions != null) {
            CrashReport(time, fields[1].value.orEmpty(), fields[2].value.orEmpty(), exceptions)
        } else {
            null
        }
    }

    /** Each exception is its line, at most one message line, then its frame lines; `null` for anything else. */
    private fun exceptions(fields: List<Field>): List<ExceptionRecord>? {
        val starts = fields.indices.filter { fields[it].key == EXCEPTION }
        if (starts.firstOrNull() != 0) return null
        val records = (starts + fields.size).zipWithNext { from, to -> exception(fields.subList(from, to)) }
        return records.takeIf { all -> all.none { it == null } }?.filterNotNull()
    }

    private fun exception(fields: List<Field>): ExceptionRecord? {
        val rest = fields.drop(1)
        val message = rest.firstOrNull()?.takeIf { it.key == MESSAGE }
        val frames = if (message == null) rest else rest.drop(1)
        return if (frames.all { it.key == FRAME }) {
            ExceptionRecord(fields.first().value.orEmpty(), message?.value, frames.map { it.value.orEmpty() })
        } else {
            null
        }
    }

    private fun StringBuilder.line(key: String, value: String) {
        append(key).append(' ').append(escape(value)).append('\n')
    }

    private fun escape(value: String): String = buildString {
        value.forEach { char ->
            when (char) {
                BACKSLASH -> append(BACKSLASH).append(BACKSLASH)
                '\n' -> append(BACKSLASH).append('n')
                '\r' -> append(BACKSLASH).append('r')
                else -> append(char)
            }
        }
    }

    /** `null` for an escape that [escape] never writes, or a backslash at the end. */
    private fun unescape(value: String): String? {
        val result = StringBuilder()
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == BACKSLASH) {
                result.append(
                    when (value.getOrNull(index + 1)) {
                        BACKSLASH -> BACKSLASH
                        'n' -> '\n'
                        'r' -> '\r'
                        else -> return null
                    },
                )
                index += 2
            } else {
                result.append(char)
                index += 1
            }
        }
        return result.toString()
    }

    /** One `key value` line; [value] is `null` when its escaping is broken. */
    private class Field(val key: String, val value: String?)
}

private const val BACKSLASH = '\\'
