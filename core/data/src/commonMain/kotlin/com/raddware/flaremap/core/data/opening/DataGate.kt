package com.raddware.flaremap.core.data.opening

import kotlinx.coroutines.flow.StateFlow

/** The gate that keeps the app's own database shut until the data is open (ADR 0015, decision 1). */
public interface DataGate {
    /**
     * How many times something asked for the database before the data was open. It stays 0: a test of the app's start
     * reads it to find a reader that does not wait.
     */
    public val refusedOpens: StateFlow<Int>
}
