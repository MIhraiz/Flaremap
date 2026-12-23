package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.data.opening.DataReset
import com.raddware.flaremap.core.data.opening.ResetResult
import com.raddware.flaremap.core.data.opening.StorageCause

/** [DataReset] for tests: deletes nothing and answers [nextResult]. Not thread-safe. */
public class FakeDataReset : DataReset {
    /** How the next delete ends. */
    public var nextResult: ResetResult = ResetResult.Done

    /** Runs while a delete runs, before it answers: a test waits or throws here. */
    public var whileDeleting: suspend () -> Unit = {}

    /** Why the data is refused once a delete has its turn; one that may not be made for it begins nothing. */
    public var causeThen: StorageCause = StorageCause.NotKnown

    /** How many deletes were begun. */
    public var deletes: Int = 0
        private set

    override suspend fun startFresh(mayDelete: (StorageCause) -> Boolean): ResetResult {
        if (!mayDelete(causeThen)) return ResetResult.NotOffered
        deletes++
        whileDeleting()
        return nextResult
    }
}
