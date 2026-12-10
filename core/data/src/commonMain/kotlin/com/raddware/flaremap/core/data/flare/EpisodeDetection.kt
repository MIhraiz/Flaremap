package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckInRules
import com.raddware.flaremap.core.data.checkin.EntryWriteListener
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * Runs flare detection for an illness (SPEC D3) and writes the episodes it finds, after every write of an entry
 * ([EntryWriteListener]) and after a change of settings or excluded days. It reads and writes in one transaction.
 */
@Single(binds = [EntryWriteListener::class, EpisodeDetection::class])
internal class EpisodeDetection(private val dao: FlareDao, private val ids: IdGenerator, private val clock: Clock) :
    EntryWriteListener {
    override suspend fun entriesChanged(personId: String, illnessIds: Set<String>, zoneId: String): Outcome<Unit> {
        val results = illnessIds.map { run(personId, it, zoneId) }
        return results.firstOrNull { it is Outcome.Failure } ?: Outcome.Success(Unit)
    }

    /** Detects again for one illness. A zone that does not exist is `AppError.Invalid`; unreadable data is storage. */
    suspend fun run(personId: String, illnessId: String, zoneId: String): Outcome<Unit> {
        val today = CheckInRules.localDay(clock.now(), zoneId)
        var failed = false
        if (today != null && dao.illnessOwner(illnessId) == personId) {
            val request = PlanRequest(personId, illnessId, today, ids::next)
            dao.redetect(personId, illnessId) { loaded ->
                planDetection(loaded, request).also { failed = it == null }
            }
        }
        return when {
            today == null -> Outcome.Failure(AppError.Invalid)
            failed -> Outcome.Failure(AppError.Storage)
            else -> Outcome.Success(Unit)
        }
    }
}
