package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.FileExport

/**
 * [FileExport] for tests. Where export is available, [save] answers [nextResult] and records the file; otherwise it
 * answers [ExportResult.NotAvailable]. Not thread-safe.
 */
public class FakeFileExport(override val isAvailable: Boolean = true) : FileExport {
    private val recorded = mutableListOf<ExportFile>()

    /** What the user does in the next dialog. */
    public var nextResult: ExportResult = ExportResult.Saved

    /** Runs while a dialog is open, before it answers: a test waits or throws here. */
    public var whileOpen: suspend () -> Unit = {}

    /** The file of every dialog opened so far, oldest first. */
    public val requests: List<ExportFile> get() = recorded.toList()

    override suspend fun save(file: ExportFile): ExportResult {
        if (!isAvailable) return ExportResult.NotAvailable
        recorded += file
        whileOpen()
        return nextResult
    }
}
