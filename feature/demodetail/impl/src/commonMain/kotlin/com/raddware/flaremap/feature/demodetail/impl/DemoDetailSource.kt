package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.LanguageSource
import org.koin.core.annotation.Single

/** Where the proof slice's detail gets an item; a sample until a real repository exists (plan, C34). */
internal interface DemoDetailSource {
    /** The detail of the item with [id], or `null` when there is none. */
    suspend fun detail(id: String): Outcome<DemoDetail?>
}

/**
 * The details of `feature:demo`'s five sample items, by the same ids, names and text (REVIEW.md L1), in the app
 * language at the time of the call (ADR 0012, S138). Dune sample's text is blank, so its detail shows the empty state
 * with its name (L2). They are data the detail shows as content (L10N-05).
 */
@Single
internal class SampleDemoDetailSource(private val languageSource: LanguageSource) : DemoDetailSource {
    override suspend fun detail(id: String): Outcome<DemoDetail?> =
        Outcome.Success(sampleDemoDetails(languageSource.language.value).firstOrNull { it.id == id })
}
