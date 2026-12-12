package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val SUPPORTED_VERSION = 1

private val strictJson = Json { ignoreUnknownKeys = false }

/**
 * Reads the starter tag file (ARCH-04): JSON of the shape `{ "version": 1, "tags": [ { "key" } ] }`. The file is
 * strict and carries keys, not names (L10N-06). Anything that does not fit is `AppError.Invalid` and nothing is
 * returned: malformed JSON, an unknown field or version, a key [StarterTagKey] does not have, or a repeated key. That
 * the names are valid and unique in every language is a test over `DataStrings`, since they are no longer in the file.
 */
internal object StarterTagParser {
    fun parse(text: String): Outcome<List<StarterTagKey>> {
        val file = try {
            strictJson.decodeFromString<StarterTagFile>(text)
        } catch (_: SerializationException) {
            return Outcome.Failure(AppError.Invalid)
        }
        val keys = file.tags.map { starterTagKeyOrNull(it.key) }
        val known = keys.filterNotNull()
        return if (file.version == SUPPORTED_VERSION && known.size == keys.size && known.toSet().size == known.size) {
            Outcome.Success(known)
        } else {
            Outcome.Failure(AppError.Invalid)
        }
    }
}

@Serializable
private class StarterTagFile(val version: Int, val tags: List<StarterTagEntry>)

@Serializable
private class StarterTagEntry(val key: String)
