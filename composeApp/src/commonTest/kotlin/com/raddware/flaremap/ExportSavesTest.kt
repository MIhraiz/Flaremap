package com.raddware.flaremap

import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.testing.FakeUnlockGate
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.toast.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the app tells of an export whose screen was left before it ended (S944, S951). */
class ExportSavesTest {
    private val toaster = RecordingToaster()
    private val gate = FakeUnlockGate()
    private val file = ExportFile("flaremap.zip", isWanted = { false }) {}
    private val logger = RecordingLogger()
    private val lost = mutableListOf<Throwable>()
    private val languages = object : LanguageSource {
        override val language = MutableStateFlow(AppLanguage.English)
    }
    private val failed = ExportMessage.DidNotFinish

    /** How often the dialog was opened. */
    private var dialogs = 0

    private fun TestScope.saves(): ExportSaves {
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        return ExportSaves(
            ApplicationScope(scope) { lost += it },
            TestAppDispatchers(testScheduler),
            gate,
            languages,
            toaster,
            logger,
        )
    }

    /** Asks for a save, leaves while its dialog is open and only then lets [answer] end it. */
    private fun TestScope.leaveThenAnswer(answer: () -> ExportResult) {
        val before = toaster.shown.size
        val chosen = CompletableDeferred<Unit>()
        val saves = saves()
        val caller = Job()
        CoroutineScope(caller + StandardTestDispatcher(testScheduler)).launch {
            saves.finish(file) {
                dialogs++
                chosen.await()
                answer()
            }
        }
        advanceUntilIdle()
        caller.cancel()
        advanceUntilIdle()
        assertEquals(before, toaster.shown.size)
        chosen.complete(Unit)
        advanceUntilIdle()
    }

    private fun TestScope.tryAgain(nth: Int = 0) {
        checkNotNull((toaster.shown[nth] as Toast.Error).action).onAction()
        advanceUntilIdle()
    }

    private val messages get() = toaster.shown.map { it.message }

    @Test
    fun aCallerThatWaitsGetsEveryResultAndNothingIsShown() = runTest {
        val saves = saves()
        val results =
            listOf(ExportResult.Saved, ExportResult.Cancelled, ExportResult.NotSaved, ExportResult.NotAvailable)

        assertEquals(results, results.map { result -> saves.finish(file) { result } })
        assertEquals(ExportResult.NotSaved, saves.finish(file) { error("a bug") })
        assertEquals(ExportResult.NotSaved, saves.finish(file) { throw CancellationException("given up") })
        advanceUntilIdle()

        assertEquals(emptyList(), toaster.shown)
        assertEquals(emptyList(), lost)
    }

    @Test
    fun aSaveThatWorkedAfterItsScreenWasLeftIsTold() = runTest {
        leaveThenAnswer { ExportResult.Saved }

        assertEquals(listOf<Toast>(Toast.Info(ExportMessage.Saved)), toaster.shown)
    }

    @Test
    fun aDialogClosedAfterItsScreenWasLeftSaysNothing() = runTest {
        leaveThenAnswer { ExportResult.Cancelled }

        assertEquals(emptyList(), toaster.shown)
    }

    /** One toast for each, whichever way it failed; a throw never reaches the application scope's log. */
    @Test
    fun everyFailureAfterItsScreenWasLeftIsAnErrorWithTryAgain() = runTest {
        leaveThenAnswer { ExportResult.NotSaved }
        leaveThenAnswer { ExportResult.NotAvailable }
        leaveThenAnswer { error("a bug") }

        assertEquals(listOf<LocalizedText>(failed, failed, failed), messages)
        assertEquals(3, toaster.shown.count { (it as Toast.Error).action?.label == ExportMessage.TryAgain })
        assertEquals(emptyList(), lost)
    }

    /** "Try again" opens the dialog again for the same file and tells how that ended, as often as it fails. */
    @Test
    fun tryAgainSavesAgainAndTellsItsOwnEnd() = runTest {
        val answers = ArrayDeque(listOf(ExportResult.NotSaved, ExportResult.NotSaved, ExportResult.Saved))
        leaveThenAnswer { answers.removeFirst() }
        assertEquals(1, dialogs)

        tryAgain()
        assertEquals(listOf<LocalizedText>(failed, failed), messages)
        tryAgain(1)

        assertEquals(3, dialogs)
        assertEquals(listOf<LocalizedText>(failed, failed, ExportMessage.Saved), messages)
        assertEquals(2, gate.reasons.size)
    }

