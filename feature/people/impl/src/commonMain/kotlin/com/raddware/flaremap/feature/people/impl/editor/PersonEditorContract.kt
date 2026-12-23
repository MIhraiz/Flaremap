package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonRules
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.navigation.EditorDraft

/**
 * The person editor (SPEC A1; design 07, `person-new`, `-editing`, `-saving`, `-failed`, `-last`, `-confirm`, and the
 * F11 shape row): the form for a new person ([personId] null) or an existing one, with its Save, its Delete and the
 * two confirmations. Everything the user typed stays through a failed save (MVI-02, UI-12): a failure is [error], not
 * a phase.
 *
 * [form] is what the fields hold, stored as typed (UI-12); [loaded] is what they were filled with, so [isChanged] tells
 * whether Close would drop something. [peopleCount] is how many people the user can see now, for the last person's
 * Delete. [otherMe] is the name of the other person who is "Me", if any: at most one is (S580), so saving this person
 * as "Me" asks first ([PersonEditorConfirm.ReplaceMe]). [hidden] is whether the stored person is hidden: "Me" is never
 * hidden, so such a person cannot be saved as "Me" (owner, 2026-12-14). [hasLeft] is set once the editor is done,
 * saved, deleted or discarded, and asked to leave: while another screen covers it, as the check-in pane can, it waits
 * to leave with nothing running, nothing to save again and nothing to ask, and Back leaves (ADR 0004, addendum of
 * 2026-12-22; S1043). [hasPendingInput] is whether the name field holds typing [form] does not have yet (UI-12), as
 * its last report said, so a navigation by the user that would drop it asks first (owner, 2026-12-22: "Yes, ask there
 * too").
 */
internal data class PersonEditorState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val personId: String? = null,
    val form: PersonForm = PersonForm(),
    val loaded: PersonForm = PersonForm(),
    val peopleCount: Int = 0,
    val otherMe: String? = null,
    val hidden: Boolean = false,
    val work: PersonEditorWork? = null,
    val confirm: PersonEditorConfirm? = null,
    val error: PersonEditorError? = null,
    val hasLeft: Boolean = false,
    val hasPendingInput: Boolean = false,
) {
    /** Whether the fields differ from what they were filled with. */
    val isChanged: Boolean get() = form != loaded

    /** Whether the name is something to save: not blank (PersonRules.validName). */
    val isNameValid: Boolean get() = PersonRules.validName(form.name) != null

    /** Whether a save or a delete is running. */
    val isBusy: Boolean get() = work != null

    /** Whether the form can change and Save and Delete can start: nothing runs and the editor has not left. */
    val isEditable: Boolean get() = !isBusy && !hasLeft

    /** Whether Delete is offered at all (an existing person) and allowed: never the last person (07-b9). */
    val canDelete: Boolean get() = personId != null && PersonRules.canDelete(peopleCount)
}

/**
 * The four things a person's form holds: a new person starts with the first accent and the first shape (S581) and the
 * choice "Someone I care for" selected until the user chooses (owner, 2026-12-13: "Who is this?" is back; S580).
 */
internal data class PersonForm(
    val name: String = "",
    val accent: Accent = Accent.entries.first(),
    val shape: IdentityShape = IdentityShape.entries.first(),
    val relation: Relation = Relation.CaredFor,
)

/**
 * What a back does now, typing still in the name field ([pendingInput], UI-12) counting as a change:
 * [PersonEditorBack.Leave] once the editor has left; [PersonEditorBack.Wait] while a write runs, so a write is never
 * abandoned unseen (MVI-11); [PersonEditorBack.Ask] when something typed would be lost; otherwise
 * [PersonEditorBack.Leave]. The Processor decides by it, and the screen's back interceptor is enabled by it, so the two
 * cannot drift (ADR 0004, amendment of 2026-12-14).
 */
internal fun PersonEditorState.backAction(pendingInput: Boolean): PersonEditorBack {
    val wouldLoseInput = phase is ScreenPhase.Content && (isChanged || pendingInput)
    return if (hasLeft) {
        PersonEditorBack.Leave
    } else if (isBusy) {
        PersonEditorBack.Wait
    } else if (wouldLoseInput) {
        PersonEditorBack.Ask
    } else {
        PersonEditorBack.Leave
    }
}

/** The three answers of [backAction]. */
internal enum class PersonEditorBack { Leave, Ask, Wait }

/**
 * What the app is told before the user's navigation takes the editor away (ADR 0004, amendment of 2026-12-20; owner,
 * 2026-12-22): the same decision as a back's, from State alone, because the screen may not be shown then.
 */
internal val PersonEditorState.draft: EditorDraft
    get() = when (backAction(hasPendingInput)) {
        PersonEditorBack.Leave -> EditorDraft.Unchanged
        PersonEditorBack.Ask -> EditorDraft.Changed
        PersonEditorBack.Wait -> EditorDraft.Saving
    }

/** The write in flight: it disables Save and Delete and makes Close wait (MVI-02, UI-12). */
internal enum class PersonEditorWork { Saving, Deleting }

/** A question the user must answer before anything is lost (UI-11, MVI-11). It is State, not an Effect (MVI-10). */
internal sealed interface PersonEditorConfirm {
    /** "Delete Sam and all their data?" */
    data object DeletePerson : PersonEditorConfirm

    /** Close with typed changes: "Discard changes?" */
    data object DiscardChanges : PersonEditorConfirm

    /**
     * Save as "Me" while another person is: "[otherMe] will become Someone I care for." The name is the one known when
     * the question was asked, so the question does not change while it is open.
     */
    data class ReplaceMe(val otherMe: String) : PersonEditorConfirm
}

