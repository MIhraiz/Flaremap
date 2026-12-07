package com.raddware.flaremap

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.testing.RecordingLogger
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.crash_banner_details
import flaremap.composeapp.generated.resources.crash_banner_title
import flaremap.composeapp.generated.resources.crash_record_close
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

private const val ELSEWHERE = "elsewhere"

/** A window wide enough for the record's dialog. */
private val WIDE = AppWindowSize.Expanded

/**
 * The Escape order around the debug crash overlay (L6; plan step 34): the open record first, then the banner when it
 * has focus; an Escape elsewhere is not the banner's. The record closes on Back, which on desktop is an Escape nothing
 * used, sent through the window's back input (ADR 0004); these tests send that back directly, as `DialogTest` does.
 * Closing the record gives focus back to "Details" (main session, 2026-12-05). The state follows the banner's own
 * Reducer, as the Store would.
 */
@OptIn(ExperimentalTestApi::class) // performKeyInput
class CrashOverlayEscapeTest {
    private val intents = mutableListOf<CrashBannerIntent>()
    private var state by mutableStateOf(CrashBannerState())
    private val back = DirectNavigationEventInput()
    private val reachedOutside = mutableListOf<KeyEvent>()

    @Test
    fun escapeOnTheFocusedBannerDismissesIt() = runComposeUiTest {
        show(CrashBannerState(records = listOf(sampleRecord()), isShown = true))

        onNodeWithText(getString(Res.string.crash_banner_details)).requestFocus()
            .performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf<CrashBannerIntent>(CrashBannerIntent.Dismiss), intents)
        onNodeWithText(getString(Res.string.crash_banner_title), substring = true).assertDoesNotExist()
        assertEquals(emptyList(), reachedOutside.filter(::isEscapeDown), "The used Escape reached the outside")
    }

    @Test
    fun escapeElsewhereLeavesTheBanner() = runComposeUiTest {
        show(CrashBannerState(records = listOf(sampleRecord()), isShown = true))

        onNodeWithTag(ELSEWHERE).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(emptyList(), intents)
        onNodeWithText(getString(Res.string.crash_banner_title), substring = true).assertExists()
        assertEquals(1, reachedOutside.count(::isEscapeDown), "The unused Escape is passed on, once")
    }

    @Test
    fun backClosesTheOpenDialogBeforeTheBanner() = runComposeUiTest {
        show(CrashBannerState(records = listOf(sampleRecord()), isShown = true, isRecordOpen = true), WIDE)

        runOnIdle { back.backCompleted() }
        waitForIdle()

        assertEquals(listOf<CrashBannerIntent>(CrashBannerIntent.CloseRecord), intents)
        onNodeWithText(getString(Res.string.crash_banner_title), substring = true).assertExists()
    }

    @Test
    fun backClosesTheOpenSheetBeforeTheBanner() = runComposeUiTest {
        show(CrashBannerState(records = listOf(sampleRecord()), isShown = true, isRecordOpen = true))

        runOnIdle { back.backCompleted() }
        waitForIdle()

        assertEquals(listOf<CrashBannerIntent>(CrashBannerIntent.CloseRecord), intents)
        onNodeWithText(getString(Res.string.crash_banner_title), substring = true).assertExists()
    }

    /** The whole order: Back closes the record, focus is back on "Details", and the next Escape dismisses. */
    @Test
    fun closingTheRecordGivesFocusBackToDetailsForTheNextEscape() = runComposeUiTest {
        show(CrashBannerState(records = listOf(sampleRecord()), isShown = true, isRecordOpen = true), WIDE)

        runOnIdle { back.backCompleted() }
        waitForIdle()
        val details = onNodeWithText(getString(Res.string.crash_banner_details)).assertIsFocused()
        details.performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf(CrashBannerIntent.CloseRecord, CrashBannerIntent.Dismiss), intents)
    }

    @Test
    fun closingTheSheetGivesFocusBackToDetails() = runComposeUiTest {
        show(CrashBannerState(records = listOf(sampleRecord()), isShown = true, isRecordOpen = true))

        onNodeWithContentDescription(getString(Res.string.crash_record_close)).performClick()
        waitForIdle()

        onNodeWithText(getString(Res.string.crash_banner_details)).assertIsFocused()
    }

    @Test
    fun aBannerThatNeverOpenedItsRecordTakesNoFocus() = runComposeUiTest {
        show(CrashBannerState(records = listOf(sampleRecord()), isShown = true))
        waitForIdle()

        onNodeWithText(getString(Res.string.crash_banner_details)).assertIsNotFocused()
    }

    @Test
    fun closingTheRecordOfADismissedBannerMovesNoFocus() = runComposeUiTest {
        show(CrashBannerState(records = listOf(sampleRecord()), isRecordOpen = true), AppWindowSize.Expanded)

        onNodeWithContentDescription(getString(Res.string.crash_record_close)).performClick()
        waitForIdle()

        assertEquals(listOf<CrashBannerIntent>(CrashBannerIntent.CloseRecord), intents)
        onNodeWithText(getString(Res.string.crash_banner_details)).assertDoesNotExist()
        onAllNodes(isFocused()).assertCountEquals(0)
    }

    /** Shows the overlay over a focusable stand-in for the screen, and applies each intent as the Store would. */
    private fun ComposeUiTest.show(initial: CrashBannerState, size: AppWindowSize = AppWindowSize.Compact) {
        state = initial
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            AppTheme(darkTheme = false) {
                AppWindowSizeProvider(size) {
                    Column(Modifier.onKeyEvent { event -> false.also { reachedOutside += event } }) {
                        CrashOverlayContent(
                            state,
                            onIntent = ::apply,
                            logger = RecordingLogger(),
                            timeZone = TimeZone.UTC,
                        )
                        Box(Modifier.testTag(ELSEWHERE).focusable())
                    }
                }
            }
        }
    }

    private fun isEscapeDown(event: KeyEvent) = event.type == KeyEventType.KeyDown && event.key == Key.Escape

    private fun apply(intent: CrashBannerIntent) {
        intents += intent
        val partial = when (intent) {
            CrashBannerIntent.ObserveRecords -> null
            CrashBannerIntent.Dismiss -> CrashBannerPartial.Dismissed
            CrashBannerIntent.OpenRecord -> CrashBannerPartial.RecordOpened
            CrashBannerIntent.CloseRecord -> CrashBannerPartial.RecordClosed
        }
        if (partial != null) state = CrashBannerReducer.reduce(state, partial)
    }
}
