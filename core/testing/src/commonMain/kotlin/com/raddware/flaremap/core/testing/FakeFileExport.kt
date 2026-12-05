package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.FileExport

/**
 * [FileExport] for tests. Where export is available, [save] answers [nextResult] and records the files; otherwise it
 * answers [ExportResult.NotAvailable]. Not thread-safe.
 */
public class FakeFileExport(override val isAvailable: Boolean = true) : FileExport {
    private val recorded = mutableListOf<List<ExportFile>>()

    /** What the user does in the next dialog. */
    public var nextResult: ExportResult = ExportResult.Saved

    /** The files of every dialog opened so far, oldest first. */
    public val requests: List<List<ExportFile>> get() = recorded.toList()

    override suspend fun save(files: List<ExportFile>): ExportResult {
        if (!isAvailable) return ExportResult.NotAvailable
        recorded += files.toList()
        return nextResult
    }
}
