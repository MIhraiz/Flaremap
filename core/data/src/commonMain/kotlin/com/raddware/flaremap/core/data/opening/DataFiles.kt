package com.raddware.flaremap.core.data.opening

import com.raddware.flaremap.core.common.AppDirectories
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.koin.core.annotation.Single

/** The files the database is made of, in the app's data directory. */
internal enum class DataFile(val fileName: String) {
    Database("flaremap.db"),
}

/** The calls on the [DataFile]s themselves, past SQLite; a fake stands in for them in the tests. */
internal interface DataFiles {
    /** The whole path of [file], for SQLite. */
    fun pathOf(file: DataFile): String

    fun exists(file: DataFile): Boolean
}

@Single
internal class SystemDataFiles(private val directories: AppDirectories) : DataFiles {
    override fun pathOf(file: DataFile): String = "${directories.data}/${file.fileName}"

    override fun exists(file: DataFile): Boolean = SystemFileSystem.exists(Path(pathOf(file)))
}
