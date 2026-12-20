package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.data.illnesses.IllnessRules
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.navigation.EditorDraft

/**
 * The illness editor (SPEC A2; illness profiles design 04, `editor-template`, `-blank`, `-editing`, `-saving`,
 * `-failed`, `-archived`, `-confirm`, `-shape`): the form for a new illness ([illnessId] null), from a template or
 * blank, or a saved one, with its metrics in order. Everything stays an unsaved draft until Save, metrics included
 * (owner, 2026-12-18, S802), and a failure keeps it (MVI-02, UI-12): a failure is [error], not a phase.
 *
 * [form] is what the fields hold; [loaded] is what they were filled with, so [isChanged] tells whether Close would drop
 * something. [archived] is whether the stored illness is archived: the form is then read-only, with Restore (04-b4).
 * [revision] counts the times the form was put back to [loaded] (discarded before archiving), so the name field, which
 * keeps its own text (UI-12), is filled again. [hasPendingInput] is whether that field holds typing that [form] does
 * not have yet (S999). [hasLeft] is set once the editor is done, saved or discarded, and asked to leave: it has nothing
 * to lose and offers nothing more, also while the check-in pane covers it and it waits to leave (ADR 0004, amendment
 * of 2026-12-20).
 */
internal data class IllnessEditorState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val illnessId: String? = null,
    val form: IllnessForm = IllnessForm(),
    val loaded: IllnessForm = IllnessForm(),
    val archived: Boolean = false,
    val work: IllnessEditorWork? = null,
    val confirm: IllnessEditorConfirm? = null,
    val error: IllnessEditorError? = null,
    val revision: Int = 0,
    val hasPendingInput: Boolean = false,
    val hasLeft: Boolean = false,
) {
    /** Whether the fields differ from what they were filled with. */
    val isChanged: Boolean get() = form != loaded

    /** Whether the name is something to save: not blank (IllnessRules.validName). */
    val isNameValid: Boolean get() = IllnessRules.validName(form.name) != null

    /** Whether a save, an archive or a restore is running. */
    val isBusy: Boolean get() = work != null

    /** Whether the form takes changes: shown, not archived, with no write running and not done. */
    val isEditable: Boolean get() = phase is ScreenPhase.Content && !archived && !isBusy && !hasLeft

    /** Whether the flare threshold is offered: only for a saved illness (owner, 2026-12-18, S801). */
    val hasThreshold: Boolean get() = illnessId != null
}

/**
 * What an illness's form holds. A new illness starts with the first accent and the first shape (S808), as a new
 * person does.
 */
internal data class IllnessForm(
    val name: String = "",
    val accent: Accent = Accent.entries.first(),
    val shape: IdentityShape = IdentityShape.entries.first(),
    val metrics: List<DraftMetric> = emptyList(),
)

/**
 * One metric of the draft, in its place. [key] names it within this editor: a stored metric's id, or the key the
 * metric editor's request was given for a new one. [metricId] is the stored metric it edits, `null` for a new one.
 */
internal data class DraftMetric(val key: String, val metricId: String?, val details: MetricDetails)

/** Which way a metric moves: one place up or down the list (04-a5). */
internal enum class MetricMove { Up, Down }

/**
 * What a back does now, typing still in the name field ([pendingInput], UI-12) counting as a change:
 * [IllnessEditorBack.Wait] while a write runs, so a write is never abandoned unseen (MVI-11); [IllnessEditorBack.Ask]
 * when something would be lost; otherwise [IllnessEditorBack.Leave]. The Processor decides by it, and the screen's
 * back interceptor is enabled by it, so the two cannot drift (ADR 0004, amendment of 2026-12-14).
 */
internal fun IllnessEditorState.backAction(pendingInput: Boolean): IllnessEditorBack {
    val wouldLoseInput = phase is ScreenPhase.Content && !archived && (isChanged || pendingInput)
    return if (hasLeft) {
        IllnessEditorBack.Leave
    } else if (isBusy) {
        IllnessEditorBack.Wait
    } else if (wouldLoseInput) {
        IllnessEditorBack.Ask
    } else {
        IllnessEditorBack.Leave
    }
}

/**
 * What the app is told before the user's navigation takes the editor away (ADR 0004, amendment of 2026-12-20): the same
 * decision as a back's, from State alone, because the screen may not be shown then.
 */