/**
 * A failure while the form is shown, drawn at the top of the form with its own message (UI-16); it keeps the user's
 * input
 * (MVI-02). It ends with the next Save or Delete.
 */
internal sealed interface PersonEditorError {
    /** The person did not save; the form is as the user left it, so Save tries again. */
    data object SaveFailed : PersonEditorError

    /** Save was asked with no name; Save is disabled then, so this only guards the write. */
    data object NameMissing : PersonEditorError

    /** Save as "Me" for a hidden person: "Me" is never hidden, so they must be shown first (owner, 2026-12-14). */
    data object HiddenMe : PersonEditorError

    /** The person was not deleted. */
    data object DeleteFailed : PersonEditorError

    /** Delete was asked of the last person (07-b9); the button is disabled, so this only guards the write. */
    data object LastPerson : PersonEditorError

    /** The people stopped loading while the form is shown; the form stays (MVI-02). */
    data object RefreshFailed : PersonEditorError
}

/**
 * The editor's own failures when there is nothing to show (UI-16), each worded by its error slot. A failure the code
 * has no kind for stays `ScreenError.Unexpected`.
 */
internal sealed interface PersonEditorFailure : ScreenError.Specific {
    /** The person did not load ("Couldn't load person", "Try again"). */
    data object DidNotLoad : PersonEditorFailure

    /**
     * The person is gone: deleted elsewhere while the editor was open (MVI-02's one exception, ADR 0010; owner,
     * 2026-12-03). It replaces the form and clears it.
     */
    data object Removed : PersonEditorFailure
}

internal sealed interface PersonEditorIntent {
    /** A start intent, and "Try again": observes the person and the people. */
    data object Load : PersonEditorIntent

    /** The name field's text, as typed. */
    data class NameChanged(val name: String) : PersonEditorIntent

    /** The name field's report: it holds typing not sent yet ([isPending]), or no more (UI-12). */
    data class InputPending(val isPending: Boolean) : PersonEditorIntent

    data class AccentChosen(val accent: Accent) : PersonEditorIntent

    data class ShapeChosen(val shape: IdentityShape) : PersonEditorIntent

    /** The "Who is this?" choice: "Me" or "Someone I care for". */
    data class RelationChosen(val relation: Relation) : PersonEditorIntent

    /** "Save": creates or updates the person, then goes back. */
    data object Save : PersonEditorIntent

    /** The replace dialog's "Make me the Me": saves this person as "Me" and the old "Me" as "Someone I care for". */
    data object ConfirmReplaceMe : PersonEditorIntent

    /** "Delete person": asks first. */
    data object AskDelete : PersonEditorIntent

    /** The dialog's "Delete": deletes the person and everything of theirs, then goes back. */
    data object ConfirmDelete : PersonEditorIntent

    /**
     * The Close button, the system Back, Escape, a tap on the scrim and dragging the sheet down (the host sends each
     * here through `AppBackInterceptor`): goes back, asking first when something typed would be lost, and not at all
     * while a write runs, so a write is never abandoned unseen (MVI-11). [pendingInput] is set when the text field
     * still holds typing State has not received (UI-12), which counts as a change.
     */
    data class Back(val pendingInput: Boolean = false) : PersonEditorIntent

    /** The discard dialog's "Discard": goes back without saving. */
    data object ConfirmDiscard : PersonEditorIntent

    /** The failure banner's Dismiss: clears the error. */
    data object DismissError : PersonEditorIntent

    /** Closes the open question ("Cancel", "Keep editing", Close, Back or a tap outside). */
    data object DismissConfirm : PersonEditorIntent
}

internal sealed interface PersonEditorPartial {
    data object Loading : PersonEditorPartial

    data class InputPending(val isPending: Boolean) : PersonEditorPartial

    /**
     * The stored [person] (null for a new person), how many people there are and who else is "Me". The first one
     * fills the form; later ones only update those two, so typing is never overwritten (UI-12).
     */
    data class Loaded(val person: Person?, val peopleCount: Int, val otherMe: String? = null) : PersonEditorPartial

    /** The person or the people did not load; with the form shown it is the refresh error instead (MVI-02). */
    data class Failed(val error: ScreenError) : PersonEditorPartial

    /** The person is gone, found while loading, saving or deleting elsewhere (MVI-02's exception). */
    data object Removed : PersonEditorPartial

    data class NameChanged(val name: String) : PersonEditorPartial

    data class AccentChosen(val accent: Accent) : PersonEditorPartial

    data class ShapeChosen(val shape: IdentityShape) : PersonEditorPartial

    data class RelationChosen(val relation: Relation) : PersonEditorPartial

    /** The error was dismissed. */
    data object ErrorDismissed : PersonEditorPartial

    /** A write started; it clears the error and the open question. */
    data class Working(val work: PersonEditorWork) : PersonEditorPartial

    /** A write failed; the form stays as typed. */
    data class Rejected(val error: PersonEditorError) : PersonEditorPartial

    /**
     * A save was refused because another person became "Me" after the form last heard: the write ends and the question
     * is asked again, naming who is "Me" now (UI-16).
     */
    data class AskedAgain(val confirm: PersonEditorConfirm) : PersonEditorPartial

    data class Asked(val confirm: PersonEditorConfirm) : PersonEditorPartial

    data object ConfirmDismissed : PersonEditorPartial

    /** Saved, deleted or discarded, the editor asks to leave: from now on it changes nothing (S1043). */
    data object Left : PersonEditorPartial
}
