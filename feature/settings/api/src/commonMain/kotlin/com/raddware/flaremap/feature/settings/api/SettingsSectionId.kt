package com.raddware.flaremap.feature.settings.api

/**
 * Which section of Settings: a row of the list whose screen opens above it, or beside it on a wide window. Where a
 * section leads is the app module's to say (NAV-02).
 */
public enum class SettingsSectionId {
    /** The theme, the language, the display size and the motion. */
    Appearance,

    /** The switches of the trackers for the active person. */
    Trackers,

    /** The app lock, its timeout, the masking and the hidden people. */
    Privacy,

    /** How much the app holds, and the export. */
    Stored,

    /** The local log and the problem report. */
    Logs,

    /** The version and what the app is. */
    About,
}
