package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.BuildInfo
import org.koin.core.annotation.Single
import kotlin.time.Clock

/** The address the owner gave for problem reports (S523). */
public const val REPORT_ADDRESS: String = "mohammad.a.ihraiz@gmail.com"

/** An email draft: [body] goes in the email, [attachment], when there is one, is attached to it (ADR 0008). */
public data class ProblemReport(
    public val to: String,
    public val subject: String,
    public val body: String,
    public val attachment: ReportFile?,
)

/** A text file to attach, named [name]. */
public data class ReportFile(public val name: String, public val text: String)

/** One failure as its caller has it: its type, its raw message and its frames, none of them masked yet. */
public data class ReportFailure(public val type: String, public val message: String?, public val frames: List<String>)

/**
 * Builds the reports the user previews and sends themselves (ADR 0008, amended 2026-12-22). It needs no database, so
 * the start error can use it while the data cannot be opened (ADR 0015). Every message and the log go through
 * [MessageMasker]; the text is English, for the reader of the email.
 */
public interface ProblemReports {
    /**
     * The start error's report: [problem] and [cause] are the caller's words; everything is in the body. The subject
     * names [problem] too, and the two together fit the link (see [MAX_BODY_LENGTH]).
     */
    public fun ofFailure(problem: String, cause: String, failure: ReportFailure): ProblemReport

    /** Settings' report: the facts in the body, the whole [log] and the pending [crash] in the attachment. */
    public fun ofLog(log: String, crash: CrashReport?): ProblemReport
}

/** The one [ProblemReports]. */
@Single
internal class MaskedProblemReports(private val buildInfo: BuildInfo, private val clock: Clock) : ProblemReports {
    override fun ofFailure(problem: String, cause: String, failure: ReportFailure): ProblemReport {
        val named = problem.fittedTo(MAX_WORDS_LENGTH)
        val subject = "Flaremap problem: $named"
        val room = MAX_BODY_LENGTH - linkLength(subject)
        val head = listOf(
            "Problem: $named",
            "Cause: ${cause.fittedTo(MAX_WORDS_LENGTH)}",
            "Error: ${failure.type.fittedTo(MAX_WORDS_LENGTH)}",
        )
        val tail = facts() + "Frames:"
        val fixed = (head + tail + MESSAGE_LABEL).sumOf { linkLength(it) + LINE_BREAK_LENGTH }
        val message = failure.message?.let { MessageMasker.mask(MessageMasker.cut(it)) }.orEmpty()
            .fittedTo(room - fixed)
        val lines = (head + (MESSAGE_LABEL + message) + tail).toMutableList()
        var length = lines.sumOf { linkLength(it) + LINE_BREAK_LENGTH }
        for (frame in ownFrames(failure.frames)) {
            if (length + linkLength(frame) + LINE_BREAK_LENGTH > room) break
            lines += frame
            length += linkLength(frame) + LINE_BREAK_LENGTH
        }
        return ProblemReport(REPORT_ADDRESS, subject, lines.joinToString("\n"), attachment = null)
    }

    override fun ofLog(log: String, crash: CrashReport?): ProblemReport {
        val body = (listOf("Flaremap problem report") + facts() + ATTACH_LINE)
            .joinToString("\n")
        val text = buildString {
            append("Flaremap report\n")
            facts().forEach { append(it).append('\n') }
            append("\nLast crash\n")
            append(crash?.let(::crashText) ?: "None")
            append("\n\nLog\n")
            append(log.ifEmpty { "The log is empty." }.let(MessageMasker::maskPaths))
        }
        return ProblemReport(REPORT_ADDRESS, "Flaremap problem report", body, ReportFile(REPORT_FILE_NAME, text))
    }

    private fun facts(): List<String> {
        val build = buildInfo.buildNumber.takeIf { it.isNotEmpty() }?.let { " (build $it)" }.orEmpty()
        return listOf(
            "App: Flaremap ${buildInfo.appVersion}$build",
            "Platform: ${buildInfo.systemVersion}",
            "Time: ${clock.now()}",
        )
    }

    /** The record's time and version, then each exception with its message masked again, paths included. */
    private fun crashText(crash: CrashReport): String = buildString {
        append("Time: ").append(crash.time.toString()).append('\n')
        append("App version: ").append(crash.appVersion)
        crash.exceptions.forEachIndexed { index, exception ->
            append('\n').append(if (index == 0) "Error: " else "Caused by: ").append(exception.type)
            exception.message?.let { append("\nMessage: ").append(MessageMasker.mask(it)) }
            ownFrames(exception.frames).forEach { append("\n    at ").append(it) }
        }
    }

    private fun ownFrames(frames: List<String>): List<String> = frames.filter { OWN_CODE in it }.take(MAX_OWN_FRAMES)

    private companion object {
        const val MESSAGE_LABEL = "Message: "
        const val OWN_CODE = "com.raddware.flaremap"
    }
}

/** The attachment's file name; one at a time is kept (ADR 0008, amended 2026-12-22). */
public const val REPORT_FILE_NAME: String = "flaremap-report.txt"

/**
 * The body's last line in Settings' report. The same on every platform, so the preview is the email: the phones attach
 * the file, and the desktop's user attaches the file they saved (ADR 0008, amended 2026-12-22).
 */
internal const val ATTACH_LINE: String =
    "The report is in the file $REPORT_FILE_NAME. If it is not attached, please attach it."

/**
 * The longest subject and body together as a `mailto:` link writes them, each character other than a letter, a digit,
 * `-`, `_` and `.` written as `%XX` per UTF-8 byte, so the whole link stays under the 2,083 characters Windows opens.
 */
internal const val MAX_BODY_LENGTH: Int = 1800

/**
 * The most a caller's words or an error's type take in a link, so a long problem cannot crowd out the message and its
 * frames, which say most about it.
 */
private const val MAX_WORDS_LENGTH = 300

/** A line break as a link writes it, `%0A`. */
private const val LINE_BREAK_LENGTH = 3

/** The length of [text] in a `mailto:` link (see [MAX_BODY_LENGTH]). */
internal fun linkLength(text: String): Int =
    text.encodeToByteArray().sumOf { byte -> if (byte.toInt().toChar() in UNRESERVED) 1 else PERCENT_BYTE }

/**
 * The characters every `mailto:` encoder writes as they are; every other byte is counted as `%XX`, also `~` and `*`,
 * which some encoders keep, so the count is never short.
 */
private val UNRESERVED: Set<Char> = (('a'..'z') + ('A'..'Z') + ('0'..'9') + "-_.".toList()).toSet()

/** The longest start of this text whose [linkLength] is at most [room], never ending inside a surrogate pair. */
private fun String.fittedTo(room: Int): String {
    var end = 0
    var length = 0
    while (end < this.length) {
        val step = if (this[end].isHighSurrogate() && end + 1 < this.length) 2 else 1
        val next = linkLength(substring(end, end + step))
        if (length + next > room) break
        length += next
        end += step
    }
    return substring(0, end)
}

/** A byte written as `%XX`. */
private const val PERCENT_BYTE = 3

/** At most this many frames of the app's own code per throwable in a report. */
internal const val MAX_OWN_FRAMES: Int = 8
