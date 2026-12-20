package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.inventory.DataCounts
import com.raddware.flaremap.core.data.inventory.DataInventory
import com.raddware.flaremap.core.data.inventory.ExportProgress
import com.raddware.flaremap.core.data.inventory.ExportedFile
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * A [DataInventory] for tests that holds the [counts] it is given and follows their changes. An export gives [file]
 * and tells the progress as two steps.
 */
public class FakeDataInventory(counts: DataCounts = DataCounts(0, 0, 0, 0, 0, 0)) : DataInventory {
    private val stored = MutableStateFlow(counts)

    /** The counts every collector of [observeCounts] gets. */
    public var counts: DataCounts by stored::value

    /** What [export] returns. */
    public var file: ExportedFile = ExportedFile("flaremap.zip") { write -> write(byteArrayOf(1)) }

    /** The language of each [export], in order. */
    public val exports: List<AppLanguage> get() = languages.toList()

    private val languages = mutableListOf<AppLanguage>()

    /** Runs once an [export] has told its progress and before it answers: a test waits or throws here. */
    public var whileReading: suspend () -> Unit = {}

    /** Makes every later call fail with this error until set back to `null`; a flow emits it once and completes. */
    public var failure: AppError? = null

    override fun observeCounts(): Flow<Outcome<DataCounts>> = flow {
        when (val error = failure) {
            null -> stored.map { Outcome.Success(it) }.collect { emit(it) }
            else -> emit(Outcome.Failure(error))
        }
    }

    override suspend fun export(language: AppLanguage, onProgress: (ExportProgress) -> Unit): Outcome<ExportedFile> {
        languages += language
        failure?.let { return Outcome.Failure(it) }
        onProgress(ExportProgress(done = 1, total = 2))
        onProgress(ExportProgress(done = 2, total = 2))
        whileReading()
        return Outcome.Success(file)
    }
}
