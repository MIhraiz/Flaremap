package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Start fresh?" by keyboard (UI-11, A11Y-04): no key deletes anything but one on "Delete everything" itself. */
@OptIn(ExperimentalTestApi::class)
class StartFreshKeyboardTest {
    private val intents = mutableListOf<StartErrorIntent>()
    private val texts = EnglishStartError
    private val fresh = EnglishStartFresh
    private val asked = StartErrorState(StorageCause.NotKnown, question = StartFreshQuestion())
    private val ticked = asked.copy(question = StartFreshQuestion(isUnderstood = true))
    private val back = DirectNavigationEventInput()
    private var state by mutableStateOf(asked.copy(question = null))

    /**
     * No control has the focus as it opens, and the first Tab goes to Close. The delete is on from the start here, so
     * that only where the focus is keeps a key from it.
     */
    @Test
    fun itsFirstFocusIsNotTheDelete() = runComposeUiTest {
        show()
        for (key in listOf(Key.Enter, Key.Spacebar)) {
            now(asked.copy(question = null))
            now(ticked)
            assertEquals("", focused())

            onNode(isDialog()).performKeyInput { pressKey(key) }
            waitForIdle()

            assertEquals(emptyList(), intents.toList(), "$key")
            onNode(isDialog()).performKeyInput { pressKey(Key.Tab) }
            waitForIdle()
            assertEquals(fresh.close, focused())
        }
    }

    @Test
    fun enterDeletesOnlyOnTheDeleteItself() = runComposeUiTest {
        show()
        now(ticked)
        val others = mapOf(
            hasContentDescription(fresh.close) to StartErrorIntent.CloseQuestion,
            hasText(texts.saveCopy) to StartErrorIntent.SaveCopy,
            isToggleable() to StartErrorIntent.SetUnderstood(false),
            hasText(fresh.cancel) to StartErrorIntent.CloseQuestion,
            hasText(fresh.deleteEverything) to StartErrorIntent.DeleteEverything(),
        )
        for ((control, intent) in others) {
            intents.clear()
            inQuestion(control).requestFocus().performKeyInput { pressKey(Key.Enter) }
            waitForIdle()

            assertEquals(listOf(intent), intents.toList())
        }
    }

    /** The safe answer comes before the one that deletes. */
    @Test
    fun tabReachesTheDeleteLast() = runComposeUiTest {
        show()
        now(ticked)
        inQuestion(hasContentDescription(fresh.close)).requestFocus()
        val order = mutableListOf(focused())
        repeat(4) {
            onNode(isFocused()).performKeyInput { pressKey(Key.Tab) }
            waitForIdle()
            order += focused()
        }

        val expected =
            listOf(fresh.close, texts.saveCopy, fresh.understood, fresh.cancel, fresh.deleteEverything)
        assertEquals(expected, order)
    }

    /** Escape reaches a dialog as the window's back. It is "Cancel": it closes the question only where that would. */
    @Test
    fun escapeClosesItOnlyWhereCancelWould() = runComposeUiTest {
        show()
        val unfinished = asked.copy(question = StartFreshQuestion(true, StartErrorNotice.DeleteUnfinished))
        val deleting = StartErrorWork.Deleting
        val rows = listOf(
            ticked to true,
            unfinished to true,
            ticked.copy(work = StartErrorWork.Saving) to true,
            ticked.copy(work = deleting) to false,
            unfinished.copy(work = deleting) to false,
        )
        for ((question, closes) in rows) {
            now(asked.copy(question = null))
            now(question)
            intents.clear()
            runOnIdle { back.backCompleted() }
            waitForIdle()

            val expected = listOf<StartErrorIntent>(StartErrorIntent.CloseQuestion).filter { closes }
            assertEquals(expected, intents.toList(), "$question")
        }
    }

    private fun ComposeUiTest.inQuestion(control: SemanticsMatcher): SemanticsNodeInteraction =
        onNode(control and hasClickAction() and hasAnyAncestor(isDialog()))

    /** What the control with the focus says; empty when nothing has it. */
    private fun ComposeUiTest.focused(): String = onAllNodes(isFocused()).fetchSemanticsNodes().joinToString { node ->
        val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        (texts + node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()).joinToString()
    }

    private fun ComposeUiTest.show() {
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            val window = LocalWindowInfo.current
            val focusedWindow = object : WindowInfo by window {
                override val isWindowFocused: Boolean = true
            }
            CompositionLocalProvider(LocalWindowInfo provides focusedWindow) {
                AppTheme(darkTheme = false, reducedMotion = true, language = AppLanguage.English) {
                    ProvideAppStrings(AppLanguage.English) {
                        AppWindowSizeProvider(AppWindowSize.Expanded) {
                            StartErrorScreen(state, onIntent = { intents += it })
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.now(next: StartErrorState) {
        state = next
        waitForIdle()
    }
}
