package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.LanguageSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/** Where the proof slice's list gets its items; a sample until a real repository exists (plan, C34). */
internal interface DemoItemSource {
    /**
     * The items, and the items again each time they change, as a repository's stream gives them (KT-06), so a removed
     * item leaves the list by itself (ADR 0010, L11).
     */
    fun items(): Flow<Outcome<List<DemoItem>>>
}

/**
 * The sample items of [sampleDemoItems], in the app language each time it changes (ADR 0012, S138): the stream gives
 * the list again, in the new language, so the proof list follows the app.
 */
@Single
internal class SampleDemoItemSource(private val languageSource: LanguageSource) : DemoItemSource {
    override fun items(): Flow<Outcome<List<DemoItem>>> =
        languageSource.language.map { Outcome.Success(sampleDemoItems(it)) }
}
