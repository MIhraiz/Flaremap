package com.raddware.flaremap

import com.raddware.flaremap.feature.demodetail.api.DemoDetailNavigation
import com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute
import org.koin.core.annotation.Single

/**
 * Where the proof slice's detail leads; Koin binds it to [DemoDetailNavigation] (NAV-02, ADR 0005). Back pops only a
 * detail, so a second one queued before the first ran pops nothing more (NAV-06).
 */
@Single
internal class AppDemoDetailNavigation(private val navigator: AppNavigator) : DemoDetailNavigation {
    override fun back() {
        navigator.goBackFrom { it is DemoDetailRoute }
    }
}
