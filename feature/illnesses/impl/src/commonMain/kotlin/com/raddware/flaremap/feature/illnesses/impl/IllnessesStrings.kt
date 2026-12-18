package com.raddware.flaremap.feature.illnesses.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/** The texts of `feature:illnesses`: the Illnesses list (ADR 0012, L10N-02). */
public interface IllnessesStrings {
    /** The top bar's title. */
    public val title: String

    /** The action that starts adding an illness, in the list and in the empty state. */
    public val addIllness: String

    /** The heading over the archived illnesses (04-b4). */
    public val archived: String

    /** An illness's line when it has an entry today. */
    public val today: String

    /** An illness's line when it has no entry today. */
    public val noEntryYet: String

    /** The value shown when there is none today: a dash. */
    public val noValue: String

    /** How a screen reader says [noValue]. */
    public val noValueSpoken: String

    /** A band entry as shown, such as "7–8" (11-b1). */
    public fun band(lower: Int, upper: Int): String

    /** How a screen reader says a band entry, such as "7 to 8". */
    public fun bandSpoken(lower: Int, upper: Int): String

    /** The empty list's line. */
    public val empty: String

    /** The updating pill's label while a refresh runs. */
    public val updating: String

    /** The detail pane's line beside the list while no illness is open. */
    public val pickAnIllness: String

    /** The list's own failure: nothing could be shown. */
    public val didNotLoad: String

    /** The templates screen's own failure: no template could be shown. */
    public val templatesDidNotLoad: String

    /** The toast when loading the templates again failed while they are shown. */
    public val templatesDidNotUpdate: String

    /** The templates screen's last row: an illness with no template and no metrics. */
    public val blank: String

    /** A template's metric names, in order, as the one supporting line under its row; the language joins them. */
    public fun metricNames(names: List<String>): String

    /** The failure's action, and the refresh toast's: loads again. */
    public val tryAgain: String

    /** The toast when loading again failed while illnesses are shown. */
    public val didNotUpdate: String

    /** The toast when a tapped illness is no longer in the list. */
    public val illnessRemoved: String

    /** That toast's action: loads the list again. */
    public val reload: String

    /** The day-changed dialog's title. */
    public val dayChangedTitle: String

    /** The day-changed dialog's text. */
    public val dayChangedBody: String

    /** The day-changed dialog's button, which closes it. */
    public val dayChangedOk: String

    /** The name of the dialog's Close button. */
    public val close: String

    /** Illness names for the previews (L10N-03). */
    public val samples: Samples

    /** Three sample illnesses, shown only in previews. */
    public interface Samples {
        public val eczema: String

        public val migraine: String

        public val asthma: String
    }
}

/** This module's texts in [language]. */
public fun illnessesStrings(language: AppLanguage): IllnessesStrings =
    language.pick(english = EnglishIllnessesStrings, arabic = ArabicIllnessesStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentIllnessesStrings(): IllnessesStrings = illnessesStrings(LocalAppLanguage.current)
