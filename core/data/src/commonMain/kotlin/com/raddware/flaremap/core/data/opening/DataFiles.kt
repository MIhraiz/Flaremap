package com.raddware.flaremap.core.data.opening

import com.raddware.flaremap.core.common.AppDirectories
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.koin.core.annotation.Single

/** The files the database is made of, and the marker beside them, in the app's data directory. */
internal enum class DataFile(val fileName: String) {
    Database("flaremap.db"),

    /** The newest writes, until SQLite moves them into the database. */
    Wal("flaremap.db-wal"),
    SharedMemory("flaremap.db-shm"),

    /** SQLite's journal in its other mode. */
    Journal("flaremap.db-journal"),

    /** Room locks it while it opens the database, and leaves it. */
    Lock("flaremap.db.lck"),

    /** The empty marker of a delete that has not ended. */
    ResetPending("reset-pending"),
}

/** The calls on the [DataFile]s themselves, past SQLite; a fake stands in for them in the tests. */
internal interface DataFiles {
    /** The whole path of [file], for SQLite. */
    fun pathOf(file: DataFile): String

    fun exists(file: DataFile): Boolean

    /** Makes [file], empty. Fails with an [IOException]. */
    fun create(file: DataFile)

    /** Deletes [file]; one that is not there is as good. Fails with an [IOException]. */
    fun delete(file: DataFile)
}

@Single
internal class SystemDataFiles(private val directories: AppDirectories) : DataFiles {
    override fun pathOf(file: DataFile): String = "${directories.data}/${file.fileName}"

    override fun exists(file: DataFile): Boolean = SystemFileSystem.exists(Path(pathOf(file)))

    override fun create(file: DataFile) = SystemFileSystem.sink(Path(pathOf(file))).close()

    override fun delete(file: DataFile) = SystemFileSystem.delete(Path(pathOf(file)), mustExist = false)
}
