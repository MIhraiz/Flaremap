package com.raddware.flaremap.core.data.onboarding

import androidx.room3.Dao
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/** What the start is worked out from, as one read returned it. */
internal data class StoredStart(val anyone: Boolean, val marker: String?)

/** The reads of onboarding. [observeStart] counts hidden people, so it stays inside this package (DATA-04). */
@Dao
internal interface OnboardingDao {
    /**
     * Whether any person exists, hidden ones included, and the setting [markerKey]. One statement, so a write between
     * the two can never pair a new person with an old marker.
     */
    @Query(
        "SELECT EXISTS(SELECT 1 FROM person) AS anyone, " +
            "(SELECT value FROM setting WHERE `key` = :markerKey) AS marker",
    )
    fun observeStart(markerKey: String): Flow<StoredStart>
}
