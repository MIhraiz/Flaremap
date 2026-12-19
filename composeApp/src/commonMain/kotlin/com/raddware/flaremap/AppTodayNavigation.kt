package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.people.api.PersonSwitcherRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.today.api.TodayNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [TodayNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppTodayNavigation(private val navigator: AppNavigator) : TodayNavigation {
    override fun openPersonSwitcher() {
        navigator.openPersonSwitcher()
    }

    /** A second tap queued with the first, on either button, opens nothing more (S641, S973). */
    override fun openSettings() {
        navigator.navigateUnlessOnTop(SettingsRoute, ::isOpenedFromTodaysBar)
    }
}

/**
 * Whether [route] is a screen Today's bar opens: while one is on top, neither button opens the other over it (S973).
 */
internal fun isOpenedFromTodaysBar(route: NavKey): Boolean = route == SettingsRoute || route == PersonSwitcherRoute
