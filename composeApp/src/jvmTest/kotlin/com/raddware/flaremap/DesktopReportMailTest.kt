package com.raddware.flaremap

import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.MailFile
import com.raddware.flaremap.core.platform.MailResult
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import java.io.File
import java.net.URI
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The desktop saves the report, then opens the email that asks for it (owner, 2026-12-22). */
class DesktopReportMailTest {
    private val folder = Files.createTempDirectory(File("build").toPath(), "Sara Ann").toFile()
    private val file = MailFile("flaremap-report.txt", "the log")
    private val draft = MailDraft("support@example.com", "Flaremap problem report", "App: Flaremap 1.0", file)
    private val asked = mutableListOf<String>()
    private val opened = mutableListOf<URI>()
    private var place: File? = File(folder, "chosen.txt")
    private var handled = true

    @AfterTest
    fun removeFolder() {
        folder.deleteRecursively()
    }

    private fun TestScope.mail() = DesktopReportMail(
        TestAppDispatchers(testScheduler),
        dialog = { name ->
            asked += name
            place
        },
        handler = { address ->
            opened += address
            handled
        },
        logger = RecordingLogger(),
    )

    @Test
    fun theFileIsSavedThenTheEmailIsTheDraftAsItIs() = runTest {
        assertEquals(MailResult.Opened, mail().open(draft))

        assertEquals(listOf("flaremap-report.txt"), asked)
        assertEquals("the log", File(folder, "chosen.txt").readText())
        val address = opened.single()
        assertEquals("mailto", address.scheme)
        assertEquals(
            "support@example.com?subject=Flaremap problem report&body=App: Flaremap 1.0",
            address.schemeSpecificPart,
        )
        assertTrue("%20" in address.rawSchemeSpecificPart && "+" !in address.rawSchemeSpecificPart, "$address")
        assertFalse("Sara" in address.toString() || folder.name in address.toString(), "$address")
    }

    /**
     * A body of 1,800 characters as the report's builder counts them (`linkLength`: a letter or digit is one, every
     * other UTF-8 byte three) is 1,800 in the link, and the whole link stays under the 2,083 Windows opens.
     */
    @Test
    fun aBodyAtTheBuildersLimitFitsTheLink() {
        val body = "ش~ \n*".repeat(100)

        val link = mailto("mohammad.a.ihraiz@gmail.com", "Flaremap problem: The app's data could not be opened", body)

        assertTrue(link.rawSchemeSpecificPart.substringAfter("&body=").length <= 1800, "$link")
        assertTrue(link.toString().length <= 2083, "${link.toString().length}")
    }

    @Test
    fun closingTheDialogOpensNoEmail() = runTest {
        place = null

        assertEquals(MailResult.Cancelled, mail().open(draft))

        assertEquals(emptyList(), opened)
    }

    @Test
    fun aFileThatCannotBeWrittenOpensNoEmailAndLeavesNothing() = runTest {
        place = File(folder, "missing/chosen.txt")

        assertEquals(MailResult.NotSaved, mail().open(draft))

        assertEquals(emptyList(), opened)
        assertFalse(File(folder, "missing").exists())
    }

    /** The file is written beside the place and moved there when complete, so nothing is left beside it. */
    @Test
    fun aFileAlreadyThereIsReplacedWithNothingLeftBesideIt() = runTest {
        File(folder, "chosen.txt").writeText("an older report")

        assertEquals(MailResult.Opened, mail().open(draft))

        assertEquals("the log", File(folder, "chosen.txt").readText())
        assertEquals(listOf("chosen.txt"), folder.list()?.toList())
    }

    /** A file that cannot be moved into place leaves what is there as it was, and no part of itself beside it. */
    @Test
    fun aFileThatCannotBeMovedIntoPlaceLeavesThePlaceAsItWas() = runTest {
        val chosen = File(folder, "chosen.txt").apply { mkdirs() }
        File(chosen, "kept.txt").writeText("kept")

        assertEquals(MailResult.NotSaved, mail().open(draft))

        assertEquals(emptyList(), opened)
        assertEquals("kept", File(chosen, "kept.txt").readText())
        assertEquals(listOf("chosen.txt"), folder.list()?.toList())
    }

    @Test
    fun withoutAMailHandlerTheFileIsStillSaved() = runTest {
        handled = false

        assertEquals(MailResult.NoMailApp, mail().open(draft))

        assertTrue(File(folder, "chosen.txt").exists())
    }

    @Test
    fun aDraftWithoutAFileAsksForNoPlace() = runTest {
        assertEquals(MailResult.Opened, mail().open(draft.copy(attachment = null)))

        assertEquals(emptyList(), asked)
        assertEquals(
            "support@example.com?subject=Flaremap problem report&body=App: Flaremap 1.0",
            opened.single().schemeSpecificPart,
        )
    }

    @Test
    fun theDesktopHasNoShareSheet() = runTest {
        val mail = mail()

        assertFalse(mail.canShare)
        assertEquals(MailResult.NoMailApp, mail.share(file))
    }
}
