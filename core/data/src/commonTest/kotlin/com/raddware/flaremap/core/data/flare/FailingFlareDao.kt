package com.raddware.flaremap.core.data.flare

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Every call fails with what [failure] throws. */
internal class FailingFlareDao(private val failure: () -> Nothing) : FlareDao {
    override fun observeModes(personId: String): Flow<List<FlareModeEntity>> = flow { failure() }

    override suspend fun modeOf(illnessId: String): FlareModeEntity? = failure()

    override fun observeSetting(illnessId: String): Flow<FlareSettingEntity?> = flow { failure() }

    override suspend fun settingOf(illnessId: String): FlareSettingEntity? = failure()

    override suspend fun illnessOwner(illnessId: String): String? = failure()

    override suspend fun personExists(id: String): Boolean = failure()

    override suspend fun putMode(mode: FlareModeEntity) = failure()

    override suspend fun deleteMode(illnessId: String): Int = failure()

    override suspend fun putSetting(setting: FlareSettingEntity) = failure()

    override fun observeEpisodeChanges(personId: String, illnessId: String): Flow<Int> = flow { failure() }

    override suspend fun episodesOf(illnessId: String): List<EpisodeEntity> = failure()

    override suspend fun episodeById(id: String): EpisodeEntity? = failure()

    override suspend fun exclusionsOf(illnessId: String): List<ExclusionEntity> = failure()

    override fun observeExclusionChanges(personId: String, illnessId: String): Flow<Int> = flow { failure() }

    override suspend fun exclusionById(id: String): ExclusionEntity? = failure()

    override suspend fun insertEpisode(episode: EpisodeEntity) = failure()

    override suspend fun updateEpisode(episode: EpisodeEntity): Int = failure()

    override suspend fun deleteEpisode(id: String): Int = failure()

    override suspend fun deleteDetected(illnessId: String) = failure()

    override suspend fun insertExclusion(exclusion: ExclusionEntity) = failure()

    override suspend fun deleteExclusion(id: String): Int = failure()

    override suspend fun severityMetric(illnessId: String): String? = failure()

    override suspend fun severityReadings(metricId: String): List<SeverityRow> = failure()

    override suspend fun seen(personId: String, ruleKey: String, findingKey: String): InsightSeenEntity? = failure()

    override suspend fun firstOfDay(personId: String, day: Long): InsightSeenEntity? = failure()

    override suspend fun insertSeen(seen: InsightSeenEntity) = failure()

    override suspend fun redetect(personId: String, illnessId: String, build: (LoadedDetection) -> DetectionWrite?) =
        failure()

    override suspend fun saveEpisode(episode: EpisodeEntity, isNew: Boolean): EpisodeConflict? = failure()

    override suspend fun claimFinding(seen: InsightSeenEntity): InsightClaim = failure()

    override suspend fun saveExclusion(exclusion: ExclusionEntity): EpisodeEntity? = failure()
}
