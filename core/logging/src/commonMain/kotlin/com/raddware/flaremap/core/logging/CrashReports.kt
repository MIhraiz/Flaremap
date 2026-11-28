package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.Outcome

/** The last run's crash, for the root to offer (D16). */
public interface CrashReports {
    /**
     * Waits until the logging choice is decided ([LogControl]). Off: the record is deleted unseen and the result is
     * `null`. Setting unreadable: the record is kept and the result is `null`. On: the record, or `null` if there is
     * none. A record that cannot be read is [com.raddware.flaremap.core.common.AppError.Invalid].
     */
    public suspend fun pending(): Outcome<CrashReport?>

    /** Deletes the record. */
    public suspend fun dismiss(): Outcome<Unit>
}
