package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.data.checkin.CheckInRules
import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.localization.AppLanguage

/** A meal that passed [MealRules.validate], with the local day to store. */
public class ValidMeal internal constructor(public val details: MealDetails, public val localDay: Long)

/**
 * What the data layer requires of a meal or a usual meal, in one place so the Room repositories and the fakes agree.
 */
public object MealRules {
    public const val MAX_NAME: Int = 80
    public const val MAX_TAGS: Int = 30

    /** How many distinct meals "Recent" shows (owner, 2026-12-09, Q11b). */
    public const val RECENT_COUNT: Int = 10

    /**
     * The meal as it will be stored with its local day, or `null` when it cannot be saved: a name longer than
     * [MAX_NAME], a repeated tag or one not in [knownTagIds], more than [MAX_TAGS] tags, an unknown zone, or a day
     * outside today and the [CheckInRules.BACKFILL_DAYS] days before it (owner, 2026-12-09, Q11c: the same rule as a
     * sheet). An edit passes the stored day as [previousDay]; that day stays allowed however old it is.
     */
    public fun validate(
        details: MealDetails,
        now: kotlin.time.Instant,
        knownTagIds: Set<String>,
        previousDay: Long? = null,
    ): ValidMeal? {
        val name = details.name?.trim()?.takeIf { it.isNotEmpty() }
        val day = CheckInRules.localDay(details.time, details.zoneId)
        val today = CheckInRules.localDay(now, details.zoneId)
        val dayAllowed = day != null && today != null && (day == previousDay || CheckInRules.withinBackfill(day, today))
        val fits = (name?.length ?: 0) <= MAX_NAME && tagsFit(details.tagIds, knownTagIds)
        return if (day != null && dayAllowed && fits) {
            ValidMeal(details.copy(name = name), day)
        } else {
            null
        }
    }

    /** The usual meal as it will be stored, or `null` when the name is blank or too long or a tag does not fit. */
    public fun validateUsual(details: UsualMealDetails, knownTagIds: Set<String>): UsualMealDetails? {
        val name = details.name.trim()
        return details.copy(name = name).takeIf {
            name.isNotEmpty() && name.length <= MAX_NAME && tagsFit(details.tagIds, knownTagIds)
        }
    }

    /**
     * The meals "Recent" shows: from [newestFirst], the first [RECENT_COUNT] that differ from every one before them.
     * Two meals are the same when they have the same name (ignoring case, `null` being its own), portion and set of
     * tags; the time, the place and the person's other details do not matter.
     */
    public fun recent(newestFirst: List<Meal>): List<Meal> =
        newestFirst.distinctBy { it.signature() }.take(RECENT_COUNT)

    private fun tagsFit(tagIds: List<String>, known: Set<String>) =
        tagIds.size <= MAX_TAGS && tagIds.size == tagIds.toSet().size && known.containsAll(tagIds)

    private fun Meal.signature() = Triple(name?.lowercase(), portion, tagIds.toSet())
}

/** What the data layer requires of a food tag's name. */
public object TagRules {
    public const val MAX_NAME: Int = 40

    /** The name as stored: trimmed, or `null` when it is blank or longer than [MAX_NAME]. */
    public fun validName(name: String): String? = name.trim().takeIf { it.isNotEmpty() && it.length <= MAX_NAME }

    /** The key two names are compared by: the name in lower case. A tag cannot be added or renamed to a taken key. */
    public fun key(name: String): String = name.trim().lowercase()

    /** The name [tag] shows in [language] while nobody has renamed it (owner, 2026-12-10). */
    public fun starterName(tag: StarterTagKey, language: AppLanguage): String = dataStrings(language).tags.tag(tag)

    /**
     * The starter tags that, while not renamed, own the name of [nameKey] in some language. An unrenamed starter tag
     * owns its name in every language, so a typed name may take none of them, whatever the app language is now
     * (owner, 2026-12-11): otherwise a change of language would show two tags with one name.
     */
    public fun startersNamed(nameKey: String): List<StarterTagKey> = StarterTagKey.entries.filter { tag ->
        AppLanguage.entries.any { key(starterName(tag, it)) == nameKey }
    }

    /** Whether one of [nameKeys] (typed names) is a name [tag] owns in some language while not renamed. */
    public fun isStarterNameTaken(tag: StarterTagKey, nameKeys: Set<String>): Boolean =
        AppLanguage.entries.any { key(starterName(tag, it)) in nameKeys }
}
