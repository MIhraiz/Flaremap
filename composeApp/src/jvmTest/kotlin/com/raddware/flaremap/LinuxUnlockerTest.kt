package com.raddware.flaremap

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Linux's polkit unlock: the command line, the exit codes and `/proc` (ADR 0013, "Linux"; TEST-01). */
class LinuxUnlockerTest {
    private class FakeSeam(
        val programs: Map<String, String> = mapOf("pkcheck" to PKCHECK, "pkaction" to PKACTION),
        var actionInstalled: Boolean = true,
        var pkcheckExit: Int = PkcheckExit.AUTHORIZED,
        var subject: PolkitSubject? = SUBJECT,
    ) : PolkitSeam {
        val runs = mutableListOf<List<String>>()

        override fun program(name: String): String? = programs[name]

        override fun subject(): PolkitSubject? = subject

        override suspend fun run(command: List<String>): Int {
            runs += command
            return when (command.first()) {
                PKACTION -> if (actionInstalled) 0 else 1
                else -> pkcheckExit
            }
        }
    }

    @Test
    fun availableOnlyWhereThePolicyIsInstalled() = runTest {
        assertEquals(LockAvailability.Available, LinuxUnlocker(FakeSeam()).availability())
        assertEquals(
            LockAvailability.NotAvailable,
            LinuxUnlocker(FakeSeam(actionInstalled = false)).availability(),
        )
        assertEquals(
            LockAvailability.NotAvailable,
            LinuxUnlocker(FakeSeam(programs = mapOf("pkaction" to PKACTION))).availability(),
        )
        assertEquals(
            LockAvailability.NotAvailable,
            LinuxUnlocker(FakeSeam(programs = mapOf("pkcheck" to PKCHECK))).availability(),
        )
    }

    @Test
    fun theActionIsAskedForByItsIdAlone() = runTest {
        val seam = FakeSeam()

        LinuxUnlocker(seam).availability()

        assertEquals(listOf(listOf(PKACTION, "--action-id", "com.raddware.flaremap.unlock")), seam.runs)
    }

    @Test
    fun theUnlockAsksAboutThisProcessWithInteractionAndNoDetails() = runTest {
        val seam = FakeSeam()

        assertEquals(UnlockResult.Unlocked, LinuxUnlocker(seam).unlock("reason", 0))
        assertEquals(
            listOf(
                PKCHECK,
                "--action-id",
                "com.raddware.flaremap.unlock",
                "--process",
                "4321,987654,1000",
                "--allow-user-interaction",
            ),
            seam.runs.last(),
        )
        assertTrue(seam.runs.none { command -> "--detail" in command || "reason" in command })
    }

    @Test
    fun exitCodesMapAsTheAdrSays() = runTest {
        val expected = mapOf(
            0 to UnlockResult.Unlocked,
            1 to UnlockResult.Cancelled,
            3 to UnlockResult.Cancelled,
            2 to UnlockResult.NotAvailable,
            126 to UnlockResult.NotAvailable,
            127 to UnlockResult.NotAvailable,
            42 to UnlockResult.NotAvailable,
        )
        expected.forEach { (exit, result) ->
            assertEquals(result, LinuxUnlocker(FakeSeam(pkcheckExit = exit)).unlock("reason", 0), "exit $exit")
        }
    }

    @Test
    fun withNoActionOrNoSubjectNothingIsAsked() = runTest {
        val notInstalled = FakeSeam(actionInstalled = false)
        assertEquals(UnlockResult.NotAvailable, LinuxUnlocker(notInstalled).unlock("reason", 0))
        assertTrue(notInstalled.runs.none { it.first() == PKCHECK })

        val noSubject = FakeSeam(subject = null)
        assertEquals(UnlockResult.NotAvailable, LinuxUnlocker(noSubject).unlock("reason", 0))
        assertTrue(noSubject.runs.none { it.first() == PKCHECK })
    }

    @Test
    fun theStartTimeIsField22CountedAfterTheLastParenthesis() {
        val fields = (3..52).joinToString(" ") { field -> if (field == 22) "987654" else "$field" }

        assertEquals("987654", procStartTime("4321 (java) $fields"))
        assertEquals("987654", procStartTime("4321 (a) b (c)) $fields"))
        assertNull(procStartTime("4321 (java) S 1 2"))
        assertNull(procStartTime("no name here"))
    }

    @Test
    fun theUidIsTheRealOneOfTheUidLine() {
        val status = "Name:\tjava\nUmask:\t0022\nUid:\t1000\t1001\t1002\t1003\nGid:\t100\t100\t100\t100\n"

        assertEquals("1000", procRealUid(status))
        assertNull(procRealUid("Name:\tjava\n"))
    }

    private companion object {
        const val PKCHECK = "/usr/bin/pkcheck"
        const val PKACTION = "/usr/bin/pkaction"
        val SUBJECT = PolkitSubject(pid = 4321, startTime = "987654", uid = "1000")
    }
}
