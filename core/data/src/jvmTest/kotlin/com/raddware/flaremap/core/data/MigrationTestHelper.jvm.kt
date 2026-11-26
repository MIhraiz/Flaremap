package com.raddware.flaremap.core.data

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/** Gradle runs the tests in the module directory, where the exported schemas are. */
private val SCHEMAS: Path = Paths.get("schemas")

/**
 * The JVM helper is a JUnit rule, created here by hand, so its `finished` never runs: the caller closes the
 * connections. The file is in a new temporary directory, removed with its WAL files when the test JVM exits.
 */
internal actual fun migrationTestHelper(): MigrationTestHelper {
    val directory = Files.createTempDirectory("flaremap-migration")
    val database = directory.resolve("migration-test.db")
    // Deleted in the reverse order of registration: the files first, then the directory.
    directory.toFile().deleteOnExit()
    listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
        directory.resolve("migration-test.db$suffix").toFile().deleteOnExit()
    }
    return MigrationTestHelper(
        schemaDirectoryPath = SCHEMAS,
        databasePath = database,
        driver = BundledSQLiteDriver(),
        databaseClass = AppDatabase::class,
        databaseFactory = { AppDatabaseConstructor.initialize() },
    )
}
