package com.raddware.flaremap.core.mvi

/**
 * Why a screen has nothing to show. It carries no text; the screen's error slot maps each case to a string (UI-03,
 * SEC-01). [Offline] and [Unexpected] are worded the same on every screen; [Unexpected] is only for a failure the code
 * has no kind for (UI-16).
 */
public sealed interface ScreenError {
    public data object Offline : ScreenError

    public data object Unexpected : ScreenError

    /**
     * A feature's own failure: the feature declares its kinds as an internal sealed interface that implements this,
     * and words each one with its own message and action (ADR 0010, decision 2; UI-16).
     */
    public interface Specific : ScreenError
}
