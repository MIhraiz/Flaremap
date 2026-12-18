package com.raddware.flaremap

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Where the polkit programs are taken from: only the system folders, never `PATH` (S832; TEST-01). */
class LinuxPolkitCallsTest {
    private val root: Path = Files.createTempDirectory("flaremap-polkit")
    private val usrBin: Path = Files.createDirectory(root.resolve("usr-bin"))
    private val bin: Path = Files.createDirectory(root.resolve("bin"))
    private val userBin: Path = Files.createDirectory(root.resolve("user-local-bin"))

    @AfterTest
    fun removeTheFolders() {
        root.toFile().deleteRecursively()
    }

    @Test
    fun theProgramsComeFromUsrBinThenBinAlone() {
        assertEquals(listOf(Paths.get("/usr/bin"), Paths.get("/bin")), SYSTEM_PROGRAM_FOLDERS)
    }

    @Test
    fun aProgramInTheFirstSystemFolderIsPickedBeforeTheSecond() {
        val first = program(usrBin, "pkcheck")
        program(bin, "pkcheck")
        val onlyInSecond = program(bin, "pkaction")
        val calls = LinuxPolkitCalls(listOf(usrBin, bin))

        assertEquals(first.toString(), calls.program("pkcheck"))
        assertEquals(onlyInSecond.toString(), calls.program("pkaction"))
    }

    @Test
    fun aProgramInAFolderTheUserCanWriteIsNotPicked() {
        program(userBin, "pkcheck")

        assertNull(LinuxPolkitCalls(listOf(usrBin, bin)).program("pkcheck"))
    }

    @Test
    fun aFolderWithTheProgramsNameIsNotAProgram() {
        Files.createDirectory(usrBin.resolve("pkcheck"))

        assertNull(LinuxPolkitCalls(listOf(usrBin, bin)).program("pkcheck"))
    }

    @Test
    fun aProgramOnThisProcesssPathIsNeverPicked() {
        val onPath = nameOnPath()
        assertNotNull(onPath, "no file on PATH to try the lookup with")

        assertNull(LinuxPolkitCalls(listOf(usrBin, bin)).program(onPath))
    }

    private fun program(folder: Path, name: String): Path {
        val program = Files.createFile(folder.resolve(name))
        program.toFile().setExecutable(true)
        return program
    }

    /** The name of a regular file in one of the folders of this process's `PATH`. */
    private fun nameOnPath(): String? = System.getenv("PATH").orEmpty()
        .split(File.pathSeparatorChar)
        .filter(String::isNotEmpty)
        .map(::File)
        .filter(File::isDirectory)
        .firstNotNullOfOrNull { folder -> folder.listFiles()?.firstOrNull { file -> file.isFile && file.canExecute() } }
        ?.name
}
