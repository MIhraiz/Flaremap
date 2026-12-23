package com.raddware.flaremap.feature.treatments.impl.asneeded

import com.raddware.flaremap.core.data.treatments.TreatmentRules
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The as-needed log (SPEC B5, "As-needed use logs time and reason"; follow-up design F9): the treatment's [name], the
 * time, which is when "Log use" is pressed, and the optional [reason] as typed (UI-12). [error] is what stopped the
 * last save; [confirmDiscard] asks before a typed reason is dropped. [hasLeft] is set once the log has asked to leave:
 * covered, it may stay a while, and takes nothing more (ADR 0004, addendum of 2026-12-22).
 */
internal data class AsNeededState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val name: String = "",
    val reason: String = "",
    val saving: Boolean = false,
    val error: AsNeededError? = null,
    val confirmDiscard: Boolean = false,
    val hasLeft: Boolean = false,
) {
    val isReasonValid: Boolean get() = (TreatmentRules.cleanReason(reason)?.length ?: 0) <= TreatmentRules.MAX_REASON
}

/** Why the last "Log use" saved nothing; what was typed stays (MVI-02, UI-16). */
internal enum class AsNeededError {
    /** The reason is over [TreatmentRules.MAX_REASON] characters. */
    ReasonTooLong,

    /** The store failed ("The use did not save"). */
    SaveFailed,

    /** The treatment was stopped, has not started or became a scheduled one. */
    NotInUse,
}

internal sealed interface AsNeededFailure : ScreenError.Specific {
    /** The treatment did not load ("Try again"). */
    data object DidNotLoad : AsNeededFailure

    /** The treatment is gone ("Back"). */
    data object Removed : AsNeededFailure
}

/** What leaving the log does now (UI-12, MVI-11). */
internal enum class AsNeededBack { Wait, Ask, Leave }

/** [pendingInput] is text typed in the field that has not reached State yet. */
internal fun AsNeededState.backAction(pendingInput: Boolean): AsNeededBack {
    if (saving || hasLeft) return AsNeededBack.Wait
    val typed = phase is ScreenPhase.Content && (reason.isNotBlank() || pendingInput)
    return if (typed) AsNeededBack.Ask else AsNeededBack.Leave
}

internal sealed interface AsNeededIntent {
    /** The start intent and "Try again": follows the treatment. */
    data object Load : AsNeededIntent

    data class ReasonChanged(val reason: String) : AsNeededIntent

    /** "Log use". */
    data object Save : AsNeededIntent

    /** Back, Close or a tap outside. */
    data class Back(val pendingInput: Boolean = false) : AsNeededIntent

    data object ConfirmDiscard : AsNeededIntent

    data object DismissConfirm : AsNeededIntent
}

internal sealed interface AsNeededPartial {
    data object Loading : AsNeededPartial

    data class Loaded(val name: String) : AsNeededPartial

    data class Failed(val error: ScreenError) : AsNeededPartial

    /** The treatment is gone, so the form is replaced (MVI-02's exception). */
    data object Removed : AsNeededPartial

    data class ReasonChanged(val reason: String) : AsNeededPartial

    data object Saving : AsNeededPartial

    data class Rejected(val error: AsNeededError) : AsNeededPartial

    data object DiscardAsked : AsNeededPartial

    data object DiscardDismissed : AsNeededPartial

    /** The log has asked to leave. */
    data object Left : AsNeededPartial
}
