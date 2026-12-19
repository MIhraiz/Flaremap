package com.raddware.flaremap.feature.illnesses.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape

/** The texts of `feature:illnesses`: the Illnesses list, the templates, the illness editor and the metric
 * editor (ADR 0012, L10N-02). */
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

    /** The illness editor's texts (SPEC A2; design 04). */
    public val editor: Editor

    /** The metric editor's texts (SPEC A2). */
    public val metricEditor: MetricEditor

    /** Three sample illnesses, shown only in previews. */
    public interface Samples {
        public val eczema: String

        public val migraine: String

        public val asthma: String

        /** Metric names for the editor's previews. */
        public val itch: String

        public val redness: String

        public val sleep: String

        /** A count's unit. */
        public val puffs: String
    }

    /** The illness editor: its form, its metrics, its questions and its failures. */
    public interface Editor {
        /** The title for a new illness, from a template or blank. */
        public val newTitle: String

        /** The title for a saved illness. */
        public val editTitle: String

        /** The title for an archived illness, shown read-only (04-b4). */
        public val archivedTitle: String

        public val nameLabel: String

        public val colourLabel: String

        public val shapeLabel: String

        /** An accent's name, on its chip. */
        public fun accentName(accent: Accent): String

        /** An identity shape's name, beside its tile. */
        public fun shapeName(shape: IdentityShape): String

        /** The heading over the metrics. */
        public val metricsHeading: String

        /** The line where the metrics would be when there are none. */
        public val noMetrics: String

        /** A metric row's line: its type, with its unit and its direction where it has them (design 04). */
        public fun metricLine(type: MetricType, direction: MetricDirection, unit: String?): String

        /** The spoken name of a metric row's reorder handle, such as "Reorder Itch". */
        public fun reorder(metric: String): String

        /** The spoken name of a metric row's Required switch, such as "Itch required in check-in". */
        public fun requiredInCheckIn(metric: String): String

        public val addMetric: String

        /** The line on a good day (owner, 2026-12-18, S800): computed, never set. */
        public val goodDay: String

        /** The flare threshold row's title (owner, 2026-12-18, S801). */
        public val flareThreshold: String

        /** The flare threshold row's line, such as "Suggested at 7 or higher". */
        public fun suggestedAtOrHigher(level: Int): String

        public val save: String

        /** The Save button's label while the save runs. */
        public val saving: String

        public val archiveIllness: String

        /** The archive question's title, such as "Archive Eczema?". */
        public fun archiveTitle(name: String): String

        public val archiveBody: String

        public val archive: String

        public val cancel: String

        /** The line over an archived illness's read-only form. */
        public val archivedLine: String

        public val restore: String

        public val discardTitle: String

        public val discardBody: String

        public val keepEditing: String

        public val discard: String

        /** The banner's close button. */
        public val dismiss: String

        public val saveFailed: String

        public val nameMissing: String

        /** The banner when two of the illness's metrics have the name [name] (owner, 2026-12-19, S856). */
        public fun metricNameRepeated(name: String): String

        public val archiveFailed: String

        public val restoreFailed: String

        /** The banner when loading again failed while the form is shown. */
        public val illnessDidNotUpdate: String

        /** The editor's own failure: the illness, or its template, did not load. */
        public val illnessDidNotLoad: String

        /** The editor's own failure: the template it was opened with is no longer offered. */
        public val templateGone: String
    }

    /** The metric editor's texts (SPEC A2); it says the rest in [editor]'s words. */
    public interface MetricEditor {
        /** The title until the metric is loaded, when it is not known whether it is a new one. */
        public val loadingTitle: String

        public val newTitle: String

        public val editTitle: String

        /** Under the name when another metric of the illness has it (owner, 2026-12-19, S856). */
        public val nameTaken: String

        /** The heading over the eight types. */
        public val typeLabel: String

        /** The unit field of a count. */
        public val unitLabel: String

        /** The heading over which way is better. */
        public val inChartsLabel: String

        public val lowerIsBetter: String

        public val higherIsBetter: String

        public val requiredInCheckIn: String

        /** The line when the new type starts a new metric (owner, 2026-12-19, S852). */
        public val earlierEntriesKeepType: String

        /** The line when the new unit starts a new metric (owner, 2026-12-19, S852). */
        public val earlierEntriesKeepUnit: String

        public val removeMetric: String

        /** The remove question's title, such as "Remove Itch?" (owner, 2026-12-19, S851). */
        public fun removeTitle(name: String): String

        /** Under [removeTitle] for a saved metric only: one never saved has no entries (owner, 2026-12-19, S851). */
        public val removeBody: String

        public val remove: String

        public val discardBody: String

        /** The dialog when the illness editor's request is gone (owner, 2026-12-19, S855). */
        public val requestLostTitle: String

        public val requestLostBody: String

        public val ok: String
    }
}

/** This module's texts in [language]. */
public fun illnessesStrings(language: AppLanguage): IllnessesStrings =
    language.pick(english = EnglishIllnessesStrings, arabic = ArabicIllnessesStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentIllnessesStrings(): IllnessesStrings = illnessesStrings(LocalAppLanguage.current)
