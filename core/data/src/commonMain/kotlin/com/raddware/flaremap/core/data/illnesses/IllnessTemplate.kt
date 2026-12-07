package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.Outcome

/**
 * A ready-made set of metrics for a new illness (SPEC A2). [key] is stored on the illness made from it
 * ([Illness.templateKey]); [name] is what the user sees; [draft] marks a list the owner has not reviewed yet. The
 * accent and shape are not part of a template: the user picks them. Every metric in [metrics] has been through
 * [IllnessRules.validMetric].
 */
public data class IllnessTemplate(
    val key: String,
    val name: String,
    val draft: Boolean,
    val metrics: List<MetricDetails>,
)

/**
 * The templates the app offers. Blank is not among them: it is an illness made with no template key and no metrics,
 * which `IllnessRepository.create` allows, so a screen offers it itself.
 */
public interface TemplateRepository {
    /** The templates in the order they are offered. `AppError.Unexpected` if the shipped file cannot be read. */
    public suspend fun templates(): Outcome<List<IllnessTemplate>>
}
