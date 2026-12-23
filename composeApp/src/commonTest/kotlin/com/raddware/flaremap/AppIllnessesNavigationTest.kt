package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.api.ThresholdRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    /**
     * Each new editor is numbered past the last one opened, even one that has left every stack, and past any that was
     * kept when the navigation was made, such as a restored one: an equal route opened while the last one's exit runs
     * would be the old entry (ADR 0004, amendment of 2026-12-20).
     */
    @Test
    fun eachNewEditorGetsANumberNoOtherHasHad() = runTest {
        val navigator = navigator()
        navigator.restore(NavigationSnapshot(listOf(listOf(IllnessesRoute, IllnessEditorRoute("i9", opening = 4)))))
        testScheduler.runCurrent()
        val navigation = AppIllnessesNavigation(navigator)

        val openings = mutableListOf<Int>()
        repeat(2) {
            navigation.addIllness()
            testScheduler.runCurrent()
            navigation.addBlankIllness()
            testScheduler.runCurrent()
            openings += (navigator.shownStackFlow.value.last() as IllnessEditorRoute).opening
            navigation.closeEditor(navigator.editor().opening, afterAdding = false)
            testScheduler.runCurrent()
        }

        assertEquals(listOf(5, 6), openings)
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

        navigation.closeEditor(navigator.editor().opening, afterAdding = true)
        navigation.closeEditor(navigator.editor().opening, afterAdding = true)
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

        navigation.closeEditor(navigator.editor().opening)
        navigation.closeEditor(navigator.editor().opening)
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

        navigation.closeEditor(navigator.editor().opening, afterAdding = true)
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

        navigation.closeEditor(navigator.editor().opening)
        navigation.closeEditor(navigator.editor().opening, afterAdding = true)
        testScheduler.runCurrent()

        assertEquals(
            listOf(IllnessesRoute, IllnessEditorRoute(illnessId = "i3"), ThresholdRoute("i3")),
            navigator.shownStackFlow.value,
        )

        // Asked to leave, it does once it is on top again.
        navigator.goBack()
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(IllnessesRoute), navigator.shownStackFlow.value)
    }

    /**
     * Saved beside the check-in pane, the editor and the templates under it leave in the change that closes the
     * check-in, and nothing is left waiting (ADR 0004, amendment of 2026-12-20).
     */
    @Test
    fun anEditorThatLeavesUnderTheCheckInLeavesOnceTheCheckInCloses() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        navigation.addBlankIllness()
        navigator.openCheckIn()
        testScheduler.runCurrent()
        val covered = navigator.shownStackFlow.value

        navigation.closeEditor(navigator.editor().opening, afterAdding = true)
        testScheduler.runCurrent()
        assertEquals(covered, navigator.shownStackFlow.value)

        navigator.goBackFrom { it is CheckInRoute }
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(IllnessesRoute), navigator.shownStackFlow.value)

        navigation.addIllness()
        navigation.addBlankIllness()
        testScheduler.runCurrent()
        assertEquals(
            listOf(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute(opening = 1)),
            navigator.shownStackFlow.value,
        )
    }

    /**
     * Each editor names its own route when it leaves, so with two illness editors live, as onboarding's over Today and
     * another, the one that did not ask stays; the one that asked, covered, leaves once it is on top (S1044).
     */
    @Test
    fun onlyTheEditorThatAsksLeaves() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        val first = IllnessEditorRoute("i1", opening = 0)
        val second = IllnessEditorRoute("i2", opening = 1)
        val metric = MetricEditorRoute("r")
        navigator.restore(NavigationSnapshot(listOf(listOf(IllnessesRoute, first, second, metric))))

        navigation.closeMetric("other")
        testScheduler.runCurrent()
        assertEquals(listOf(IllnessesRoute, first, second, metric), navigator.shownStackFlow.value)

        navigation.closeEditor(first.opening)
        navigation.closeMetric(metric.requestKey)
        testScheduler.runCurrent()
        assertEquals(listOf(IllnessesRoute, first, second), navigator.shownStackFlow.value, "the other editor stays")

        navigation.closeEditor(second.opening)
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(IllnessesRoute), navigator.shownStackFlow.value, "the first leaves once on top")
    }

    /**
     * A new illness saved beside the check-in pane is not saved with the stacks, so after the process ends its editor
     * cannot come back and save it twice; a restore of the same navigator's snapshot, as after a rotation, keeps it
     * waiting under the check-in.
     */
    @Test
    fun anEditorThatWaitsToLeaveIsNotInTheSavedStacks() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        navigation.addBlankIllness()
        navigator.openCheckIn()
        testScheduler.runCurrent()
        val covered = navigator.shownStackFlow.value
        navigation.closeEditor(navigator.editor().opening, afterAdding = true)
        testScheduler.runCurrent()

        val saved = navigator.snapshot()
        assertTrue(saved.stacks.flatten().none { it is IllnessEditorRoute || it is AddIllnessRoute }, "$saved")
        val afterProcessEnd = AppNavigator(TestAppDispatchers(testScheduler))
        afterProcessEnd.restore(saved)
        val withoutTheEditor = covered.filterNot { it is IllnessEditorRoute || it is AddIllnessRoute }
        assertEquals(withoutTheEditor, afterProcessEnd.shownStackFlow.value)

        navigator.restore(saved)
        assertEquals(covered, navigator.shownStackFlow.value)
        navigator.goBackFrom { it is CheckInRoute }
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(IllnessesRoute), navigator.shownStackFlow.value)
    }

    /** The metric editor's answer under the check-in pane: it leaves once the check-in closes; the editor stays. */
    @Test
    fun aMetricEditorThatLeavesUnderTheCheckInLeavesOnceTheCheckInCloses() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.openArchived("i3")
        navigation.openMetric("r1")
        navigator.openCheckIn()
        navigation.closeMetric("r1")
        testScheduler.runCurrent()

        navigator.goBack()
        testScheduler.runCurrent()

        assertEquals(listOf(IllnessesRoute, IllnessEditorRoute(illnessId = "i3")), navigator.shownStackFlow.value)
    }

    /** A save that ends after the user went to Insights: the editor leaves its kept stack, unseen. */
    @Test
    fun anEditorThatLeavesInAStackNotShownLeavesThere() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.openArchived("i3")
        navigator.switchTo(InsightsRoute)
        testScheduler.runCurrent()

        navigation.closeEditor(navigator.editor().opening)
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(InsightsRoute), navigator.shownStackFlow.value)

        navigator.switchTo(IllnessesRoute)
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(IllnessesRoute), navigator.shownStackFlow.value)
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

        navigation.closeMetric("r1")
        navigation.closeMetric("r1")
        testScheduler.runCurrent()
        navigation.closeMetric("r1")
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
        navigation.openArchived("i3")
        testScheduler.runCurrent()
        navigation.openMetric("r1")
        testScheduler.runCurrent()
        assertEquals("i3", seen.last(), "The metric editor is a dialog over it")
        navigation.closeMetric("r1")
        navigation.closeEditor(navigator.editor().opening)
        testScheduler.runCurrent()

        // `[list]`, `[list, i1]`, `[list, i2]`, `[list, add]`, `[list, editor of i3]`, `[list]`.
        assertEquals(listOf(null, "i1", "i2", null, "i3", null), seen)
    }

    // From the list beside an open editor (ADR 0004, amendment of 2026-12-20; S991)

    /** Whatever the pane holds goes, the templates under an editor too, so Back returns to the list. */
    @Test
    fun whatTheListOpensTakesThePlaceOfAllItOpenedBefore() = runTest {
        val opened = listOf<Pair<AppIllnessesNavigation.() -> Unit, NavKey>>(
            Pair({ openIllness("i1") }, IllnessDetailRoute("i1")),
            Pair({ openArchived("i3") }, IllnessEditorRoute(illnessId = "i3", opening = 1)),
            Pair({ addIllness() }, AddIllnessRoute),
        )
        for ((open, route) in opened) {
            val navigator = navigator()
            val navigation = AppIllnessesNavigation(navigator)
            navigation.addIllness()
            navigation.addBlankIllness()
            testScheduler.runCurrent()

            navigation.open()
            testScheduler.runCurrent()

            assertEquals(listOf(IllnessesRoute, route), navigator.shownStackFlow.value)
        }
    }

    /** The editor of an illness shows it as its detail does: a tap on its card leaves it, and its draft, alone. */
    @Test
    fun theIllnessAlreadyOpenIsNotOpenedAgain() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        val editor = IllnessEditorRoute(illnessId = "i1")
        navigator.navigate(editor)
        navigator.heldChange.register(editor) { EditorDraft.Changed }
        testScheduler.runCurrent()

        navigation.openIllness("i1")
        navigation.openArchived("i1")
        testScheduler.runCurrent()

        assertEquals(listOf(IllnessesRoute, editor), navigator.shownStackFlow.value)
        assertEquals(false, navigator.heldChange.isHeld.first())
    }

    /** Two illnesses tapped quickly beside a changed editor: one question, and "Discard" opens the last one. */
    @Test
    fun twoIllnessesTappedQuicklyAskOnceAndTheLastOneOpens() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        navigation.addIllness()
        navigation.addBlankIllness()
        navigator.heldChange.register(IllnessEditorRoute()) { EditorDraft.Changed }
        testScheduler.runCurrent()

        navigation.openIllness("i1")
        navigation.openIllness("i2")
        testScheduler.runCurrent()
        assertEquals(
            listOf(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute()),
            navigator.shownStackFlow.value,
        )

        navigator.answerHeldChange(discard = true)
        testScheduler.runCurrent()
        assertEquals(listOf(IllnessesRoute, IllnessDetailRoute("i2")), navigator.shownStackFlow.value)
        assertEquals(false, navigator.heldChange.isHeld.first())
    }

    /** "Add illness" beside a changed editor asks too, and "Keep editing" leaves the editor and its templates. */
    @Test
    fun addIllnessBesideAChangedEditorAsksFirst() = runTest {
        val navigator = navigator()
        val navigation = AppIllnessesNavigation(navigator)
        val editor = IllnessEditorRoute(illnessId = "i1")
        navigator.navigate(editor)
        navigator.heldChange.register(editor) { EditorDraft.Changed }
        testScheduler.runCurrent()

        navigation.addIllness()
        testScheduler.runCurrent()
        assertEquals(true, navigator.heldChange.isHeld.first())

        navigator.answerHeldChange(discard = false)
        testScheduler.runCurrent()
        assertEquals(listOf(IllnessesRoute, editor), navigator.shownStackFlow.value)
        assertEquals(false, navigator.heldChange.isHeld.first())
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

/** The last illness editor in the stacks, as the editor names its own route when it leaves. */
private fun AppNavigator.editor(): IllnessEditorRoute = backStack.filterIsInstance<IllnessEditorRoute>().last()
