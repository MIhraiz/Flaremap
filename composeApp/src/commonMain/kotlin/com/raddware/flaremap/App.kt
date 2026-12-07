package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.navigation.Navigator
import org.koin.mp.KoinPlatform

/**
 * The root every platform shows, after its entry has started Koin. A composition root (DI-02). It follows the stored
 * logging setting while it is shown; until the first read, log lines wait in memory (ADR 0008). There is no
 * application scope before C30, so the root's composition runs it. Everything below it is in the theme of the stored
 * setting, System until that arrives (ADR 0007), and moves as the stored motion setting and the device say. The back
 * stack is saved with the root's saved state and restored into the navigator before the host shows it (plan, D3).
 * The debug crash overlay is composed first, so its controls come first in the tab order, and drawn above the host
 * (ADR 0010, decision 3); without the debug tools it draws nothing. On Android, Back at the first screen asks for a
 * second Back before the app is left (owner, 2026-12-05).
 */
@Composable
public fun App(modifier: Modifier = Modifier) {
    val navigator = remember { KoinPlatform.getKoin().get<Navigator>() }
    val logger = remember { KoinPlatform.getKoin().get<AppLogger>() }
    val loggingSwitch = remember { KoinPlatform.getKoin().get<LoggingSwitch>() }
    val themeSetting = remember { KoinPlatform.getKoin().get<ThemeSetting>() }
    val motionSetting = remember { KoinPlatform.getKoin().get<MotionSetting>() }
    val systemBack = remember { KoinPlatform.getKoin().get<SystemBack>() }
    val shellMessages = remember { KoinPlatform.getKoin().get<ShellMessages>() }
    val undoOffers = remember { KoinPlatform.getKoin().get<UndoOfferOnPersonSwitch>() }
    LaunchedEffect(loggingSwitch) { loggingSwitch.follow() }
    LaunchedEffect(undoOffers) { undoOffers.follow() }
    SavedBackStack(navigator, logger)
    ExitOnSecondBack(navigator, systemBack.leavesAppAtRoot, shellMessages)
    FlaremapTheme(themeSetting, motionSetting) {
        Box(modifier) {
            CrashOverlay(Modifier.zIndex(1f))
            AppNavHost(navigator = navigator, entries = appEntries)
        }
    }
}
