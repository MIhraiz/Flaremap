package com.raddware.flaremap.core.data.inventory

import kotlinx.io.IOException

/**
 * One file inside a ZIP. The header before a file holds its size and checksum, so they are known before its first byte
 * is written.
 */
internal class ZipEntry private constructor(val name: String, private val source: Source) {
    /** Content held in memory: asked for when the writer reaches the entry and let go after it. */
    constructor(name: String, content: () -> ByteArray) : this(name, Source { content().measured() })

    /** Content too large for memory, measured in a first pass and written in a second. */
    constructor(name: String, content: MeasuredContent) : this(name, Source { content })

    fun measured(): MeasuredContent = source.measured()

    private fun interface Source {
        fun measured(): MeasuredContent
    }
}

/**
 * The bytes of one entry, with their number and checksum known beforehand.
 *
 * @param writeTo hands the bytes, in order and in pieces, to the function it is given.
 */
internal class MeasuredContent(val size: Long, val checksum: Long, val writeTo: (write: (ByteArray) -> Unit) -> Unit)

private fun ByteArray.measured() = MeasuredContent(size.toLong(), crc32(this)) { write -> write(this) }

/**
 * Reads [content] once, piece by piece, for its size and checksum. Writing it reads it again and fails with an
 * [IOException] when it is no longer the same, because the header before it is written by then.
 *
 * @param content hands its bytes, in order and in pieces, to the function it is given, from their start each time.
 */
internal fun measure(content: (piece: (ByteArray) -> Unit) -> Unit): MeasuredContent {
    val first = Measure().also { content(it::add) }
    return MeasuredContent(first.size, first.checksum) { write ->
        val second = Measure()
        content { piece ->
            second.add(piece)
            write(piece)
        }
        if (second.size != first.size || second.checksum != first.checksum) {
            throw IOException("the content changed after it was measured")
        }
    }
}

private class Measure {
    var size = 0L
        private set
    var checksum = 0L
        private set

    fun add(piece: ByteArray) {
        size += piece.size
        checksum = crc32(piece, checksum)
    }
}
