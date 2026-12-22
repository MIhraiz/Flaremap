package com.raddware.flaremap.core.data.opening

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readByteArray
import kotlin.random.Random

/** A new folder of real files in the system's temporary one, for the tests of the app's data files. */
internal class TestFolder : AutoCloseable {
    val path: String = Path(SystemTemporaryDirectory, "opening-test-${Random.nextLong().toULong()}").toString()

    init {
        SystemFileSystem.createDirectories(Path(path))
    }

    /** The names of the files in it, in order. */
    val names: List<String> get() = SystemFileSystem.list(Path(path)).map { it.name }.sorted()

    fun pathOf(name: String): String = "$path/$name"

    fun read(name: String): ByteArray =
        SystemFileSystem.source(Path(pathOf(name))).buffered().use { it.readByteArray() }

    fun write(name: String, bytes: ByteArray) =
        SystemFileSystem.sink(Path(pathOf(name))).buffered().use { it.write(bytes) }

    fun delete(name: String) = SystemFileSystem.delete(Path(pathOf(name)))

    /** Fails when any file is still open: on Windows an open file cannot be deleted. */
    fun deleteFiles() = SystemFileSystem.list(Path(path)).forEach { SystemFileSystem.delete(it) }

    /** Removes it with its files. */
    override fun close() {
        deleteFiles()
        SystemFileSystem.delete(Path(path))
    }
}

/**
 * Runs [block] with a new [TestFolder] and removes it after, also when [block] fails: a file that is still open then
 * does not hide that failure.
 */
internal inline fun withFolder(block: (TestFolder) -> Unit) = TestFolder().use(block)

/** A page of the database file, the size SQLite and Room use. */
internal const val PAGE: Int = 4096

/** The ways a file is damaged so that it cannot be opened, each with what it makes of the bytes. */
internal val DAMAGES: Map<String, (ByteArray) -> ByteArray> = mapOf(
    "random bytes" to { bytes -> Random.nextBytes(bytes.size) },
    "pages overwritten" to { bytes -> bytes.copyOf(PAGE) + Random.nextBytes(bytes.size - PAGE) },
    // Page 1, with the list of tables, is whole: the open succeeds and the first read of a table fails.
    "a few pages overwritten" to { bytes ->
        val end = PAGE * FEW_PAGES
        bytes.copyOf(PAGE) + Random.nextBytes(end - PAGE) + bytes.copyOfRange(end, bytes.size)
    },
    "cut short" to { bytes -> bytes.copyOf(bytes.size / 2) },
    "cut inside its header" to { bytes -> bytes.copyOf(HALF_A_HEADER) },
)

private const val FEW_PAGES = 11
private const val HALF_A_HEADER = 50
