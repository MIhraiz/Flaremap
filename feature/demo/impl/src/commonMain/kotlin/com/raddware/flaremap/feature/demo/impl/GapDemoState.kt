package com.raddware.flaremap.feature.demo.impl

import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.demo.impl.gap.GapCase
import com.raddware.flaremap.feature.demo.impl.gap.GapMode
import com.raddware.flaremap.feature.demo.impl.gap.GapSetup

/**
 * The gap demo screen's State (MVI-01): its switches and one card per case, in case order.
 *
 * @property phase `Content` from the first report on, and kept there when a switch rebuilds the lab, so the switches
 *   never leave the screen.
 */
internal data class GapDemoState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val setup: GapSetup = GapSetup(GapMode.Sketch, failFast = false),
    val cards: List<GapCard> = emptyList(),
)

/**
 * One case's card.
 *
 * @property runs how many times its button was pressed since the Store was last opened fresh (the card's counter).
 * @property enabled false once the Store stopped: its buttons then do nothing.
 */
internal data class GapCard(val case: GapCase, val status: CaseStatus, val runs: Int, val enabled: Boolean)

/** A card's status line, as data; the screen maps each to its string (UI-03). */
internal sealed interface CaseStatus {
    /** Lines any case can show. */
    sealed interface General : CaseStatus

    /** Cases 1 and 2. */
    sealed interface Failure : CaseStatus

    /** Cases 3 and 4. */
    sealed interface Writing : CaseStatus

    /** Cases 5 and 6. */
    sealed interface Outcome : CaseStatus

    data object NotRun : General

    /** The case's work is under way. */
    data object Running : General

    /** Another case stopped the Store. */
    data object NoResponse : General

    // Case 1.
    data class StoreStopped(val exceptionType: String) : Failure

    data object FailureReportedStillWorking : Failure

    // Case 2.
    data object StoppedUpdating : Failure

    data object StoppedOnPurpose : Failure

    data class KeptOldState(val count: Int) : Failure

    // Case 3.
    data class SavedStale(val text: String) : Writing

    data class SavedCurrent(val text: String) : Writing

    // Case 4.
    data object WritingPressLeave : Writing

    data object WritingAfterLeaving : Writing

    data object LeftBeforeFinish : Writing

    data object FinishedAfterLeaving : Writing

    data object FinishedBeforeLeaving : Writing

    // Case 5.
    data class Subscriptions(val subscriptions: Int, val value: Int, val isRight: Boolean) : Outcome

    // Case 6.
    data class UndoNeverArrived(val ticks: Int) : Outcome

    data class UndoArrived(val ticks: Int) : Outcome

    data class UndoHeld(val ticks: Int) : Outcome

    data class UndoAcknowledged(val ticks: Int) : Outcome

    data class TicksOnly(val ticks: Int) : Outcome
}

internal sealed interface GapDemoIntent {
    /** The "Candidate" switch: on runs the candidate Store, off the sketch. Rebuilds the lab. */
    data class SetCandidate(val isOn: Boolean) : GapDemoIntent

    /** The "Fail fast" switch. Rebuilds the lab. */
    data class SetFailFast(val isOn: Boolean) : GapDemoIntent

    data class Run(val case: GapCase) : GapDemoIntent

    /** Case 4's "Leave". */
    data object Leave : GapDemoIntent

    /** Case 6: a harmless tick while the collector runs. */
    data object SendTick : GapDemoIntent

    /** Case 6: the user has seen the undo offer. */
    data object AcknowledgeUndo : GapDemoIntent

    /** "Try again" on the screen-state layout's error slot: rebuilds the lab with the same switches. */
    data object Restart : GapDemoIntent
}
