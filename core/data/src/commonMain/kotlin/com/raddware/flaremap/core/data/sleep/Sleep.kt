package com.raddware.flaremap.core.data.sleep

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A weekday, Monday first. [isoNumber] is 1 for Monday to 7 for Sunday and is what is stored. */
public enum class Weekday {
    Monday,
    Tuesday,
    Wednesday,
    Thursday,
    Friday,
    Saturday,
    Sunday,
    ;

    internal val isoNumber: Int get() = ordinal + 1
}

/** Whether a night was recorded as before a work day or a free day; stored with the night, never relabelled. */
public enum class DayKind(internal val storedName: String) {
    Work("work"),
    Free("free"),
}

/** What a person usually does before bed that may disturb sleep (SPEC B3). [storedName] is the stored key. */
public enum class SleepTag(internal val storedName: String) {
    LateMeal("late_meal"),
    Screens("screens"),
    Caffeine("caffeine"),
}

/** A stretch of saved sleep, a [Night] or a [Nap]: what two entries are compared by when they must not overlap. */
public sealed interface SleepEntry {
    public val id: String
    public val start: Instant
    public val end: Instant
}

/**
 * One night (the main sleep) of one person. A night belongs to the day it ended: [wakeDay], the local day of [wake] in
 * [zoneId] (days since 1970-01-01), and a person has one night per wake day. [bed] and [wake] are instants, so the
 * duration is the real time slept whatever the clocks did. [dayKind] is the label stored when the night was recorded,
 * `null` when the work days were not set yet; it is never changed afterwards.
 */
public data class Night(
    override val id: String,
    val personId: String,
    val bed: Instant,
    val wake: Instant,
    val zoneId: String,
    val wakeDay: Long,
    val quality: Int?,
    val wakings: Int?,
    val wokeForIllnessId: String?,
    val dayKind: DayKind?,
    val tags: List<SleepTag>,
) : SleepEntry {
    override val start: Instant get() = bed
    override val end: Instant get() = wake
}

/** A nap: a separate lightweight entry with a start and a length. [localDay] is the day it was taken in [zoneId]. */
public data class Nap(
    override val id: String,
    val personId: String,
    override val start: Instant,
    val minutes: Int,
    val zoneId: String,
    val localDay: Long,
) : SleepEntry {
    override val end: Instant get() = start + minutes.minutes
}

/** What a caller gives to save or change a night. */
public data class NightDetails(
    val bed: Instant,
    val wake: Instant,
    val zoneId: String,
    val quality: Int? = null,
    val wakings: Int? = null,
    val wokeForIllnessId: String? = null,
    val tags: List<SleepTag> = emptyList(),
)

/** What a caller gives to save or change a nap. */
public data class NapDetails(val start: Instant, val minutes: Int, val zoneId: String)

/**
 * The bed and wake times a new night starts from, as minutes after local midnight. [basedOnNights] is how many
 * logged nights they come from; 0 means the default.
 */
public data class SleepPrefill(val bedMinute: Int, val wakeMinute: Int, val basedOnNights: Int)

/**
 * The result of saving a night or a nap. A refusal for a reason the screen can explain is a result, not an error
 * (decision S80), so the screen can name the entry in the way.
 */
public sealed interface SleepSave<out T> {
    public data class Saved<out T>(val value: T) : SleepSave<T>

    /** [with] is the saved entry the new one overlaps (the earliest if there are several); nothing was saved. */
    public data class Overlaps(val with: SleepEntry) : SleepSave<Nothing>

    /** The person has a night for that wake day already ([existing]), so a second one was not saved. */
    public data class WakeDayTaken(val existing: Night) : SleepSave<Nothing>
}
