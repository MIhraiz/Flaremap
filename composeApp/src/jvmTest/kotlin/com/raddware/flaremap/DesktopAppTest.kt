package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.feature.people.api.PeopleRoute
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertIs

/**
 * The desktop app as `main` starts it: the real graph, over test directories instead of the user's, and the Swing
 * main dispatcher (KMP-04). The root follows the stored logging setting from the real Room database. The start screen
 * is Today (ADR 0014), whose ViewModel, Settings' and the people screens' come from the real graph.
 */
class DesktopAppTest {
    @AfterTest
    fun stop() {
        stopTestApp()
    }

    @Test
    fun theAppStartsOnTodayAndOpensSettingsOnTheRealGraphAndTheSwingMainDispatcher() = runComposeUiTest {
        showApp()
        val settings = hasContentDescription(EnglishAppStrings.today.settings) and hasClickAction()
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(settings).fetchSemanticsNodes().isNotEmpty() }
        onNode(isHeading() and hasText(EnglishAppStrings.today.title)).assertExists()

        onNode(settings).performClick()

        awaitText(EnglishAppStrings.settings.appearance)
    }

    @Test
    fun thePeopleListOpensAPersonOnTheRealGraphAndTheSwingMainDispatcher() = runComposeUiTest {
        val koin = showApp()
        val sam = PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me)
        assertIs<Outcome.Success<Person>>(koin.get<PersonRepository>().create(sam))
        koin.get<AppNavigator>().navigate(PeopleRoute)

        val row = hasText("Sam") and hasClickAction()
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(row).fetchSemanticsNodes().isNotEmpty() }
        onNode(row).performClick()

        // Only the editor has a field with the name.
        val name = hasSetTextAction() and hasText("Sam")
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(name).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ComposeUiTest.showApp(): Koin {
        val koin = startTestApp()
        assertIs<TestDirectories>(koin.get<AppDirectories>())
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { App() }
        }
        return koin
    }

    private fun ComposeUiTest.awaitText(text: String) {
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
