package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The editor's only State writer (MVI-05). The first load fills the form; any later load only keeps whether the
 * illness is archived current, and never touches the draft (MVI-02, UI-12); a load that worked ends the refresh error.
 * A failure with the form shown stays in `Content` as the refresh error. The one exception (MVI-02; ADR 0010): an
 * illness found removed replaces the form with the removed error. Changes to the draft apply only while the form is
 * editable, so an archived illness stays read-only and a write in flight saves what was sent.
 */
internal object IllnessEditorReducer : Reducer<IllnessEditorState, IllnessEditorPartial> {
    override fun reduce(state: IllnessEditorState, partial: IllnessEditorPartial): IllnessEditorState = when (partial) {
        IllnessEditorPartial.Loading ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)

        is IllnessEditorPartial.Loaded -> loaded(state, partial)

        is IllnessEditorPartial.Failed ->
            if (state.phase is ScreenPhase.Content) {
                state.copy(error = IllnessEditorError.RefreshFailed)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        IllnessEditorPartial.Removed ->
            IllnessEditorState(phase = ScreenPhase.Error(IllnessEditorFailure.Removed), illnessId = state.illnessId)

        is IllnessEditorPartial.NameChanged ->
            if (partial.revision != state.revision) state else state.edited { it.copy(name = partial.name) }

        is IllnessEditorPartial.InputPending -> state.copy(hasPendingInput = partial.isPending)

        is IllnessEditorPartial.AccentChosen -> state.edited { it.copy(accent = partial.accent) }

        is IllnessEditorPartial.ShapeChosen -> state.edited { it.copy(shape = partial.shape) }

        is IllnessEditorPartial.MetricMoved -> state.edited { it.copy(metrics = it.metrics.moved(partial)) }

        is IllnessEditorPartial.RequiredChanged -> state.edited { form ->
            form.copy(
                metrics = form.metrics.map { metric ->
                    if (metric.key == partial.key) {
                        metric.copy(details = metric.details.copy(required = partial.required))
                    } else {
                        metric
                    }
                },
            )
        }

        is IllnessEditorPartial.MetricHandedBack -> state.edited {
            it.copy(metrics = it.metrics.handedBack(partial.key, partial.details))
        }

        is IllnessEditorPartial.MetricRemoved -> state.edited { form ->
            form.copy(metrics = form.metrics.filterNot { it.key == partial.key })
        }

        is IllnessEditorPartial.Working -> state.copy(work = partial.work, error = null, confirm = null)

        is IllnessEditorPartial.Rejected -> state.copy(work = null, error = partial.error, confirm = null)

        is IllnessEditorPartial.ArchivedChanged -> state.copy(archived = partial.archived, work = null)

        is IllnessEditorPartial.Asked ->
            if (state.isBusy || state.hasLeft) state else state.copy(confirm = partial.confirm)

        IllnessEditorPartial.Left -> state.copy(hasLeft = true, work = null, confirm = null)

        IllnessEditorPartial.Reverted -> state.copy(form = state.loaded, confirm = null, revision = state.revision + 1)

        IllnessEditorPartial.ConfirmDismissed -> state.copy(confirm = null)

        IllnessEditorPartial.ErrorDismissed -> state.copy(error = null)
    }

    private fun loaded(state: IllnessEditorState, partial: IllnessEditorPartial.Loaded): IllnessEditorState {
        if (state.phase is ScreenPhase.Content) {
            // A load that worked ends the refresh error; any other is the user's to dismiss or a write's to clear.
            val error = state.error.takeUnless { it == IllnessEditorError.RefreshFailed }
            // A running archive or restore ends with its own partial, so a load does not change what it shows.
            val archived = if (state.isBusy) state.archived else partial.archived
            return state.copy(archived = archived, error = error)
        }
        return state.copy(
            phase = ScreenPhase.Content(),
            form = partial.form,
            loaded = partial.form,
            archived = partial.archived,
        )
    }
}

/** This State with [edit] applied to its form, only while the form is editable. */
private fun IllnessEditorState.edited(edit: (IllnessForm) -> IllnessForm): IllnessEditorState =
    if (isEditable) copy(form = edit(form)) else this

/** These metrics with the metric the move names one place up or down; a move past either end, or of none, is none. */
private fun List<DraftMetric>.moved(move: IllnessEditorPartial.MetricMoved): List<DraftMetric> {
    val from = indexOfFirst { it.key == move.key }
    val to = when (move.move) {
        MetricMove.Up -> from - 1
        MetricMove.Down -> from + 1
    }
    return if (from < 0 || to !in indices) this else toMutableList().apply { add(to, removeAt(from)) }
}

/** These metrics with [details] for the metric [key], replacing it in its place, or added at the end as a new one. */
private fun List<DraftMetric>.handedBack(key: String, details: MetricDetails): List<DraftMetric> =
    if (any { it.key == key }) {
        map { if (it.key == key) it.copy(details = details) else it }
    } else {
        this + DraftMetric(key = key, metricId = null, details = details)
    }
