package com.raddware.flaremap.core.data.onboarding

/**
 * The steps of onboarding, in order (ADR 0014; SPEC A3). [storedName] is the text kept for the step an unfinished
 * onboarding is on; it never changes, so an entry can be renamed without losing anyone's place.
 */
public enum class OnboardingStep(internal val storedName: String) {
    Name("name"),
    Illnesses("illnesses"),
    Metrics("metrics"),
    Trackers("trackers"),
    WorkDays("work_days"),
    Reminder("reminder"),
}
