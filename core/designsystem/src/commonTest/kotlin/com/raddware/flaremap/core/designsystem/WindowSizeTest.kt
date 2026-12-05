package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import kotlin.test.Test
import kotlin.test.assertEquals

/** A window of [widthDp] by 800dp, in pixels at the test's density. */
internal class FixedWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (HEIGHT_DP * density).toInt())

    private companion object {
        const val HEIGHT_DP = 800
    }
}

/** UI-09 and `DESIGN_SYSTEM.md` sections 6, 9.3 and 10. */
class WindowSizeTest {
    @Test
    fun eachWidthHasTheClassOfTheDesignSystem() {
        val classes = listOf(0, 599, 600, 839, 840, 1199, 1200, 1600).associateWith {
            appWindowSizeOf(WindowSizeClass(minWidthDp = it, minHeightDp = 0))
        }

        assertEquals(
            mapOf(
                0 to AppWindowSize.Compact,
                599 to AppWindowSize.Compact,
                600 to AppWindowSize.Medium,
                839 to AppWindowSize.Medium,
                840 to AppWindowSize.Expanded,
                1199 to AppWindowSize.Expanded,
                1200 to AppWindowSize.Large,
                1600 to AppWindowSize.Large,
            ),
            classes,
        )
    }

    @Test
    fun theReaderFollowsTheWindowWidth() {
        val read = listOf(400, 700, 1000, 1300).associateWith { width ->
            var size = AppWindowSize.Compact
            runComposeUiTest {
                setContent {
                    CompositionLocalProvider(LocalWindowInfo provides FixedWindow(width, density.density)) {
                        size = currentAppWindowSize()
                    }
                }
                waitForIdle()
            }
            size
        }

        assertEquals(
            mapOf(
                400 to AppWindowSize.Compact,
                700 to AppWindowSize.Medium,
                1000 to AppWindowSize.Expanded,
                1300 to AppWindowSize.Large,
            ),
            read,
        )
    }

    @Test
    fun marginsAndGapsFollowTheProvidedWindowSizeAndAreCompactWithoutOne() = runComposeUiTest {
        val seen = mutableMapOf<AppWindowSize?, Triple<AppWindowSize, Dp, Dp>>()
        setContent {
            AppTheme {
                seen[null] = Triple(AppTheme.windowSize, AppTheme.screenMargin, AppTheme.cardGap)
                for (size in AppWindowSize.entries) {
                    AppWindowSizeProvider(size) {
                        seen[size] = Triple(AppTheme.windowSize, AppTheme.screenMargin, AppTheme.cardGap)
                    }
                }
            }
        }
        waitForIdle()

        assertEquals(Triple(AppWindowSize.Compact, 16.dp, 8.dp), seen[null])
        assertEquals(Triple(AppWindowSize.Compact, 16.dp, 8.dp), seen[AppWindowSize.Compact])
        assertEquals(Triple(AppWindowSize.Medium, 24.dp, 12.dp), seen[AppWindowSize.Medium])
        assertEquals(Triple(AppWindowSize.Expanded, 32.dp, 16.dp), seen[AppWindowSize.Expanded])
        assertEquals(Triple(AppWindowSize.Large, 32.dp, 16.dp), seen[AppWindowSize.Large])
    }

    @Test
    fun atCompactDensityMarginsAndGapsAreSection61sForEachWindowSize() = runComposeUiTest {
        val seen = mutableMapOf<AppWindowSize, Pair<Dp, Dp>>()
        setContent {
            AppTheme(density = AppDensity.Compact) {
                for (size in AppWindowSize.entries) {
                    AppWindowSizeProvider(size) { seen[size] = AppTheme.screenMargin to AppTheme.cardGap }
                }
            }
        }
        waitForIdle()

        assertEquals(12.dp to 8.dp, seen[AppWindowSize.Compact])
        assertEquals(16.dp to 8.dp, seen[AppWindowSize.Medium])
        assertEquals(24.dp to 12.dp, seen[AppWindowSize.Expanded])
        assertEquals(24.dp to 12.dp, seen[AppWindowSize.Large])
    }
}
