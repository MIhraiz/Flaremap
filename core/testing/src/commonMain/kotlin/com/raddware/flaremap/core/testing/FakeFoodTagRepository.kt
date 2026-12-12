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
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

/**
 * A [FoodTagRepository] in memory for feature tests, applying the same [TagRules] as the real one: a starter tag
 * shows the language asked for until it is renamed, and names are unique in every language. The meals that carry a
 * tag are those of [data]. Set [FakeMealData.failure] to make every call fail with it.
 */
public class FakeFoodTagRepository(
    private val data: FakeMealData,
    private val starters: StarterTagRepository = FakeStarterTagRepository(),
    private val ids: IdGenerator = SequentialIdGenerator("tag-"),
) : FoodTagRepository {
    override fun observeTags(language: AppLanguage): Flow<Outcome<List<FoodTagUse>>> = flow {
        val error = data.failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(
                combine(data.tagState, data.mealState) { tags, meals ->
                    Outcome.Success(
                        tags.mapNotNull { it.toTag(language) }
                            .sortedWith(compareBy({ TagRules.key(it.name) }, { it.id }))
                            .map { tag -> FoodTagUse(tag, meals.count { tag.id in it.tagIds }) },
                    )
                },
            )
        }
    }

    override suspend fun create(name: String, language: AppLanguage): Outcome<TagCreation> = unlessFailing {
        val valid = TagRules.validName(name)
        val existing = valid?.let { holderOf(TagRules.key(it), exceptId = null) }
        when {
            valid == null -> Outcome.Failure(AppError.Invalid)

            existing != null -> named(existing, language) { TagCreation.Existing(it) }

            else -> {
                val tag = FakeTag(ids.next(), valid, starter = null)
                data.tagState.update { it + tag }
                named(tag, language) { TagCreation.Created(it) }
            }
        }
    }

    override suspend fun rename(tagId: String, name: String, language: AppLanguage): Outcome<TagRename> =
        unlessFailing {
            val valid = TagRules.validName(name)
            val current = data.tagState.value.firstOrNull { it.id == tagId }
            val clash = valid?.let { holderOf(TagRules.key(it), exceptId = tagId) }
            when {
                valid == null -> Outcome.Failure(AppError.Invalid)

                current == null -> Outcome.Failure(AppError.NotFound)

                clash != null -> named(clash, language) {
                    TagRename.NameTaken(it, data.meals.count { meal -> tagId in meal.tagIds })
                }

                else -> {
                    data.tagState.update { all -> all.map { if (it.id == tagId) it.copy(typedName = valid) else it } }
                    Outcome.Success(TagRename.Renamed)
                }
            }
        }

    override suspend fun merge(sourceId: String, targetId: String): Outcome<Int> = unlessFailing {
        val known = data.tagIds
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
        if (tagId !in data.tagIds) return@unlessFailing Outcome.Failure(AppError.NotFound)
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
                val taken = data.tagState.value.mapNotNull { tag -> tag.typedName?.let(TagRules::key) }.toSet()
                val added = list.value.filterNot { TagRules.isStarterNameTaken(it, taken) }
                    .map { FakeTag(ids.next(), typedName = null, starter = it) }
                data.tagState.update { it + added }
                data.starterTagsSeeded = true
                Outcome.Success(Unit)
            }

            else -> Outcome.Failure(AppError.Unexpected)
        }
    }

    /**
     * The tag other than [exceptId] that holds the name of [nameKey]: one with that typed name, or an unrenamed starter
     * tag with that name in some language (owner, 2026-12-11).
     */
    private fun holderOf(nameKey: String, exceptId: String?): FakeTag? {
        val starters = TagRules.startersNamed(nameKey)
        return data.tagState.value.firstOrNull { tag ->
            tag.id != exceptId &&
                (tag.typedName?.let(TagRules::key) == nameKey || (tag.typedName == null && tag.starter in starters))
        }
    }

    private inline fun <T> named(tag: FakeTag, language: AppLanguage, result: (FoodTag) -> T): Outcome<T> =
        tag.toTag(language)?.let { Outcome.Success(result(it)) } ?: Outcome.Failure(AppError.Unexpected)

    private inline fun <T> unlessFailing(work: () -> Outcome<T>): Outcome<T> =
        data.failure?.let { Outcome.Failure(it) } ?: work()
}
