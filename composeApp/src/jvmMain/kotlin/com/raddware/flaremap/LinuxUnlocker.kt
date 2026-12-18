package com.raddware.flaremap

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult

/** The polkit action the `.deb` installs (`desktopApp/packaging/linux/com.raddware.flaremap.policy`). */
internal const val POLKIT_ACTION = "com.raddware.flaremap.unlock"

/** `pkcheck(1)` exit codes: authorized, not authorized, the dialog dismissed. */
internal object PkcheckExit {
    const val AUTHORIZED = 0
    const val NOT_AUTHORIZED = 1
    const val DISMISSED = 3
}

/**
 * The process polkit is asked about, in `pkcheck --process`'s `pid,pid-start-time,uid` form, which its manual asks new
 * code to use: the start time is field 22 of `/proc/<pid>/stat`, in clock ticks since boot, and the uid the real one.
 */
internal data class PolkitSubject(val pid: Long, val startTime: String, val uid: String) {
    fun argument(): String = "$pid,$startTime,$uid"
}

/** The raw calls of [LinuxUnlocker]: programs in the system folders, `/proc` and a child process. */
internal interface PolkitSeam {
    /** The absolute path of the program [name] in the system folders, never on `PATH` (S832), or null. */
    fun program(name: String): String?

    /** This process as polkit names it, or null when `/proc` does not say. */
    fun subject(): PolkitSubject?

    /**
     * Runs [command] as a child process and waits for its exit code. A cancelled caller destroys the child and
     * returns once it has exited.
     */
    suspend fun run(command: List<String>): Int
}

/**
 * Linux (ADR 0013): polkit, asked through `pkcheck` about the app's own process with user interaction allowed, so the
 * session's own agent asks for the account's password with the policy file's fixed message (S782). The action exists
 * only where the `.deb` installed its policy file, so a development run or any other install has no lock:
 * [availability] is [LockAvailability.Available] only when `pkcheck` and `pkaction` are found in `/usr/bin` or
 * `/bin` and `pkaction` knows the action. "No credential" is never answered: polkit cannot tell an account with no
 * password beforehand.
 */
internal class LinuxUnlocker(private val seam: PolkitSeam) : DesktopUnlocker {
    override suspend fun availability(): LockAvailability =
        if (pkcheck() != null) LockAvailability.Available else LockAvailability.NotAvailable

    override suspend fun unlock(reason: String, window: Long): UnlockResult {
        val pkcheck = pkcheck()
        val subject = pkcheck?.let { seam.subject() }
        return if (pkcheck == null || subject == null) {
            UnlockResult.NotAvailable
        } else {
            pkcheckResultOf(seam.run(pkcheckCommand(pkcheck, subject)))
        }
    }

    /** `pkcheck`'s path when it and the installed action are there, else null. */
    private suspend fun pkcheck(): String? {
        val pkcheck = seam.program("pkcheck")
        val pkaction = seam.program("pkaction")
        val installed = pkcheck != null && pkaction != null &&
            seam.run(listOf(pkaction, "--action-id", POLKIT_ACTION)) == 0
        return pkcheck.takeIf { installed }
    }
}

/** `pkcheck --action-id ... --process pid,start-time,uid --allow-user-interaction`, with no `--detail` (ADR 0013). */
internal fun pkcheckCommand(pkcheck: String, subject: PolkitSubject): List<String> = listOf(
    pkcheck,
    "--action-id",
    POLKIT_ACTION,
    "--process",
    subject.argument(),
    "--allow-user-interaction",
)

/**
 * `pkcheck`'s exit code (ADR 0013, "Failure mapping"): authorized unlocks; dismissed, or not authorized (a failed
 * attempt, S783), is cancelled; no agent (2), malformed options (126), an error (127) and anything else are not
 * available.
 */
internal fun pkcheckResultOf(exitCode: Int): UnlockResult = when (exitCode) {
    PkcheckExit.AUTHORIZED -> UnlockResult.Unlocked
    PkcheckExit.NOT_AUTHORIZED, PkcheckExit.DISMISSED -> UnlockResult.Cancelled
    else -> UnlockResult.NotAvailable
}

/**
 * Field 22, `starttime`, of a `/proc/<pid>/stat` line, or null. The second field is the command name in parentheses,
 * which can hold spaces and parentheses, so the fields are counted after the last `)`, as polkit does: the first
 * after it is field 3.
 */
internal fun procStartTime(stat: String): String? {
    val afterName = stat.substringAfterLast(')', missingDelimiterValue = "")
    val fields = afterName.trim().split(' ').filter(String::isNotEmpty)
    return fields.getOrNull(STARTTIME_FIELD - FIRST_FIELD_AFTER_NAME)?.takeIf { field -> field.all(Char::isDigit) }
}

/** The real uid, the first number of the `Uid:` line of `/proc/<pid>/status`, or null. */
internal fun procRealUid(status: String): String? = status.lineSequence()
    .firstOrNull { line -> line.startsWith("Uid:") }
    ?.removePrefix("Uid:")
    ?.trim()
    ?.split('\t', ' ')
    ?.firstOrNull()
    ?.takeIf { uid -> uid.isNotEmpty() && uid.all(Char::isDigit) }

private const val STARTTIME_FIELD = 22
private const val FIRST_FIELD_AFTER_NAME = 3
