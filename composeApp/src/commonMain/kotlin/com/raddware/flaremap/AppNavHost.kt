package com.raddware.flaremap

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.raddware.flaremap.core.designsystem.AppMotion
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.MotionSpeed
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.designsystem.rememberAppSceneStrategies
import com.raddware.flaremap.core.navigation.Navigator

/**
 * Shows the top of the [navigator]'s back stack. Each entry keeps its saved state and gets its own
 * ViewModel store, cleared when the entry leaves the stack (NAV-05). The window size is read here once and given to
 * everything below (UI-09); entries marked with a pane role share the window in the list-detail scene. Screens change
 * with the theme's motion (A11Y-06, owner 2026-11-30): a full-width push with full motion, a cross-fade with reduced.
 */
@Composable
internal fun AppNavHost(
    navigator: Navigator,
    modifier: Modifier = Modifier,
    entries: EntryProviderScope<NavKey>.() -> Unit,
) {
    val provider = remember(entries) { entryProvider(builder = entries) }
    val motion = AppTheme.motion
    val layoutDirection = LocalLayoutDirection.current
    val transitions = remember(motion, layoutDirection) { navigationTransitions(motion, layoutDirection) }
    AppWindowSizeProvider(currentAppWindowSize()) {
        NavDisplay(
            backStack = navigator.backStack,
            modifier = modifier,
            onBack = navigator::goBack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            sceneStrategies = rememberAppSceneStrategies(),
            transitionSpec = { transitions.forward },
            popTransitionSpec = { transitions.back },
            predictivePopTransitionSpec = { transitions.back },
            entryProvider = provider,
        )
    }
}

/** How a screen replaces another: [forward] when one is opened, [back] when one is closed, by gesture too. */
private class NavigationTransitions(val forward: ContentTransform, val back: ContentTransform)

/**
 * With full motion, a push: forward, the new screen comes in from the end edge while the old one leaves past the
 * start edge, both moving the full width; back is the reverse; start and end follow [layoutDirection] (UI-05). With
 * reduced motion nothing moves in space: both ways are a cross-fade, because a push whose movement jumps to its end
 * would leave no animation at all (`DESIGN_SYSTEM.md` section 7).
 */
private fun navigationTransitions(motion: AppMotion, layoutDirection: LayoutDirection): NavigationTransitions {
    if (motion.isReduced) {
        val fade = fadeIn(motion.effects(MotionSpeed.Default)) togetherWith fadeOut(motion.effects(MotionSpeed.Default))
        return NavigationTransitions(forward = fade, back = fade)
    }
    // The sign that moves a screen towards the end edge.
    val end = if (layoutDirection == LayoutDirection.Ltr) 1 else -1
    return NavigationTransitions(
        forward = slideInHorizontally(motion.spatial(MotionSpeed.Default)) { width -> end * width } togetherWith
            slideOutHorizontally(motion.spatial(MotionSpeed.Default)) { width -> -end * width },
        back = slideInHorizontally(motion.spatial(MotionSpeed.Default)) { width -> -end * width } togetherWith
            slideOutHorizontally(motion.spatial(MotionSpeed.Default)) { width -> end * width },
    )
}
