package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.data.SettingDao
import com.raddware.flaremap.core.data.SettingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Every call fails with what [failure] throws. */
internal class FailingStarterSettingDao(private val failure: () -> Nothing) : SettingDao {
    override fun observe(key: String): Flow<String?> = flow { failure() }

    override suspend fun upsert(setting: SettingEntity) = failure()

    override suspend fun delete(key: String) = failure()
}
