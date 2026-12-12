package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val LOGO_TAG = "logo"

/** The mark's own grid (`docs/brand/svg/mark.svg`), and the share of the logo's width that one grid unit takes. */
private const val MARK_GRID = 96f
private const val CLEAR_SHARE = 0.25f
private const val LOGO_SHARE = 1f + 2 * CLEAR_SHARE

internal val LightStar = Color(0xFFCB683C)
internal val DarkStar = Color(0xFFEE9E63)

/** The brand usage rules of `docs/brand/README.md` as `AppLogo` keeps them. */
class AppLogoTest {
    @Test
    fun theThemeGivesTheLightOrTheDarkImagesWhateverTheSystemIs() {
        val (light, dark) = listOf(false, true).map { darkTheme ->
            lateinit var images: AppImages
            runComposeUiTest {
                setContent { AppTheme(darkTheme = darkTheme) { images = AppTheme.images } }
                waitForIdle()
            }
            images
        }

        assertSame(LightImages, light)
        assertSame(DarkImages, dark)
        assertNotSame(light.logoMark, dark.logoMark)
    }

    @Test
    fun theLightMarkPaintsTheTealLensAndTheOrangeStar() = runComposeUiTest {
        var lens = Color.Unspecified
        setContent {
            AppTheme(darkTheme = false) {
                lens = AppTheme.colors.primary
                AppLogo(Modifier.testTag(LOGO_TAG), size = 96.dp)
            }
        }

        val pixels = pixelsOf(LOGO_TAG)
        assertTrue(pixels.markAt(68f, 40f).isNear(lens, FILL_TOLERANCE), "the lens is not primary")
        assertTrue(pixels.markAt(74f, 74f).isNear(lens, FILL_TOLERANCE), "the handle is not primary")
        assertTrue(pixels.markAt(40f, 40f).isNear(LightStar, FILL_TOLERANCE), "the star is not #CB683C")
    }

    @Test
    fun theDarkMarkPaintsTheLightLensAndTheLightStarWhateverTheSystemIs() = runComposeUiTest {
        var lens = Color.Unspecified
        setContent {
            AppTheme(darkTheme = true) {
                lens = AppTheme.colors.primary
                AppLogo(Modifier.testTag(LOGO_TAG), size = 96.dp)
            }
        }

        val pixels = pixelsOf(LOGO_TAG)
        assertTrue(pixels.markAt(68f, 40f).isNear(lens, FILL_TOLERANCE), "the lens is not primary")
        assertTrue(pixels.markAt(74f, 74f).isNear(lens, FILL_TOLERANCE), "the handle is not primary")
        assertTrue(pixels.markAt(40f, 40f).isNear(DarkStar, FILL_TOLERANCE), "the star is not #EE9E63")
    }

    @Test
    fun theContentColourNeverTintsTheMark() = runComposeUiTest {
        var lens = Color.Unspecified
        setContent {
            AppTheme(darkTheme = false) {
                lens = AppTheme.colors.primary
                CompositionLocalProvider(LocalContentColor provides Color.Red) {
                    AppLogo(Modifier.testTag(LOGO_TAG), size = 96.dp)
                }
            }
        }

        val pixels = pixelsOf(LOGO_TAG)
        assertTrue(pixels.markAt(68f, 40f).isNear(lens, FILL_TOLERANCE), "the lens took the content colour")
        assertTrue(pixels.markAt(40f, 40f).isNear(LightStar, FILL_TOLERANCE), "the star took the content colour")
    }

    @Test
    fun theMarkIsNotMirroredRightToLeft() {
        val leftToRight = renderedPixels(AppLanguage.English)
        val rightToLeft = renderedPixels(AppLanguage.Arabic)

        assertContentEquals(leftToRight.buffer, rightToLeft.buffer, "the right-to-left mark differs from the other")
        // The handle is at the lower end side of the lens in the artwork; a mirrored mark would have it at the start.
        assertTrue(rightToLeft.markAt(74f, 74f).alpha >= 0.5f, "the handle is not at the end side")
        assertTrue(rightToLeft.markAt(22f, 74f).alpha <= 0.05f, "the handle is at the start side")
    }

