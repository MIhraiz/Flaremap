package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastCenter
import com.raddware.flaremap.core.toast.ToastModule
import com.raddware.flaremap.core.toast.ToastStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.koin.core.annotation.KoinApplication
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds

@KoinApplication(modules = [ToastModule::class])
internal class UndoOfferTestApplication

/** An undo offer does not outlive the person it was made for (UI-11, ADR 0011). */
@OptIn(ExperimentalCoroutinesApi::class)
class UndoOfferOnPersonSwitchTest {
    private val opening = FakeDataOpening()
    private val people = FakePersonRepository()
    private val activePerson = FakeActivePerson(people)
    private val logger = RecordingLogger()
    private val center = koinApplication<UndoOfferTestApplication>().koin.get<ToastCenter>()

    private suspend fun person(name: String): Person {
        val accent = Accent.entries.first()
        val details = PersonDetails(name, accent, IdentityShape.entries.first(), Relation.CaredFor)
        return assertIs<Outcome.Success<Person>>(people.create(details)).value
    }

    private fun undoOffer() = center.show(Toast.Undo(ShellMessage.PressBackAgainToExit, {}))

    @Test
    fun switchingThePersonEndsTheOpenUndoOfferButNotAPlainToast() = runTest(UnconfinedTestDispatcher()) {
        person("Ana")
        val second = person("Ben")
        val offer = undoOffer()
        val plain = center.show(Toast.Info(ShellMessage.PressBackAgainToExit))
        backgroundScope.launch { UndoOfferOnPersonSwitch(activePerson, opening, center, logger).follow() }
        assertEquals(ToastStatus.Showing, offer.status, "The first person read changes nothing")

        activePerson.select(second.id)

        assertEquals(ToastStatus.Ended, offer.status)
        assertEquals(ToastStatus.Showing, plain.status)
    }

    @Test
    fun selectingTheSamePersonAgainKeepsTheOffer() = runTest(UnconfinedTestDispatcher()) {
        val first = person("Ana")
        activePerson.select(first.id)
        val offer = undoOffer()
        backgroundScope.launch { UndoOfferOnPersonSwitch(activePerson, opening, center, logger).follow() }

        activePerson.select(first.id)

        assertEquals(ToastStatus.Showing, offer.status)
    }

    @Test
    fun renamingTheActivePersonKeepsTheOffer() = runTest(UnconfinedTestDispatcher()) {
        val first = person("Ana")
        val offer = undoOffer()
        backgroundScope.launch { UndoOfferOnPersonSwitch(activePerson, opening, center, logger).follow() }

        people.update(first.id, PersonDetails("Anna", first.accent, first.shape, first.relation))

        assertEquals(ToastStatus.Showing, offer.status)
    }

    @Test
    fun aFailedReadKeepsTheOfferAndIsLoggedWithoutUserData() = runTest(UnconfinedTestDispatcher()) {
        person("Ana")
        val offer = undoOffer()
        activePerson.failure = AppError.Storage

        backgroundScope.launch { UndoOfferOnPersonSwitch(activePerson, opening, center, logger).follow() }

        assertEquals(ToastStatus.Showing, offer.status)
        val expected = RecordingLogger.Entry(
            RecordingLogger.Level.Warn,
            LogTag.App,
            UndoOfferEvent.ActivePersonUnreadable,
        )
        assertEquals(listOf(expected), logger.entries)
    }

    /** ADR 0015: the read would fail, and be logged, if it came before the data is open. */
    @Test
    fun thePersonIsNotReadUntilTheDataIsOpen() = runTest(UnconfinedTestDispatcher()) {
        person("Ana")
        activePerson.failure = AppError.Storage
        val late = FakeDataOpening(DataState.Refused(StorageCause.Damaged, detail = null))
        backgroundScope.launch { UndoOfferOnPersonSwitch(activePerson, late, center, logger).follow() }
        advanceTimeBy(ActivePersonRetryDelay * 2)
        assertEquals(emptyList(), logger.entries)

        late.arrive(DataState.Opened(StartPoint.App))

        assertEquals(1, logger.entries.size)
    }

    @Test
    fun aSwitchAfterAFailedReadStillEndsTheOffer() = runTest(UnconfinedTestDispatcher()) {
        person("Ana")
        val second = person("Ben")
        activePerson.failure = AppError.Storage
        backgroundScope.launch { UndoOfferOnPersonSwitch(activePerson, opening, center, logger).follow() }
        activePerson.failure = null
        advanceTimeBy(ActivePersonRetryDelay + 1.milliseconds)
        val offer = undoOffer()

        activePerson.select(second.id)

        assertEquals(ToastStatus.Ended, offer.status)
    }
}
