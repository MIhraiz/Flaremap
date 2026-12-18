package com.raddware.flaremap.feature.settings.api

import kotlinx.coroutines.flow.Flow

/** Where this feature can go; only `:composeApp` implements it (NAV-02). */
public interface SettingsNavigation {
    /**
     * Whether Appearance is the screen open above the Settings list, derived from the back stack (ADR 0010, decision
     * 1): the list marks its row as the open one beside the list on a wide window. It gives the current value at once
     * and each change after.
     */
    public val appearanceIsOpen: Flow<Boolean>

    /** Whether About, or the licences opened from it, is the screen open above the list; as [appearanceIsOpen]. */
    public val aboutIsOpen: Flow<Boolean>

    /** Whether Trackers is the screen open above the Settings list; as [appearanceIsOpen]. */
    public val trackersIsOpen: Flow<Boolean>

    /** Whether Privacy and lock is the screen open above the Settings list; as [appearanceIsOpen]. */
    public val privacyIsOpen: Flow<Boolean>

    /** Opens Appearance: the theme, the language, the display size and the motion. */
    public fun openAppearance()

    /** Opens Trackers: the switches of the trackers for the active person. */
    public fun openTrackers()

    /** Opens Privacy and lock: the app lock, its timeout, the masking and the hidden people. */
    public fun openPrivacy()

    /** Opens About: the version and what the app is. */
    public fun openAbout()

    /** Opens the open-source licences from About. */
    public fun openLicences()

    /** Leaves the Settings list, and does nothing unless it is the screen on top (NAV-06). */
    public fun leaveList()

    /** Leaves Appearance, and does nothing unless it is the screen on top (NAV-06). */
    public fun leaveAppearance()

    /** Leaves Trackers, and does nothing unless it is the screen on top (NAV-06). */
    public fun leaveTrackers()

    /** Leaves Privacy and lock, and does nothing unless it is the screen on top (NAV-06). */
    public fun leavePrivacy()

    /** Leaves About, and does nothing unless it is the screen on top (NAV-06). */
    public fun leaveAbout()

    /** Leaves the licences, and does nothing unless they are the screen on top (NAV-06). */
    public fun leaveLicences()
}
