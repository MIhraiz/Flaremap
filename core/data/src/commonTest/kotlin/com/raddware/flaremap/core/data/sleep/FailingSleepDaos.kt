package com.raddware.flaremap.core.data.sleep

import com.raddware.flaremap.core.data.people.PersonSettingDao
import com.raddware.flaremap.core.data.people.PersonSettingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Every call fails with what [failure] throws. */
internal class FailingSleepDao(private val failure: () -> Nothing) : SleepDao {
    override fun observeNightChanges(personId: String): Flow<Int> = flow { failure() }

    override suspend fun nightsInRange(personId: String, fromDay: Long, toDay: Long): List<NightEntity> = failure()

    override suspend fun tagsInRange(personId: String, fromDay: Long, toDay: Long): List<NightTagEntity> = failure()

    override suspend fun nightById(id: String): NightEntity? = failure()

    override suspend fun tagsOf(nightId: String): List<NightTagEntity> = failure()

    override suspend fun latest(personId: String, kind: String?, limit: Int): List<NightEntity> = failure()

    override suspend fun illnessOwner(id: String): String? = failure()

    override suspend fun personExists(id: String): Boolean = failure()

    override suspend fun overlappingNight(personId: String, start: Long, end: Long, excludeId: String): NightEntity? =
        failure()

    override suspend fun overlappingNap(personId: String, start: Long, end: Long, excludeId: String): NapEntity? =
        failure()

    override suspend fun nightOfWakeDay(personId: String, wakeDay: Long, excludeId: String): NightEntity? = failure()

    override suspend fun insertNight(night: NightEntity) = failure()

    override suspend fun insertTags(tags: List<NightTagEntity>) = failure()

    override suspend fun updateNight(night: NightEntity): Int = failure()

    override suspend fun deleteNight(id: String): Int = failure()

    override suspend fun deleteTags(nightId: String) = failure()

    override fun observeNapChanges(personId: String): Flow<Int> = flow { failure() }

    override suspend fun napsInRange(personId: String, fromDay: Long, toDay: Long): List<NapEntity> = failure()

    override suspend fun napById(id: String): NapEntity? = failure()

    override suspend fun insertNap(nap: NapEntity) = failure()

    override suspend fun updateNap(nap: NapEntity): Int = failure()

    override suspend fun deleteNap(id: String): Int = failure()
}

/** Every call fails with what [failure] throws. */
internal class FailingPersonSettingDao(private val failure: () -> Nothing) : PersonSettingDao {
    override fun observe(personId: String, key: String): Flow<String?> = flow { failure() }

    override suspend fun get(personId: String, key: String): String? = failure()

    override suspend fun put(setting: PersonSettingEntity) = failure()

    override suspend fun delete(personId: String, key: String) = failure()

    override suspend fun personExists(id: String): Boolean = failure()
}
