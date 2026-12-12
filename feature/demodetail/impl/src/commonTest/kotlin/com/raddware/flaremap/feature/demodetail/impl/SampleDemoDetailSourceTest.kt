package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The detail's sample items (REVIEW.md L1): the same five ids, names and text as `SampleDemoItemSourceTest` in
 * `feature:demo` pins for the list, because an `impl` may not depend on another (MOD-01). Dune sample has no text, so
 * its detail shows the empty state.
 */
class SampleDemoDetailSourceTest {
    private val expected = listOf(
        DemoDetail(id = "1", title = "Amber sample", note = "A short line of sample text"),
        DemoDetail(id = "2", title = "Birch sample", note = "Bark peels in thin white sheets"),
        DemoDetail(id = "3", title = "Cedar sample", note = "A sharp, dry scent of wood"),
        DemoDetail(id = "4", title = "Dune sample", note = ""),
        DemoDetail(id = "5", title = "Ember sample", note = "The last glow after a fire"),
    )

    @Test
    fun holdsTheFiveSampleItemsByTheListsIdsAndText() = runTest {
        val source = SampleDemoDetailSource(TestLanguageSource())

        val details = listOf("1", "2", "3", "4", "5").map { id ->
            assertIs<Outcome.Success<DemoDetail?>>(source.detail(id).first()).value
        }

        assertEquals(expected, details)
    }

    @Test
    fun onlyDuneHasNoText() = runTest {
        val source = SampleDemoDetailSource(TestLanguageSource())

        val blank = expected.map { it.id }.filter { id ->
            val detail = assertIs<Outcome.Success<DemoDetail?>>(source.detail(id).first()).value
            detail?.note?.isBlank() ?: false
        }

        assertEquals(listOf("4"), blank)
    }

    @Test
    fun anUnknownIdHasNoDetail() = runTest {
        val outcome = SampleDemoDetailSource(TestLanguageSource()).detail("6").first()

        assertTrue(outcome is Outcome.Success)
        assertNull(outcome.value)
    }

    @Test
    fun theDetailsAreTheArabicDraftsWhenTheAppSpeaksArabic() = runTest {
        val source = SampleDemoDetailSource(TestLanguageSource(AppLanguage.Arabic))
        val samples = ArabicDemoDetailStrings.samples

        val details = listOf("1", "2", "3", "4", "5").map { id ->
            assertIs<Outcome.Success<DemoDetail?>>(source.detail(id).first()).value
        }

        assertEquals(
            listOf(samples.amberTitle, samples.birchTitle, samples.cedarTitle, samples.duneTitle, samples.emberTitle),
            details.map { it?.title },
        )
        assertEquals(listOf("4"), details.filter { it?.note?.isBlank() == true }.map { it?.id })
    }

    @Test
    fun aDetailAskedForAfterALanguageChangeIsInTheNewLanguage() = runTest {
        val language = TestLanguageSource()
        val source = SampleDemoDetailSource(language)

        val before = assertIs<Outcome.Success<DemoDetail?>>(source.detail("1").first()).value
        language.change(AppLanguage.Arabic)
        val after = assertIs<Outcome.Success<DemoDetail?>>(source.detail("1").first()).value

        assertEquals(EnglishDemoDetailStrings.samples.amberTitle, before?.title)
        assertEquals(ArabicDemoDetailStrings.samples.amberTitle, after?.title)
    }
}
