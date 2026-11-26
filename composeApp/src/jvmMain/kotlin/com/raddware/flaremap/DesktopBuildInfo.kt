package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import org.koin.core.annotation.Single

/**
 * Found by the common scan. The packaged launcher sets the app version as a system property; a run
 * from Gradle has none, and only such a run is a debug build (ADR 0003, ADR 0005).
 */
@Single
internal class DesktopBuildInfo : BuildInfo {
    override val appVersion: String = System.getProperty("jpackage.app-version").orEmpty()
    override val isDebug: Boolean = appVersion.isEmpty()
    override val platform: String = "Desktop"
}
