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
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

/** When the shell shows its navigation and quick-log button, and what they say (plan S3, S4; DS 9.1, 9.3). */
@OptIn(ExperimentalTestApi::class)
class ShellNavigationTest {
    private val atIllnessesRoot = ShellState(destination = ShellDestination.Illnesses, above = ShellAbove.None)

    private fun shown(
        state: ShellState = atIllnessesRoot,
        windowSize: AppWindowSize = AppWindowSize.Compact,
        keyboardVisible: Boolean = false,
    ): ShellNavigationState? = shellNavigation(state, windowSize, keyboardVisible)

    private fun above(above: ShellAbove) = atIllnessesRoot.copy(above = above)

    private fun kinds(state: ShellState): Map<AppWindowSize, ShellNavigationKind?> =
        AppWindowSize.entries.associateWith { shown(state, it)?.kind }

    @Test
    fun theDestinationShowsAtTheRootOfADestination() {
        assertEquals(ShellNavigationState(ShellDestination.Illnesses, ShellNavigationKind.Pill), shown())
        assertEquals(
            ShellNavigationState(ShellDestination.Today, ShellNavigationKind.Pill),
            shown(ShellState(destination = ShellDestination.Today, above = ShellAbove.None)),
        )
    }

    /** `DESIGN_SYSTEM.md` 9.3: the pill, the floating rail at Medium and Expanded, the docked rail from 1200dp. */
    @Test
    fun theWindowSizeClassPicksTheKind() {
        assertEquals(
            mapOf(
                AppWindowSize.Compact to ShellNavigationKind.Pill,
                AppWindowSize.Medium to ShellNavigationKind.FloatingRail,
                AppWindowSize.Expanded to ShellNavigationKind.FloatingRail,
                AppWindowSize.Large to ShellNavigationKind.DockedRail,
            ),
            kinds(atIllnessesRoot),
        )
    }

    /** "Keep it while main shows" (owner, 2026-12-10): a form leaves the root shown, except under the pill. */
    @Test
    fun aFormKeepsTheRailAtMediumAndWiderButHidesThePill() {
        assertEquals(
            mapOf(
                AppWindowSize.Compact to null,
                AppWindowSize.Medium to ShellNavigationKind.FloatingRail,
                AppWindowSize.Expanded to ShellNavigationKind.FloatingRail,
                AppWindowSize.Large to ShellNavigationKind.DockedRail,
            ),
            kinds(above(ShellAbove.Forms)),
        )
    }

    /** A detail is beside its list from Expanded; at Medium and Compact it replaces the list. */
    @Test
    fun aDetailKeepsTheRailOnlyWhereItIsBesideTheList() {
        assertEquals(
            mapOf(
                AppWindowSize.Compact to null,
                AppWindowSize.Medium to null,
                AppWindowSize.Expanded to ShellNavigationKind.FloatingRail,
                AppWindowSize.Large to ShellNavigationKind.DockedRail,
            ),
            kinds(above(ShellAbove.Details)),
        )
    }

    /** Owner, 2026-12-07/10: a screen that replaces the root hides the navigation at every size. */
    @Test
    fun aFullScreenPushAndTheProofListShowNoNavigation() {
        for (size in AppWindowSize.entries) {
            assertEquals(null, shown(above(ShellAbove.Screens), size))
            assertEquals(null, shown(ShellState(destination = null, above = ShellAbove.None), size))
            assertEquals(null, shown(ShellState(), size))
        }
    }

    @Test
    fun everyReasonThatHidesTheShellHidesTheNavigationAtEverySize() {
        for (reason in ShellHideReason.entries) {
            for (size in AppWindowSize.entries) {
                assertEquals(null, shown(atIllnessesRoot.copy(hiddenFor = setOf(reason)), size))
            }
        }
    }

