package com.raddware.flaremap.core.data.trackers

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.unitKeyOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val SUPPORTED_VERSION = 1

private val strictJson = Json { ignoreUnknownKeys = false }

/**
 * Reads the tracker definition file (ARCH-04): JSON of the shape `{ "version": 1, "trackers": [ { "key", "style",
 * "unit"? } ] }`. The file is strict. Anything that does not fit is `AppError.Invalid` and nothing is returned:
 * malformed JSON, an unknown field, version, style, tracker key or unit (each key maps to [TrackerKey] or `UnitKey`,
 * L10N-06), a repeated key, a unit on a style that has none, or no unit on a counter or a duration.
 */
internal object TrackerParser {
    fun parse(text: String): Outcome<List<TrackerDefinition>> {
        val file = try {
            strictJson.decodeFromString<TrackerFile>(text)
        } catch (_: SerializationException) {
            return Outcome.Failure(AppError.Invalid)
        }
        val definitions = file.trackers.map { it.toDefinitionOrNull() }.takeIf { all -> all.none { it == null } }
        val keys = definitions?.mapNotNull { it?.key }.orEmpty()
        return if (file.version == SUPPORTED_VERSION && definitions != null && keys.size == keys.toSet().size) {
            Outcome.Success(definitions.filterNotNull())
        } else {
            Outcome.Failure(AppError.Invalid)
        }
    }
}

@Serializable
private class TrackerFile(val version: Int, val trackers: List<TrackerFileEntry>)

@Serializable
private class TrackerFileEntry(val key: String, val style: String, val unit: String? = null)

private fun TrackerFileEntry.toDefinitionOrNull(): TrackerDefinition? {
    val trackerKey = TrackerKey.entries.firstOrNull { it.storedName == key }
    val inputStyle = InputStyle.entries.firstOrNull { it.storedName == style }
    val unitKey = unit?.let(::unitKeyOrNull)
    val needsUnit = inputStyle == InputStyle.Counter || inputStyle == InputStyle.Duration
    val unitFits = (unitKey != null) == needsUnit && (unit == null || unitKey != null)
    return if (trackerKey != null && inputStyle != null && unitFits) {
        TrackerDefinition(trackerKey, inputStyle, unitKey)
    } else {
        null
    }
}
