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

/** What the shown stack holds above the destination's root: it decides whether the root is still shown (S121). */
internal enum class ShellAbove {
    /** Nothing: the root alone. */
    None,

    /** Only forms, a sheet, a dialog or a supporting pane over the root. */
    Forms,

    /** Only details, which sit beside the root's list when the window is wide enough. */
    Details,

    /** Any other screen, which replaces the root; also the value before the navigator has been observed. */
    Screens,
}

/**
 * The shell at the window root: the shown [destination], `null` until the navigator is first observed and while a route
 * outside the three is the root, what the shown stack holds [above] that destination's root (both from one observation
 * of the navigator; [atRoot] when nothing), and the reasons it is hidden. It is not a screen's State, so it has no
 * `ScreenPhase`.
 */
internal data class ShellState(
    val destination: ShellDestination? = null,
    val above: ShellAbove = ShellAbove.Screens,
    val hiddenFor: Set<ShellHideReason> = emptySet(),
) {
    /** The shown stack is the destination's root alone. */
    val atRoot: Boolean get() = above == ShellAbove.None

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
    data class DestinationChanged(val destination: ShellDestination?, val above: ShellAbove) : ShellPartial

    /**
     * [reason] started or stopped hiding the shell. Only onboarding is sent so far, from the navigator's shown root;
     * flare mode and the lock have no source yet.
     */
    data class HiddenChanged(val reason: ShellHideReason, val isHidden: Boolean) : ShellPartial
}
