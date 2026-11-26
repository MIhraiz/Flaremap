package com.raddware.flaremap.core.data

import androidx.room3.RoomDatabaseConstructor

/**
 * Room's KSP processor writes the `actual` of this object for each target. The one suppression of the project (KT-02,
 * ADR 0006): without it the IDE reports the `expect` as lacking actuals, which exist only in generated code.
 */
@Suppress("KotlinNoActualForExpect")
internal expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
