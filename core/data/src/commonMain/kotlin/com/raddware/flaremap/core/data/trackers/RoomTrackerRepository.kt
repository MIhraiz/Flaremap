package com.raddware.flaremap.core.data.trackers

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * [TrackerRepository] over the tracker tables. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. Writes run on the
 * [ApplicationScope] (MVI-11). Keys are checked against [definitions], read when needed, so a tracker added to the
 * file is accepted with no other change.
 */
@Single
internal class RoomTrackerRepository(
    private val dao: TrackerDao,
    private val definitions: TrackerDefinitionRepository,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val applicationScope: ApplicationScope,
) : TrackerRepository {
    override fun observeEnabled(personId: String): Flow<Outcome<Set<String>>> =
        dao.observeEnabled(personId).map { Outcome.Success(it.toSet()) }.storageFailures()

    override suspend fun setEnabled(personId: String, trackerKey: String, enabled: Boolean): Outcome<Unit> =
        switch(personId, listOf(trackerKey)) { listOf(TrackerSwitchEntity(personId, trackerKey, enabled)) }

    override suspend fun replaceEnabled(personId: String, trackerKeys: Set<String>): Outcome<Unit> =
        switch(personId, trackerKeys) { all ->
            all.map { TrackerSwitchEntity(personId, it.key.storedName, it.key.storedName in trackerKeys) }
        }

    override fun observeEntries(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<TrackerEntry>>> =
        dao.observeEntries(personId, fromDay, toDay)
            .map { rows -> Outcome.Success(rows.map { it.toEntry() }) }
            .storageFailures()

    override suspend fun add(personId: String, details: TrackerEntryDetails): Outcome<TrackerEntry> = write {
        if (!dao.personExists(personId)) return@write Outcome.Failure(AppError.NotFound)
        val checked = check(personId, details, previousDay = null)
        val day = when (checked) {
            is Outcome.Success -> checked.value
            is Outcome.Failure -> return@write checked
        }
        val row = TrackerEntryEntity(
            id = ids.next(),
            personId = personId,
            trackerKey = details.trackerKey,
            time = details.time.toEpochMilliseconds(),
            zoneId = details.zoneId,
            localDay = day,
            amount = details.amount,
            checkInId = details.checkInId,
            mealId = details.mealId,
        )
        dao.insert(row)
        Outcome.Success(row.toEntry())
    }

    override suspend fun update(entryId: String, details: TrackerEntryDetails): Outcome<TrackerEntry> = write {
        val current = dao.get(entryId) ?: return@write Outcome.Failure(AppError.NotFound)
        val checked = check(current.personId, details, previousDay = current.localDay)
        val day = when (checked) {
            is Outcome.Success -> checked.value
            is Outcome.Failure -> return@write checked
        }
        if (details.trackerKey != current.trackerKey) return@write Outcome.Failure(AppError.Invalid)
        val row = current.copy(
            time = details.time.toEpochMilliseconds(),
            zoneId = details.zoneId,
            localDay = day,
            amount = details.amount,
            checkInId = details.checkInId,
            mealId = details.mealId,
        )
        when (dao.update(row)) {
            0 -> Outcome.Failure(AppError.NotFound)
            else -> Outcome.Success(row.toEntry())
        }
    }

    override suspend fun delete(entryId: String): Outcome<Unit> = write {
        when (dao.delete(entryId)) {
            0 -> Outcome.Failure(AppError.NotFound)
            else -> Outcome.Success(Unit)
        }
    }

    /** The local day to store for [details], or why not: `Unexpected` (broken file), `Invalid`. */
    private suspend fun check(personId: String, details: TrackerEntryDetails, previousDay: Long?): Outcome<Long> {
        val definition = when (val read = definitions.definitions()) {
            is Outcome.Success -> read.value.firstOrNull { it.key.storedName == details.trackerKey }
            is Outcome.Failure -> return read
        }
        val day = TrackerRules.validate(details, definition, clock.now(), previousDay)
        val sheetFits = details.checkInId == null || dao.sheetOwner(details.checkInId) == personId
        val mealFits = details.mealId == null || dao.mealOwner(details.mealId) == personId
        return if (day != null && sheetFits && mealFits) Outcome.Success(day) else Outcome.Failure(AppError.Invalid)
    }

    /**
     * Writes the switches [build] makes from every definition, for [personId], when [keys] are all trackers. A broken
     * definition file is `Unexpected`, not "no such key" (ARCH-03).
     */
    private suspend fun switch(
        personId: String,
        keys: Collection<String>,
        build: (List<TrackerDefinition>) -> List<TrackerSwitchEntity>,
    ): Outcome<Unit> = write {
        val all = when (val read = definitions.definitions()) {
            is Outcome.Success -> read.value
            is Outcome.Failure -> return@write read
        }
        when {
            !dao.personExists(personId) -> Outcome.Failure(AppError.NotFound)

            keys.any { key -> all.none { it.key.storedName == key } } -> Outcome.Failure(AppError.Invalid)

            else -> {
                dao.putSwitches(build(all))
                Outcome.Success(Unit)
            }
        }
    }

    private suspend fun <T> write(work: suspend () -> Outcome<T>): Outcome<T> = applicationScope.finish {
        try {
            work()
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}
