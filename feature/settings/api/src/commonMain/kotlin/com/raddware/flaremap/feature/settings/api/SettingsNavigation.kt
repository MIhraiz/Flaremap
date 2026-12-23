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

    /** Whether What is stored is the screen open above the Settings list; as [appearanceIsOpen]. */
    public val storedIsOpen: Flow<Boolean>

    /** Whether Logs and reports is the screen open above the Settings list; as [appearanceIsOpen]. */
    public val logsIsOpen: Flow<Boolean>

    /** Opens [section] in the place of the one that is open, so Back returns to the list. */
    public fun open(section: SettingsSectionId)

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

    /** Leaves What is stored, and does nothing unless it is the screen on top (NAV-06). */
    public fun leaveStored()

    /** Leaves Logs and reports, and does nothing unless it is the screen on top (NAV-06). */
    public fun leaveLogs()

    /** Leaves About, and does nothing unless it is the screen on top (NAV-06). */
    public fun leaveAbout()

    /** Leaves the licences, and does nothing unless they are the screen on top (NAV-06). */
    public fun leaveLicences()
}
