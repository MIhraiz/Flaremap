package com.raddware.flaremap.core.data.inventory

import kotlinx.datetime.LocalDateTime
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The ZIP's bytes and the order they are made in, on every platform; `ZipReaderTest` opens one with Java's reader. */
class ZipArchiveTest {
    private val time = LocalDateTime(2026, 12, 19, 1, 30, 10)

    @Test
    fun theChecksumIsTheStandardCrc32() {
        assertEquals(0xCBF43926L, crc32("123456789".encodeToByteArray()))
        assertEquals(0L, crc32(ByteArray(0)))
    }

    @Test
    fun aSmallZipIsExactlyTheseBytes() {
        val expected = "504b0304" + "1400" + "0008" + "0000" + "c50b" + "935d" + "8cdc1683".reversedBytes() +
            "01000000" + "01000000" + "0100" + "0000" + "61" + "78" +
            "504b0102" + "1400" + "1400" + "0008" + "0000" + "c50b" + "935d" + "8cdc1683".reversedBytes() +
            "01000000" + "01000000" + "0100" + "0000" + "0000" + "0000" + "0000" + "00000000" + "00000000" + "61" +
            "504b0506" + "0000" + "0000" + "0100" + "0100" + "2f000000" + "20000000" + "0000"

        assertEquals(expected, zip(ZipEntry("a") { "x".encodeToByteArray() }).toHexString())
    }

    @Test
    fun eachContentIsAskedForOnlyWhenTheOneBeforeItIsWritten() {
        val steps = mutableListOf<String>()
        val entries = listOf("a", "b").map { name ->
            ZipEntry(name) {
                steps += "read $name"
                name.repeat(3).encodeToByteArray()
            }
        }

        writeZip(entries, time) { bytes -> if (bytes.size == 3) steps += "wrote ${bytes.decodeToString()}" }

        assertEquals(listOf("read a", "wrote aaa", "read b", "wrote bbb"), steps)
    }

    @Test
    fun moreEntriesThanAPlainZipHoldsAreRefused() {
        val entries = List(65_535) { ZipEntry("a") { ByteArray(0) } }

        assertFailsWith<ExportTooLargeException> { writeZip(entries, time) {} }
    }

    @Test
    fun anEntryThatWouldPassTheLimitIsRefusedBeforeItIsWritten() {
        val entries = listOf(ZipEntry("a") { ByteArray(10) }, ZipEntry("b") { ByteArray(10) })
        // Each entry is a header of 31 bytes and its content of 10.
        for ((limit, writtenBefore) in listOf(41L to 0, 42L to 41, 82L to 41)) {
            var written = 0

            assertFailsWith<ExportTooLargeException>("limit $limit") {
                writeZip(entries, time, limit) { written += it.size }
            }
            assertEquals(writtenBefore, written, "limit $limit")
        }
        writeZip(entries, time, limit = 83) {}
        assertEquals(false, fitsInZip(mapOf("a" to 10L, "b" to 10L), limit = 82))
        assertEquals(true, fitsInZip(mapOf("a" to 10L, "b" to 10L), limit = 83))
    }

    @Test
    fun aMeasuredEntryIsTheSameZipAsOneInMemory() {
        val content = ByteArray(999) { (it % 251).toByte() }
        val pieces = listOf(content.copyOf(1), content.copyOfRange(1, 700), ByteArray(0), content.copyOfRange(700, 999))

        assertContentEquals(zip(ZipEntry("a") { content }), zip(ZipEntry("a", measure { pieces.forEach(it) })))
        assertContentEquals(zip(ZipEntry("a") { ByteArray(0) }), zip(ZipEntry("a", measure { })))
    }

    @Test
    fun aMeasuredEntryIsReadOnceBeforeTheZipAndThenHandedOnPieceByPiece() {
        val steps = mutableListOf<String>()
        val content = measure { piece ->
            for (number in 1..2) {
                steps += "read $number"
                piece(ByteArray(5))
            }
        }
        assertEquals(listOf("read 1", "read 2"), steps)

        writeZip(listOf(ZipEntry("a", content)), time) { bytes -> if (bytes.size == 5) steps += "wrote" }

        assertEquals(listOf("read 1", "read 2", "read 1", "wrote", "read 2", "wrote"), steps)
    }

    @Test
    fun aMeasuredEntryThatChangedSinceIsAFailureToWrite() {
        val before = listOf(byteArrayOf(1, 2), byteArrayOf(3))
        val changes = mapOf(
            "another byte" to listOf(byteArrayOf(1, 2), byteArrayOf(4)),
            "longer" to before + byteArrayOf(5),
            "shorter" to before.take(1),
        )
        for ((change, after) in changes) {
            var now = before
            val content = measure { now.forEach(it) }
            now = after

            assertFailsWith<IOException>(change) { writeZip(listOf(ZipEntry("a", content)), time) {} }
        }
    }

    private fun zip(entry: ZipEntry): ByteArray =
        ExportedFile("a.zip") { write -> writeZip(listOf(entry), time, write = write) }.bytes()

    private fun String.reversedBytes(): String = chunked(2).reversed().joinToString("")
}
