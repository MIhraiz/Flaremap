package com.raddware.flaremap.core.data.opening

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single

/**
 * Who may touch the data files now (ADR 0015, decision 6): one lock for every attempt to open them and for the work
 * that needs them closed. [state] is written only under it, so such work and an open database never overlap, in either
 * order. The lock is not re-entered.
 */
@Single
internal class DataAccess {
    private val lock = Mutex()
    private val current = MutableStateFlow<DataState>(DataState.NotTried)

    val state: StateFlow<DataState> = current.asStateFlow()

    /** Runs [attempt] and keeps its answer, unless the data is open: it stays open for the process. */
    suspend fun opening(attempt: suspend () -> DataState): DataState = lock.withLock {
        when (val now = current.value) {
            is DataState.Opened -> now
            is DataState.NotTried, is DataState.Refused -> attempt().also { current.value = it }
        }
    }

    /** Runs [work] while nothing has the data open and nothing can open it, or answers [ifOpen] when it is open. */
    suspend fun <T> whileClosed(ifOpen: T, work: suspend () -> T): T = lock.withLock {
        when (current.value) {
            is DataState.Opened -> ifOpen
            is DataState.NotTried, is DataState.Refused -> work()
        }
    }
}
