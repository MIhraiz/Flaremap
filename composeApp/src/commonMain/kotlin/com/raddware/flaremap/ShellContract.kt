package com.raddware.flaremap

/** The P1 top-level destinations (`SPEC.md`, navigation and app shell): three, no fourth (owner, 2026-11-30). */
internal enum class ShellDestination {
    Today,
    Illnesses,
    Insights,
}

/** Why the shell, the navigation bar or rail and the quick-log button, is hidden (P1 plan, S2). */
internal enum class ShellHideReason {
    /** The flare screen replaces Today and shows no pill or button (`SPEC.md`; owner, 2026-11-30). */
    FlareMode,

    /** Onboarding is shown until it is done. */
    Onboarding,

    /** The lock screen is shown above everything. */
    Lock,
}

/**
 * The shell at the window root: the shown [destination], `null` while a route outside the three is the root (the
 * proof list until S7), whether the shown stack is just that destination's root ([atRoot], so no screen is pushed on
 * it; both come from one observation of the navigator), and the reasons it is hidden. It is not a screen's State, so
 * it has no `ScreenPhase`.
 */
internal data class ShellState(
    val destination: ShellDestination? = null,
    val atRoot: Boolean = false,
    val hiddenFor: Set<ShellHideReason> = emptySet(),
) {
    /** Shown only when nothing hides it. */
    val isShown: Boolean get() = hiddenFor.isEmpty()
}

internal sealed interface ShellIntent {
    /** The start intent: follows the shown destination for the Store's life. */
    data object ObserveDestination : ShellIntent

    /** The user picked [destination] in the bar or rail. */
    data class SelectDestination(val destination: ShellDestination) : ShellIntent

    /** The user asked for the quick log: the button, or the desktop shortcut. */
    data object OpenQuickLog : ShellIntent
}

internal sealed interface ShellPartial {
    data class DestinationChanged(val destination: ShellDestination?, val atRoot: Boolean) : ShellPartial

    /**
     * [reason] started or stopped hiding the shell. Nothing sends it yet: flare mode, onboarding-done and the lock
     * have no source on `main` (lanes D and P).
     */
    data class HiddenChanged(val reason: ShellHideReason, val isHidden: Boolean) : ShellPartial
}
