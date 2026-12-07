package com.raddware.flaremap.core.data.checkin

import kotlin.time.Instant

/** Where an illness entry was made: the check-in sheet, or flare mode's one-tap questions (SPEC B6). */
public enum class EntrySource(internal val storedName: String) {
    Sheet("sheet"),
    Flare("flare"),
}

/** One region of a body-area reading with how bad it is, 1 to 10 ([CheckInRules.MAX_SEVERITY]). */
public data class RegionSeverity(val region: BodyRegion, val severity: Int)

/**
 * What one metric recorded. [Number] is for scale, yes/no (0 or 1), count, duration (minutes) and Bristol (1 to 7);
 * [band] marks a scale value given as a band such as "7 to 8", stored as its lower value (11-b1). [Text] is a note.
 * [BodyAreas] is the regions of a body-area metric. A photo metric has no reading: its photos arrive with the photo
 * area.
 */
public sealed interface ReadingValue {
    public data class Number(val value: Double, val band: Boolean = false) : ReadingValue

    public data class Text(val text: String) : ReadingValue

    public data class BodyAreas(val regions: List<RegionSeverity>) : ReadingValue
}

/** The value of one metric. The metric may have been retired since (soft versioning): it is still the metric made. */
public data class MetricReading(val metricId: String, val value: ReadingValue)

/** One illness's part of a check-in. */
public data class IllnessEntry(
    val id: String,
    val illnessId: String,
    val source: EntrySource,
    val readings: List<MetricReading>,
)

/**
 * One saved sheet. [time] is when it is about, [zoneId] the time zone it was logged in and [localDay] the local day
 * (days since 1970-01-01) worked out from both when it was saved, so a later zone change never moves it (P1 plan,
 * decision 7). [updated] is the last edit, [created] the first save. [travel] and [stress] are the quick context
 * chips.
 */
public data class CheckIn(
    val id: String,
    val personId: String,
    val time: Instant,
    val zoneId: String,
    val localDay: Long,
    val note: String?,
    val travel: Boolean,
    val stress: Boolean,
    val created: Instant,
    val updated: Instant,
    val entries: List<IllnessEntry>,
)

/** What the user enters for one illness in a sheet. */
public data class EntryDetails(val illnessId: String, val source: EntrySource, val readings: List<MetricReading>)

/** What the user enters for a sheet; the caller passes every value, the data layer sets no default. */
public data class CheckInDetails(
    val time: Instant,
    val zoneId: String,
    val note: String?,
    val travel: Boolean,
    val stress: Boolean,
    val entries: List<EntryDetails>,
)
