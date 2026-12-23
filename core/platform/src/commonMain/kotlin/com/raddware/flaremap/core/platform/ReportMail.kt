package com.raddware.flaremap.core.platform

/** An email draft the user checks and sends themselves (ADR 0008, amended 2026-12-22). */
public data class MailDraft(
    public val to: String,
    public val subject: String,
    public val body: String,
    public val attachment: MailFile?,
)

/** A text file to attach to a [MailDraft], or to share, named [name]. */
public data class MailFile(public val name: String, public val text: String)

/** How opening a draft or sharing a file ended. */
public sealed interface MailResult {
    /** A mail app has the draft, or the share sheet opened; whether anything went on from there is not known. */
    public data object Opened : MailResult

    /**
     * The user sent or saved the draft, or chose where the shared file goes, as the platform reports it (the iPhone's
     * composer and share sheet).
     */
    public data object Sent : MailResult

    /** Nothing on the device takes it (ARCH-02). On the desktop the file was saved first. */
    public data object NoMailApp : MailResult

    /** The attachment could not be written. */
    public data object NotSaved : MailResult

    /**
     * Nothing went: the user closed the save dialog, so no email opened (the desktop), or closed the composer or the
     * share sheet without sending (the iPhone).
     */
    public data object Cancelled : MailResult
}

/**
 * Opens an email draft with its file attached, and shares the file where the platform has a share sheet. Implemented
 * per platform in `:composeApp`: an Android intent over the app's own provider, the iOS mail composer, and on the
 * desktop the save dialog followed by the mail handler (owner, 2026-12-22). Nothing is sent by the app.
 */
public interface ReportMail {
    /** Whether [share] is offered: the phones have a share sheet, the desktop has none. */
    public val canShare: Boolean

    /** Opens [draft]; never throws. */
    public suspend fun open(draft: MailDraft): MailResult

    /** Opens the system share sheet with [file] (S524); [MailResult.NoMailApp] where nothing takes it. */
    public suspend fun share(file: MailFile): MailResult

    /**
     * Removes the file the last draft or share left for a mail app to read, so "Delete log" leaves no copy behind;
     * whether none is left. Never throws.
     */
    public suspend fun clear(): Boolean
}
