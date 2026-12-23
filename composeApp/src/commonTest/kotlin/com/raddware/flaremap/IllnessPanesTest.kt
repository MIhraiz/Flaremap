package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.ui.TextInputDebounce
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.checkin.impl.checkInStrings
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val COMPACT = 400
private const val NARROWEST_PANES = 840
private const val EXPANDED = 1000
private const val HEIGHT = 800
private const val WAIT = 10_000L
private const val RASH = "Rash"
private const val WHEEZE = "Wheeze"
private const val DRAFT = "Hives"

/**
 * The illness list beside the editor and the templates, on the app's whole root (owner, 2026-12-19 and 2026-12-20;
 * ADR 0004, amendment of 2026-12-20): what the list, Back, Escape and Close do with a draft open, and that the draft
 * outlives a resize, Insights and a quick log.
 */
@OptIn(ExperimentalTestApi::class)
class IllnessPanesTest {
    private lateinit var koin: Koin
    private val strings = illnessesStrings(AppLanguage.English)
    private val editor = strings.editor
    private val shell = EnglishShellStrings
    private val viewModels = ViewModelStore()
    private val back = DirectNavigationEventInput()
    private var windowWidth by mutableIntStateOf(EXPANDED)
    private var fontScale by mutableFloatStateOf(1f)

