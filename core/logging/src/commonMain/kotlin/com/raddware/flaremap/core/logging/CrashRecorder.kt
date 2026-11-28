package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.Outcome

/** Called by the crash handler that `:composeApp` installs on each platform. */
public interface CrashRecorder {
    /**
     * Writes [throwable] as the single crash record, replacing an older one, synchronously, because the process is
     * about to end. Writes nothing when logging is known to be off; writes while the choice is unknown or the setting
     * unreadable (D16). A storage failure is returned, not thrown.
     */
    public fun record(throwable: Throwable): Outcome<Unit>
}
