package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.mvi.Reducer

/**
 * The start error's only State writer (MVI-05). Once the error is left, and before it is shown, only a cause changes
 * anything: a result that comes late is told to nobody.
 */
internal object StartErrorReducer : Reducer<StartErrorState, StartErrorPartial> {
    override fun reduce(state: StartErrorState, partial: StartErrorPartial): StartErrorState = when {
        partial is StartErrorPartial.CauseShown -> state.showing(partial.cause)
        state.cause == null -> state
        else -> shown(state, partial)
    }

    private fun shown(state: StartErrorState, partial: StartErrorPartial): StartErrorState = when (partial) {
        is StartErrorPartial.CauseShown -> state.showing(partial.cause)

        StartErrorPartial.Left -> StartErrorState(canSave = state.canSave)

        StartErrorPartial.RetryStarted -> state.copy(isRetrying = true)

        StartErrorPartial.RetryEnded -> state.copy(isRetrying = false)

        is StartErrorPartial.Noticed -> state.with(partial.notice)

        StartErrorPartial.NoticeDismissed -> state.copy(notice = null)

        StartErrorPartial.SavingStarted, is StartErrorPartial.SavingEnded -> saving(state, partial)

        StartErrorPartial.DeletingNotConfirmed, StartErrorPartial.DeletingStarted,
        is StartErrorPartial.DeletingEnded, StartErrorPartial.DeletingFailed,
        -> deleting(state, partial)

        StartErrorPartial.QuestionOpened, StartErrorPartial.QuestionClosed, is StartErrorPartial.UnderstoodSet ->
            question(state, partial)

        is StartErrorPartial.ReportOpened, StartErrorPartial.ReportClosed, StartErrorPartial.MailNotOpened,
        is StartErrorPartial.ReportCopyShown,
        -> report(state, partial)
    }

    /** A copy begins only where it is offered now, whatever was offered when it was asked for. */
    private fun saving(state: StartErrorState, partial: StartErrorPartial): StartErrorState = when {
        partial == StartErrorPartial.SavingStarted && state.canSaveCopy -> state.working(StartErrorWork.Saving)

        partial is StartErrorPartial.SavingEnded && state.work != StartErrorWork.Deleting ->
            state.copy(work = null).withCopy(partial.notice)

        else -> state
    }

    /**
     * The delete begins only while the question is open now and its box ticked, so one that was closed, cleared or
     * taken away by a new cause meanwhile wins (S1114). While an earlier delete is pending the question has no box, and
     * being open is enough (S1193). It is open for as long as the delete runs, so the end has a place there.
     */
    private fun deleting(state: StartErrorState, partial: StartErrorPartial): StartErrorState {
        val isDeleting = state.work == StartErrorWork.Deleting
        return when {
            partial == StartErrorPartial.DeletingNotConfirmed && state.canDelete ->
                state.with(StartErrorNotice.UnlockNotConfirmed)

            partial == StartErrorPartial.DeletingStarted && state.canDelete -> state.working(StartErrorWork.Deleting)

            partial is StartErrorPartial.DeletingEnded && isDeleting -> state.deleted(partial.notice)

            // It may have stopped before it touched anything or after it deleted everything.
            partial == StartErrorPartial.DeletingFailed && isDeleting -> state.deleted(StartErrorNotice.DeleteBroke)

            // It had not begun, so nothing was touched. Without a question it is told on the screen.
            partial == StartErrorPartial.DeletingFailed -> state.with(StartErrorNotice.NothingDeleted)

            else -> state
        }
    }

    private fun question(state: StartErrorState, partial: StartErrorPartial): StartErrorState = when {
        partial is StartErrorPartial.UnderstoodSet && state.work != StartErrorWork.Deleting ->
            state.copy(question = state.question?.copy(isUnderstood = partial.isUnderstood))

        partial == StartErrorPartial.QuestionClosed && state.work != StartErrorWork.Deleting ->
            state.copy(question = null)

        partial == StartErrorPartial.QuestionOpened && state.canStartFresh && state.isAlone ->
            state.copy(question = StartFreshQuestion(isUnfinished = state.cause == StorageCause.ResetPending))

        else -> state
    }

