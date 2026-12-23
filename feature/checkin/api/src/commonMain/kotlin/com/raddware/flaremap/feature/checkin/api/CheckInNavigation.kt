package com.raddware.flaremap.feature.checkin.api

/** Where this feature can go; only `:composeApp` implements it (NAV-02). */
public interface CheckInNavigation {
    /**
     * "Add illness" of a check-in with no illnesses: opens the templates over it, so the way back leads to the
     * check-in, which then has the new illness. Nothing while the templates are on top.
     */
    public fun addIllness()

    /**
     * Closes the check-in whose route has the number [opening] (`CheckInRoute.opening`), and never another one: two can
     * be open in two destinations. Covered by another screen it leaves as soon as that one closes; nothing when it
     * already left (NAV-06). Only the check-in calls it.
     */
    public fun closeCheckIn(opening: Int)
}
