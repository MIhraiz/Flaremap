package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.checkin.impl.checkInStrings
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings
import com.raddware.flaremap.feature.people.api.PeopleNavigation
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.impl.peopleStrings
import com.raddware.flaremap.feature.today.api.TodayRoute
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val WIDTH_DP = 1000
private const val HEIGHT_DP = 800
private const val WAIT = 10_000L
private const val SAM = "Sam"
private const val TYPED = "Hives"

/**
 * An editor saved beside the quick log's pane waits to leave when the process ends, so it is not in the saved stacks,
 * but what the host saved for it is. The next new editor must not be taken for it: its name is empty (ADR 0004,
 * addendum of 2026-12-23). On the app's own host, entries and data, in an expanded window.
 */
@OptIn(ExperimentalTestApi::class)
class EditorAfterProcessEndTest {
    private lateinit var koin: Koin
    private val checkIn = checkInStrings(AppLanguage.English)

    /** The entries' ViewModels, cleared with each process, so no Store outlives it. */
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

    private val navigator get() = koin.get<AppNavigator>()

    @Test
    fun aNewIllnesssEditorOpenedAfterAProcessEndIsEmpty() {
        val editor = illnessesStrings(AppLanguage.English).editor
        val texts = EditorTexts(name = editor.nameLabel, save = editor.save)
        aNewEditorIsEmptyAfterAProcessEnd(
            texts,
            kept = listOf(TodayRoute, IllnessesRoute),
            isEditor = { it is IllnessEditorRoute },
            showList = { navigator.switchTo(IllnessesRoute) },
        ) {
            koin.get<IllnessesNavigation>().addIllness()
            koin.get<IllnessesNavigation>().addBlankIllness()
        }
    }

    @Test
    fun aNewPersonsEditorOpenedAfterAProcessEndIsEmpty() {
        val people = peopleStrings(AppLanguage.English)
        aNewEditorIsEmptyAfterAProcessEnd(
            EditorTexts(name = people.nameLabel, save = people.save),
            kept = listOf(TodayRoute, PeopleRoute),
            isEditor = { it is PersonEditorRoute },
            showList = { navigator.navigate(PeopleRoute) },
        ) { koin.get<PeopleNavigation>().addPerson() }
    }

    /**
     * Types a name in the editor [open] opens over [showList]'s screen, saves it beside the quick log, ends the process
     * and closes the quick log. [kept] is what is in the stacks then, and the editor [open] opens over it is empty.
     */
    private fun aNewEditorIsEmptyAfterAProcessEnd(
        texts: EditorTexts,
        kept: List<NavKey>,
        isEditor: (NavKey) -> Boolean,
        showList: () -> Unit,
        open: () -> Unit,
    ) {
        // Enabled or not: an editor that waits to leave takes no typing.
        val nameField = SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText) and hasText(texts.name)
        val editorsSave = hasText(texts.save) and isEnabled() and outsideCheckIn
        var saved = emptyMap<String, List<Any?>>()
        runComposeUiTest {
            koin.seedPerson(SAM)
            val registry = SaveableStateRegistry(restoredValues = null) { true }
            show(registry)
            runOnUiThread {
                showList()
                open()
            }
            waitFor(nameField)
            onNode(nameField).performTextReplacement(TYPED)
            waitFor(editorsSave)
            runOnUiThread { navigator.openCheckIn() }
            waitFor(hasText(checkIn.howIs(SAM)))

            onNode(editorsSave).performClick()
            waitUntil(timeoutMillis = WAIT) {
                runOnIdle { navigator.snapshot().stacks.flatten().none(isEditor) }
            }
            waitForIdle()
            assertTrue(stack().any(isEditor), "It waits under the quick log: ${stack()}")
            assertEquals(TYPED, nameIn(nameField), "The host still has its text to save")
            saved = runOnIdle { registry.performSave() }
        }
        viewModels.clear()
        koin = restartTestApp()

        runComposeUiTest {
            show(SaveableStateRegistry(saved) { true })
            assertEquals(kept + CheckInRoute(opening = 0), stack())
            runOnUiThread { navigator.goBackFrom { it is CheckInRoute } }
            waitUntil(timeoutMillis = WAIT) { stack() == kept }
            runOnUiThread { open() }
            waitFor(nameField)
            waitForIdle()

            assertEquals("", nameIn(nameField), "The new editor's name, with ${stack()}")
        }
    }

    /** Not in the quick log's pane, which its title names: it has a Save too. */
    private val outsideCheckIn = !hasAnyAncestor(
        SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, checkIn.howIs(SAM)),
    )

    private fun ComposeUiTest.nameIn(field: SemanticsMatcher): String? =
        onNode(field).fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text

    private fun ComposeUiTest.waitFor(node: SemanticsMatcher) =
        waitUntil(timeoutMillis = WAIT) { onAllNodes(node).fetchSemanticsNodes().isNotEmpty() }

    private fun stack(): List<NavKey> = navigator.backStackFlow.value

    /** The app's host with all its entries, over what [registry] restores, and saved into it. */
    private fun ComposeUiTest.show(registry: SaveableStateRegistry) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        val window = ExpandedTestWindow(density.density)
        val shown = navigator
        setContent {
            CompositionLocalProvider(
                LocalViewModelStoreOwner provides owner,
                LocalWindowInfo provides window,
                LocalSaveableStateRegistry provides registry,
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

/** What an editor calls its name field and its Save. */
private class EditorTexts(val name: String, val save: String)

/** An expanded window, in pixels at the test's density. */
private class ExpandedTestWindow(density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((WIDTH_DP * density).toInt(), (HEIGHT_DP * density).toInt())
}
