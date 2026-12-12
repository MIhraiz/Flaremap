package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.AppLanguage

/**
 * A ready-made set of metrics for a new illness (SPEC A2), with its names in one language. [key] is stored on the
 * illness made from it ([Illness.templateKey]); [name] is what the user sees; [draft] marks a list the owner has not
 * reviewed yet. The accent and shape are not part of a template: the user picks them. Every metric in [metrics] is
 * valid as [IllnessRules.validMetric] would store it. An illness made from it copies these names, which then stay as
 * created whatever the language becomes (ADR 0012, Q5).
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
    /**
     * The templates in the order they are offered, named in [language]. `AppError.Unexpected` if the shipped file
     * cannot be read.
     */
    public suspend fun templates(language: AppLanguage): Outcome<List<IllnessTemplate>>
}
