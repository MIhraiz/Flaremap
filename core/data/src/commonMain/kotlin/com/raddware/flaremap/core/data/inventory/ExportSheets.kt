package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.meals.Portion
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.treatments.DoseStatus
import com.raddware.flaremap.core.data.treatments.TreatmentKind
import kotlinx.serialization.json.JsonObject

/**
 * The CSV files of the export, one per category, for reading in a spreadsheet: names in place of ids, everyone in
 * position order and each person's records oldest first. The JSON file is the complete copy.
 */
internal class ExportSheets(private val rows: StoredRows, private val cells: ExportCells) {
    private val kinds = cells.strings.export.kinds
    private val people = rows[ExportTable.Person].sortedBy { it.long("position") }
    private val illnessNames = rows[ExportTable.Illness].associate { it.text("id") to it.text("name") }

    /** Every file's name, without its extension, and its rows, the heads first. */
    fun all(): Map<String, List<List<String?>>> = mapOf(
        "people" to people(),
        "illnesses" to illnesses(),
        "check-ins" to checkIns(),
        "meals" to meals(),
        "sleep" to sleep(),
        "treatments" to treatments(),
    )

    private fun people(): List<List<String?>> = listOf(
        cells.heads(ExportColumn.Person, ExportColumn.Relation, ExportColumn.Hidden, ExportColumn.Added),
    ) + people.map { row ->
        listOf(
            row.text("name"),
            row.choice("relation", Relation.entries, { it.storedName }, kinds::relation),
            cells.yesOrNo(row, "hidden"),
            cells.day(row, "created_at"),
        )
    }

    /** One row per metric, and one for an illness that has none. */
    private fun illnesses(): List<List<String?>> {
        val metrics = rows[ExportTable.Metric].groupBy { it.text("illness_id") }
        return listOf(
            cells.heads(
                ExportColumn.Person,
                ExportColumn.Illness,
                ExportColumn.Added,
                ExportColumn.Archived,
                ExportColumn.Metric,
                ExportColumn.Type,
                ExportColumn.Unit,
                ExportColumn.Direction,
                ExportColumn.Required,
                ExportColumn.Retired,
            ),
        ) + ofEveryone(ExportTable.Illness, "position") { person, row ->
            val illness =
                listOf(person, row.text("name"), cells.day(row, "created_at"), cells.day(row, "archived_at"))
            metrics[row.text("id")].orEmpty().sortedBy { it.long("position") }.map { illness + metric(it) }
                .ifEmpty { listOf(illness + List(METRIC_COLUMNS) { null }) }
        }
    }

    private fun metric(row: JsonObject): List<String?> = listOf(
        row.text("name"),
        row.choice("type", MetricType.entries, { it.storedName }, kinds::metricType),
        row.text("unit"),
        row.choice("direction", MetricDirection.entries, { it.storedName }, kinds::direction),
        cells.yesOrNo(row, "required"),
        cells.day(row, "retired_at"),
    )

    private fun checkIns(): List<List<String?>> {
        val sheet = CheckInSheet(rows, cells)
        return listOf(
            cells.heads(
                ExportColumn.Person,
                ExportColumn.Date,
                ExportColumn.Time,
                ExportColumn.Illness,
                ExportColumn.Item,
                ExportColumn.Value,
                ExportColumn.Unit,
            ),
        ) + people.flatMap { sheet.rowsOf(it.text("id"), it.text("name")) }
    }

