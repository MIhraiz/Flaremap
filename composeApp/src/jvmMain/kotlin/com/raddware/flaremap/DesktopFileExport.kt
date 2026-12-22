package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.FileExport
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.koin.core.annotation.Single
import java.awt.FileDialog
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.io.File

/**
 * Found by the common scan. Asks with the system's own save dialog, over the app's window and titled with the app's
 * name, and writes to the place chosen there (P7, S941). The dialog runs on the AWT event thread, which keeps painting
 * the window while it is open, and asks itself before a file is replaced.
 */
@Single
internal class DesktopFileExport(
    private val dispatchers: AppDispatchers,
    private val saves: ExportSaves,
    private val writer: ExportWriter,
    private val languages: LanguageSource,
) : FileExport {
    override val isAvailable: Boolean = !GraphicsEnvironment.isHeadless()

    override suspend fun save(file: ExportFile): ExportResult {
        if (!isAvailable) return ExportResult.NotAvailable
        return saves.finish(file) { asked ->
            when (val place = withContext(dispatchers.main) { askWhere(asked.name) }) {
                null -> ExportResult.Cancelled
                else -> writer.write(asked, fileTarget(Path(place.path), SystemFileSystem))
            }
        }
    }

    private fun askWhere(name: String): File? = askSavePlace(appStrings(languages.language.value).shell.appName, name)
}

/**
 * The system's save dialog over the app's window, titled [title] and filled in with [name]; the place chosen, or `null`
 * when it was closed. Runs on the AWT event thread, which keeps painting the window while it is open.
 */
internal fun askSavePlace(title: String, name: String): File? {
    val dialog = FileDialog(shownWindow() as Frame?, title, FileDialog.SAVE)
    try {
        dialog.file = name
        dialog.isVisible = true
        return chosenPlace(dialog.directory, dialog.file, extension = name.substringAfterLast('.'))
    } finally {
        dialog.dispose()
    }
}

/**
 * The file a save dialog answered with, or `null` when it was closed without one. A name typed without [extension]
 * gets it. The dialog has then asked about another name, so if that file exists, a number keeps it from being replaced.
 */
internal fun chosenPlace(directory: String?, name: String?, extension: String): File? {
    val typed = File(directory, name ?: return null)
    val numbered = generateSequence(1) { it + 1 }
        .map { number -> File(directory, if (number == 1) "$name.$extension" else "$name ($number).$extension") }
    return if (typed.extension.equals(extension, ignoreCase = true)) typed else numbered.first { !it.exists() }
}
