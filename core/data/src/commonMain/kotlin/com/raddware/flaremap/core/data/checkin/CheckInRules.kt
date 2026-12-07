package com.raddware.flaremap.core.data.checkin

import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricType
import kotlinx.datetime.IllegalTimeZoneException
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** A [CheckInDetails] that passed [CheckInRules.validate], as it is stored: trimmed text and the local day. */
public data class ValidCheckIn(val details: CheckInDetails, val localDay: Long)

/**
 * The rules every [CheckInRepository] applies, in one place so the Room implementation and the fake agree. Public so
 * a screen can apply the same rules before it saves.
 */
public object CheckInRules {
    /** How many days back a sheet may be added: "Add entry" shows on a past day within 30 days (SPEC C4, 03-b10). */
    public const val BACKFILL_DAYS: Long = 30

    public const val MAX_SCALE: Double = 10.0

    /**
     * The lower values of the five shape bands a band entry can have: 1 to 2, 3 to 4, 5 to 6, 7 to 8 and 9 to 10
     * (`DESIGN_SYSTEM.md` section 3.4, design review 11-b1). A band entry stores its band's lower value.
     */
    public val BAND_LOWER_VALUES: List<Double> = listOf(1.0, 3.0, 5.0, 7.0, 9.0)
    public const val MAX_SEVERITY: Int = 10
    public const val MIN_BRISTOL: Double = 1.0
    public const val MAX_BRISTOL: Double = 7.0

    /** The local day of [time] in zone [zoneId] (days since 1970-01-01), or `null` for a zone that does not exist. */
    public fun localDay(time: Instant, zoneId: String): Long? {
        val zone = try {
            TimeZone.of(zoneId)
        } catch (_: IllegalTimeZoneException) {
            return null
        }
        return time.toLocalDateTime(zone).date.toEpochDays().toLong()
    }

    /** Whether a sheet may be added on [day] when today is [today]: not in the future, and at most 30 days back. */
    public fun withinBackfill(day: Long, today: Long): Boolean = day in (today - BACKFILL_DAYS)..today

    /** Whether [value] is a value [type] can record. */
    public fun isValidReading(type: MetricType, value: ReadingValue): Boolean = when (value) {
        is ReadingValue.Number -> isValidNumber(type, value)
        is ReadingValue.Text -> type == MetricType.Note && value.text.isNotBlank()
        is ReadingValue.BodyAreas -> type == MetricType.BodyArea && isValidBodyAreas(value.regions)
    }

    /**
     * [details] as they are stored, or `null` when they cannot be saved. They can be saved when:
     * - the zone exists, and the note and every text are trimmed (a blank note is none);
     * - there is at least one entry, for distinct illnesses, each in [metricsByIllness] (the illnesses the sheet may
     *   use, with all their metrics: a new sheet is given the active ones, an edit all of them);
     * - each reading is for a metric of its illness that is not retired, or whose id is in [keepMetricIds] (the
     *   metrics the sheet being edited already has), once per metric, with a value that [isValidReading];
     * - [now] and the sheet's day pass [withinBackfill], unless the day is [previousDay], the sheet's day before an
     *   edit.
     */
    public fun validate(
        details: CheckInDetails,
        now: Instant,
        metricsByIllness: Map<String, List<Metric>>,
        keepMetricIds: Set<String> = emptySet(),
        previousDay: Long? = null,
    ): ValidCheckIn? {
        val day = localDay(details.time, details.zoneId)
        val today = localDay(now, details.zoneId)
        val illnessIds = details.entries.map { it.illnessId }
        val dayAllowed = day != null && today != null && (day == previousDay || withinBackfill(day, today))
        val entriesValid = details.entries.isNotEmpty() &&
            illnessIds.size == illnessIds.toSet().size &&
            details.entries.all { entry ->
                val metrics = metricsByIllness[entry.illnessId]
                metrics != null && readingsValid(entry.readings, metrics, keepMetricIds)
            }
        return if (dayAllowed && entriesValid && day != null) {
            ValidCheckIn(trimmed(details), day)
        } else {
            null
        }
    }

    private fun readingsValid(
        readings: List<MetricReading>,
        metrics: List<Metric>,
        keepMetricIds: Set<String>,
    ): Boolean {
        val byId = metrics.associateBy { it.id }
        return readings.map { it.metricId }.let { it.size == it.toSet().size } &&
            readings.all { reading ->
                val metric = byId[reading.metricId]
                metric != null &&
                    (!metric.isRetired || metric.id in keepMetricIds) &&
                    isValidReading(metric.type, reading.value)
            }
    }

    private fun trimmed(details: CheckInDetails): CheckInDetails = details.copy(
        note = details.note?.trim()?.takeIf { it.isNotEmpty() },
        entries = details.entries.map { entry ->
            entry.copy(
                readings = entry.readings.map { reading ->
                    val value = reading.value
                    if (value is ReadingValue.Text) {
                        reading.copy(value = ReadingValue.Text(value.text.trim()))
                    } else {
                        reading
                    }
                },
            )
        },
    )

    private fun isValidNumber(type: MetricType, reading: ReadingValue.Number): Boolean {
        val value = reading.value
        val whole = value % 1.0 == 0.0
        val inRange = when (type) {
            MetricType.Scale -> whole && value in 0.0..MAX_SCALE
            MetricType.YesNo -> value == 0.0 || value == 1.0
            MetricType.Count, MetricType.Duration -> whole && value >= 0.0 && value.isFinite()
            MetricType.Bristol -> whole && value in MIN_BRISTOL..MAX_BRISTOL
            MetricType.BodyArea, MetricType.Photo, MetricType.Note -> false
        }
        return inRange && (!reading.band || (type == MetricType.Scale && value in BAND_LOWER_VALUES))
    }

    private fun isValidBodyAreas(regions: List<RegionSeverity>): Boolean {
        val distinct = regions.map { it.region }.let { it.size == it.toSet().size }
        return regions.isNotEmpty() && distinct && regions.all { it.severity in 1..MAX_SEVERITY }
    }
}
