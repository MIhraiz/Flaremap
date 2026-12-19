package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * The metrics of each illness (SPEC A2). Nothing is deleted here: a metric is retired, so entries made with it keep it
 * (soft versioning); only an illness that onboarding takes back loses its metrics (`OnboardingIllnesses`).
 * Writes and failures behave as in [IllnessRepository].
 */
public interface MetricRepository {
    /** The illness's metrics that are not retired, in position order: what the check-in and the editor show. */
    public fun observeActive(illnessId: String): Flow<Outcome<List<Metric>>>

    /** Every metric of the illness, retired ones too, in position order: what charts and history need. */
    public fun observeAll(illnessId: String): Flow<Outcome<List<Metric>>>

    /** One metric by id, retired or not, with the type and unit it was made with. `AppError.NotFound` if unknown. */
    public suspend fun metric(metricId: String): Outcome<Metric>

    /**
     * Adds a metric after the illness's others. `AppError.Invalid` for details that cannot be saved
     * ([IllnessRules.validMetric]), `AppError.NotFound` for an unknown illness; [MetricSave.NameTaken], and nothing is
     * stored, when an active metric of the illness has the same name ([IllnessRules.isNameTaken]).
     */
    public suspend fun add(illnessId: String, details: MetricDetails): Outcome<MetricSave<Metric>>

    /**
     * Saves [details] over a metric and returns the metric that now stands for it. A change of name, required or
     * direction is made in place; a change of type or unit retires the metric and adds one that replaces it in the
     * same place, so entries made before keep the old one ([IllnessRules.needsReplacement]). `AppError.Invalid` for
     * details that cannot be saved or a metric already retired, `AppError.NotFound` for an unknown id;
     * [MetricSave.NameTaken], and nothing is stored, when another active metric of the illness has the same name.
     */
    public suspend fun update(metricId: String, details: MetricDetails): Outcome<MetricSave<Metric>>

    /** Retires the metric: hidden from the check-in and the editor, kept for history. `AppError.NotFound` if none. */
    public suspend fun remove(metricId: String): Outcome<Unit>

    /**
     * Puts the illness's active metrics in the order of [metricIds], which must list each of them exactly once
     * ([IllnessRules.isCompleteOrder]), else `AppError.Invalid`. `AppError.NotFound` for an unknown illness.
     */
    public suspend fun reorder(illnessId: String, metricIds: List<String>): Outcome<Unit>
}
