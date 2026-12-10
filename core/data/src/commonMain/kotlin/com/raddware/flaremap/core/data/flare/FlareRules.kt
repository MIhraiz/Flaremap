package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.analysis.episode.DEFAULT_CALM_DAYS_TO_END
import com.raddware.flaremap.core.analysis.episode.MAX_CALM_DAYS_TO_END
import com.raddware.flaremap.core.analysis.episode.MIN_CALM_DAYS_TO_END
import com.raddware.flaremap.core.data.checkin.CheckInRules
import kotlin.math.min

/** What the data layer requires of flare settings, episodes and insights, so the Room code and the fakes agree. */
public object FlareRules {
    /** The threshold until a baseline exists (owner, 2026-12-10, Q14). */
    public const val THRESHOLD_WITHOUT_BASELINE: Double = 7.0

    /** The threshold is the baseline plus this (owner, 2026-12-10, Q14). */
    public const val THRESHOLD_OVER_BASELINE: Double = 2.0

    /** The highest default threshold, and the highest a person may set (the scale ends at 10). */
    public const val MAX_THRESHOLD: Double = 10.0

    /** How many calm days in a row end a flare unless the illness sets its own: the one value of `core:analysis`. */
    public const val DEFAULT_CALM_DAYS: Int = DEFAULT_CALM_DAYS_TO_END

    public const val MIN_CALM_DAYS: Int = MIN_CALM_DAYS_TO_END
    public const val MAX_CALM_DAYS: Int = MAX_CALM_DAYS_TO_END
    public const val MAX_INSIGHT_KEY: Int = 80

    /** The threshold in use: the person's own, else the baseline plus 2 capped at 10, else 7. */
    public fun effectiveThreshold(setting: Double?, baselineMedian: Double?): Double = when {
        setting != null -> setting
        baselineMedian != null -> min(MAX_THRESHOLD, baselineMedian + THRESHOLD_OVER_BASELINE)
        else -> THRESHOLD_WITHOUT_BASELINE
    }

    /** The calm days in use: the person's own, else [DEFAULT_CALM_DAYS]. */
    public fun effectiveCalmDays(setting: Int?): Int = setting ?: DEFAULT_CALM_DAYS

    /** Whether the settings can be saved: a threshold from 0 to 10 and calm days from 1 to 14, each optional. */
    public fun settingsFit(settings: FlareSettings): Boolean {
        val threshold = settings.threshold
        val calm = settings.calmDays
        val thresholdFits = threshold == null || (threshold.isFinite() && threshold in 0.0..MAX_THRESHOLD)
        return thresholdFits && (calm == null || calm in MIN_CALM_DAYS..MAX_CALM_DAYS)
    }

    /**
     * Whether a level is a good day: below the person's baseline for the illness (owner, 2026-12-10, Q14). With no
     * baseline there are no good days.
     */
    public fun isGoodDay(level: Double, baselineMedian: Double?): Boolean =
        baselineMedian != null && level < baselineMedian

    /** Whether days from [fromDay] to [toDay] are in order. A `null` [toDay] has no end. */
    public fun daysFit(fromDay: Long, toDay: Long?): Boolean = toDay == null || toDay >= fromDay

    /** Whether two day ranges share a day. A `null` end has no end. */
    public fun overlap(fromA: Long, toA: Long?, fromB: Long, toB: Long?): Boolean =
        (toB == null || fromA <= toB) && (toA == null || fromB <= toA)

    /** Whether a key of an insight rule or finding is usable: 1 to [MAX_INSIGHT_KEY] characters, no blanks around. */
    public fun keyFits(key: String): Boolean = key.isNotEmpty() && key.length <= MAX_INSIGHT_KEY && key == key.trim()

    /** The local day of [time] in [zoneId], for callers that need today's day for a baseline. */
    public fun dayOf(time: kotlin.time.Instant, zoneId: String): Long? = CheckInRules.localDay(time, zoneId)
}
