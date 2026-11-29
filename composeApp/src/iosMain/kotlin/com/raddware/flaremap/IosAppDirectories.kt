package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import org.koin.core.annotation.Single
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.posix.S_IRWXU
import platform.posix.mkdir

/**
 * Found by the common scan. Both directories are under the app's `Library/Application Support`, which the system does
 * not create; if the system names none, its usual place under the home directory is used, so nothing throws here.
 * [data] is created when first read, owner-only, like `mkdirs` on the other platforms: a directory that
 * cannot be made shows as the database failing to open. [logs] is left to the logger, so a run that writes no log line
 * creates nothing (ADR 0008).
 */
@Single
internal class IosAppDirectories : AppDirectories {
    private val home: String by lazy {
        NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true)
            .firstOrNull() as? String ?: "${NSHomeDirectory()}/Library/Application Support"
    }

    override val data: String by lazy {
        "$home/$DATA_DIRECTORY".also { path ->
            mkdir(home, S_IRWXU.toUShort())
            mkdir(path, S_IRWXU.toUShort())
        }
    }
    override val logs: String by lazy { "$home/$LOGS_DIRECTORY" }
}
