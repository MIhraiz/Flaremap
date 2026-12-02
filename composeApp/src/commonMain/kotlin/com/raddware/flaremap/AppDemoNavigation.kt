package com.raddware.flaremap

import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.demo.api.DemoNavigation
import com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute
import org.koin.core.annotation.Single

/** Where the demo's wishes lead; Koin binds it to [DemoNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppDemoNavigation(private val navigator: Navigator) : DemoNavigation {
    override fun openDetail(itemId: String) {
        navigator.navigate(DemoDetailRoute(itemId))
    }

    override fun back() {
        navigator.goBack()
    }
}
