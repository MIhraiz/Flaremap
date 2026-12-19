package com.raddware.flaremap.feature.illnesses.impl

import com.raddware.flaremap.core.localization.isolate

/** [IllnessesStrings.MetricEditor] in English. */
internal object EnglishMetricEditorStrings : IllnessesStrings.MetricEditor {
    override val loadingTitle: String = "Metric"
    override val newTitle: String = "New metric"
    override val editTitle: String = "Edit metric"
    override val nameTaken: String = "Another metric has this name."
    override val typeLabel: String = "Type"
    override val unitLabel: String = "Unit"
    override val inChartsLabel: String = "In charts"
    override val lowerIsBetter: String = "Lower is better"
    override val higherIsBetter: String = "Higher is better"
    override val requiredInCheckIn: String = "Required in check-in"
    override val earlierEntriesKeepType: String = "Earlier entries keep the type they were logged with."
    override val earlierEntriesKeepUnit: String = "Earlier entries keep the unit they were logged with."
    override val removeMetric: String = "Remove metric"

    override fun removeTitle(name: String): String = "Remove ${isolate(name)}?"

    override val removeBody: String = "Its entries stay."
    override val remove: String = "Remove"
    override val discardBody: String = "Your changes to this metric won't be saved."
    override val requestLostTitle: String = "This metric can't be edited now"
    override val requestLostBody: String = "Open it again from the illness."
    override val ok: String = "OK"
}
