package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val SUPPORTED_VERSION = 1

private val strictJson = Json { ignoreUnknownKeys = false }

private val keyPattern = Regex("[a-z][a-z0-9_]*")

/**
 * Reads the starter tag file (ARCH-04): JSON of the shape `{ "version": 1, "tags": [ { "key", "name" } ] }`. The file
 * is strict. Anything that does not fit is `AppError.Invalid` and nothing is returned: malformed JSON, an unknown
 * field or version, a key that is not lower snake case, a name [TagRules.validName] would change, or a repeated key
 * or name (names compared by [TagRules.key]).
 */
public object StarterTagParser {
    public fun parse(text: String): Outcome<List<StarterTag>> {
        val file = try {
            strictJson.decodeFromString<StarterTagFile>(text)
        } catch (_: SerializationException) {
            return Outcome.Failure(AppError.Invalid)
        }
        val tags = file.tags.map { StarterTag(it.key, it.name) }
        val fits = tags.all { keyPattern.matches(it.key) && TagRules.validName(it.name) == it.name }
        val unique = tags.map { it.key }.toSet().size == tags.size &&
            tags.map { TagRules.key(it.name) }.toSet().size == tags.size
        return if (file.version == SUPPORTED_VERSION && fits && unique) {
            Outcome.Success(tags)
        } else {
            Outcome.Failure(AppError.Invalid)
        }
    }
}

@Serializable
private class StarterTagFile(val version: Int, val tags: List<StarterTagEntry>)

@Serializable
private class StarterTagEntry(val key: String, val name: String)
