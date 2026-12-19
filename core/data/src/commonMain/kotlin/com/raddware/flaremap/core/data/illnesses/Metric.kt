package com.raddware.flaremap.core.data.illnesses

import kotlin.time.Instant

/**
 * The eight metric types (SPEC A2). [hasDirection] says whether "lower or higher is better" applies (scale, count
 * and duration); [hasUnit] whether the metric has a unit (count only). [storedName] never changes.
 */
public enum class MetricType(
    internal val storedName: String,
    public val hasDirection: Boolean,
    public val hasUnit: Boolean,
) {
    Scale("scale", hasDirection = true, hasUnit = false),
    YesNo("yes_no", hasDirection = false, hasUnit = false),
    Count("count", hasDirection = true, hasUnit = true),
    Duration("duration", hasDirection = true, hasUnit = false),
    Bristol("bristol", hasDirection = false, hasUnit = false),
    BodyArea("body_area", hasDirection = false, hasUnit = false),
    Photo("photo", hasDirection = false, hasUnit = false),
    Note("note", hasDirection = false, hasUnit = false),
}

/** Which way is better, for charts. Types without a direction always have [None]. [storedName] never changes. */
public enum class MetricDirection(internal val storedName: String) {
    Lower("lower"),
    Higher("higher"),
    None("none"),
}

/**
 * One thing an illness records. A metric is never deleted: removing it, or changing its type or unit, retires it
 * ([retiredAt]) so entries keep the metric they were made with (soft versioning). The one exception is an illness that
 * onboarding takes back, whose metrics go with it (`OnboardingIllnesses`). The metric that took over from a retired one
 * names it in [replacesMetricId].
 */
public data class Metric(
    val id: String,
    val illnessId: String,
    val type: MetricType,
    val name: String,
    val required: Boolean,
    val direction: MetricDirection,
    val unit: String?,
    val position: Int,
    val retiredAt: Instant?,
    val replacesMetricId: String?,
) {
    val isRetired: Boolean get() = retiredAt != null
}

/**
 * What the user enters for a metric. [direction] and [unit] are normalised when it is saved (see
 * [IllnessRules.validMetric]), so a screen may pass what the user last picked.
 */
public data class MetricDetails(
    val type: MetricType,
    val name: String,
    val required: Boolean,
    val direction: MetricDirection,
    val unit: String?,
)

/**
 * The result of saving an illness's metrics. A refusal for a reason the screen can explain is a result, not an error
 * (decision S80), so the screen can name the metric to change.
 */
public sealed interface MetricSave<out T> {
    public data class Saved<out T>(val value: T) : MetricSave<T>

    /**
     * Two of the illness's active metrics would have the name [name] ([IllnessRules.repeatedName]), so nothing was
     * saved (owner, 2026-12-19, S856).
     */
    public data class NameTaken(val name: String) : MetricSave<Nothing>
}

/**
 * One metric of an illness being edited, in its new place ([IllnessRepository.saveEdits]): [metricId] names the active
 * metric it saves over, or is `null` for a metric to add.
 */
public data class EditedMetric(val metricId: String?, val details: MetricDetails)
