package com.raddware.flaremap

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.designsystem.rememberAppSceneStrategies
import com.raddware.flaremap.core.navigation.Navigator

/**
 * Shows the top of the [navigator]'s back stack. Each entry keeps its saved state and gets its own
 * ViewModel store, cleared when the entry leaves the stack (NAV-05). Transitions are off until
 * they follow the motion settings (plan, section 6). The window size is read here once and given to
 * everything below (UI-09); entries marked with a pane role share the window in the list-detail scene.
 */
@Composable
internal fun AppNavHost(
    navigator: Navigator,
    modifier: Modifier = Modifier,
    entries: EntryProviderScope<NavKey>.() -> Unit,
) {
    val provider = remember(entries) { entryProvider(builder = entries) }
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
            transitionSpec = { NoTransition },
            popTransitionSpec = { NoTransition },
            predictivePopTransitionSpec = { NoTransition },
            entryProvider = provider,
        )
    }
}

private val NoTransition: ContentTransform = EnterTransition.None togetherWith ExitTransition.None
