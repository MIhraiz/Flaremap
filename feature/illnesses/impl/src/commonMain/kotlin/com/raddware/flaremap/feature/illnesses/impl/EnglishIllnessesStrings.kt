package com.raddware.flaremap.feature.illnesses.impl

/** [IllnessesStrings] in English. */
internal object EnglishIllnessesStrings : IllnessesStrings, IllnessesStrings.Samples {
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
}
