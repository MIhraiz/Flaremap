package com.raddware.flaremap.feature.illnesses.impl.metric

import com.raddware.flaremap.core.data.illnesses.IllnessRules
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.navigation.EditorDraft

/**
 * The metric editor (SPEC A2; illness profiles design, `HANDOFF.md` section 2): one metric of the illness editor's
 * draft, or a new one ([isNew]). It saves nothing itself: Save and "Remove metric" hand an answer back to the draft,
 * which the illness editor saves (owner, 2026-12-18, S802).
 *
 * [form] is what the fields hold; [loaded] is what they were filled with. [stored] is the metric as the database has
 * it, `null` for one never saved, and [otherNames] are the draft's other metrics'. [question] is the dialog shown, if
 * any. [finished] is set once the answer is given, so a second Save does not answer again while the editor leaves.
 */
internal data class MetricEditorState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val isNew: Boolean = false,
    val form: MetricForm = MetricForm(),
    val loaded: MetricForm = MetricForm(),
    val stored: MetricDetails? = null,
    val otherNames: List<String> = emptyList(),
    val question: MetricEditorQuestion? = null,
    val finished: Boolean = false,
    /** Whether a field said it holds typing this State does not have yet (S1041). */
    val hasPendingInput: Boolean = false,
) {
    /** Whether the metric would differ from what the fields were filled with; a hidden unit or direction does not. */
    val isChanged: Boolean get() = form.details != loaded.details

    /** Whether another metric of the draft has this name (owner, 2026-12-19, S856). */
    val isNameTaken: Boolean get() = IllnessRules.isNameTaken(form.name, otherNames)

    /** The metric as Save hands it back, or `null` when it cannot be: a blank name, or one another metric has. */
    val answer: MetricDetails? get() = IllnessRules.validMetric(form.details).takeUnless { isNameTaken }

    /** Whether "Remove metric" is offered: only for an existing metric, one never saved included (S851). */
    val canRemove: Boolean get() = !isNew

    /** What entries made earlier keep when this is saved, or `null` when nothing of theirs changes (S852). */
    val earlierEntriesKeep: EarlierEntriesKeep? get() = earlierEntriesKeep(stored, form.details)
}

/**
 * What the form holds. A new metric starts as a scale, "Lower is better", required (owner, 2026-12-19, S853). The
 * [direction] and the [unit] are kept while the type has none, so switching back finds them (S861).
 */
internal data class MetricForm(
    val type: MetricType = MetricType.Scale,
    val name: String = "",
    val required: Boolean = true,
    val direction: MetricDirection = MetricDirection.Lower,
    val unit: String = "",
) {
    /** These fields as a metric: the direction and the unit only where the type has them. */
    val details: MetricDetails
        get() = MetricDetails(
            type = type,
            name = name,
            required = required,
            direction = if (type.hasDirection) direction else MetricDirection.None,
            unit = unit.trim().takeIf { type.hasUnit && it.isNotEmpty() },
        )
}

/** What a stored metric's earlier entries keep after a change that starts a new one (Q7). */
internal enum class EarlierEntriesKeep { Type, Unit }

/**
 * What the entries of the [stored] metric keep once it is saved as [edited]: their type, or their unit, when that
 * change retires the metric ([IllnessRules.needsReplacement]); a change of type says it for both. `null` for a metric
 * never saved, which has no entries, and for a change made in place (owner, 2026-12-19, S852).
 */
internal fun earlierEntriesKeep(stored: MetricDetails?, edited: MetricDetails): EarlierEntriesKeep? = when {
    stored == null || !IllnessRules.needsReplacement(stored, edited) -> null
    stored.type != edited.type -> EarlierEntriesKeep.Type
    else -> EarlierEntriesKeep.Unit
}

/** A dialog over the editor. It is State, not an Effect (MVI-10). */
internal sealed interface MetricEditorQuestion {
    /** "Discard changes?", before leaving with changes (UI-11). */
    data object Discard : MetricEditorQuestion

    /**
     * "Remove Itch?", named as the metric was when the editor opened, so the question does not change. "Its entries
     * stay." is said only when the metric is [saved]; one never saved has none (owner, 2026-12-19, S851).
     */
    data class Remove(val name: String, val saved: Boolean) : MetricEditorQuestion

    /** The draft took no answer because its editor has closed: OK leaves (S857). */
    data object RequestLost : MetricEditorQuestion
}

