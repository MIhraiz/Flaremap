package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** The desktop window opens at 1280 x 800dp, or smaller to fit the usable screen; its minimum fits the screen too. */
class AppWindowDefaultsTest {
    @Test
    fun theDocumentedSizesAreTheDefaults() {
        assertEquals(DpSize(1280.dp, 800.dp), AppWindowDefaults.InitialSize)
        assertEquals(DpSize(400.dp, 600.dp), AppWindowDefaults.MinimumSize)
    }

    @Test
    fun aLargeScreenKeepsTheInitialSizeAndTheMinimum() {
        assertEquals(AppWindowDefaults.InitialSize, AppWindowDefaults.initialSizeWithin(2560, 1400))
        assertEquals(IntSize(400, 600), AppWindowDefaults.minimumWithin(2560, 1400))
    }

    @Test
    fun aScreenExactlyTheInitialSizeKeepsIt() {
        assertEquals(AppWindowDefaults.InitialSize, AppWindowDefaults.initialSizeWithin(1280, 800))
    }

    @Test
    fun a1366By768ScreenShrinksTheHeightToTheUsableArea() {
        assertEquals(DpSize(1280.dp, 728.dp), AppWindowDefaults.initialSizeWithin(1366, 728))
    }

    @Test
    fun aSmallUsableAreaShrinksBothSides() {
        assertEquals(DpSize(1000.dp, 650.dp), AppWindowDefaults.initialSizeWithin(1000, 650))
    }

    @Test
    fun aUsableHeightUnderTheMinimumCapsTheMinimumAndTheInitialSize() {
        // 1366 x 768 at 125% scaling leaves about 580dp of height without the taskbar.
        assertEquals(IntSize(400, 580), AppWindowDefaults.minimumWithin(1093, 580))
        assertEquals(DpSize(1093.dp, 580.dp), AppWindowDefaults.initialSizeWithin(1093, 580))
    }

    @Test
    fun aScreenSmallerThanTheMinimumWinsOverTheMinimum() {
        assertEquals(IntSize(320, 480), AppWindowDefaults.minimumWithin(320, 480))
        assertEquals(DpSize(320.dp, 480.dp), AppWindowDefaults.initialSizeWithin(320, 480))
    }
}
