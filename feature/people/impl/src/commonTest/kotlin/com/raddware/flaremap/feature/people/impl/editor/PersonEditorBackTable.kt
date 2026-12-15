package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/** One State and whether the name field still holds typing, with what a back must do then. */
internal data class BackRow(val state: PersonEditorState, val pendingInput: Boolean, val expected: PersonEditorBack)

/**
 * The table the Processor and the screen are both checked against (ADR 0004, amendment of 2026-12-14): the Processor
 * decides a back by it, and the screen's back interceptor is enabled exactly when it says anything but leave.
 */
internal object PersonEditorBackTable {
    private val form = PersonForm("Sam", Accent.Blue, IdentityShape.Arch, Relation.Me)
    private val unchanged = PersonEditorState(
        phase = ScreenPhase.Content(),
        personId = "p1",
        form = form,
        loaded = form,
        peopleCount = 2,
    )
    private val changed = unchanged.copy(form = form.copy(name = "Sama"))

    val rows: List<BackRow> = listOf(
        BackRow(unchanged, pendingInput = false, PersonEditorBack.Leave),
        BackRow(unchanged, pendingInput = true, PersonEditorBack.Ask),
        BackRow(changed, pendingInput = false, PersonEditorBack.Ask),
        BackRow(changed.copy(confirm = PersonEditorConfirm.DiscardChanges), pendingInput = false, PersonEditorBack.Ask),
        BackRow(unchanged.copy(work = PersonEditorWork.Saving), pendingInput = false, PersonEditorBack.Wait),
        BackRow(unchanged.copy(work = PersonEditorWork.Deleting), pendingInput = false, PersonEditorBack.Wait),
        BackRow(changed.copy(work = PersonEditorWork.Saving), pendingInput = false, PersonEditorBack.Wait),
        BackRow(PersonEditorState(personId = "p1"), pendingInput = false, PersonEditorBack.Leave),
        BackRow(
            PersonEditorState(phase = ScreenPhase.Error(ScreenError.Unexpected), personId = "p1"),
            pendingInput = false,
            PersonEditorBack.Leave,
        ),
        BackRow(
            PersonEditorState(phase = ScreenPhase.Error(PersonEditorFailure.Removed), personId = "p1"),
            pendingInput = false,
            PersonEditorBack.Leave,
        ),
    )
}
