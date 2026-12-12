package com.raddware.flaremap.core.data.meals

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.people.storageFailures
import com.raddware.flaremap.core.localization.AppLanguage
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
    override fun observeTags(language: AppLanguage): Flow<Outcome<List<FoodTagUse>>> = dao.observeAll().map { rows ->
        val uses = rows.mapNotNull { it.toUseOrNull(language) }
        Outcome.Success(uses.sortedWith(compareBy({ TagRules.key(it.tag.name) }, { it.tag.id })))
    }.storageFailures()

    override suspend fun create(name: String, language: AppLanguage): Outcome<TagCreation> = write {
        val valid = TagRules.validName(name)
        if (valid == null) {
            Outcome.Failure(AppError.Invalid)
        } else {
            val nameKey = TagRules.key(valid)
            val tag = FoodTagEntity(ids.next(), valid, nameKey, starterKey = null)
            val existing = dao.create(tag, nameKey, TagRules.startersNamed(nameKey).map { it.storedName })
            val shown = (existing ?: tag).toTagOrNull(language)
            when {
                shown == null -> Outcome.Failure(AppError.Unexpected)
                existing != null -> Outcome.Success(TagCreation.Existing(shown))
                else -> Outcome.Success(TagCreation.Created(shown))
            }
        }
    }

    override suspend fun rename(tagId: String, name: String, language: AppLanguage): Outcome<TagRename> = write {
        val valid = TagRules.validName(name)
        val result = valid?.let {
            val nameKey = TagRules.key(it)
            dao.rename(tagId, it, nameKey, TagRules.startersNamed(nameKey).map { starter -> starter.storedName })
        }
        when {
            valid == null -> Outcome.Failure(AppError.Invalid)

            result == null -> Outcome.Failure(AppError.NotFound)

            result is RowRename.NameTaken -> result.existing.toTagOrNull(language)
                ?.let { Outcome.Success(TagRename.NameTaken(it, result.affectedMeals)) }
                ?: Outcome.Failure(AppError.Unexpected)

            else -> Outcome.Success(TagRename.Renamed)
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
                dao.seedStarters(
                    list.value.map { StarterSeed(FoodTagEntity(ids.next(), null, null, it.storedName), it) },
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
