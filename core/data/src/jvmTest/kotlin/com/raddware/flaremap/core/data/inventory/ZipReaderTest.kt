package com.raddware.flaremap.core.data.inventory

import kotlinx.datetime.LocalDateTime
import java.io.File
import java.util.zip.ZipException
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The common ZIP writer against Java's own readers, the one that uses the directory and the one that streams. */
class ZipReaderTest {
    private val file = File.createTempFile("export", ".zip", File("build"))
    private val contents = mapOf(
        "flaremap.json" to "{\"a\":1}".encodeToByteArray(),
        "\u0635\u0648\u0631/caf\u00E9.csv" to "\uFEFF\u0627\u0644\u0645\u0627\u0621\r\n".encodeToByteArray(),
        "empty" to ByteArray(0),
        "large" to ByteArray(300_000) { (it % 251).toByte() },
    )

    /** In pieces, between entries that are in memory. */
    private val measured = "measured" to ByteArray(300_000) { (it % 241).toByte() }
    private val all = contents + measured + ("last" to byteArrayOf(1))
    private val bytes = ExportedFile("a.zip") { write ->
        val entries = all.map { (name, content) ->
            if (name == measured.first) {
                ZipEntry(name, measure { piece -> content.asList().chunked(7_000).forEach { piece(it.toByteArray()) } })
            } else {
                ZipEntry(name) { content }
            }
        }
        writeZip(entries, LocalDateTime(2026, 12, 19, 1, 30, 10), write = write)
    }.bytes()

    @AfterTest
    fun removeTheFile() {
        file.delete()
    }

    @Test
    fun javaReadsEveryEntryThroughTheDirectory() {
        file.writeBytes(bytes)

        ZipFile(file).use { zip ->
            val entries = zip.entries().toList()
            assertEquals(all.keys.toList(), entries.map { it.name })
            for (entry in entries) {
                val expected = all.getValue(entry.name)
                assertContentEquals(expected, zip.getInputStream(entry).use { it.readBytes() }, entry.name)
                assertEquals(crc32(expected), entry.crc, entry.name)
                assertEquals("2026-12-19T01:30:10", entry.timeLocal.toString())
            }
        }
    }

    /** This reader checks each entry's checksum and sizes as it goes. */
    @Test
    fun javaReadsEveryEntryFromTheStream() {
        val read = buildMap {
            ZipInputStream(bytes.inputStream()).use { zip ->
                generateSequence { zip.nextEntry }.forEach { put(it.name, zip.readBytes()) }
            }
        }

        assertEquals(all.keys, read.keys)
        for ((name, content) in all) assertContentEquals(content, read[name], name)
    }

    @Test
    fun aFileCutOffAnywhereBeforeItsEndDoesNotOpen() {
        for (length in listOf(bytes.size - 1, bytes.size - 22, bytes.size / 2, 1)) {
            file.writeBytes(bytes.copyOf(length))

            assertFailsWith<ZipException>("$length of ${bytes.size} bytes") { ZipFile(file).close() }
        }
    }
}
