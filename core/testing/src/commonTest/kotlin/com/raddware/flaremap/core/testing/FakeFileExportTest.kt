package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class FakeFileExportTest {
    private val file = ExportFile("export.zip") { write -> write(byteArrayOf(1, 2)) }

    @Test
    fun anAvailablePlatformAnswersTheGivenResultAndRecordsTheFile() = runTest {
        val export = FakeFileExport()
        export.nextResult = ExportResult.Cancelled

        val result = export.save(file)

        assertEquals(ExportResult.Cancelled, result)
        assertSame(file, export.requests.single())
    }

    @Test
    fun withoutExportItAnswersNotAvailableAndOpensNoDialog() = runTest {
        val export = FakeFileExport(isAvailable = false)

        val result = export.save(file)

        assertEquals(ExportResult.NotAvailable, result)
        assertEquals(emptyList(), export.requests)
    }
}
