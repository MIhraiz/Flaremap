package com.raddware.flaremap.core.data

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlin.random.Random

/**
 * Compiled here, never run: iOS tests need a Mac. Where the simulator test finds the schema directory is unproven
 * (`docs/UNVERIFIED.md`); this assumes the module directory, as on the JVM.
 */
internal actual fun migrationTestHelper(): MigrationTestHelper = MigrationTestHelper(
    schemaDirectoryPath = "schemas",
    fileName = "migration-test-${Random.nextLong()}.db",
    driver = BundledSQLiteDriver(),
    databaseClass = AppDatabase::class,
    databaseFactory = { AppDatabaseConstructor.initialize() },
)
