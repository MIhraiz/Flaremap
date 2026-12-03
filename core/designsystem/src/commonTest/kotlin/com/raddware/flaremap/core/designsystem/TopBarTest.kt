package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val BAR = "bar"
private const val BUTTON = "button"
private const val TITLE = "Sample items"
private const val BACK = "Back"
private const val ACTION = "More"
private val NarrowWidth = 200.dp

/** A11Y-01, A11Y-03, A11Y-05, UI-05 and UI-15 for the icon button and the top bar (proof slice design, c1 and c2). */
class TopBarTest {
    @Test
    fun theIconButtonIsOneNamedButtonOfTheTouchTargetThatClicks() = runComposeUiTest {
        var clicks = 0
        setContent {
            Themed {
                AppIconButton(AppIcons.Back, BACK, onClick = { clicks++ }, modifier = Modifier.testTag(BUTTON))
            }
        }

        val bounds = onNodeWithTag(BUTTON)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertContentDescriptionEquals(BACK)
            .getBoundsInRoot()
        assertEquals(48.dp, bounds.width)
        assertEquals(48.dp, bounds.height)
        onNodeWithContentDescription(BACK).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun aDisabledIconButtonIgnoresClicks() = runComposeUiTest {
        var clicks = 0
        setContent {
            Themed {
                AppIconButton(
                    AppIcons.Back,
                    BACK,
                    onClick = { clicks++ },
                    modifier = Modifier.testTag(BUTTON),
                    enabled = false,
                )
            }
        }

        onNodeWithTag(BUTTON).assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun theIconTakesTheContentColourOfItsSurface() = runComposeUiTest {
        var content = Color.Unspecified
        setContent {
            Themed {
                content = AppTheme.colors.onErrorContainer
                Box(Modifier.background(AppTheme.colors.errorContainer)) {
                    CompositionLocalProvider(LocalContentColor provides content) {
                        AppIconButton(AppIcons.Close, BACK, onClick = {}, modifier = Modifier.testTag(BUTTON))
                    }
                }
            }
        }
        val pixels = onNodeWithTag(BUTTON).captureToImage().toPixelMap()

        val inked = (0 until pixels.width).sumOf { x ->
            (0 until pixels.height).count { y -> pixels[x, y].isNear(content, EDGE_TOLERANCE) }
        }
        assertTrue(inked > 0, "the icon is drawn in the surface's content colour")
    }

    @Test
    fun aFocusedIconButtonHasTheRingAndAnUnfocusedOneHasNot() = runComposeUiTest {
        setContent {
            Themed {
                Box(Modifier.testTag(FRAME_TAG).background(AppTheme.colors.surface).padding(8.dp)) {
                    AppIconButton(AppIcons.Back, BACK, onClick = {}, modifier = Modifier.testTag(BUTTON))
                }
            }
        }

        assertFalse(ringIsDrawn(BUTTON), "no ring before focus")
        onNodeWithTag(BUTTON).requestFocus()
        waitForIdle()
        assertTrue(ringIsDrawn(BUTTON), "the focus ring after focus")
    }

    @Test
    fun aTitleOnlyBarIsAtLeast64dpWithAHeadingTitleAndNoBack() = runComposeUiTest {
        setContent { Themed { AppTopBar(title = TITLE, modifier = Modifier.testTag(BAR)) } }

        assertTrue(onNodeWithTag(BAR).getBoundsInRoot().height >= 64.dp, "at least 64dp high")
        onNodeWithText(TITLE).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithContentDescription(BACK).assertDoesNotExist()
    }

    @Test
    fun aBarWithBackHasANamedBackButtonThatClicks() = runComposeUiTest {
        var backs = 0
        setContent { Themed { AppTopBar(title = TITLE, back = AppTopBarBack(BACK, onClick = { backs++ })) } }

        onNodeWithContentDescription(BACK)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, backs)
    }

    @Test
    fun aBarWithBackAndNoTitleHasBackAndNoHeading() = runComposeUiTest {
        setContent { Themed { AppTopBar(title = null, back = AppTopBarBack(BACK, onClick = {})) } }

        onNodeWithContentDescription(BACK).assertExists()
        val headings = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).fetchSemanticsNodes()
        assertEquals(0, headings.size, "no heading without a title")
    }

    @Test
    fun theTitleStarts16dpFromTheStartInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    Themed(direction = direction) { AppTopBar(title = TITLE, modifier = Modifier.testTag(BAR)) }
                }
                val bar = onNodeWithTag(BAR).getBoundsInRoot()
                val title = onNodeWithText(TITLE).getBoundsInRoot()

                assertEquals(16.dp, fromStart(bar, title, direction), "$direction: the title's start")
            }
        }
    }

    @Test
    fun withBackTheButtonStarts12dpFromTheStartAndTheTitle8dpAfterItInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    Themed(direction = direction) {
                        AppTopBar(title = TITLE, modifier = Modifier.testTag(BAR), back = AppTopBarBack(BACK) {})
                    }
                }
                val bar = onNodeWithTag(BAR).getBoundsInRoot()
                val back = onNodeWithContentDescription(BACK).getBoundsInRoot()
                val title = onNodeWithText(TITLE).getBoundsInRoot()

                assertEquals(12.dp, fromStart(bar, back, direction), "$direction: Back's start")
                assertEquals(12.dp + 48.dp + 8.dp, fromStart(bar, title, direction), "$direction: the title's start")
            }
        }
    }

    @Test
    fun anActionSitsAfterTheTitleAt16dpFromTheEndInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    Themed(direction = direction) {
                        AppTopBar(title = TITLE, modifier = Modifier.testTag(BAR)) {
                            AppIconButton(AppIcons.More, ACTION, onClick = {})
                        }
                    }
                }
                val bar = onNodeWithTag(BAR).getBoundsInRoot()
                val title = onNodeWithText(TITLE).getBoundsInRoot()
                val action = onNodeWithContentDescription(ACTION).getBoundsInRoot()

                assertEquals(16.dp, fromEnd(bar, action, direction), "$direction: the action's end")
                assertTrue(fromStart(bar, action, direction) > fromStart(bar, title, direction), "after the title")
            }
        }
    }

    @Test
    fun theBarGrowsWithItsTitleAtTwiceTheFontSizeAndKeepsItInside() {
        fun boundsAt(fontScale: Float): Pair<DpRect, DpRect> {
            var bounds = DpRect(0.dp, 0.dp, 0.dp, 0.dp) to DpRect(0.dp, 0.dp, 0.dp, 0.dp)
            runComposeUiTest {
                setContent {
                    Themed(fontScale = fontScale) {
                        AppTopBar(title = LONG_LABEL, modifier = Modifier.testTag(BAR).width(NarrowWidth))
                    }
                }
                bounds = onNodeWithTag(BAR).getBoundsInRoot() to onNodeWithText(LONG_LABEL).getBoundsInRoot()
            }
            return bounds
        }

        val (normal, _) = boundsAt(1f)
        val (large, title) = boundsAt(2f)
        assertTrue(large.height > normal.height, "${large.height} at 200% is not taller than ${normal.height}")
        assertTrue(title.bottom <= large.bottom, "the wrapped title ends inside the bar")
    }
}
