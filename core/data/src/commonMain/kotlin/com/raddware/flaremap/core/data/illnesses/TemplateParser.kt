package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val SUPPORTED_VERSION = 1

private val strictJson = Json { ignoreUnknownKeys = false }

/**
 * Reads the template file (ARCH-04): JSON of the shape `{ "version": 1, "templates": [ { "key", "name", "draft",
 * "metrics": [ { "type", "name", "required"?, "direction", "unit"? } ] } ] }`; `required` is false when left out. The
 * file is strict. Anything that does not fit is `AppError.Invalid` and nothing is returned: malformed JSON, an unknown
 * field, version, type or direction, a blank or repeated key, a blank name, a repeated metric name within a template,
 * or a metric that is not already as [IllnessRules.validMetric] would store it (so the file cannot rely on silent
 * changes). A template with no metrics is allowed.
 */
public object TemplateParser {
    public fun parse(text: String): Outcome<List<IllnessTemplate>> {
        val file = try {
            strictJson.decodeFromString<TemplateFile>(text)
        } catch (_: SerializationException) {
            return Outcome.Failure(AppError.Invalid)
        }
        val templates = file.templates.map { it.toTemplateOrNull() }.takeIf { all -> all.none { it == null } }
        val keys = templates?.mapNotNull { it?.key }.orEmpty()
        return if (file.version == SUPPORTED_VERSION && templates != null && keys.size == keys.toSet().size) {
            Outcome.Success(templates.filterNotNull())
        } else {
            Outcome.Failure(AppError.Invalid)
        }
    }
}

@Serializable
private class TemplateFile(val version: Int, val templates: List<TemplateEntry>)

@Serializable
private class TemplateEntry(val key: String, val name: String, val draft: Boolean, val metrics: List<MetricEntry>)

@Serializable
private class MetricEntry(
    val type: String,
    val name: String,
    val direction: String,
    val required: Boolean = false,
    val unit: String? = null,
)

private fun TemplateEntry.toTemplateOrNull(): IllnessTemplate? {
    val details = metrics.map { it.toDetailsOrNull() }.takeIf { all -> all.none { it == null } }
    val namesAreUnique = metrics.map { it.name }.let { it.size == it.toSet().size }
    val named = IllnessRules.validName(name) == name && key.isNotBlank() && key == key.trim()
    return if (details != null && namesAreUnique && named) {
        IllnessTemplate(key, name, draft, details.filterNotNull())
    } else {
        null
    }
}

private fun MetricEntry.toDetailsOrNull(): MetricDetails? {
    val metricType = MetricType.entries.firstOrNull { it.storedName == type }
    val metricDirection = MetricDirection.entries.firstOrNull { it.storedName == direction }
    if (metricType == null || metricDirection == null) return null
    val declared = MetricDetails(metricType, name, required, metricDirection, unit)
    return IllnessRules.validMetric(declared)?.takeIf { it == declared }
}
