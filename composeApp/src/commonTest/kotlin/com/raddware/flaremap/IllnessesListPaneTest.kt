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
import kotlin.test.assertIs

private const val WIDE_DP = 1000
private const val COMPACT_DP = 400
private const val HEIGHT_DP = 800

/**
 * The Illnesses list as the list pane on the app's own graph and entries (P1 plan, section 7.7, row 1; ADR 0010,
 * decision 1): on a wide window it sits beside the detail placeholder, or beside an illness's detail with that
 * illness's card selected; on a compact window the detail is shown alone.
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

    /** One person, made active, with one illness named [ECZEMA]. */
    private suspend fun seedEczema(): Illness {
        val details = PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me)
        val sam = assertIs<Outcome.Success<Person>>(koin.get<PersonRepository>().create(details)).value
        koin.get<ActivePerson>().select(sam.id)
        val illness = koin.get<IllnessRepository>()
            .create(sam.id, IllnessDetails(ECZEMA, Accent.Olive, IdentityShape.Arch))
        return assertIs<MetricSave.Saved<Illness>>(assertIs<Outcome.Success<MetricSave<Illness>>>(illness).value).value
    }

    /** The app's host with the illness entries over [stack], in a window [widthDp] wide. */
    private fun ComposeUiTest.show(widthDp: Int, vararg stack: NavKey) {
        val navigator = koin.get<AppNavigator>()
        navigator.restore(NavigationSnapshot(listOf(stack.toList())))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        val window = PaneTestWindow(widthDp, density.density)
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppTheme(darkTheme = false, reducedMotion = true) {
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
    }

    private companion object {
        const val ECZEMA = "Eczema"
    }
}

/** A window of [widthDp] by [HEIGHT_DP], in pixels at the test's density. */
private class PaneTestWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (HEIGHT_DP * density).toInt())
}
