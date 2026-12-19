package com.raddware.flaremap.core.data.onboarding

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import org.koin.core.annotation.Single

/**
 * [OnboardingIllnesses] over the `illness` table; its metrics go with it (foreign key). A failure of SQLite
 * itself becomes [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. The write runs
 * on the [ApplicationScope] (MVI-11).
 */
@Single
internal class RoomOnboardingIllnesses(
    private val dao: OnboardingDao,
    private val applicationScope: ApplicationScope,
) : OnboardingIllnesses {
    override suspend fun remove(illnessId: String): Outcome<Unit> = applicationScope.finish {
        try {
            dao.removeIllness(illnessId)
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}
