package com.raddware.flaremap.core.analysis.sleep

import kotlin.time.Instant

/** What kind of entry a sleep record is. The entry type the person picks decides, whatever the clock time (owner). */
public enum class SleepKind {
    /** The main sleep of a wake date, at any clock time: a night-shift worker's 09:00 sleep is a night. */
    Night,

    /** A nap: a separate lightweight entry. It counts in the regularity index and in nothing else of the timing. */
    Nap,
}

/** Whether a night was recorded as before a work day or a free day; stored with the night, never relabelled. */
public enum class DayKind { Work, Free }

/**
 * One logged stretch of sleep.
 *
 * @property kind night or nap.
 * @property start when it began.
 * @property end when it ended; it is after [start].
 * @property startOffsetSeconds the local clock's offset from UTC at [start], in seconds, from the stored time zone.
 * @property endOffsetSeconds the local clock's offset from UTC at [end]. Local clock times are the instant plus these.
 * @property day the stored local day: the wake day for a night (one night per wake day), or the day a nap was
 *   taken.
 * @property dayKind for a night, the label stored when it was recorded; null when it has none, so social jetlag
 *   leaves it out. Naps have none.
 */
public data class SleepEpisode(
    public val kind: SleepKind,
    public val start: Instant,
    public val end: Instant,
    public val startOffsetSeconds: Int,
    public val endOffsetSeconds: Int,
    public val day: Long,
    public val dayKind: DayKind? = null,
)

/**
 * One 30-minute slot of a local day: its place on the local clock (0 for 00:00, up to 47), which time it is that
 * clock reading ([occurrence]: 0, or 1 for the repeated hour when the clocks go back), and when it starts.
 */
public data class ClockSlot(public val clockIndex: Int, public val start: Instant, public val occurrence: Int = 0)

/**
 * The 30-minute slots a local calendar day has, in its own time zone ([zoneId]), built by the caller from the stored
 * zone. A normal day has 48 slots; a day when the clocks go forward has 46, with the missing clock slots left out; a
 * day when they go back has 50, where the repeated hour's slots appear twice, with [ClockSlot.occurrence] 0 and 1. So
 * only the slots that exist are here, and each is told apart by its clock index and occurrence.
 */
public data class SleepDayGrid(public val epochDay: Long, public val zoneId: String, public val slots: List<ClockSlot>)

/** The length of a slot in minutes (research recommendation, 2026-12-07). */
public const val SLOT_MINUTES: Int = 30

/** The slots in a normal local day. */
public const val SLOTS_PER_DAY: Int = 48

/** The covered minutes of a slot from which it counts as asleep: 15 of its 30. */
public const val ASLEEP_MIN_COVERED_MINUTES: Int = 15

/** The length of the rolling window for regularity, timing and social jetlag, in days (owner, 2026-12-07). */
public const val SLEEP_ROLLING_WINDOW_DAYS: Long = 14

/** The fewest valid consecutive-day pairs the regularity index needs to be shown (owner, 2026-12-07). */
public const val SRI_MIN_VALID_PAIRS: Int = 7

/** The fewest main-sleep nights in the window the timing numbers need (owner, 2026-12-07, plan section 12). */
public const val SLEEP_TIMING_MIN_NIGHTS: Int = 7

/** The fewest nights of each kind (work and free) social jetlag needs in 14 days (owner, 2026-12-07). */
public const val SOCIAL_JETLAG_MIN_NIGHTS_PER_KIND: Int = 2

internal const val SECONDS_PER_MINUTE: Long = 60
internal const val MINUTES_PER_DAY_SLEEP: Int = 24 * 60

/** Whether every episode ends after it starts and no wake day has two nights. */
internal fun episodesAreValid(episodes: List<SleepEpisode>): Boolean {
    val nightDays = episodes.filter { it.kind == SleepKind.Night }.map { it.day }
    return episodes.all { it.end > it.start } && nightDays.distinct().size == nightDays.size
}
