package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.DataStrings
import com.raddware.flaremap.core.data.UnitKey
import com.raddware.flaremap.core.data.unitKeyOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val SUPPORTED_VERSION = 1

private val strictJson = Json { ignoreUnknownKeys = false }

/** A template as the file gives it: keys only (L10N-06). [inLanguage] gives it its names. */
internal data class TemplateDefinition(val key: TemplateKey, val draft: Boolean, val metrics: List<MetricDefinition>)

/** A metric of a [TemplateDefinition]; [unit] is set only on a type that has one. */
internal data class MetricDefinition(
    val key: MetricKey,
    val type: MetricType,
    val required: Boolean,
    val direction: MetricDirection,
    val unit: UnitKey?,
)

/**
 * This template with its names in the language of [strings]. A unit is copied as its name for several ("puffs"),
 * which is what the user would type for a metric of their own.
 */
internal fun TemplateDefinition.inLanguage(strings: DataStrings): IllnessTemplate = IllnessTemplate(
    key = key.storedName,
    name = strings.templates.template(key),
    draft = draft,
    metrics = metrics.map { metric ->
        MetricDetails(
            type = metric.type,
            name = strings.templates.metric(metric.key),
            required = metric.required,
            direction = metric.direction,
            unit = metric.unit?.let(strings.units::name),
        )
    },
)

/**
 * Reads the template file (ARCH-04): JSON of the shape `{ "version": 1, "templates": [ { "key", "draft", "metrics":
 * [ { "key", "type", "required"?, "direction", "unit"? } ] } ] }`; `required` is false when left out. The file is
 * strict and carries keys, not names (L10N-06). Anything that does not fit is `AppError.Invalid` and nothing is
 * returned: malformed JSON, an unknown field, version, template key, metric key, type, direction or unit, a repeated
 * template key, a repeated metric key within a template, a direction on a type without one or none on a type with
 * one, or a unit on a type without one. A template with no metrics is allowed. That each name is valid as stored is
 * a test over both languages, since the names are no longer in the file.
 */
internal object TemplateParser {
    fun parse(text: String): Outcome<List<TemplateDefinition>> {
        val file = try {
            strictJson.decodeFromString<TemplateFile>(text)
        } catch (_: SerializationException) {
            return Outcome.Failure(AppError.Invalid)
        }
        val templates = file.templates.map { it.toDefinitionOrNull() }.takeIf { all -> all.none { it == null } }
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
private class TemplateEntry(val key: String, val draft: Boolean, val metrics: List<MetricEntry>)

@Serializable
private class MetricEntry(
    val key: String,
    val type: String,
    val direction: String,
    val required: Boolean = false,
    val unit: String? = null,
)

private fun TemplateEntry.toDefinitionOrNull(): TemplateDefinition? {
    val templateKey = templateKeyOrNull(key)
    val definitions = metrics.map { it.toDefinitionOrNull() }.takeIf { all -> all.none { it == null } }
    val keysAreUnique = metrics.map { it.key }.let { it.size == it.toSet().size }
    return if (templateKey != null && definitions != null && keysAreUnique) {
        TemplateDefinition(templateKey, draft, definitions.filterNotNull())
    } else {
        null
    }
}

private fun MetricEntry.toDefinitionOrNull(): MetricDefinition? {
    val metricKey = metricKeyOrNull(key)
    val metricType = MetricType.entries.firstOrNull { it.storedName == type }
    val metricDirection = MetricDirection.entries.firstOrNull { it.storedName == direction }
    val unitKey = unit?.let(::unitKeyOrNull)
    val unitIsKnown = unit == null || unitKey != null
    if (metricKey == null || metricType == null || metricDirection == null) return null
    val directionFits = metricType.hasDirection == (metricDirection != MetricDirection.None)
    val unitFits = unitIsKnown && (unitKey == null || metricType.hasUnit)
    return MetricDefinition(metricKey, metricType, required, metricDirection, unitKey)
        .takeIf { directionFits && unitFits }
}
