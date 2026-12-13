package com.raddware.flaremap.core.data.people

import androidx.room3.executeSQL
import androidx.room3.useWriterConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.appDatabaseBuilder
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.random.Random

internal val SAM = PersonDetails("Sam", Accent.Rose, IdentityShape.Arch, Relation.Me)
internal val ALEX = PersonDetails("Alex", Accent.Blue, IdentityShape.Pill, Relation.CaredFor)

/** A real database in a new file under the working directory's `build`, with queries on the test scheduler. */
internal fun withDatabase(block: suspend TestScope.(AppDatabase) -> Unit) = runTest {
    val database = appDatabaseBuilder("build/people-test-${Random.nextLong()}.db")
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(TestAppDispatchers(testScheduler).io)
        .build()
    try {
        block(database)
    } finally {
        database.close()
    }
}

/** Runs [sql] on the database's writer connection, outside any DAO. */
internal suspend fun AppDatabase.execute(sql: String) = useWriterConnection { it.executeSQL(sql) }

/** An application scope that ends with the test, on its scheduler (TEST-02). */
internal fun TestScope.applicationScope() = ApplicationScope(foreground()) {}

/** A scope that ends with the test but whose work `advanceUntilIdle` runs, unlike `backgroundScope`'s. */
internal fun TestScope.foreground() =
    CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + TestAppDispatchers(testScheduler).io)

/** The value of a success; fails the test on a failure. */
internal fun <T> Outcome<T>.value(): T = when (this) {
    is Outcome.Success -> value
    is Outcome.Failure -> error("expected a success, got $error")
}

/**
 * A genuine [androidx.sqlite.SQLiteException], raised by the bundled driver on invalid SQL: its constructor is
 * restricted to the library group, so a test does not create one itself.
 */
internal fun sqliteFailure(): Nothing = BundledSQLiteDriver().open(":memory:").use { connection ->
    connection.prepare("SELECT FROM nothing").close()
    error("the invalid statement was accepted")
}
