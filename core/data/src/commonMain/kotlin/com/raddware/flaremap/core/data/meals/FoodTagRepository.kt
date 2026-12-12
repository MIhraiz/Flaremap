package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.Flow

/**
 * The one list of food tags, shared by every person on the device (owner, 2026-12-09, Q10: "the accounts are sharing
 * the same device so there is nothing to hide here and this keeps everything simple"). So no call takes a person.
 * Every write runs to the end even if its caller is cancelled (MVI-11). A storage failure is `AppError.Storage`; a
 * flow emits it once and completes (ARCH-03).
 *
 * A starter tag follows the app language until someone renames it; from then on the typed name stays in every
 * language (owner, 2026-12-10). So each call that returns a tag takes the [AppLanguage] to name it in. Names are
 * unique in every language: a typed name may not be another tag's typed name, nor any language's name of an
 * unrenamed starter tag (owner, 2026-12-11).
 */
public interface FoodTagRepository {
    /** Every tag with its meal count, named in [language] and in the order of those names, then each change. */
    public fun observeTags(language: AppLanguage): Flow<Outcome<List<FoodTagUse>>>

    /**
     * Adds a custom tag; a name that is taken gives the tag that has it, named in [language]. `AppError.Invalid` for a
     * blank or too long name ([TagRules.validName]).
     */
    public suspend fun create(name: String, language: AppLanguage): Outcome<TagCreation>

    /**
     * Renames a tag. A name another tag has is refused with [TagRename.NameTaken], its tag named in [language], not an
     * error, so the screen can offer [merge]. Renaming a tag to a different case of its own name is allowed, and so is
     * renaming a starter tag to one of its own starter names; either way the typed name then stays in every language.
     * `AppError.NotFound` for an unknown id, `AppError.Invalid` for a bad name.
     */
    public suspend fun rename(tagId: String, name: String, language: AppLanguage): Outcome<TagRename>

    /**
     * Moves every meal and usual meal that carries [sourceId] to [targetId] and removes [sourceId]; a meal that has
     * both ends with one. Returns the number of meals that carried [sourceId]. All or nothing. `AppError.Invalid`
     * when the two are the same, `AppError.NotFound` when either is unknown.
     */
    public suspend fun merge(sourceId: String, targetId: String): Outcome<Int>

    /** Removes a tag from every meal and usual meal and deletes it. Returns the number of meals it was removed from. */
    public suspend fun remove(tagId: String): Outcome<Int>

    /**
     * Adds the starter tags, once: the first call that finds them not yet added adds them, and a starter tag the
     * users later remove does not come back. A starter tag one of whose names, in any language, is already a typed
     * name is skipped. Safe to call at every start.
     */
    public suspend fun seedStarterTags(): Outcome<Unit>
}
