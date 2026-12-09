package com.raddware.flaremap.core.data.sleep

import com.raddware.flaremap.core.data.checkin.CheckInRules
import kotlinx.datetime.IllegalTimeZoneException
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** A night that passed [SleepRules.validateNight], with the wake day to store. */
public class ValidNight internal constructor(public val details: NightDetails, public val wakeDay: Long)

/** A nap that passed [SleepRules.validateNap], with the local day to store. */
public class ValidNap internal constructor(public val details: NapDetails, public val localDay: Long)

/** What the data layer requires of sleep, in one place so the Room repository and the fake agree. */
public object SleepRules {
    public const val MAX_NIGHT_HOURS: Int = 24
    public const val MIN_QUALITY: Int = 1
    public const val MAX_QUALITY: Int = 5
    public const val MAX_WAKINGS: Int = 99
    public const val MAX_NAP_MINUTES: Int = 12 * 60

    /** How many logged nights of the same kind the typical schedule is the median of (owner, 2026-12-09, Q12a). */
    public const val SCHEDULE_NIGHTS: Int = 14

    /** Fewer logged nights of the kind than this and the schedule is the default (owner, 2026-12-09, Q12a). */
    public const val MIN_SCHEDULE_NIGHTS: Int = 3

    public const val DEFAULT_BED_MINUTE: Int = 23 * 60
    public const val DEFAULT_WAKE_MINUTE: Int = 7 * 60
    private const val MINUTES_IN_HOUR = 60
    private const val DAYS_IN_WEEK = 7
    private const val THURSDAY_INDEX = 3
    private const val DAY_MINUTES = 24 * 60
    private const val NOON_MINUTES = 12 * 60

    /**
     * The night as it will be stored with its wake day, or `null` when it cannot be saved: a wake that is not after the
     * bed or a night longer than [MAX_NIGHT_HOURS] hours, a quality outside 1 to 5, wakings outside 0 to [MAX_WAKINGS],
     * a repeated tag, an unknown zone, or a wake day outside today and the [CheckInRules.BACKFILL_DAYS] days before it
     * (owner, 2026-12-09, Q12b: new nights only within 30 days). An edit passes the stored day as [previousDay]; that
     * day stays allowed however old it is, so any past night can be edited but not moved out of the window.
     */
    public fun validateNight(details: NightDetails, now: Instant, previousDay: Long? = null): ValidNight? {
        val day = CheckInRules.localDay(details.wake, details.zoneId)
        val timesFit = details.wake > details.bed && details.wake - details.bed <= MAX_NIGHT_HOURS.hours
        val fields = details.quality?.let { it in MIN_QUALITY..MAX_QUALITY } != false &&
            details.wakings?.let { it in 0..MAX_WAKINGS } != false &&
            details.tags.size == details.tags.toSet().size
        val fits = timesFit && fields
        return if (day != null && fits && dayAllowed(day, now, details.zoneId, previousDay)) {
            ValidNight(details, day)
        } else {
            null
        }
    }

    /** The nap as it will be stored, or `null`: a length outside 1 to [MAX_NAP_MINUTES], a bad zone or a bad day. */
    public fun validateNap(details: NapDetails, now: Instant, previousDay: Long? = null): ValidNap? {
        val day = CheckInRules.localDay(details.start, details.zoneId)
        val fits = details.minutes in 1..MAX_NAP_MINUTES
        return if (day != null && fits && dayAllowed(day, now, details.zoneId, previousDay)) {
            ValidNap(details, day)
        } else {
            null
        }
    }

    /** Whether the two stretches share time. One that starts when the other ends does not overlap it. */
    public fun overlaps(a: SleepEntry, b: SleepEntry): Boolean = a.start < b.end && b.start < a.end

    /** The earliest of [others] that overlaps the stretch from [start] to [end], or `null` when none does. */
    public fun firstOverlap(start: Instant, end: Instant, others: List<SleepEntry>): SleepEntry? =
        others.filter { it.start < end && start < it.end }.minByOrNull { it.start }

    /** The label for a night that ends on [wakeDay]: [DayKind.Work] when it is a work day, else free. */
    public fun dayKindOf(workDays: Set<Weekday>, wakeDay: Long): DayKind =
        if (weekdayOf(wakeDay) in workDays) DayKind.Work else DayKind.Free

    /** The weekday of a local day (days since 1970-01-01, a Thursday). */
    public fun weekdayOf(day: Long): Weekday {
        val index = ((day + THURSDAY_INDEX) % DAYS_IN_WEEK + DAYS_IN_WEEK).toInt() % DAYS_IN_WEEK
        return Weekday.entries[index]
    }

    /**
     * The typical schedule from [sameKindNights], the person's logged nights of one kind, newest first: the median bed
     * and wake time of the first [SCHEDULE_NIGHTS], each as the clock read in the night's own zone. With fewer than
     * [MIN_SCHEDULE_NIGHTS] it is the default, 23:00 to 07:00 (owner, 2026-12-09, Q12a). Bed times are compared on a
     * clock that starts at noon, so 23:30 and 00:30 are an hour apart and not 23 hours.
     */
    public fun typicalSchedule(sameKindNights: List<Night>): SleepPrefill {
        val nights = sameKindNights.take(SCHEDULE_NIGHTS)
        val beds = nights.mapNotNull { localMinute(it.bed, it.zoneId) }
        val wakes = nights.mapNotNull { localMinute(it.wake, it.zoneId) }
        return if (beds.size < MIN_SCHEDULE_NIGHTS || wakes.size != beds.size) {
            SleepPrefill(DEFAULT_BED_MINUTE, DEFAULT_WAKE_MINUTE, basedOnNights = 0)
        } else {
            val bed = (median(beds.map { (it - NOON_MINUTES).mod(DAY_MINUTES) }) + NOON_MINUTES).mod(DAY_MINUTES)
            SleepPrefill(bed, median(wakes), beds.size)
        }
    }

    private fun dayAllowed(day: Long, now: Instant, zoneId: String, previousDay: Long?): Boolean {
        val today = CheckInRules.localDay(now, zoneId)
        return today != null && (day == previousDay || CheckInRules.withinBackfill(day, today))
    }

    private fun median(values: List<Int>): Int {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
    }

    /** Minutes after local midnight of [time] in [zoneId], or `null` for a zone that does not exist. */
    internal fun localMinute(time: Instant, zoneId: String): Int? {
        val zone = try {
            TimeZone.of(zoneId)
        } catch (_: IllegalTimeZoneException) {
            return null
        }
        val local = time.toLocalDateTime(zone)
        return local.hour * MINUTES_IN_HOUR + local.minute
    }
}
