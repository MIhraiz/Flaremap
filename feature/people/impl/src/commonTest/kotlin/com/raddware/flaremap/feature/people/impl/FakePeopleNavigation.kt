package com.raddware.flaremap.feature.people.impl

import com.raddware.flaremap.feature.people.api.PeopleNavigation

/** Records every call, in order (NAV-02). */
internal class FakePeopleNavigation : PeopleNavigation {
    sealed interface Call {
        data class OpenPerson(val personId: String) : Call

        data object AddPerson : Call

        data object CloseEditor : Call

        data object Back : Call

        data object AddPersonFromSwitcher : Call

        data object CloseSwitcher : Call
    }

    private val recorded = mutableListOf<Call>()

    val calls: List<Call> get() = recorded.toList()

    /** Forgets every call, for a test that goes round a loop. */
    fun clear() {
        recorded.clear()
    }

    override fun openPerson(personId: String) {
        recorded += Call.OpenPerson(personId)
    }

    override fun addPerson() {
        recorded += Call.AddPerson
    }

    override fun closeEditor() {
        recorded += Call.CloseEditor
    }

    override fun back() {
        recorded += Call.Back
    }

    override fun addPersonFromSwitcher() {
        recorded += Call.AddPersonFromSwitcher
    }

    override fun closeSwitcher() {
        recorded += Call.CloseSwitcher
    }
}
