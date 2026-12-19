package com.raddware.flaremap

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What the desktop does with the save dialog's answer. The dialog itself is the system's (see `UNVERIFIED.md`). */
class DesktopFileExportTest {
    private val folder = Files.createTempDirectory(File("build").toPath(), "chosen").toFile()

    @AfterTest
    fun removeTheFolder() {
        folder.deleteRecursively()
    }

    @Test
    fun aDialogClosedWithoutAFileGivesNone() {
        assertNull(chosenPlace(directory = null, name = null, extension = "zip"))
        assertNull(chosenPlace(folder.path, name = null, extension = "zip"))
    }

    @Test
    fun theChosenNameIsKeptEvenWhenTheFileExists() {
        File(folder, "Mine.ZIP").writeText("old")

        assertEquals(File(folder, "Mine.ZIP"), chosenPlace(folder.path, "Mine.ZIP", "zip"))
    }

    @Test
    fun aNameWithoutTheExtensionGetsItAndReplacesNothing() {
        assertEquals(File(folder, "mine.zip"), chosenPlace(folder.path, "mine", "zip"))
        assertEquals(File(folder, "mine.txt.zip"), chosenPlace(folder.path, "mine.txt", "zip"))

        File(folder, "mine.zip").writeText("old")
        File(folder, "mine (2).zip").writeText("old")

        assertEquals(File(folder, "mine (3).zip"), chosenPlace(folder.path, "mine", "zip"))
    }
}
