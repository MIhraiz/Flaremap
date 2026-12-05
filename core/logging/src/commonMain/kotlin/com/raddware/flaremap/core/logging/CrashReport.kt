package com.raddware.flaremap.core.logging

import kotlin.time.Instant

/** A recorded crash: the throwable first, then each of its causes. */
public data class CrashReport(
    public val time: Instant,
    public val appVersion: String,
    public val platform: String,
    public val exceptions: List<ExceptionRecord>,
) {
    /**
     * The text the user previews and may submit. Messages are masked again here, so a report built anywhere shows no
     * email or number in a message (ADR 0008).
     */
    public fun text(): String = buildString {
        append("Flaremap crash report\n")
        append("Time: ").append(time.toString()).append('\n')
        append("App version: ").append(appVersion).append('\n')
        append("Platform: ").append(platform).append('\n')
        appendExceptions(maskedExceptions())
    }

    /**
     * The exceptions alone, as [text] writes them: each one's type and message, then its frames, the first as
     * "exception" and each cause as "caused by". Messages are masked again, as in [text] (ADR 0008). The debug crash
     * record draws it as the stack trace (ADR 0010).
     */
    public fun traceText(): String = buildString { appendExceptions(maskedExceptions()) }.removePrefix("\n")

    private fun maskedExceptions(): List<ExceptionRecord> =
        exceptions.map { it.copy(message = it.message?.let(MessageMasker::mask)) }
}

/** One throwable: its type, its message with emails and numbers masked, and its stack frames, which are not masked. */
public data class ExceptionRecord(
    public val type: String,
    public val message: String?,
    public val frames: List<String>,
)

/** One line per exception ("exception", then "caused by"), each followed by its frames. */
internal fun StringBuilder.appendExceptions(exceptions: List<ExceptionRecord>) {
    exceptions.forEachIndexed { index, exception ->
        append('\n').append(if (index == 0) "exception " else "caused by ").append(exception.type)
        exception.message?.let { append(": ").append(it) }
        exception.frames.forEach { append("\n    at ").append(it) }
    }
}
