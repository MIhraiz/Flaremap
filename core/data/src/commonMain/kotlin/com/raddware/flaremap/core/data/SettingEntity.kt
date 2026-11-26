package com.raddware.flaremap.core.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** A row of `setting(key TEXT PRIMARY KEY, value TEXT NOT NULL)`; app-level, so it has no person (DATA-04). */
@Entity(tableName = "setting")
internal data class SettingEntity(@PrimaryKey val key: String, val value: String)
