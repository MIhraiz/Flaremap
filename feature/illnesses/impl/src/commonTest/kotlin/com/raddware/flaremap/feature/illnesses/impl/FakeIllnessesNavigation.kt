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
    }

    private val recorded = mutableListOf<Call>()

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
}
