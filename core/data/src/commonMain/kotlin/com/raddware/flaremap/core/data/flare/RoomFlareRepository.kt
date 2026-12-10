package com.raddware.flaremap.core.data.flare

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
 * [FlareRepository] over the flare tables. A failure of SQLite itself ([SQLiteException]) becomes [AppError.Storage]
 * (ARCH-03); anything else is a programming error and is not caught. Writes run on the [ApplicationScope] (MVI-11).
 */
@Single
internal class RoomFlareRepository(
    private val dao: FlareDao,
    private val detection: EpisodeDetection,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val applicationScope: ApplicationScope,
) : FlareRepository {
    override fun observeModes(personId: String): Flow<Outcome<List<FlareMode>>> = dao.observeModes(personId)
        .map { rows ->
            val models = rows.map { it.toModeOrNull() }
            if (models.any { it == null }) {
                Outcome.Failure(AppError.Storage)
            } else {
                Outcome.Success(
                    models.filterNotNull(),
                )
            }
        }
        .storageFailures()

    override suspend fun enterMode(illnessId: String, source: ModeSource): Outcome<FlareMode> =
        guardedStorage(applicationScope) {
            val owner = dao.illnessOwner(illnessId)
            val current = dao.modeOf(illnessId)
            when {
                owner == null -> Outcome.Failure(AppError.NotFound)

                current != null -> current.toModeOrNull()?.let { Outcome.Success(it) }
                    ?: Outcome.Failure(AppError.Storage)

                else -> {
                    val row = FlareModeEntity(illnessId, owner, clock.now().toEpochMilliseconds(), source.storedName)
                    dao.putMode(row)
                    row.toModeOrNull()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)
                }
            }
        }

    override suspend fun leaveMode(illnessId: String): Outcome<Unit> = guardedStorage(applicationScope) {
        if (dao.illnessOwner(illnessId) == null) {
            Outcome.Failure(AppError.NotFound)
        } else {
            dao.deleteMode(illnessId)
            Outcome.Success(Unit)
        }
    }

    override fun observeEpisodes(personId: String, illnessId: String): Flow<Outcome<List<Episode>>> =
        dao.observeEpisodeChanges(personId, illnessId)
            .map { _ ->
                val models = dao.episodesOf(illnessId).map { row -> row.toEpisodeOrNull() }
                if (models.any { it == null }) {
                    Outcome.Failure(AppError.Storage)
                } else {
                    Outcome.Success(
                        models.filterNotNull(),
                    )
                }
            }
            .storageFailures()

    override suspend fun markEpisode(
        illnessId: String,
        startDay: Long,
        endDay: Long?,
        zoneId: String,
    ): Outcome<EpisodeSave> = guardedStorage(applicationScope) {
        val owner = dao.illnessOwner(illnessId)
        when {
            owner == null -> Outcome.Failure(AppError.NotFound)

            !FlareRules.daysFit(startDay, endDay) -> Outcome.Failure(AppError.Invalid)

            else -> {
                val row = EpisodeEntity(
                    ids.next(), owner, illnessId, startDay, endDay, null, EpisodeSource.Manual.storedName,
                    startEdited = false, endEdited = false,
                )
                saveAndRefresh(dao, detection, row, isNew = true, zoneId)
            }
        }
    }

    override suspend fun editEpisode(
        episodeId: String,
        startDay: Long,
        endDay: Long?,
        zoneId: String,
    ): Outcome<EpisodeSave> = guardedStorage(applicationScope) {
        val current = dao.episodeById(episodeId)
        when {
            current == null -> Outcome.Failure(AppError.NotFound)

            !FlareRules.daysFit(startDay, endDay) -> Outcome.Failure(AppError.Invalid)

            startDay == current.startDay && endDay == current.endDay ->
                current.toEpisodeOrNull()?.let { Outcome.Success(EpisodeSave.Saved(it)) }
                    ?: Outcome.Failure(AppError.Storage)

            else -> {
                val row = current.copy(
                    startDay = startDay,
                    endDay = endDay,
                    startEdited = current.startEdited || startDay != current.startDay,
                    endEdited = current.endEdited || endDay != current.endDay,
                )
                saveAndRefresh(dao, detection, row, isNew = false, zoneId)
            }
        }
    }

    override suspend fun deleteEpisode(episodeId: String, zoneId: String): Outcome<Unit> =
        guardedStorage(applicationScope) {
            val current = dao.episodeById(episodeId)
            when {
                current == null -> Outcome.Failure(AppError.NotFound)

                !current.isPinned() -> Outcome.Failure(AppError.Invalid)

                else -> {
                    dao.deleteEpisode(episodeId)
                    detection.run(current.personId, current.illnessId, zoneId)
                }
            }
        }

    override fun observeExclusions(personId: String, illnessId: String): Flow<Outcome<List<Exclusion>>> =
        dao.observeExclusionChanges(personId, illnessId)
            .map { _ -> Outcome.Success(dao.exclusionsOf(illnessId).map { row -> row.toExclusion() }) }
            .storageFailures()

    override suspend fun exclude(
        illnessId: String,
        fromDay: Long,
        toDay: Long,
        zoneId: String,
    ): Outcome<ExclusionSave> = guardedStorage(applicationScope) {
        val owner = dao.illnessOwner(illnessId)
        when {
            owner == null -> Outcome.Failure(AppError.NotFound)

            !FlareRules.daysFit(fromDay, toDay) -> Outcome.Failure(AppError.Invalid)

            else -> {
                val row = ExclusionEntity(ids.next(), owner, illnessId, fromDay, toDay)
                val pinned = dao.saveExclusion(row)
                val pinnedModel = pinned?.toEpisodeOrNull()
                when {
                    pinned != null && pinnedModel == null -> Outcome.Failure(AppError.Storage)

                    pinnedModel != null -> Outcome.Success(ExclusionSave.OverlapsEpisode(pinnedModel))

                    else -> detection.run(owner, illnessId, zoneId).let { done ->
                        if (done is Outcome.Failure) done else Outcome.Success(ExclusionSave.Saved(row.toExclusion()))
                    }
                }
            }
        }
    }

    override suspend fun removeExclusion(exclusionId: String, zoneId: String): Outcome<Unit> =
        guardedStorage(applicationScope) {
            val current = dao.exclusionById(exclusionId)
            if (current == null) {
                Outcome.Failure(AppError.NotFound)
            } else {
                dao.deleteExclusion(exclusionId)
                detection.run(current.personId, current.illnessId, zoneId)
            }
        }
}

