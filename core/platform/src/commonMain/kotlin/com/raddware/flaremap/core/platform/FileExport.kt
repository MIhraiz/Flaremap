package com.raddware.flaremap.core.platform

/**
 * Saves files the app made to a place the user chooses (SPEC I3). Implemented per platform in `:composeApp`
 * (KMP-02); where the platform cannot, [isAvailable] is false and [save] answers [ExportResult.NotAvailable]
 * (ARCH-02). What the export holds is plan question Q21; this shape does not depend on it.
 */
public interface FileExport {
    /** Whether this platform can save files for the user; it does not change while the app runs. */
    public val isAvailable: Boolean

    /** Lets the user choose where [files] go, writes them there and waits for the user. */
    public suspend fun save(files: List<ExportFile>): ExportResult
}

/**
 * One file to save.
 *
 * @param name the file name offered to the user, with its extension.
 * @param mimeType such as `application/json` or `text/csv`.
 */
public class ExportFile(public val name: String, public val mimeType: String, public val content: ByteArray)

public sealed interface ExportResult {
    /** Every file was written. */
    public data object Saved : ExportResult

    /** The user closed the dialog without choosing a place. */
    public data object Cancelled : ExportResult

    /** A file could not be written. */
    public data object NotSaved : ExportResult

    /** The platform cannot save files for the user (ARCH-02). */
    public data object NotAvailable : ExportResult
}
