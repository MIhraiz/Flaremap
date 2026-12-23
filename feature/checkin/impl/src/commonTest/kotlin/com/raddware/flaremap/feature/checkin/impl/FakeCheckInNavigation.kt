package com.raddware.flaremap.feature.checkin.impl

import com.raddware.flaremap.feature.checkin.api.CheckInNavigation

/** Records every call, in order (NAV-02). */
internal class FakeCheckInNavigation : CheckInNavigation {
    sealed interface Call {
        data object AddIllness : Call

        data class CloseCheckIn(val opening: Int) : Call
    }

    private val recorded = mutableListOf<Call>()

    val calls: List<Call> get() = recorded.toList()

    override fun addIllness() {
        recorded += Call.AddIllness
    }

    override fun closeCheckIn(opening: Int) {
        recorded += Call.CloseCheckIn(opening)
    }
}
