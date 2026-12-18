package com.raddware.flaremap.feature.illnesses.impl.templates

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.TemplateRepository
import com.raddware.flaremap.core.localization.LanguageSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/** Where the templates screen gets its templates. */
internal interface TemplatesSource {
    /**
     * The templates in the order they are offered, and again each time the app language changes (KT-06), as the proof
     * slice's list follows it (S138). A failure to read them is a `Failure`, not a throw.
     */
    fun templates(): Flow<Outcome<List<TemplateOption>>>
}

/** The built-in templates of [TemplateRepository], named in the app language each time it changes (ADR 0012). */
@Single
internal class RepositoryTemplatesSource(
    private val repository: TemplateRepository,
    private val languageSource: LanguageSource,
) : TemplatesSource {
    override fun templates(): Flow<Outcome<List<TemplateOption>>> = languageSource.language.map { language ->
        when (val templates = repository.templates(language)) {
            is Outcome.Success -> Outcome.Success(templates.value.map(IllnessTemplate::toOption))
            is Outcome.Failure -> templates
        }
    }
}

private fun IllnessTemplate.toOption() = TemplateOption(key, name, metrics.map { it.name })
