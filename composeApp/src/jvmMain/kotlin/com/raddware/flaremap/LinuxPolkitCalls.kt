package com.raddware.flaremap

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.future.await
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * The real calls of [LinuxUnlocker]: programs looked up only in [folders], never on `PATH`, this process read from
 * `/proc`, and child processes with no input and their output discarded, so neither can block on a full pipe.
 */
internal class LinuxPolkitCalls(private val folders: List<Path> = SYSTEM_PROGRAM_FOLDERS) : PolkitSeam {
    override fun program(name: String): String? = folders
        .map { folder -> folder.resolve(name) }
        .firstOrNull { path -> Files.isRegularFile(path) && Files.isExecutable(path) }
        ?.toString()

    override fun subject(): PolkitSubject? {
        val pid = ProcessHandle.current().pid()
        val startTime = procStartTime(Files.readString(procFile(pid, "stat")))
        val uid = procRealUid(Files.readString(procFile(pid, "status")))
        return if (startTime == null || uid == null) null else PolkitSubject(pid, startTime, uid)
    }

    override suspend fun run(command: List<String>): Int {
        val process = ProcessBuilder(command)
            .redirectInput(ProcessBuilder.Redirect.from(File(NULL_DEVICE)))
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
        try {
            return process.onExit().await().exitValue()
        } finally {
            if (process.isAlive) {
                process.destroy()
                withContext(NonCancellable) { process.onExit().await() }
            }
        }
    }

    private fun procFile(pid: Long, name: String): Path = Paths.get("/proc", pid.toString(), name)

    private companion object {
        const val NULL_DEVICE = "/dev/null"
    }
}

/**
 * The root-owned system folders `pkcheck` and `pkaction` are taken from, in order (S832). `PATH` is never read: a
 * folder the user can write, such as `~/.local/bin`, comes first on it on some distributions, and a program there
 * that exits with 0 would unlock with no prompt.
 */
internal val SYSTEM_PROGRAM_FOLDERS: List<Path> = listOf(Paths.get("/usr/bin"), Paths.get("/bin"))
