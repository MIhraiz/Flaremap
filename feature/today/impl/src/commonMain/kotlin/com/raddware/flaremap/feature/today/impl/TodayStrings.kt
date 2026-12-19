package com.raddware.flaremap.feature.today.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/** The texts of `feature:today` (ADR 0012, L10N-02). */
public interface TodayStrings {
    /** Today's title (app shell design, "Today"). */
    public val title: String

    /** The avatar button, spoken, for the active person [name]; it opens the person switcher (app shell design). */
    public fun switchPerson(name: String): String

    /** The top bar's Settings button, spoken (app shell design). */
    public val settings: String

    /** The active person did not load: the error when nothing is shown yet, the toast once Today is shown. */
    public val didNotLoad: String

    /** The action of that error and of that toast: loads again. */
    public val tryAgain: String

    /** A sample person's name for the previews. */
    public val sampleName: String
}

/** This module's texts in [language]. */
public fun todayStrings(language: AppLanguage): TodayStrings =
    language.pick(english = EnglishTodayStrings, arabic = ArabicTodayStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentTodayStrings(): TodayStrings = todayStrings(LocalAppLanguage.current)
