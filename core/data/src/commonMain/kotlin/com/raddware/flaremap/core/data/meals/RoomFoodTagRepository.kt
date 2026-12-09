package com.raddware.flaremap.core.data.meals

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * [FoodTagRepository] over the tag tables. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. Writes run on the
 * [ApplicationScope] (MVI-11).
 */
@Single
internal class RoomFoodTagRepository(
    private val dao: FoodTagDao,
    private val starters: StarterTagRepository,
    private val settings: SettingsStore,
    private val ids: IdGenerator,
    private val applicationScope: ApplicationScope,
) : FoodTagRepository {
    override fun observeTags(): Flow<Outcome<List<FoodTagUse>>> =
        dao.observeAll().map { rows -> Outcome.Success(rows.map { it.toUse() }) }.storageFailures()

    override suspend fun create(name: String): Outcome<TagCreation> = write {
        val valid = TagRules.validName(name)
        if (valid == null) {
            Outcome.Failure(AppError.Invalid)
        } else {
            Outcome.Success(dao.create(FoodTagEntity(ids.next(), valid, TagRules.key(valid), starterKey = null)))
        }
    }

    override suspend fun rename(tagId: String, name: String): Outcome<TagRename> = write {
        val valid = TagRules.validName(name)
        val result = valid?.let { dao.rename(tagId, it, TagRules.key(it)) }
        when {
            valid == null -> Outcome.Failure(AppError.Invalid)
            result == null -> Outcome.Failure(AppError.NotFound)
            else -> Outcome.Success(result)
        }
    }

    override suspend fun merge(sourceId: String, targetId: String): Outcome<Int> = write {
        val count = if (sourceId == targetId) null else dao.merge(sourceId, targetId)
        when {
            sourceId == targetId -> Outcome.Failure(AppError.Invalid)
            count == null -> Outcome.Failure(AppError.NotFound)
            else -> Outcome.Success(count)
        }
    }

    override suspend fun remove(tagId: String): Outcome<Int> = write {
        dao.remove(tagId)?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.NotFound)
    }

    override suspend fun seedStarterTags(): Outcome<Unit> = write {
        val seeded = settings.observe(SettingKey.StarterTagsSeeded).first()
        val list = starters.starterTags()
        when {
            seeded is Outcome.Failure -> seeded

            seeded is Outcome.Success && seeded.value != null -> Outcome.Success(Unit)

            list is Outcome.Failure -> list

            list is Outcome.Success -> {
                dao.insertStarters(
                    list.value.map { FoodTagEntity(ids.next(), it.name, TagRules.key(it.name), it.key) },
                )
                settings.put(SettingKey.StarterTagsSeeded, "true")
            }

            else -> Outcome.Failure(AppError.Unexpected)
        }
    }

    private suspend fun <T> write(work: suspend () -> Outcome<T>): Outcome<T> = applicationScope.finish {
        try {
            work()
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}
