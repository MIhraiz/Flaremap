package com.raddware.flaremap.core.data

import androidx.room3.testing.MigrationTestHelper

/**
 * A helper for [AppDatabase] on a new, empty database file, reading the exported schemas. Its constructor differs
 * per platform; the second `expect` of the module, allowed for tests only (ADR 0006, decision D5). There is no
 * Android actual: common tests do not run as Android tests (D12). The caller closes every connection it gets.
 */
internal expect fun migrationTestHelper(): MigrationTestHelper