    private val navigator get() = koin.get<AppNavigator>()

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        viewModels.clear()
        stopTestApp()
    }

    // What the list does with a draft beside it

    @Test
    fun anotherIllnessAsksFirstAndDiscardOpensIt() = runComposeUiTest {
        val rash = seed().first
        openADraft()

        onNode(card(RASH)).performClick()
        waitFor(shell.discardBody)
        onNodeWithText(shell.keepEditing).performClick()
        waitGone(shell.discardBody)
        nameField().assertTextContains(DRAFT)

        onNode(card(RASH)).performClick()
        waitFor(shell.discardBody)
        onNodeWithText(shell.discard).performClick()

        waitUntil(timeoutMillis = WAIT) { stack() == listOf(IllnessesRoute, IllnessDetailRoute(rash.id)) }
        waitUntil(timeoutMillis = WAIT) {
            onAllNodes(isSelected() and hasText(RASH)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** The editor answers from its State each time: asked while it has typing, not once the typing is taken back. */
    @Test
    fun typingTakenBackNoLongerAsks() = runComposeUiTest {
        val rash = seed().first
        openADraft()
        onNode(card(RASH)).performClick()
        waitFor(shell.discardBody)
        onNodeWithText(shell.keepEditing).performClick()
        waitGone(shell.discardBody)

        nameField().performTextReplacement("")
        mainClock.advanceTimeBy(TextInputDebounce.inWholeMilliseconds * 2)
        waitForIdle()
        onNode(card(RASH)).performClick()

        waitUntil(timeoutMillis = WAIT) { stack() == listOf(IllnessesRoute, IllnessDetailRoute(rash.id)) }
        onNodeWithText(shell.discardBody).assertDoesNotExist()
    }

    /** The editor's illness is the selected one (S997); a new illness has no card until it is saved. */
    @Test
    fun theCardOfTheEditorsIllnessIsSelected() = runComposeUiTest {
        val wheeze = seed().second
        show(IllnessesRoute, IllnessEditorRoute(illnessId = wheeze.id))
        waitFor(editor.editTitle)

        waitUntil(timeoutMillis = WAIT) {
            onAllNodes(isSelected() and hasText(WHEEZE)).fetchSemanticsNodes().isNotEmpty()
        }
        onAllNodes(isSelected() and hasText(RASH)).assertCountEquals(0)
    }

    /** S803: back to the list, beside its placeholder, with the new illness in it and none selected. */
    @Test
    fun aSavedNewIllnessLeavesTheListWithItAndNothingSelected() = runComposeUiTest {
        seed()
        openADraft()

        onNodeWithText(editor.save).performClick()

        waitUntil(timeoutMillis = WAIT) { stack() == listOf<NavKey>(IllnessesRoute) }
        waitUntil(timeoutMillis = WAIT) { onAllNodes(card(DRAFT)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(strings.pickAnIllness).assertIsDisplayed()
        onAllNodes(isSelected() and hasText(DRAFT)).assertCountEquals(0)
    }

    // Back, Escape and Close on two panes

    @Test
    fun escapeInTheEditorAsksItsOwnQuestion() = runComposeUiTest {
        seed()
        openADraft()
        leaveAsksAndDiscardReturnsToTheTemplates { nameField().requestFocus().performKeyInput { pressKey(Key.Escape) } }
    }

    /** L6: Escape in the list closes what is beside it, so it is the editor's back, too. */
    @Test
    fun escapeInTheListAsksTheEditorsQuestion() = runComposeUiTest {
        seed()
        openADraft()
        leaveAsksAndDiscardReturnsToTheTemplates {
            onNode(card(RASH)).requestFocus().performKeyInput { pressKey(Key.Escape) }
        }
    }

    @Test
    fun backAndCloseAskTheEditorsQuestion() = runComposeUiTest {
        seed()
        openADraft()
        back.backCompleted()
        waitFor(editor.discardTitle)
        onNodeWithText(shell.discardBody).assertDoesNotExist()
        assertEquals(listOf(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute()), stack())
        onNodeWithText(editor.keepEditing).performClick()
        waitGone(editor.discardTitle)

        leaveAsksAndDiscardReturnsToTheTemplates { onNodeWithContentDescription(strings.close).performClick() }
    }

    @Test
    fun escapeBackAndCloseLeaveTheTemplatesForTheList() = runComposeUiTest {
        seed()
        show(IllnessesRoute, AddIllnessRoute)
        val leaves = listOf<ComposeUiTest.() -> Unit>(
            { onNode(card(RASH)).requestFocus().performKeyInput { pressKey(Key.Escape) } },
            { back.backCompleted() },
            { onNodeWithContentDescription(strings.close).performClick() },
        )
        for (leave in leaves) {
            navigator.restore(NavigationSnapshot(listOf(listOf(IllnessesRoute, AddIllnessRoute))))
            waitFor(strings.blank)
            waitFor(RASH)

            leave()

            waitUntil(timeoutMillis = WAIT) { stack() == listOf<NavKey>(IllnessesRoute) }
            waitFor(strings.pickAnIllness)
        }
    }

    // What the draft outlives

    @Test
    fun theDraftOutlivesAResizeToOnePaneAndBack() = runComposeUiTest {
        seed()
        openADraft()
        val withDraft = stack()

        windowWidth = COMPACT
        waitForList(shown = false)
        nameField().assertTextContains(DRAFT)
        assertEquals(withDraft, stack())

        windowWidth = EXPANDED
        waitForList(shown = true)
        nameField().assertTextContains(DRAFT)
        assertEquals(withDraft, stack())
        onNodeWithContentDescription(strings.close).performClick()
        waitFor(editor.discardTitle)
    }

    /**
     * Insights and back, and a quick log and back, keep the draft and ask nothing; the quick log's pane takes the
     * list's place beside the editor, whose Save stays in reach.
     */
    @Test
    fun insightsAndAQuickLogKeepTheDraft() = runComposeUiTest {
        seed()
        openADraft()

        navigator.switchTo(InsightsRoute)
        waitGone(editor.newTitle)
        navigator.switchTo(IllnessesRoute)
        waitFor(editor.newTitle)
        nameField().assertTextContains(DRAFT)

        navigator.openCheckIn()
        waitUntil(timeoutMillis = WAIT) { stack().last() is CheckInRoute }
        waitForList(shown = false)
        onNodeWithText(editor.newTitle).assertIsDisplayed()
        editorsSave().assertIsDisplayed()
        navigator.goBackFrom { it is CheckInRoute }
        waitForList(shown = true)
        nameField().assertTextContains(DRAFT)
        onNodeWithText(shell.discardBody).assertDoesNotExist()
    }

    /**
     * Saved beside the quick log's pane: the check-in stays as it is, nothing asks about the saved illness and Save is
     * not offered again; once the check-in closes the editor is gone and the rail goes where it is asked to.
     */
    @Test
    fun aSaveBesideTheQuickLogLeavesWhenItCloses() = runComposeUiTest {
        seed()
        openADraft()
        navigator.openCheckIn()
        waitUntil(timeoutMillis = WAIT) { stack().last() is CheckInRoute }
        val withCheckIn = stack()

        editorsSave().performClick()
        waitUntil(timeoutMillis = WAIT) {
            onAllNodes(hasText(editor.save) and isEnabled() and outsideCheckIn).fetchSemanticsNodes().isEmpty()
        }
        waitForIdle()
        assertEquals(withCheckIn, stack())

        back.backCompleted()
        waitUntil(timeoutMillis = WAIT) { stack() == listOf<NavKey>(IllnessesRoute) }
        waitUntil(timeoutMillis = WAIT) { onAllNodes(card(DRAFT)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(shell.navToday).performClick()
        waitUntil(timeoutMillis = WAIT) { stack() == listOf<NavKey>(TodayRoute) }
        onNodeWithText(shell.discardBody).assertDoesNotExist()
    }

    /**
     * A metric typed over an unchanged illness, and at once a change of destination: the app asks, and "Keep editing"
     * keeps the metric editor with its text (owner, 2026-12-22, S994).
     */
    @Test
    fun aHalfFilledMetricIsAskedAboutBeforeANavigationDropsIt() = runComposeUiTest {
        seed()
        show(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute())
        waitFor(editor.newTitle)
        onNodeWithText(editor.addMetric).performScrollTo().performClick()
        waitUntil(timeoutMillis = WAIT) { stack().last() is MetricEditorRoute }
        val metricName = hasSetTextAction() and hasText(editor.nameLabel) and hasAnyAncestor(isDialog())

        onNode(metricName).performTextReplacement(DRAFT)
        runOnUiThread { koin.get<ShellStore>().dispatch(ShellIntent.SelectDestination(ShellDestination.Today)) }

        waitFor(shell.discardBody)
        onNodeWithText(shell.keepEditing).performClick()
        waitGone(shell.discardBody)
        assertTrue(stack().last() is MetricEditorRoute)
        onNode(metricName).assertTextContains(DRAFT)
    }

    /**
     * A draft closed and discarded, then "Blank" at once, while the old editor still slides out of the pane: the new
     * editor is empty, not the old one with its text (two blank editors are told apart by their opening).
     */
    @Test
    fun aBlankEditorOpenedWhileTheLastOneLeavesIsEmpty() = runComposeUiTest {
        seed()
        openADraft()
        onNodeWithContentDescription(strings.close).performClick()
        waitFor(editor.discardTitle)
        mainClock.autoAdvance = false

        onNodeWithText(editor.discard).performClick()
        var frames = 0
        while (onAllNodes(hasText(strings.blank)).fetchSemanticsNodes().isEmpty() && frames < MANY_FRAMES) {
            mainClock.advanceTimeByFrame()
            frames++
        }
        assertEquals(listOf(IllnessesRoute, AddIllnessRoute), stack())
        var oldDrawnAtTheTap = false
        var taps = 0
        while (stack().last() !is IllnessEditorRoute && taps < MANY_FRAMES) {
            oldDrawnAtTheTap = onAllNodes(draftField()).fetchSemanticsNodes().isNotEmpty()
            onNodeWithText(strings.blank).performScrollTo().performClick()
            mainClock.advanceTimeByFrame()
            taps++
        }
        assertIs<IllnessEditorRoute>(stack().last(), "A tap got through")
        assertTrue(oldDrawnAtTheTap, "The old editor was still leaving when the tap got through")
        mainClock.autoAdvance = true

        waitForIdle()
        nameField().assertExists()
        onAllNodes(draftField()).assertCountEquals(0)
    }

    /** The name field, enabled or not, holding [DRAFT]. */
    private fun draftField(): SemanticsMatcher = hasText(editor.nameLabel) and hasText(DRAFT)

    // Focus and room

    @Test
    fun theEditorTakesTheFocusWhenItOpensBesideTheList() = runComposeUiTest {
        seed()
        show(IllnessesRoute, AddIllnessRoute)
        waitFor(strings.blank)

        onNodeWithText(strings.blank).performScrollTo().performClick()
        waitFor(editor.newTitle)

        val listEnd = onNode(card(RASH)).getUnclippedBoundsInRoot().right
        waitUntil(timeoutMillis = WAIT) { onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty() }
        // The first control of the editor's pane, its Close, not the field: no keyboard opens unasked.
        onNode(isFocused() and hasContentDescription(strings.close)).assertExists()
        assertTrue(onNode(isFocused()).getUnclippedBoundsInRoot().left > listEnd, "In the editor's pane")
    }

    /** The narrowest window with two panes, with text twice as large (A11Y-05): Save and Close stay in reach. */
    @Test
    fun atTheNarrowestWidthAndTwiceTheTextTheEditorStillFits() = runComposeUiTest {
        seed()
        windowWidth = NARROWEST_PANES
        fontScale = 2f
        openADraft()

        onNode(card(RASH)).assertIsDisplayed()
        val root = onRoot().getUnclippedBoundsInRoot()
        for (node in listOf(onNodeWithText(editor.save), onNodeWithContentDescription(strings.close))) {
            node.assertIsDisplayed()
            assertTrue(node.getUnclippedBoundsInRoot().right <= root.right)
        }
        onNodeWithText(editor.addMetric).performScrollTo().assertIsDisplayed()
    }

    /** Right to left the panes mirror: the list on the right, the editor on its left, both on the screen (UI-05). */
    @Test
    fun rightToLeftTheListIsOnTheRightOfTheEditor() = runComposeUiTest {
        koin.get<SettingsStore>().put(SettingKey.Language, storedTextOf(AppLanguage.Arabic))
        seed()
        val arabic = illnessesStrings(AppLanguage.Arabic).editor
        show(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute())
        waitFor(arabic.newTitle)
        waitFor(RASH)

        val list = onNode(card(RASH)).getUnclippedBoundsInRoot()
        val field = onNode(hasSetTextAction() and hasText(arabic.nameLabel)).getUnclippedBoundsInRoot()
        assertTrue(list.left > field.right, "The list $list is right of the field $field")
        assertTrue(field.left.value >= 0f, "The field is on the screen: $field")
    }

    /** At Compact density in the narrowest window with two panes, the list and the editor both fit (DS 6.1). */
    @Test
    fun atCompactDensityAndTheNarrowestWidthBothPanesFit() = runComposeUiTest {
        koin.get<SettingsStore>().put(SettingKey.DisplaySize, DISPLAY_SIZE_COMPACT)
        seed()
        windowWidth = NARROWEST_PANES
        openADraft()

        val root = onRoot().getUnclippedBoundsInRoot()
        val list = onNode(card(RASH)).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(nameField().getUnclippedBoundsInRoot().left > list.right, "The editor beside the list")
        for (node in listOf(onNodeWithText(editor.save), onNodeWithContentDescription(strings.close))) {
            node.assertIsDisplayed()
            assertTrue(node.getUnclippedBoundsInRoot().right <= root.right)
        }
    }

    private fun ComposeUiTest.leaveAsksAndDiscardReturnsToTheTemplates(leave: ComposeUiTest.() -> Unit) {
        leave()
        waitFor(editor.discardTitle)
        onNodeWithText(shell.discardBody).assertDoesNotExist()
        onNodeWithText(editor.discard).performClick()
        waitUntil(timeoutMillis = WAIT) { stack() == listOf(IllnessesRoute, AddIllnessRoute) }
    }

    /** The blank editor over the templates, with [DRAFT] typed and in State. */
    private fun ComposeUiTest.openADraft() {
        show(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute())
        waitFor(editor.newTitle)
        waitFor(RASH)
        nameField().performTextReplacement(DRAFT)
        waitUntil(timeoutMillis = WAIT) {
            onAllNodes(hasText(editor.save) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Not in the check-in's pane, which its title names: it has the illnesses' names and a Save too. */
    private val outsideCheckIn = !hasAnyAncestor(
        SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, checkInStrings(AppLanguage.English).howAreYou),
    )

    private fun ComposeUiTest.editorsSave() = onNode(hasText(editor.save) and outsideCheckIn)

    private fun card(name: String): SemanticsMatcher = hasText(name, substring = true) and hasClickAction() and
        !hasSetTextAction() and !hasAnyAncestor(isDialog()) and outsideCheckIn

    /** Waits until the list's cards are [shown] or gone; its title would not do, the rail has the same label. */
    private fun ComposeUiTest.waitForList(shown: Boolean) = waitUntil(timeoutMillis = WAIT) {
        onAllNodes(card(RASH)).fetchSemanticsNodes().isNotEmpty() == shown
    }

    private fun ComposeUiTest.nameField() = onNode(hasSetTextAction() and hasText(editor.nameLabel))

    private fun ComposeUiTest.waitFor(text: String) = waitUntil(timeoutMillis = WAIT) {
        onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun ComposeUiTest.waitGone(text: String) = waitUntil(timeoutMillis = WAIT) {
        onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty()
    }

    /** The shown stack. */
    private fun stack(): List<NavKey> = navigator.shownStackFlow.value

    /** One person, made active, with two illnesses, [RASH] and [WHEEZE]. */
    private suspend fun seed(): Pair<Illness, Illness> {
        val details = PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me)
        val sam = assertIs<Outcome.Success<Person>>(koin.get<PersonRepository>().create(details)).value
        koin.get<ActivePerson>().select(sam.id)
        return Pair(illness(sam, RASH), illness(sam, WHEEZE))
    }

    private suspend fun illness(person: Person, name: String): Illness {
        val details = IllnessDetails(name, Accent.Olive, IdentityShape.Arch)
        val created = koin.get<IllnessRepository>().create(person.id, details)
        val saved = assertIs<Outcome.Success<MetricSave<Illness>>>(created).value
        return assertIs<MetricSave.Saved<Illness>>(saved).value
    }

    /** The app's root with all its entries over [stack], in a window [windowWidth] wide. */
    private fun ComposeUiTest.show(vararg stack: NavKey) {
        koin = restartTestApp()
        navigator.restore(NavigationSnapshot(listOf(stack.toList())))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            val pixels = LocalDensity.current.density
            val window = object : WindowInfo {
                override val isWindowFocused: Boolean = true
                override val containerSize = IntSize((windowWidth * pixels).toInt(), (HEIGHT * pixels).toInt())
            }
            CompositionLocalProvider(
                LocalViewModelStoreOwner provides owner,
                LocalWindowInfo provides window,
                LocalDensity provides Density(pixels, fontScale),
            ) {
                AppRoot(appEntries)
            }
        }
        waitUntil(timeoutMillis = WAIT) { koin.get<StartupSettings>().isReady.value }
        waitUntil(timeoutMillis = WAIT) { koin.get<ShellStore>().state.value.destination != null }
        waitForIdle()
        assertEquals(stack.toList(), stack())
    }

    private companion object {
        const val MANY_FRAMES = 200
    }
}
