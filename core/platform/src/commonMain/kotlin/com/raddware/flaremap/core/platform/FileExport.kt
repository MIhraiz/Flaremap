package com.raddware.flaremap.core.platform

/**
 * Saves a file the app made to a place the user chooses (SPEC I3). Implemented per platform in `:composeApp`
 * (KMP-02); where the platform cannot, [isAvailable] is false and [save] answers [ExportResult.NotAvailable]
 * (ARCH-02).
 */
public interface FileExport {
    /** Whether this platform can save a file for the user; it does not change while the app runs. */
    public val isAvailable: Boolean

    /**
     * Lets the user choose where [file] goes in the system's own dialog and writes it there. Whether a file already
     * there is asked about is up to that dialog; some Linux systems may not ask. Once asked it runs to its end, also
     * when the caller leaves (MVI-11). What was written of a file that failed is removed where the system lets it; a
     * part that stays, also when the app is ended while it writes, is no ZIP that opens.
     */
    public suspend fun save(file: ExportFile): ExportResult
}

/**
 * One file to save.
 *
 * @param name the file name offered to the user, with its extension.
 * @param writeTo hands the file's bytes, in order and in pieces, to the function it is given. It is called off the
 *   main thread, and again from the start when the file is saved again after a failure.
 */
public class ExportFile(public val name: String, public val writeTo: (write: (ByteArray) -> Unit) -> Unit)

public sealed interface ExportResult {
    /** The file was written whole. */
    public data object Saved : ExportResult

    /** The user closed the dialog without choosing a place. */
    public data object Cancelled : ExportResult

    /** The file could not be written whole. What there was of it is removed if that is possible. */
    public data object NotSaved : ExportResult

    /** The platform cannot save a file for the user (ARCH-02). */
    public data object NotAvailable : ExportResult
}
