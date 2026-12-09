package com.raddware.flaremap.core.data.sleep

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SleepStorageFailureTest {
    private val storage = Outcome.Failure(AppError.Storage)

    private fun TestScope.sleep(failure: () -> Nothing) = RoomSleepRepository(
        FailingSleepDao(failure),
        FailingPersonSettingDao(failure),
        SequentialIdGenerator("s"),
        TestClock(utc(TODAY, 12)),
        applicationScope(),
    )

    @Test
    fun aStorageFailureIsAStorageError() = runTest {
        val sleep = sleep { sqliteFailure() }
        val nap = NapDetails(utc(TODAY, 9), 20, "UTC")

        assertEquals(storage, sleep.createNight("p1", night(TODAY)))
        assertEquals(storage, sleep.updateNight("n1", night(TODAY)))
        assertEquals(storage, sleep.deleteNight("n1"))
        assertEquals(storage, sleep.createNap("p1", nap))
        assertEquals(storage, sleep.updateNap("a1", nap))
        assertEquals(storage, sleep.deleteNap("a1"))
        assertEquals(storage, sleep.prefill("p1", TODAY))
        assertEquals(listOf<Outcome<List<Night>>>(storage), sleep.observeNights("p1", 0, TODAY).toList())
        assertEquals(listOf<Outcome<List<Nap>>>(storage), sleep.observeNaps("p1", 0, TODAY).toList())

        val workDays = RoomWorkDaysRepository(FailingPersonSettingDao { sqliteFailure() }, applicationScope())
        assertEquals(storage, workDays.set("p1", WEEKDAYS))
        assertEquals(listOf<Outcome<Set<Weekday>?>>(storage), workDays.observe("p1").toList())
    }

    @Test
    fun anythingElseIsNotCaught() = runTest {
        val sleep = sleep { error("a bug") }

        assertFailsWith<IllegalStateException> { sleep.createNight("p1", night(TODAY)) }
        assertFailsWith<IllegalStateException> { sleep.prefill("p1", TODAY) }
    }
}
