package com.raddware.flaremap.feature.people.impl.list

import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The people list (SPEC A1; design 07, `people-one`, `-several`, `-loading`, `-error`): every person the user may see,
 * each opening their editor, and "Add person". [notice] is a message shown while the list stays, cleared only by an
 * intent (ADR 0010, decision 2; MVI-10).
 */
internal data class PeopleListState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val people: List<PersonRow> = emptyList(),
    val notice: PeopleListNotice? = null,
)

/**
 * One person as the list shows them: the avatar from [name], [accent] and [shape], and the flag line from [relation].
 * No text from a strings object: the screen words the flag (L10N-05).
 */
internal data class PersonRow(
    val id: String,
    val name: String,
    val accent: Accent,
    val shape: IdentityShape,
    val relation: Relation,
)

/** What the list tells the user while it stays. It is State, not an Effect (MVI-10). */
internal sealed interface PeopleListNotice {
    /** The people stopped loading while they are shown, and they stay (MVI-02). */
    data object RefreshFailed : PeopleListNotice
}

internal sealed interface PeopleListIntent {
    /** A start intent: observes the people. */
    data object Load : PeopleListIntent

    /** Clears the notice, then observes the people again: "Try again". */
    data object Retry : PeopleListIntent

    /** Opens the editor of the person with [id]. */
    data class OpenPerson(val id: String) : PeopleListIntent

    /** "Add person": opens the editor for a new person. */
    data object AddPerson : PeopleListIntent

    /** The top bar's Back. */
    data object Back : PeopleListIntent

    /** Closes the notice. */
    data object DismissNotice : PeopleListIntent
}

internal sealed interface PeopleListPartial {
    data object Loading : PeopleListPartial

    data class Loaded(val people: List<PersonRow>) : PeopleListPartial

    /**
     * The people did not load; with people shown the Reducer makes it the refresh notice instead (MVI-02). The list's
     * own failure kind arrives with its error slot in the screen step (UI-16; S403).
     */
    data class Failed(val error: ScreenError) : PeopleListPartial

    data object NoticeCleared : PeopleListPartial
}