    @Test
    fun theSpokenNameIsTheAppNameInBothLanguages() {
        for (language in AppLanguage.entries) {
            runComposeUiTest {
                setContent { Themed(language = language) { AppLogo() } }
                waitForIdle()

                onNodeWithContentDescription("Flaremap").assertExists()
                assertEquals("Flaremap", designSystemStrings(language).appLogo)
            }
        }
    }

    @Test
    fun theMarkIsNeverSmallerThanSixteenDp() = runComposeUiTest {
        setContent {
            Themed {
                AppLogo(size = 4.dp)
            }
        }

        val bounds = onNodeWithContentDescription("Flaremap").getBoundsInRoot()
        assertEquals(16.dp, bounds.width)
        assertEquals(16.dp, bounds.height)
    }

    @Test
    fun aLargerMarkKeepsItsSizeAndAQuarterOfItClearOnEverySide() = runComposeUiTest {
        setContent {
            Themed {
                Box { AppLogo(Modifier.testTag(LOGO_TAG), size = 40.dp) }
            }
        }

        val mark = onNodeWithContentDescription("Flaremap").getBoundsInRoot()
        val logo = onNodeWithTag(LOGO_TAG).getBoundsInRoot()
        assertEquals(40.dp, mark.width)
        assertEquals(40.dp, mark.height)
        assertEquals(10.dp, mark.left - logo.left)
        assertEquals(10.dp, mark.top - logo.top)
        assertEquals(10.dp, logo.right - mark.right)
        assertEquals(10.dp, logo.bottom - mark.bottom)
    }

    @Test
    fun aModifierThatAsksForLessCannotShrinkTheMark() = runComposeUiTest {
        setContent { Themed { Box(Modifier.size(200.dp)) { AppLogo(Modifier.size(8.dp), size = 8.dp) } } }

        val mark = onNodeWithContentDescription("Flaremap").getBoundsInRoot()
        assertEquals(16.dp, mark.width)
        assertEquals(16.dp, mark.height)
    }

    @Test
    fun theClearSpaceIsAQuarterOfTheSizeTheMarkIsDrawnAt() = runComposeUiTest {
        setContent { Themed { Box(Modifier.size(200.dp)) { AppLogo(Modifier.testTag(LOGO_TAG), size = 8.dp) } } }

        val mark = onNodeWithContentDescription("Flaremap").getBoundsInRoot()
        val logo = onNodeWithTag(LOGO_TAG).getBoundsInRoot()
        assertEquals(16.dp, mark.width)
        assertEquals(24.dp, logo.width)
        assertEquals(24.dp, logo.height)
        assertEquals(4.dp, mark.left - logo.left)
        assertEquals(4.dp, mark.top - logo.top)
        assertEquals(4.dp, logo.right - mark.right)
        assertEquals(4.dp, logo.bottom - mark.bottom)
    }

    @Test
    fun theDefaultSizeIsTheLargeIconSize() = runComposeUiTest {
        setContent { Themed { Box(Modifier.size(200.dp)) { AppLogo() } } }

        assertEquals(48.dp, onNodeWithContentDescription("Flaremap").getBoundsInRoot().width)
    }

    private fun renderedPixels(language: AppLanguage): PixelMap {
        lateinit var pixels: PixelMap
        runComposeUiTest {
            setContent { Themed(language = language) { AppLogo(Modifier.testTag(LOGO_TAG), size = 96.dp) } }
            pixels = pixelsOf(LOGO_TAG)
        }
        return pixels
    }

    private fun ComposeUiTest.pixelsOf(tag: String): PixelMap = onNodeWithTag(tag).captureToImage().toPixelMap()
}

/** The pixel at ([x], [y]) on the mark's 96 x 96 grid, inside the logo's clear space. */
private fun PixelMap.markAt(x: Float, y: Float): Color {
    val column = (CLEAR_SHARE + x / MARK_GRID) / LOGO_SHARE * width
    val row = (CLEAR_SHARE + y / MARK_GRID) / LOGO_SHARE * height
    return this[column.toInt(), row.toInt()]
}