internal val IllnessEditorState.draft: EditorDraft
    get() = when (backAction(hasPendingInput)) {
        IllnessEditorBack.Leave -> EditorDraft.Unchanged
        IllnessEditorBack.Ask -> EditorDraft.Changed
        IllnessEditorBack.Wait -> EditorDraft.Saving
    }

/** The three answers of [backAction]. */
internal enum class IllnessEditorBack { Leave, Ask, Wait }

/** The write in flight: it disables the form and its buttons and makes Close wait (MVI-02, UI-12). */
internal enum class IllnessEditorWork { Saving, Archiving, Restoring }

/** A question the user must answer before anything is lost (UI-11, MVI-11). It is State, not an Effect (MVI-10). */
internal sealed interface IllnessEditorConfirm {
    /** "Archive Eczema?", named as stored, so the question does not change while it is open. */
    data class Archive(val name: String) : IllnessEditorConfirm

    /**
     * "Discard changes?": before leaving, or before the archive question when the form has changes (S808), in which
     * case [thenArchive] is set and Discard asks it next.
     */
    data class Discard(val thenArchive: Boolean = false) : IllnessEditorConfirm
}

/**
 * A failure while the form is shown, drawn at the top of the form with its own message (UI-16); it keeps the user's
 * input (MVI-02). It ends with the next write.
 */
internal sealed interface IllnessEditorError {
    /** The illness did not save; the form is as the user left it, so Save tries again. */
    data object SaveFailed : IllnessEditorError

    /** Save was asked with no name; Save is disabled then, so this only guards the write. */
    data object NameMissing : IllnessEditorError

    /** Two of the metrics have the name [name], so nothing was saved (owner, 2026-12-19, S856). */
    data class MetricNameTaken(val name: String) : IllnessEditorError

    /** The illness was not archived. */
    data object ArchiveFailed : IllnessEditorError

    /** The illness was not restored. */
    data object RestoreFailed : IllnessEditorError

    /** The illness stopped loading while the form is shown; the form stays (MVI-02). */
    data object RefreshFailed : IllnessEditorError
}

/**
 * The editor's own failures when there is nothing to show (UI-16), each worded by its error slot. A failure the code
 * has no kind for stays `ScreenError.Unexpected`.
 */
internal sealed interface IllnessEditorFailure : ScreenError.Specific {
    /** The illness, or the template, did not load ("Couldn't load illness", "Try again"). */
    data object DidNotLoad : IllnessEditorFailure

    /** The illness is gone: its person was deleted while the editor was open (MVI-02's exception, ADR 0010). */
    data object Removed : IllnessEditorFailure

    /** The template the editor was opened with is no longer offered; Close returns to the templates. */
    data object TemplateGone : IllnessEditorFailure
}

internal sealed interface IllnessEditorIntent {
    /** A start intent, and "Try again": fills the form from the stored illness, the template, or blank. */
    data object Load : IllnessEditorIntent

    /** A start intent: applies each metric the metric editor hands back to the draft (S802). */
    data object WatchMetrics : IllnessEditorIntent

    /**
     * The name field's text, as typed in the form's [revision] (`IllnessEditorState.revision`): typing from a form
     * since put back is not applied, so nothing typed before reaches it.
     */
    data class NameChanged(val name: String, val revision: Int = 0) : IllnessEditorIntent

    /** The name field now holds typing that State does not have yet, or no longer does (S999). */
    data class InputPending(val isPending: Boolean) : IllnessEditorIntent

    data class AccentChosen(val accent: Accent) : IllnessEditorIntent

    data class ShapeChosen(val shape: IdentityShape) : IllnessEditorIntent

    /**
     * Moves the metric [key] one place [move], by dragging its handle, its arrow keys or its spoken action (04-a5).
     * It names the metric, never a place, so two moves sent before the screen redraws move it twice.
     */
    data class MoveMetric(val key: String, val move: MetricMove) : IllnessEditorIntent

    /** The metric [key]'s "Required" switch. */
    data class RequiredChanged(val key: String, val required: Boolean) : IllnessEditorIntent

    /** "Add metric": opens the metric editor for a new metric of the draft. */
    data object AddMetric : IllnessEditorIntent

