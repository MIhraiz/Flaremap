package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.data.opening.DataReset
import com.raddware.flaremap.core.data.opening.ResetResult

/** [DataReset] for tests: deletes nothing and answers [nextResult]. Not thread-safe. */
public class FakeDataReset : DataReset {
    /** How the next delete ends. */
    public var nextResult: ResetResult = ResetResult.Done

    /** Runs while a delete runs, before it answers: a test waits or throws here. */
    public var whileDeleting: suspend () -> Unit = {}

    /** How many deletes were begun. */
    public var deletes: Int = 0
        private set

    override suspend fun startFresh(): ResetResult {
        deletes++
        whileDeleting()
        return nextResult
    }
}
