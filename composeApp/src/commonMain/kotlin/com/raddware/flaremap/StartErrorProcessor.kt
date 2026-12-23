package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.DataReset
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.ResetResult
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.yield
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.seconds

private const val START_KEY = "start"
private const val RETRY_KEY = "retry"
private const val WORK_KEY = "work"
private const val EMAIL_KEY = "email"
private const val COPIED_KEY = "copied"

/** How long "Copied" or "Couldn't copy" shows, as on the crash record (owner, 2026-12-05). */
internal val REPORT_COPY_SHOWN = 2.seconds

private typealias StartErrorOutput = Output<StartErrorPartial, Nothing>

/**
 * Follows [follower], and runs the start error's actions (ADR 0015, decisions 3 to 7). It never navigates: once the
 * data opens, [StartFollower] puts the navigator on its root and the error is left.
 *
 * The copy and the delete ask for the device's own unlock first: on a desktop the prompt is a window beside the app's,
 * so the question can be closed while it is open, and then nothing is deleted (S1114). What was done meanwhile may not
 * be in the State yet when the unlock answers. So two things that are true at once are asked first, whatever order the
 * main thread runs its work in: that the confirmation still stands ([StartFreshConfirmation]), which a new cause ends
 * too (S1189), and that the cause the follower has now offers the work. Then the Reducer decides whether it begins, and
 * the files are touched only once the State says so ([reduced]). That neither runs on data that opened meanwhile is the
 * copy's and the reset's own rule.
 */
// The written `binds = []` must stay: without it Koin also binds the shared Processor (DI-03).
@Single(binds = [])
internal class StartErrorProcessor(
    private val follower: StartFollower,
    private val copy: StartErrorCopy,
    private val reset: DataReset,
    private val confirmation: StartFreshConfirmation,
    private val unlock: StartErrorUnlock,
    private val reports: StartErrorReports,
) : Processor<StartErrorIntent, StartErrorState, StartErrorPartial, Nothing> {
    override fun process(intent: StartErrorIntent, state: () -> StartErrorState): Flow<StartErrorOutput> =
        when (intent) {
            StartErrorIntent.ObserveStart -> observeStart()

            StartErrorIntent.TryAgain -> tryAgain(state)

            StartErrorIntent.SaveCopy -> saveCopy(state)

            is StartErrorIntent.DeleteEverything -> deleteEverything(intent.confirmation, state)

            // TODO(U1): open the page the owner names for each platform; no page exists yet (plan, U1).
            StartErrorIntent.UpdateApp -> only(StartErrorPartial.Noticed(StartErrorNotice.UpdateNotBuilt))

            StartErrorIntent.OpenReport -> flow { reports.ofNow()?.let { tell(StartErrorPartial.ReportOpened(it)) } }

            StartErrorIntent.CloseReport -> only(StartErrorPartial.ReportClosed)

            StartErrorIntent.OpenEmail -> flow { state().report?.let { reports.open(it.email) }?.let { tell(it) } }

            is StartErrorIntent.ReportCopied -> showCopied(intent.isCopied)

            StartErrorIntent.DismissNotice -> only(StartErrorPartial.NoticeDismissed)

            StartErrorIntent.OpenQuestion -> only(StartErrorPartial.QuestionOpened)

            StartErrorIntent.CloseQuestion -> only(StartErrorPartial.QuestionClosed)

            is StartErrorIntent.SetUnderstood -> only(StartErrorPartial.UnderstoodSet(intent.isUnderstood))
        }

    override fun failureOutput(intent: StartErrorIntent, failure: Throwable): StartErrorOutput? = when (intent) {
        StartErrorIntent.TryAgain -> Output.Partial(StartErrorPartial.RetryEnded)

        StartErrorIntent.SaveCopy ->
            Output.Partial(StartErrorPartial.SavingEnded(StartErrorNotice.CopyNotWritten))

        is StartErrorIntent.DeleteEverything -> Output.Partial(StartErrorPartial.DeletingFailed)

        StartErrorIntent.OpenEmail -> Output.Partial(StartErrorPartial.MailNotOpened)

        StartErrorIntent.ObserveStart, StartErrorIntent.UpdateApp, StartErrorIntent.DismissNotice,
        StartErrorIntent.OpenQuestion, StartErrorIntent.CloseQuestion, is StartErrorIntent.SetUnderstood,
        StartErrorIntent.OpenReport, StartErrorIntent.CloseReport, is StartErrorIntent.ReportCopied,
        -> null
    }

    private fun observeStart(): Flow<StartErrorOutput> = flow {
        follower.state.collect { start ->
            when (start) {
                StartState.Reading -> Unit
                is StartState.Failed -> tell(StartErrorPartial.CauseShown(start.cause))
                StartState.Decided -> tell(StartErrorPartial.Left)
            }
        }
    }

    /** Once the data is open the button stays busy until the error is left, a moment later (S1084). */
    private fun tryAgain(state: () -> StartErrorState): Flow<StartErrorOutput> = flow {
        if (StartErrorButton.TryAgain !in state().buttons) return@flow
        tell(StartErrorPartial.RetryStarted)
        if (follower.tryAgainNow() !is DataState.Opened) tell(StartErrorPartial.RetryEnded)
    }

    private fun saveCopy(state: () -> StartErrorState): Flow<StartErrorOutput> = flow {
        if (!state().canSaveCopy) return@flow
        val answer = unlock.forCopy()
        if (!offersCopyNow() || !state().canSaveCopy) return@flow
        if (wasUnlocked(answer, StartErrorPartial.Noticed(StartErrorNotice.UnlockNotConfirmed))) {
            tell(StartErrorPartial.SavingStarted)
            reduced()
            tell(StartErrorPartial.SavingEnded(if (offersCopyNow() && state().isCopyBegun) copy.save() else null))
        }
    }

    /** Every try asks for the unlock, also one after a delete that did not finish (owner, 2026-12-21). */
    private fun deleteEverything(confirmed: Int?, state: () -> StartErrorState): Flow<StartErrorOutput> = flow {
        if (!isWanted(confirmed) || !state().canDelete) return@flow
        val answer = unlock.forDelete()
        if (!isWanted(confirmed) || !state().canDelete) return@flow
        if (wasUnlocked(answer, StartErrorPartial.DeletingNotConfirmed)) {
            tell(StartErrorPartial.DeletingStarted)
            reduced()
            // A start that was not accepted has nothing to end, and this then changes nothing.
            if (isWanted(confirmed) && state().isDeleteBegun) delete() else tell(StartErrorPartial.DeletingEnded(null))
        }
    }

    /** Whether nothing took back what was [confirmed], and the cause of this moment offers it. */
    private fun isWanted(confirmed: Int?): Boolean =
        confirmation.stands(confirmed) && follower.causeNow?.offersStartFresh == true

    private fun offersCopyNow(): Boolean =
        follower.causeNow?.let { StartErrorButton.SaveCopy in startErrorButtons(it, canSave = true) } == true

    /**
     * An attempt to open the data may run now. The delete waits for it, and if it ends with another cause than the one
     * it was confirmed under, which offers it ([isWanted]), nothing is deleted (S1184, S1189).
     */
    private suspend fun FlowCollector<StartErrorOutput>.delete() {
        val confirmedUnder = follower.causeNow
        when (reset.startFresh(mayDelete = { it == confirmedUnder })) {
            // The next attempt makes the new data, or first tries to finish the delete and says if it is pending
            // still. Once the data is open the question stays until the error is left, so the screen under it is not
            // shown for a moment.
            ResetResult.Done, ResetResult.Unfinished -> {
                val after = follower.tryAgainNow()
                if (after !is DataState.Opened) {
                    val notice = StartErrorNotice.DeleteUnfinished.takeIf { after.isResetPending }
                    tell(StartErrorPartial.DeletingEnded(notice))
                }
            }

            ResetResult.NothingDeleted -> tell(StartErrorPartial.DeletingEnded(StartErrorNotice.NothingDeleted))

            ResetResult.DataOpened, ResetResult.NotOffered -> tell(StartErrorPartial.DeletingEnded(null))
        }
    }

    /**
     * Whether the action goes on. A cancelled or failed unlock says nothing (S783), one that cannot be asked says
     * [notAsked].
     */
    private suspend fun FlowCollector<StartErrorOutput>.wasUnlocked(
        answer: UnlockResult,
        notAsked: StartErrorPartial,
    ): Boolean {
        when (answer) {
            UnlockResult.Unlocked, UnlockResult.Cancelled -> Unit
            UnlockResult.NoCredential, UnlockResult.NotAvailable -> tell(notAsked)
        }
        return answer == UnlockResult.Unlocked
    }
}

