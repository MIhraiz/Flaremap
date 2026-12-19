package com.raddware.flaremap.feature.illnesses.impl

import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape

/** [IllnessesStrings] in English. */
internal object EnglishIllnessesStrings : IllnessesStrings, IllnessesStrings.Samples, IllnessesStrings.Editor {
    override val title: String = "Illnesses"
    override val addIllness: String = "Add illness"
    override val archived: String = "Archived"
    override val today: String = "Today"
    override val noEntryYet: String = "No entry yet"
    override val noValue: String = "–"
    override val noValueSpoken: String = "No value"

    override fun band(lower: Int, upper: Int): String = "$lower–$upper"

    override fun bandSpoken(lower: Int, upper: Int): String = "$lower to $upper"

    override val empty: String = "No illnesses yet"
    override val updating: String = "Updating"
    override val pickAnIllness: String = "Pick an illness"
    override val didNotLoad: String = "Illnesses did not load"
    override val templatesDidNotLoad: String = "Templates did not load"
    override val templatesDidNotUpdate: String = "Templates did not update"
    override val blank: String = "Blank"

    override fun metricNames(names: List<String>): String = names.joinToString(", ")

    override val tryAgain: String = "Try again"
    override val didNotUpdate: String = "Illnesses did not update"
    override val illnessRemoved: String = "This illness was removed"
    override val reload: String = "Reload"
    override val dayChangedTitle: String = "A new day"
    override val dayChangedBody: String = "It is a new day, so the list now shows today's values."
    override val dayChangedOk: String = "OK"
    override val close: String = "Close"
    override val samples: IllnessesStrings.Samples = this
    override val eczema: String = "Eczema"
    override val migraine: String = "Migraine"
    override val asthma: String = "Asthma"
    override val itch: String = "Itch"
    override val redness: String = "Redness"
    override val sleep: String = "Sleep"
    override val puffs: String = "puffs"

    override val metricEditor: IllnessesStrings.MetricEditor = EnglishMetricEditorStrings
    override val editor: IllnessesStrings.Editor = this
    override val newTitle: String = "New illness"
    override val editTitle: String = "Edit illness"
    override val archivedTitle: String = "Archived illness"
    override val nameLabel: String = "Name"
    override val colourLabel: String = "Colour"
    override val shapeLabel: String = "Shape"

    override fun accentName(accent: Accent): String = when (accent) {
        Accent.Terracotta -> "Terracotta"
        Accent.Olive -> "Olive"
        Accent.Violet -> "Violet"
        Accent.Blue -> "Blue"
        Accent.Rose -> "Rose"
        Accent.Mustard -> "Mustard"
        Accent.SeaGreen -> "Sea green"
    }

    override fun shapeName(shape: IdentityShape): String = when (shape) {
        IdentityShape.Square -> "Square"
        IdentityShape.Arch -> "Arch"
        IdentityShape.Pill -> "Pill"
        IdentityShape.Diamond -> "Diamond"
    }

    override val metricsHeading: String = "Metrics"
    override val noMetrics: String = "No metrics yet. Add one to track it in check-in."

    override fun metricLine(type: MetricType, direction: MetricDirection, unit: String?): String {
        val kind = when (type) {
            MetricType.Scale -> "Scale 0 to 10"
            MetricType.YesNo -> "Yes or no"
            MetricType.Count -> if (unit == null) "Count" else "Count in ${isolate(unit)}"
            MetricType.Duration -> "Duration"
            MetricType.Bristol -> "Bristol scale"
            MetricType.BodyArea -> "Body area"
            MetricType.Photo -> "Photo"
            MetricType.Note -> "Note"
        }
        return when (direction) {
            MetricDirection.Lower -> "$kind · lower is better"
            MetricDirection.Higher -> "$kind · higher is better"
            MetricDirection.None -> kind
        }
    }

    override fun reorder(metric: String): String = "Reorder ${isolate(metric)}"

    override fun requiredInCheckIn(metric: String): String = "${isolate(metric)} required in check-in"

    override val addMetric: String = "Add metric"
    override val goodDay: String = "A good day is below your usual."
    override val flareThreshold: String = "Flare threshold"

    override fun suggestedAtOrHigher(level: Int): String = "Suggested at $level or higher"

    override val save: String = "Save"
    override val saving: String = "Saving"
    override val archiveIllness: String = "Archive illness"

    override fun archiveTitle(name: String): String = "Archive ${isolate(name)}?"

    override val archiveBody: String =
        "It leaves the list and check-in. Its entries stay, and you can restore it from Archived."
    override val archive: String = "Archive"
    override val cancel: String = "Cancel"
    override val archivedLine: String = "This illness is archived. Restore it to change it or log it."
    override val restore: String = "Restore"
    override val discardTitle: String = "Discard changes?"
    override val discardBody: String = "Your changes to this illness won't be saved."
    override val keepEditing: String = "Keep editing"
    override val discard: String = "Discard"
    override val dismiss: String = "Dismiss"
    override val saveFailed: String = "Couldn't save, but your changes are still here."
    override val nameMissing: String = "Enter a name."

    override fun metricNameRepeated(name: String): String = "Two metrics are named ${isolate(name)}. Rename one."

    override val archiveFailed: String = "Couldn't archive this illness."
    override val restoreFailed: String = "Couldn't restore this illness."
    override val illnessDidNotUpdate: String = "This illness did not update"
    override val illnessDidNotLoad: String = "Couldn't load illness"
    override val templateGone: String = "This template is no longer offered"
}
