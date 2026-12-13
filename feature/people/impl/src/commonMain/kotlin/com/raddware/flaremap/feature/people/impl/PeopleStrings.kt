package com.raddware.flaremap.feature.people.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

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

    /** The editor's own failure when the person does not load: nothing is shown. */
    public val personDidNotLoad: String

    /** The editor's own failure when the person was deleted elsewhere while the editor was open. */
    public val personRemoved: String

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
