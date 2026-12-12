package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.feature.demo.impl.ArabicDemoStrings
import com.raddware.flaremap.feature.demo.impl.EnglishDemoStrings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * The list's sample items (REVIEW.md L1): five ids with names of different first letters, each with its one line of
 * text but one. `SampleDemoDetailSourceTest` in `feature:demodetail` pins the same ids, names and text, because an
 * `impl` may not depend on another (MOD-01).
 */
class SampleDemoItemSourceTest {
    @Test
    fun holdsTheFiveSampleItemsInOrder() = runTest {
        val items = englishItems()

        assertEquals(listOf("1", "2", "3", "4", "5"), items.map { it.id })
        assertEquals(
            listOf("Amber sample", "Birch sample", "Cedar sample", "Dune sample", "Ember sample"),
            items.map { it.title },
        )
    }

    @Test
    fun eachItemHasItsOwnLineButDuneHasNoText() = runTest {
        val items = englishItems()
        val lines = items.associate { it.title to it.line }

        assertEquals(
            mapOf(
                "Amber sample" to "A short line of sample text",
                "Birch sample" to "Bark peels in thin white sheets",
                "Cedar sample" to "A sharp, dry scent of wood",
                "Dune sample" to null,
                "Ember sample" to "The last glow after a fire",
            ),
            lines,
        )
        assertNull(lines["Dune sample"])
    }

    private suspend fun englishItems(): List<DemoItem> =
        assertIs<Outcome.Success<List<DemoItem>>>(SampleDemoItemSource(TestLanguageSource()).items().first()).value

    @Test
    fun theItemsAreTheArabicDraftsWhenTheAppSpeaksArabic() = runTest {
        val source = SampleDemoItemSource(TestLanguageSource(AppLanguage.Arabic))

        val items = assertIs<Outcome.Success<List<DemoItem>>>(source.items().first()).value

        assertEquals(listOf("1", "2", "3", "4", "5"), items.map { it.id })
        val samples = ArabicDemoStrings.samples
        assertEquals(
            listOf(
                samples.amberTitle,
                samples.birchTitle,
                samples.cedarTitle,
                samples.duneTitle,
                samples.emberTitle,
            ),
            items.map { it.title },
        )
        assertEquals(listOf(true, true, true, false, true), items.map { it.line != null })
    }

    @Test
    fun theStreamGivesTheItemsAgainInTheNewLanguageWhenTheLanguageChanges() = runTest {
        val language = TestLanguageSource()
        val titles = mutableListOf<List<String>>()
        val collecting = backgroundScope.launch {
            SampleDemoItemSource(language).items().collect { outcome ->
                titles += assertIs<Outcome.Success<List<DemoItem>>>(outcome).value.map { it.title }
            }
        }
        runCurrent()

        language.change(AppLanguage.Arabic)
        runCurrent()
        collecting.cancel()

        val first = titles.map { it.first() }
        assertEquals(listOf(EnglishDemoStrings.samples.amberTitle, ArabicDemoStrings.samples.amberTitle), first)
    }
}
