package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.data.DataStrings
import com.raddware.flaremap.core.data.meals.starterTagKeyOrNull
import com.raddware.flaremap.core.data.trackers.TrackerDefinition
import kotlinx.datetime.IllegalTimeZoneException
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonObject
import kotlin.time.Duration
import kotlin.time.Instant

private const val MINUTES_PER_HOUR = 60
private const val TWO_DIGITS = 2

/**
 * Turns stored values into the text of a CSV cell. A stored key the app does not know is written as it is stored, so
 * no record is left out of the export.
 *
 * @param zone the device's zone, for a time stored without one.
 */
internal class ExportCells(
    val strings: DataStrings,
    private val trackers: Map<String, TrackerDefinition>,
    private val zone: TimeZone,
) {
    fun heads(vararg columns: ExportColumn): List<String> = columns.map(strings.export::column)

    fun yesOrNo(row: JsonObject, column: String): String =
        strings.export.word(if (row.flag(column)) ExportWord.Yes else ExportWord.No)

    /** The day a time without a zone fell on, on this device. */
    fun day(row: JsonObject, column: String): String? = row.long(column)?.let { at(it, zone).date.toString() }

    /** The local date and time [column] had in the zone stored with it, or the one [after] it. */
    fun local(row: JsonObject, column: String, after: Duration = Duration.ZERO): LocalDateTime? =
        row.long(column)?.let { at(it + after.inWholeMilliseconds, zoneOf(row.text("zone_id"))) }

    fun tracker(entry: JsonObject): String? {
        val definition = trackers[entry.text("tracker_key")]
        return definition?.let { strings.trackers.tracker(it.key) } ?: entry.text("tracker_key")
    }

    fun trackerUnit(entry: JsonObject): String? = trackers[entry.text("tracker_key")]?.unit?.let(strings.units::name)

    /** A tracker with its amount, such as "Water: 2 glasses". */
    fun trackerAmount(entry: JsonObject): String? = tracker(entry)?.let { name ->
        val unit = trackers[entry.text("tracker_key")]?.unit
        strings.export.trackerAmount(name, unit, entry.long("amount")?.toInt() ?: 0)
    }

    /** A list inside one cell; `null` when there is nothing in it. */
    fun list(items: List<String?>): String? =
        items.filterNotNull().takeIf { it.isNotEmpty() }?.let(strings.export::list)

    /** A food tag's typed name, or its starter name in the export's language. */
    fun tag(row: JsonObject): String? = row.text("name")
        ?: row.text("starter_key")?.let { key -> starterTagKeyOrNull(key)?.let(strings.tags::tag) ?: key }

    private fun zoneOf(id: String?): TimeZone = try {
        if (id == null) zone else TimeZone.of(id)
    } catch (_: IllegalTimeZoneException) {
        zone
    }

    private fun at(milliseconds: Long, zone: TimeZone): LocalDateTime =
        Instant.fromEpochMilliseconds(milliseconds).toLocalDateTime(zone)
}

/** A clock time of a stored minute of the day, as 08:00. */
internal fun JsonObject.minuteOfDay(column: String): String? =
    long(column)?.toInt()?.let { clock(it / MINUTES_PER_HOUR, it % MINUTES_PER_HOUR) }

/** 08:30. */
internal fun LocalDateTime.clock(): String = clock(hour, minute)

/** 2026-12-18 08:30, which a spreadsheet reads as a date and time. */
internal fun LocalDateTime.dateAndClock(): String = "$date ${clock()}"

private fun clock(hour: Int, minute: Int): String = "${twoDigits(hour)}:${twoDigits(minute)}"

private fun twoDigits(number: Int): String = number.toString().padStart(TWO_DIGITS, '0')

/** 7.0 as 7, and 6.5 as it is. */
internal fun plainNumber(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
