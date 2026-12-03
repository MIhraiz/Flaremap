package com.raddware.flaremap.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppThemeSpec
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import flaremap.core.ui.generated.resources.Res
import flaremap.core.ui.generated.resources.screen_empty
import flaremap.core.ui.generated.resources.screen_error_offline
import flaremap.core.ui.generated.resources.screen_error_unexpected
import flaremap.core.ui.generated.resources.screen_loading
import flaremap.core.ui.generated.resources.screen_retry
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** A feature's failure whose screen built no error slot of its own; the default slot words it as unknown (UI-16). */
private data object UnmappedFailure : ScreenError.Specific

/**
 * The default slots' texts as this module's resources give them in the test machine's locale, so the tests do not
 * depend on it.
 */
private class Texts(
    val loading: String,
    val empty: String,
    val unexpected: String,
    val offline: String,
    val retry: String,
)

private suspend fun texts(): Texts = Texts(
    loading = getString(Res.string.screen_loading),
    empty = getString(Res.string.screen_empty),
    unexpected = getString(Res.string.screen_error_unexpected),
    offline = getString(Res.string.screen_error_offline),
    retry = getString(Res.string.screen_retry),
)
private const val SLOT = "slot"
private const val CONTENT = "content"
private val Margin = 40.milliseconds

/** One test per phase of the shared screen-state layout (MVI-03, UI-06), the loading delay, and 200% font (A11Y-05). */
class ScreenStateLayoutTest {
    @Test
    fun loadingShowsTheIndicatorOnlyAfterTheDelay() = runComposeUiTest {
        val t = texts()
        mainClock.autoAdvance = false
        setContent { Themed { ScreenStateLayout(ScreenPhase.Loading, onRetry = {}) {} } }

        advanceBy(LoadingIndicatorDelay - Margin)
        onNodeWithContentDescription(t.loading).assertDoesNotExist()

        advanceBy(Margin * 2)
        onNodeWithContentDescription(t.loading).assertExists()
    }

    @Test
    fun anOverriddenLoadingSlotWaitsForTheDelayToo() = runComposeUiTest {
        val t = texts()
        mainClock.autoAdvance = false
        setContent {
            Themed {
                val slots = ScreenStateSlots(loading = { Tagged(SLOT) })
                ScreenStateLayout(ScreenPhase.Loading, onRetry = {}, slots = slots) {}
            }
        }

        advanceBy(LoadingIndicatorDelay - Margin)
        onNodeWithTag(SLOT).assertDoesNotExist()

        advanceBy(Margin * 2)
        onNodeWithTag(SLOT).assertExists()
        onNodeWithContentDescription(t.loading).assertDoesNotExist()
    }

    @Test
    fun aLoadFasterThanTheDelayNeverShowsTheIndicator() = runComposeUiTest {
        val t = texts()
        mainClock.autoAdvance = false
        var phase: ScreenPhase by mutableStateOf(ScreenPhase.Loading)
        setContent { Themed { ScreenStateLayout(phase, onRetry = {}) { Tagged(CONTENT) } } }

        advanceBy(LoadingIndicatorDelay / 2)
        phase = ScreenPhase.Content()
        advanceBy(LoadingIndicatorDelay)

        onNodeWithContentDescription(t.loading).assertDoesNotExist()
        onNodeWithTag(CONTENT).assertExists()
    }

    @Test
    fun loadingAgainWaitsForTheDelayAgain() = runComposeUiTest {
        val t = texts()
        mainClock.autoAdvance = false
        var phase: ScreenPhase by mutableStateOf(ScreenPhase.Loading)
        setContent { Themed { ScreenStateLayout(phase, onRetry = {}) { Tagged(CONTENT) } } }
        advanceBy(LoadingIndicatorDelay + Margin)
        onNodeWithContentDescription(t.loading).assertExists()

        phase = ScreenPhase.Content()
        advanceBy(Margin)
        phase = ScreenPhase.Loading
        advanceBy(LoadingIndicatorDelay - Margin * 2)
        onNodeWithContentDescription(t.loading).assertDoesNotExist()

        advanceBy(Margin * 3)
        onNodeWithContentDescription(t.loading).assertExists()
    }

