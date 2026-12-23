package com.raddware.flaremap.feature.treatments.impl

import com.raddware.flaremap.feature.treatments.api.TreatmentsNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Records every call, in order, and gives the open treatment that a test sets in [openTreatment] (NAV-02). */
internal class FakeTreatmentsNavigation : TreatmentsNavigation {
    /** The treatment whose editor the test has open, or `null`. */
    val openTreatment = MutableStateFlow<String?>(null)

    override val openTreatmentId: Flow<String?> = openTreatment

    sealed interface Call {
        data class OpenTreatment(val treatmentId: String) : Call

        data object AddTreatment : Call

        data class OpenAsNeeded(val treatmentId: String) : Call

        data class CloseAsNeeded(val opening: Int) : Call

        data object CloseTreatments : Call
    }

    private val recorded = mutableListOf<Call>()

    val calls: List<Call> get() = recorded.toList()

    override fun openTreatment(treatmentId: String) {
        recorded += Call.OpenTreatment(treatmentId)
    }

    override fun addTreatment() {
        recorded += Call.AddTreatment
    }

    override fun openAsNeeded(treatmentId: String) {
        recorded += Call.OpenAsNeeded(treatmentId)
    }

    override fun closeAsNeeded(opening: Int) {
        recorded += Call.CloseAsNeeded(opening)
    }

    override fun closeTreatments() {
        recorded += Call.CloseTreatments
    }
}
