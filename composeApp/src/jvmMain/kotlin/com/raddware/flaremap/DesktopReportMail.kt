package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.MailFile
import com.raddware.flaremap.core.platform.MailResult
import com.raddware.flaremap.core.platform.ReportMail
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.writeString
import org.koin.core.annotation.Single
import java.awt.Desktop
import java.awt.GraphicsEnvironment
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.URLEncoder

/** The save dialog for a report file: the place chosen, or `null` when it was closed. Called on the main thread. */
internal fun interface ReportSaveDialog {
    fun ask(name: String): File?
}

/** The system's mail handler: whether it took [address], a `mailto:` link. */
internal fun interface MailHandler {
    fun open(address: URI): Boolean
}

/** What the desktop's report mail logs: never a path, which can hold the user's name (SEC-01). */
internal enum class ReportMailEvent : LogEvent {
    /** What there was of a report file beside the chosen place could not be removed. */
    PartNotRemoved,
}

/** Found by the common scan: the system's save dialog, titled with the app's name. */
@Single
internal class DesktopReportSaveDialog(private val languages: LanguageSource) : ReportSaveDialog {
    override fun ask(name: String): File? {
        if (GraphicsEnvironment.isHeadless()) return null
        return askSavePlace(appStrings(languages.language.value).shell.appName, name)
    }
}

/** Found by the common scan: the desktop's mail handler, when the system has one. */
@Single
internal class DesktopMailHandler : MailHandler {
    override fun open(address: URI): Boolean {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) return false
        return try {
            Desktop.getDesktop().mail(address)
            true
        } catch (_: IOException) {
            false
        }
    }
}

/**
 * Found by the common scan. A `mailto:` link carries no file, so the report file goes through the save dialog first,
 * and the email asks for it by its name, never by its folder, which can hold the user's name (owner, 2026-12-22).
 * Closing the dialog opens no email. The file is written beside the place and moved there when it is complete, as an
 * export is, so a file the user chose to replace stays if the writing fails. There is no share sheet, and no file is
 * left behind for a mail app.
 */
@Single
internal class DesktopReportMail(
    private val dispatchers: AppDispatchers,
    private val dialog: ReportSaveDialog,
    private val handler: MailHandler,
    private val logger: AppLogger,
) : ReportMail {
    override val canShare: Boolean = false

    override suspend fun open(draft: MailDraft): MailResult {
        val file = draft.attachment
        val notSaved = file?.let { notSaved(it) }
        if (notSaved != null) return notSaved
        val opened = withContext(dispatchers.io) { handler.open(mailto(draft.to, draft.subject, draft.body)) }
        return if (opened) MailResult.Opened else MailResult.NoMailApp
    }

    override suspend fun share(file: MailFile): MailResult = MailResult.NoMailApp

    /** Why [file] was not saved where the user chose, or `null` once it is. */
    private suspend fun notSaved(file: MailFile): MailResult? {
        val place = withContext(dispatchers.main) { dialog.ask(file.name) } ?: return MailResult.Cancelled
        return if (withContext(dispatchers.io) { written(place, file.text) }) null else MailResult.NotSaved
    }

    override suspend fun clear(): Boolean = true

    private fun written(place: File, text: String): Boolean {
        val target = fileTarget(Path(place.path), SystemFileSystem)
        return try {
            target.open().buffered().use { it.writeString(text) }
            target.finish()
            true
        } catch (_: IOException) {
            discard(target)
            false
        }
    }

    /** Removes what there is of the file beside the place; a failure is logged and changes no answer. */
    private fun discard(target: ExportTarget) {
        try {
            target.discard()
        } catch (_: IOException) {
            logger.warn(LogTag.App, ReportMailEvent.PartNotRemoved)
        }
    }
}

/** A `mailto:` link; spaces are `%20`, as mail apps read them, not `+`. */
internal fun mailto(to: String, subject: String, body: String): URI {
    fun encoded(text: String) = URLEncoder.encode(text, Charsets.UTF_8).replace("+", "%20")
    return URI("mailto:$to?subject=${encoded(subject)}&body=${encoded(body)}")
}
