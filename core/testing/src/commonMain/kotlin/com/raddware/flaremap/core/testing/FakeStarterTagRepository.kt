package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.meals.StarterTagKey
import com.raddware.flaremap.core.data.meals.StarterTagRepository

/** A [StarterTagRepository] that offers [offered]. Set [failure] to make every later call fail with it. */
public class FakeStarterTagRepository(public var offered: List<StarterTagKey> = emptyList()) : StarterTagRepository {
    /** Makes every later call fail with this error. */
    public var failure: AppError? = null

    override suspend fun starterTags(): Outcome<List<StarterTagKey>> =
        failure?.let { Outcome.Failure(it) } ?: Outcome.Success(offered)
}
