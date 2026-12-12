package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.Outcome

/**
 * The starter tags the app ships with, as keys (L10N-06). A starter tag has no stored name until someone renames it:
 * it shows `DataStrings.tags` for its key in the app language (owner, 2026-12-10).
 */
public interface StarterTagRepository {
    /** The tags in the order they are offered. `AppError.Unexpected` if the shipped file cannot be read. */
    public suspend fun starterTags(): Outcome<List<StarterTagKey>>
}
