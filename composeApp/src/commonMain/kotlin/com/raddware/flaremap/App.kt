package com.raddware.flaremap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.demo.impl.demoEntries
import org.koin.mp.KoinPlatform

/**
 * The root every platform shows, after its entry has started Koin. A composition root (DI-02). It follows the stored
 * logging setting while it is shown; until the first read, log lines wait in memory (ADR 0008). There is no
 * application scope before C30, so the root's composition runs it. Everything below it is in the theme of the stored
 * setting, System until that arrives (ADR 0007), and moves as the stored motion setting and the device say.
 */
@Composable
public fun App(modifier: Modifier = Modifier) {
    val navigator = remember { KoinPlatform.getKoin().get<Navigator>() }
    val loggingSwitch = remember { KoinPlatform.getKoin().get<LoggingSwitch>() }
    val themeSetting = remember { KoinPlatform.getKoin().get<ThemeSetting>() }
    val motionSetting = remember { KoinPlatform.getKoin().get<MotionSetting>() }
    LaunchedEffect(loggingSwitch) { loggingSwitch.follow() }
    FlaremapTheme(themeSetting, motionSetting) {
        AppNavHost(navigator = navigator, modifier = modifier) {
            demoEntries()
        }
    }
}
