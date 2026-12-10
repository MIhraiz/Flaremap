package com.raddware.flaremap.core.data.checkin

import com.raddware.flaremap.core.common.Outcome

/** An [EntryWriteListener] that does nothing, for tests of the check-in tables alone. */
internal val NoDetection = EntryWriteListener { _, _, _ -> Outcome.Success(Unit) }

/** A [TransactionRunner] that opens no transaction, for tests over a DAO that fails. */
internal object NoTransaction : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> Outcome<T>): Outcome<T> = block()
}

/** The sheet of a save that is expected to have been saved; the test fails on anything else. */
internal fun Outcome<CheckInSave>.saved(): CheckIn {
    val result = (this as? Outcome.Success)?.value as? CheckInSave.Saved
    return checkNotNull(result) { "not saved: $this" }.checkIn
}
