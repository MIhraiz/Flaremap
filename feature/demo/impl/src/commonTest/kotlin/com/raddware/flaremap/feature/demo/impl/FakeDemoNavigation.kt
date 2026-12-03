package com.raddware.flaremap.feature.demo.impl

import com.raddware.flaremap.feature.demo.api.DemoNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart

/** Records every call, in order, and gives the open item that a test sets in [openItem] (NAV-02). */
internal class FakeDemoNavigation : DemoNavigation {
    /** The item whose detail the test has open, or `null`. */
    val openItem = MutableStateFlow<String?>(null)

    /** How many times the open item has been collected. */
    var openItemSubscriptions = 0
        private set

    override val openItemId: Flow<String?> = openItem.onStart { openItemSubscriptions++ }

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
