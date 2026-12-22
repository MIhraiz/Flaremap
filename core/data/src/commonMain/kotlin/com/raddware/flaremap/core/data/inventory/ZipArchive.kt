package com.raddware.flaremap.core.data.inventory

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number

private const val LOCAL_HEADER = 0x04034b50L
private const val CENTRAL_HEADER = 0x02014b50L
private const val END_OF_DIRECTORY = 0x06054b50L

/** ZIP 2.0, the version that plain stored entries need. */
private const val VERSION = 20

/** General purpose bit 11: the names are UTF-8. */
private const val UTF8_NAMES = 0x0800

/** The entries are kept as they are, not compressed (S940). */
private const val STORED = 0

/** Marks a size or offset kept in the ZIP64 extension, so without it every one is smaller. */
private const val MAX_32_BITS = 0xFFFFFFFFL

/** A ZIP without ZIP64 is smaller than this: 4 GiB. */
internal const val MAX_ZIP_SIZE: Long = MAX_32_BITS

/** The same mark for the number of entries. */
private const val MAX_ENTRIES = 0xFFFF
private const val DOS_EPOCH_YEAR = 1980
private const val DOS_YEAR_SHIFT = 9
private const val DOS_HOUR_SHIFT = 11

/** Where the month and the minute start, above the day and the two-second step. */
private const val DOS_MIDDLE_SHIFT = 5

/** The fields before an entry's name: the signature and what [describe] gives. */
private const val LOCAL_HEADER_SIZE = 30L

/**
 * Whether files of these names and sizes fit in one ZIP without ZIP64, as [writeZip] counts it, so a caller that knows
 * the sizes can tell before the first byte.
 */
internal fun fitsInZip(sizes: Map<String, Long>, limit: Long = MAX_ZIP_SIZE): Boolean =
    sizes.entries.sumOf { (name, size) -> LOCAL_HEADER_SIZE + name.encodeToByteArray().size + size } < limit

/**
 * Writes [entries] as a ZIP through [write], one after the other, so only one entry's content is in memory at a time,
 * and of a [measure]d one only a piece. Each is dated [modified]. The directory a reader starts from comes last, so a
 * file cut off before its end does not open as a ZIP. It has no ZIP64, so a file of 4 GiB or 65,535 entries is refused
 * with an [ExportTooLargeException], before the entry that would pass [limit] is written.
 */
internal fun writeZip(
    entries: List<ZipEntry>,
    modified: LocalDateTime,
    limit: Long = MAX_ZIP_SIZE,
    write: (ByteArray) -> Unit,
) {
    if (entries.size >= MAX_ENTRIES) throw ExportTooLargeException("too many entries for a ZIP without ZIP64")
    var offset = 0L
    val directory = LittleEndianBytes()
    for (entry in entries) {
        val name = entry.name.encodeToByteArray()
        val content = entry.measured()
        val described = describe(name, content, modified)
        directory.four(CENTRAL_HEADER).two(VERSION).bytes(described)
            // Comment, disk number and file attributes: none.
            .two(0).two(0).two(0).four(0).four(offset).bytes(name)
        // The header in front of the content.
        val local = LittleEndianBytes().four(LOCAL_HEADER).bytes(described).bytes(name).toByteArray()
        val next = offset + local.size + content.size
        if (next >= limit) throw ExportTooLargeException("too large for a ZIP without ZIP64")
        write(local)
        content.writeTo(write)
        offset = next
    }
    val listed = directory.toByteArray()
    val end = LittleEndianBytes().four(END_OF_DIRECTORY).two(0).two(0).two(entries.size).two(entries.size)
        .four(listed.size.toLong()).four(offset).two(0)
    write(listed)
    write(end.toByteArray())
}

/** The fields that the header before an entry and its line in the directory have in common. */
private fun describe(name: ByteArray, content: MeasuredContent, modified: LocalDateTime): ByteArray =
    LittleEndianBytes().two(VERSION).two(UTF8_NAMES).two(STORED)
        .two(dosTime(modified)).two(dosDate(modified))
        // The stored size is the size itself; no extra field.
        .four(content.checksum).four(content.size).four(content.size).two(name.size).two(0)
        .toByteArray()

/** Hours, minutes and two-second steps in 5, 6 and 5 bits. */
private fun dosTime(time: LocalDateTime): Int =
    (time.hour shl DOS_HOUR_SHIFT) or (time.minute shl DOS_MIDDLE_SHIFT) or (time.second / 2)

/** Years from 1980, month and day in 7, 4 and 5 bits. */
private fun dosDate(time: LocalDateTime): Int {
    val years = (time.year - DOS_EPOCH_YEAR).coerceAtLeast(0)
    return (years shl DOS_YEAR_SHIFT) or (time.month.number shl DOS_MIDDLE_SHIFT) or time.day
}

private const val BYTE_BITS = 8
private const val BYTE_MASK = 0xFF
private const val TWO_BYTES = 2
private const val FOUR_BYTES = 4

private class LittleEndianBytes {
    private val written = mutableListOf<Byte>()

    fun two(value: Int) = apply { number(value.toLong(), TWO_BYTES) }

    fun four(value: Long) = apply { number(value, FOUR_BYTES) }

    fun bytes(value: ByteArray) = apply { written.addAll(value.asList()) }

    fun toByteArray(): ByteArray = written.toByteArray()

    private fun number(value: Long, size: Int) {
        repeat(size) { written += (value shr (it * BYTE_BITS)).toByte() }
    }
}

private const val CRC_POLYNOMIAL = 0xEDB88320L

private val CRC_TABLE = LongArray(BYTE_MASK + 1) { index ->
    (0 until BYTE_BITS).fold(index.toLong()) { crc, _ ->
        if (crc and 1L == 1L) (crc shr 1) xor CRC_POLYNOMIAL else crc shr 1
    }
}

/** The CRC-32 a ZIP keeps of each entry; of content in pieces, [before] is that of the pieces before this one. */
internal fun crc32(content: ByteArray, before: Long = 0): Long = content.fold(before xor MAX_32_BITS) { crc, byte ->
    CRC_TABLE[((crc xor byte.toLong()) and BYTE_MASK.toLong()).toInt()] xor (crc shr BYTE_BITS)
} xor MAX_32_BITS
