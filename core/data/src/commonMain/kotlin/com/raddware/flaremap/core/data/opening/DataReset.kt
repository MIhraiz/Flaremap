package com.raddware.flaremap.core.data.opening

/** "Start fresh" on the start error: deletes everything stored in the app (ADR 0015, decision 4). */
public interface DataReset {
    /**
     * Deletes the database's files; the logs, the crash record and every file the user saved stay. It waits for an
     * attempt to open that runs, never deletes data that is open, and runs to its end also when the caller leaves
     * (MVI-11). After [ResetResult.Done] the next [DataOpening.open] makes a new, empty database.
     */
    public suspend fun startFresh(): ResetResult
}

public sealed interface ResetResult {
    /** Every file is gone. */
    public data object Done : ResetResult

    /** The delete could not begin. The data is as it was. */
    public data object NothingDeleted : ResetResult

    /** Some of it could not be deleted. What is left is never opened: each [DataOpening.open] first tries to finish. */
    public data object Unfinished : ResetResult

    /** The data opened before the delete began. Nothing was deleted. */
    public data object DataOpened : ResetResult
}
