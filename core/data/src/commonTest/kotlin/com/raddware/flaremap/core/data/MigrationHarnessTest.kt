package com.raddware.flaremap.core.data

import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Proves the harness, not a migration: version 1 has nothing to migrate from (ADR 0006). The helper validates the
 * schema only when it migrates, so reopening at the same version does not validate (a planted extra column passed).
 * The first version bump adds the first migration test here, and with it the first validation.
 */
class MigrationHarnessTest {
    @Test
    fun version1CreatedFromItsExportedSchemaReopensWithItsRows() = runTest {
        val helper = migrationTestHelper()

        helper.createDatabase(1).use { connection ->
            connection.execSQL("INSERT INTO setting (`key`, value) VALUES ('theme_mode', 'Dark')")
        }

        helper.runMigrationsAndValidate(1).use { connection ->
            connection.prepare("SELECT value FROM setting WHERE `key` = 'theme_mode'").use { statement ->
                assertTrue(statement.step())
                assertEquals("Dark", statement.getText(0))
            }
        }
    }
}
