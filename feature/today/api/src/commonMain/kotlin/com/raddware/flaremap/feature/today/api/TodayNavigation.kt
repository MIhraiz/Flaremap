package com.raddware.flaremap.feature.today.api

/** Where this feature can go; only `:composeApp` implements it (NAV-02). Its other members come with its cards. */
public interface TodayNavigation {
    /** Opens the person switcher under Today's avatar; nothing while it or Settings is open. */
    public fun openPersonSwitcher()

    /** Opens Settings; nothing while it or the person switcher is open. */
    public fun openSettings()
}
