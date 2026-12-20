package com.raddware.flaremap.core.platform

/**
 * Says where what the user logs is kept, for "What is stored" (SPEC I3). Implemented per platform in `:composeApp`
 * (KMP-02), so the text follows [place] rather than a platform check (owner, 16-b7).
 */
public interface DataLocation {
    /** Where the data is; it does not change while the app runs. */
    public val place: DataPlace
}

public enum class DataPlace {
    /** On the phone, and in no cloud backup. */
    PhoneOnly,

    /** On the phone, and in the backups of it that the user makes, in the cloud or on a computer. */
    PhoneAndItsBackups,

    /** On the computer, and in the backups of it that the user makes (owner, 2026-12-20). */
    ComputerAndItsBackups,
}
