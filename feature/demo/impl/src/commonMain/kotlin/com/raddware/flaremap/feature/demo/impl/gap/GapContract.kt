package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.core.mvi.ScreenPhase

/** The form's text before case 3 runs, and what case 3 changes it to while the save is under way. */
internal const val FIRST_DRAFT = "draft 1"
internal const val SECOND_DRAFT = "draft 2"

/** Case 5 submits [SLOW_VALUE], then [FAST_VALUE]; the last one submitted is the right final value. */
internal const val SLOW_VALUE = 3
internal const val FAST_VALUE = 2

/**
 * The State of the demo's Store, the same for the sketch and the candidate; each field is named after its case.
 *
 * @property processorFailures case 1: failures the candidate's `failureOutput` turned into State.
 * @property stillWorking case 1: intents reduced after the throw.
 * @property count case 2: the counter.
 * @property form case 3: the form's current text.
 * @property saved case 3: the text the save wrote.
 * @property saves case 3: saves finished, so the demo can tell one still under way.
 * @property value case 5: the value last applied.
 * @property valuesApplied case 5: values applied, so the demo can tell writes still under way.
 * @property undoOffered case 6: the candidate's undo offer, held until acknowledged.
 * @property offersMade case 6: undo offers sent, as an effect (sketch) or into State (candidate).
 */
internal data class GapState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val processorFailures: Int = 0,
    val stillWorking: Int = 0,
    val count: Int = 0,
    val form: String = FIRST_DRAFT,
    val saved: String? = null,
    val saves: Int = 0,
    val value: Int = 0,
    val valuesApplied: Int = 0,
    val undoOffered: Boolean = false,
    val offersMade: Int = 0,
)

internal sealed interface GapIntent {
    data object Start : GapIntent

    /** Case 1: the Processor throws. */
    data object ThrowInProcessor : GapIntent

    /** Case 1: an intent sent after the throw, to see whether the Store still works. */
    data object CheckStillWorking : GapIntent

    /** Case 2. */
    data object Count : GapIntent

    /** Case 2: the Reducer throws on the partial this intent produces. */
    data object ThrowInReducer : GapIntent

    /**
     * Case 3. [snapshot] is the form as the screen last saw it; the sketch's Processor can only save that, the
     * candidate's ignores it and reads State (gap 3).
     */
    data class SaveForm(val snapshot: String) : GapIntent

    /** Case 3. */
    data class EditForm(val text: String) : GapIntent

    /** Case 4: a write that takes a while. */
    data object Write : GapIntent

    /** Case 5: subscribes to the value's updates until the Store ends. */
    data object Observe : GapIntent

    /** Case 5: writes [value], which takes longer the larger it is, then applies it. */
    data class SetValue(val value: Int) : GapIntent

    /** Case 6: offers an undo, which the user must see, and sends a harmless tick. */
    data object OfferUndo : GapIntent

    /** Case 6: the user has seen the undo offer. */
    data object AcknowledgeUndo : GapIntent

    /** Case 6: sends only the harmless tick, while the collector runs. */
    data object SendTick : GapIntent
}

internal sealed interface GapPartial {
    data object Started : GapPartial

    /** Case 1: the candidate's `failureOutput`. */
    data object ProcessorFailed : GapPartial

    data object StillWorking : GapPartial

    data object Counted : GapPartial

    /** Case 2: the demo's Reducer throws on this one. */
    data object Unreducible : GapPartial

    data class FormEdited(val text: String) : GapPartial

    data class FormSaved(val text: String) : GapPartial

    data class ValueSet(val value: Int) : GapPartial

    /** Case 6, candidate: the undo offer, held in State. */
    data object UndoOffered : GapPartial

    /** Case 6, sketch: the undo offer went out as an effect; this only counts it. */
    data object OfferSent : GapPartial

    data object UndoAcknowledged : GapPartial
}

internal sealed interface GapEffect {
    /** Case 6, sketch only: an offer the user must see, sent as an effect, which is what MVI-10 forbids. */
    data object UndoOffer : GapEffect

    /** Case 6: harmless and safe to lose. */
    data object Tick : GapEffect
}
