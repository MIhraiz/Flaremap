package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.raddware.flaremap.core.designsystem.AppDockedRail
import com.raddware.flaremap.core.designsystem.AppExtendedFab
import com.raddware.flaremap.core.designsystem.AppFab
import com.raddware.flaremap.core.designsystem.AppFloatingRail
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppNavItem
import com.raddware.flaremap.core.designsystem.AppNavigationPill
import com.raddware.flaremap.core.designsystem.AppNavigationPillDefaults
import com.raddware.flaremap.core.designsystem.AppNavigationRailDefaults
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.shell_nav_illnesses
import flaremap.composeapp.generated.resources.shell_nav_insights
import flaremap.composeapp.generated.resources.shell_nav_today
import flaremap.composeapp.generated.resources.shell_quick_log
import flaremap.composeapp.generated.resources.shell_quick_log_short
import org.jetbrains.compose.resources.stringResource

/** What the shell draws for navigation, by window size class (`DESIGN_SYSTEM.md` section 9.3). */
internal enum class ShellNavigationKind {
    /** Compact: the floating pill, bottom-centre, with the quick-log button beside it. */
    Pill,

    /** Medium and Expanded: the floating rail on the leading edge, the quick-log button on top. */
    FloatingRail,

    /** Large, 1200dp and up: the docked rail, the extended quick-log button on top. */
    DockedRail,
}

/** The navigation the shell shows: the selected [destination] in a [kind]. */
internal data class ShellNavigationState(val destination: ShellDestination, val kind: ShellNavigationKind)

/**
 * The navigation the shell shows, or `null` when it shows none (plan S3 and S4; owner, 2026-12-07/10). It shows only
 * for one of the three destinations and while nothing hides the shell, and then:
 * - the pill (Compact) only at the root alone, so any form or screen over it, a sheet included, hides it;
 * - a rail (Medium and wider) while the root is still shown ("Keep it while main shows", owner, 2026-12-10): with
 *   nothing above it, with forms above it (a dialog at Medium, a supporting pane from Expanded), and with details
 *   above it from Expanded, beside the list; at Medium a detail replaces the list, and any other screen replaces the
 *   root at every size.
 *
 * All of it comes from [ShellState] ([ShellState.above] and [ShellState.destination], from one observation of the
 * navigator) and the window size class. The pill also hides while the keyboard is up; a rail stays, because it is at
 * the side and the content beside it would otherwise jump (S122).
 */
internal fun shellNavigation(
    state: ShellState,
    windowSize: AppWindowSize,
    keyboardVisible: Boolean,
): ShellNavigationState? {
    val destination = state.destination
    val kind = when (windowSize) {
        AppWindowSize.Compact -> ShellNavigationKind.Pill
        AppWindowSize.Medium, AppWindowSize.Expanded -> ShellNavigationKind.FloatingRail
        AppWindowSize.Large -> ShellNavigationKind.DockedRail
    }
    val rootShown = when (state.above) {
        ShellAbove.None -> true
        ShellAbove.Forms -> kind != ShellNavigationKind.Pill
        ShellAbove.Details -> windowSize >= AppWindowSize.Expanded
        ShellAbove.Screens -> false
    }
    val isShown = state.isShown && rootShown && (kind != ShellNavigationKind.Pill || !keyboardVisible)
    return if (isShown && destination != null) ShellNavigationState(destination, kind) else null
}

/** The space the navigation takes from the content: at the bottom for the pill, at the start for a rail (S120). */
internal class ShellInsets(val bottom: Dp, val start: Dp)

/** The [ShellInsets] of [kind], none when no navigation shows. */
@Composable
internal fun shellInsetsOf(kind: ShellNavigationKind?): ShellInsets {
    val none = AppNavigationPillDefaults.None
    return when (kind) {
        ShellNavigationKind.Pill -> ShellInsets(AppNavigationPillDefaults.Clearance, none)
        ShellNavigationKind.FloatingRail -> ShellInsets(none, AppNavigationRailDefaults.FloatingStartInset)
        ShellNavigationKind.DockedRail -> ShellInsets(none, AppNavigationRailDefaults.DockedStartInset)
        null -> ShellInsets(none, none)
    }
}

/**
 * The navigation of [navigation]: the floating pill with the quick-log button beside it, bottom-centre, 12dp above the
 * system navigation inset and at least 16dp from each side edge (section 9.1); or the floating rail, 16dp from the
 * leading and top edges, or the docked rail, full height on the leading edge, each with the quick-log button on top
 * (section 9.3). [onSelect] and [onQuickLog] are the user's picks. The names are the destinations' own, and the
 * button's spoken label is "Quick log" (app-shell hand-off, section 5). The item tooltips are the label only, until the
 * owner approves the shortcut copy ("Illnesses · Ctrl+2", S45 of the hand-off's list). The caller draws it over the
 * host, which gives its screens the matching inset through `AppShellInsetProvider`.
 */
@Composable
internal fun ShellNavigation(
    navigation: ShellNavigationState,
    onSelect: (ShellDestination) -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        AppNavItem(stringResource(Res.string.shell_nav_today), AppIcons.Today, AppIcons.TodayFilled),
        AppNavItem(stringResource(Res.string.shell_nav_illnesses), AppIcons.Illnesses, AppIcons.IllnessesFilled),
        AppNavItem(stringResource(Res.string.shell_nav_insights), AppIcons.Insights, AppIcons.InsightsFilled),
    )
    val selectedIndex = ShellDestination.entries.indexOf(navigation.destination)
    val select = { index: Int -> onSelect(ShellDestination.entries[index]) }
    val quickLogLabel = stringResource(Res.string.shell_quick_log)
    Box(modifier.fillMaxSize()) {
        when (navigation.kind) {
            ShellNavigationKind.Pill -> AppNavigationPill(
                items = items,
                selectedIndex = selectedIndex,
                onSelect = select,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(
                        start = AppTheme.spacing.x4,
                        end = AppTheme.spacing.x4,
                        bottom = AppNavigationPillDefaults.BottomOffset,
                    ),
                quickLog = { AppFab(label = quickLogLabel, onClick = onQuickLog) },
            )

            ShellNavigationKind.FloatingRail -> AppFloatingRail(
                items = items,
                selectedIndex = selectedIndex,
                onSelect = select,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Top))
                    .padding(start = AppNavigationRailDefaults.EdgeOffset, top = AppNavigationRailDefaults.EdgeOffset),
                quickLog = { AppFab(label = quickLogLabel, onClick = onQuickLog, shadow = false) },
            )

            ShellNavigationKind.DockedRail -> AppDockedRail(
                items = items,
                selectedIndex = selectedIndex,
                onSelect = select,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical),
                    ),
                quickLog = {
                    AppExtendedFab(
                        text = stringResource(Res.string.shell_quick_log_short),
                        label = quickLogLabel,
                        onClick = onQuickLog,
                        shadow = false,
                    )
                },
            )
        }
    }
}

/** Whether the on-screen keyboard is up, which hides the pill (not a rail) (owner, 2026-12-10). */
@Composable
internal fun isKeyboardVisible(): Boolean {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    // Read inside derivedStateOf, so the caller recomposes when the answer flips, not on each frame of the animation.
    return remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }.value
}
