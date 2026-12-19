package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.flare.Episode
import com.raddware.flaremap.core.data.flare.EpisodeSave
import com.raddware.flaremap.core.data.flare.EpisodeSource
import com.raddware.flaremap.core.data.flare.Exclusion
import com.raddware.flaremap.core.data.flare.ExclusionSave
import com.raddware.flaremap.core.data.flare.FlareMode
import com.raddware.flaremap.core.data.flare.FlareRepository
import com.raddware.flaremap.core.data.flare.FlareRules
import com.raddware.flaremap.core.data.flare.ModeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

/**
 * A [FlareRepository] in memory for feature tests. It runs no detection: pass the episodes it starts with as
 * [detected]. It applies the same overlap and pinning rules as the real one. [owners] says whose each illness is
 * (illness id to person id, and those of [detected]); an illness not in it is `AppError.NotFound`. Set [failure] to
 * make every call fail with it; a flow collected while it is set emits it once and completes.
 */
public class FakeFlareRepository(
    private val clock: Clock,
    private val ids: IdGenerator = SequentialIdGenerator("episode-"),
    owners: Map<String, String> = emptyMap(),
    detected: List<Episode> = emptyList(),
) : FlareRepository {
    private val owners = MutableStateFlow(owners + detected.associate { it.illnessId to it.personId })
    private val modeState = MutableStateFlow<List<FlareMode>>(emptyList())
    private val episodeState = MutableStateFlow(detected)
    private val exclusionState = MutableStateFlow<List<Exclusion>>(emptyList())

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** The flare modes stored now. */
    public val modes: List<FlareMode> get() = modeState.value

    /** The episodes stored now. */
    public val episodes: List<Episode> get() = episodeState.value

    /** The excluded days stored now. */
    public val exclusions: List<Exclusion> get() = exclusionState.value

    override fun observeModes(personId: String): Flow<Outcome<List<FlareMode>>> =
        observeOf(failure, modeState) { all -> all.filter { it.personId == personId }.sortedBy { it.enteredAt } }

    override suspend fun enterMode(illnessId: String, source: ModeSource): Outcome<FlareMode> = guarded(failure) {
        val owner = owners.value[illnessId] ?: return@guarded Outcome.Failure(AppError.NotFound)
        val existing = modeState.value.firstOrNull { it.illnessId == illnessId }
        val mode = existing ?: FlareMode(owner, illnessId, clock.now(), source)
        if (existing == null) modeState.update { it + mode }
        Outcome.Success(mode)
    }

    override suspend fun leaveMode(illnessId: String): Outcome<Unit> = guarded(failure) {
        if (illnessId !in owners.value) return@guarded Outcome.Failure(AppError.NotFound)
        modeState.update { all -> all.filterNot { it.illnessId == illnessId } }
        Outcome.Success(Unit)
    }

    override fun observeEpisodes(personId: String, illnessId: String): Flow<Outcome<List<Episode>>> =
        observeOf(failure, episodeState) { all ->
            all.filter { it.personId == personId && it.illnessId == illnessId }.sortedByDescending { it.startDay }
        }

    override suspend fun markEpisode(
        illnessId: String,
        startDay: Long,
        endDay: Long?,
        zoneId: String,
    ): Outcome<EpisodeSave> = guarded(failure) {
        val owner = owners.value[illnessId] ?: return@guarded Outcome.Failure(AppError.NotFound)
        if (!FlareRules.daysFit(startDay, endDay)) return@guarded Outcome.Failure(AppError.Invalid)
        val episode = Episode(
            ids.next(), owner, illnessId, startDay, endDay, null, EpisodeSource.Manual,
            startEdited = false, endEdited = false,
        )
        saveEpisode(episodeState, exclusionState.value, episode, isNew = true)
    }

    override suspend fun editEpisode(
        episodeId: String,
        startDay: Long,
        endDay: Long?,
        zoneId: String,
    ): Outcome<EpisodeSave> = guarded(failure) {
        val current = episodes.firstOrNull { it.id == episodeId } ?: return@guarded Outcome.Failure(AppError.NotFound)
        if (!FlareRules.daysFit(startDay, endDay)) return@guarded Outcome.Failure(AppError.Invalid)
        if (startDay == current.startDay && endDay == current.endDay) {
            return@guarded Outcome.Success(
                EpisodeSave.Saved(current),
            )
        }
        saveEpisode(
            episodeState,
            exclusionState.value,
            current.copy(
                startDay = startDay,
                endDay = endDay,
                startEdited = current.startEdited || startDay != current.startDay,
                endEdited = current.endEdited || endDay != current.endDay,
            ),
            isNew = false,
        )
    }

    override suspend fun deleteEpisode(episodeId: String, zoneId: String): Outcome<Unit> = guarded(failure) {
        val current = episodes.firstOrNull { it.id == episodeId } ?: return@guarded Outcome.Failure(AppError.NotFound)
        if (!current.isPinned) return@guarded Outcome.Failure(AppError.Invalid)
        episodeState.update { all -> all.filterNot { it.id == episodeId } }
        Outcome.Success(Unit)
    }

    override fun observeExclusions(personId: String, illnessId: String): Flow<Outcome<List<Exclusion>>> =
        observeOf(failure, exclusionState) { all ->
            all.filter { it.personId == personId && it.illnessId == illnessId }.sortedBy { it.fromDay }
        }

    override suspend fun exclude(
        illnessId: String,
        fromDay: Long,
        toDay: Long,
        zoneId: String,
    ): Outcome<ExclusionSave> = guarded(failure) {
        val owner = owners.value[illnessId] ?: return@guarded Outcome.Failure(AppError.NotFound)
        if (!FlareRules.daysFit(fromDay, toDay)) return@guarded Outcome.Failure(AppError.Invalid)
        val pinned = episodes.firstOrNull {
            it.illnessId == illnessId && it.isPinned && FlareRules.overlap(fromDay, toDay, it.startDay, it.endDay)
        }
        if (pinned != null) return@guarded Outcome.Success(ExclusionSave.OverlapsEpisode(pinned))
        val exclusion = Exclusion(ids.next(), owner, illnessId, fromDay, toDay)
        exclusionState.update { it + exclusion }
        episodeState.update { all ->
            all.filterNot {
                !it.isPinned && it.illnessId == illnessId && FlareRules.overlap(fromDay, toDay, it.startDay, it.endDay)
            }
        }
        Outcome.Success(ExclusionSave.Saved(exclusion))
    }

    override suspend fun removeExclusion(exclusionId: String, zoneId: String): Outcome<Unit> = guarded(failure) {
        if (exclusions.none { it.id == exclusionId }) return@guarded Outcome.Failure(AppError.NotFound)
        exclusionState.update { all -> all.filterNot { it.id == exclusionId } }
        Outcome.Success(Unit)
    }
}

