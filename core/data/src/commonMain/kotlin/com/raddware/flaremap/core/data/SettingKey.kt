package com.raddware.flaremap.core.data

/**
 * One entry per stored setting; an entry is added with the feature that needs it (ADR 0006). [storedName] is the
 * row key in the `setting` table and never changes, so an entry can be renamed without losing its value.
 */
public enum class SettingKey(internal val storedName: String) {
    LoggingEnabled("logging_enabled"),
    ThemeMode("theme_mode"),
    MotionMode("motion_mode"),

    /** The app language the user chose: the device's, English or Arabic (ADR 0012). */
    Language("app_language"),

    /** The id of the person the user last chose (`people.ActivePerson`). */
    ActivePerson("active_person"),

    /** Set once the starter food tags have been added, so a starter tag the users remove does not return. */
    StarterTagsSeeded("starter_tags_seeded"),
}
