package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.logging.ProblemReport

/** What the start error offers beside "Start fresh", which has a quieter place of its own ([offersStartFresh]). */
internal enum class StartErrorButton {
    TryAgain,
    Report,
    SaveCopy,
    UpdateApp,
}

/**
 * The buttons for [cause], in the order they are shown; the first is the filled one (start-error draft, section 3;
 * owner, 2026-12-22). "Save a copy" is left out where this platform cannot save a file (S1115).
 */
internal fun startErrorButtons(cause: StorageCause, canSave: Boolean): List<StartErrorButton> = when (cause) {
    StorageCause.Damaged -> listOf(StartErrorButton.SaveCopy, StartErrorButton.Report)

    StorageCause.NewerVersion ->
        listOf(StartErrorButton.UpdateApp, StartErrorButton.SaveCopy, StartErrorButton.Report)

    // A copy of a file that another program holds may not fit together.
    StorageCause.InUse -> listOf(StartErrorButton.TryAgain, StartErrorButton.Report)

    // What is left is not the data any more and cannot be copied (S1076, S1193).
    StorageCause.ResetPending -> listOf(StartErrorButton.TryAgain, StartErrorButton.Report)

    // For a library that does not load this is a proposal; what it offers is open (S1111, S1113).
    StorageCause.NoSpace, StorageCause.NotKnown, StorageCause.LibraryNotLoaded ->
        listOf(StartErrorButton.TryAgain, StartErrorButton.Report, StartErrorButton.SaveCopy)
}.filter { canSave || it != StartErrorButton.SaveCopy }

/** Only where the data is lost anyway, its delete began or the app cannot tell: never where it is, or may be, whole. */
internal val StorageCause.offersStartFresh: Boolean
    get() = when (this) {
        StorageCause.Damaged, StorageCause.ResetPending, StorageCause.NotKnown -> true
        StorageCause.NewerVersion, StorageCause.NoSpace, StorageCause.InUse, StorageCause.LibraryNotLoaded -> false
    }

/** What runs with the data's files, one at a time. It begins after the unlock. */
internal enum class StartErrorWork {
    /** The copy is made, the save dialog included. */
    Saving,

    /** Everything is deleted. It cannot be stopped, so nothing closes the question meanwhile. */
    Deleting,
}

/** What the status card says, on the screen or, while "Start fresh?" is open, in the question (MVI-10). */
internal sealed interface StartErrorNotice {
    /** The copy was written; [name] is the name the app gave it, never a path. */
    data class CopySaved(val name: String) : StartErrorNotice

    /** The place the user chose could not be written to; it can be tried again. */
    data object CopyNotWritten : StartErrorNotice

    /** The data's own files could not be read, so trying again cannot help. */
    data object CopyNotRead : StartErrorNotice

    /** The device has a lock and its prompt could not be shown (S1080). On the screen it is "Save a copy"'s. */
    data object UnlockNotConfirmed : StartErrorNotice

    /** "Update the app" opens nothing yet (owner, 2026-12-22). */
    data object UpdateNotBuilt : StartErrorNotice

    /** The delete could not begin, and the data is as it was. In the question, or on the screen once that is closed. */
    data object NothingDeleted : StartErrorNotice

    /**
     * Only in the question: the delete broke in a way nobody foresaw. How far it had come is not known, so it promises
     * nothing (S1119).
     */
    data object DeleteBroke : StartErrorNotice

    /** Only in the question, whose words and buttons it replaces: the app finishes the delete by itself (S1081). */
    data object DeleteUnfinished : StartErrorNotice
}

/** What a delete that failed says, after which its button is "Try again". */
internal val deleteFailures =
    setOf(StartErrorNotice.NothingDeleted, StartErrorNotice.DeleteBroke, StartErrorNotice.DeleteUnfinished)

/**
 * The open question "Start fresh?": whether its box is ticked, and what went wrong since it opened.
 *
 * [isUnfinished] stays from a delete that did not finish until the question closes, also while it is tried again: the
 * data is not kept from then on, so the question has other words and no "Cancel" (ADR 0015, decision 4; S1190). While
 * such a delete is pending the question opens like this ([StorageCause.ResetPending], S1193).
 */
internal data class StartFreshQuestion(
    val isUnderstood: Boolean = false,
    val notice: StartErrorNotice? = null,
    val isUnfinished: Boolean = notice == StartErrorNotice.DeleteUnfinished,
)

/** What the report's "Copy" says: ready, or for a moment how the copy went. */
internal enum class ReportCopy { Ready, Copied, Failed }

/**
 * The open sheet "Report a problem". [email] is built once, masked, when it opens, so what is shown is what is sent; it
 * stays as it was if the cause changes meanwhile (S1187). Its text is in English, for its reader (L10N-05: content).
 */
internal data class StartErrorReport(
    val email: ProblemReport,
    /** No email app took it, so copying is what is left. */
    val hasNoMailApp: Boolean = false,
    val copy: ReportCopy = ReportCopy.Ready,
)

/**
 * The start error (ADR 0015, decision 3). [cause] is `null` while it is not shown. It is the app's error state itself
 * and the logo covers the wait before it, so it has no `ScreenPhase` (a named exception to MVI-01).
 */
