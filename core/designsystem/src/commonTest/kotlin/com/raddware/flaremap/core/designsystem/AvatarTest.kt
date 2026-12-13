package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val NAME = "Ada"
private const val PEOPLE = "People, Ada"
private const val FRAME = "frame"
private const val PLAIN = "plain"
private val Accent = LightAccents.violet
private val IsButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

/** A11Y-01, A11Y-03, A11Y-04 and UI-15 for the identity shapes and the avatar (`DESIGN_SYSTEM.md` 5.3 and 11). */
class AvatarTest {
    @Test
    fun theAvatarIsTheInitialInOnContainerOnTheAccentContainerAndIsNotRead() {
        for (shape in AppIdentityShape.entries) {
            runComposeUiTest {
                setContent { Themed { AppAvatar(AppIdentity(NAME, Accent, shape)) } }

                val pixels = onNodeWithTag(AVATAR_TAG).captureToImage().toPixelMap()
                val fill = pixels[pixels.width / 2, pixels.height * 17 / 20]
                assertTrue(fill.isNear(Accent.container, FILL_TOLERANCE), "$shape: the accent container")
                val ink = (0 until pixels.width).sumOf { x ->
                    (0 until pixels.height).count { y -> pixels[x, y].isNear(Accent.onContainer, FILL_TOLERANCE) }
                }
                assertTrue(ink >= 10, "$shape: the initial in onContainer, $ink pixels")
                onNodeWithText("A").assertDoesNotExist()
            }
        }
    }

    @Test
    fun theAvatarIsOutlinedInTheAccentColourAndTheListRowsLetterMarkIsNot() = runComposeUiTest {
        val colors = AccentColors(Color.Red, Color.Green, Color.Blue)
        setContent {
            Themed {
                Row(Modifier.background(Color.White)) {
                    AvatarMark(AppIdentity("", colors, AppIdentityShape.Square))
                    AvatarMark(AppIdentity("", colors, AppIdentityShape.Square), tag = PLAIN, outlined = false)
                }
            }
        }

        val outlined = onNodeWithTag(AVATAR_TAG).captureToImage().toPixelMap().count(Color.Red)
        val plain = onNodeWithTag(PLAIN).captureToImage().toPixelMap().count(Color.Red)
        assertTrue(outlined >= 100, "A 1.5dp outline in the accent colour round the edge: $outlined pixels")
        assertEquals(0, plain, "No outline on the letter mark")
    }

    @Test
    fun theSquareIsARoundedSquareNotACircle() = runComposeUiTest {
        val pixels = drawn(AppIdentityShape.Square)

        assertTrue(widthAt(pixels, 0.1f) > 0.8f, "Wide near the top")
        assertTrue(widthAt(pixels, 0.9f) > 0.6f, "Wide near the base")
        assertTrue(widthAt(pixels, 0.01f) < widthAt(pixels, 0.5f), "Rounded corners")
    }

    @Test
    fun theArchHasARoundTopAndAFlatBase() = runComposeUiTest {
        val pixels = drawn(AppIdentityShape.Arch)

        val top = widthAt(pixels, 0.1f)
        assertTrue(top < 0.75f, "Narrower near the top than the square (0.85): $top")
        assertTrue(widthAt(pixels, 0.9f) > 0.85f, "Wide near the base: ${widthAt(pixels, 0.9f)}")
    }

    @Test
    fun thePillStandsUprightAndIsRoundAtBothEnds() = runComposeUiTest {
        val pixels = drawn(AppIdentityShape.Pill)

        val middle = widthAt(pixels, 0.5f)
        assertTrue(middle in 0.5f..0.7f, "As wide as 0.6 of its height: $middle")
        assertTrue(widthAt(pixels, 0.25f) == middle && widthAt(pixels, 0.75f) == middle, "Straight sides")
        assertTrue(widthAt(pixels, 0.05f) < middle && widthAt(pixels, 0.95f) < middle, "Round ends")
        val left = (0 until pixels.width).first { x -> pixels[x, pixels.height / 2].isInk() }
        val right = pixels.width - 1 - (0 until pixels.width).last { x -> pixels[x, pixels.height / 2].isInk() }
        assertTrue(abs(left - right) <= 1, "Centred: $left and $right")
    }

