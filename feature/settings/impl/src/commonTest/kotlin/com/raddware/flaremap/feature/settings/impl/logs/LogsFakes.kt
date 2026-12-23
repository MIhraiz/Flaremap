package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.logging.CrashReport
import com.raddware.flaremap.core.logging.CrashReports
import com.raddware.flaremap.core.logging.LogArchive
import com.raddware.flaremap.core.logging.ProblemReport
import com.raddware.flaremap.core.logging.ProblemReports
import com.raddware.flaremap.core.logging.ReportFailure
import com.raddware.flaremap.core.logging.ReportFile
import com.raddware.flaremap.core.platform.ReportMail
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.toast.Toaster
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

internal class FakeLogArchive(var log: String = "line one\n") : LogArchive {
    var readFailure: AppError? = null
    var clearFailure: AppError? = null
    var reads = 0
        private set
    var clears = 0
        private set

    /** Runs before a read answers: a test waits here. */
    var whileReading: suspend () -> Unit = {}

    /** Runs before a clear answers: a test waits here, or leaves the screen. */
    var whileClearing: suspend () -> Unit = {}

    override suspend fun read(): Outcome<String> {
        reads++
        whileReading()
        return readFailure?.let { Outcome.Failure(it) } ?: Outcome.Success(log)
    }

    override suspend fun clear(): Outcome<Unit> {
        clears++
        whileClearing()
        clearFailure?.let { return Outcome.Failure(it) }
        log = ""
        return Outcome.Success(Unit)
    }
}

internal class FakeCrashReports(var crash: CrashReport? = null) : CrashReports {
    var failure: AppError? = null
    var dismissals = 0
        private set

    /** How many deletes of the record ran to their end. */
    var dismissed = 0
        private set

    /** Runs before a delete of the record ends: a test waits here, or leaves the screen. */
    var whileDismissing: suspend () -> Unit = {}

    override suspend fun pending(): Outcome<CrashReport?> =
        failure?.let { Outcome.Failure(it) } ?: Outcome.Success(crash)

    override suspend fun dismiss(): Outcome<Unit> {
        dismissals++
        whileDismissing()
        dismissed++
        return Outcome.Success(Unit)
    }
}

/** [LogRecords] over the fakes, with [logDeletes] on the same application scope. */
internal fun TestScope.logRecords(
    archive: LogArchive,
    crashes: CrashReports,
    mail: ReportMail,
    toaster: Toaster,
    lost: MutableList<Throwable> = mutableListOf(),
): LogRecords {
    val scope = testApplicationScope(lost)
    val deletes = LogDeletes(archive, mail, scope, toaster, TestAppDispatchers(testScheduler))
    return LogRecords(archive, crashes, FakeProblemReports(), mail, deletes, scope)
}

/** An application scope on the test's scheduler; a failure after its caller left goes to [lost]. */
internal fun TestScope.testApplicationScope(lost: MutableList<Throwable> = mutableListOf()): ApplicationScope =
    ApplicationScope(CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))) { lost += it }

/** [LogDeletes] whose application scope and own toasts run on the test's scheduler. */
internal fun TestScope.logDeletes(
    archive: LogArchive,
    mail: ReportMail,
    toaster: Toaster,
    lost: MutableList<Throwable> = mutableListOf(),
): LogDeletes = LogDeletes(archive, mail, testApplicationScope(lost), toaster, TestAppDispatchers(testScheduler))

/** A report whose attachment says what it was built from. */
internal class FakeProblemReports : ProblemReports {
    override fun ofFailure(problem: String, cause: String, failure: ReportFailure): ProblemReport =
        error("Settings reports the log only")

    override fun ofLog(log: String, crash: CrashReport?): ProblemReport = reportOf(log, crash)
}

internal fun reportOf(log: String, crash: CrashReport? = null): ProblemReport = ProblemReport(
    to = "report@example.org",
    subject = "Sample subject",
    body = "Sample body",
    attachment = ReportFile("report.txt", "crash=${crash?.appVersion}\n$log"),
)
