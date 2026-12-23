package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.data.checkin.EntrySource
import com.raddware.flaremap.core.data.checkin.MetricReading
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.navigation.EditorDraft

/**
 * The check-in (SPEC B1; check-in design 06, `checkin-content`, `-several`, `-first`, `-saving`, `-failed`, `-empty`,
 * `-loading`): one entry for each selected illness of one [person], saved together as one sheet. `Empty` is a person
 * with no illnesses.
 *
 * [form] is what the user has entered and [loaded] what it was filled with, so [isChanged] tells whether Close would
 * drop something. [illnesses] are the person's own active ones, followed while the check-in is open. [step] is how far
 * it has come. [pendingMetrics] are the notes whose field holds typing that [form] does not have yet (UI-12), one by
 * one, so a note that is no longer shown holds nothing up. [invalidMetrics] are the durations whose fields hold
 * something that is no duration. [noteRevisions] counts, for each note, how often its text was replaced by something
 * else than typing, so its field is filled again and typing from before that is dropped.
 *
 * What the screen shows beside these is worked out from them and never stored (MVI-01).
 */
internal data class CheckInState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val person: CheckInPerson? = null,
    val illnesses: List<CheckInIllness> = emptyList(),
    val form: CheckInForm = CheckInForm(),
    val loaded: CheckInForm = CheckInForm(),
    val step: CheckInStep = CheckInStep.Editing,
    val question: CheckInQuestion? = null,
    val error: CheckInError? = null,
    val pendingMetrics: Set<String> = emptySet(),
    val invalidMetrics: Set<String> = emptySet(),
    val noteRevisions: Map<String, Int> = emptyMap(),
) {
    /** The illnesses this check-in is about, in the person's order. One archived meanwhile is no longer among them. */
    val selected: List<CheckInIllness> get() = illnesses.filter { it.id in form.illnessIds }

    val isChanged: Boolean get() = form != loaded

    /** Whether the form takes changes: shown, with no save running and not done. */
    val isEditable: Boolean get() = phase is ScreenPhase.Content && step == CheckInStep.Editing

    /** Whether a field on screen holds typing that [form] does not have: not yet, or because it is not valid. */
    val hasPendingInput: Boolean
        get() = selected.any { illness ->
            illness.metrics.any { it.id in pendingMetrics || it.id in invalidMetrics }
        }

    /**
     * Whether Save is enabled: with no illness selected it is not (owner, 2026-11-30, 06-b8), nor while typing has not
     * reached [form] or is not valid (UI-12). Metrics may all be empty.
     */
    val canSave: Boolean get() = isEditable && selected.isNotEmpty() && !hasPendingInput

    /** What Save stores: the metrics shown for each selected illness that have a value. */
    val entries: List<EntryDetails>
        get() = selected.map { illness ->
            val readings = illness.metrics.mapNotNull { metric ->
                form.values[metric.id]?.takeUnless { it.isBlank }?.let { MetricReading(metric.id, it) }
            }
            EntryDetails(illness.id, EntrySource.Sheet, readings)
        }

    /** Whether "Clear" has something to clear: a value, or typing that is not one yet. */
    fun canClear(metricId: String): Boolean =
        metricId in form.values || metricId in pendingMetrics || metricId in invalidMetrics

    /** Which filling of the note's field its typing belongs to. */
    fun noteRevision(metricId: String): Int = noteRevisions[metricId] ?: 0

    /** Whether the metric shows "From the last entry": it has a value, and it is the last entry's. */
    fun isFromLastEntry(illness: CheckInIllness, metricId: String): Boolean =
        form.values[metricId].let { it != null && it == illness.last[metricId] }

    /**
     * Whether "Same as last time" shows for the illness: only once a value differs from its last entry (owner,
     * 2026-11-30, 06-b1), and never when that entry has nothing to give back.
     */
    fun canRepeatLast(illness: CheckInIllness): Boolean = illness.metrics.any { it.id in illness.last } &&
        illness.metrics.any { form.values[it.id] != illness.last[it.id] }
}

