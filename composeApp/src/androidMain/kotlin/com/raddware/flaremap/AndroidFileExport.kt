package com.raddware.flaremap

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.os.Bundle
import android.os.OperationCanceledException
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.FileExport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.asSink
import org.koin.core.annotation.Single
import java.io.OutputStream

/** The name the dialog's answer is kept under while the activity is made again. */
private const val ANSWER_KEY = "com.raddware.flaremap.export"

/** The one type an export has; the dialog is registered before a file is known. */
private const val ZIP_TYPE = "application/zip"

private const val END_OF_STREAM = -1

/**
 * Found by the common scan and made when Koin starts, so it follows activities from the first one. Asks with the
 * system's "save as" screen (`ACTION_CREATE_DOCUMENT`), which needs no permission: the user picks the folder, and the
 * app may write that one document (P7, S941). Each activity is registered for the answer as it is made, so the answer
 * also arrives when the activity was made again under the dialog.
 */
@Single(createdAtStart = true)
internal class AndroidFileExport(
    private val context: Context,
    private val dispatchers: AppDispatchers,
    private val applicationScope: ApplicationScope,
    private val writer: ExportWriter,
) : FileExport {
    // The system ended the app under the dialog, so the new, still empty document belongs to no export any more.
    private val question = DocumentQuestion<Activity, Uri>(
        unclaimed = { document -> writer.removeLater { target(document).discard() } },
    )

    override val isAvailable: Boolean = context.followActivities(
        object : ActivityLifecycleAdapter() {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                if (activity !is ComponentActivity) return
                val launcher = activity.activityResultRegistry
                    .register(ANSWER_KEY, CreateDocument(ZIP_TYPE), question::answered)
                question.dialogMade(activity) { name ->
                    try {
                        launcher.launch(name)
                        true
                    } catch (_: ActivityNotFoundException) {
                        false
                    }
                }
            }

            override fun onActivityDestroyed(activity: Activity) =
                question.dialogGone(activity, forGood = activity.isFinishing)
        },
    )

    override suspend fun save(file: ExportFile): ExportResult = applicationScope.finish {
        when (val answer = withContext(dispatchers.main) { question.ask(file.name) }) {
            is DocumentAnswer.Chosen -> writer.write(file, target(answer.document))
            DocumentAnswer.Closed -> ExportResult.Cancelled
            DocumentAnswer.NoDialog -> ExportResult.NotAvailable
        }
    }

    private fun target(document: Uri) = documentTarget(
        // "wt" also empties a file the user agreed to replace.
        openStream = { context.contentResolver.openOutputStream(document, "wt") },
        isEmpty = { context.contentResolver.openInputStream(document)?.use { it.read() == END_OF_STREAM } ?: false },
        delete = { DocumentsContract.deleteDocument(context.contentResolver, document) },
    )
}

/**
 * The document the user chose, as the calls to its provider: [openStream], which may give none, [isEmpty], and
 * [delete], which says whether it did. What a provider is known to throw beside an [IOException] becomes one, so a
 * refusal is a failed write and not a crash. The document has its name from the start, so there is nothing to finish.
 */
internal fun documentTarget(
    openStream: () -> OutputStream?,
    isEmpty: () -> Boolean,
    delete: () -> Boolean,
): ExportTarget {
    var opened = false
    return ExportTarget(
        open = {
            val stream = asking(openStream) ?: throw IOException("the provider gave no stream")
            opened = true
            stream.asSink()
        },
        finish = {},
        // Before it was opened, a document that holds something is the user's older file, which stays.
        discard = {
            if ((opened || asking(isEmpty)) && !asking(delete)) {
                throw IOException("the provider did not delete the document")
            }
        },
    )
}

/**
 * The types that a provider's failure arrives as from its own process: those that `DatabaseUtils` and `Parcel` write
 * and make again, without the null pointer, which KT-08 lets nobody catch.
 */
private fun <T> asking(call: () -> T): T = try {
    call()
} catch (cancelled: CancellationException) {
    // The coroutine's own is an `IllegalStateException` too, and no answer of the provider.
    throw cancelled
} catch (refused: SecurityException) {
    throw IOException(refused)
} catch (unknown: IllegalArgumentException) {
    throw IOException(unknown)
} catch (unsupported: UnsupportedOperationException) {
    throw IOException(unsupported)
} catch (broken: IllegalStateException) {
    throw IOException(broken)
} catch (database: SQLiteException) {
    throw IOException(database)
} catch (givenUp: OperationCanceledException) {
    throw IOException(givenUp)
}
