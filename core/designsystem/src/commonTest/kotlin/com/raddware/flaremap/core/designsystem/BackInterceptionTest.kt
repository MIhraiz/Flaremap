package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A back belongs to one entry (ADR 0004, amendment of 2026-12-14; MVI-11, UI-11). A form whose [AppBackInterceptor] is
 * enabled is asked by every back, the system's, Escape, a tap on the scrim and dragging the sheet down, in the sheet,
 * the dialog and the pane, and stays; any other form is popped, once. A screen under the form is never asked for the
 * form's back, an interceptor that left or is off takes no back, and a dismissal that arrives after its form was
 * popped pops nothing.
 */
@OptIn(ExperimentalTestApi::class)
class BackInterceptionTest {
    private val fixture = BackInterceptionFixture()

    @Test
    fun theSystemBackAsksTheFormInTheSheet() = runComposeUiTest { systemBackAsks(BACK_COMPACT_DP) }

    @Test
    fun theSystemBackAsksTheFormInTheDialog() = runComposeUiTest { systemBackAsks(BACK_MEDIUM_DP) }

    @Test
    fun theSystemBackAsksTheFormInThePane() = runComposeUiTest { systemBackAsks(BACK_EXPANDED_DP) }

    @Test
    fun escapeAsksTheFormInTheSheet() = runComposeUiTest { escapeAsks(BACK_COMPACT_DP) }

    @Test
    fun escapeAsksTheFormInTheDialog() = runComposeUiTest { escapeAsks(BACK_MEDIUM_DP) }

    @Test
    fun escapeAsksTheFormInThePane() = runComposeUiTest { escapeAsks(BACK_EXPANDED_DP) }

    @Test
    fun withNoInterceptorBackPopsTheSheet() = runComposeUiTest { popsWithNoInterceptor(BACK_COMPACT_DP) }

    @Test
    fun withNoInterceptorBackPopsTheDialog() = runComposeUiTest { popsWithNoInterceptor(BACK_MEDIUM_DP) }

    @Test
    fun withNoInterceptorBackPopsThePane() = runComposeUiTest { popsWithNoInterceptor(BACK_EXPANDED_DP) }

    private fun ComposeUiTest.systemBackAsks(width: Int) {
        fixture.show(this, width)

        fixture.back.backCompleted()
        waitForIdle()

        assertEquals(1, fixture.formAsked, "asked once")
        assertEquals(listOf(BACK_SCREEN, BACK_FORM), fixture.stack.toList(), "the form stays")
    }

    private fun ComposeUiTest.escapeAsks(width: Int) {
        fixture.show(this, width)

        onNodeWithTag(BACK_FOOTER).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(1, fixture.formAsked, "asked once")
        assertEquals(listOf(BACK_SCREEN, BACK_FORM), fixture.stack.toList(), "the form stays")
    }

    private fun ComposeUiTest.popsWithNoInterceptor(width: Int) {
        fixture.formRegisters = false
        fixture.show(this, width)

        fixture.back.backCompleted()
        waitForIdle()

        assertEquals(0, fixture.formAsked, "nobody to ask")
        assertEquals(listOf(BACK_SCREEN), fixture.stack.toList(), "popped")
        assertEquals(1, fixture.pops)
    }

    @Test
    fun aTapOnTheSheetsScrimAsksTheFormAndTheSheetStays() = runComposeUiTest {
        fixture.show(this, BACK_COMPACT_DP)
        val top = onNodeWithTag(BACK_FORM).getUnclippedBoundsInRoot().top

        onNode(isDialog()).performTouchInput { click(Offset(8f, 8f)) }
        waitForIdle()

        assertEquals(top, onNodeWithTag(BACK_FORM).getUnclippedBoundsInRoot().top, "the sheet did not move")
        assertEquals(1, fixture.formAsked)
        assertEquals(listOf(BACK_SCREEN, BACK_FORM), fixture.stack.toList())
        onNodeWithTag(BACK_FOOTER).assertExists()
    }

