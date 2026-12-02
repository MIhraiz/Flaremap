package com.raddware.flaremap.feature.demo.impl

import com.raddware.flaremap.feature.demo.api.DemoNavigation

/** Records every call, in order (NAV-02). No test uses it from C27 until C34 navigates again (plan, section 14). */
internal class FakeDemoNavigation : DemoNavigation {
    sealed interface Call {
        data object Back : Call
    }

    private val recorded = mutableListOf<Call>()

    val calls: List<Call> get() = recorded.toList()

    override fun back() {
        recorded += Call.Back
    }
}
