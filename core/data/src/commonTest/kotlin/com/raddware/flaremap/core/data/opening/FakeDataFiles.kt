package com.raddware.flaremap.core.data.opening

import kotlinx.io.IOException

/** [DataFiles] in memory, whose calls fail where a test says so. */
internal class FakeDataFiles(vararg there: DataFile) : DataFiles {
    /** The files that exist. */
    val there: MutableSet<DataFile> = there.toMutableSet()

    /** Those that cannot be deleted. */
    val held = mutableSetOf<DataFile>()

    /** What [create] does before it fails; `null`: it works. */
    var createFailure: ((DataFile) -> Unit)? = null

    /** What is in each file, in pieces; none for one that is not here. */
    val pieces = mutableMapOf<DataFile, List<ByteArray>>()

    /** Those that cannot be read. */
    val unreadable = mutableSetOf<DataFile>()

    /** Every call that changes a file, oldest first. */
    val changes = mutableListOf<String>()

    /** There is none: a database opened there would be a real file in the folder the tests run in. */
    override fun pathOf(file: DataFile): String = error("a fake file has no path")

    override fun exists(file: DataFile): Boolean = file in there

    override fun create(file: DataFile) {
        changes += "create ${file.name}"
        createFailure?.let { before ->
            before(file)
            throw IOException("no space")
        }
        there += file
    }

    override fun delete(file: DataFile) {
        changes += "delete ${file.name}"
        if (file in held && file in there) throw IOException("in use")
        there -= file
    }

    override fun read(file: DataFile, piece: (ByteArray) -> Unit) {
        if (file !in there || file in unreadable) throw IOException("cannot be read")
        pieces[file].orEmpty().forEach(piece)
    }
}