    @Test
    fun draggingTheSheetDownAsksTheFormAndTheSheetStays() = runComposeUiTest {
        fixture.show(this, BACK_COMPACT_DP)
        val top = onNodeWithTag(BACK_FORM).getUnclippedBoundsInRoot().top

        onNodeWithTag(BACK_FORM).performTouchInput { swipeDown() }
        waitForIdle()

        assertEquals(top, onNodeWithTag(BACK_FORM).getUnclippedBoundsInRoot().top, "the sheet did not move")
        // A drag settles more than once, so the form may be asked more than once; its answer is the same.
        assertTrue(fixture.formAsked >= 1, "asked")
        assertEquals(listOf(BACK_SCREEN, BACK_FORM), fixture.stack.toList())
        assertEquals(0, fixture.pops)
        onNodeWithTag(BACK_FOOTER).assertExists()
    }

    /** A clean form, its interceptor registered but off, is dismissed by the sheet as any sheet is, and popped once. */
    @Test
    fun draggingACleanFormAsksNobodyAndPopsItOnce() = runComposeUiTest {
        fixture.formEnabled = false
        fixture.show(this, BACK_COMPACT_DP)

        onNodeWithTag(BACK_FORM).performTouchInput { swipeDown() }
        waitForIdle()

        assertEquals(0, fixture.formAsked)
        assertEquals(1, fixture.pops)
        assertEquals(listOf(BACK_SCREEN), fixture.stack.toList())
    }

    @Test
    fun aTapOutsideTheDialogAsksTheForm() = runComposeUiTest {
        fixture.show(this, BACK_MEDIUM_DP)

        onNode(isDialog()).performTouchInput { click(Offset(4f, 4f)) }
        waitForIdle()

        assertEquals(1, fixture.formAsked)
        assertEquals(listOf(BACK_SCREEN, BACK_FORM), fixture.stack.toList())
    }

    @Test
    fun theFormLeavingTheStackItsOwnWayStillSlidesTheSheetAway() = runComposeUiTest {
        fixture.show(this, BACK_COMPACT_DP)

        fixture.stack.removeAt(fixture.stack.lastIndex)
        waitForIdle()

        onNodeWithTag(BACK_FOOTER).assertDoesNotExist()
        assertEquals(0, fixture.formAsked)
    }

    /** An interceptor that left the composition while its entry stays takes no back: the form is popped. */
    @Test
    fun aDisposedInterceptorStopsTakingBacks() = runComposeUiTest {
        fixture.show(this, BACK_EXPANDED_DP)

        fixture.formRegisters = false
        waitForIdle()
        fixture.back.backCompleted()
        waitForIdle()

        assertEquals(0, fixture.formAsked)
        assertEquals(listOf(BACK_SCREEN), fixture.stack.toList())
    }

    @Test
    fun aDisabledInterceptorTakesNoBack() = runComposeUiTest {
        fixture.show(this, BACK_EXPANDED_DP)

        fixture.formEnabled = false
        waitForIdle()
        fixture.back.backCompleted()
        waitForIdle()

        assertEquals(0, fixture.formAsked)
        assertEquals(listOf(BACK_SCREEN), fixture.stack.toList())
    }

    /** A form popped and still composing in its exit is not asked for the next back: the entry now on top is popped. */
    @Test
    fun aFormStillLeavingIsNotAskedForTheNextBack() = runComposeUiTest {
        fixture.show(this, BACK_EXPANDED_DP, listOf(BACK_ROOT, BACK_SCREEN, BACK_FORM))
        mainClock.autoAdvance = false

        fixture.stack.removeAt(fixture.stack.lastIndex)
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        onNodeWithTag(BACK_FORM).assertExists()
        fixture.back.backCompleted()
        mainClock.advanceTimeByFrame()

        assertEquals(0, fixture.formAsked)
        assertEquals(listOf(BACK_ROOT), fixture.stack.toList())
    }

