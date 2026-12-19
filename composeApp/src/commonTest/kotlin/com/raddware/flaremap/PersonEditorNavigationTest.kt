package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.Outcome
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
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.impl.peopleEntries
import com.raddware.flaremap.feature.people.impl.peopleStrings
import com.raddware.flaremap.feature.today.impl.todayEntries
import kotlinx.coroutines.flow.first
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val COMPACT_WIDTH_DP = 400
private const val WINDOW_HEIGHT_DP = 800

/**
 * The person editor on the app's own graph and entries (P1 plan, section 7.7, people row 2): opened above the list from
 * its route, saving adds or changes the person and leaves the list, and the last person cannot be deleted.
 */
class PersonEditorNavigationTest {
    private lateinit var koin: Koin
    private val strings = peopleStrings(AppLanguage.English)

    /** The entries' ViewModels, cleared after each test so no Store outlives it. */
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
    fun addingAPersonSavesThemAndLeavesTheListShowingThem() = runComposeUiTest {
        seed(SAM)
        show(PeopleRoute, PersonEditorRoute())

        onNodeWithText(strings.save).assertIsNotEnabled()
        onNode(hasSetTextAction()).performTextReplacement(RAMI)
        waitUntil { enabled(strings.save) }
        onNodeWithText(strings.save).performClick()

        waitUntil { onAllNodes(hasText(strings.save)).fetchSemanticsNodes().isEmpty() }
        waitUntil { onAllNodes(hasText(RAMI)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(RAMI).assertIsDisplayed()
        onNodeWithText(SAM).assertIsDisplayed()
        assertEquals(setOf(SAM, RAMI), people().map { it.name }.toSet())
    }

    @Test
    fun theLastPersonsEditorOffersNoDelete() = runComposeUiTest {
        val sam = seed(SAM)
        show(PeopleRoute, PersonEditorRoute(personId = sam.id))

        waitUntil { onAllNodes(hasText(strings.deletePerson)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(strings.deletePerson).assertIsNotEnabled()
        onNodeWithText(strings.lastPersonReason).assertIsDisplayed()
    }

    @Test
    fun deletingAPersonAsksThenRemovesThemAndLeavesTheList() = runComposeUiTest {
        val sam = seed(SAM)
        seed(NOOR)
        show(PeopleRoute, PersonEditorRoute(personId = sam.id))

        waitUntil { onAllNodes(hasText(strings.deletePerson)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(strings.deletePerson).assertIsEnabled()
        onNodeWithText(strings.deletePerson).performClick()
        onNodeWithText(strings.deleteTitle(SAM)).assertIsDisplayed()
        assertEquals(2, people().size, "nothing is deleted before the answer")
        onNodeWithText(strings.delete).performClick()

        waitUntil { onAllNodes(hasText(strings.deletePerson)).fetchSemanticsNodes().isEmpty() }
        assertEquals(listOf(NOOR), people().map { it.name })
    }

    private fun ComposeUiTest.enabled(text: String): Boolean =
        onAllNodes(hasText(text) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private suspend fun people(): List<Person> =
        assertIs<Outcome.Success<List<Person>>>(koin.get<PersonRepository>().observeVisible().first()).value

    private suspend fun seed(name: String): Person {
        val details = PersonDetails(name, Accent.Blue, IdentityShape.Square, Relation.CaredFor)
        return assertIs<Outcome.Success<Person>>(koin.get<PersonRepository>().create(details)).value
    }

    /** The app's host with the people entries over [stack], in a compact window, so the editor is a sheet. */
    private fun ComposeUiTest.show(vararg stack: NavKey) {
        val navigator = koin.get<AppNavigator>()
        navigator.restore(NavigationSnapshot(listOf(stack.toList())))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        val window = EditorTestWindow(density.density)
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppTheme(darkTheme = false, reducedMotion = true) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = navigator, goBackFrom = navigator::goBackFrom) {
                            // The start destination's stack stays below the restored one (`AppNavigator.restore`).
                            todayEntries()
                            peopleEntries()
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    private companion object {
        const val SAM = "Sam"
        const val NOOR = "Noor"
        const val RAMI = "Rami"
    }
}

/** A compact window, in pixels at the test's density. */
private class EditorTestWindow(density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize =
        IntSize((COMPACT_WIDTH_DP * density).toInt(), (WINDOW_HEIGHT_DP * density).toInt())
}
