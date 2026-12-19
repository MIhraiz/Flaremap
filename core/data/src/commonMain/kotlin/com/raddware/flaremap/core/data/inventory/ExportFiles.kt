package com.raddware.flaremap.core.data.inventory

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.time.Instant

/** The version of the JSON file's layout; it goes up when the layout, not the tables, changes (ADR 0006). */
internal const val EXPORT_FORMAT: Int = 1

/** The JSON file, then one CSV file per category, each named for [day]. */
internal fun exportFiles(rows: StoredRows, cells: ExportCells, now: Instant, day: String): List<ExportedFile> {
    val json = ExportedFile("flaremap-$day.json", "application/json", exportJson(rows, now).encodeToByteArray())
    return listOf(json) + ExportSheets(rows, cells).all().map { (name, sheet) ->
        ExportedFile("flaremap-$day-$name.csv", "text/csv", csvText(sheet).encodeToByteArray())
    }
}

/** Every table with its rows, each row with its columns as they are stored, so a restore can put them back. */
private fun exportJson(rows: StoredRows, now: Instant): String = buildJsonObject {
    put("app", "Flaremap")
    put("format", EXPORT_FORMAT)
    put("schema", rows.schemaVersion)
    put("exported", now.toString())
    putJsonObject("tables") {
        ExportTable.entries.forEach { put(it.storedName, JsonArray(rows[it])) }
    }
}.toString()
