package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.Outcome

/** One tag of the starter set. [key] never changes; [name] is what is shown until the user renames the tag. */
public data class StarterTag(val key: String, val name: String)

/** The starter tags the app ships with. */
public interface StarterTagRepository {
    /** The tags in the order they are offered. `AppError.Unexpected` if the shipped file cannot be read. */
    public suspend fun starterTags(): Outcome<List<StarterTag>>
}
