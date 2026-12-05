package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class FakeFileExportTest {
    private val file = ExportFile("export.json", "application/json", byteArrayOf(1, 2))

    @Test
    fun anAvailablePlatformAnswersTheGivenResultAndRecordsTheFiles() = runTest {
        val export = FakeFileExport()
        export.nextResult = ExportResult.Cancelled

        val result = export.save(listOf(file))

        assertEquals(ExportResult.Cancelled, result)
        assertSame(file, export.requests.single().single())
    }

    @Test
    fun withoutExportItAnswersNotAvailableAndOpensNoDialog() = runTest {
        val export = FakeFileExport(isAvailable = false)

        val result = export.save(listOf(file))

        assertEquals(ExportResult.NotAvailable, result)
        assertEquals(emptyList(), export.requests)
    }
}
