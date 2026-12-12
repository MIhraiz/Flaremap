package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome

/**
 * [StarterTagRepository] over a starter tag file's [text]. A file that does not parse is a defect of what was shipped,
 * so it is `AppError.Unexpected` rather than `Invalid`.
 */
internal class JsonStarterTagRepository(private val text: String) : StarterTagRepository {
    override suspend fun starterTags(): Outcome<List<StarterTagKey>> =
        when (val parsed = StarterTagParser.parse(text)) {
            is Outcome.Success -> parsed
            is Outcome.Failure -> Outcome.Failure(AppError.Unexpected)
        }
}
