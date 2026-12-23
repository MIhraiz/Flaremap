package com.raddware.flaremap.core.data.opening

/** Why the data could not be opened (ADR 0015); each has its own message and actions on the start error. */
public enum class StorageCause {
    /** The file is not a database, or parts of it are broken. */
    Damaged,

    /** The file was written by a newer version of the app. */
    NewerVersion,

    /** The device has no free space left. */
    NoSpace,

    /** Another program holds the file. */
    InUse,

    /**
     * SQLite itself, a native library, does not load on this device. The files were not looked at: the data in them may
     * be whole, so nothing that deletes it may be offered for this.
     */
    LibraryNotLoaded,

    /**
     * A delete that "Start fresh" began has not finished: a file could not be deleted. What is left is not the data any
     * more, so it is never opened or copied, and each attempt to open first tries to finish the delete (S1193).
     */
    ResetPending,

    /** Everything else. */
    NotKnown,
}

/** How the bundled driver begins every message; the rest is there only when SQLite gave a text. */
private val RESULT_CODE = Regex("""^Error code: (\d+)""")

/** The low byte of a result code is its primary code; the driver turns the extended ones on. */
private const val PRIMARY_CODE = 0xFF

private const val BUSY = 5
private const val CORRUPT = 11
private const val FULL = 13
private const val NOT_A_DATABASE = 26

/**
 * The cause that the raw [message] of a `SQLiteException` names. The exception has nothing but this text, so
 * `StorageCauseTest` pins it to what the driver really throws. [StorageCause.NewerVersion],
 * [StorageCause.LibraryNotLoaded] and [StorageCause.ResetPending] never come from here.
 */
internal fun storageCause(message: String?): StorageCause {
    val code = message?.let(RESULT_CODE::find)?.groupValues?.last()?.toIntOrNull()
    return when (code?.and(PRIMARY_CODE)) {
        CORRUPT, NOT_A_DATABASE -> StorageCause.Damaged
        FULL -> StorageCause.NoSpace
        BUSY -> StorageCause.InUse
        else -> StorageCause.NotKnown
    }
}
