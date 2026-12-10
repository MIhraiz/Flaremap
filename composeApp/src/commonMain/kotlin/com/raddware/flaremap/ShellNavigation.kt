package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.raddware.flaremap.core.designsystem.AppFab
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppNavItem
import com.raddware.flaremap.core.designsystem.AppNavigationPill
import com.raddware.flaremap.core.designsystem.AppNavigationPillDefaults
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.shell_nav_illnesses
import flaremap.composeapp.generated.resources.shell_nav_insights
import flaremap.composeapp.generated.resources.shell_nav_today
import flaremap.composeapp.generated.resources.shell_quick_log
import org.jetbrains.compose.resources.stringResource

/**
 * The destination whose pill the shell shows, or `null` when it shows none (plan S3; owner, 2026-12-07/10). The pill
 * and the quick-log button show only on a compact window (the rails of S4 take the wider ones), only when nothing hides
 * the shell, only while the keyboard is down, and only when the shown stack is exactly the root of one of the three
 * destinations: [ShellState.atRoot] with a [ShellState.destination], both from the one navigator observation. A
 * pushed screen, and the proof list that starts the app until S7, are full screen with no pill.
 */
internal fun shellPillDestination(
    state: ShellState,
    windowSize: AppWindowSize,
    keyboardVisible: Boolean,
): ShellDestination? {
    val isShown = state.isShown && state.atRoot && windowSize == AppWindowSize.Compact && !keyboardVisible
    return state.destination.takeIf { isShown }
}

/**
 * The floating pill with the quick-log button beside it, bottom-centre: 12dp above the system navigation inset and at
 * least 16dp from each side edge (`DESIGN_SYSTEM.md` section 9.1). [selected] is the shown destination; [onSelect] and
 * [onQuickLog] are the user's picks. The names are the destinations' own, and the button's spoken label is "Quick log"
 * (app-shell hand-off, section 5). The caller draws it over the host, which gives its screens the matching bottom
 * inset through `AppShellInsetProvider`.
 */
@Composable
internal fun ShellNavigation(
    selected: ShellDestination,
    onSelect: (ShellDestination) -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    val items = listOf(
        AppNavItem(stringResource(Res.string.shell_nav_today), AppIcons.Today, AppIcons.TodayFilled),
        AppNavItem(stringResource(Res.string.shell_nav_illnesses), AppIcons.Illnesses, AppIcons.IllnessesFilled),
        AppNavItem(stringResource(Res.string.shell_nav_insights), AppIcons.Insights, AppIcons.InsightsFilled),
    )
    Box(modifier.fillMaxSize()) {
        AppNavigationPill(
            items = items,
            selectedIndex = ShellDestination.entries.indexOf(selected),
            onSelect = { onSelect(ShellDestination.entries[it]) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = spacing.x4, end = spacing.x4, bottom = AppNavigationPillDefaults.BottomOffset),
            quickLog = { AppFab(label = stringResource(Res.string.shell_quick_log), onClick = onQuickLog) },
        )
    }
}

/** Whether the on-screen keyboard is up, which hides the pill (owner, 2026-12-10). */
@Composable
internal fun isKeyboardVisible(): Boolean {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    // Read inside derivedStateOf, so the caller recomposes when the answer flips, not on each frame of the animation.
    return remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }.value
}
