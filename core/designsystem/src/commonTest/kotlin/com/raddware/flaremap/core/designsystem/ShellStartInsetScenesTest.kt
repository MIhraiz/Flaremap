package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SCREEN = "screen"
private const val LIST = "list"
private const val DETAIL = "detail"
private const val FORM = "form"
private const val RAIL_INSET = 112f
private const val COMPACT_DP = 400
private const val MEDIUM_DP = 700
private const val EXPANDED_DP = 1000

/**
 * The rail's start space is taken once (S120, S128): a screen alone gets it, and a supporting pane, a dialog and a
 * sheet get none, so the rail's width is not added again. With a list beside its detail the scene takes it, outside
 * both panes, so the rail does not eat into the list pane's width (S990).
 */
@OptIn(ExperimentalTestApi::class)
class ShellStartInsetScenesTest {
    private val stack = mutableStateListOf<String>()

    /** The `AppTheme.screenMargin` each entry last read. */
    private val margins = mutableMapOf<String, Float>()

    private fun ComposeUiTest.inset(tag: String): Float {
        val text = onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        return text.substringAfter("=").toFloat()
    }

    @Test
    fun aScreenAloneGetsTheRailsSpace() = runComposeUiTest {
        show(MEDIUM_DP, SCREEN)

        assertEquals(RAIL_INSET, inset(SCREEN))
    }

    @Test
    fun aSheetOverTheScreenGetsNoneButTheScreenKeepsIt() = runComposeUiTest {
        show(COMPACT_DP, SCREEN, FORM)

        assertEquals(RAIL_INSET, inset(SCREEN))
        assertEquals(0f, inset(FORM))
    }

    @Test
    fun aDialogOverTheScreenGetsNone() = runComposeUiTest {
        show(MEDIUM_DP, SCREEN, FORM)

        assertEquals(RAIL_INSET, inset(SCREEN))
        assertEquals(0f, inset(FORM))
    }

    @Test
    fun aSupportingPaneGetsNoneAndTheScreenBesideItKeepsTheSpace() = runComposeUiTest {
        show(EXPANDED_DP, SCREEN, FORM)

        assertEquals(RAIL_INSET, inset(SCREEN))
        assertEquals(0f, inset(FORM))
    }

    @Test
    fun twoPanesGetNoneBecauseTheSceneTakesTheSpaceOutsideThem() = runComposeUiTest {
        show(EXPANDED_DP, LIST, DETAIL)

        assertEquals(0f, inset(LIST))
        assertEquals(0f, inset(DETAIL))
    }

    /** The list pane keeps its 320dp beside the rail: 16dp past it, with 16dp between the panes. */
    @Test
    fun besideTheRailTheListKeepsItsWidth() = runComposeUiTest {
        show(EXPANDED_DP, LIST, DETAIL)

        assertEquals(RAIL_INSET + 16f, left(LIST))
        assertEquals(RAIL_INSET + 16f + 320f + 16f, left(DETAIL))
    }

    @Test
    fun besideTheRailThePanesAreMirroredInRightToLeft() = runComposeUiTest {
        show(EXPANDED_DP, LIST, DETAIL, direction = LayoutDirection.Rtl)
        val root = onRoot().getUnclippedBoundsInRoot()

        assertEquals(RAIL_INSET + 16f, (root.right - onNodeWithTag(LIST).getUnclippedBoundsInRoot().right).value)
        assertEquals(
            RAIL_INSET + 16f + 320f + 16f,
            (root.right - onNodeWithTag(DETAIL).getUnclippedBoundsInRoot().right).value,
        )
    }

    /** A form beside a list leaves the list alone: it stands clear of the rail as it does beside a detail (S990). */
    @Test
    fun aListAloneBesideASupportingPaneIsClearOfTheRail() = runComposeUiTest {
        show(EXPANDED_DP, LIST, FORM)

        assertEquals(0f, inset(LIST))
        assertEquals(RAIL_INSET + 16f, left(LIST))
    }

    /** Alone in the window a screen's margin is 32 here; in a pane the scene puts 16 of it outside (S998). */
    @Test
    fun aPanesContentReadsWhatIsLeftOfTheScreenMargin() = runComposeUiTest {
        show(EXPANDED_DP, LIST, DETAIL)
        assertEquals(mapOf(LIST to 16f, DETAIL to 16f), margins.toMap())

        stack.removeAt(1)
        stack.add(FORM)
        waitForIdle()
        assertEquals(16f, margins[LIST])
        assertEquals(32f, margins[FORM])
    }

    /** One pane below 840dp: the detail alone is the leading screen, so it keeps the space. */
    @Test
    fun aDetailAloneAtMediumGetsTheSpace() = runComposeUiTest {
        show(MEDIUM_DP, LIST, DETAIL)

        assertEquals(RAIL_INSET, inset(DETAIL))
    }

    private fun ComposeUiTest.left(tag: String): Float = onNodeWithTag(tag).getUnclippedBoundsInRoot().left.value

    private fun ComposeUiTest.show(
        widthDp: Int,
        vararg entries: String,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) {
        stack.clear()
        stack.addAll(entries)
        setContent {
            CompositionLocalProvider(
                LocalWindowInfo provides FixedWindow(widthDp, density.density),
            ) {
                Themed {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        CompositionLocalProvider(LocalLayoutDirection provides direction) {
                            AppShellInsetProvider(bottom = 0.dp, start = RAIL_INSET.dp) { Host() }
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    @Composable
    private fun Host() {
        NavDisplay(
            backStack = stack,
            onBack = { stack.removeAt(stack.lastIndex) },
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
            sceneStrategies = rememberAppSceneStrategies(),
            entryProvider = { key ->
                when (key) {
                    LIST -> NavEntry(key, metadata = AppPaneRole.list()) { Probe(key) }
                    DETAIL -> NavEntry(key, metadata = AppPaneRole.detail()) { Probe(key) }
                    FORM -> NavEntry(key, metadata = AppModalRole.form()) { Probe(key) }
                    else -> NavEntry(key) { Probe(key) }
                }
            },
        )
    }

    @Composable
    private fun Probe(name: String) {
        val margin = AppTheme.screenMargin.value
        SideEffect { margins[name] = margin }
        Box { BasicText("inset=${AppTheme.shellStartInset.value}", Modifier.testTag(name)) }
    }
}
