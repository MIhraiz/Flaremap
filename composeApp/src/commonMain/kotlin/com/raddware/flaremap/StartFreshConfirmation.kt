package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.StorageCause
import org.koin.core.annotation.Single

/**
 * Whether the user still wants the delete they confirmed, known at once and not when the State shows it (S1114).
 *
 * [StartErrorStore] lets it hear each intent inside `dispatch`, before anything is launched, so a "Cancel" or a
 * cleared box counts from the moment it was given, in whatever order the main thread then runs its work. It is no
 * second State: it draws nothing, and it can only stop a delete that the Reducer would accept. Used on the main thread
 * only, as `dispatch` is.
 *
 * A change of the cause counts as giving the question up (S1189): what was confirmed was about the cause shown then.
 * [follower] counts the changes where it makes them, so this depends on no order either.
 */
@Single
internal class StartFreshConfirmation(private val follower: StartFollower) {
    private var isTicked = false

    private var withdrawals = 0

    /**
     * Goes up each time the question is given up or the cause changes, so a confirmation from before that is told from
     * one after it. Both parts only go up, so their sum is never the same again.
     */
    private val number: Int get() = withdrawals + follower.causeChanges

    /**
     * [intent] as the Processor gets it, given while [shown] was on the screen: "Delete everything" with the
     * confirmation it was given under, or with none while the screen still shows another cause than the present one.
     *
     * It is given under a ticked box, or, while an earlier delete is pending, under the open question alone, which has
     * no box then (S1193).
     *
     * While the State says that everything is being deleted, the Reducer keeps the question open as it is, so a ticked
     * box stays ticked. Giving it up then still stops a delete that the Processor has not handed to `startFresh()`, and
     * nothing after that: a delete that was accepted cannot be stopped (ADR 0015). The box stays ticked here too, so
     * that trying again works.
     */
    fun heard(intent: StartErrorIntent, shown: StartErrorState): StartErrorIntent = when (intent) {
        is StartErrorIntent.DeleteEverything -> {
            val isAboutThisCause = shown.cause == follower.causeNow
            // A delete that is pending was confirmed before it began, and its question has no box (S1193).
            val isConfirmed = isTicked || shown.cause == StorageCause.ResetPending
            StartErrorIntent.DeleteEverything(number.takeIf { isConfirmed && isAboutThisCause })
        }

        StartErrorIntent.CloseQuestion -> intent.also { withdraw(shown) }

        is StartErrorIntent.SetUnderstood -> intent.also {
            if (it.isUnderstood) isTicked = true else withdraw(shown)
        }

        StartErrorIntent.ObserveStart, StartErrorIntent.TryAgain, StartErrorIntent.SaveCopy,
        StartErrorIntent.UpdateApp, StartErrorIntent.DismissNotice, StartErrorIntent.OpenQuestion,
        StartErrorIntent.OpenReport, StartErrorIntent.CloseReport, StartErrorIntent.OpenEmail,
        is StartErrorIntent.ReportCopied,
        -> intent
    }

    /** Whether nothing was given up and the cause is the same since [confirmation]. `null` was never confirmed. */
    fun stands(confirmation: Int?): Boolean = confirmation == number

    private fun withdraw(shown: StartErrorState) {
        isTicked = isTicked && shown.work == StartErrorWork.Deleting
        withdrawals++
    }
}
