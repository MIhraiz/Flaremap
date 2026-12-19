package com.raddware.flaremap.core.data.inventory

import androidx.room3.PooledConnection
import androidx.room3.deferredTransaction
import androidx.room3.useReaderConnection
import androidx.sqlite.SQLITE_DATA_FLOAT
import androidx.sqlite.SQLITE_DATA_INTEGER
import androidx.sqlite.SQLITE_DATA_NULL
import androidx.sqlite.SQLITE_DATA_TEXT
import androidx.sqlite.SQLiteStatement
import com.raddware.flaremap.core.data.AppDatabase
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.koin.core.annotation.Single

/** Every row of every table, each a JSON object of its columns, and the version of the schema they are in. */
internal class StoredRows(val schemaVersion: Int, val tables: Map<ExportTable, List<JsonObject>>) {
    /** The rows of [table]; none when it is empty. */
    operator fun get(table: ExportTable): List<JsonObject> = tables[table].orEmpty()
}

/** Reads everything the database holds, for the export. */
internal interface DataExportReader {
    /** Reads every table as of one moment, telling [onProgress] after each one that has rows. */
    suspend fun read(onProgress: (ExportProgress) -> Unit): StoredRows
}

/**
 * [DataExportReader] in one read transaction, so a write meanwhile is in none of the tables or in all. It reads by
 * column name and stored type, not through the entities, so a column added to a table is in the export by itself. It
 * covers everyone, not one person: a named exception to DATA-04 (S887).
 */
@Single
internal class RoomDataExportReader(private val database: AppDatabase) : DataExportReader {
    override suspend fun read(onProgress: (ExportProgress) -> Unit): StoredRows =
        database.useReaderConnection { connection ->
            connection.deferredTransaction {
                val total = ExportTable.entries.sumOf { number("SELECT COUNT(*) FROM ${it.storedName}") }
                var read = 0
                val tables = ExportTable.entries.associateWith { table ->
                    rows(table).also { rows ->
                        read += rows.size
                        if (rows.isNotEmpty()) onProgress(ExportProgress(read, total))
                    }
                }
                StoredRows(number("PRAGMA user_version"), tables)
            }
        }
}

private suspend fun PooledConnection.number(sql: String): Int = usePrepared(sql) { statement ->
    statement.step()
    statement.getLong(0).toInt()
}

private suspend fun PooledConnection.rows(table: ExportTable): List<JsonObject> =
    usePrepared("SELECT * FROM ${table.storedName} ORDER BY rowid") { statement ->
        val columns = statement.getColumnNames()
        buildList {
            while (statement.step()) {
                add(JsonObject(columns.withIndex().associate { (index, name) -> name to statement.value(index) }))
            }
        }
    }

private fun SQLiteStatement.value(index: Int): JsonElement = when (val type = getColumnType(index)) {
    SQLITE_DATA_NULL -> JsonNull
    SQLITE_DATA_INTEGER -> JsonPrimitive(getLong(index))
    SQLITE_DATA_FLOAT -> JsonPrimitive(getDouble(index))
    SQLITE_DATA_TEXT -> JsonPrimitive(getText(index))
    else -> error("column type $type has no place in the export")
}
