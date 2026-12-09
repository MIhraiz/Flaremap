package com.raddware.flaremap.core.data.treatments

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.data.sleep.TODAY
import com.raddware.flaremap.core.data.sleep.utc
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TreatmentStorageFailureTest {
    private val storage = Outcome.Failure(AppError.Storage)

    private fun TestScope.treatments(failure: () -> Nothing) = RoomTreatmentRepository(
        FailingTreatmentDao(failure),
        SequentialIdGenerator("t"),
        TestClock(utc(TODAY, 12)),
        applicationScope(),
    )

    @Test
    fun aStorageFailureIsAStorageError() = runTest {
        val repository = treatments { sqliteFailure() }

        assertEquals(storage, repository.create("p1", cream()))
        assertEquals(storage, repository.update("t1", cream()))
        assertEquals(storage, repository.delete("t1"))
        assertEquals(storage, repository.doseCount("t1"))
        assertEquals(storage, repository.mark("t1", TODAY, MORNING, DoseStatus.Taken, "UTC"))
        assertEquals(storage, repository.logAsNeeded("t1", utc(TODAY, 9), "UTC", null))
        assertEquals(storage, repository.deleteDose("d1"))
        assertEquals(storage, repository.isMarked("t1", TODAY, MORNING))
        assertEquals(storage, repository.next("p1", "UTC"))
        assertEquals(listOf<Outcome<List<Treatment>>>(storage), repository.observe("p1").toList())
        assertEquals(listOf<Outcome<List<Dose>>>(storage), repository.observeDoses("p1", 0, TODAY).toList())
    }

    @Test
    fun anythingElseIsNotCaught() = runTest {
        val repository = treatments { error("a bug") }

        assertFailsWith<IllegalStateException> { repository.create("p1", cream()) }
        assertFailsWith<IllegalStateException> { repository.next("p1", "UTC") }
    }
}
