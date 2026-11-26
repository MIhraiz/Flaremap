package com.raddware.flaremap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.demo.impl.demoEntries
import org.koin.mp.KoinPlatform

/** The root every platform shows, after its entry has started Koin. A composition root (DI-02). */
@Composable
public fun App(modifier: Modifier = Modifier) {
    val navigator = remember { KoinPlatform.getKoin().get<Navigator>() }
    AppNavHost(navigator = navigator, modifier = modifier) {
        demoEntries()
    }
}