/** The editor's own failure when there is nothing to show (UI-16). */
internal sealed interface MetricEditorFailure : ScreenError.Specific {
    /**
     * The illness editor's request is gone, so there is no metric to edit: the process ended, or the illness editor
     * closed. A dialog says so and OK leaves (owner, 2026-12-19, S855).
     */
    data object RequestLost : MetricEditorFailure
}

/**
 * What a back does now, typing not yet in State ([pendingInput], UI-12) counting as a change. The Processor decides by
 * it and the screen's back interceptor is enabled by it, so the two cannot drift (ADR 0004, amendment of 2026-12-14).
 * With the request lost nothing can be kept, so nothing is asked.
 */
internal fun MetricEditorState.backAction(pendingInput: Boolean): MetricEditorBack {
    val keepsInput = phase is ScreenPhase.Content && !finished && question != MetricEditorQuestion.RequestLost
    return if (keepsInput && (isChanged || pendingInput)) MetricEditorBack.Ask else MetricEditorBack.Leave
}

/** The two answers of [backAction]. */
internal enum class MetricEditorBack { Leave, Ask }

/**
 * What the app is told before the user's navigation takes the editor away: a half-filled metric is a change the user
 * is asked about, as at its own back, and once the draft has taken the answer there is nothing to lose (owner,
 * 2026-12-22, S994). From State alone, because the sheet may not be shown then.
 */
internal val MetricEditorState.draft: EditorDraft
    get() = when (backAction(hasPendingInput)) {
        MetricEditorBack.Leave -> EditorDraft.Unchanged
        MetricEditorBack.Ask -> EditorDraft.Changed
    }

internal sealed interface MetricEditorIntent {
    /** The start intent: fills the form from the request. */
    data object Load : MetricEditorIntent

    data class NameChanged(val name: String) : MetricEditorIntent

    /** A field now holds typing that State does not have yet, or no longer does (S1041). */
    data class InputPending(val isPending: Boolean) : MetricEditorIntent

    data class TypeChosen(val type: MetricType) : MetricEditorIntent

    data class DirectionChosen(val direction: MetricDirection) : MetricEditorIntent

    data class UnitChanged(val unit: String) : MetricEditorIntent

    data class RequiredChanged(val required: Boolean) : MetricEditorIntent

    /** "Save": hands the metric back to the illness editor's draft, then leaves. */
    data object Save : MetricEditorIntent

    /** "Remove metric": asks first (UI-11). */
    data object AskRemove : MetricEditorIntent

    /** The dialog's "Remove": takes the metric out of the draft, then leaves (S851). */
    data object ConfirmRemove : MetricEditorIntent

    /**
     * The Close button, the system Back, Escape, a tap on the scrim and dragging the sheet down: leaves, asking first
     * when something would be lost (MVI-11). [pendingInput] is set when a field holds typing State has not received.
     */
    data class Back(val pendingInput: Boolean = false) : MetricEditorIntent

    /** Leaves without asking: the discard dialog's "Discard", and any way out of the request-lost dialog. */
    data object Leave : MetricEditorIntent

    /** Closes the discard or the remove question ("Keep editing", "Cancel", Close, Back or a tap outside). */
    data object DismissQuestion : MetricEditorIntent
}

internal sealed interface MetricEditorPartial {
    /** What the form is filled with. A second one is ignored, so the draft is never overwritten (UI-12). */
    data class Loaded(
        val form: MetricForm,
        val isNew: Boolean,
        val stored: MetricDetails?,
        val otherNames: List<String>,
    ) : MetricEditorPartial

    /** Nothing could be loaded. */
    data class Failed(val error: ScreenError) : MetricEditorPartial

    data class NameChanged(val name: String) : MetricEditorPartial

    data class InputPending(val isPending: Boolean) : MetricEditorPartial

    data class TypeChosen(val type: MetricType) : MetricEditorPartial

    data class DirectionChosen(val direction: MetricDirection) : MetricEditorPartial

    data class UnitChanged(val unit: String) : MetricEditorPartial

    data class RequiredChanged(val required: Boolean) : MetricEditorPartial

    data class Asked(val question: MetricEditorQuestion) : MetricEditorPartial

    data object QuestionDismissed : MetricEditorPartial

    /** The draft took the answer, or the user left: nothing more is edited or lost, and the editor is leaving. */
    data object Finished : MetricEditorPartial
}
