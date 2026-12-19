package com.raddware.flaremap.feature.today.impl

import com.raddware.flaremap.feature.today.api.TodayNavigation

/** Records every call, in order (NAV-02). */
internal class FakeTodayNavigation : TodayNavigation {
    enum class Call { OpenPersonSwitcher, OpenSettings }

    private val recorded = mutableListOf<Call>()

    val calls: List<Call> get() = recorded.toList()

    override fun openPersonSwitcher() {
        recorded += Call.OpenPersonSwitcher
    }

    override fun openSettings() {
        recorded += Call.OpenSettings
    }
}
