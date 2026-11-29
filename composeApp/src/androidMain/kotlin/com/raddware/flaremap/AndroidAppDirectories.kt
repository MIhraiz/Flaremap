package com.raddware.flaremap

import android.content.Context
import com.raddware.flaremap.core.common.AppDirectories
import org.koin.core.annotation.Single
import java.io.File

/**
 * Found by the common scan; the `Context` comes from `androidContext()` (ADR 0005). Both directories are in the app's
 * private files directory. [data] is created when first read; [logs] is left to the logger, so a run that writes no
 * log line creates nothing (ADR 0008).
 */
@Single
internal class AndroidAppDirectories(context: Context) : AppDirectories {
    private val files: File = context.filesDir

    override val data: String by lazy { File(files, DATA_DIRECTORY).apply { mkdirs() }.absolutePath }
    override val logs: String = File(files, LOGS_DIRECTORY).absolutePath
}
