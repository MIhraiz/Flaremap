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

    /** The hook runs once the dialog is open and before it answers, and not where no dialog opens. */
    @Test
    fun theHookRunsWhileTheDialogIsOpen() = runTest {
        val export = FakeFileExport()
        val opened = mutableListOf<Int>()
        export.whileOpen = {
            opened += export.requests.size
            export.nextResult = ExportResult.NotSaved
        }

        assertEquals(ExportResult.NotSaved, export.save(file))
        assertEquals(listOf(1), opened)
    }

    @Test
    fun withoutExportItAnswersNotAvailableAndOpensNoDialog() = runTest {
        val export = FakeFileExport(isAvailable = false)

        val result = export.save(file)

        assertEquals(ExportResult.NotAvailable, result)
        assertEquals(emptyList(), export.requests)
    }
}