    /** Two dismissals of one sheet, the second after the form was popped, pop once. */
    @Test
    fun aSheetDismissalAfterItsFormWasPoppedPopsNothing() = runComposeUiTest {
        fixture.formRegisters = false
        fixture.show(this, BACK_COMPACT_DP)

        onNode(isDialog()).performTouchInput {
            click(Offset(8f, 8f))
            click(Offset(8f, 8f))
        }
        waitForIdle()

        assertEquals(listOf(BACK_SCREEN), fixture.stack.toList())
        assertEquals(1, fixture.pops)
    }

    /** Two taps outside one dialog, the second after the form was popped, pop once. */
    @Test
    fun aDialogDismissalAfterItsFormWasPoppedPopsNothing() = runComposeUiTest {
        fixture.formRegisters = false
        fixture.show(this, BACK_MEDIUM_DP)

        onNode(isDialog()).performTouchInput {
            click(Offset(4f, 4f))
            click(Offset(4f, 4f))
        }
        waitForIdle()

        assertEquals(listOf(BACK_SCREEN), fixture.stack.toList())
        assertEquals(1, fixture.pops)
    }

    @Test
    fun aScreenUnderTheSheetNeverTakesTheFormsBack() = runComposeUiTest { screenUnderFormIsNotAsked(BACK_COMPACT_DP) }

    @Test
    fun aScreenUnderTheDialogNeverTakesTheFormsBack() = runComposeUiTest { screenUnderFormIsNotAsked(BACK_MEDIUM_DP) }

    @Test
    fun aScreenBesideThePaneNeverTakesTheFormsBack() = runComposeUiTest { screenUnderFormIsNotAsked(BACK_EXPANDED_DP) }

    /** The screen's interceptor registers after the form's; every back of the form still goes to the form. */
    private fun ComposeUiTest.screenUnderFormIsNotAsked(width: Int) {
        fixture.show(this, width)
        fixture.screenRegisters = true
        waitForIdle()

        fixture.back.backCompleted()
        waitForIdle()
        onNodeWithTag(BACK_FOOTER).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        var asks = 2
        if (width != BACK_EXPANDED_DP) {
            onNode(isDialog()).performTouchInput { click(Offset(4f, 4f)) }
            waitForIdle()
            asks++
        }
        if (width == BACK_COMPACT_DP) {
            onNodeWithTag(BACK_FORM).performTouchInput { swipeDown() }
            waitForIdle()
        }

        assertTrue(fixture.formAsked >= asks, "the form was asked by each back")
        assertEquals(0, fixture.screenAsked, "the screen under it was never asked")
        assertEquals(listOf(BACK_SCREEN, BACK_FORM), fixture.stack.toList())

        // A form with no interceptor is popped, and the screen is still not asked.
        fixture.formRegisters = false
        waitForIdle()
        fixture.back.backCompleted()
        waitForIdle()
        assertEquals(listOf(BACK_SCREEN), fixture.stack.toList())
        assertEquals(0, fixture.screenAsked)

        // With the form gone, the screen's own back asks it.
        fixture.back.backCompleted()
        waitForIdle()
        assertEquals(1, fixture.screenAsked)
        assertEquals(listOf(BACK_SCREEN), fixture.stack.toList())
    }

    @Test
    fun aDragOfTheSheetNeverAsksTheScreenUnderIt() = runComposeUiTest {
        fixture.formEnabled = false
        fixture.show(this, BACK_COMPACT_DP)
        fixture.screenRegisters = true
        waitForIdle()

        onNodeWithTag(BACK_FORM).performTouchInput { swipeDown() }
        waitForIdle()

        assertEquals(0, fixture.screenAsked)
        assertEquals(1, fixture.pops)
        assertEquals(listOf(BACK_SCREEN), fixture.stack.toList())
    }
}
