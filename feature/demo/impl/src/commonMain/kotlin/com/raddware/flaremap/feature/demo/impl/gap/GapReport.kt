package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.core.mvi.ScreenPhase

/** Which Store the demo runs. */
internal enum class GapMode { Sketch, Candidate }

/** The demo's two switches: which Store, and whether the candidate fails fast (ignored by the sketch). */
internal data class GapSetup(val mode: GapMode, val failFast: Boolean)

/** The demo's six cases, one button each (plan, section 13). */
internal enum class GapCase { ProcessorThrows, ReducerThrows, SaveForm, SaveThenLeave, SameTwice, UndoOffer }

/**
 * The Store's scope died: the sketch after case 1 or 2, the candidate after case 2 with fail fast on.
 *
 * @property exceptionType the simple name of what was thrown.
 * @property during the case last run when it happened.
 * @property onPurpose fail fast stopped the candidate, as a debug build would (ADR 0003).
 */
internal data class StoreStop(val exceptionType: String?, val during: GapCase?, val onPurpose: Boolean)

/** Case 6: what became of the undo offer. */
internal enum class UndoStatus {
    NotOffered,

    /** Sketch: the offer went out as an effect and the screen's collector never received it. */
    NeverArrived,

    /** Sketch: the screen's collector received the offer. */
    ArrivedAsEffect,

    /** Candidate: the offer is in State until the user acknowledges it. */
    HeldUntilAcknowledged,

    /** Candidate: the user acknowledged the offer, which cleared it. */
    Acknowledged,
}

/**
 * Everything the demo screen shows, as data; the screen maps it to its strings (UI-03). Per case:
 *
 * 1. [stop] during [GapCase.ProcessorThrows] (sketch), or [processorFailuresReported], [processorFailuresInState] and
 *    [stillWorking] (candidate).
 * 2. [stop] during [GapCase.ReducerThrows], with [StoreStop.onPurpose] for fail fast, or [reducerFailuresReported];
 *    [count] either way.
 * 3. [saved] against [form]: stale when they differ; [savePending] while a save is under way.
 * 4. [write], and [leftDuringWrite] once "Leave" was pressed.
 * 5. [subscriptions], and [value] against [rightValue], the value submitted last; [valuesPending] while writes are
 *    under way.
 * 6. [undo] and [ticks].
 *
 * [runs] counts the presses of each case's button since the Store was last opened fresh.
 */
internal data class GapReport(
    val mode: GapMode,
    val failFast: Boolean,
    val phase: ScreenPhase,
    val stop: StoreStop?,
    val processorFailuresReported: Int,
    val processorFailuresInState: Int,
    val stillWorking: Int,
    val reducerFailuresReported: Int,
    val count: Int,
    val form: String,
    val saved: String?,
    val savePending: Boolean,
    val write: WriteStatus,
    val leftDuringWrite: Boolean?,
    val subscriptions: Int,
    val value: Int,
    val rightValue: Int?,
    val valuesPending: Boolean,
    val undo: UndoStatus,
    val ticks: Int,
    val runs: Map<GapCase, Int>,
)

/** What the demo itself observed, outside the Store's State. */
internal data class GapRecords(
    val stop: StoreStop? = null,
    val processorFailures: Int = 0,
    val reducerFailures: Int = 0,
    val undoEffects: Int = 0,
    val ticks: Int = 0,
    val leftDuringWrite: Boolean? = null,
    val rightValue: Int? = null,
    val runs: Map<GapCase, Int> = emptyMap(),
    val savesRequested: Int = 0,
    val valuesRequested: Int = 0,
)

internal fun gapReport(
    setup: GapSetup,
    state: GapState,
    records: GapRecords,
    write: WriteStatus,
    subscriptions: Int,
): GapReport = GapReport(
    mode = setup.mode,
    failFast = setup.failFast,
    phase = state.phase,
    stop = records.stop,
    processorFailuresReported = records.processorFailures,
    processorFailuresInState = state.processorFailures,
    stillWorking = state.stillWorking,
    reducerFailuresReported = records.reducerFailures,
    count = state.count,
    form = state.form,
    saved = state.saved,
    savePending = records.savesRequested > state.saves,
    write = write,
    leftDuringWrite = records.leftDuringWrite,
    subscriptions = subscriptions,
    value = state.value,
    rightValue = records.rightValue,
    valuesPending = records.valuesRequested > state.valuesApplied,
    undo = undoStatus(setup.mode, state, records),
    ticks = records.ticks,
    runs = records.runs,
)

private fun undoStatus(mode: GapMode, state: GapState, records: GapRecords): UndoStatus = when {
    state.offersMade == 0 -> UndoStatus.NotOffered
    mode == GapMode.Sketch -> if (records.undoEffects > 0) UndoStatus.ArrivedAsEffect else UndoStatus.NeverArrived
    state.undoOffered -> UndoStatus.HeldUntilAcknowledged
    else -> UndoStatus.Acknowledged
}
