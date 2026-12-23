package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.EditedMetric
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.impl.peopleStrings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val COMPACT = 400
private const val MEDIUM = 700
private const val EXPANDED = 1000
private const val HEIGHT = 800
private const val WAIT = 10_000L
private const val SAM = "Sam"
private const val RASH = "Rash"
private const val NEW_NAME = "Rami"

/**
 * The person and illness editors by keyboard alone while a write runs (S1252): Enter in the name saves and turns the
 * name off, which must not leave the keyboard with no focus, in any container. On the app's whole root, with a write
 * that waits. A key goes to the window, not to a node, so it reaches only what the focus reaches.
 */
@OptIn(ExperimentalTestApi::class)
class EditorKeyboardWhileSavingTest {
    private lateinit var koin: Koin
    private val viewModels = ViewModelStore()

    /** What the held write answers; it waits until then. */
    private val answer = CompletableDeferred<Outcome<Unit>>()
    private val navigator get() = koin.get<AppNavigator>()

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        answer.complete(Outcome.Failure(AppError.Storage))
        viewModels.clear()
        stopTestApp()
    }

    @Test
    fun aFailedSaveGivesTheKeyboardBackInThePersonSheet() = runComposeUiTest { failedSave(openPerson(COMPACT)) }

    @Test
    fun aFailedSaveGivesTheKeyboardBackInThePersonDialog() = runComposeUiTest { failedSave(openPerson(MEDIUM)) }

    @Test
    fun aFailedSaveGivesTheKeyboardBackInThePersonPane() = runComposeUiTest { failedSave(openPerson(EXPANDED)) }

    @Test
    fun aFailedSaveGivesTheKeyboardBackInTheIllnessPane() = runComposeUiTest { failedSave(openIllness(EXPANDED)) }

    /** On one pane Escape is the window's own (ADR 0004), which the test host does not have (`UNVERIFIED.md`). */
    @Test
    fun aFailedSaveGivesTheKeyboardBackInTheIllnessEditorAlone() = runComposeUiTest {
        failedSave(openIllness(COMPACT), escapeAsks = false)
    }

    @Test
    fun aSaveEndsAfterAnEscapeInThePersonPane() = runComposeUiTest {
        endedSave(openPerson(EXPANDED))

        val people = koin.get<PersonRepository>().observeVisible().first()
        assertEquals(listOf(NEW_NAME), assertIs<Outcome.Success<List<Person>>>(people).value.map { it.name })
    }

    @Test
    fun aSaveEndsAfterAnEscapeInTheIllnessPane() = runComposeUiTest {
        val editor = openIllness(EXPANDED)
        endedSave(editor)

        waitUntil(timeoutMillis = WAIT) { has(hasText(NEW_NAME, substring = true) and hasClickAction()) }
    }

    /** The focus is in the editor while its write runs: Tab goes to its first control, not to the window's. */
    @Test
    fun tabWhileSavingGoesToThePersonEditorsClose() = runComposeUiTest { tabWhileSaving(openPerson(EXPANDED)) }

    @Test
    fun tabWhileSavingGoesToTheIllnessEditorsClose() = runComposeUiTest { tabWhileSaving(openIllness(EXPANDED)) }

    /** Save pressed by keyboard goes off too, with the focus on it. */
    @Test
    fun aFailedSavePressedOnTheButtonGivesTheKeyboardBack() = runComposeUiTest {
        val editor = openIllness(EXPANDED)
        type(editor)
        onNode(hasText(editor.save) and isEnabled()).requestFocus().performKeyInput { pressKey(Key.Enter) }
        waitUntilOff(editor)

        fail(editor)

        waitUntil(timeoutMillis = WAIT) { has(isFocused() and field(editor)) }
    }

    /** Focus moved to the list while the write runs is not taken back. */
    @Test
    fun focusMovedToTheListWhileSavingStaysThere() = runComposeUiTest {
        val editor = openIllness(EXPANDED)
        saveByEnter(editor)
        val card = hasText(RASH, substring = true) and hasClickAction()
        onNode(card).requestFocus()

        fail(editor)

        waitUntil(timeoutMillis = WAIT) { has(field(editor)) }
        waitForIdle()
        onNode(isFocused() and card).assertExists()
    }

    private fun ComposeUiTest.failedSave(editor: Editor, escapeAsks: Boolean = true) {
        val before = stack()
        saveByEnter(editor)
        press(editor, Key.Escape)

        fail(editor)

        waitUntil(timeoutMillis = WAIT) { has(isFocused() and field(editor)) }
        onNode(field(editor)).assertTextContains(NEW_NAME)
        onNodeWithText(editor.discardTitle).assertDoesNotExist()
        assertEquals(before, stack())
        press(editor, Key.Tab)
        waitUntil(timeoutMillis = WAIT) { has(isFocused() and hasText(editor.firstColour)) }
        if (!escapeAsks) return
        press(editor, Key.Escape)
        waitUntil(timeoutMillis = WAIT) { has(hasText(editor.discardTitle)) }
        assertEquals(before, stack())
    }

    private fun ComposeUiTest.endedSave(editor: Editor) {
        val before = stack()
        saveByEnter(editor)
        press(editor, Key.Escape)
        waitForIdle()
        onNodeWithText(editor.discardTitle).assertDoesNotExist()
        assertEquals(before, stack())

        answer.complete(Outcome.Success(Unit))

        waitUntil(timeoutMillis = WAIT) { stack() == before.dropLast(1) }
    }

    private fun ComposeUiTest.tabWhileSaving(editor: Editor) {
        saveByEnter(editor)

        press(editor, Key.Tab)

        waitUntil(timeoutMillis = WAIT) { has(isFocused() and hasContentDescription(editor.close)) }
    }

    private fun ComposeUiTest.saveByEnter(editor: Editor) {
        type(editor)
        press(editor, Key.Enter)
        waitUntilOff(editor)
    }

    private fun ComposeUiTest.type(editor: Editor) {
        waitUntil(timeoutMillis = WAIT) { has(field(editor)) }
        onNode(field(editor)).requestFocus().performTextReplacement(NEW_NAME)
        waitUntil(timeoutMillis = WAIT) { has(hasText(editor.save) and isEnabled()) }
    }

    /** Waits until the name is off, which has no text to set, and the frame after it. */
    private fun ComposeUiTest.waitUntilOff(editor: Editor) {
        waitUntil(timeoutMillis = WAIT) { !has(field(editor)) }
        waitForIdle()
    }

    private fun ComposeUiTest.fail(editor: Editor) {
        answer.complete(Outcome.Failure(AppError.Storage))
        waitUntil(timeoutMillis = WAIT) { has(hasText(editor.saveFailed)) }
    }

    /** [key] to the window, or the sheet's or dialog's layer, that has the editor, wherever its focus is. */
    private fun ComposeUiTest.press(editor: Editor, key: Key) {
        onNode(isRoot() and hasAnyDescendant(hasText(editor.nameLabel))).performKeyInput { pressKey(key) }
    }

    private fun field(editor: Editor): SemanticsMatcher = hasSetTextAction() and hasText(editor.nameLabel)

    private fun ComposeUiTest.has(matcher: SemanticsMatcher): Boolean =
        onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    /** The shown stack. */
    private fun stack(): List<NavKey> = navigator.shownStackFlow.value

    private suspend fun ComposeUiTest.openPerson(width: Int): Editor {
        val sam = koin.seedPerson(SAM)
        restart()
        koin.declare<PersonRepository>(HeldPeople(koin.get(), answer))
        show(width, PeopleRoute, PersonEditorRoute(sam.id))
        val words = peopleStrings(AppLanguage.English)
        return Editor(words.nameLabel, words.save, words.close, words.saveFailed, words.discardTitle)
    }

    private suspend fun ComposeUiTest.openIllness(width: Int): Editor {
        val sam = koin.seedPerson(SAM)
        koin.get<ActivePerson>().select(sam.id)
        val details = IllnessDetails(RASH, Accent.Olive, IdentityShape.Arch)
        val created = koin.get<IllnessRepository>().create(sam.id, details)
        val rash = assertIs<MetricSave.Saved<Illness>>(assertIs<Outcome.Success<MetricSave<Illness>>>(created).value)
        restart()
        koin.declare<IllnessRepository>(HeldIllnesses(koin.get(), answer))
        show(width, IllnessesRoute, IllnessEditorRoute(illnessId = rash.value.id))
        val strings = illnessesStrings(AppLanguage.English)
        val words = strings.editor
        return Editor(words.nameLabel, words.save, strings.close, words.saveFailed, words.discardTitle)
    }

    private fun restart() {
        koin = restartTestApp()
    }

    /** The app's root with all its entries over [stack], in a window [width] wide. */
    private fun ComposeUiTest.show(width: Int, vararg stack: NavKey) {
        navigator.restore(NavigationSnapshot(listOf(stack.toList())))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        val pixels = density.density
        val window = object : WindowInfo {
            override val isWindowFocused: Boolean = true
            override val containerSize = IntSize((width * pixels).toInt(), (HEIGHT * pixels).toInt())
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppRoot(appEntries)
            }
        }
        waitUntil(timeoutMillis = WAIT) { koin.get<StartupSettings>().isReady.value }
        waitForIdle()
        assertEquals(stack.toList(), stack())
    }
}

/** The words by which a test finds an editor's parts. */
private class Editor(
    val nameLabel: String,
    val save: String,
    val close: String,
    val saveFailed: String,
    val discardTitle: String,
) {
    /** What is after the name in the form. */
    val firstColour: String = "Terracotta"
}

/** The stored people, whose update waits for [answer]. */
private class HeldPeople(
    private val stored: PersonRepository,
    private val answer: CompletableDeferred<Outcome<Unit>>,
) : PersonRepository by stored {
    override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> =
        when (val result = answer.await()) {
            is Outcome.Failure -> result
            is Outcome.Success -> stored.update(personId, details)
        }
}

/** The stored illnesses, whose saved edits wait for [answer]. */
private class HeldIllnesses(
    private val stored: IllnessRepository,
    private val answer: CompletableDeferred<Outcome<Unit>>,
) : IllnessRepository by stored {
    override suspend fun saveEdits(
        illnessId: String,
        details: IllnessDetails,
        metrics: List<EditedMetric>,
    ): Outcome<MetricSave<Unit>> = when (val result = answer.await()) {
        is Outcome.Failure -> result
        is Outcome.Success -> stored.saveEdits(illnessId, details, metrics)
    }
}
