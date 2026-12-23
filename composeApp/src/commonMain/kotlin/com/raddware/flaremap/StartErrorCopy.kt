package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.CopyResult
import com.raddware.flaremap.core.data.opening.DataFileCopy
import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.FileExport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.koin.core.annotation.Single

/** "Save a copy": the data's files as one ZIP, where the user chooses (ADR 0015, decision 5). */
@Single
internal class StartErrorCopy(private val copies: DataFileCopy, private val files: FileExport) {
    /**
     * Saves the copy, and answers what there is to say of it, or `null`. A dialog that was given up from outside is a
     * copy that was not written.
     */
    suspend fun save(): StartErrorNotice? = try {
        val copy = copies.copy { file ->
            StartErrorNotice.CopySaved(file.name) to files.save(ExportFile(file.name, writeTo = file.writeTo))
        }
        when (copy) {
            CopyResult.DataOpened -> null

            CopyResult.Unreadable -> StartErrorNotice.CopyNotRead

            is CopyResult.Asked -> {
                val (saved, result) = copy.answer
                val failed = if (copy.sourceFailed) StartErrorNotice.CopyNotRead else StartErrorNotice.CopyNotWritten
                when (result) {
                    ExportResult.Saved -> saved
                    ExportResult.Cancelled -> null
                    ExportResult.NotSaved, ExportResult.NotAvailable -> failed
                }
            }
        }
    } catch (_: CancellationException) {
        currentCoroutineContext().ensureActive()
        StartErrorNotice.CopyNotWritten
    }
}
