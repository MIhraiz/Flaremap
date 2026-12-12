package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.LanguageSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/** Where the proof slice's detail gets an item; a sample until a real repository exists (plan, C34). */
internal interface DemoDetailSource {
    /**
     * The detail of the item with [id], or `null` when there is none, and again each time it changes, as a repository's
     * stream gives it (KT-06), so an open detail follows the app language (ADR 0012, S138).
     */
    fun detail(id: String): Flow<Outcome<DemoDetail?>>
}

/**
 * The details of `feature:demo`'s five sample items, by the same ids, names and text (REVIEW.md L1), in the app
 * language, again whenever it changes (ADR 0012, S138). Dune sample's text is blank, so its detail shows the empty
 * state with its name (L2). They are data the detail shows as content (L10N-05).
 */
@Single
internal class SampleDemoDetailSource(private val languageSource: LanguageSource) : DemoDetailSource {
    override fun detail(id: String): Flow<Outcome<DemoDetail?>> = languageSource.language.map { language ->
        Outcome.Success(sampleDemoDetails(language).firstOrNull { it.id == id })
    }
}
