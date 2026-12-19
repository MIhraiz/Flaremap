package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeEveningTimeRepositoryTest {
    private val people = FakePersonRepository(SequentialIdGenerator("p"))
    private val evening = FakeEveningTimeRepository(people)

    private suspend fun addSam() = people.create(PersonDetails("Sam", Accent.Rose, IdentityShape.Arch, Relation.Me))

    @Test
    fun theTimeIsSetAndRemovedPerPerson() = runTest {
        addSam()
        assertEquals(Outcome.Success(null), evening.observe("p1").first())

        assertEquals(Outcome.Success(Unit), evening.set("p1", 1200))
        assertEquals(Outcome.Success(1200), evening.observe("p1").first())
        assertEquals(mapOf("p1" to 1200), evening.minutes)

        assertEquals(Outcome.Success(Unit), evening.set("p1", null))
        assertEquals(Outcome.Success(null), evening.observe("p1").first())
        assertEquals(emptyMap(), evening.minutes)
    }

    @Test
    fun theRulesAndFailuresAreTheRealOnesAndStoreNothing() = runTest {
        addSam()

        assertEquals(Outcome.Failure(AppError.Invalid), evening.set("p1", 1440))
        assertEquals(Outcome.Failure(AppError.NotFound), evening.set("p2", 1200))
        evening.failure = AppError.Storage
        assertEquals(Outcome.Failure(AppError.Storage), evening.set("p1", 1200))
        assertEquals(listOf<Outcome<Int?>>(Outcome.Failure(AppError.Storage)), evening.observe("p1").toList())

        assertEquals(emptyMap(), evening.minutes)
    }
}