    @Test
    fun emptyShowsTheDefaultLineOrTheScreensOwnSlot() = runComposeUiTest {
        val t = texts()
        var slots by mutableStateOf(ScreenStateSlots.Default)
        setContent { Themed { ScreenStateLayout(ScreenPhase.Empty, onRetry = {}, slots = slots) { Tagged(CONTENT) } } }

        onNodeWithText(t.empty).assertExists()
        onNodeWithTag(CONTENT).assertDoesNotExist()

        slots = ScreenStateSlots(empty = { Tagged(SLOT) })
        waitForIdle()
        onNodeWithTag(SLOT).assertExists()
        onNodeWithText(t.empty).assertDoesNotExist()
    }

    @Test
    fun theDefaultEmptyStateHasNoActionOfItsOwn() = runComposeUiTest {
        val t = texts()
        setContent { Themed { ScreenStateLayout(ScreenPhase.Empty, onRetry = {}) {} } }

        onNodeWithText(t.empty).assertExists()
        onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun aScreensEmptyStateShowsItsPictureItsLineAndItsOneAction() = runComposeUiTest {
        var taps = 0
        setContent {
            Themed {
                val slots = ScreenStateSlots(
                    empty = {
                        EmptyState(
                            message = "No entries yet",
                            action = EmptyStateAction("Log first entry", onClick = { taps++ }, icon = AppIcons.Add),
                            picture = { Tagged(SLOT, Modifier.size(ItemSize)) },
                        )
                    },
                )
                ScreenStateLayout(ScreenPhase.Empty, onRetry = {}, slots = slots) {}
            }
        }
        val picture = onNodeWithTag(SLOT).getBoundsInRoot()
        val line = onNodeWithText("No entries yet").getBoundsInRoot()
        val action = onNodeWithText("Log first entry").getBoundsInRoot()

        assertTrue(picture.bottom <= line.top && line.bottom <= action.top, "Picture, then the line, then the action")
        onAllNodes(hasClickAction()).assertCountEquals(1)
        onNodeWithText("Log first entry").performClick()
        assertEquals(1, taps)
    }

    @Test
    fun anUnexpectedErrorSaysSoAndRetriesOnce() = runComposeUiTest {
        val t = texts()
        var retries = 0
        setContent {
            Themed { ScreenStateLayout(ScreenPhase.Error(ScreenError.Unexpected), onRetry = { retries++ }) {} }
        }

        onNodeWithText(t.unexpected).assertExists()
        onNodeWithText(t.offline).assertDoesNotExist()
        assertIconAboveMessage(t.unexpected)
        onNodeWithText(t.retry).performClick()

        assertEquals(1, retries)
    }

    @Test
    fun beingOfflineSaysSoAndRetriesOnce() = runComposeUiTest {
        val t = texts()
        var retries = 0
        setContent {
            Themed { ScreenStateLayout(ScreenPhase.Error(ScreenError.Offline), onRetry = { retries++ }) {} }
        }

        onNodeWithText(t.offline).assertExists()
        onNodeWithText(t.unexpected).assertDoesNotExist()
        assertIconAboveMessage(t.offline)
        onNodeWithText(t.retry).performClick()

        assertEquals(1, retries)
    }

    @Test
    fun aFeatureFailureThatReachesTheDefaultSlotFallsBackToTheUnexpectedMessage() = runComposeUiTest {
        val t = texts()
        var retries = 0
        setContent {
            Themed { ScreenStateLayout(ScreenPhase.Error(UnmappedFailure), onRetry = { retries++ }) {} }
        }

        onNodeWithText(t.unexpected).assertExists()
        onNodeWithText(t.offline).assertDoesNotExist()
        assertIconAboveMessage(t.unexpected)
        onNodeWithText(t.retry).performClick()

        assertEquals(1, retries)
    }

    @Test
    fun theOfflineStateShowsTheOfflineIconAndAnyOtherErrorTheWarning() {
        assertSame(AppIcons.Offline, ScreenError.Offline.icon())
        assertSame(AppIcons.Warning, ScreenError.Unexpected.icon())
        assertSame(AppIcons.Warning, UnmappedFailure.icon())
    }

    @Test
    fun anOverriddenErrorSlotGetsTheErrorAndTheRetry() = runComposeUiTest {
        val t = texts()
        var retries = 0
        var shown: ScreenError? = null
        val slots = ScreenStateSlots(
            error = { error, onRetry ->
                shown = error
                AppButton(text = "Own retry", onClick = onRetry, modifier = Modifier.testTag(SLOT))
            },
        )
        setContent {
            Themed {
                ScreenStateLayout(ScreenPhase.Error(ScreenError.Offline), onRetry = { retries++ }, slots = slots) {}
            }
        }

        onNodeWithText(t.offline).assertDoesNotExist()
        assertEquals(ScreenError.Offline, shown)
        onNodeWithTag(SLOT).performClick()
        assertEquals(1, retries)
    }

    @Test
    fun contentIsToldWhetherItIsRefreshing() = runComposeUiTest {
        var phase: ScreenPhase by mutableStateOf(ScreenPhase.Content(isRefreshing = true))
        var refreshing: Boolean? = null
        setContent {
            Themed {
                ScreenStateLayout(phase, onRetry = {}) { isRefreshing ->
                    refreshing = isRefreshing
                    Tagged(CONTENT)
                }
            }
        }

        onNodeWithTag(CONTENT).assertExists()
        assertEquals(true, refreshing)
        phase = ScreenPhase.Content(isRefreshing = false)
        waitForIdle()
        assertEquals(false, refreshing)
    }

    @Test
    fun theErrorStateGrowsWithTheFontAndKeepsTheRetryBelowTheMessage() = runComposeUiTest {
        val t = texts()
        var fontScale by mutableFloatStateOf(1f)
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                Themed {
                    ScreenStateLayout(
                        ScreenPhase.Error(ScreenError.Unexpected),
                        onRetry = {},
                        modifier = Modifier.width(NarrowWidth),
                    ) {}
                }
            }
        }
        val normal = onNodeWithText(t.unexpected).getBoundsInRoot().height