    private fun report(state: StartErrorState, partial: StartErrorPartial): StartErrorState = when {
        partial is StartErrorPartial.ReportOpened && state.isAlone ->
            state.copy(report = StartErrorReport(partial.email))

        partial == StartErrorPartial.ReportClosed -> state.copy(report = null)

        partial == StartErrorPartial.MailNotOpened -> state.copy(report = state.report?.copy(hasNoMailApp = true))

        partial is StartErrorPartial.ReportCopyShown -> state.copy(report = state.report?.copy(copy = partial.copy))

        else -> state
    }
}

/** Nothing is open over the screen. */
private val StartErrorState.isAlone: Boolean get() = question == null && report == null

/**
 * What the new [cause] does not offer goes with the old one: the question, and a card that asks for its button.
 *
 * A delete that is pending makes the question the unfinished one, and that goes once the delete has finished.
 */
private fun StartErrorState.showing(cause: StorageCause): StartErrorState {
    val next = copy(cause = cause)
    val isPending = cause == StorageCause.ResetPending
    val hasFinished = this.cause == StorageCause.ResetPending && !isPending
    val isKept = work == StartErrorWork.Deleting || (cause.offersStartFresh && !hasFinished)
    return next.copy(
        notice = notice?.takeIf { (it.button == null || it.button in next.buttons) && next.canTell(it) },
        question = question?.takeIf { isKept }?.let { if (isPending) it.asUnfinished() else it },
    )
}

/** While a delete is pending the screen says that it did not finish, and "Nothing was deleted" would be wrong. */
private fun StartErrorState.canTell(notice: StartErrorNotice): Boolean =
    cause != StorageCause.ResetPending || notice !in deleteFailures

/** The button a card asks for again; `null` for one that only tells what happened. */
private val StartErrorNotice.button: StartErrorButton?
    get() = when (this) {
        StartErrorNotice.CopyNotWritten, StartErrorNotice.UnlockNotConfirmed -> StartErrorButton.SaveCopy

        StartErrorNotice.UpdateNotBuilt -> StartErrorButton.UpdateApp

        is StartErrorNotice.CopySaved, StartErrorNotice.CopyNotRead, StartErrorNotice.NothingDeleted,
        StartErrorNotice.DeleteBroke, StartErrorNotice.DeleteUnfinished,
        -> null
    }

/** What an earlier try said goes when the next one begins. */
private fun StartErrorState.working(work: StartErrorWork): StartErrorState =
    copy(work = work, notice = null, question = question?.copy(notice = null))

/** The card is in the question while that is open, because it covers the screen's own. */
private fun StartErrorState.with(notice: StartErrorNotice): StartErrorState = when {
    question != null -> copy(question = question.telling(notice))
    canTell(notice) -> copy(notice = notice)
    else -> this
}

/** In the question a saved copy is its line "A copy was saved", not a card. */
private fun StartErrorState.withCopy(notice: StartErrorNotice?): StartErrorState = when {
    notice == null -> this
    notice !is StartErrorNotice.CopySaved -> with(notice)
    question == null -> copy(isCopySaved = true, notice = notice)
    else -> copy(isCopySaved = true)
}

private fun StartErrorState.deleted(notice: StartErrorNotice?): StartErrorState =
    copy(work = null, question = if (notice == null) null else question?.telling(notice))

private fun StartFreshQuestion.telling(notice: StartErrorNotice): StartFreshQuestion {
    val told = copy(notice = notice)
    return if (isUnfinished || notice == StartErrorNotice.DeleteUnfinished) told.asUnfinished() else told
}

/** After a delete that did not finish "Nothing was deleted" would be wrong: each later failure says the same again. */
private fun StartFreshQuestion.asUnfinished(): StartFreshQuestion {
    val told = if (notice in deleteFailures) StartErrorNotice.DeleteUnfinished else notice
    return copy(notice = told, isUnfinished = true)
}
