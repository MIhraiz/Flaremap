package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import com.raddware.flaremap.core.designsystem.AppDensity
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import kotlin.test.Test
import kotlin.test.assertEquals

/** When the shell shows its pill and quick-log button, and what they say (plan S3; DS 9.1; owner, 2026-12-07/10). */
@OptIn(ExperimentalTestApi::class)
class ShellNavigationTest {
    private val atIllnessesRoot = ShellState(destination = ShellDestination.Illnesses, atRoot = true)

    private fun destinationShown(
        state: ShellState = atIllnessesRoot,
        windowSize: AppWindowSize = AppWindowSize.Compact,
        keyboardVisible: Boolean = false,
    ): ShellDestination? = shellPillDestination(state, windowSize, keyboardVisible)

    @Test
    fun theDestinationShowsOnACompactWindowAtTheRootOfADestination() {
        assertEquals(ShellDestination.Illnesses, destinationShown())
        assertEquals(
            ShellDestination.Today,
            destinationShown(ShellState(destination = ShellDestination.Today, atRoot = true)),
        )
    }

    /** Owner, 2026-12-07/10: only when the shown stack is exactly one of the three roots. */
    @Test
    fun aPushedScreenAndTheProofListShowNoPill() {
        assertEquals(null, destinationShown(atIllnessesRoot.copy(atRoot = false)))
        assertEquals(null, destinationShown(ShellState(destination = null, atRoot = true)))
        assertEquals(null, destinationShown(ShellState()))
    }

    @Test
    fun everyReasonThatHidesTheShellHidesThePill() {
        for (reason in ShellHideReason.entries) {
            assertEquals(null, destinationShown(atIllnessesRoot.copy(hiddenFor = setOf(reason))))
        }
    }

    /** Owner, 2026-12-10: nothing on medium and wider windows until the rails (S4). */
    @Test
    fun widerWindowsShowNoPillYet() {
        for (size in AppWindowSize.entries - AppWindowSize.Compact) {
            assertEquals(null, destinationShown(windowSize = size))
        }
    }

    /** Owner, 2026-12-10: hidden while the on-screen keyboard is visible. */
    @Test
    fun theKeyboardHidesThePill() {
        assertEquals(null, destinationShown(keyboardVisible = true))
    }

    private fun androidx.compose.ui.test.ComposeUiTest.showNavigation(
        selected: ShellDestination,
        fontScale: Float = 1f,
        picked: MutableList<ShellDestination> = mutableListOf(),
        quickLogs: MutableList<Unit> = mutableListOf(),
    ) {
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                AppTheme(darkTheme = false, reducedMotion = true, density = AppDensity.Default) {
                    ShellNavigation(
                        selected = selected,
                        onSelect = { picked += it },
                        onQuickLog = { quickLogs += Unit },
                    )
                }
            }
        }
    }

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Test
    fun theItemsAreTabsNamedByTheirLabelsWithTheSelectedOneMarked() = runComposeUiTest {
        showNavigation(ShellDestination.Illnesses)

        onNodeWithText("Illnesses").assertIsDisplayed()
        onNodeWithContentDescription("Today").assertIsNotSelected()
        onNodeWithContentDescription("Insights").assertIsNotSelected()
        onNode(isTab and hasText("Illnesses")).assertIsSelected()
    }

    @Test
    fun pickingAnItemAndThePlusReportTheirIntent() = runComposeUiTest {
        val picked = mutableListOf<ShellDestination>()
        val quickLogs = mutableListOf<Unit>()
        showNavigation(ShellDestination.Illnesses, picked = picked, quickLogs = quickLogs)

        onNodeWithContentDescription("Insights").performClick()
        onNodeWithContentDescription("Quick log").performClick()

        assertEquals(listOf(ShellDestination.Insights), picked)
        assertEquals(1, quickLogs.size)
    }

    /** At 200% every label is left out of the drawing and stays in the semantics (DS 9.1). */
    @Test
    fun atTwoHundredPercentTheSelectedLabelIsNotDrawnButStillNamesTheTab() = runComposeUiTest {
        showNavigation(ShellDestination.Illnesses, fontScale = 2f)

        onAllNodes(hasText("Illnesses")).assertCountEquals(0)
        onNode(isTab and hasContentDescription("Illnesses")).assertIsSelected()
    }
}
