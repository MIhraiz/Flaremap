package com.raddware.flaremap.feature.demo.impl

import com.raddware.flaremap.feature.demo.api.DemoNavigation

/** Records every call, in order (NAV-02). */
internal class FakeDemoNavigation : DemoNavigation {
    sealed interface Call {
        data class OpenDetail(val itemId: String) : Call

        data object Back : Call
    }

    private val recorded = mutableListOf<Call>()

    val calls: List<Call> get() = recorded.toList()

    override fun openDetail(itemId: String) {
        recorded += Call.OpenDetail(itemId)
    }

    override fun back() {
        recorded += Call.Back
    }
}
