package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.feature.demodetail.api.DemoDetailNavigation

/** Records every call, in order (NAV-02). */
internal class FakeDemoDetailNavigation : DemoDetailNavigation {
    sealed interface Call {
        data object Back : Call
    }

    private val recorded = mutableListOf<Call>()

    val calls: List<Call> get() = recorded.toList()

    override fun back() {
        recorded += Call.Back
    }
}
