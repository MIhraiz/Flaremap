package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import org.koin.core.annotation.Single

/**
 * Found by the common scan. The packaged launcher sets the app version as a system property. Only the Gradle run and
 * hot run tasks set `flaremap.debug` to `true` (`flaremap.desktopApp`), so any other launch is a release build
 * (plan section 0, item 8; ADR 0003, ADR 0005).
 */
@Single
internal class DesktopBuildInfo : BuildInfo {
    override val appVersion: String = System.getProperty("jpackage.app-version").orEmpty()
    override val isDebug: Boolean = System.getProperty("flaremap.debug") == "true"
    override val platform: String = "Desktop"

    /** The packaged desktop app has no build number of its own. */
    override val buildNumber: String = ""
    override val systemVersion: String =
        listOf("os.name", "os.version").joinToString(" ") { System.getProperty(it).orEmpty() }.trim()
}
