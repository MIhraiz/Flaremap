package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * Flare mode, episodes and "Not a flare" days of each person's illnesses (SPEC B6, D3). Every write runs to the end
 * even if its caller is cancelled (MVI-11). A storage failure is `AppError.Storage`; a flow emits it once and
 * completes (ARCH-03). `AppError.Invalid` means what was given cannot be saved ([FlareRules]); `AppError.NotFound` is
 * an unknown person, illness or id. Refusals the screen can explain are [EpisodeSave] and [ExclusionSave] results.
 *
 * [zoneId] of a call that changes episodes or excluded days gives today's day, which the baseline needs; a zone
 * that does not exist is `AppError.Invalid`.
 *
 * Detection runs after every check-in write and after a change of settings; it replaces the episodes it found
 * before, and never moves or marks the days of an episode the person marked or edited, or of excluded days. Entering
 * or leaving flare mode never starts or ends an episode (owner, 2026-12-10, Q25).
 */
public interface FlareRepository {
    /** The person's illnesses that are in flare mode, earliest entered first, then each change. */
    public fun observeModes(personId: String): Flow<Outcome<List<FlareMode>>>

    /** Puts the illness in flare mode; one already in it keeps its time and source. */
    public suspend fun enterMode(illnessId: String, source: ModeSource): Outcome<FlareMode>

    /** Takes the illness out of flare mode. An episode of it is not ended. One not in the mode is left as it is. */
    public suspend fun leaveMode(illnessId: String): Outcome<Unit>

    /** The illness's episodes, newest first, then each change. */
    public fun observeEpisodes(personId: String, illnessId: String): Flow<Outcome<List<Episode>>>

    /** Marks an episode by hand from [startDay] to [endDay] (`null` for no end yet). It is pinned. */
    public suspend fun markEpisode(
        illnessId: String,
        startDay: Long,
        endDay: Long?,
        zoneId: String,
    ): Outcome<EpisodeSave>

    /** Moves the edges of an episode. An edge that changes is marked edited, so detection keeps the episode. */
    public suspend fun editEpisode(
        episodeId: String,
        startDay: Long,
        endDay: Long?,
        zoneId: String,
    ): Outcome<EpisodeSave>

    /** Deletes an episode the person marked or edited. A detected one is `AppError.Invalid`: mark its days instead. */
    public suspend fun deleteEpisode(episodeId: String, zoneId: String): Outcome<Unit>

    /** The days marked "Not a flare", earliest first, then each change. */
    public fun observeExclusions(personId: String, illnessId: String): Flow<Outcome<List<Exclusion>>>

    /** Marks days "Not a flare" and runs detection again, so a detected episode on them goes. */
    public suspend fun exclude(illnessId: String, fromDay: Long, toDay: Long, zoneId: String): Outcome<ExclusionSave>

    /** Takes the days back and runs detection again. */
    public suspend fun removeExclusion(exclusionId: String, zoneId: String): Outcome<Unit>
}
