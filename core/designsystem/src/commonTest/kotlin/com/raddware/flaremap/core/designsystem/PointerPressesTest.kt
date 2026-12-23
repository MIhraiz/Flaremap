package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

private const val INSIDE = "inside"

/** The window's presses (S1180, S1182): seen anywhere under the root, and in a sheet or a dialog by their own. */
class PointerPressesTest {
    @Test
    fun aPressAnywhereUnderTheRootIsHeldUntilItsRelease() = runComposeUiTest {
        var presses: AppPointerPresses? = null
        setContent {
            AppPointerPressRoot {
                presses = LocalAppPointerPresses.current
                Box(Modifier.size(48.dp).testTag(INSIDE))
            }
        }
        val watched = assertNotNull(runOnIdle { presses })
        assertFalse(watched.held)

        onNodeWithTag(INSIDE).performMouseInput {
            moveTo(center)
            press()
        }
        waitForIdle()
        assertTrue(watched.held)
        onNodeWithTag(INSIDE).performMouseInput { release() }
        waitForIdle()

        assertFalse(watched.held)
    }

    /**
     * A watch that leaves while a press is held counts it as released. A touch cancel can't be sent here (the desktop
     * test input sends none): Compose delivers one as a release, which the first test covers.
     */
    @Test
    fun aWatchThatLeavesWhileAPressIsHeldCountsItAsReleased() = runComposeUiTest {
        val presses = AppPointerPresses()
        var watching by mutableStateOf(true)
        setContent {
            val watch = if (watching) Modifier.appPointerPresses(presses) else Modifier
            Box(Modifier.size(48.dp).testTag(INSIDE).then(watch))
        }

        onNodeWithTag(INSIDE).performMouseInput {
            moveTo(center)
            press()
        }
        waitForIdle()
        assertTrue(presses.held)
        runOnIdle { watching = false }
        waitForIdle()

        assertFalse(presses.held)
        onNodeWithTag(INSIDE).performMouseInput { release() }
    }

    /** The dialog is a window of its own, which the root does not see: it watches its own presses. */
    @Test
    fun aDialogWatchesItsOwnPresses() = runComposeUiTest {
        var root: AppPointerPresses? = null
        var inDialog: AppPointerPresses? = null
        setContent {
            Themed {
                AppPointerPressRoot {
                    root = LocalAppPointerPresses.current
                    ModalDialogContainer(onDismissRequest = {}) {
                        inDialog = LocalAppPointerPresses.current
                        Box(Modifier.size(48.dp).testTag(INSIDE))
                    }
                }
            }
        }
        val dialog = assertNotNull(runOnIdle { inDialog })
        assertNotSame(runOnIdle { root }, dialog)

        onNodeWithTag(INSIDE).performMouseInput {
            moveTo(center)
            press()
        }
        waitForIdle()

        assertTrue(dialog.held)
        onNodeWithTag(INSIDE).performMouseInput { release() }
    }

    /** The sheet is a window of its own on some platforms: it watches its own presses, on content and handle. */
    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun aSheetWatchesItsOwnPresses() = runComposeUiTest {
        var root: AppPointerPresses? = null
        var inSheet: AppPointerPresses? = null
        var handle = ""
        setContent {
            Themed {
                handle = currentDesignSystemStrings().dragHandle
                AppPointerPressRoot {
                    root = LocalAppPointerPresses.current
                    ModalSheetContainer(onDismissRequest = {}, sheetState = rememberModalSheetState()) {
                        inSheet = LocalAppPointerPresses.current
                        Box(Modifier.size(48.dp).testTag(INSIDE))
                    }
                }
            }
        }
        val sheet = assertNotNull(runOnIdle { inSheet })
        assertNotSame(runOnIdle { root }, sheet)

        onNodeWithTag(INSIDE).performMouseInput {
            moveTo(center)
            press()
        }
        waitForIdle()
        assertTrue(sheet.held)
        onNodeWithTag(INSIDE).performMouseInput { release() }
        waitForIdle()
        assertFalse(sheet.held)

        val onHandle = onNodeWithContentDescription(runOnIdle { handle })
        onHandle.performMouseInput {
            moveTo(center)
            press()
        }
        waitForIdle()
        assertTrue(sheet.held, "A press on the handle")
        onHandle.performMouseInput { release() }
        waitForIdle()
        assertFalse(sheet.held)
    }
}
