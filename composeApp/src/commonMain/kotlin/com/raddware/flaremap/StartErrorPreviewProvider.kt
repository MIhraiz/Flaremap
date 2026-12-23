package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.logging.ProblemReport
import com.raddware.flaremap.core.logging.REPORT_ADDRESS

/**
 * The start-error draft's frames (UI-07): the cause not known first (the primary state), then each other cause, the
 * busy buttons, each card, the question in each of its states, and the report.
 */
internal class StartErrorPreviewProvider : ThemedPreviewParameterProvider<StartErrorState>() {
    override fun parameters(language: AppLanguage): Set<StartErrorState> {
        val main = StartErrorState(StorageCause.NotKnown)
        val asked = main.copy(question = StartFreshQuestion())
        val ticked = main.copy(question = StartFreshQuestion(isUnderstood = true))
        val report = StartErrorReport(ProblemReport(REPORT_ADDRESS, SUBJECT, BODY, attachment = null))
        return setOf(main) +
            StorageCause.entries.map(::StartErrorState) +
            StartErrorState(StorageCause.NewerVersion, notice = StartErrorNotice.UpdateNotBuilt) +
            main.copy(isRetrying = true) +
            main.copy(work = StartErrorWork.Saving) +
            cards.map { main.copy(notice = it) } +
            asked +
            asked.copy(isCopySaved = true) +
            answers.map { main.copy(question = StartFreshQuestion(isUnderstood = true, notice = it)) } +
            ticked.copy(work = StartErrorWork.Deleting) +
            ticked.copy(work = StartErrorWork.Deleting, isCopySaved = true) +
            main.copy(work = StartErrorWork.Deleting, question = StartFreshQuestion(true, isUnfinished = true)) +
            StartErrorState(StorageCause.ResetPending, question = StartFreshQuestion(isUnfinished = true)) +
            main.copy(report = report) +
            main.copy(report = report.copy(hasNoMailApp = true))
    }

    private companion object {
        val cards = listOf(
            StartErrorNotice.CopySaved("flaremap-data-2026-01-02.zip"),
            StartErrorNotice.CopyNotWritten,
            StartErrorNotice.CopyNotRead,
            StartErrorNotice.UnlockNotConfirmed,
        )
        val answers = listOf(
            StartErrorNotice.UnlockNotConfirmed,
            StartErrorNotice.NothingDeleted,
            StartErrorNotice.DeleteBroke,
            StartErrorNotice.DeleteUnfinished,
        )
        const val SUBJECT = "Flaremap problem: the app could not open its data"
        const val BODY = "Problem: the app could not open its data\nCause: not classified\nError: SQLiteException\n" +
            "Message: Error code: <number>, message: unable to open <path>\nApp: Flaremap 0.1.0 (build 12)\n" +
            "Platform: Android 15\nTime: 2026-01-02T09:14:00Z\nFrames:"
    }
}
