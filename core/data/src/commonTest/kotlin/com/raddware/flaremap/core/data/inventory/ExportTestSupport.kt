package com.raddware.flaremap.core.data.inventory

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.UnitKey
import com.raddware.flaremap.core.data.appDatabaseBuilder
import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.data.trackers.InputStyle
import com.raddware.flaremap.core.data.trackers.TrackerDefinition
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.time.Instant

/** 2026-12-18 at 22:30 in UTC, already the 19th in [DEVICE_ZONE]. */
internal val EVENING: Instant = Instant.parse("2026-12-18T22:30:00Z")

/** The device's zone, three hours ahead of UTC and so apart from the zone most fixture rows were logged in. */
internal const val DEVICE_ZONE = "Asia/Amman"

internal val TRACKERS = listOf(
    TrackerDefinition(TrackerKey.Stress, InputStyle.ShapeScale, unit = null),
    TrackerDefinition(TrackerKey.Exercise, InputStyle.Duration, UnitKey.Minutes),
    TrackerDefinition(TrackerKey.Water, InputStyle.Counter, UnitKey.Glasses),
)

internal fun cells(language: AppLanguage) =
    ExportCells(dataStrings(language), TRACKERS.associateBy { it.key.storedName }, TimeZone.of(DEVICE_ZONE))

/** A second, empty database beside the one of `withDatabase`, with its queries on the same test scheduler. */
internal suspend fun TestScope.withNewDatabase(block: suspend (AppDatabase) -> Unit) {
    val database = appDatabaseBuilder("build/export-test-${Random.nextLong()}.db")
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(TestAppDispatchers(testScheduler).io)
        .build()
    try {
        block(database)
    } finally {
        database.close()
    }
}

/** The whole file, as it would be on disk. */
internal fun ExportedFile.bytes(): ByteArray = joined(writeTo)

internal fun ZipEntry.bytes(): ByteArray = joined(measured().writeTo)

private fun joined(writeTo: (write: (ByteArray) -> Unit) -> Unit): ByteArray {
    val pieces = mutableListOf<ByteArray>()
    writeTo(pieces::add)
    return pieces.fold(ByteArray(0), ByteArray::plus)
}
