package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.AppDirectories
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/**
 * The definitions of this module. `AppDirectories`, `BuildInfo` and [ThrowableFrames] are implemented in `:composeApp`,
 * which lists this module from C15; until then the graph is checked only by this module's test application.
 * [CrashIssueLink] is not a definition: its repository is not decided yet (D10).
 */
@Module
@ComponentScan
public class LoggingModule {
    @Single
    internal fun logFiles(directories: AppDirectories): LogFiles = LogFiles(Path(directories.logs), SystemFileSystem)
}
