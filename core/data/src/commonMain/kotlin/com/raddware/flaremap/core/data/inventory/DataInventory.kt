package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.Flow

/**
 * What the app has stored on this device, for "What is stored" (SPEC I3). It covers everyone, hidden people included
 * (owner, 2026-12-19), so it is a named exception to DATA-04. A storage failure is `AppError.Storage` (ARCH-03).
 */
public interface DataInventory {
    /**
     * How many records of each kind there are, then each change. A storage failure is emitted once and the flow then
     * completes; collect it again to retry.
     */
    public fun observeCounts(): Flow<Outcome<DataCounts>>

    /**
     * Everything stored, as one ZIP file (S898), all as of one moment: a JSON file with every row of every table, then
     * a CSV file per category for a spreadsheet (S875). The CSV files are in [language]. The local log and the crash
     * record are not in it.
     *
     * Once asked it runs to its end, also when the caller leaves (MVI-11).
     *
     * @param onProgress told how far the reading is, from the thread that reads; it must not block.
     */
    public suspend fun export(language: AppLanguage, onProgress: (ExportProgress) -> Unit = {}): Outcome<ExportedFile>
}

/**
 * The number of records of each kind, for everyone on the device, each record counted once (S877).
 *
 * @param illnesses archived ones included.
 * @param checkIns the saved sheets and the tracker entries logged on their own; an entry logged with a sheet or a meal
 *   belongs to that record.
 * @param sleep nights and naps.
 * @param treatments treatments, not their doses.
 */
public data class DataCounts(
    val people: Int,
    val illnesses: Int,
    val checkIns: Int,
    val meals: Int,
    val sleep: Int,
    val treatments: Int,
)

/** [done] of [total] stored rows read. */
public data class ExportProgress(val done: Int, val total: Int)

/**
 * An export, ready to be saved under [name].
 *
 * @param writeTo hands the file's bytes, in order and in pieces, to the function it is given. It blocks, so it is not
 *   for the main thread, and each call writes the file from its start. It throws an [ExportTooLargeException] when the
 *   file would be larger than a ZIP can be, which may be after its first pieces; whoever saves it maps that to a
 *   result.
 */
public class ExportedFile(
    public val name: String,
    public val mimeType: String,
    public val writeTo: (write: (ByteArray) -> Unit) -> Unit,
)

/** The export is larger than its file format can hold: 4 GiB, or 65,535 files (S940). */
public class ExportTooLargeException(message: String) : Exception(message)
