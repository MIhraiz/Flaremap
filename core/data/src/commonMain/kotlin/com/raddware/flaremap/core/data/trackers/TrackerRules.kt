package com.raddware.flaremap.core.data.trackers

import com.raddware.flaremap.core.data.checkin.CheckInRules
import kotlin.time.Instant

/** What the data layer requires of a tracker entry. Both repositories apply it (the fake and the Room one). */
public object TrackerRules {
    public const val MIN_LEVEL: Int = 1
    public const val MAX_LEVEL: Int = 5
    public const val MAX_COUNT: Int = 100
    public const val MAX_MINUTES: Int = 24 * 60

    /** Whether [amount] means something for [style]: a level 1 to 5, a count 1 to 100, minutes 1 to 1440, or 1. */
    public fun isValidAmount(style: InputStyle, amount: Int): Boolean = when (style) {
        InputStyle.ShapeScale -> amount in MIN_LEVEL..MAX_LEVEL
        InputStyle.Counter -> amount in 1..MAX_COUNT
        InputStyle.Duration -> amount in 1..MAX_MINUTES
        InputStyle.Toggle -> amount == 1
    }

    /**
     * The local day to store for [details], or `null` when it is not valid: [definition] must be the tracker of
     * [TrackerEntryDetails.trackerKey], the amount must fit its style, the zone must exist and the day must be today
     * or up to [CheckInRules.BACKFILL_DAYS] days back (the day is today's in the zone given, as for a sheet). An edit
     * passes the entry's stored day as [previousDay]: that day stays allowed however old it is (SPEC C4), but the
     * entry can never be moved to another day outside the window.
     */
    public fun validate(
        details: TrackerEntryDetails,
        definition: TrackerDefinition?,
        now: Instant,
        previousDay: Long? = null,
    ): Long? {
        val day = CheckInRules.localDay(details.time, details.zoneId)
        val today = CheckInRules.localDay(now, details.zoneId)
        val fits = definition != null &&
            definition.key.storedName == details.trackerKey &&
            isValidAmount(definition.style, details.amount)
        return day?.takeIf { fits && today != null && (it == previousDay || CheckInRules.withinBackfill(it, today)) }
    }
}
