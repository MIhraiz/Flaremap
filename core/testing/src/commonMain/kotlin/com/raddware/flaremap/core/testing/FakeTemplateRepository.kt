package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.TemplateRepository
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/**
 * A [TemplateRepository] for feature tests that offers [offered] in English and [arabic] in Arabic (the English list
 * when it is `null`), so a test can see which language a screen asked for. Set [failure] to make every later call fail
 * with it, until it is set back to `null`.
 */
public class FakeTemplateRepository(
    public var offered: List<IllnessTemplate> = emptyList(),
    public var arabic: List<IllnessTemplate>? = null,
) : TemplateRepository {
    /** Makes every later call fail with this error. */
    public var failure: AppError? = null

    override suspend fun templates(language: AppLanguage): Outcome<List<IllnessTemplate>> =
        failure?.let { Outcome.Failure(it) }
            ?: Outcome.Success(language.pick(english = offered, arabic = arabic ?: offered))
}
