package com.raddware.flaremap

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

/** The folder, in the app's cache folder, that holds the one report file a mail app may read (ADR 0008). */
internal const val REPORTS_FOLDER: String = "reports"

/** The provider's authority after the package name, as `androidApp`'s manifest declares it. */
internal const val REPORTS_AUTHORITY_SUFFIX: String = ".reports"

/**
 * The file a request names, or `null`: only a file that exists directly in [folder], named by one path segment, and
 * only to read. A name that leads out of the folder (`..`, a link) is refused, because its canonical path is elsewhere.
 */
internal fun reportFileOf(folder: File, segments: List<String>, mode: String): File? {
    if (mode != "r" || segments.size != 1) return null
    val file = File(folder, segments.single()).canonicalFile
    return file.takeIf { it.parentFile == folder.canonicalFile && it.isFile }
}

/**
 * Lets the mail app the user picks read the report file, and nothing else (ADR 0008, amended 2026-12-22). Declared in
 * `androidApp`'s manifest as not exported, with read access granted per intent and for the report's own path only. It
 * opens read-only, answers a query with the name and size alone, and refuses every change.
 */
internal class ReportProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val file = fileOf(uri, mode) ?: throw FileNotFoundException("No report to read")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val file = fileOf(uri, mode = "r") ?: return null
        return MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE))
            .apply { addRow(arrayOf<Any>(file.name, file.length())) }
    }

    override fun getType(uri: Uri): String? = fileOf(uri, mode = "r")?.let { TEXT_TYPE }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        0

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    private fun fileOf(uri: Uri, mode: String): File? {
        val cache = context?.cacheDir ?: return null
        return reportFileOf(File(cache, REPORTS_FOLDER), uri.pathSegments, mode)
    }
}

/** The report's type. */
internal const val TEXT_TYPE: String = "text/plain"
