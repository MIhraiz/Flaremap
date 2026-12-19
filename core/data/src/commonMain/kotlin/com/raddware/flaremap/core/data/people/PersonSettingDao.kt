package com.raddware.flaremap.core.data.people

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface PersonSettingDao {
    @Query("SELECT value FROM person_setting WHERE person_id = :personId AND `key` = :key")
    fun observe(personId: String, key: String): Flow<String?>

    @Query("SELECT value FROM person_setting WHERE person_id = :personId AND `key` = :key")
    suspend fun get(personId: String, key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(setting: PersonSettingEntity)

    @Query("DELETE FROM person_setting WHERE person_id = :personId AND `key` = :key")
    suspend fun delete(personId: String, key: String)

    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun personExists(id: String): Boolean
}