private val DataState.isResetPending: Boolean
    get() = this is DataState.Refused && cause == StorageCause.ResetPending

private fun showCopied(isCopied: Boolean): Flow<StartErrorOutput> = flow {
    tell(StartErrorPartial.ReportCopyShown(if (isCopied) ReportCopy.Copied else ReportCopy.Failed))
    delay(REPORT_COPY_SHOWN)
    tell(StartErrorPartial.ReportCopyShown(ReportCopy.Ready))
}

private fun only(partial: StartErrorPartial): Flow<StartErrorOutput> = flowOf(Output.Partial(partial))

private suspend fun FlowCollector<StartErrorOutput>.tell(partial: StartErrorPartial) = emit(Output.Partial(partial))

/**
 * Lets the Store reduce what it was told so far.
 *
 * This is about liveness only: the Reducer runs on the main thread too and was woken by [tell], so where that runs its
 * work first in, first out, it has run once this coroutine has its turn again, and work that was accepted does begin.
 * In another order the caller finds a State that does not say so yet, and copies or deletes nothing.
 */
private suspend fun reduced() = yield()

/**
 * How each intent runs (MVI-12). The copy and the delete share a key, so only one of them runs, its unlock included,
 * and a tap meanwhile is ignored.
 *
 * What the user does to the question, and to the card, is one partial each, told within one dispatch, so `Concurrent`
 * keeps the taps in their order without the dispatches that `Ordered` adds. That a "Cancel" stops a delete does not
 * depend on it ([StartFreshConfirmation]).
 */
internal fun startErrorPolicy(intent: StartErrorIntent): IntentPolicy = when (intent) {
    StartErrorIntent.ObserveStart -> IntentPolicy.Once(START_KEY)

    StartErrorIntent.TryAgain -> IntentPolicy.Once(RETRY_KEY)

    StartErrorIntent.SaveCopy, is StartErrorIntent.DeleteEverything -> IntentPolicy.Once(WORK_KEY)

    StartErrorIntent.OpenEmail -> IntentPolicy.Once(EMAIL_KEY)

    // A second press shows its own answer for the whole time.
    is StartErrorIntent.ReportCopied -> IntentPolicy.Latest(COPIED_KEY)

    StartErrorIntent.UpdateApp, StartErrorIntent.DismissNotice, StartErrorIntent.OpenQuestion,
    StartErrorIntent.CloseQuestion, is StartErrorIntent.SetUnderstood, StartErrorIntent.OpenReport,
    StartErrorIntent.CloseReport,
    -> IntentPolicy.Concurrent
}
