package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The editor's only State writer (MVI-05). The first load fills the form; any later load, which only keeps the people
 * count and the person's presence current, never touches what the user typed (MVI-02, UI-12); a load that worked ends
 * the refresh error. A failure with the form
 * shown stays in `Content` as the refresh error. The one exception (MVI-02; ADR 0010): a person found removed while
 * the form is shown replaces it with the removed error and clears the form, unless that person's own Delete is
 * running, which is about to close the editor. Changes to the form apply only while no write runs, so what is shown is
 * what the write was given (S1250). Once it has left, nothing changes it (S1043).
 */
internal object PersonEditorReducer : Reducer<PersonEditorState, PersonEditorPartial> {
    override fun reduce(state: PersonEditorState, partial: PersonEditorPartial): PersonEditorState =
        if (state.hasLeft) state else shown(state, partial)

    private fun shown(state: PersonEditorState, partial: PersonEditorPartial): PersonEditorState = when (partial) {
        PersonEditorPartial.Loading ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)

        is PersonEditorPartial.Loaded -> loaded(state, partial)

        is PersonEditorPartial.Failed ->
            if (state.phase is ScreenPhase.Content) {
                state.copy(error = PersonEditorError.RefreshFailed)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        PersonEditorPartial.Removed -> when {
            state.work == PersonEditorWork.Deleting -> state
            else -> PersonEditorState(phase = ScreenPhase.Error(PersonEditorFailure.Removed), personId = state.personId)
        }

        is PersonEditorPartial.NameChanged -> state.edited { it.copy(name = partial.name) }

        is PersonEditorPartial.InputPending -> state.copy(hasPendingInput = partial.isPending)

        is PersonEditorPartial.AccentChosen -> state.edited { it.copy(accent = partial.accent) }

        is PersonEditorPartial.ShapeChosen -> state.edited { it.copy(shape = partial.shape) }

        is PersonEditorPartial.RelationChosen -> state.edited { it.copy(relation = partial.relation) }

        PersonEditorPartial.ErrorDismissed -> state.copy(error = null)

        is PersonEditorPartial.Working -> state.copy(work = partial.work, error = null, confirm = null)

        is PersonEditorPartial.Rejected -> state.copy(work = null, error = partial.error, confirm = null)

        is PersonEditorPartial.Asked -> if (state.isBusy) state else state.copy(confirm = partial.confirm)

        is PersonEditorPartial.AskedAgain -> state.copy(work = null, error = null, confirm = partial.confirm)

        PersonEditorPartial.ConfirmDismissed -> state.copy(confirm = null)

        PersonEditorPartial.Left -> state.copy(hasLeft = true, work = null, confirm = null, error = null)
    }

    private fun loaded(state: PersonEditorState, partial: PersonEditorPartial.Loaded): PersonEditorState {
        if (state.phase is ScreenPhase.Content) {
            // A load that worked ends the refresh error; any other is the user's to dismiss or a write's to clear.
            val error = state.error.takeUnless { it == PersonEditorError.RefreshFailed }
            return state.copy(
                peopleCount = partial.peopleCount,
                otherMe = partial.otherMe,
                hidden = partial.person?.hidden == true,
                error = error,
            )
        }
        val form = partial.person?.toForm() ?: PersonForm()
        return state.copy(
            phase = ScreenPhase.Content(),
            form = form,
            loaded = form,
            peopleCount = partial.peopleCount,
            otherMe = partial.otherMe,
            hidden = partial.person?.hidden == true,
        )
    }
}

/** This State with [edit] applied to its form, only while the form is editable. */
private fun PersonEditorState.edited(edit: (PersonForm) -> PersonForm): PersonEditorState =
    if (isEditable) copy(form = edit(form)) else this

/** What the form holds for this stored person. */
private fun Person.toForm(): PersonForm = PersonForm(name = name, accent = accent, shape = shape, relation = relation)
