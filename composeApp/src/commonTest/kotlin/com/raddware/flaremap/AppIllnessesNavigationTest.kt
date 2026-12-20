package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.api.ThresholdRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Illnesses list's navigation on the real navigator, with no Compose host (NAV-02, NAV-04; ADR 0010). */
class AppIllnessesNavigationTest {
    /** The navigator showing the Illnesses destination, as its tab would. */
    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler)).also {
        it.switchTo(IllnessesRoute)
        testScheduler.runCurrent()
    }

    @Test
    fun openingAnIllnessOpensItsDetailOverTheList() = runTest {
        val navigator = navigator()

        AppIllnessesNavigation(navigator).openIllness("i1")
        testScheduler.runCurrent()

        assertEquals(listOf(IllnessesRoute, IllnessDetailRoute(illnessId = "i1")), navigator.shownStackFlow.value)
    }

    /** Opening another illness while a detail is open replaces it, so Back returns to the list (L5). */
    @Test
    fun openingAnIllnessWhileADetailIsOpenReplacesIt() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.openIllness("i1")
        testScheduler.runCurrent()

        navigation.openIllness("i2")
        testScheduler.runCurrent()
        assertEquals(listOf(IllnessesRoute, IllnessDetailRoute(illnessId = "i2")), navigator.shownStackFlow.value)

        navigator.goBack()
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(IllnessesRoute), navigator.shownStackFlow.value)
    }

    /** Only an open detail is replaced: over any other screen the detail is pushed, and Back returns there. */
    @Test
    fun openingAnIllnessOverAnotherRouteStillPushes() = runTest {
        val navigator = navigator()
        navigator.navigate(TestDetailRoute(itemId = "1"))

        AppIllnessesNavigation(navigator).openIllness("i2")
        testScheduler.runCurrent()

        assertEquals(
            listOf(IllnessesRoute, TestDetailRoute(itemId = "1"), IllnessDetailRoute(illnessId = "i2")),
            navigator.shownStackFlow.value,
        )
    }

    @Test
    fun openingAnArchivedIllnessOpensItsEditor() = runTest {
        val navigator = navigator()

        AppIllnessesNavigation(navigator).openArchived("i3")
        testScheduler.runCurrent()

        assertEquals(listOf(IllnessesRoute, IllnessEditorRoute(illnessId = "i3")), navigator.shownStackFlow.value)
    }

    @Test
    fun addIllnessOpensTheTemplates() = runTest {
        val navigator = navigator()

        AppIllnessesNavigation(navigator).addIllness()
        testScheduler.runCurrent()

        assertEquals(listOf(IllnessesRoute, AddIllnessRoute), navigator.shownStackFlow.value)
    }

    /** Two taps on "Add illness", queued together or one after the other, open one templates screen. */
    @Test
    fun aSecondAddIllnessWhileTheTemplatesAreOnTopIsIgnoredEvenQueuedWithTheFirst() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)

        navigation.addIllness()
        navigation.addIllness()
        testScheduler.runCurrent()
        navigation.addIllness()
        testScheduler.runCurrent()

        assertEquals(listOf(IllnessesRoute, AddIllnessRoute), navigator.shownStackFlow.value)
    }

    /** The editor opens over the templates, so Back from it returns to them (S740). */
    @Test
    fun aTemplateOpensTheEditorWithItOverTheTemplates() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        testScheduler.runCurrent()

        navigation.addIllnessFromTemplate("ibs")
        testScheduler.runCurrent()

        assertEquals(
            listOf(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute(templateKey = "ibs")),
            navigator.shownStackFlow.value,
        )
    }

    @Test
    fun blankOpensTheEditorWithNoTemplateOverTheTemplates() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        testScheduler.runCurrent()

        navigation.addBlankIllness()
        testScheduler.runCurrent()

        assertEquals(
            listOf(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute()),
            navigator.shownStackFlow.value,
        )
    }

    /** A second tap queued with the first, or after it while an editor is on top, opens no second editor (S740). */
    @Test
    fun aSecondChoiceWhileAnEditorIsOnTopIsIgnoredEvenQueuedWithTheFirst() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        testScheduler.runCurrent()

        navigation.addIllnessFromTemplate("ibs")
        navigation.addBlankIllness()
        navigation.addIllnessFromTemplate("eczema")
        testScheduler.runCurrent()
        navigation.addBlankIllness()
        testScheduler.runCurrent()

        assertEquals(
            listOf(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute(templateKey = "ibs")),
            navigator.shownStackFlow.value,
        )
    }

    @Test
    fun closingTheTemplatesLeavesTheList() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        testScheduler.runCurrent()

        navigation.closeTemplates()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(IllnessesRoute), navigator.shownStackFlow.value)
    }

    /** NAV-06: two closes queued before the main dispatcher runs close the templates only, never the list under it. */
    @Test
    fun twoClosesOfTheTemplatesQueuedTogetherLeaveTheList() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        testScheduler.runCurrent()

        navigation.closeTemplates()
        navigation.closeTemplates()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(IllnessesRoute), navigator.shownStackFlow.value)
    }

    /** NAV-06: the templates' close is theirs alone, so it never closes an editor opened above them. */
    @Test
    fun closingTheTemplatesNeverClosesTheEditorAbove() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        testScheduler.runCurrent()
        navigation.addBlankIllness()
        testScheduler.runCurrent()

        navigation.closeTemplates()
        testScheduler.runCurrent()

        assertEquals(
            listOf(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute()),
            navigator.shownStackFlow.value,
        )
    }

    /** A saved new illness lands on the list: its editor and the templates leave together (owner, 2026-12-18). */
    @Test
    fun closingTheEditorAfterAddingLeavesTheTemplatesTooAndLandsOnTheList() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        navigation.addBlankIllness()
        testScheduler.runCurrent()

        navigation.closeEditor(afterAdding = true)
        navigation.closeEditor(afterAdding = true)
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(IllnessesRoute), navigator.shownStackFlow.value)
    }

    @Test
    fun closingTheEditorWithoutAddingReturnsToTheTemplates() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        navigation.addIllnessFromTemplate("eczema")
        testScheduler.runCurrent()

        navigation.closeEditor()
        navigation.closeEditor()
        testScheduler.runCurrent()

        assertEquals(listOf(IllnessesRoute, AddIllnessRoute), navigator.shownStackFlow.value)
    }

    /** An editor opened from elsewhere, such as an archived illness, leaves alone even after a save. */
    @Test
    fun closingAnEditorNotOpenedFromTheTemplatesLeavesOnlyIt() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.openArchived("i3")
        testScheduler.runCurrent()

        navigation.closeEditor(afterAdding = true)
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(IllnessesRoute), navigator.shownStackFlow.value)
    }

    @Test
    fun closingTheEditorNeverClosesAScreenAboveIt() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.openArchived("i3")
        navigation.openThreshold("i3")
        testScheduler.runCurrent()

        navigation.closeEditor()
        navigation.closeEditor(afterAdding = true)
        testScheduler.runCurrent()

        assertEquals(
            listOf(IllnessesRoute, IllnessEditorRoute(illnessId = "i3"), ThresholdRoute("i3")),
            navigator.shownStackFlow.value,
        )
    }

    @Test
    fun aMetricOrTheThresholdOpensOverTheEditorOnceEvenQueuedTwice() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.openArchived("i3")
        testScheduler.runCurrent()

        navigation.openMetric("r1")
        navigation.openMetric("r2")
        testScheduler.runCurrent()
        assertEquals(
            listOf(IllnessesRoute, IllnessEditorRoute(illnessId = "i3"), MetricEditorRoute("r1")),
            navigator.shownStackFlow.value,
        )

        navigator.goBack()
        navigation.openThreshold("i3")
        navigation.openThreshold("i3")
        testScheduler.runCurrent()
        assertEquals(
            listOf(IllnessesRoute, IllnessEditorRoute(illnessId = "i3"), ThresholdRoute("i3")),
            navigator.shownStackFlow.value,
        )
    }

    /** NAV-06: however often it is asked, the metric editor's close leaves the illness editor and its draft open. */
    @Test
    fun closingTheMetricEditorLeavesTheIllnessEditorOpen() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.openArchived("i3")
        navigation.openMetric("r1")
        testScheduler.runCurrent()

        navigation.closeMetric()
        navigation.closeMetric()
        testScheduler.runCurrent()
        navigation.closeMetric()
        testScheduler.runCurrent()

        assertEquals(listOf(IllnessesRoute, IllnessEditorRoute(illnessId = "i3")), navigator.shownStackFlow.value)
    }

    /** Navigate, run the main dispatcher, expect an emission: no composition is needed (ADR 0010, "Not verified"). */
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun theOpenIllnessIsTheTopDetailsIdAndFollowsTheStack() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        val seen = mutableListOf<String?>()
        val unconfined = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(unconfined) { navigation.openIllnessId.collect { seen += it } }

        navigation.openIllness("i1")
        testScheduler.runCurrent()
        navigation.openIllness("i2")
        testScheduler.runCurrent()
        navigation.addIllness()
        testScheduler.runCurrent()
        navigator.goBack()
        testScheduler.runCurrent()
        navigator.goBack()
        testScheduler.runCurrent()

        // `[list]`, `[list, i1]`, `[list, i2]`, `[list, i2, add]`, `[list, i2]`, `[list]`.
        assertEquals(listOf(null, "i1", "i2", null, "i2", null), seen)
    }

    /** Pushed directly, as no wish does (L5), to show the rule holds for `[list, d1, d2]` too. */
    @Test
    fun withTwoDetailsOpenTheOpenIllnessIsTheTopOne() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.openIllness("i1")
        navigator.navigate(IllnessDetailRoute(illnessId = "i2"))
        testScheduler.runCurrent()
        assertEquals("i2", navigation.openIllnessId.first())

        navigator.goBack()
        testScheduler.runCurrent()
        assertEquals("i1", navigation.openIllnessId.first())
    }
}
