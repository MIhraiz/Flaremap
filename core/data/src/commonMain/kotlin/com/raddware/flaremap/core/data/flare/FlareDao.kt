package com.raddware.flaremap.core.data.flare

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

internal interface FlareQueries {
    @Query("SELECT * FROM flare_mode WHERE person_id = :personId ORDER BY entered_at, illness_id")
    fun observeModes(personId: String): Flow<List<FlareModeEntity>>

    @Query("SELECT * FROM flare_mode WHERE illness_id = :illnessId")
    suspend fun modeOf(illnessId: String): FlareModeEntity?

    @Query("SELECT * FROM flare_setting WHERE illness_id = :illnessId")
    fun observeSetting(illnessId: String): Flow<FlareSettingEntity?>

    @Query("SELECT * FROM flare_setting WHERE illness_id = :illnessId")
    suspend fun settingOf(illnessId: String): FlareSettingEntity?

    @Query("SELECT person_id FROM illness WHERE id = :illnessId")
    suspend fun illnessOwner(illnessId: String): String?

    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun personExists(id: String): Boolean
}

internal interface FlareWrites {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMode(mode: FlareModeEntity)

    @Query("DELETE FROM flare_mode WHERE illness_id = :illnessId")
    suspend fun deleteMode(illnessId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(setting: FlareSettingEntity)
}

internal interface EpisodeQueries {
    /** Emits whenever an episode of the illness changes; its value is only a trigger. */
    @Query("SELECT COUNT(*) FROM episode WHERE person_id = :personId AND illness_id = :illnessId")
    fun observeEpisodeChanges(personId: String, illnessId: String): Flow<Int>

    @Query("SELECT * FROM episode WHERE illness_id = :illnessId ORDER BY start_day DESC, id")
    suspend fun episodesOf(illnessId: String): List<EpisodeEntity>

    @Query("SELECT * FROM episode WHERE id = :id")
    suspend fun episodeById(id: String): EpisodeEntity?

    @Query("SELECT * FROM episode_exclusion WHERE illness_id = :illnessId ORDER BY from_day, id")
    suspend fun exclusionsOf(illnessId: String): List<ExclusionEntity>

    @Query("SELECT COUNT(*) FROM episode_exclusion WHERE person_id = :personId AND illness_id = :illnessId")
    fun observeExclusionChanges(personId: String, illnessId: String): Flow<Int>

    @Query("SELECT * FROM episode_exclusion WHERE id = :id")
    suspend fun exclusionById(id: String): ExclusionEntity?
}

internal interface EpisodeWrites {
    @Insert
    suspend fun insertEpisode(episode: EpisodeEntity)

    @Update
    suspend fun updateEpisode(episode: EpisodeEntity): Int

    @Query("DELETE FROM episode WHERE id = :id")
    suspend fun deleteEpisode(id: String): Int

    @Query(
        "DELETE FROM episode WHERE illness_id = :illnessId AND source = 'detected' " +
            "AND start_edited = 0 AND end_edited = 0",
    )
    suspend fun deleteDetected(illnessId: String)

    @Insert
    suspend fun insertExclusion(exclusion: ExclusionEntity)

    @Query("DELETE FROM episode_exclusion WHERE id = :id")
    suspend fun deleteExclusion(id: String): Int
}

internal interface DetectionQueries {
    /** The id of the illness's severity metric: its first required scale metric that is not retired. */
    @Query(
        "SELECT id FROM metric WHERE illness_id = :illnessId AND type = 'scale' AND required = 1 " +
            "AND retired_at IS NULL ORDER BY position, id LIMIT 1",
    )
    suspend fun severityMetric(illnessId: String): String?

