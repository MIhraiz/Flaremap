package com.raddware.flaremap.feature.people.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape

/**
 * The texts of `feature:people` (ADR 0012, L10N-02): the people list, and in its [samples] part the sample names its
 * previews show as content (L10N-03, L10N-05).
 */
public interface PeopleStrings {
    /** The people list's title (design 07, "People"). */
    public val title: String

    /** The top bar's Back, spoken. */
    public val back: String

    /** The list's action: opens the editor for a new person. */
    public val addPerson: String

    /** The list's own failure: nothing is shown. */
    public val didNotLoad: String

    /** The failure's action: loads again; also the refresh toast's action. */
    public val tryAgain: String

    /** The toast when the people stop loading while they are shown, which stay (owner, 2026-12-13). */
    public val didNotUpdate: String

    /** The switcher's status of a person with at least one check-in dated today (owner, 2026-11-30; 03-b6). */
    public val loggedToday: String

    /** The switcher's status of a person with no check-in dated today yet (03-b6). */
    public val notYetToday: String

    /** The toast when the switcher could not make a person active; it stays open (owner, 2026-12-17, S679). */
    public val switchFailed: String

    /** The toast when today's check-ins did not load; the people show without dots (S673, S682). */
    public val todayDidNotLoad: String

    /** The editor's own failure when the person does not load: nothing is shown. */
    public val personDidNotLoad: String

    /** The editor's own failure when the person was deleted elsewhere while the editor was open. */
    public val personRemoved: String

    /** The editor's title for a new person (the existing person's own name is the title otherwise). */
    public val newPersonTitle: String

    /** The editor's title while an existing person is not loaded yet or did not load. */
    public val editPersonTitle: String

    /** The heading of the "Who is this?" choice (owner, 2026-12-13). */
    public val whoIsThisLabel: String

    /** The name of [relation] in that choice: "Me" or "Someone I care for". */
    public fun relationName(relation: Relation): String

    /** The failure banner's Dismiss, spoken. */
    public val dismiss: String

    /** The editor's Close button, spoken. */
    public val close: String

    /** The name field's label. */
    public val nameLabel: String

    /** The heading of the accent choice. */
    public val colourLabel: String

    /** The heading of the shape choice. */
    public val shapeLabel: String

    /** The colour of [accent], in its chip. */
    public fun accentName(accent: Accent): String

    /** The shape of [shape], under its option. */
    public fun shapeName(shape: IdentityShape): String

    /** Save: writes the person and closes the editor. */
    public val save: String

    /** Delete: opens the question that asks before it deletes. */
    public val deletePerson: String

    /** Why Delete is off: the last person is never deleted (07-b9). */
    public val lastPersonReason: String

    /** The error under the form when the save failed; what was typed is still there. */
    public val saveFailed: String

    /** The error when the name is empty; Save is off until there is one. */
    public val nameMissing: String

    /** The error when a hidden person is saved as "Me": "Me" is never hidden, so unhide them first. */
    public val hiddenMe: String

    /** The error when the delete failed; the person and the form are as they were. */
    public val deleteFailed: String

    /** The delete question's title, for the person called [name]. */
    public fun deleteTitle(name: String): String

    /** The delete question's text: what goes, and that it stays gone. */
    public fun deleteBody(name: String): String

    /** The delete question's answer that keeps the person. */
    public val cancel: String

    /** The delete question's answer that deletes. */
    public val delete: String

    /** The discard question's title. */
    public val discardTitle: String

    /** The discard question's text. */
    public val discardBody: String

    /** The discard question's answer that goes on editing. */
    public val keepEditing: String

    /** The discard question's answer that drops the changes. */
    public val discard: String

    /** The replace-Me question's title: only one person can be "Me". */
    public val replaceMeTitle: String

    /** The replace-Me question's one sentence (UI-14): [name], the current "Me", will become "Someone I care for". */
    public fun replaceMeBody(name: String): String

    /** The replace-Me question's answer that goes ahead. */
    public val replaceMe: String

    /** Sample names for the previews. */
    public val samples: Samples

    /** Three sample people; none is called "Me" (Q17). */
    public interface Samples {
        public val firstName: String

        public val secondName: String

        public val thirdName: String
    }
}

/** This module's texts in [language]. */
public fun peopleStrings(language: AppLanguage): PeopleStrings =
    language.pick(english = EnglishPeopleStrings, arabic = ArabicPeopleStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentPeopleStrings(): PeopleStrings = peopleStrings(LocalAppLanguage.current)
