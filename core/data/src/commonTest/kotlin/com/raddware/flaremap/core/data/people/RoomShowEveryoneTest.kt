package com.raddware.flaremap.core.data.people

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.SettingDao
import com.raddware.flaremap.core.data.SettingEntity
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.checkin.RoomTransactionRunner
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** S767: showing everyone and storing the setting are one transaction on a real database. */
class RoomShowEveryoneTest {
    @Test
    fun everyoneIsShownAndTheSettingIsStoredTogether() = withDatabase { database ->
        val hidden = hideSomeone(database)

        val result = showEveryone(database).andStore(SettingKey.LockOn, OFF)

        assertEquals(Outcome.Success(Unit), result)
        assertEquals(listOf(false, false), database.hiddenFlags(), "was hidden: $hidden")
        assertEquals(OFF, database.lockOn())
    }

    @Test
    fun aFailedSettingWriteAfterTheUnhideKeepsNeither() = withDatabase { database ->
        hideSomeone(database)
        val failing = object : SettingDao by database.settingDao() {
            override suspend fun upsert(setting: SettingEntity) = sqliteFailure()
        }

        val result = showEveryone(database, failing).andStore(SettingKey.LockOn, OFF)

        assertEquals(Outcome.Failure(AppError.Storage), result)
        assertEquals(listOf(false, true), database.hiddenFlags())
        assertNull(database.lockOn())
    }

    @Test
    fun aCallerCancelledBetweenTheTwoWritesStillGetsBoth() = withDatabase { database ->
        hideSomeone(database)
        val reached = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        val gated = object : SettingDao by database.settingDao() {
            override suspend fun upsert(setting: SettingEntity) {
                reached.complete(Unit)
                gate.await()
                database.settingDao().upsert(setting)
            }
        }
        val write = showEveryone(database, gated)
        val caller = foreground().launch { write.andStore(SettingKey.LockOn, OFF) }
        runCurrent()
        assertTrue(reached.isCompleted, "the unhide ran and the setting write is waiting")

        caller.cancel()
        gate.complete(Unit)
        advanceUntilIdle()

        assertTrue(caller.isCancelled)
        assertEquals(listOf(false, false), database.hiddenFlags())
        assertEquals(OFF, database.lockOn())
    }

    private fun TestScope.showEveryone(database: AppDatabase, settings: SettingDao = database.settingDao()) =
        RoomShowEveryone(database.personEditDao(), settings, RoomTransactionRunner(database), applicationScope())

    /** Sam ("Me") and Alex, with Alex hidden; returns Alex's id. */
    private suspend fun TestScope.hideSomeone(database: AppDatabase): String {
        val people = RoomPersonRepository(
            database.personDao(),
            database.personEditDao(),
            SequentialIdGenerator("p"),
            TestClock(),
            applicationScope(),
        )
        people.create(SAM).value()
        val alex = people.create(ALEX).value()
        people.setHidden(alex.id, hidden = true).value()
        return alex.id
    }

    private companion object {
        const val OFF = "off"
    }
}

/** Everyone's hidden flag, in position order. */
private suspend fun AppDatabase.hiddenFlags(): List<Boolean> = personDao().observeAll().first().map { it.hidden }

/** The stored text of the lock's setting, or `null`. */
private suspend fun AppDatabase.lockOn(): String? = settingDao().observe(SettingKey.LockOn.storedName).first()