private fun saveEpisode(
    state: MutableStateFlow<List<Episode>>,
    exclusions: List<Exclusion>,
    episode: Episode,
    isNew: Boolean,
): Outcome<EpisodeSave> {
    val others = state.value.filter { it.illnessId == episode.illnessId && it.id != episode.id }
    val pinned = others.firstOrNull {
        it.isPinned && FlareRules.overlap(episode.startDay, episode.endDay, it.startDay, it.endDay)
    }
    val excluded = exclusions.firstOrNull {
        it.illnessId == episode.illnessId && FlareRules.overlap(episode.startDay, episode.endDay, it.fromDay, it.toDay)
    }
    return when {
        pinned != null -> Outcome.Success(EpisodeSave.OverlapsEpisode(pinned))

        excluded != null -> Outcome.Success(EpisodeSave.InExcludedDays(excluded))

        else -> {
            state.update { all -> if (isNew) all + episode else all.map { if (it.id == episode.id) episode else it } }
            Outcome.Success(EpisodeSave.Saved(episode))
        }
    }
}

private fun <S, T> observeOf(failure: AppError?, state: MutableStateFlow<S>, select: (S) -> T): Flow<Outcome<T>> =
    flow {
        if (failure != null) emit(Outcome.Failure(failure)) else emitAll(state.map { Outcome.Success(select(it)) })
    }

private inline fun <T> guarded(failure: AppError?, work: () -> Outcome<T>): Outcome<T> =
    if (failure != null) Outcome.Failure(failure) else work()
