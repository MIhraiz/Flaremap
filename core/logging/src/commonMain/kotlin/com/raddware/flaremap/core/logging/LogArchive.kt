package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.Outcome

/** The local log, for Settings to show and clear. */
public interface LogArchive {
    /** Every log file, oldest line first; an empty string when there is none. */
    public suspend fun read(): Outcome<String>

    /** Empties every log file. */
    public suspend fun clear(): Outcome<Unit>
}
