package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.width
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckInRepository
import com.raddware.flaremap.core.data.checkin.IllnessEntry
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.checkin.impl.checkInStrings
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val WINDOW_HEIGHT_DP = 800
private const val COMPACT = 400
private const val MEDIUM = 700
private const val EXPANDED = 1000
private const val WAIT = 10_000L
private const val ECZEMA = "Eczema"
private const val NOTES = "Notes"
private const val DRY = "Dry skin"

/**
 * The check-in on the app's own host, entries and data: a sheet in a compact window, a dialog in a medium one and a
 * pane beside the screen in a wider one, where every back reaches its own Back intent (ADR 0004, MVI-11, NAV-06).
 */
@OptIn(ExperimentalTestApi::class)
class CheckInFlowTest {
    private lateinit var koin: Koin
    private lateinit var sam: Person
    private lateinit var eczema: Illness
    private val strings = checkInStrings(AppLanguage.English)

    /** The entries' ViewModels, cleared after each test so no Store outlives it. */
    private val viewModels = ViewModelStore()

    /** The platform's back, as the window's back input sends it. */
    private val back = DirectNavigationEventInput()

    /** The window's width in dp. */
    private var windowWidth by mutableIntStateOf(COMPACT)

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        viewModels.clear()
        stopTestApp()
    }

    private val navigator get() = koin.get<AppNavigator>()

    private suspend fun addSam() {
        val details = PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.CaredFor)
        sam = assertIs<Outcome.Success<Person>>(koin.get<PersonRepository>().create(details)).value
        koin.get<ActivePerson>().select(sam.id)
    }

    private suspend fun addEczema() {
        val notes = MetricDetails(MetricType.Note, NOTES, required = true, MetricDirection.None, unit = null)
        val details = IllnessDetails(ECZEMA, Accent.Olive, IdentityShape.Arch)
        val created = koin.get<IllnessRepository>().create(sam.id, details, listOf(notes))
        eczema = assertIs<MetricSave.Saved<Illness>>(
            assertIs<Outcome.Success<MetricSave<Illness>>>(created).value,
        ).value
    }

    /** What the last check-in holds for the illness, nothing without one. */
    private suspend fun savedNotes(): List<ReadingValue> {
        val last = koin.get<CheckInRepository>().lastEntry(sam.id, eczema.id)
        return assertIs<Outcome.Success<IllnessEntry?>>(last).value?.readings.orEmpty().map { it.value }
    }

    // Where it opens

    /** Material's sheet is 640dp wide at most, and the test host's canvas is 1024dp whatever width the window says. */
    @Test
    fun itIsASheetInACompactWindow() = runComposeUiTest {
        open(COMPACT)

        onNode(isDialog()).assertExists()
        assertEquals(640f - 2 * 16, onNodeWithText(strings.save).getUnclippedBoundsInRoot().width.value, 1f)
    }

    /** 560dp wide, with the form's 16dp at each side of Save. */
    @Test
    fun itIsADialogInAMediumWindow() = runComposeUiTest {
        open(MEDIUM)

        onNode(isDialog()).assertExists()
        assertEquals(560f - 2 * 16, onNodeWithText(strings.save).getUnclippedBoundsInRoot().width.value, 1f)
    }

    /** 400dp wide, beside the screen, which is not under a modal. */
    @Test
    fun itIsAPaneInAnExpandedWindow() = runComposeUiTest {
        open(EXPANDED)

        onNode(isDialog()).assertDoesNotExist()
        assertEquals(400f - 2 * 16, onNodeWithText(strings.save).getUnclippedBoundsInRoot().width.value, 1f)
    }

    /** The entry moves from container to container, and a note's typing with it, also before State has it (UI-12). */
    @Test
    fun aNoteOutlivesAResizeThroughEveryContainer() = runComposeUiTest {
        open(COMPACT)
        mainClock.autoAdvance = false

        for ((width, form) in listOf(MEDIUM to 560f, EXPANDED to 400f, COMPACT to 640f)) {
            val typed = "$DRY $width"
            note().performTextReplacement(typed)
            windowWidth = width
            waitUntil(timeoutMillis = WAIT) {
                mainClock.advanceTimeByFrame()
                saveWidths() == listOf(form - 2 * 16)
            }
            note().assertTextContains(typed)
        }
        mainClock.autoAdvance = true
        waitUntil(timeoutMillis = WAIT) {
            onAllNodes(hasText(strings.save) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        note().assertTextContains("$DRY $COMPACT")
    }

    // Saving and leaving

    @Test
    fun aFilledCheckInIsSavedAndCloses() = runComposeUiTest {
        open(COMPACT)
        note().performScrollTo().performTextReplacement(DRY)
        waitUntil(timeoutMillis = WAIT) {
            onAllNodes(hasText(strings.save) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText(strings.save).performClick()

        waitUntil(timeoutMillis = WAIT) { stack() == listOf<NavKey>(TodayRoute) }
        assertEquals(listOf<ReadingValue>(ReadingValue.Text(DRY)), savedNotes())
    }

    @Test
    fun theSystemBackAsksFirstInTheSheet() = theSystemBackAsksFirst(COMPACT)

    @Test
    fun theSystemBackAsksFirstInTheDialog() = theSystemBackAsksFirst(MEDIUM)

    @Test
    fun theSystemBackAsksFirstInThePane() = theSystemBackAsksFirst(EXPANDED)

    private fun theSystemBackAsksFirst(width: Int) = runComposeUiTest {
        open(width)
        note().performScrollTo().performTextReplacement(DRY)
        waitForIdle()

        back.backCompleted()
        waitFor(strings.discardTitle)
        onNodeWithText(strings.keepEditing).performClick()
        untilGone(strings.discardTitle)
        note().assertTextContains(DRY)

        back.backCompleted()
        waitFor(strings.discardTitle)
        onNodeWithText(strings.discard).performClick()
        waitUntil(timeoutMillis = WAIT) { stack() == listOf<NavKey>(TodayRoute) }
        assertEquals(emptyList(), savedNotes())
    }

    @Test
    fun anUntouchedOneClosesAtOnce() = runComposeUiTest {
        open(COMPACT)

        back.backCompleted()

        waitUntil(timeoutMillis = WAIT) { stack() == listOf<NavKey>(TodayRoute) }
        onAllNodes(hasText(strings.discardTitle)).assertCountEquals(0)
    }

    /** Typing still in the field's pause is judged with the navigation of the same moment (S1129). */
    @Test
    fun goingToTodayWithAHalfTypedNoteAsksFirst() = runComposeUiTest {
        navigator.switchTo(InsightsRoute)
        open(COMPACT)
        val shell = koin.get<ShellStore>()
        waitUntil(timeoutMillis = WAIT) { shell.state.value.destination != null }
        mainClock.autoAdvance = false

        note().performTextReplacement(DRY)
        runOnUiThread { shell.dispatch(ShellIntent.SelectDestination(ShellDestination.Today)) }

        waitUntil(timeoutMillis = WAIT) {
            mainClock.advanceTimeByFrame()
            shell.state.value.asksToDiscard
        }
    }

    // No illness yet (S1126)

    @Test
    fun addIllnessOpensTheTemplatesAndTheWayBackShowsTheNewOne() = runComposeUiTest {
        addSam()
        show(COMPACT)
        waitFor(strings.addIllness)
        onNodeWithText(strings.addIllness).performClick()
        waitUntil(timeoutMillis = WAIT) { stack().last() == AddIllnessRoute }

        addEczema()
        navigator.goBackFrom { it is AddIllnessRoute }

        waitFor(ECZEMA)
        onNodeWithText(strings.howIs("Sam")).assertIsDisplayed()
        assertEquals(listOf(TodayRoute, CheckInRoute(opening = 0)), stack())
    }

    // After the process ended (S1130)

    /**
     * A saved check-in waits under another screen when the process ends, so it is not in the saved stacks, but what the
     * host saved for it is. The next check-in must not be taken for it: its note is empty.
     */
    @Test
    fun aCheckInOpenedAfterAProcessEndHasNothingOfTheOneBefore() {
        var saved = emptyMap<String, List<Any?>>()
        runComposeUiTest {
            val registry = SaveableStateRegistry(restoredValues = null) { true }
            open(COMPACT, registry = registry)
            note().performScrollTo().performTextReplacement(DRY)
            waitForIdle()
            navigator.navigate(AddIllnessRoute)
            AppCheckInNavigation(navigator).closeCheckIn(opening = 0)
            val left = listOf(listOf(TodayRoute, AddIllnessRoute))
            waitUntil(timeoutMillis = WAIT) { runOnIdle { navigator.snapshot().stacks } == left }
            waitForIdle()
            saved = runOnIdle { registry.performSave() }
        }
        viewModels.clear()

        runComposeUiTest {
            val restarted = AppNavigator(koin.get<AppDispatchers>())
            show(COMPACT, SaveableStateRegistry(saved) { true }, restarted)
            assertEquals(listOf(TodayRoute, AddIllnessRoute), restarted.backStackFlow.value)
            restarted.openCheckIn()
            waitFor(strings.save)
            waitForIdle()

            onAllNodes(hasText(DRY, substring = true)).assertCountEquals(0)
        }
    }

    private fun ComposeUiTest.note() = onNode(hasSetTextAction())

    private fun ComposeUiTest.waitFor(text: String) =
        waitUntil(timeoutMillis = WAIT) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.untilGone(text: String) =
        waitUntil(timeoutMillis = WAIT) { onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty() }

    private fun ComposeUiTest.saveWidths(): List<Float> = onAllNodes(hasText(strings.save)).let { all ->
        List(all.fetchSemanticsNodes().size) { all[it].getUnclippedBoundsInRoot().width.value }
    }

    private fun stack(): List<NavKey> = navigator.backStackFlow.value

    /** A new check-in for Sam's Eczema over Today in a window [width] wide, with its form shown. */
    private suspend fun ComposeUiTest.open(width: Int, registry: SaveableStateRegistry? = null) {
        addSam()
        addEczema()
        show(width, registry)
        waitFor(strings.save)
        waitForIdle()
    }

    /** The app's host with all its entries and its saving into [registry], and for this process a check-in opened. */
    private fun ComposeUiTest.show(
        width: Int,
        registry: SaveableStateRegistry? = null,
        shown: AppNavigator = navigator.also { it.openCheckIn() },
    ) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        windowWidth = width
        setContent {
            val window = CheckInTestWindow(windowWidth, density.density)
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            CompositionLocalProvider(
                LocalViewModelStoreOwner provides owner,
                LocalWindowInfo provides window,
                LocalSaveableStateRegistry provides (registry ?: LocalSaveableStateRegistry.current),
            ) {
                SavedBackStack(shown, RecordingLogger())
                AppTheme(darkTheme = false, reducedMotion = true) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = shown, goBackFrom = shown::goBackFrom, entries = appEntries)
                    }
                }
            }
        }
        waitForIdle()
    }
}

/** A window [widthDp] wide, in pixels at the test's density. */
private class CheckInTestWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (WINDOW_HEIGHT_DP * density).toInt())
}
