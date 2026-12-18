package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class FakeShowEveryoneTest {
    private val people = FakePersonRepository()
    private val settings = FakeSettingsStore()
    private val showEveryone = FakeShowEveryone(people, settings)

    private suspend fun hideAlex() {
        people.create(PersonDetails("Sam", Accent.Rose, IdentityShape.Arch, Relation.Me))
        val alex = people.create(PersonDetails("Alex", Accent.Blue, IdentityShape.Pill, Relation.CaredFor))
        people.setHidden(assertIs<Outcome.Success<Person>>(alex).value.id, hidden = true)
    }

    @Test
    fun everyoneIsShownAndTheSettingIsStored() = runTest {
        hideAlex()

        assertEquals(Outcome.Success(Unit), showEveryone.andStore(SettingKey.LockOn, "off"))

        assertEquals(listOf(false, false), people.people.map { it.hidden })
        assertEquals(listOf(SettingKey.LockOn to "off"), settings.writes)
    }

    @Test
    fun anyFailureChangesNothing() = runTest {
        hideAlex()
        val failures = listOf(
            { showEveryone.failure = AppError.Storage },
            { people.failure = AppError.Storage },
            { settings.writeFailure = AppError.Storage },
        )
        for ((index, fail) in failures.withIndex()) {
            fail()

            assertEquals(Outcome.Failure(AppError.Storage), showEveryone.andStore(SettingKey.LockOn, "off"), "$index")

            showEveryone.failure = null
            people.failure = null
            settings.writeFailure = null
            assertEquals(listOf(false, true), people.people.map { it.hidden }, "$index")
            assertEquals(emptyList(), settings.writes, "$index")
        }
    }
}
