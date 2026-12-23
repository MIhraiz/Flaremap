package com.raddware.flaremap

/**
 * The offer of the crash record kept from the last run (ADR 0008; follow-ups design F2, Q6, S540): [isOffered] while
 * the record found at this start waits for an answer, and [isDesktop] for the body's wording. The record is asked for
 * once per run, so the offer shows at most once per run. It is not a screen's State, so it has no `ScreenPhase`.
 */
internal data class CrashOfferState(val isDesktop: Boolean = false, val isOffered: Boolean = false)

internal sealed interface CrashOfferIntent {
    /** The start intent: asks for the pending record, which waits until the logging choice is known. */
    data object Check : CrashOfferIntent

    /** "View report": Logs and reports opens with its report's preview, which reads the record itself. */
    data object ViewReport : CrashOfferIntent

    /** "Dismiss": the record is deleted. */
    data object Dismiss : CrashOfferIntent

    /** The Close button, Escape or a tap outside: the record stays and is offered at the next start. */
    data object Close : CrashOfferIntent
}

internal sealed interface CrashOfferPartial {
    /** A record was found: the offer waits for an answer. */
    data object Offered : CrashOfferPartial

    /** The offer was answered, whatever the answer. */
    data object Answered : CrashOfferPartial
}

/** Whether the offer is drawn: over Today's own screen, while the shell is shown (not over onboarding or the lock). */
internal fun CrashOfferState.isShownOver(shell: ShellState): Boolean =
    isOffered && shell.destination == ShellDestination.Today && shell.atRoot && shell.isShown
