package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.logging.ProblemReport
import com.raddware.flaremap.core.logging.ProblemReports
import com.raddware.flaremap.core.logging.ReportFailure
import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.MailResult
import com.raddware.flaremap.core.platform.ReportMail
import org.koin.core.annotation.Single

/** What the report says happened. The email is in English, for its reader, whatever the app's language is. */
private const val PROBLEM = "the app could not open its data"

/** What the report says in place of the error's type when no exception told why. */
internal const val NO_EXCEPTION: String = "no exception"

/** "Report a problem" (ADR 0008, amended 2026-12-22): the email about why the data could not be opened. */
@Single
internal class StartErrorReports(
    private val opening: DataOpening,
    private val reports: ProblemReports,
    private val mail: ReportMail,
) {
    /**
     * The report of how the data is refused at this moment; `null` if it is not. The failure's raw message goes from
     * here into the builder, which masks it, and nowhere else: what the State gets is the masked report (SEC-01).
     */
    fun ofNow(): ProblemReport? = (opening.state.value as? DataState.Refused)?.let { refused ->
        val detail = refused.detail
        val failure = ReportFailure(detail?.type ?: NO_EXCEPTION, detail?.message, frames = emptyList())
        reports.ofFailure(PROBLEM, refused.cause.inEnglish, failure)
    }

    /** Opens [report] as an email draft with nothing attached, and answers what changes in the sheet, or `null`. */
    suspend fun open(report: ProblemReport): StartErrorPartial? =
        when (mail.open(MailDraft(report.to, report.subject, report.body, attachment = null))) {
            MailResult.Opened, MailResult.Sent -> StartErrorPartial.ReportClosed

            MailResult.Cancelled -> null

            // With nothing attached there is nothing to save, so the second cannot come; no answer is silent.
            MailResult.NoMailApp, MailResult.NotSaved -> StartErrorPartial.MailNotOpened
        }
}

/** The cause as the report names it; the draft's "not classified" where the app cannot tell. */
private val StorageCause.inEnglish: String
    get() = when (this) {
        StorageCause.Damaged -> "damaged data file"
        StorageCause.NewerVersion -> "data from a newer version of the app"
        StorageCause.NoSpace -> "no free space"
        StorageCause.InUse -> "in use by another program"
        StorageCause.LibraryNotLoaded -> "SQLite did not load"
        StorageCause.ResetPending -> "a delete that did not finish"
        StorageCause.NotKnown -> "not classified"
    }
