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

    @Test
    fun theProvidedStartInsetIsWhatScreensRead() = runComposeUiTest {
        var inset: Dp? = null
        setContent {
            Themed { AppShellInsetProvider(bottom = 0.dp, start = 112.dp) { inset = AppTheme.shellStartInset } }
        }
        waitForIdle()

        assertEquals(112.dp, inset)
    }

    @Test
    fun withoutAShellThereIsNoStartInset() = runComposeUiTest {
        var inset: Dp? = null
        setContent { Themed { inset = AppTheme.shellStartInset } }
        waitForIdle()

        assertEquals(0.dp, inset)
    }

    /** Content starts 16dp past the floating rail's trailing edge, and at the docked rail's (S120). */
    @Test
    fun theRailsTakeTheirWidthAtBothDensities() {
        val insets = AppDensity.entries.associateWith { density ->
            var read: Pair<Dp, Dp>? = null
            runComposeUiTest {
                setContent {
                    Themed(appDensity = density) {
                        val floating = AppNavigationRailDefaults.FloatingStartInset
                        read = floating to AppNavigationRailDefaults.DockedStartInset
                    }
                }
                waitForIdle()
            }
            read
        }

        assertEquals(
            mapOf(AppDensity.Default to (112.dp to 220.dp), AppDensity.Compact to (104.dp to 200.dp)),
            insets,
        )
    }
}
