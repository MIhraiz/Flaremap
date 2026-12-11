package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val BANNER = "banner"
private const val ACTION = "action"
private const val TITLE = "Something crashed"
private const val LINE = "IllegalStateException: sample failure"
private const val DISMISS = "Dismiss"

/** Text in the layout's direction, to compare with the line. */
private const val ARABIC = "نص"

/** A line whose first strong character is Arabic, as a masked message could be. */
private const val MIXED_LINE = "نص IllegalStateException"

/** The phone frame's banner width: a 360dp window less the 16dp margin on each side. */
private val PhoneBannerWidth = 328.dp
private val WideBannerWidth = 560.dp

/**
 * The banner (proof slice design c8, `HANDOFF.md` section 2.4; values from the frames are the main session's calls of
 * 2026-12-04, `REVIEW.md` d14 to d20): A11Y-01, A11Y-03, A11Y-05, UI-05 and UI-15.
 */
class BannerTest {
    @Test
    fun theHostsMaximumWidthIs560() = assertEquals(560.dp, AppBannerDefaults.MaxWidth)

    @Test
    fun itIsAPoliteLiveRegionThatTakesNoFocusAndHasANamedDismiss() = runComposeUiTest {
        var dismissed = 0
        setContent { Themed { Banner(onDismiss = { dismissed++ }) } }

        val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        onNodeWithTag(BANNER).assert(polite)
            // Material's surface marks it a container; with its merged text, desktop still reads it as a label.
            .assert(SemanticsMatcher("is a container") { node -> node.config.any { it.key.name == "IsContainer" } })
        assertTrue(onAllNodes(isFocused()).fetchSemanticsNodes().isEmpty(), "Nothing takes focus when it appears")
        onNodeWithContentDescription(DISMISS)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, dismissed)
        onNodeWithText(TITLE).assertExists()
        onNodeWithText(LINE).assertExists()
        onNodeWithTag(ACTION).assertExists()
    }

    @Test
    fun itAnnouncesItsTextAsOneAndKeepsDismissAndTheActionSeparate() = runComposeUiTest {
        setContent { Themed { Banner() } }

        val text = onNodeWithTag(BANNER).fetchSemanticsNode().config.getOrElse(SemanticsProperties.Text) { emptyList() }
        assertEquals(listOf(TITLE, LINE), text.map { it.text }, "The live region carries the title and the line")
        for (part in listOf(onNodeWithContentDescription(DISMISS), onNodeWithTag(ACTION))) {
            part.requestFocus().assertIsFocused()
            onNodeWithTag(BANNER).assert(isFocused().not())
        }
        onNodeWithContentDescription(DISMISS).assertIsNotFocused()
    }

    @Test
    fun onACompactWindowTheActionSitsOnASecondRow() = runComposeUiTest {
        setContent { Themed { Banner(Modifier.width(PhoneBannerWidth)) } }
        val banner = boundsOf(BANNER)
        val icon = rel(banner, boundsOf(BANNER_ICON_TAG))
        val title = rel(banner, textBounds(TITLE))
        val line = rel(banner, textBounds(LINE))
        val dismiss = rel(banner, onNodeWithContentDescription(DISMISS).getBoundsInRoot())
        val action = rel(banner, boundsOf(ACTION))

        // Dismiss: 48dp, 8dp in from the top and end edges (d15).
        assertEquals(DpRect(272.dp, 8.dp, 320.dp, 56.dp), dismiss, "Dismiss")
        // The title's first line is centred on Dismiss, and the 24dp icon on that line (d16).
        assertEquals(20.dp, title.top, "The title's top")
        assertEquals(DpRect(16.dp, 20.dp, 40.dp, 44.dp), icon, "The icon")
        // The text column starts 12dp after the icon (d14) and ends where Dismiss starts (d20).
        assertEquals(52.dp, title.left, "The title's start")
        assertEquals(52.dp, line.left, "The line's start")
        assertTrue(line.right <= dismiss.left, "The line ends before Dismiss: ${line.right}")
        // The line straight under the title (d17); the action 6dp under the text, at the end, 16dp in (d18, d19).
        assertEquals(title.bottom, line.top, "The line's top")
        assertEquals(line.bottom + 6.dp, action.top, "The action's top")
        assertEquals(PhoneBannerWidth - 16.dp, action.right, "The action's end")
        assertEquals(banner.height - 16.dp, action.bottom, "The padding under the action")
    }

    @Test
    fun onAWiderWindowEverythingSitsOnOneRow() = runComposeUiTest {
        setContent {
            Themed { AppWindowSizeProvider(AppWindowSize.Expanded) { Banner(Modifier.width(WideBannerWidth)) } }
        }
        val banner = boundsOf(BANNER)
        val icon = rel(banner, boundsOf(BANNER_ICON_TAG))
        val title = rel(banner, textBounds(TITLE))
        val dismiss = rel(banner, onNodeWithContentDescription(DISMISS).getBoundsInRoot())
        val action = rel(banner, boundsOf(ACTION))

        assertEquals(16.dp, icon.left, "The icon's start")
        assertEquals(52.dp, title.left, "The title's start")
        assertEquals(WideBannerWidth - 8.dp, dismiss.right, "Dismiss is 8dp from the end")
        assertEquals(dismiss.left - 16.dp, action.right, "The action ends 16dp before Dismiss")
        val text = rel(banner, boundsOf(BANNER_TEXT_TAG))
        assertEquals(action.left - 16.dp, text.right, "The text column ends 16dp before the action")
        // The frame centres everything on the row.
        for ((name, part) in mapOf("icon" to icon, "action" to action, "dismiss" to dismiss)) {
            assertEquals(banner.height / 2, (part.top + part.bottom) / 2, "The $name is centred on the row")
        }
    }

    @Test
    fun withoutALineOrAnActionItKeepsItsPaddingUnderDismiss() = runComposeUiTest {
        setContent { Themed { AppBanner(TITLE, AppBannerDismiss(DISMISS) {}, Modifier.testTag(BANNER)) } }

        assertEquals(72.dp, boundsOf(BANNER).height, "8 above Dismiss, 48, 16 under it")
    }

    @Test
    fun rightToLeftItMirrorsAndTheLineStaysLeftToRight() = runComposeUiTest {
        setContent {
            Themed(language = AppLanguage.Arabic) {
                Column {
                    Banner(Modifier.width(PhoneBannerWidth), line = MIXED_LINE)
                    AppText(ARABIC)
                }
            }
        }
        val banner = boundsOf(BANNER)
        val icon = rel(banner, boundsOf(BANNER_ICON_TAG))
        val dismiss = rel(banner, onNodeWithContentDescription(DISMISS).getBoundsInRoot())
        val action = rel(banner, boundsOf(ACTION))

        assertEquals(PhoneBannerWidth - 16.dp, icon.right, "The icon is at the right")
        assertEquals(8.dp, dismiss.left, "Dismiss is at the left")
        assertEquals(16.dp, action.left, "The action is at the left")
        val line = layoutOf(MIXED_LINE).getParagraphDirection(0)
        assertEquals(ResolvedTextDirection.Ltr, line, "A line that starts in Arabic still reads left to right")
        val other = layoutOf(ARABIC).getParagraphDirection(0)
        assertEquals(ResolvedTextDirection.Rtl, other, "Other text follows the layout")
    }

    @Test
    fun atTwiceTheFontSizeItGrowsAndCutsNoText() = runComposeUiTest {
        setContent { Themed(fontScale = 2f) { Banner(Modifier.width(PhoneBannerWidth)) } }

        for (text in listOf(TITLE, LINE)) {
            assertFalse(layoutOf(text).hasVisualOverflow, "$text is not cut")
        }
        val banner = boundsOf(BANNER)
        assertTrue(boundsOf(ACTION).bottom <= banner.bottom, "The action stays inside")
        assertTrue(textBounds(LINE).bottom <= banner.bottom, "The line stays inside")
    }

    @Test
    fun itIsErrorContainerWithOnErrorContainerContent() = runComposeUiTest {
        setContent { Themed { Banner(Modifier.width(PhoneBannerWidth)) } }
        val colors = AppThemeSpec.light.colors
        val pixels = onNodeWithTag(BANNER).captureToImage().toPixelMap()
        val scale = pixels.width / PhoneBannerWidth.value

        assertTrue(pixels[pixels.width / 2, (scale * 4).toInt()].isNear(colors.errorContainer, FILL_TOLERANCE), "Fill")
        assertFalse(pixels[0, 0].isNear(colors.errorContainer, FILL_TOLERANCE), "The corner is rounded")
        // 1.5dp down, a 16dp corner's fill starts about 9.2dp in (a 12dp one about 6.2dp in).
        val row = (scale * 1.5f).toInt()
        val fillStart = (0 until pixels.width).first {
            pixels[it, row].isNear(colors.errorContainer, FILL_TOLERANCE)
        } / scale
        assertTrue(abs(fillStart - 9.2f) <= 1f, "The corner is `large`, 16dp: fill starts ${fillStart}dp in")
        val icon = onNodeWithTag(BANNER_ICON_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        val darkest = (0 until icon.width).flatMap { x -> (0 until icon.height).map { y -> icon[x, y] } }
            .minBy { it.red + it.green + it.blue }
        assertTrue(darkest.isNear(colors.onErrorContainer, EDGE_TOLERANCE), "The icon is onErrorContainer: $darkest")
    }

    @Test
    fun aTapOnItsTextStaysOnTheBanner() = runComposeUiTest {
        var behind = 0
        setContent {
            Themed {
                Box {
                    Box(Modifier.matchParentSize().clickable { behind++ })
                    Banner(Modifier.width(PhoneBannerWidth))
                }
            }
        }

        onNodeWithText(TITLE, useUnmergedTree = true).performTouchInput { click(center) }
        // Material's surface keeps the tap (owner, 2026-12-05, proof slice REVIEW.md d36).
        assertEquals(0, behind, "nothing behind the banner is tapped")
    }

    @Test
    fun onACompactWindowWithoutALineTheActionSits6dpUnderDismiss() = runComposeUiTest {
        setContent {
            Themed {
                AppBanner(
                    title = TITLE,
                    dismiss = AppBannerDismiss(DISMISS) {},
                    modifier = Modifier.testTag(BANNER).width(PhoneBannerWidth),
                    action = { OnCardAppButton("Details", onClick = {}, modifier = Modifier.testTag(ACTION)) },
                )
            }
        }
        val banner = boundsOf(BANNER)
        val dismiss = rel(banner, onNodeWithContentDescription(DISMISS).getBoundsInRoot())
        val action = rel(banner, boundsOf(ACTION))

        assertEquals(dismiss.bottom + 6.dp, action.top, "The action's top, under Dismiss")
    }

    @Test
    fun theTabOrderIsDetailsThenDismissInBothLayoutsAndBothDirections() {
        val layouts = mapOf(AppWindowSize.Compact to PhoneBannerWidth, AppWindowSize.Expanded to WideBannerWidth)
        for ((size, width) in layouts) {
            for (direction in LayoutDirection.entries) {
                runComposeUiTest {
                    var focus: FocusManager? = null
                    setContent {
                        Themed(language = direction.language) {
                            focus = LocalFocusManager.current
                            AppWindowSizeProvider(size) { Banner(Modifier.width(width)) }
                        }
                    }

                    // HANDOFF.md, tab order: "Details", then Dismiss.
                    runOnIdle { focus?.moveFocus(FocusDirection.Next) }
                    onNodeWithTag(ACTION).assertIsFocused()
                    runOnIdle { focus?.moveFocus(FocusDirection.Next) }
                    onNodeWithContentDescription(DISMISS).assertIsFocused()
                }
            }
        }
    }

    private fun ComposeUiTest.textBounds(text: String): DpRect =
        onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()

    private fun ComposeUiTest.boundsOf(tag: String): DpRect =
        onNodeWithTag(tag, useUnmergedTree = true).getBoundsInRoot()

    /** [part] relative to [banner]'s top-left corner. */
    private fun rel(banner: DpRect, part: DpRect): DpRect =
        DpRect(part.left - banner.left, part.top - banner.top, part.right - banner.left, part.bottom - banner.top)

    private fun ComposeUiTest.layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, useUnmergedTree = true).assert(
            SemanticsMatcher("lays out") { node ->
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) == true
            },
        )
        return results.first()
    }
}

/** The banner with its line, an action and a Dismiss that calls [onDismiss]. */
@Composable
private fun Banner(modifier: Modifier = Modifier, onDismiss: () -> Unit = {}, line: String = LINE) {
    AppBanner(
        title = TITLE,
        dismiss = AppBannerDismiss(DISMISS, onDismiss),
        modifier = modifier.testTag(BANNER),
        line = line,
        action = { OnCardAppButton("Details", onClick = {}, modifier = Modifier.testTag(ACTION)) },
    )
}
