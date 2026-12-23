package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Processor's back against [PersonEditorBackTable], the table the screen's interceptor is tested against too. */
class PersonEditorBackTableTest {
    private val closed = listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.CloseEditor)

    /** The Processor decides every back by `backAction`, the function the screen's interceptor is enabled by. */
    @Test
    fun eachBackOfTheTableLeavesAsksOrWaitsAsTheSharedFunctionSays() = runTest {
        for (row in PersonEditorBackTable.rows) {
            val navigation = FakePeopleNavigation()
            val route = PersonEditorRoute(row.state.personId)
            val processor = PersonEditorProcessor(route, FakePersonRepository(), navigation)

            val outputs = mutableListOf<Output<PersonEditorPartial, Nothing>>()
            processor.process(PersonEditorIntent.Back(row.pendingInput)) { row.state }.collect { outputs += it }

            val did = when {
                navigation.calls == closed -> PersonEditorBack.Leave

                outputs == listOf(Output.Partial(PersonEditorPartial.Asked(PersonEditorConfirm.DiscardChanges))) ->
                    PersonEditorBack.Ask

                outputs.isEmpty() && navigation.calls.isEmpty() -> PersonEditorBack.Wait

                else -> null
            }
            assertEquals(row.expected, did, "$row")
            assertEquals(row.expected, row.state.backAction(row.pendingInput), "$row")
        }
    }
}