/** Whose check-in this is. The title is "How are you?" for [isMe] and "How is Sam?" for anyone else. */
internal data class CheckInPerson(val id: String, val name: String, val isMe: Boolean)

/**
 * An illness the check-in offers, with the metrics it asks for: the required ones, in their order. [last] is the
 * person's last entry for it, by metric, and empty when there is none; a metric with no value then is not in it.
 */
internal data class CheckInIllness(
    val id: String,
    val name: String,
    val accent: Accent,
    val shape: IdentityShape,
    val metrics: List<CheckInMetric>,
    val last: Map<String, ReadingValue> = emptyMap(),
)

/** One metric to fill in; [unit] is a count's. */
internal data class CheckInMetric(val id: String, val name: String, val type: MetricType, val unit: String?)

/**
 * What the user enters: the selected illnesses and each metric's value by its id. A metric with no value is not in
 * [values], which is never the same as 0 (S49). The values of an illness that is deselected stay, so selecting it again
 * finds them.
 */
internal data class CheckInForm(
    val illnessIds: Set<String> = emptySet(),
    val values: Map<String, ReadingValue> = emptyMap(),
)

/**
 * How far the check-in is: being filled in, its save running, or done and asked to leave. Once it has left it has
 * nothing to lose and takes nothing more, also while another screen covers it and it waits to leave (ADR 0004,
 * addendum of 2026-12-22).
 */
internal enum class CheckInStep { Editing, Saving, Left }

/** A dialog over the form. It is State, not an Effect (MVI-10). */
internal enum class CheckInQuestion {
    /** "Discard changes?", before leaving with something entered (MVI-11, UI-11). */
    Discard,
}

/** A failure while the form is shown: a banner at its top, with every value kept (MVI-02; design review 06-a5). */
internal sealed interface CheckInError {
    /** Nothing was saved; Save tries again. */
    data object SaveFailed : CheckInError

    /**
     * The illness named [illness] has an entry that day already, and it has one a day (owner, 2026-12-10), so nothing
     * was saved. Until that entry opens for editing (row 5 of the plan) the user can only deselect the illness.
     */
    data class EntryTaken(val illness: String) : CheckInError

    /** The illnesses stopped loading while the form is shown; the form stays. */
    data object RefreshFailed : CheckInError
}

/** The check-in's own failure when there is nothing to show (UI-16). */
internal sealed interface CheckInFailure : ScreenError.Specific {
    /** The person, their illnesses or the last entries did not load. */
    data object DidNotLoad : CheckInFailure

    /**
     * The person was deleted while the check-in was open: there is nobody to save it for, and their illnesses are gone
     * too, so nothing is left to show (MVI-02's exception, ADR 0010).
     */
    data object PersonGone : CheckInFailure
}

/**
 * What a back does now, typing not yet in State ([pendingInput], UI-12) counting as a change: [CheckInBack.Wait] while
 * the save runs, so it is never abandoned unseen (MVI-11); [CheckInBack.Ask] when something would be lost; otherwise
 * [CheckInBack.Leave]. The Processor decides by it and the screen's back interceptor is to be enabled by it, so the two
 * cannot drift (ADR 0004, amendment of 2026-12-14).
 */
internal fun CheckInState.backAction(pendingInput: Boolean): CheckInBack = when (step) {
    CheckInStep.Left -> CheckInBack.Leave

    CheckInStep.Saving -> CheckInBack.Wait

    CheckInStep.Editing ->
        if (phase is ScreenPhase.Content && (isChanged || pendingInput)) CheckInBack.Ask else CheckInBack.Leave
}

/** The three answers of [backAction]. */
internal enum class CheckInBack { Leave, Ask, Wait }

/**
 * What the app is told before the user's navigation takes the check-in away (ADR 0004, addendum of 2026-12-23): the
 * same decision as a back's, from State alone, because the screen may not be shown then.
 */
internal val CheckInState.draft: EditorDraft
    get() = when (backAction(hasPendingInput)) {
        CheckInBack.Leave -> EditorDraft.Unchanged
        CheckInBack.Ask -> EditorDraft.Changed
        CheckInBack.Wait -> EditorDraft.Saving
    }

