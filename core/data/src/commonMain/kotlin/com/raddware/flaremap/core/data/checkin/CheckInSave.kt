package com.raddware.flaremap.core.data.checkin

/**
 * The result of saving a sheet. A refusal the screen can explain is a result, not an error: the person has one entry
 * per illness per day (owner, 2026-12-10, "Database too").
 */
public sealed interface CheckInSave {
    /** The sheet was saved. */
    public data class Saved(val checkIn: CheckIn) : CheckInSave

    /**
     * The illness [illnessId] already has an entry on local day [localDay], in the sheet [checkInId] (not this one);
     * nothing was saved. The screen opens that sheet for editing instead.
     */
    public data class EntryTaken(val illnessId: String, val localDay: Long, val checkInId: String) : CheckInSave
}