    @Test
    fun theDiamondIsASquareOnItsCornerWithSoftTipsFillingTheBox() = runComposeUiTest {
        val pixels = drawn(AppIdentityShape.Diamond)

        val middle = widthAt(pixels, 0.5f)
        assertTrue(middle > 0.9f, "Reaches the sides in the middle: $middle")
        assertTrue(widthAt(pixels, 0.25f) in 0.4f..0.6f, "Half as wide a quarter in: ${widthAt(pixels, 0.25f)}")
        assertTrue(widthAt(pixels, 0.75f) in 0.4f..0.6f, "Half as wide three quarters in: ${widthAt(pixels, 0.75f)}")
        assertTrue(widthAt(pixels, 0.05f) < 0.3f && widthAt(pixels, 0.95f) < 0.3f, "Narrow tips")
        assertTrue(
            abs(heightAt(pixels, 0.25f) - heightAt(pixels, 0.75f)) <= 0.1f,
            "Symmetric left to right: ${heightAt(pixels, 0.25f)} and ${heightAt(pixels, 0.75f)}",
        )
    }

    @Test
    fun theAvatarIs40AndAtCompact28AndKeepsItsSizeAt200Percent() = runComposeUiTest {
        var profile by mutableStateOf(AppDensity.Default)
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale, appDensity = profile) {
                AppAvatar(AppIdentity(NAME, Accent, AppIdentityShape.Square))
            }
        }

        assertEquals(40.dp, widthOf(AVATAR_TAG))
        scale = 2f
        waitForIdle()
        assertEquals(40.dp, widthOf(AVATAR_TAG), "at 200%")
        profile = AppDensity.Compact
        waitForIdle()
        assertEquals(28.dp, widthOf(AVATAR_TAG), "at Compact")
    }

    @Test
    fun theAvatarButtonIsOneButtonNamedByTheCallerIn48dpOrInA36dpButtonIn40AtCompact() = runComposeUiTest {
        var profile by mutableStateOf(AppDensity.Default)
        var clicks = 0
        setContent {
            Themed(appDensity = profile) {
                Box(Modifier.testTag(FRAME)) {
                    AppAvatarButton(AppIdentity(NAME, Accent, AppIdentityShape.Arch), PEOPLE, onClick = { clicks++ })
                }
            }
        }

        onNode(IsButton and hasContentDescription(PEOPLE)).performClick()
        assertEquals(1, clicks)
        assertEquals(48.dp, widthOf(FRAME), "Default target")
        assertEquals(40.dp, widthOf(AVATAR_TAG, unmerged = true), "Default avatar")

        profile = AppDensity.Compact
        waitForIdle()
        assertEquals(40.dp, widthOf(FRAME), "Compact target")
        val button = onNode(IsButton and hasContentDescription(PEOPLE)).getUnclippedBoundsInRoot()
        assertEquals(36.dp, button.width(), "Compact button")
        assertEquals(28.dp, widthOf(AVATAR_TAG, unmerged = true), "Compact avatar")
    }

    private fun PixelMap.count(colour: Color): Int =
        (0 until width).sumOf { x -> (0 until height).count { y -> this[x, y].isNear(colour, FILL_TOLERANCE) } }

    /** [shape] in black on white, 40dp, with no initial. */
    private fun ComposeUiTest.drawn(shape: AppIdentityShape): PixelMap {
        setContent {
            Themed {
                Box(Modifier.background(Color.White)) {
                    val black = AccentColors(Color.Black, Color.Black, Color.Black)
                    AvatarMark(AppIdentity("", black, shape), outlined = false)
                }
            }
        }
        return onNodeWithTag(AVATAR_TAG).captureToImage().toPixelMap()
    }

    /** The share of the width that is filled on the line at [fraction] of the height. */
    private fun widthAt(pixels: PixelMap, fraction: Float): Float {
        val y = (pixels.height * fraction).toInt().coerceIn(0, pixels.height - 1)
        return (0 until pixels.width).count { x -> pixels[x, y].isInk() }.toFloat() / pixels.width
    }

    /** The share of the height that is filled on the line at [fraction] of the width. */
    private fun heightAt(pixels: PixelMap, fraction: Float): Float {
        val x = (pixels.width * fraction).toInt().coerceIn(0, pixels.width - 1)
        return (0 until pixels.height).count { y -> pixels[x, y].isInk() }.toFloat() / pixels.height
    }

    private fun ComposeUiTest.widthOf(tag: String, unmerged: Boolean = false): Dp =
        onNodeWithTag(tag, useUnmergedTree = unmerged).getUnclippedBoundsInRoot().width()
}

private fun androidx.compose.ui.unit.DpRect.width(): Dp = right - left

/** Black ink on the white frame. */
private fun Color.isInk(): Boolean = red < 0.5f

private fun abs(value: Int): Int = if (value < 0) -value else value

private fun abs(value: Float): Float = if (value < 0f) -value else value
