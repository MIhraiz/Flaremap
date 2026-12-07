package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.TemplateRepository

/**
 * A [TemplateRepository] for feature tests that offers [offered]. Set [failure] to make every later call fail with it,
 * until it is set back to `null`.
 */
public class FakeTemplateRepository(public var offered: List<IllnessTemplate> = emptyList()) : TemplateRepository {
    /** Makes every later call fail with this error. */
    public var failure: AppError? = null

    override suspend fun templates(): Outcome<List<IllnessTemplate>> =
        failure?.let { Outcome.Failure(it) } ?: Outcome.Success(offered)
}