        fontScale = 2f
        waitForIdle()
        val message = onNodeWithText(t.unexpected).getBoundsInRoot()
        val retry = onNodeWithText(t.retry).getBoundsInRoot()

        assertTrue(message.height > normal * 1.5f, "${message.height} at 200%, $normal at 100%")
        assertTrue(retry.top >= message.bottom, "The retry button starts below the message")
    }

    @Test
    fun shortContentStartsAtTheTopStartWhileTheOtherSlotsAreCentred() = runComposeUiTest {
        val t = texts()
        var phase: ScreenPhase by mutableStateOf(ScreenPhase.Content())
        setContent {
            Themed {
                ScreenStateLayout(phase, onRetry = {}, modifier = Modifier.size(LayoutSize).testTag(LAYOUT)) {
                    Box(Modifier.size(ItemSize).testTag(CONTENT))
                }
            }
        }
        val layout = onNodeWithTag(LAYOUT).getBoundsInRoot()

        val content = onNodeWithTag(CONTENT).getBoundsInRoot()
        assertEquals(layout.top, content.top)
        assertEquals(layout.left, content.left)

        phase = ScreenPhase.Empty
        waitForIdle()
        val empty = onNodeWithText(t.empty).getBoundsInRoot()
        assertTrue(empty.top > layout.top + ItemSize, "The empty line is in the middle, not at the top")
    }

    /** Asserts that the default error slot's icon has a size and sits above [message]. */
    private fun ComposeUiTest.assertIconAboveMessage(message: String) {
        val icon = onNodeWithTag(ERROR_ICON_TAG, useUnmergedTree = true).getBoundsInRoot()
        // The large icon of the foundation design.
        // The large icon is 48dp, which is the `x12` step of the spacing; a change to either must update this test.
        assertEquals(Spacing.x12, icon.height)
        assertEquals(Spacing.x12, icon.width)
        assertTrue(icon.bottom <= onNodeWithText(message).getBoundsInRoot().top, "The icon sits above the message")
    }

    /** Advances the clock by [duration], rounded up to whole frames, running each frame on the way. */
    private fun ComposeUiTest.advanceBy(duration: Duration) {
        mainClock.advanceTimeBy(duration.inWholeMilliseconds)
    }

    private companion object {
        const val LAYOUT = "layout"
        val Spacing = AppThemeSpec.spacing
        val NarrowWidth = Spacing.x12 * 4
        val LayoutSize = Spacing.x12 * 8
        val ItemSize = Spacing.x8
    }
}

/** A plain node the test can find, standing in for a screen's own slot or content. */
@Composable
private fun Tagged(tag: String, modifier: Modifier = Modifier) {
    Box(modifier.testTag(tag))
}

/** [content] in the app theme, light. */
@Composable
@NonRestartableComposable
internal fun Themed(content: @Composable () -> Unit) {
    AppTheme(darkTheme = false, content = content)
}
