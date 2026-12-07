package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * The illnesses of each person (SPEC A2); their metrics are in [MetricRepository]. Every write runs to the end even if
 * its caller is cancelled (MVI-11). A storage failure is `AppError.Storage`; a flow emits it once and completes, so
 * collect it again to retry (ARCH-03). Nothing is deleted: an illness is archived, so its history stays readable.
 */
public interface IllnessRepository {
    /** The person's active illnesses in position order, then each change. */
    public fun observeActive(personId: String): Flow<Outcome<List<Illness>>>

    /** The person's archived illnesses, most recently archived first, then each change. */
    public fun observeArchived(personId: String): Flow<Outcome<List<Illness>>>

    /** One illness, active or archived, then each change; `null` when there is none with [illnessId]. */
    public fun observe(illnessId: String): Flow<Outcome<Illness?>>

    /**
     * Adds an illness after the person's others, with [metrics] in the order given, in one step. The metrics may be
     * empty: an illness can be saved with none. [templateKey] names the template it came from, `null` for a blank
     * one. `AppError.Invalid` for a blank name or a metric that cannot be saved ([IllnessRules.validMetric]), and
     * nothing is stored; `AppError.NotFound` for an unknown person.
     */
    public suspend fun create(
        personId: String,
        details: IllnessDetails,
        metrics: List<MetricDetails> = emptyList(),
        templateKey: String? = null,
    ): Outcome<Illness>

    /** Replaces the name, accent and shape. `AppError.Invalid` for a blank name, `AppError.NotFound` if unknown. */
    public suspend fun update(illnessId: String, details: IllnessDetails): Outcome<Unit>

    /** Archives the illness; one already archived is left as it is. `AppError.NotFound` for an unknown id. */
    public suspend fun archive(illnessId: String): Outcome<Unit>

    /**
     * Makes an archived illness active again, after the person's other active illnesses; one already active is left as
     * it is. `AppError.NotFound` for an unknown id.
     */
    public suspend fun restore(illnessId: String): Outcome<Unit>

    /**
     * Puts the person's active illnesses in the order of [illnessIds], which must list each of them exactly once
     * ([IllnessRules.isCompleteOrder]), else `AppError.Invalid`. `AppError.NotFound` for an unknown person.
     */
    public suspend fun reorder(personId: String, illnessIds: List<String>): Outcome<Unit>
}
