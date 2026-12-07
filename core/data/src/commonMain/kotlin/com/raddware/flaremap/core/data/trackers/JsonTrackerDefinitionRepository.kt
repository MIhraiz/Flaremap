package com.raddware.flaremap.core.data.trackers

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome

/**
 * [TrackerDefinitionRepository] over a definition file's [text]. A file that does not parse is a defect of what was
 * shipped, so it is `AppError.Unexpected` rather than `Invalid`.
 */
internal class JsonTrackerDefinitionRepository(private val text: String) : TrackerDefinitionRepository {
    override suspend fun definitions(): Outcome<List<TrackerDefinition>> =
        when (val parsed = TrackerParser.parse(text)) {
            is Outcome.Success -> parsed
            is Outcome.Failure -> Outcome.Failure(AppError.Unexpected)
        }
}
