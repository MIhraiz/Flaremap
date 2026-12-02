package com.raddware.flaremap

import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.demodetail.api.DemoDetailNavigation
import org.koin.core.annotation.Single

/** Where the proof slice's detail leads; Koin binds it to [DemoDetailNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppDemoDetailNavigation(private val navigator: Navigator) : DemoDetailNavigation {
    override fun back() {
        navigator.goBack()
    }
}
