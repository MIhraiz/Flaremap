package com.raddware.flaremap.feature.demo.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/**
 * The texts of `feature:demo`: the proof slice's list and, in its [samples] part, the sample items it shows as content
 * (ADR 0012, L10N-02, L10N-05).
 */
public interface DemoStrings {
    /** The top bar's title. */
    public val title: String

    /** The empty list's line. */
    public val empty: String

    /** The empty list's action: loads again. */
    public val reload: String

    /** The list's own failure (E1). */
    public val didNotLoad: String

    /** The failure's action: loads again. */
    public val tryAgain: String

    /** The updating pill's label while a refresh runs. */
    public val updating: String

    /** The detail pane's line beside the list while no item is open. */
    public val pickAnItem: String

    /** The sample items' names and lines. */
    public val samples: Samples

    /** The five sample items, in the order of their ids; the same names and lines as `feature:demodetail`'s. */
    public interface Samples {
        /** Item 1's name. */
        public val amberTitle: String

        /** Item 1's line. */
        public val amberLine: String

        /** Item 2's name. */
        public val birchTitle: String

        /** Item 2's line. */
        public val birchLine: String

        /** Item 3's name. */
        public val cedarTitle: String

        /** Item 3's line. */
        public val cedarLine: String

        /** Item 4's name; it has no line, so the detail shows its empty state. */
        public val duneTitle: String

        /** Item 5's name. */
        public val emberTitle: String

        /** Item 5's line. */
        public val emberLine: String
    }
}

/** This module's texts in [language]. */
public fun demoStrings(language: AppLanguage): DemoStrings =
    language.pick(english = EnglishDemoStrings, arabic = ArabicDemoStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentDemoStrings(): DemoStrings = demoStrings(LocalAppLanguage.current)
