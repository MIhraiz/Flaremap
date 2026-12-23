package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.logging.CrashReports
import com.raddware.flaremap.core.logging.LogArchive
import com.raddware.flaremap.core.logging.ProblemReport
import com.raddware.flaremap.core.logging.ProblemReports
import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.MailFile
import com.raddware.flaremap.core.platform.MailResult
import com.raddware.flaremap.core.platform.ReportMail
import org.koin.core.annotation.Single

/** The local log and its report, as the screen needs them. */
@Single
internal class LogRecords(
    private val archive: LogArchive,
    private val crashes: CrashReports,
    private val reports: ProblemReports,
    private val mail: ReportMail,
    private val deletes: LogDeletes,
) {
    val canShare: Boolean get() = mail.canShare

    /** Reads the log and the pending crash once and builds the report; a crash that cannot be read is none. */
    suspend fun preview(): LogPreview = when (val log = archive.read()) {
        is Outcome.Failure -> LogPreview.Unreadable

        is Outcome.Success -> {
            val crash = (crashes.pending() as? Outcome.Success)?.value
            if (log.value.isEmpty() && crash == null) {
                LogPreview.Empty
            } else {
                LogPreview.Ready(reports.ofLog(log.value, crash))
            }
        }
    }

    /** Empties the log and removes the report file; see [LogDeletes]. */
    suspend fun delete(): Outcome<Unit> = deletes.delete()

    suspend fun open(report: ProblemReport): MailResult =
        mail.open(MailDraft(report.to, report.subject, report.body, report.file()))

    /** Shares the attached file; a report of the log always has one. */
    suspend fun share(file: MailFile): MailResult = mail.share(file)
}

/** The report's attachment as the mail app takes it. */
internal fun ProblemReport.file(): MailFile? = attachment?.let { MailFile(it.name, it.text) }
