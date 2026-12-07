package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.trackers.TrackerDefinition
import com.raddware.flaremap.core.data.trackers.TrackerDefinitionRepository

/**
 * A [TrackerDefinitionRepository] for feature tests that offers [offered]. Set [failure] to make every later call fail
 * with it, until it is set back to `null`.
 */
public class FakeTrackerDefinitionRepository(public var offered: List<TrackerDefinition> = emptyList()) :
    TrackerDefinitionRepository {
    /** Makes every later call fail with this error. */
    public var failure: AppError? = null

    override suspend fun definitions(): Outcome<List<TrackerDefinition>> =
        failure?.let { Outcome.Failure(it) } ?: Outcome.Success(offered)
}
