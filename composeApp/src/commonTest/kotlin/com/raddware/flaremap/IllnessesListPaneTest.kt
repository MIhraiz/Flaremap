package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.MetricSave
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
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnessdetail.impl.illnessDetailEntries
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.impl.illnessesEntries
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings
import com.raddware.flaremap.feature.today.impl.todayEntries
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val WIDE_DP = 1000
private const val COMPACT_DP = 400
private const val HEIGHT_DP = 800

/** Frames into a one-pane push with full motion: both the list and the detail are still drawn. */
private const val PUSH_FRAMES = 5

/**
 * The Illnesses list as the list pane on the app's own graph and entries (P1 plan, section 7.7, row 1; ADR 0010,
 * decision 1): on a wide window it sits beside the detail placeholder, or beside an illness's detail with that
 * illness's card selected, which follows every opening and Back; on a compact window the detail is shown alone, and no
 * card is selected even while the detail pushes in.
 */
class IllnessesListPaneTest {
    private lateinit var koin: Koin
    private val strings = illnessesStrings(AppLanguage.English)

    /** The entries' ViewModels, cleared after each test so no Store, nor the list's day timer, outlives it. */
    private val viewModels = ViewModelStore()

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        viewModels.clear()
        stopTestApp()
    }

    @Test
    fun onAWideWindowTheListSitsBesideThePlaceholder() = runComposeUiTest {
        seedEczema()
        show(WIDE_DP, IllnessesRoute)

        waitUntil { onAllNodes(hasText(ECZEMA)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(strings.pickAnIllness).assertIsDisplayed()
        onAllNodes(isSelected()).assertCountEquals(0)
    }

    @Test
    fun onAWideWindowTheOpenIllnessIsSelectedBesideItsDetail() = runComposeUiTest {
        val eczema = seedEczema()
        show(WIDE_DP, IllnessesRoute, IllnessDetailRoute(illnessId = eczema.id))

        waitUntil { onAllNodes(isSelected()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(isSelected()).assertCountEquals(1)
        onAllNodes(isSelected() and hasText(ECZEMA)).assertCountEquals(1)
        onNodeWithText(strings.title).assertIsDisplayed()
    }

    @Test
    fun onACompactWindowTheDetailIsShownAlone() = runComposeUiTest {
        val eczema = seedEczema()
        show(COMPACT_DP, IllnessesRoute, IllnessDetailRoute(illnessId = eczema.id))

        onNodeWithText(strings.title).assertDoesNotExist()
        onNodeWithText(strings.pickAnIllness).assertDoesNotExist()
    }

    @Test
    fun openingACardSelectsItAndOpeningAnotherMovesTheSelection() = runComposeUiTest {
        val eczema = seedEczema()
        val migraine = seed(MIGRAINE, eczema.personId)
        val navigator = show(WIDE_DP, IllnessesRoute)
        waitUntil { onAllNodes(hasText(MIGRAINE)).fetchSemanticsNodes().isNotEmpty() }

        onNodeWithText(MIGRAINE).performClick()
        assertSelected(MIGRAINE)
        assertEquals(listOf(IllnessesRoute, IllnessDetailRoute(migraine.id)), navigator.shownStackFlow.value)

        onNodeWithText(ECZEMA).performClick()
        assertSelected(ECZEMA)
        assertEquals(listOf(IllnessesRoute, IllnessDetailRoute(eczema.id)), navigator.shownStackFlow.value)
    }

    @Test
    fun backClearsTheSelectionAndShowsThePlaceholder() = runComposeUiTest {
        val eczema = seedEczema()
        val navigator = show(WIDE_DP, IllnessesRoute, IllnessDetailRoute(illnessId = eczema.id))
        assertSelected(ECZEMA)

        navigator.goBack()

        waitUntil { onAllNodes(isSelected()).fetchSemanticsNodes().isEmpty() }
        onNodeWithText(ECZEMA).assertIsDisplayed()
        onNodeWithText(strings.pickAnIllness).assertIsDisplayed()
    }

    /**
     * Part of the way into the one-pane push the list is still drawn while the detail is already open, so the list's
     * State carries the open illness; still no card is selected, because the list is not beside a detail.
     */
    @Test
    fun onOnePaneNoCardIsSelectedWhileTheDetailPushesIn() = runComposeUiTest {
        val eczema = seedEczema()
        val navigator = show(COMPACT_DP, IllnessesRoute, reducedMotion = false)
        waitUntil { onAllNodes(hasText(ECZEMA)).fetchSemanticsNodes().isNotEmpty() }
        mainClock.autoAdvance = false

        onNodeWithText(ECZEMA).performClick()
        repeat(PUSH_FRAMES) { mainClock.advanceTimeByFrame() }

        assertEquals(IllnessDetailRoute(eczema.id), navigator.shownStackFlow.value.last())
        onNodeWithText(ECZEMA).assertExists()
        onAllNodes(isSelected()).assertCountEquals(0)
        onNodeWithText(strings.pickAnIllness).assertDoesNotExist()
    }

    /** One card is selected, the card of [name]. */
    private fun ComposeUiTest.assertSelected(name: String) {
        waitUntil { onAllNodes(isSelected() and hasText(name)).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(isSelected()).assertCountEquals(1)
    }

    /** One person, made active, with one illness named [ECZEMA]. */
    private suspend fun seedEczema(): Illness {
        val details = PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me)
        val sam = assertIs<Outcome.Success<Person>>(koin.get<PersonRepository>().create(details)).value
        koin.get<ActivePerson>().select(sam.id)
        return seed(ECZEMA, sam.id)
    }

    private suspend fun seed(name: String, personId: String): Illness {
        val illness = koin.get<IllnessRepository>()
            .create(personId, IllnessDetails(name, Accent.Olive, IdentityShape.Arch))
        return assertIs<MetricSave.Saved<Illness>>(assertIs<Outcome.Success<MetricSave<Illness>>>(illness).value).value
    }

    /** The app's host with the illness entries over [stack], in a window [widthDp] wide. */
    private fun ComposeUiTest.show(widthDp: Int, vararg stack: NavKey, reducedMotion: Boolean = true): AppNavigator {
        val navigator = koin.get<AppNavigator>()
        navigator.restore(NavigationSnapshot(listOf(stack.toList())))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        val window = PaneTestWindow(widthDp, density.density)
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppTheme(darkTheme = false, reducedMotion = reducedMotion) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = navigator, goBackFrom = navigator::goBackFrom) {
                            // The start destination's stack stays below the restored one (`AppNavigator.restore`).
                            todayEntries()
                            illnessesEntries()
                            illnessDetailEntries()
                        }
                    }
                }
            }
        }
        waitForIdle()
        return navigator
    }

    private companion object {
        const val ECZEMA = "Eczema"
        const val MIGRAINE = "Migraine"
    }
}

/** A window of [widthDp] by [HEIGHT_DP], in pixels at the test's density. */
private class PaneTestWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (HEIGHT_DP * density).toInt())
}
