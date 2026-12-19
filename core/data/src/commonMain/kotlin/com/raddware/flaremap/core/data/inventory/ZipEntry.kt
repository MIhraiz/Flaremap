package com.raddware.flaremap.core.data.inventory

/** One file inside a ZIP. [content] is asked for when the writer reaches the entry and let go after it. */
internal class ZipEntry(val name: String, val content: () -> ByteArray)