    @Query(
        "SELECT check_in.time AS time, check_in.local_day AS day, metric_value.number AS number, " +
            "metric_value.band AS band FROM metric_value " +
            "JOIN illness_entry ON illness_entry.id = metric_value.illness_entry_id " +
            "JOIN check_in ON check_in.id = illness_entry.check_in_id " +
            "WHERE metric_value.metric_id = :metricId AND metric_value.number IS NOT NULL " +
            "ORDER BY check_in.time, metric_value.id",
    )
    suspend fun severityReadings(metricId: String): List<SeverityRow>
}

internal interface InsightQueries {
    @Query(
        "SELECT * FROM insight_seen WHERE person_id = :personId AND rule_key = :ruleKey AND finding_key = :findingKey",
    )
    suspend fun seen(personId: String, ruleKey: String, findingKey: String): InsightSeenEntity?

    @Query(
        "SELECT * FROM insight_seen WHERE person_id = :personId AND day = :day ORDER BY rule_key, finding_key LIMIT 1",
    )
    suspend fun firstOfDay(personId: String, day: Long): InsightSeenEntity?

    @Insert
    suspend fun insertSeen(seen: InsightSeenEntity)
}

@Dao
internal interface FlareDao :
    FlareQueries,
    FlareWrites,
    EpisodeQueries,
    EpisodeWrites,
    DetectionQueries,
    InsightQueries {
    /** Reads what detection needs, lets [build] decide, and writes the result: one transaction. */
    @Transaction
    suspend fun redetect(personId: String, illnessId: String, build: (LoadedDetection) -> DetectionWrite?) {
        val metric = severityMetric(illnessId)
        val readings = if (metric == null) emptyList() else severityReadings(metric)
        val loaded = LoadedDetection(settingOf(illnessId), readings, exclusionsOf(illnessId), episodesOf(illnessId))
        val write = build(loaded)
        if (write != null) {
            deleteDetected(illnessId)
            write.detected.forEach { insertEpisode(it) }
            write.pinned.forEach { updateEpisode(it) }
        }
    }

    /** Marks or edits an episode unless it runs into another pinned one or into excluded days. */
    @Transaction
    suspend fun saveEpisode(episode: EpisodeEntity, isNew: Boolean): EpisodeConflict? {
        val conflict = conflictOf(episode)
        if (conflict == null) {
            if (isNew) insertEpisode(episode) else updateEpisode(episode)
        }
        return conflict
    }

    /** Records a finding as shown unless it was shown before or another new one was shown that day. */
    @Transaction
    suspend fun claimFinding(seen: InsightSeenEntity): InsightClaim {
        val before = seen(seen.personId, seen.ruleKey, seen.findingKey)
        val taken = firstOfDay(seen.personId, seen.day)
        return when {
            before != null -> InsightClaim.AlreadySeen

            taken != null -> InsightClaim.DayTaken(taken.ruleKey, taken.findingKey)

            else -> {
                insertSeen(seen)
                InsightClaim.Claimed
            }
        }
    }

    /** Excludes days unless they run into a pinned episode. */
    @Transaction
    suspend fun saveExclusion(exclusion: ExclusionEntity): EpisodeEntity? {
        val pinned = episodesOf(exclusion.illnessId).firstOrNull {
            it.isPinned() && FlareRules.overlap(exclusion.fromDay, exclusion.toDay, it.startDay, it.endDay)
        }
        if (pinned == null) insertExclusion(exclusion)
        return pinned
    }
}

/** What stopped an episode from being saved. */
internal sealed interface EpisodeConflict {
    class Episode(val row: EpisodeEntity) : EpisodeConflict

    class Excluded(val row: ExclusionEntity) : EpisodeConflict
}

private suspend fun FlareDao.conflictOf(episode: EpisodeEntity): EpisodeConflict? {
    val pinned = episodesOf(episode.illnessId).firstOrNull {
        it.id != episode.id && it.isPinned() &&
            FlareRules.overlap(episode.startDay, episode.endDay, it.startDay, it.endDay)
    }
    val excluded = exclusionsOf(episode.illnessId).firstOrNull {
        FlareRules.overlap(episode.startDay, episode.endDay, it.fromDay, it.toDay)
    }
    return when {
        pinned != null -> EpisodeConflict.Episode(pinned)
        excluded != null -> EpisodeConflict.Excluded(excluded)
        else -> null
    }
}
