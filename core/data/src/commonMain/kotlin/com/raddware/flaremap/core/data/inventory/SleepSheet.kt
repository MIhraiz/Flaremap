package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.data.sleep.DayKind
import com.raddware.flaremap.core.data.sleep.SleepTag
import kotlinx.serialization.json.JsonObject
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

private const val NIGHT_ONLY_COLUMNS = 5

/** The rows of the sleep CSV: one per night and one per nap. */
internal class SleepSheet(private val rows: StoredRows, private val cells: ExportCells) {
    private val kinds = cells.strings.export.kinds
    private val illnessNames = rows[ExportTable.Illness].associate { it.text("id") to it.text("name") }
    private val tagsOf = rows[ExportTable.NightTag].groupBy { it.text("night_id") }

    fun rowsOf(personId: String?, person: String?): List<List<String?>> {
        val nights = rows[ExportTable.Night].filter { it.text("person_id") == personId }
            .map { it.long("bed") to night(it) }
        val naps = rows[ExportTable.Nap].filter { it.text("person_id") == personId }
            .map { it.long("start_time") to nap(it) }
        return (nights + naps).sortedBy { (start, _) -> start }.map { (_, values) -> listOf(person) + values }
    }

    private fun night(row: JsonObject): List<String?> {
        val tags = tagsOf[row.text("id")].orEmpty()
            .map { it.choice("tag", SleepTag.entries, { tag -> tag.storedName }, kinds::sleepTag) }
        val length = ((row.long("wake") ?: 0) - (row.long("bed") ?: 0)).milliseconds
        return listOf(
            cells.strings.export.word(ExportWord.Night),
            row.date("wake_day"),
            cells.local(row, "bed")?.dateAndClock(),
            cells.local(row, "wake")?.dateAndClock(),
            length.inWholeMinutes.toString(),
            row.text("quality"),
            row.text("wakings"),
            illnessNames[row.text("woke_for_illness_id")],
            cells.list(tags),
            row.choice("day_kind", DayKind.entries, { it.storedName }, kinds::dayKind),
        )
    }

    private fun nap(row: JsonObject): List<String?> {
        val length = (row.long("minutes") ?: 0).minutes
        return listOf(
            cells.strings.export.word(ExportWord.Nap),
            row.date("local_day"),
            cells.local(row, "start_time")?.dateAndClock(),
            cells.local(row, "start_time", after = length)?.dateAndClock(),
            row.text("minutes"),
        ) + List(NIGHT_ONLY_COLUMNS) { null }
    }
}
