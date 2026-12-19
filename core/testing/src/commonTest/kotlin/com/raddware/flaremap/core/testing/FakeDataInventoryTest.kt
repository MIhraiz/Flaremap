package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.inventory.DataCounts
import com.raddware.flaremap.core.data.inventory.ExportProgress
import com.raddware.flaremap.core.data.inventory.ExportedFile
import com.raddware.flaremap.core.localization.AppLanguage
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

    @Test
    fun anExportGivesTheFilesAndTellsItsProgress() = runTest {
        val inventory = FakeDataInventory()
        val files = listOf(ExportedFile("a.json", "application/json", byteArrayOf(1)))
        val progress = mutableListOf<ExportProgress>()
        inventory.files = files

        assertEquals(Outcome.Success(files), inventory.export(AppLanguage.Arabic) { progress += it })
        assertEquals(listOf(ExportProgress(1, 2), ExportProgress(2, 2)), progress)

        inventory.failure = AppError.Storage
        assertEquals(Outcome.Failure(AppError.Storage), inventory.export(AppLanguage.English))
        assertEquals(listOf(AppLanguage.Arabic, AppLanguage.English), inventory.exports)
    }
}
