package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.peopleStrings

/**
 * The editor's frames (UI-07): a person being edited first (the primary state), a new person, the last person (Delete
 * off), a failed save with the typed input kept (the banner), the delete question, the discard question, the
 * replace-Me question naming the other "Me", a hidden person saved as "Me", loading, its own failures and the unknown
 * failure.
 */
internal class PersonEditorPreviewProvider : ThemedPreviewParameterProvider<PersonEditorState>() {
    override fun parameters(language: AppLanguage): Set<PersonEditorState> {
        val name = peopleStrings(language).samples.firstName
        val other = peopleStrings(language).samples.secondName
        val form = PersonForm(name, Accent.Blue, IdentityShape.Arch, Relation.Me)
        val editing = PersonEditorState(
            phase = ScreenPhase.Content(),
            personId = "p1",
            form = form,
            loaded = form,
            peopleCount = 3,
        )
        return setOf(
            editing,
            PersonEditorState(phase = ScreenPhase.Content()),
            editing.copy(peopleCount = 1),
            editing.copy(error = PersonEditorError.SaveFailed),
            editing.copy(error = PersonEditorError.LastPerson, peopleCount = 1),
            editing.copy(confirm = PersonEditorConfirm.DeletePerson),
            editing.copy(form = form.copy(name = "$name+"), confirm = PersonEditorConfirm.DiscardChanges),
            editing.copy(otherMe = other, confirm = PersonEditorConfirm.ReplaceMe(other)),
            editing.copy(hidden = true, error = PersonEditorError.HiddenMe),
            PersonEditorState(personId = "p1"),
            PersonEditorState(phase = ScreenPhase.Error(PersonEditorFailure.DidNotLoad), personId = "p1"),
            PersonEditorState(phase = ScreenPhase.Error(PersonEditorFailure.Removed), personId = "p1"),
            PersonEditorState(phase = ScreenPhase.Error(ScreenError.Unexpected), personId = "p1"),
        )
    }
}
