package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.MailFile
import com.raddware.flaremap.core.platform.MailResult
import com.raddware.flaremap.core.platform.ReportMail
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.writeString
import org.koin.core.annotation.Single
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfFile
import platform.MessageUI.MFMailComposeResult
import platform.MessageUI.MFMailComposeViewController
import platform.MessageUI.MFMailComposeViewControllerDelegateProtocol
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController
import platform.darwin.NSObject

/** The folder in the app's temporary folder that holds the one report file. */
private const val REPORTS_FOLDER = "reports"

/**
 * Found by the common scan. The system's mail composer, with the report attached, where the device can send mail;
 * otherwise "no mail app", and the share sheet takes the file (S524). The file is written to the temporary folder
 * first, because both read it from there; the next report or [clear] replaces it. A screen UIKit did not show took
 * nothing, so it is "no mail app" too. Compiled only (no Mac here).
 */
@Single
internal class IosReportMail(private val dispatchers: AppDispatchers) : ReportMail {
    private val folder = Path(NSTemporaryDirectory(), REPORTS_FOLDER)

    /** UIKit keeps no hold of the composer's delegate, so it is held here while the composer is open. */
    private var answers: MailAnswers? = null

    override val canShare: Boolean = true

    override suspend fun open(draft: MailDraft): MailResult {
        val file = draft.attachment?.let { written(it) ?: return MailResult.NotSaved }
        return withContext(dispatchers.main) {
            val shown = topViewController()
            if (!MFMailComposeViewController.canSendMail() || shown == null) return@withContext MailResult.NoMailApp
            val composer = MFMailComposeViewController()
            composer.setToRecipients(listOf(draft.to))
            composer.setSubject(draft.subject)
            composer.setMessageBody(draft.body, isHTML = false)
            if (file != null) {
                val data = NSData.dataWithContentsOfFile(file.toString()) ?: return@withContext MailResult.NotSaved
                composer.addAttachmentData(data, mimeType = "text/plain", fileName = file.name)
            }
            val delegate = MailAnswers { answers = null }
            answers = delegate
            composer.mailComposeDelegate = delegate
            shown.presentViewController(composer, animated = true, completion = null)
            // UIKit refuses without a word, as for the export's picker: then nothing took the draft.
            if (composer.presentingViewController == null) {
                answers = null
                MailResult.NoMailApp
            } else {
                MailResult.Opened
            }
        }
    }

    override suspend fun share(file: MailFile): MailResult {
        val path = written(file) ?: return MailResult.NotSaved
        return withContext(dispatchers.main) {
            val shown = topViewController() ?: return@withContext MailResult.NoMailApp
            val sheet = UIActivityViewController(listOf(NSURL.fileURLWithPath(path.toString())), null)
            // On an iPad the sheet is a popover and needs a place to point at.
            sheet.popoverPresentationController?.sourceView = shown.view
            shown.presentViewController(sheet, animated = true, completion = null)
            if (sheet.presentingViewController == null) MailResult.NoMailApp else MailResult.Opened
        }
    }

    override suspend fun clear(): Boolean = withContext(dispatchers.io) {
        try {
            removeAll()
            true
        } catch (_: IOException) {
            false
        }
    }

    private suspend fun written(file: MailFile): Path? = withContext(dispatchers.io) {
        val path = Path(folder, file.name)
        try {
            removeAll()
            SystemFileSystem.createDirectories(folder)
            SystemFileSystem.sink(path).buffered().use { it.writeString(file.text) }
            path
        } catch (_: IOException) {
            SystemFileSystem.delete(path, mustExist = false)
            null
        }
    }

    private fun removeAll() {
        if (!SystemFileSystem.exists(folder)) return
        SystemFileSystem.list(folder).forEach { SystemFileSystem.delete(it, mustExist = false) }
    }
}

/** Closes the composer once the user sent, saved or cancelled the draft, then lets go of itself. */
private class MailAnswers(private val ended: () -> Unit) :
    NSObject(),
    MFMailComposeViewControllerDelegateProtocol {
    override fun mailComposeController(
        controller: MFMailComposeViewController,
        didFinishWithResult: MFMailComposeResult,
        error: NSError?,
    ) {
        controller.dismissViewControllerAnimated(true, completion = null)
        ended()
    }
}
