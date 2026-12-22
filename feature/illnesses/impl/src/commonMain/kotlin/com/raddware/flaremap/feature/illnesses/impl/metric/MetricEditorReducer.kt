package com.raddware.flaremap.feature.illnesses.impl.metric

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The metric editor's only State writer (MVI-05). The first load fills the form and later ones change nothing, so
 * typing is never overwritten (UI-12). Nothing changes the form once the answer is given.
 */
internal object MetricEditorReducer : Reducer<MetricEditorState, MetricEditorPartial> {
    override fun reduce(state: MetricEditorState, partial: MetricEditorPartial): MetricEditorState = when (partial) {
        is MetricEditorPartial.Loaded ->
            if (state.phase is ScreenPhase.Content) {
                state
            } else {
                MetricEditorState(
                    phase = ScreenPhase.Content(),
                    isNew = partial.isNew,
                    form = partial.form,
                    loaded = partial.form,
                    stored = partial.stored,
                    otherNames = partial.otherNames,
                )
            }

        is MetricEditorPartial.Failed ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Error(partial.error))

        is MetricEditorPartial.NameChanged -> state.edited { it.copy(name = partial.name) }

        is MetricEditorPartial.InputPending -> state.copy(hasPendingInput = partial.isPending)

        is MetricEditorPartial.TypeChosen -> state.edited { it.copy(type = partial.type) }

        is MetricEditorPartial.DirectionChosen -> state.edited { it.copy(direction = partial.direction) }

        is MetricEditorPartial.UnitChanged -> state.edited { it.copy(unit = partial.unit) }

        is MetricEditorPartial.RequiredChanged -> state.edited { it.copy(required = partial.required) }

        is MetricEditorPartial.Asked -> state.copy(question = partial.question)

        MetricEditorPartial.QuestionDismissed -> state.copy(question = null)

        MetricEditorPartial.Finished -> state.copy(question = null, finished = true)
    }
}

/** This State with [edit] applied to its form, only while the form is shown and not yet answered. */
private fun MetricEditorState.edited(edit: (MetricForm) -> MetricForm): MetricEditorState =
    if (phase is ScreenPhase.Content && !finished) copy(form = edit(form)) else this
