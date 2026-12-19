package com.raddware.flaremap.core.data.inventory

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** The text of the entry whose stored key is in [column], or the key itself when no entry has it. */
internal fun <E> JsonObject.choice(
    column: String,
    entries: List<E>,
    storedName: (E) -> String,
    text: (E) -> String?,
): String? {
    val stored = text(column)
    val entry = entries.firstOrNull { storedName(it) == stored }
    return if (entry == null) stored else text(entry)
}

internal fun JsonObject.text(column: String): String? = getValue(column).jsonPrimitive.contentOrNull

internal fun JsonObject.long(column: String): Long? = getValue(column).jsonPrimitive.longOrNull

internal fun JsonObject.number(column: String): Double? = getValue(column).jsonPrimitive.doubleOrNull

internal fun JsonObject.flag(column: String): Boolean = long(column) == 1L

/** The date of a stored day (days since 1970-01-01), as 2026-12-18. */
internal fun JsonObject.date(column: String): String? = long(column)?.let { LocalDate.fromEpochDays(it).toString() }