    /**
     * SEC-01: a save that throws is logged by the type only, because the message and the causes may hold the path the
     * user chose, with the name of a person in it. The same while the screen waits, after it was left and from a toast.
     */
    @Test
    fun aSaveThatThrowsIsLoggedByItsTypeOnly() = runTest {
        val path = "C:\\Users\\Sara\\Sara's export.zip"
        val save = { throw IllegalArgumentException("Illegal char <:> in $path", IllegalStateException(path)) }

        saves().finish(file) { save() }
        leaveThenAnswer(save)
        tryAgain()

        assertEquals(3, logger.entries.size)
        for (entry in logger.entries) {
            val logged = generateSequence(entry.cause) { it.cause }.toList()
            assertEquals(ExportEvent.SaveFailed, entry.event)
            assertEquals(listOf(IllegalArgumentException::class.qualifiedName), logged.map { it.message })
        }
        assertEquals(emptyList(), lost)
    }

    /** A second save that throws is told and logged, and never ends the app. */
    @Test
    fun aTryAgainThatThrowsIsToldAndLogged() = runTest {
        var calls = 0
        leaveThenAnswer { if (calls++ == 0) ExportResult.NotSaved else error("/a/path.zip") }

        tryAgain()

        assertEquals(listOf<LocalizedText>(failed, failed), messages)
        val entry = logger.entries.single()
        assertEquals(LogTag.App, entry.tag)
        assertEquals(ExportEvent.SaveFailed, entry.event)
    }

    /** A save given up from outside, such as a dialog whose window closed, is told too: "Try again" never just ends. */
    @Test
    fun aTryAgainThatIsCancelledFromOutsideIsTold() = runTest {
        var calls = 0
        leaveThenAnswer { if (calls++ == 0) ExportResult.NotSaved else throw CancellationException("gone") }

        tryAgain()

        assertEquals(listOf<LocalizedText>(failed, failed), messages)
        assertEquals(ExportEvent.SaveFailed, logger.entries.single().event)
    }

    /** "Try again" saves a copy that is always wanted: the user asked for it right then, wherever they are. */
    @Test
    fun tryAgainSavesACopyThatIsAlwaysWanted() = runTest {
        val wanted = mutableListOf<Boolean>()
        val given = mutableListOf<ExportFile>()
        val saves = saves()
        val caller = Job()
        CoroutineScope(caller + StandardTestDispatcher(testScheduler)).launch {
            saves.finish(file) {
                given += it
                wanted += it.isWanted()
                ExportResult.NotSaved.also { if (wanted.size == 1) caller.cancel() }
            }
        }
        advanceUntilIdle()

        tryAgain()

        assertEquals(listOf(false, true), wanted)
        assertEquals(listOf(file.name, file.name), given.map { it.name })
        assertEquals(file.writeTo, given.last().writeTo)
    }

    /** An unlock that breaks opens no dialog, and is told and logged by its type as well. */
    @Test
    fun anUnlockThatThrowsIsToldAndLogged() = runTest {
        leaveThenAnswer { ExportResult.NotSaved }
        gate.whileAsked = { throw IllegalArgumentException("Sara") }

        tryAgain()

        assertEquals(1, dialogs)
        assertEquals(listOf<LocalizedText>(failed, failed), messages)
        assertEquals(IllegalArgumentException::class.qualifiedName, logger.entries.single().cause?.message)
    }

    /** S874: "Try again" asks for the unlock first; a closed prompt opens no dialog. */
    @Test
    fun tryAgainAsksForTheUnlockWhileTheLockIsOn() = runTest {
        leaveThenAnswer { ExportResult.NotSaved }
        gate.nextAnswer = UnlockResult.Cancelled

        tryAgain()
        assertEquals(1, dialogs)
        assertEquals(1, toaster.shown.size)

        gate.nextAnswer = UnlockResult.Unlocked
        tryAgain()

        assertEquals(2, dialogs)
        val reason = EnglishAppStrings.settings.stored.export
        assertEquals(listOf(reason, reason), gate.reasons)
    }

    /** No dialog opens when the unlock cannot be asked for, or when it is not known whether the lock is on. */
    @Test
    fun tryAgainOpensNoDialogWithoutAnUnlock() = runTest {
        leaveThenAnswer { ExportResult.NotSaved }

        gate.nextAnswer = UnlockResult.NoCredential
        tryAgain()
        gate.nextAnswer = UnlockResult.NotAvailable
        tryAgain()
        gate.nextAnswer = null
        tryAgain()

        assertEquals(1, dialogs)
        val told = listOf<LocalizedText>(failed, ExportMessage.NoScreenLock, ExportMessage.LockNotAvailable, failed)
        assertEquals(told, messages)
    }

    /** The texts are the screen's own, in the language they are drawn in. */
    @Test
    fun theTextsAreTheScreensOwn() {
        val arabic = ArabicAppStrings.settings
        val texts = ExportMessage.entries.map { it.resolve(AppLanguage.Arabic) }

        assertEquals(
            listOf(
                arabic.stored.exportSaved,
                arabic.stored.exportFailedToast,
                arabic.tryAgain,
                arabic.privacy.noScreenLock,
                arabic.privacy.lockNotAvailableToast,
            ),
            texts,
        )
    }
}
