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
    fun anExportGivesTheFileAndTellsItsProgress() = runTest {
        val inventory = FakeDataInventory()
        val file = ExportedFile("a.zip") {}
        val progress = mutableListOf<ExportProgress>()
        inventory.file = file

        assertEquals(Outcome.Success(file), inventory.export(AppLanguage.Arabic) { progress += it })
        assertEquals(listOf(ExportProgress(1, 2), ExportProgress(2, 2)), progress)

        inventory.failure = AppError.Storage
        assertEquals(Outcome.Failure(AppError.Storage), inventory.export(AppLanguage.English))
        assertEquals(listOf(AppLanguage.Arabic, AppLanguage.English), inventory.exports)
    }

    /** The hook runs once the progress was told and before the answer. */
    @Test
    fun theHookRunsWhileTheExportReads() = runTest {
        val inventory = FakeDataInventory()
        val late = ExportedFile("late.zip") {}
        var told = 0
        var toldAtHook = 0
        inventory.whileReading = {
            toldAtHook = told
            inventory.file = late
        }

        assertEquals(Outcome.Success(late), inventory.export(AppLanguage.English) { told++ })
        assertEquals(2, toldAtHook)
    }
}
