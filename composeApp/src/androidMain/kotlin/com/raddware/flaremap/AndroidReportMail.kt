package com.raddware.flaremap

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.MailFile
import com.raddware.flaremap.core.platform.MailResult
import com.raddware.flaremap.core.platform.ReportMail
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import java.io.File
import java.io.IOException

/**
 * Found by the common scan. The report file is written to the cache's report folder and offered through
 * [ReportProvider]; the draft is a send intent whose selector is a `mailto:` link, so only mail apps answer it. With
 * none, starting it throws [ActivityNotFoundException], which is the answer "no mail app": asking first would need a
 * `<queries>` entry since Android 11. One file is kept, and the next report or [clear] replaces it.
 */
@Single
internal class AndroidReportMail(private val context: Context, private val dispatchers: AppDispatchers) : ReportMail {
    private val folder = File(context.cacheDir, REPORTS_FOLDER)

    override val canShare: Boolean = true

    override suspend fun open(draft: MailDraft): MailResult {
        val document = draft.attachment?.let { written(it) ?: return MailResult.NotSaved }
        val intent = sendIntent(document).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(draft.to))
            putExtra(Intent.EXTRA_SUBJECT, draft.subject)
            putExtra(Intent.EXTRA_TEXT, draft.body)
            selector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        }
        return started(intent)
    }

    override suspend fun share(file: MailFile): MailResult {
        val document = written(file) ?: return MailResult.NotSaved
        return started(Intent.createChooser(sendIntent(document), null))
    }

    override suspend fun clear(): Boolean = withContext(dispatchers.io) {
        folder.listFiles().orEmpty().map { it.delete() }.all { it }
    }

    /** The file's address in [ReportProvider], once it is the only file in the folder. */
    private suspend fun written(file: MailFile): Uri? = withContext(dispatchers.io) {
        folder.mkdirs()
        folder.listFiles()?.forEach { it.delete() }
        val target = File(folder, file.name)
        try {
            target.writeText(file.text)
            Uri.Builder().scheme("content").authority(context.packageName + REPORTS_AUTHORITY_SUFFIX)
                .appendPath(target.name).build()
        } catch (_: IOException) {
            target.delete()
            null
        }
    }

    private fun sendIntent(document: Uri?): Intent = Intent(Intent.ACTION_SEND).apply {
        type = TEXT_TYPE
        if (document != null) {
            putExtra(Intent.EXTRA_STREAM, document)
            clipData = ClipData.newRawUri(null, document)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private suspend fun started(intent: Intent): MailResult = withContext(dispatchers.main) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            MailResult.Opened
        } catch (_: ActivityNotFoundException) {
            MailResult.NoMailApp
        }
    }
}
