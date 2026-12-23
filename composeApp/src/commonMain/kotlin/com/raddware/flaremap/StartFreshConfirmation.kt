package com.raddware.flaremap

import org.koin.core.annotation.Single

/**
 * Whether the user still wants the delete they confirmed, known at once and not when the State shows it (S1114).
 *
 * [StartErrorStore] lets it hear each intent inside `dispatch`, before anything is launched, so a "Cancel" or a
 * cleared box counts from the moment it was given, in whatever order the main thread then runs its work. It is no
 * second State: it draws nothing, and it can only stop a delete that the Reducer would accept. Used on the main thread
 * only, as `dispatch` is.
 */
@Single
internal class StartFreshConfirmation {
    private var isTicked = false

    /** Goes up each time the question is given up, so a confirmation from before it is told from one after it. */
    private var withdrawals = 0

    /**
     * [intent] as the Processor gets it: "Delete everything" with the confirmation it was given under. While the State
     * says that everything [isDeleting], the Reducer keeps the question open with its box ticked. Giving it up then
     * still stops a delete that the Processor has not handed to `startFresh()`, and nothing after that: a delete that
     * was accepted cannot be stopped (ADR 0015). The box stays ticked here too, so that trying again works.
     */
    fun heard(intent: StartErrorIntent, isDeleting: Boolean): StartErrorIntent = when (intent) {
        is StartErrorIntent.DeleteEverything -> StartErrorIntent.DeleteEverything(withdrawals.takeIf { isTicked })

        StartErrorIntent.CloseQuestion -> intent.also { withdraw(isDeleting) }

        is StartErrorIntent.SetUnderstood -> intent.also {
            if (it.isUnderstood) isTicked = true else withdraw(isDeleting)
        }

        StartErrorIntent.ObserveStart, StartErrorIntent.TryAgain, StartErrorIntent.SaveCopy,
        StartErrorIntent.UpdateApp, StartErrorIntent.DismissNotice, StartErrorIntent.OpenQuestion,
        StartErrorIntent.OpenReport, StartErrorIntent.CloseReport, StartErrorIntent.OpenEmail,
        is StartErrorIntent.ReportCopied,
        -> intent
    }

    /** Whether nothing was given up since [confirmation]. `null` was never confirmed. */
    fun stands(confirmation: Int?): Boolean = confirmation == withdrawals

    private fun withdraw(isDeleting: Boolean) {
        isTicked = isTicked && isDeleting
        withdrawals++
    }
}
