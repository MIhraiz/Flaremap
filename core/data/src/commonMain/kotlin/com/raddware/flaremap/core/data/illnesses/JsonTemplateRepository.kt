package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.localization.AppLanguage

/**
 * [TemplateRepository] over a template file's [text]. A file that does not parse is a defect of what was shipped, not
 * of anything the user did, so it is `AppError.Unexpected` rather than `Invalid`.
 */
internal class JsonTemplateRepository(private val text: String) : TemplateRepository {
    override suspend fun templates(language: AppLanguage): Outcome<List<IllnessTemplate>> =
        when (val parsed = TemplateParser.parse(text)) {
            is Outcome.Success -> Outcome.Success(parsed.value.map { it.inLanguage(dataStrings(language)) })
            is Outcome.Failure -> Outcome.Failure(AppError.Unexpected)
        }
}
