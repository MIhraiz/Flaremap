package com.raddware.flaremap.core.data.inventory

import androidx.room3.PooledConnection
import androidx.room3.useReaderConnection
import androidx.room3.useWriterConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The JSON file of the export against the database it came from (I3, 16-b8). */
class DataExportTest {
    @Test
    fun theExportListsEveryTable() = withDatabase { database ->
        val tables = database.useReaderConnection { connection ->
            connection.usePrepared(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                    "AND name NOT IN ('room_master_table', 'android_metadata') ORDER BY name",
            ) { statement -> buildList { while (statement.step()) add(statement.getText(0)) } }
        }

        assertEquals(tables, ExportTable.entries.map { it.storedName }.sorted())
    }

    @Test
    fun theFixtureSetsEveryColumnOfEveryTable() = withDatabase { database ->
        database.fillEveryTable()
        val rows = RoomDataExportReader(database).read {}

        ExportTable.entries.forEach { table ->
            assertTrue(rows[table].isNotEmpty(), "$table has no row")
            rows[table].first().keys.forEach { column ->
                assertTrue(rows[table].any { it[column] != JsonNull }, "$table.$column is never set")
            }
        }
    }

    @Test
    fun theJsonHoldsTheValuesAsTheyAreStored() = withDatabase { database ->
        database.fillEveryTable()

        val json = database.exportedJson()

        assertEquals(JsonPrimitive("Flaremap"), json["app"])
        assertEquals(JsonPrimitive(1), json["format"])
        assertEquals(JsonPrimitive(1), json["schema"])
        assertEquals(JsonPrimitive("2026-12-18T22:30:00Z"), json["exported"])
        assertEquals(
            Json.parseToJsonElement(
                """
                {"id": "alex", "name": "Alex, \"Al\"", "accent": "blue", "shape": "pill", "relation": "cared_for",
                 "position": 1, "hidden": 1, "created_at": $MORNING}
                """,
            ),
            json.rows(ExportTable.Person)[1],
        )
        val readings = json.rows(ExportTable.MetricValue)
        assertEquals(listOf("7.0", "3.0", "null", "null", "1.0"), readings.map { it["number"].toString() })
        assertEquals(JsonPrimitive("=SUM(A1)"), readings[3]["text"])
    }

    @Test
    fun anExportReadBackIntoANewDatabaseIsTheSameData() = withDatabase { database ->
        database.fillEveryTable()
        val json = database.exportedJson()

        withNewDatabase { restored ->
            ExportTable.entries.forEach { table -> restored.insert(table, json.rows(table)) }

            val original = RoomDataExportReader(database).read {}
            val copy = RoomDataExportReader(restored).read {}
            ExportTable.entries.forEach { assertEquals(original[it], copy[it], "$it") }
        }
    }

    @Test
    fun aWriteDuringTheReadIsNotHalfInTheExport() = withDatabase { database ->
        database.fillEveryTable()
        val file = database.useReaderConnection { connection ->
            connection.usePrepared("PRAGMA database_list") { statement ->
                statement.step()
                statement.getText(2)
            }
        }
        var written = false

        val rows = RoomDataExportReader(database).read {
            if (!written) {
                written = true
                BundledSQLiteDriver().open(file).use { other -> other.execSQL("DELETE FROM nap") }
            }
        }

        assertTrue(written)
        assertEquals(1, rows[ExportTable.Nap].size)
        assertEquals(0, RoomDataExportReader(database).read {}[ExportTable.Nap].size)
    }

    @Test
    fun theProgressGoesUpToEveryRow() = withDatabase { database ->
        val empty = mutableListOf<ExportProgress>()
        RoomDataExportReader(database).read { empty += it }
        assertEquals(emptyList(), empty)

        database.fillEveryTable()
        val seen = mutableListOf<ExportProgress>()
        val rows = RoomDataExportReader(database).read { seen += it }

        val total = ExportTable.entries.sumOf { rows[it].size }
        assertEquals(ExportTable.entries.size, seen.size)
        assertEquals(ExportProgress(1, total), seen.first())
        assertEquals(ExportProgress(total, total), seen.last())
        assertEquals(seen.sortedBy { it.done }, seen)
    }

    private suspend fun AppDatabase.exportedJson(): JsonObject {
        val file = exportFiles(RoomDataExportReader(this).read {}, cells(AppLanguage.English), EVENING, "2026-12-19")
            .first()
        return Json.parseToJsonElement(file.content().decodeToString()).jsonObject
    }

    private fun JsonObject.rows(table: ExportTable): List<JsonObject> =
        getValue("tables").jsonObject.getValue(table.storedName).jsonArray.map { it.jsonObject }

    /** Puts [rows] back as a restore would, with the foreign keys checked. */
    private suspend fun AppDatabase.insert(table: ExportTable, rows: List<JsonObject>) {
        execute("PRAGMA foreign_keys = ON")
        useWriterConnection { connection -> rows.forEach { connection.insert(table, it) } }
    }

    private suspend fun PooledConnection.insert(table: ExportTable, row: JsonObject) {
        val places = row.keys.joinToString { "?" }
        usePrepared("INSERT INTO ${table.storedName} (${row.keys.joinToString()}) VALUES ($places)") { statement ->
            row.values.forEachIndexed { index, value -> statement.bind(index + 1, value.jsonPrimitive) }
            statement.step()
        }
    }

    private fun SQLiteStatement.bind(index: Int, value: JsonPrimitive) = when {
        value is JsonNull -> bindNull(index)
        value.isString -> bindText(index, value.content)
        '.' in value.content -> bindDouble(index, value.content.toDouble())
        else -> bindLong(index, value.long)
    }
}