private suspend fun saveAndRefresh(
    dao: FlareDao,
    detection: EpisodeDetection,
    row: EpisodeEntity,
    isNew: Boolean,
    zoneId: String,
): Outcome<EpisodeSave> {
    val conflict = dao.saveEpisode(row, isNew)
    val other = (conflict as? EpisodeConflict.Episode)?.row?.toEpisodeOrNull()
    return when {
        conflict is EpisodeConflict.Excluded -> Outcome.Success(EpisodeSave.InExcludedDays(conflict.row.toExclusion()))

        conflict is EpisodeConflict.Episode ->
            other?.let { Outcome.Success(EpisodeSave.OverlapsEpisode(it)) } ?: Outcome.Failure(AppError.Storage)

        else -> detection.run(row.personId, row.illnessId, zoneId).let { done ->
            val saved = dao.episodeById(row.id)?.toEpisodeOrNull()
            when {
                done is Outcome.Failure -> done
                saved == null -> Outcome.Failure(AppError.Storage)
                else -> Outcome.Success(EpisodeSave.Saved(saved))
            }
        }
    }
}

/** Runs [work] to the end on [scope] (MVI-11); a failure of SQLite itself is [AppError.Storage] (ARCH-03). */
internal suspend fun <T> guardedStorage(scope: ApplicationScope, work: suspend () -> Outcome<T>): Outcome<T> =
    scope.finish {
        try {
            work()
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
