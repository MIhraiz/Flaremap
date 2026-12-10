package com.raddware.flaremap.core.data.flare

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import org.koin.core.annotation.Single

/**
 * [InsightSeenRepository] over `insight_seen`. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is not caught. A claim runs on the [ApplicationScope] (MVI-11).
 */
@Single
internal class RoomInsightSeenRepository(private val dao: FlareDao, private val applicationScope: ApplicationScope) :
    InsightSeenRepository {
    override suspend fun claim(
        personId: String,
        ruleKey: String,
        findingKey: String,
        day: Long,
    ): Outcome<InsightClaim> = applicationScope.finish {
        try {
            when {
                !dao.personExists(personId) -> Outcome.Failure(AppError.NotFound)
                !FlareRules.keyFits(ruleKey) || !FlareRules.keyFits(findingKey) -> Outcome.Failure(AppError.Invalid)
                else -> Outcome.Success(dao.claimFinding(InsightSeenEntity(personId, ruleKey, findingKey, day)))
            }
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}
