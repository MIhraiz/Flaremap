package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.data.UnitKey
import com.raddware.flaremap.core.data.checkin.BodyRegion
import com.raddware.flaremap.core.data.illnesses.MetricType
import kotlinx.serialization.json.JsonObject

/**
 * The rows of the check-ins CSV: one per reading, note, flag and tracker entry, so every value has its own line. A
 * tracker entry logged with a meal is in the meals file instead.
 */
internal class CheckInSheet(private val rows: StoredRows, private val cells: ExportCells) {
    private val illnesses = rows[ExportTable.Illness].associateBy { it.text("id") }
    private val metrics = rows[ExportTable.Metric].associateBy { it.text("id") }
    private val entries = rows[ExportTable.IllnessEntry].groupBy { it.text("check_in_id") }
    private val values = rows[ExportTable.MetricValue].groupBy { it.text("illness_entry_id") }
    private val regions = rows[ExportTable.RegionValue].groupBy { it.text("metric_value_id") }
    private val trackers = rows[ExportTable.TrackerEntry].filter { it.text("meal_id") == null }
        .groupBy { it.text("check_in_id") }

    fun rowsOf(personId: String?, person: String?): List<List<String?>> {
        val sheets = rows[ExportTable.CheckIn].map { it to lines(it) }
        val alone = trackers[null].orEmpty().map { it to listOf(trackerLine(it)) }
        return (sheets + alone)
            .filter { (record, _) -> record.text("person_id") == personId }
            .sortedBy { (record, _) -> record.long("time") }
            .flatMap { (record, lines) ->
                val clock = cells.local(record, "time")?.clock()
                lines.map { listOf(person, record.date("local_day"), clock) + it }
            }
    }

    /** Illness, item, value and unit of everything on one sheet. */
    private fun lines(sheet: JsonObject): List<List<String?>> {
        val id = sheet.text("id")
        return entries[id].orEmpty().flatMap(::readingLines) +
            listOfNotNull(
                sheet.text("note")?.let { line(ExportWord.CheckInNote, it) },
                flagLine(sheet, "travel", ExportWord.Travel),
                flagLine(sheet, "stress", ExportWord.StressFlag),
            ) + trackers[id].orEmpty().map(::trackerLine)
    }

    /** An entry with nothing recorded still has a line, with its illness alone. */
    private fun readingLines(entry: JsonObject): List<List<String?>> {
        val illness = illnesses[entry.text("illness_id")]?.text("name")
        val readings = values[entry.text("id")].orEmpty()
        return if (readings.isEmpty()) {
            listOf(listOf(illness, null, null, null))
        } else {
            readings.map { listOf(illness) + reading(it) }
        }
    }

    private fun reading(value: JsonObject): List<String?> {
        val metric = metrics[value.text("metric_id")]
        val type = metric?.text("type")
        val unit = if (type == MetricType.Duration.storedName) {
            cells.strings.units.name(UnitKey.Minutes)
        } else {
            metric?.text("unit")
        }
        return listOf(metric?.text("name"), text(value, type), unit)
    }

    private fun text(value: JsonObject, type: String?): String? {
        val number = value.number("number")
        return when {
            number == null -> value.text("text") ?: regionsOf(value)
            type == MetricType.YesNo.storedName -> yesOrNo(number)
            value.flag("band") -> "${plainNumber(number)}\u2013${plainNumber(number + 1)}"
            else -> plainNumber(number)
        }
    }

    private fun yesOrNo(number: Double): String =
        cells.strings.export.word(if (number == 1.0) ExportWord.Yes else ExportWord.No)

    private fun regionsOf(value: JsonObject): String? = cells.list(
        regions[value.text("id")].orEmpty().map { row ->
            row.choice("region", BodyRegion.entries, { it.storedName }, cells.strings.export::region)
                ?.let { cells.strings.export.regionSeverity(it, row.long("severity")?.toInt() ?: 0) }
        },
    )

    private fun flagLine(sheet: JsonObject, column: String, word: ExportWord): List<String?>? =
        if (sheet.flag(column)) line(word, cells.strings.export.word(ExportWord.Yes)) else null

    private fun line(word: ExportWord, value: String): List<String?> =
        listOf(null, cells.strings.export.word(word), value, null)

    private fun trackerLine(entry: JsonObject): List<String?> =
        listOf(null, cells.tracker(entry), entry.text("amount"), cells.trackerUnit(entry))
}
