package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import org.koin.core.annotation.Single
import java.io.File

/**
 * Found by the common scan. Both directories are under the system's per-user, local application-data directory
 * ([desktopAppHome]). [data] is created when first read; [logs] is left to the logger, so a run that writes no log
 * line creates nothing (ADR 0008).
 */
@Single
internal class DesktopAppDirectories : AppDirectories {
    private val home: File by lazy { desktopAppHome(System.getProperty("os.name").orEmpty(), System::getenv) }

    override val data: String by lazy { File(home, DATA_DIRECTORY).apply { mkdirs() }.absolutePath }
    override val logs: String by lazy { File(home, LOGS_DIRECTORY).absolutePath }
}

/**
 * The app's directory for [osName]: Windows `%LOCALAPPDATA%\Flaremap` (local, so a roaming profile does not copy
 * it), macOS `~/Library/Application Support/Flaremap`, otherwise `$XDG_DATA_HOME/flaremap` or
 * `~/.local/share/flaremap`. A missing variable falls back to the home directory.
 */
internal fun desktopAppHome(osName: String, environment: (String) -> String?): File {
    val userHome = File(System.getProperty("user.home").orEmpty())
    val os = osName.lowercase()
    return when {
        os.startsWith("windows") ->
            File(environment("LOCALAPPDATA")?.takeIf(String::isNotBlank) ?: "$userHome/AppData/Local", "Flaremap")

        os.startsWith("mac") -> File(userHome, "Library/Application Support/Flaremap")

        else -> File(environment("XDG_DATA_HOME")?.takeIf(String::isNotBlank) ?: "$userHome/.local/share", "flaremap")
    }
}
