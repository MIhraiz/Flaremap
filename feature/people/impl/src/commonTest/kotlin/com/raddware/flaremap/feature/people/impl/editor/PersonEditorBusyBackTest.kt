package com.raddware.flaremap.feature.people.impl.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.AppBackInterceptionHost
import com.raddware.flaremap.core.designsystem.AppModalRole
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.designsystem.rememberAppSceneStrategies
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.EnglishPeopleStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LIST = "list"
private const val EDITOR = "editor"
private const val COMPACT_DP = 400
private const val HEIGHT_DP = 800

/**
 * While a write runs, every back, the system's, Escape, a tap on the scrim and dragging the sheet, reaches the editor's
 * Back intent and nothing is popped (MVI-11; ADR 0004, amendment of 2026-12-14): the editor's interceptor is on then,
 * and its Processor does nothing with such a back (`PersonEditorProcessorTest`). The real screen in the real sheet.
 */
@OptIn(ExperimentalTestApi::class)
class PersonEditorBusyBackTest {
    private val form = PersonForm("Sam", Accent.Blue, IdentityShape.Arch, Relation.Me)
    private val saving = PersonEditorState(
        phase = ScreenPhase.Content(),
        personId = "p1",
        form = form,
        loaded = form,
        peopleCount = 2,
        work = PersonEditorWork.Saving,
    )
    private val stack = mutableStateListOf(LIST, EDITOR)
    private val intents = mutableListOf<PersonEditorIntent>()
    private val back = DirectNavigationEventInput()
    private var popped = 0

    @Test
    fun aBackWhileAWriteRunsIsTheEditorsByEachOfTheFour() = runComposeUiTest {
        show()

        val close = hasContentDescription(EnglishPeopleStrings.close)
        val backs = listOf(
            { back.backCompleted() },
            // On Close: the fields are off while the write runs (S1250).
            { onNode(close).requestFocus().performKeyInput { pressKey(Key.Escape) } },
            { onNode(isDialog()).performTouchInput { click(Offset(8f, 8f)) } },
            { onNode(hasText(EnglishPeopleStrings.save)).performTouchInput { swipeDown() } },
        )
        for ((index, each) in backs.withIndex()) {
            val before = intents.count { it is PersonEditorIntent.Back }
            each()
            waitForIdle()
            assertTrue(intents.count { it is PersonEditorIntent.Back } > before, "back $index reached the editor")
        }

        assertEquals(0, popped)
        assertEquals(listOf(LIST, EDITOR), stack.toList())
        onNode(hasText(EnglishPeopleStrings.save)).assertExists()
    }

    private fun ComposeUiTest.show() {
        val window = CompactWindow(density.density)
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            CompositionLocalProvider(LocalWindowInfo provides window) {
                AppTheme(darkTheme = false, reducedMotion = true) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppBackInterceptionHost<String>(
                            topContentKey = { stack.last() },
                            pop = {
                                popped++
                                stack.removeAt(stack.lastIndex)
                            },
                        ) { decorator, onBack ->
                            NavDisplay(
                                backStack = stack,
                                onBack = onBack,
                                entryDecorators = listOf(decorator),
                                sceneStrategies = rememberAppSceneStrategies(),
                                entryProvider = { key ->
                                    if (key == EDITOR) {
                                        NavEntry(key, contentKey = key, metadata = AppModalRole.form()) {
                                            PersonEditorScreen(saving, onIntent = { intent -> intents += intent })
                                        }
                                    } else {
                                        NavEntry(key, contentKey = key) { Box(Modifier.fillMaxSize()) }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
        waitForIdle()
    }
}

/** A compact window, in pixels at the test's density, so the editor is in the sheet. */
private class CompactWindow(density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((COMPACT_DP * density).toInt(), (HEIGHT_DP * density).toInt())
}
