package com.raddware.flaremap.core.data

/**
 * One entry per stored setting; an entry is added with the feature that needs it (ADR 0006). [storedName] is the
 * row key in the `setting` table and never changes, so an entry can be renamed without losing its value.
 */
public enum class SettingKey(internal val storedName: String) {
    LoggingEnabled("logging_enabled"),
    ThemeMode("theme_mode"),
    MotionMode("motion_mode"),

    /** The Display size the user chose: automatic, compact or default (SPEC, desktop density review b1). */
    DisplaySize("display_size"),

    /** Whether the device's haptic feedback is on: not set or `on`, or `off` (SPEC H4; default on). */
    Haptics("haptics"),

    /** The app language the user chose: the device's, English or Arabic (ADR 0012). */
    Language("app_language"),

    /** The id of the person the user last chose (`people.ActivePerson`). */
    ActivePerson("active_person"),

    /** Set once the starter food tags have been added, so a starter tag the users remove does not return. */
    StarterTagsSeeded("starter_tags_seeded"),

    /** Whether the app lock is on: `on`, or not set or `off` (SPEC I1; off by default). */
    LockOn("lock_on"),

    /** How long after the app leaves the screen it locks: at once, or 1, 5 or 15 minutes (SPEC I1; default 1). */
    LockTimeout("lock_timeout"),

    /** Whether the app's screens are masked in the app switcher and, where possible, screenshots (SPEC I1; S9: off). */
    MaskScreens("mask_screens"),

    /** The step an unfinished onboarding is on; not set when onboarding is done (`onboarding.OnboardingProgress`). */
    OnboardingStep("onboarding_step"),
}