    /** Owner, 2026-12-10: the pill hides while the keyboard is up; a rail stays (S122). */
    @Test
    fun theKeyboardHidesThePillButNotARail() {
        assertEquals(null, shown(keyboardVisible = true))
        for (size in AppWindowSize.entries - AppWindowSize.Compact) {
            assertEquals(ShellDestination.Illnesses, shown(windowSize = size, keyboardVisible = true)?.destination)
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.showNavigation(
        selected: ShellDestination,
        kind: ShellNavigationKind = ShellNavigationKind.Pill,
        fontScale: Float = 1f,
        picked: MutableList<ShellDestination> = mutableListOf(),
        quickLogs: MutableList<Unit> = mutableListOf(),
    ) {
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                AppTheme(darkTheme = false, reducedMotion = true, density = AppDensity.Default) {
                    ShellNavigation(
                        navigation = ShellNavigationState(selected, kind),
                        onSelect = { picked += it },
                        onQuickLog = { quickLogs += Unit },
                    )
                }
            }
        }
    }

    /** The navigation of [kind] at Today, in Arabic. */
    private fun androidx.compose.ui.test.ComposeUiTest.showArabicNavigation(kind: ShellNavigationKind) {
        setContent {
            AppTheme(darkTheme = false, reducedMotion = true, language = AppLanguage.Arabic) {
                ProvideAppStrings(AppLanguage.Arabic) {
                    ShellNavigation(ShellNavigationState(ShellDestination.Today, kind), onSelect = {}, onQuickLog = {})
                }
            }
        }
    }

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Test
    fun theItemsAreTabsNamedByTheirLabelsWithTheSelectedOneMarked() = runComposeUiTest {
        showNavigation(ShellDestination.Illnesses)

        onNodeWithText(EnglishShellStrings.navIllnesses).assertIsDisplayed()
        onNodeWithContentDescription(EnglishShellStrings.navToday).assertIsNotSelected()
        onNodeWithContentDescription(EnglishShellStrings.navInsights).assertIsNotSelected()
        onNode(isTab and hasText(EnglishShellStrings.navIllnesses)).assertIsSelected()
    }

    @Test
    fun pickingAnItemAndThePlusReportTheirIntent() = runComposeUiTest {
        val picked = mutableListOf<ShellDestination>()
        val quickLogs = mutableListOf<Unit>()
        showNavigation(ShellDestination.Illnesses, picked = picked, quickLogs = quickLogs)

        onNodeWithContentDescription(EnglishShellStrings.navInsights).performClick()
        onNodeWithContentDescription(EnglishShellStrings.quickLog).performClick()

        assertEquals(listOf(ShellDestination.Insights), picked)
        assertEquals(1, quickLogs.size)
    }

    /** The labels and the quick-log names are Arabic when the theme is Arabic (ADR 0012). */
    @Test
    fun thePillSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val arabic = ArabicShellStrings
        showArabicNavigation(ShellNavigationKind.Pill)

        onNode(isTab and hasText(arabic.navToday)).assertIsSelected()
        onNodeWithContentDescription(arabic.navIllnesses).assertIsNotSelected()
        onNodeWithContentDescription(arabic.navInsights).assertIsNotSelected()
        onNodeWithContentDescription(arabic.quickLog).assertExists()
        onNodeWithText(EnglishShellStrings.navToday).assertDoesNotExist()
    }

    @Test
    fun theDockedRailsShortQuickLogLabelIsArabic() = runComposeUiTest {
        showArabicNavigation(ShellNavigationKind.DockedRail)

        onNodeWithText(ArabicShellStrings.quickLogShort, useUnmergedTree = true).assertExists()
        onNodeWithText(EnglishShellStrings.quickLogShort, useUnmergedTree = true).assertDoesNotExist()
    }

    /** At 200% every label is left out of the drawing and stays in the semantics (DS 9.1). */
    @Test
    fun atTwoHundredPercentTheSelectedLabelIsNotDrawnButStillNamesTheTab() = runComposeUiTest {
        showNavigation(ShellDestination.Illnesses, fontScale = 2f)

        onAllNodes(hasText(EnglishShellStrings.navIllnesses)).assertCountEquals(0)
        onNode(isTab and hasContentDescription(EnglishShellStrings.navIllnesses)).assertIsSelected()
    }
}
