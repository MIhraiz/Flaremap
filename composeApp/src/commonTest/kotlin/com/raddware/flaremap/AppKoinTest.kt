package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.demo.api.DemoNavigation
import com.raddware.flaremap.feature.demodetail.api.DemoDetailNavigation
import org.koin.core.Koin
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame

/**
 * The application's graph in an isolated Koin application, so nothing global is started, over test directories so
 * nothing touches the user's app directory.
 */
class AppKoinTest {
    private val koin: Koin = koinApplication<TestFlaremapKoinApplication>().koin

    @Test
    fun theNavigatorIsOneAppNavigator() {
        val navigator = koin.get<Navigator>()

        assertIs<AppNavigator>(navigator)
        assertSame(navigator, koin.get<Navigator>())
    }

    @Test
    fun theFeatureNavigationIsImplementedHereAsOneInstance() {
        val navigation = koin.get<DemoNavigation>()

        assertIs<AppDemoNavigation>(navigation)
        assertSame(navigation, koin.get<DemoNavigation>())
    }

    @Test
    fun theCoreModulesAreListed() {
        assertSame(koin.get<AppDispatchers>(), koin.get<AppDispatchers>())
    }

    @Test
    fun theLoggingSwitchResolvesOverTheStorageAndLoggingModules() {
        assertIs<TestDirectories>(koin.get<AppDirectories>())
        assertSame(koin.get<LoggingSwitch>(), koin.get<LoggingSwitch>())
    }

    @Test
    fun theProofSlicesNavigationsAreImplementedHere() {
        assertIs<AppDemoDetailNavigation>(koin.get<DemoDetailNavigation>())
    }

    @Test
    fun theAppsStoreConfigIsOneAndNeverFailsFast() {
        val config = koin.get<StoreConfig>()

        assertFalse(config.failFast)
        assertSame(config, koin.get<StoreConfig>())
    }
}
