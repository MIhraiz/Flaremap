package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the shell hands the screens so their content scrolls under the floating pill (`DESIGN_SYSTEM.md` 9.1). */
class ShellInsetTest {
    @Test
    fun withoutAShellThereIsNoInset() = runComposeUiTest {
        var inset: Dp? = null
        setContent { Themed { inset = AppTheme.shellBottomInset } }
        waitForIdle()

        assertEquals(0.dp, inset)
    }

    @Test
    fun theProvidedInsetIsWhatScreensRead() = runComposeUiTest {
        var inset: Dp? = null
        setContent { Themed { AppShellInsetProvider(bottom = 76.dp) { inset = AppTheme.shellBottomInset } } }
        waitForIdle()

        assertEquals(76.dp, inset)
    }

    /** The pill is 64 high and sits 12 above the navigation inset, at both densities (DS 9.1). */
    @Test
    fun theClearanceIsThePillAndItsOffsetAtBothDensities() {
        val clearance = AppDensity.entries.associateWith { density ->
            var read: Dp? = null
            runComposeUiTest {
                setContent { Themed(appDensity = density) { read = AppNavigationPillDefaults.Clearance } }
                waitForIdle()
            }
            read
        }

        assertEquals(AppDensity.entries.associateWith<AppDensity, Dp?> { 76.dp }, clearance)
    }
}