    private fun meals(): List<List<String?>> {
        val tags = rows[ExportTable.FoodTag].associateBy { it.text("id") }
        val mealTags = rows[ExportTable.MealTag].groupBy { it.text("meal_id") }
        val drinks = rows[ExportTable.TrackerEntry].groupBy { it.text("meal_id") }
        return listOf(
            cells.heads(
                ExportColumn.Person,
                ExportColumn.Date,
                ExportColumn.Time,
                ExportColumn.Meal,
                ExportColumn.Portion,
                ExportColumn.Tags,
                ExportColumn.Drinks,
                ExportColumn.EatingOut,
            ),
        ) + ofEveryone(ExportTable.Meal, "time") { person, row ->
            val id = row.text("id")
            val tagNames = mealTags[id].orEmpty().map { tag -> tags[tag.text("tag_id")]?.let(cells::tag) }
            listOf(
                listOf(
                    person,
                    row.date("local_day"),
                    cells.local(row, "time")?.clock(),
                    row.text("name"),
                    row.choice("portion", Portion.entries, { it.storedName }, kinds::portion),
                    cells.list(tagNames),
                    cells.list(drinks[id].orEmpty().map(cells::trackerAmount)),
                    cells.yesOrNo(row, "eating_out"),
                ),
            )
        }
    }

    private fun sleep(): List<List<String?>> = listOf(
        cells.heads(
            ExportColumn.Person,
            ExportColumn.Type,
            ExportColumn.Date,
            ExportColumn.Start,
            ExportColumn.End,
            ExportColumn.Minutes,
            ExportColumn.Quality,
            ExportColumn.Wakings,
            ExportColumn.WokeBecauseOf,
            ExportColumn.Tags,
            ExportColumn.DayType,
        ),
    ) + SleepSheet(rows, cells).let { sheet -> people.flatMap { sheet.rowsOf(it.text("id"), it.text("name")) } }

    /** One row per dose, and one for a treatment that has none. */
    private fun treatments(): List<List<String?>> {
        val doses = rows[ExportTable.Dose].groupBy { it.text("treatment_id") }
        val links = rows[ExportTable.TreatmentIllness].groupBy { it.text("treatment_id") }
        return listOf(
            cells.heads(
                ExportColumn.Person,
                ExportColumn.Treatment,
                ExportColumn.Type,
                ExportColumn.DoseNote,
                ExportColumn.Illnesses,
                ExportColumn.AsNeeded,
                ExportColumn.StartDate,
                ExportColumn.StopDate,
                ExportColumn.Date,
                ExportColumn.ScheduledTime,
                ExportColumn.Status,
                ExportColumn.MarkedAt,
                ExportColumn.Reason,
            ),
        ) + ofEveryone(ExportTable.Treatment, "start_day") { person, row ->
            val id = row.text("id")
            val treatment = listOf(
                person,
                row.text("name"),
                row.choice("kind", TreatmentKind.entries, { it.storedName }, kinds::treatmentKind),
                row.text("dose_note"),
                cells.list(links[id].orEmpty().map { illnessNames[it.text("illness_id")] }),
                cells.yesOrNo(row, "as_needed"),
                row.date("start_day"),
                row.date("stop_day"),
            )
            doses[id].orEmpty().sortedBy { it.long("marked_at") }.map { treatment + dose(it) }
                .ifEmpty { listOf(treatment + List(DOSE_COLUMNS) { null }) }
        }
    }

    private fun dose(row: JsonObject): List<String?> = listOf(
        row.date("local_day"),
        row.minuteOfDay("scheduled_minute"),
        row.choice("status", DoseStatus.entries, { it.storedName }, kinds::doseStatus),
        cells.local(row, "marked_at")?.dateAndClock(),
        row.text("reason"),
    )

    /** The lines [lines] gives for each row of [table], person by person and in the order of [orderedBy]. */
    private fun ofEveryone(
        table: ExportTable,
        orderedBy: String,
        lines: (person: String?, row: JsonObject) -> List<List<String?>>,
    ): List<List<String?>> = people.flatMap { person ->
        rows[table].of(person).sortedBy { it.long(orderedBy) }.flatMap { lines(person.text("name"), it) }
    }
}

private const val METRIC_COLUMNS = 6
private const val DOSE_COLUMNS = 5

private fun List<JsonObject>.of(person: JsonObject): List<JsonObject> =
    filter { it.text("person_id") == person.text("id") }