    /** A tap on the metric [key]: opens the metric editor on it. */
    data class OpenMetric(val key: String) : IllnessEditorIntent

    /** The "Flare threshold" row: opens the saved illness's threshold (S801). */
    data object OpenThreshold : IllnessEditorIntent

    /** "Save": creates or updates the illness and its metrics in one step, then leaves. */
    data object Save : IllnessEditorIntent

    /**
     * "Archive illness": asks first, after the discard question when the form has changes or a field holds typing not
     * yet in State ([pendingInput], UI-12), as Back does (S808).
     */
    data class AskArchive(val pendingInput: Boolean) : IllnessEditorIntent

    /** The dialog's "Archive": archives the illness; the editor stays, read-only with Restore (S808). */
    data object ConfirmArchive : IllnessEditorIntent

    /** "Restore": makes the archived illness active again; the form becomes editable in place (S808). */
    data object Restore : IllnessEditorIntent

    /**
     * The Close button, the system Back and Escape (the host sends both here through `AppBackInterceptor`): leaves,
     * asking first when something would be lost, and not at all while a write runs (MVI-11). [pendingInput] is set when
     * the name field still holds typing State has not received (UI-12).
     */
    data class Back(val pendingInput: Boolean = false) : IllnessEditorIntent

    /** The discard dialog's "Discard": leaves without saving, or asks the archive question next. */
    data object ConfirmDiscard : IllnessEditorIntent

    /** The failure banner's Dismiss: clears the error. */
    data object DismissError : IllnessEditorIntent

    /** Closes the open question ("Cancel", "Keep editing", Close, Back or a tap outside). */
    data object DismissConfirm : IllnessEditorIntent
}

internal sealed interface IllnessEditorPartial {
    data object Loading : IllnessEditorPartial

    /**
     * What the form is filled with, and whether the stored illness is archived. The first one fills the form; later
     * ones only update [archived], so the draft is never overwritten (UI-12).
     */
    data class Loaded(val form: IllnessForm, val archived: Boolean = false) : IllnessEditorPartial

    /** Nothing could be loaded; with the form shown it is the refresh error instead (MVI-02). */
    data class Failed(val error: ScreenError) : IllnessEditorPartial

    /** The illness is gone (MVI-02's exception). */
    data object Removed : IllnessEditorPartial

    data class NameChanged(val name: String, val revision: Int = 0) : IllnessEditorPartial

    data class InputPending(val isPending: Boolean) : IllnessEditorPartial

    data class AccentChosen(val accent: Accent) : IllnessEditorPartial

    data class ShapeChosen(val shape: IdentityShape) : IllnessEditorPartial

    /** Moves the metric [key]; a move past either end does nothing. */
    data class MetricMoved(val key: String, val move: MetricMove) : IllnessEditorPartial

    data class RequiredChanged(val key: String, val required: Boolean) : IllnessEditorPartial

    /**
     * The metric editor handed [details] back for the metric [key]: it replaces the draft's metric with that key, or
     * is added at the end as a new one. Applying it twice changes nothing more.
     */
    data class MetricHandedBack(val key: String, val details: MetricDetails) : IllnessEditorPartial

    /** The metric editor removed the metric [key] from the draft (owner, 2026-12-19, S851). */
    data class MetricRemoved(val key: String) : IllnessEditorPartial

    /** A write started; it clears the error and the open question. */
    data class Working(val work: IllnessEditorWork) : IllnessEditorPartial

    /** A write failed; the form stays as it was. */
    data class Rejected(val error: IllnessEditorError) : IllnessEditorPartial

    /** The archive or the restore is done: the form is read-only, or editable again, in place. */
    data class ArchivedChanged(val archived: Boolean) : IllnessEditorPartial

    data class Asked(val confirm: IllnessEditorConfirm) : IllnessEditorPartial

    /** The changes were discarded before archiving: the form is what it was filled with. */
    data object Reverted : IllnessEditorPartial

    /** The editor is done, saved or discarded, and asked to leave: it has nothing to lose and takes nothing more. */
    data object Left : IllnessEditorPartial

    data object ConfirmDismissed : IllnessEditorPartial

    data object ErrorDismissed : IllnessEditorPartial
}
