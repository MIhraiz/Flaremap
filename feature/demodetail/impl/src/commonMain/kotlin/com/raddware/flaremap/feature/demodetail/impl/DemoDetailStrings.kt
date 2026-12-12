package com.raddware.flaremap.feature.demodetail.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/**
 * The texts of `feature:demodetail`: the proof slice's detail and, in its [samples] part, the sample items it shows as
 * content (ADR 0012, L10N-02, L10N-05).
 */
public interface DemoDetailStrings {
    /** The top bar's Back, spoken, and the label of the empty and removed states' action. */
    public val back: String

    /** The empty state's line, for an item with no text. */
    public val noText: String

    /** The detail's own failure (E2). */
    public val didNotLoad: String

    /** The failure's action: loads again. */
    public val tryAgain: String

    /** The line for an item that no longer exists (E3). */
    public val removed: String

    /** The updating pill's label while a refresh runs. */
    public val updating: String

    /** The sample items' names and text. */
    public val samples: Samples

    /** The five sample items, in the order of their ids; the same names and text as `feature:demo`'s lines. */
    public interface Samples {
        /** Item 1's name. */
        public val amberTitle: String

        /** Item 1's text. */
        public val amberNote: String

        /** Item 2's name. */
        public val birchTitle: String

        /** Item 2's text. */
        public val birchNote: String

        /** Item 3's name. */
        public val cedarTitle: String

        /** Item 3's text. */
        public val cedarNote: String

        /** Item 4's name; its text is blank, so the detail shows its empty state. */
        public val duneTitle: String

        /** Item 5's name. */
        public val emberTitle: String

        /** Item 5's text. */
        public val emberNote: String

        /** A longer text for the previews, long enough to wrap inside the card. */
        public val previewNote: String
    }
}

/** This module's texts in [language]. */
public fun demoDetailStrings(language: AppLanguage): DemoDetailStrings =
    language.pick(english = EnglishDemoDetailStrings, arabic = ArabicDemoDetailStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentDemoDetailStrings(): DemoDetailStrings = demoDetailStrings(LocalAppLanguage.current)
