package com.raddware.flaremap.core.data.flare

import kotlin.time.Instant

/** How flare mode was entered. [storedName] is the stored key. */
public enum class ModeSource(internal val storedName: String) {
    Manual("manual"),
    Suggested("suggested"),
}

/** Whether an episode was found in the entries or marked by hand. [storedName] is the stored key. */
public enum class EpisodeSource(internal val storedName: String) {
    Detected("detected"),
    Manual("manual"),
}

/** Flare mode of one illness: a row present means the mode is on. Leaving the mode does not end an episode. */
public data class FlareMode(val personId: String, val illnessId: String, val enteredAt: Instant, val source: ModeSource)

/**
 * A flare episode of one illness, from [startDay] to [endDay] (local days, days since 1970-01-01; `null` while it is
 * ongoing). [peak] is the highest severity in it, `null` when it holds no entry. A [Manual][EpisodeSource.Manual]
 * episode, or a detected one whose start or end the person edited, is pinned: detection never moves it (SPEC D3).
 */
public data class Episode(
    val id: String,
    val personId: String,
    val illnessId: String,
    val startDay: Long,
    val endDay: Long?,
    val peak: Double?,
    val source: EpisodeSource,
    val startEdited: Boolean,
    val endEdited: Boolean,
) {
    val isPinned: Boolean get() = source == EpisodeSource.Manual || startEdited || endEdited
}

/** Days the person marked "Not a flare" (11-b7), from [fromDay] to [toDay], both included. Detection skips them. */
public data class Exclusion(
    val id: String,
    val personId: String,
    val illnessId: String,
    val fromDay: Long,
    val toDay: Long,
)

/**
 * The per-illness values the person may change. `null` means the default: a threshold of the baseline plus 2 (at most
 * 10), or 7 until there is a baseline, and 3 calm days.
 */
public data class FlareSettings(val threshold: Double? = null, val calmDays: Int? = null)

/** What detection uses for an illness: the settings with their defaults filled in, and the baseline they came from. */
public data class EffectiveFlareSettings(
    val threshold: Double,
    val calmDays: Int,
    val baselineMedian: Double?,
    val baselineDays: Int,
)

/** The result of marking or editing an episode. A refusal the screen can explain is a result, not an error (S80). */
public sealed interface EpisodeSave {
    public data class Saved(val episode: Episode) : EpisodeSave

    /** The days run into another episode the person marked or edited ([with]); nothing was saved. */
    public data class OverlapsEpisode(val with: Episode) : EpisodeSave

    /** The days run into days marked "Not a flare" ([with]); nothing was saved. */
    public data class InExcludedDays(val with: Exclusion) : EpisodeSave
}

/** The result of marking days "Not a flare". */
public sealed interface ExclusionSave {
    public data class Saved(val exclusion: Exclusion) : ExclusionSave

    /** The days run into an episode the person marked or edited ([with]); delete or edit it first. */
    public data class OverlapsEpisode(val with: Episode) : ExclusionSave
}

/** The result of claiming a finding for a day (at most one new insight a day). */
public sealed interface InsightClaim {
    /** The finding is new and now counts as the day's. */
    public data object Claimed : InsightClaim

    /** The finding was already shown (on any day). */
    public data object AlreadySeen : InsightClaim

    /** Another new finding was already shown that day ([ruleKey], [findingKey]); this one waits. */
    public data class DayTaken(val ruleKey: String, val findingKey: String) : InsightClaim
}
