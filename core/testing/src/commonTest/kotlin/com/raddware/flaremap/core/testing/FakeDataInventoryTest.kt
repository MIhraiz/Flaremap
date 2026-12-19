package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.inventory.DataCounts
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeDataInventoryTest {
    private val two = DataCounts(people = 2, illnesses = 3, checkIns = 4, meals = 5, sleep = 6, treatments = 7)

    @Test
    fun theCountsFollowTheOnesGiven() = runTest {
        val inventory = FakeDataInventory()

        inventory.counts = two

        assertEquals(Outcome.Success(two), inventory.observeCounts().first())
    }

    @Test
    fun aFailureIsEmittedOnceAndEndsTheFlow() = runTest {
        val inventory = FakeDataInventory(two)
        inventory.failure = AppError.Storage

        assertEquals(listOf(Outcome.Failure(AppError.Storage)), inventory.observeCounts().toList())

        inventory.failure = null
        assertEquals(Outcome.Success(two), inventory.observeCounts().first())
    }
}
