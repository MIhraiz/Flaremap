package com.raddware.flaremap.core.logging

/**
 * Driven by `:composeApp` from the stored logging setting. Until either call, the choice is unknown: log lines wait
 * in memory and a crash is recorded (ADR 0008).
 */
public interface LogControl {
    /** The stored choice is known. Callable again whenever it changes. */
    public fun setEnabled(enabled: Boolean)

    /**
     * The read failed while the choice is unknown; it stays unknown until a later read gives it ([setEnabled]).
     * Ignored once the choice is known.
     */
    public fun settingUnreadable()
}
