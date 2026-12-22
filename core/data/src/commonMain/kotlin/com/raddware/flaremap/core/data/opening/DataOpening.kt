package com.raddware.flaremap.core.data.opening

import com.raddware.flaremap.core.data.onboarding.StartPoint
import kotlinx.coroutines.flow.StateFlow

/**
 * The one explicit step that opens the data at the app's start (ADR 0015, decision 1). Nothing else in the app reads
 * the data before [state] is [DataState.Opened].
 */
public interface DataOpening {
    /** How the last attempt that ended went; [DataState.Opened] is final. */
    public val state: StateFlow<DataState>

    /**
     * Tries to open the data, unless it is open already, and answers as [state] then says. One attempt runs at a time,
     * and none runs while the data is copied or deleted: a call waits for that. No failure of the storage is thrown. A
     * platform on which SQLite itself does not load is not one: that fails as it always did.
     */
    public suspend fun open(): DataState
}

/** What is known of the data. */
public sealed interface DataState {
    /** No attempt has ended yet. */
    public data object NotTried : DataState

    /** The data is open and stays so for the process. [start] was read with it: where the app starts (ADR 0014). */
    public data class Opened(val start: StartPoint) : DataState

    /** The data could not be opened. [detail] is `null` when no exception told why. */
    public data class Refused(val cause: StorageCause, val detail: FailureDetail?) : DataState
}

/**
 * What the failure itself said, for the report the user can send. [message] is raw and may name a file's path, so it is
 * never logged and is masked before it is shown (SEC-01); [toString] leaves it out.
 */
public data class FailureDetail(val type: String, val message: String?) {
    override fun toString(): String = type
}
