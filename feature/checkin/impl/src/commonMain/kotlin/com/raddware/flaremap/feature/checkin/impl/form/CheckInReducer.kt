package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The check-in's only State writer (MVI-05). Changes to the form apply only while it is editable, so a save in flight
 * saves what was sent. A failure with the form shown stays in `Content` with every value (MVI-02). The one exception: a
 * person found deleted replaces the form with that error and clears it, unless the check-in is done and only waits to
 * leave.
 */
internal object CheckInReducer : Reducer<CheckInState, CheckInPartial> {
    override fun reduce(state: CheckInState, partial: CheckInPartial): CheckInState = when (partial) {
        CheckInPartial.Loading ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)

        is CheckInPartial.PersonFound -> state.copy(person = partial.person)

        // One that saves or has left never becomes a new, editable check-in under another person.
        is CheckInPartial.PersonChanged ->
            if (state.step == CheckInStep.Editing) CheckInState(person = partial.person) else state

        is CheckInPartial.Loaded -> loaded(state, partial)

        is CheckInPartial.Failed ->
            if (state.phase is ScreenPhase.Content) {
                state.copy(error = CheckInError.RefreshFailed)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        CheckInPartial.PersonGone -> if (state.step == CheckInStep.Left) state else state.withoutPerson()

        is CheckInPartial.IllnessToggled -> state.edited { it.toggled(partial.illnessId) }

        is CheckInPartial.ValueChanged ->
            state.edited { it.with(partial.metricId, partial.value) }
                .let { if (partial.value == null) it.refilled(setOf(partial.metricId)) else it }
                .let { it.copy(invalidMetrics = it.invalidMetrics - partial.metricId) }

        is CheckInPartial.NoteChanged ->
            if (partial.revision == state.noteRevision(partial.metricId)) {
                state.edited { it.with(partial.metricId, ReadingValue.Text(partial.text)) }
            } else {
                state
            }

        is CheckInPartial.InputPending ->
            state.copy(pendingMetrics = state.pendingMetrics.with(partial.metricId, partial.isPending))

        is CheckInPartial.InputInvalid ->
            state.copy(invalidMetrics = state.invalidMetrics.with(partial.metricId, partial.isInvalid))

        is CheckInPartial.LastRepeated -> repeated(state, partial.illnessId)

        CheckInPartial.Saving ->
            if (state.isEditable) state.copy(step = CheckInStep.Saving, error = null, question = null) else state

        // Only a running save can fail: one that is done and has left never opens the form again, whatever comes after.
        is CheckInPartial.Rejected ->
            if (state.step == CheckInStep.Saving) {
                state.copy(step = CheckInStep.Editing, error = partial.error)
            } else {
                state
            }

        is CheckInPartial.Asked -> if (state.isEditable) state.copy(question = partial.question) else state

        CheckInPartial.QuestionDismissed -> state.copy(question = null)

        CheckInPartial.ErrorDismissed -> state.copy(error = null)

        CheckInPartial.Left -> state.copy(step = CheckInStep.Left, question = null)
    }

    /**
     * The new illnesses, each with the last entry it was first shown with, so what "Same as last time" gives back does
     * not change under the user. Metrics not offered before are filled from it. When the form first shows, the first
     * illness is selected (06-b10); one that goes later leaves the selection to the user.
     */
    private fun loaded(state: CheckInState, partial: CheckInPartial.Loaded): CheckInState {
        val known = state.illnesses.associateBy { it.id }
        val offered = state.illnesses.flatMap { illness -> illness.metrics.map { it.id } }.toSet()
        val illnesses = partial.illnesses.map { new -> new.copy(last = known[new.id]?.last ?: new.last) }
        val filled = illnesses.flatMap { it.lastOfMetrics.entries }
            .filter { it.key !in offered }
            .associate { it.key to it.value }
        val first = illnesses.firstOrNull()?.id.takeUnless {
            state.phase is ScreenPhase.Content || illnesses.any { illness -> illness.id in state.form.illnessIds }
        }
        return state.copy(
            phase = if (illnesses.isEmpty()) ScreenPhase.Empty else ScreenPhase.Content(),
            person = partial.person,
            illnesses = illnesses,
            form = state.form.filled(first, filled),
            loaded = state.loaded.filled(first, filled),
            question = state.question.takeIf { illnesses.isNotEmpty() },
            // A load that worked ends the refresh error; any other is the user's to dismiss or a save's to clear.
            error = state.error.takeUnless { it == CheckInError.RefreshFailed },
        )
    }

    private fun repeated(state: CheckInState, illnessId: String): CheckInState {
        val illness = state.illnesses.firstOrNull { it.id == illnessId } ?: return state
        val metricIds = illness.metrics.map { it.id }.toSet()
        return state.edited { it.copy(values = it.values - metricIds + illness.lastOfMetrics) }
            .refilled(metricIds)
            .let { it.copy(invalidMetrics = it.invalidMetrics - metricIds) }
    }
}

/** The last entry's values of the metrics this illness shows. */
private val CheckInIllness.lastOfMetrics: Map<String, ReadingValue>
    get() = metrics.map { it.id }.toSet().let { shown -> last.filterKeys { it in shown } }

/** This form with [illnessId], if any, selected too, and with [values] where it has none. */
private fun CheckInForm.filled(illnessId: String?, values: Map<String, ReadingValue>): CheckInForm =
    CheckInForm(illnessIds + setOfNotNull(illnessId), values + this.values)

/** This State with the fields of the notes among [metricIds] to be filled again, only while the form is editable. */
private fun CheckInState.refilled(metricIds: Set<String>): CheckInState {
    if (!isEditable) return this
    val notes = illnesses.flatMap { it.metrics }.filter { it.type == MetricType.Note && it.id in metricIds }
    return copy(noteRevisions = noteRevisions + notes.map { it.id to noteRevision(it.id) + 1 })
}

private fun Set<String>.with(metricId: String, isIn: Boolean): Set<String> =
    if (isIn) this + metricId else this - metricId

/** Nothing but who it was for, with the error in place of the form. */
private fun CheckInState.withoutPerson(): CheckInState =
    CheckInState(phase = ScreenPhase.Error(CheckInFailure.PersonGone), person = person)

private fun CheckInForm.toggled(illnessId: String): CheckInForm =
    copy(illnessIds = if (illnessId in illnessIds) illnessIds - illnessId else illnessIds + illnessId)

/** This form with [value] for the metric; `null` and a note with no text at all are no value. */
private fun CheckInForm.with(metricId: String, value: ReadingValue?): CheckInForm =
    if (value == null || (value is ReadingValue.Text && value.text.isEmpty())) {
        copy(values = values - metricId)
    } else {
        copy(values = values + (metricId to value))
    }

/** This State with [edit] applied to its form, only while the form is editable. */
private fun CheckInState.edited(edit: (CheckInForm) -> CheckInForm): CheckInState =
    if (isEditable) copy(form = edit(form)) else this
