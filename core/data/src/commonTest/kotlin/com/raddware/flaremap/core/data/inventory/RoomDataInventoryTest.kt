package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.foreground
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RoomDataInventoryTest {
    private val filled =
        DataCounts(people = 2, illnesses = 2, checkIns = 3, meals = 2, sleep = 2, treatments = 2)

    @Test
    fun theCountsCoverEveryoneAndCountEachRecordOnce() = withDatabase { database ->
        val inventory = RoomDataInventory(database.dataInventoryDao())
        assertEquals(DataCounts(0, 0, 0, 0, 0, 0), inventory.observeCounts().first().value())

        database.fillEveryTable()

        // One sheet and two tracker entries on their own, without the entries of the sheet and of the meal.
        assertEquals(filled, inventory.observeCounts().first().value())
    }

    @Test
    fun theCountsFollowAChange() = withDatabase { database ->
        database.fillEveryTable()
        val seen = mutableListOf<DataCounts>()
        val collecting = foreground().launch {
            RoomDataInventory(database.dataInventoryDao()).observeCounts().collect { seen += it.value() }
        }
        advanceUntilIdle()

        database.execute("DELETE FROM nap")
        advanceUntilIdle()
        database.execute("DELETE FROM tracker_entry WHERE id = 'k3'")
        advanceUntilIdle()
        collecting.cancel()

        assertEquals(filled, seen.first())
        assertEquals(filled.copy(sleep = 1, checkIns = 2), seen.last())
    }

    @Test
    fun aStorageFailureIsEmittedOnceAndEndsTheFlow() = runTest {
        val inventory = RoomDataInventory(FailingInventoryDao { sqliteFailure() })

        assertEquals(listOf(Outcome.Failure(AppError.Storage)), inventory.observeCounts().toList())
    }

    @Test
    fun aFailureOtherThanSqliteIsNotCaught() = runTest {
        val inventory = RoomDataInventory(FailingInventoryDao { throw IllegalStateException("not storage") })

        assertFailsWith<IllegalStateException> { inventory.observeCounts().first() }
    }
}

private class FailingInventoryDao(private val failure: () -> Nothing) : DataInventoryDao {
    override fun observeCounts(): Flow<DataCountsRow> = flow { failure() }
}
