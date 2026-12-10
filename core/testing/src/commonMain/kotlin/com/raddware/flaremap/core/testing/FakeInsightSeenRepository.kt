package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.flare.FlareRules
import com.raddware.flaremap.core.data.flare.InsightClaim
import com.raddware.flaremap.core.data.flare.InsightSeenRepository

/**
 * An [InsightSeenRepository] in memory for feature tests, with the same rules as the real one. With [people] an
 * unknown person is `AppError.NotFound`; without it every id is accepted. Set [failure] to make every call fail
 * with it.
 */
public class FakeInsightSeenRepository(private val people: FakePersonRepository? = null) : InsightSeenRepository {
    private val seen = mutableListOf<Seen>()

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    private data class Seen(val personId: String, val ruleKey: String, val findingKey: String, val day: Long)

    override suspend fun claim(
        personId: String,
        ruleKey: String,
        findingKey: String,
        day: Long,
    ): Outcome<InsightClaim> {
        val error = failure
        val taken = seen.firstOrNull { it.personId == personId && it.day == day }
        val before = seen.any { it.personId == personId && it.ruleKey == ruleKey && it.findingKey == findingKey }
        return when {
            error != null -> Outcome.Failure(error)

            people != null && people.people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            !FlareRules.keyFits(ruleKey) || !FlareRules.keyFits(findingKey) -> Outcome.Failure(AppError.Invalid)

            before -> Outcome.Success(InsightClaim.AlreadySeen)

            taken != null -> Outcome.Success(InsightClaim.DayTaken(taken.ruleKey, taken.findingKey))

            else -> {
                seen += Seen(personId, ruleKey, findingKey, day)
                Outcome.Success(InsightClaim.Claimed)
            }
        }
    }
}
