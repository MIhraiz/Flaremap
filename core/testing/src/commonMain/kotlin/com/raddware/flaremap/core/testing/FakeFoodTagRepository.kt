package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.meals.FoodTag
import com.raddware.flaremap.core.data.meals.FoodTagRepository
import com.raddware.flaremap.core.data.meals.FoodTagUse
import com.raddware.flaremap.core.data.meals.StarterTagRepository
import com.raddware.flaremap.core.data.meals.TagCreation
import com.raddware.flaremap.core.data.meals.TagRename
import com.raddware.flaremap.core.data.meals.TagRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

/**
 * A [FoodTagRepository] in memory for feature tests, applying the same [TagRules] as the real one. The meals that
 * carry a tag are those of [data]. Set [FakeMealData.failure] to make every call fail with it.
 */
public class FakeFoodTagRepository(
    private val data: FakeMealData,
    private val starters: StarterTagRepository = FakeStarterTagRepository(),
    private val ids: IdGenerator = SequentialIdGenerator("tag-"),
) : FoodTagRepository {
    override fun observeTags(): Flow<Outcome<List<FoodTagUse>>> = flow {
        val error = data.failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(
                combine(data.tagState, data.mealState) { tags, meals ->
                    Outcome.Success(
                        tags.sortedWith(compareBy({ TagRules.key(it.name) }, { it.id }))
                            .map { tag -> FoodTagUse(tag, meals.count { tag.id in it.tagIds }) },
                    )
                },
            )
        }
    }

    override suspend fun create(name: String): Outcome<TagCreation> = unlessFailing {
        val valid = TagRules.validName(name)
        val existing = data.tags.firstOrNull { TagRules.key(it.name) == valid?.let(TagRules::key) }
        when {
            valid == null -> Outcome.Failure(AppError.Invalid)

            existing != null -> Outcome.Success(TagCreation.Existing(existing))

            else -> {
                val tag = FoodTag(ids.next(), valid, starter = false)
                data.tagState.update { it + tag }
                Outcome.Success(TagCreation.Created(tag))
            }
        }
    }

    override suspend fun rename(tagId: String, name: String): Outcome<TagRename> = unlessFailing {
        val valid = TagRules.validName(name)
        val current = data.tags.firstOrNull { it.id == tagId }
        val clash = data.tags.firstOrNull { it.id != tagId && TagRules.key(it.name) == valid?.let(TagRules::key) }
        when {
            valid == null -> Outcome.Failure(AppError.Invalid)

            current == null -> Outcome.Failure(AppError.NotFound)

            clash != null -> Outcome.Success(TagRename.NameTaken(clash, data.meals.count { tagId in it.tagIds }))

            else -> {
                data.tagState.update { all -> all.map { if (it.id == tagId) it.copy(name = valid) else it } }
                Outcome.Success(TagRename.Renamed)
            }
        }
    }

    override suspend fun merge(sourceId: String, targetId: String): Outcome<Int> = unlessFailing {
        val known = data.tags.map { it.id }
        when {
            sourceId == targetId -> Outcome.Failure(AppError.Invalid)

            sourceId !in known || targetId !in known -> Outcome.Failure(AppError.NotFound)

            else -> {
                val count = data.meals.count { sourceId in it.tagIds }
                data.mealState.update { all ->
                    all.map {
                        it.copy(tagIds = it.tagIds.map { id -> if (id == sourceId) targetId else id }.distinct())
                    }
                }
                data.usualState.update { all ->
                    all.map {
                        it.copy(tagIds = it.tagIds.map { id -> if (id == sourceId) targetId else id }.distinct())
                    }
                }
                data.tagState.update { all -> all.filterNot { it.id == sourceId } }
                Outcome.Success(count)
            }
        }
    }

    override suspend fun remove(tagId: String): Outcome<Int> = unlessFailing {
        if (data.tags.none { it.id == tagId }) return@unlessFailing Outcome.Failure(AppError.NotFound)
        val count = data.meals.count { tagId in it.tagIds }
        data.mealState.update { all -> all.map { it.copy(tagIds = it.tagIds - tagId) } }
        data.usualState.update { all -> all.map { it.copy(tagIds = it.tagIds - tagId) } }
        data.tagState.update { all -> all.filterNot { it.id == tagId } }
        Outcome.Success(count)
    }

    override suspend fun seedStarterTags(): Outcome<Unit> = unlessFailing {
        val list = starters.starterTags()
        when {
            data.starterTagsSeeded -> Outcome.Success(Unit)

            list is Outcome.Failure -> list

            list is Outcome.Success -> {
                val taken = data.tags.map { TagRules.key(it.name) }.toSet()
                val added =
                    list.value.filter { TagRules.key(it.name) !in taken }.map { FoodTag(ids.next(), it.name, true) }
                data.tagState.update { it + added }
                data.starterTagsSeeded = true
                Outcome.Success(Unit)
            }

            else -> Outcome.Failure(AppError.Unexpected)
        }
    }

    private inline fun <T> unlessFailing(work: () -> Outcome<T>): Outcome<T> =
        data.failure?.let { Outcome.Failure(it) } ?: work()
}
