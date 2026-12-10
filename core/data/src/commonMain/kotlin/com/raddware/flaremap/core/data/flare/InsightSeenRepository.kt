package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.common.Outcome

/**
 * The findings already shown to each person, so that a finding is new once and at most one is new in a day
 * (SPEC D10). A storage failure is `AppError.Storage`.
 */
public interface InsightSeenRepository {
    /**
     * Records the finding as shown on local [day] when it is new and the day has no new finding yet: [InsightClaim].
     * `AppError.Invalid` for a blank or over-long key; `AppError.NotFound` for an unknown person.
     */
    public suspend fun claim(personId: String, ruleKey: String, findingKey: String, day: Long): Outcome<InsightClaim>
}
