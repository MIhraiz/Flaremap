package com.raddware.flaremap.feature.illnesses.impl

import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart

/** Records every call, in order, and gives the open illness that a test sets in [openIllness] (NAV-02). */
internal class FakeIllnessesNavigation : IllnessesNavigation {
    /** The illness whose detail the test has open, or `null`. */
    val openIllness = MutableStateFlow<String?>(null)

    /** How many times the open illness has been collected. */
    var openIllnessSubscriptions = 0
        private set

    override val openIllnessId: Flow<String?> = openIllness.onStart { openIllnessSubscriptions++ }

    sealed interface Call {
        data class OpenIllness(val illnessId: String) : Call

        data class OpenArchived(val illnessId: String) : Call

        data object AddIllness : Call

        data class AddIllnessFromTemplate(val templateKey: String) : Call

        data object AddBlankIllness : Call

        data object CloseTemplates : Call

        data class OpenMetric(val requestKey: String) : Call

        data object CloseMetric : Call

        data class OpenThreshold(val illnessId: String) : Call

        data class CloseEditor(val afterAdding: Boolean) : Call
    }

    private val recorded = mutableListOf<Call>()

    /** The number of each illness editor that closed, in order: an editor names its own (NAV-06). */
    val closedEditors = mutableListOf<Int>()

    /** The request of each metric editor that closed, in order. */
    val closedMetrics = mutableListOf<String>()

    val calls: List<Call> get() = recorded.toList()

    override fun openIllness(illnessId: String) {
        recorded += Call.OpenIllness(illnessId)
    }

    override fun openArchived(illnessId: String) {
        recorded += Call.OpenArchived(illnessId)
    }

    override fun addIllness() {
        recorded += Call.AddIllness
    }

    override fun addIllnessFromTemplate(templateKey: String) {
        recorded += Call.AddIllnessFromTemplate(templateKey)
    }

    override fun addBlankIllness() {
        recorded += Call.AddBlankIllness
    }

    override fun closeTemplates() {
        recorded += Call.CloseTemplates
    }

    override fun openMetric(requestKey: String) {
        recorded += Call.OpenMetric(requestKey)
    }

    override fun closeMetric(requestKey: String) {
        closedMetrics += requestKey
        recorded += Call.CloseMetric
    }

    override fun openThreshold(illnessId: String) {
        recorded += Call.OpenThreshold(illnessId)
    }

    override fun closeEditor(opening: Int, afterAdding: Boolean) {
        closedEditors += opening
        recorded += Call.CloseEditor(afterAdding)
    }
}