internal data class StartErrorState(
    val cause: StorageCause? = null,
    /** Whether this platform can save a file for the user (ARCH-02). */
    val canSave: Boolean = true,
    /** The user's own "Try again" runs; the attempts the app makes by itself do not show. */
    val isRetrying: Boolean = false,
    val work: StartErrorWork? = null,
    /** A copy was saved since the error is shown, so the question no longer suggests one. */
    val isCopySaved: Boolean = false,
    val notice: StartErrorNotice? = null,
    val question: StartFreshQuestion? = null,
    /** Never open together with the [question]. */
    val report: StartErrorReport? = null,
) {
    val buttons: List<StartErrorButton> get() = cause?.let { startErrorButtons(it, canSave) }.orEmpty()

    val offersStartFresh: Boolean get() = cause?.offersStartFresh == true

    private val offersCopy: Boolean get() = StartErrorButton.SaveCopy in buttons

    val canSaveCopy: Boolean get() = offersCopy && work == null

    /** Off while a copy is made, so the data is not deleted under it. */
    val canStartFresh: Boolean get() = offersStartFresh && work == null

    /** Only a delete that is pending needs no ticked box: it was confirmed before it began (S1193). */
    val canDelete: Boolean
        get() = question != null && canStartFresh &&
            (question.isUnderstood || (question.isUnfinished && cause == StorageCause.ResetPending))

    /** [StartErrorPartial.SavingStarted] was accepted and the cause still offers it: the copy may be made. */
    val isCopyBegun: Boolean get() = work == StartErrorWork.Saving && offersCopy

    /** [StartErrorPartial.DeletingStarted] was accepted and the cause still offers it: everything may be deleted. */
    val isDeleteBegun: Boolean get() = work == StartErrorWork.Deleting && offersStartFresh
}

internal sealed interface StartErrorIntent {
    /** The start intent: follows whether the data opened, and why not, for the Store's life. */
    data object ObserveStart : StartErrorIntent

    data object TryAgain : StartErrorIntent

    /** "Save a copy" on the screen and in the question, and "Try again" on a copy's card. */
    data object SaveCopy : StartErrorIntent

    data object UpdateApp : StartErrorIntent

    /** "Report a problem": opens the sheet with the email. */
    data object OpenReport : StartErrorIntent

    /** The sheet's Close, Back, Escape or a tap outside it. */
    data object CloseReport : StartErrorIntent

    data object OpenEmail : StartErrorIntent

    /** "Copy" in the sheet was pressed; the screen has the clipboard, and says whether it took the message. */
    data class ReportCopied(val isCopied: Boolean) : StartErrorIntent

    data object DismissNotice : StartErrorIntent

    /** "Start fresh": opens the question. */
    data object OpenQuestion : StartErrorIntent

    /** "Cancel", "Close", Back, Escape or a tap outside the question. */
    data object CloseQuestion : StartErrorIntent

    /** The question's box was ticked or cleared. */
    data class SetUnderstood(val isUnderstood: Boolean) : StartErrorIntent

    /**
     * "Delete everything", and "Try again" after a delete that did not finish. The screen gives no [confirmation]: the
     * Store adds the one it was given under ([StartFreshConfirmation]), and without one nothing is deleted.
     */
    data class DeleteEverything(val confirmation: Int? = null) : StartErrorIntent
}

internal sealed interface StartErrorPartial {
    data class CauseShown(val cause: StorageCause) : StartErrorPartial

    /** The data is open and the app shows in place of the error. */
    data object Left : StartErrorPartial

    data object RetryStarted : StartErrorPartial

    data object RetryEnded : StartErrorPartial

    /** Accepted only where the State offers a copy at that moment ([StartErrorState.canSaveCopy]). */
    data object SavingStarted : StartErrorPartial

    /** [notice] is `null` when there is nothing to say: the dialog was closed, the data opened, or it never began. */
    data class SavingEnded(val notice: StartErrorNotice?) : StartErrorPartial

    /** The device's unlock could not be asked before a delete; told in the question, unless it was given up. */
    data object DeletingNotConfirmed : StartErrorPartial

    /** Accepted only where the question is open and ticked at that moment ([StartErrorState.canDelete]). */
    data object DeletingStarted : StartErrorPartial

    /**
     * Ends a delete that was accepted. [notice] is `null` when the question is done with: everything is deleted, the
     * data opened, or it was given up or no longer offered before it began.
     */
    data class DeletingEnded(val notice: StartErrorNotice?) : StartErrorPartial

    /** The delete failed in a way nobody foresaw; how far it had come decides what is said. */
    data object DeletingFailed : StartErrorPartial

    data class Noticed(val notice: StartErrorNotice) : StartErrorPartial

    data object NoticeDismissed : StartErrorPartial

    data object QuestionOpened : StartErrorPartial

    data object QuestionClosed : StartErrorPartial

    data class UnderstoodSet(val isUnderstood: Boolean) : StartErrorPartial

    data class ReportOpened(val email: ProblemReport) : StartErrorPartial

    /** The sheet was closed, or an email app has the message. */
    data object ReportClosed : StartErrorPartial

    data object MailNotOpened : StartErrorPartial

    data class ReportCopyShown(val copy: ReportCopy) : StartErrorPartial
}