internal sealed interface CheckInIntent {
    /** The start intent, and "Try again": reads the person's illnesses and follows them. */
    data object Load : CheckInIntent

    /** A tap on an illness's chip: selects it, or deselects it. */
    data class ToggleIllness(val illnessId: String) : CheckInIntent

    /** A metric's new value, or `null` for its "Clear" button (owner, 2026-12-22). */
    data class ChangeValue(val metricId: String, val value: ReadingValue?) : CheckInIntent

    /** A note's text as typed, from the field filled at [revision] ([CheckInState.noteRevision]). */
    data class ChangeNote(val metricId: String, val text: String, val revision: Int) : CheckInIntent

    /** A duration's own fields now hold something that is no duration, or no longer do. */
    data class InputInvalid(val metricId: String, val isInvalid: Boolean) : CheckInIntent

    /** A note's field now holds typing that State does not have yet, or no longer does (UI-12). */
    data class InputPending(val metricId: String, val isPending: Boolean) : CheckInIntent

    /** "Same as last time" of one illness: its metrics are as in its last entry again (06-b1). */
    data class RepeatLast(val illnessId: String) : CheckInIntent

    /** "Save": stores the sheet, then leaves (06-b10). */
    data object Save : CheckInIntent

    /** "Add illness", when the person has none. */
    data object AddIllness : CheckInIntent

    /**
     * The Close button, the system Back, Escape, a tap on the scrim and dragging the sheet down: leaves, asking first
     * when something would be lost (MVI-11). [pendingInput] is set when a field holds typing State has not received.
     */
    data class Back(val pendingInput: Boolean = false) : CheckInIntent

    /** The question's "Discard": leaves without saving. */
    data object ConfirmDiscard : CheckInIntent

    /** Closes the question ("Keep editing", Close, Back or a tap outside). */
    data object DismissQuestion : CheckInIntent

    /** The banner's Dismiss. */
    data object DismissError : CheckInIntent
}

internal sealed interface CheckInPartial {
    data object Loading : CheckInPartial

    /** Whose check-in it is, before their illnesses are read, so "Try again" is for the same person (S1123). */
    data class PersonFound(val person: CheckInPerson) : CheckInPartial

    /** With no illness to enter anything for, it goes over to [person], with nothing of the first one's (S1134). */
    data class PersonChanged(val person: CheckInPerson) : CheckInPartial

    /**
     * The illnesses of [person], first or after a change; nobody has none. The first one fills the form, and a later
     * one only fills the metrics that were not offered before, so nothing entered is overwritten (UI-12).
     */
    data class Loaded(val person: CheckInPerson?, val illnesses: List<CheckInIllness>) : CheckInPartial

    /** Nothing could be loaded; with the form shown it is the refresh error instead (MVI-02). */
    data class Failed(val error: ScreenError) : CheckInPartial

    /** The person is gone, found while following their illnesses or saving (MVI-02's exception). */
    data object PersonGone : CheckInPartial

    data class IllnessToggled(val illnessId: String) : CheckInPartial

    data class ValueChanged(val metricId: String, val value: ReadingValue?) : CheckInPartial

    /** Typing from a field that was filled again since, at a later revision, is dropped. */
    data class NoteChanged(val metricId: String, val text: String, val revision: Int) : CheckInPartial

    data class InputPending(val metricId: String, val isPending: Boolean) : CheckInPartial

    data class InputInvalid(val metricId: String, val isInvalid: Boolean) : CheckInPartial

    data class LastRepeated(val illnessId: String) : CheckInPartial

    /** The save started; it clears the error and the question. */
    data object Saving : CheckInPartial

    /** The save failed or was refused; the form stays as it was. */
    data class Rejected(val error: CheckInError) : CheckInPartial

    data class Asked(val question: CheckInQuestion) : CheckInPartial

    data object QuestionDismissed : CheckInPartial

    data object ErrorDismissed : CheckInPartial

    /** Saved or discarded, and asked to leave. */
    data object Left : CheckInPartial
}
