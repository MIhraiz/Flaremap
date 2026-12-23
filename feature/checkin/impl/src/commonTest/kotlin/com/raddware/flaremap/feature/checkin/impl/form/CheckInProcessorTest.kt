package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.CheckInRepository
import com.raddware.flaremap.core.data.checkin.CheckInSave
import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.data.checkin.EntrySource
import com.raddware.flaremap.core.data.checkin.MetricReading
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakeCheckInRepository
import com.raddware.flaremap.core.testing.FakeIllnessRepository
import com.raddware.flaremap.core.testing.FakeMetricRepository
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeTimeZoneSource
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.testing.TestClock
import com.raddware.flaremap.feature.checkin.api.CheckInNavigation
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.checkin.impl.FakeCheckInNavigation
import com.raddware.flaremap.feature.checkin.impl.FakeCheckInNavigation.Call
import com.raddware.flaremap.feature.checkin.impl.RecordingToaster
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private typealias Harness = StoreHarness<CheckInState, CheckInIntent, CheckInPartial, Nothing>

private const val OPENING = 3
private val CLOSED = listOf<Call>(Call.CloseCheckIn(OPENING))

private fun metric(name: String, type: MetricType, required: Boolean = true) = MetricDetails(
    type = type,
    name = name,
    required = required,
    direction = if (type.hasDirection) MetricDirection.Lower else MetricDirection.None,
    unit = null,
)

/** The check-in's Processor, Reducer, policy and source on a real Store, over the fake repositories. */
class CheckInProcessorTest {
    private val clock = TestClock(Instant.parse("2026-12-20T08:00:00Z"))
    private val people = FakePersonRepository()
    private val active = FakeActivePerson(people)
    private val illnesses = FakeIllnessRepository(clock = clock, people = people)
    private val metrics = FakeMetricRepository(illnesses)
    private val checkIns = FakeCheckInRepository(illnesses, clock = clock, people = people)
    private val writes = HeldWrites(checkIns)
    private val offered = OfferedIllnesses(people, illnesses, metrics, checkIns)
    private val toaster = RecordingToaster()

    /** The scheduler of the test that reads it. */
    private val TestScope.source: CheckInSource
        get() {
            val scope = ApplicationScope(CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))) {}
            val saves = CheckInSaves(writes, scope, TestAppDispatchers(testScheduler), toaster)
            return RepositoryCheckInSource(active, offered, saves, clock, FakeTimeZoneSource("Asia/Amman"))
        }
    private val navigation = FakeCheckInNavigation()

    private fun TestScope.open(
        source: CheckInSource = this.source,
        navigation: CheckInNavigation = this@CheckInProcessorTest.navigation,
    ): Harness = StoreHarness(
        this,
        CheckInState(),
        StoreLogic(
            CheckInProcessor(CheckInRoute(opening = OPENING), source, navigation),
            CheckInReducer,
            ::checkInPolicy,
        ),
        startIntents = listOf<CheckInIntent>(CheckInIntent.Load),
    ).also { advanceUntilIdle() }

    private fun TestScope.send(harness: Harness, vararg intents: CheckInIntent) {
        intents.forEach(harness::dispatch)
        advanceUntilIdle()
    }

    private suspend fun person(name: String, relation: Relation = Relation.CaredFor): Person {
        assertIs<Outcome.Success<*>>(people.create(PersonDetails(name, Accent.Rose, IdentityShape.Pill, relation)))
        return people.people.last()
    }

    private suspend fun illness(person: Person, name: String, vararg metrics: MetricDetails): Illness {
        val details = IllnessDetails(name, Accent.Blue, IdentityShape.Arch)
        val created = assertIs<Outcome.Success<MetricSave<Illness>>>(
            illnesses.create(person.id, details, metrics.toList()),
        )
        return assertIs<MetricSave.Saved<Illness>>(created.value).value
    }

    private fun id(metric: String) = illnesses.metrics.single { it.name == metric && !it.isRetired }.id

    /** Saves [readings], by metric name, for the illness, [daysAgo] days before now. */
    private suspend fun logged(
        person: Person,
        illness: Illness,
        vararg readings: Pair<String, ReadingValue>,
        daysAgo: Int = 1,
    ) {
        val entry = EntryDetails(
            illness.id,
            EntrySource.Sheet,
            readings.map { (name, value) -> MetricReading(id(name), value) },
        )
        val sheet = CheckInDetails(
            time = clock.now() - daysAgo.days,
            zoneId = "Asia/Amman",
            note = null,
            travel = false,
            stress = false,
            entries = listOf(entry),
        )
        assertIs<CheckInSave.Saved>(assertIs<Outcome.Success<CheckInSave>>(checkIns.create(person.id, sheet)).value)
    }

    private val Harness.values get() = state.form.values

    // Loading

    /** Only the active person's active illnesses, with the required metrics that have an input, in their order. */
    @Test
    fun itOffersThePersonsOwnIllnessesAndTheirRequiredMetrics() = runTest {
        val sam = person("Sam")
        val mia = person("Mia", Relation.Me)
        illness(mia, "Migraine", metric("Pain", MetricType.Scale))
        illnesses.archive(illness(sam, "Acne", metric("Spots", MetricType.Count)).id)
        val eczema = illness(
            sam,
            "Eczema",
            metric("Itch", MetricType.Scale),
            metric("Photo", MetricType.Photo),
            metric("Mood", MetricType.Scale, required = false),
            metric("Where", MetricType.BodyArea),
            metric("Notes", MetricType.Note),
        )
        illness(sam, "IBS", metric("Stool", MetricType.Bristol))
        active.select(sam.id)

        val state = open().state

        assertEquals(ScreenPhase.Content(), state.phase)
        assertEquals(CheckInPerson(sam.id, "Sam", isMe = false), state.person)
        assertEquals(listOf("Eczema", "IBS"), state.illnesses.map { it.name })
        assertEquals(
            listOf(
                CheckInMetric(id("Itch"), "Itch", MetricType.Scale, unit = null),
                CheckInMetric(id("Notes"), "Notes", MetricType.Note, unit = null),
            ),
            state.illnesses.first().metrics,
        )
        assertEquals(listOf(eczema.id), state.selected.map { it.id })
        assertEquals(emptyMap(), state.form.values)
    }

    @Test
    fun itFillsTheValuesOfTheLastEntryAndABandStaysABand() = runTest {
        val me = person("Mia", Relation.Me)
        val eczema = illness(me, "Eczema", metric("Itch", MetricType.Scale), metric("Slept well", MetricType.YesNo))
        val band = ReadingValue.Number(7.0, band = true)
        logged(me, eczema, "Itch" to band)

        val harness = open()

        assertEquals(true, harness.state.person?.isMe)
        assertEquals(mapOf<String, ReadingValue>(id("Itch") to band), harness.values)
        assertEquals(false, harness.state.isChanged)
        send(harness, CheckInIntent.Save)
        assertEquals(listOf(MetricReading(id("Itch"), band)), checkIns.checkIns.last().entries.single().readings)
    }

    /** "Add illness" opens the templates; the illness added there is in the check-in without another load. */
    @Test
    fun noIllnessIsEmptyAndOneAddedMeanwhileShowsSelected() = runTest {
        val sam = person("Sam")
        val harness = open()
        assertEquals(ScreenPhase.Empty, harness.state.phase)

        send(harness, CheckInIntent.AddIllness)
        assertEquals(listOf<Call>(Call.AddIllness), navigation.calls)
        illness(sam, "Eczema", metric("Itch", MetricType.Scale))
        advanceUntilIdle()

        assertEquals(ScreenPhase.Content(), harness.state.phase)
        assertEquals(listOf("Eczema"), harness.state.selected.map { it.name })
    }

    @Test
    fun withNobodyThereIsNoIllness() = runTest {
        assertEquals(CheckInState(phase = ScreenPhase.Empty), open().state)
    }

    /** UI-16: each read that fails is the check-in's own failure, and "Try again" loads it. */
    @Test
    fun aReadThatFailsIsItsOwnErrorAndLoadingAgainWorks() = runTest {
        illness(person("Sam"), "Eczema", metric("Itch", MetricType.Scale))
        val failures = mapOf<String, (AppError?) -> Unit>(
            "person" to { active.failure = it },
            "illnesses" to { illnesses.failure = it },
            "metrics" to { metrics.failure = it },
            "last entry" to { checkIns.failure = it },
        )
        for ((read, fail) in failures) {
            fail(AppError.Storage)
            val harness = open()
            assertEquals(ScreenPhase.Error(CheckInFailure.DidNotLoad), harness.state.phase, read)

            fail(null)
            send(harness, CheckInIntent.Load)
            assertEquals(ScreenPhase.Content(), harness.state.phase, read)
        }
    }

    // Saving

    @Test
    fun saveStoresEverySelectedIllnessInOneSheetAboutNowAndCloses() = runTest {
        val sam = person("Sam")
        val eczema = illness(sam, "Eczema", metric("Itch", MetricType.Scale), metric("Notes", MetricType.Note))
        val ibs = illness(sam, "IBS", metric("Stool", MetricType.Bristol))
        val harness = open()

        send(
            harness,
            CheckInIntent.ToggleIllness(ibs.id),
            CheckInIntent.ChangeValue(id("Itch"), numberValue(0)),
            CheckInIntent.ChangeValue(id("Notes"), ReadingValue.Text(" dry ")),
        )
        send(harness, CheckInIntent.Save)

        val sheet = checkIns.checkIns.single()
        assertEquals(sam.id, sheet.personId)
        assertEquals(clock.now(), sheet.time)
        assertEquals("Asia/Amman", sheet.zoneId)
        assertEquals(
            listOf(
                eczema.id to listOf(
                    MetricReading(id("Itch"), numberValue(0)),
                    MetricReading(id("Notes"), ReadingValue.Text("dry")),
                ),
                ibs.id to emptyList(),
            ),
            sheet.entries.map { it.illnessId to it.readings },
        )
        assertEquals(CheckInStep.Left, harness.state.step)
        assertEquals(CLOSED, navigation.calls)
    }

    @Test
    fun saveWithNoIllnessSelectedDoesNothing() = runTest {
        val eczema = illness(person("Sam"), "Eczema", metric("Itch", MetricType.Scale))
        val harness = open()

        send(harness, CheckInIntent.ToggleIllness(eczema.id))
        send(harness, CheckInIntent.Save)

        assertEquals(emptyList(), checkIns.checkIns)
        assertEquals(CheckInStep.Editing, harness.state.step)
        assertEquals(null, harness.state.error, "Nothing was sent, so nothing was refused")
        assertEquals(emptyList(), navigation.calls)
    }

    /** While the save runs the form is closed to changes, a second Save stores nothing and Back waits (MVI-11). */
    @Test
    fun whileItSavesNothingChangesNothingIsSavedTwiceAndBackWaits() = runTest {
        illness(person("Sam"), "Eczema", metric("Itch", MetricType.Scale))
        val harness = open()
        send(harness, CheckInIntent.ChangeValue(id("Itch"), numberValue(5)))
        val gate = CompletableDeferred<Unit>()
        writes.gate = gate

        send(harness, CheckInIntent.Save)
        assertEquals(CheckInStep.Saving, harness.state.step)
        send(
            harness,
            CheckInIntent.Save,
            CheckInIntent.ChangeValue(id("Itch"), numberValue(9)),
            CheckInIntent.Back(pendingInput = true),
        )
        assertEquals(emptyList(), navigation.calls)
        assertEquals(null, harness.state.question)
        assertEquals(numberValue(5), harness.values[id("Itch")])

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, checkIns.checkIns.size)
        assertEquals(CLOSED, navigation.calls)
    }

    @Test
    fun aFailedSaveKeepsTheInputAndSaveTriesAgain() = runTest {
        illness(person("Sam"), "Eczema", metric("Itch", MetricType.Scale))
        val harness = open()
        send(harness, CheckInIntent.ChangeValue(id("Itch"), numberValue(5)))
        checkIns.failure = AppError.Storage

        send(harness, CheckInIntent.Save)

        assertEquals(CheckInError.SaveFailed, harness.state.error)
        assertEquals(ScreenPhase.Content(), harness.state.phase)
        assertEquals(mapOf(id("Itch") to numberValue(5)), harness.values)
        assertEquals(emptyList(), navigation.calls)

        checkIns.failure = null
        send(harness, CheckInIntent.Save)
        assertEquals(CLOSED, navigation.calls)
    }

    /** Owner, 2026-12-10: one entry per illness per day. The refusal names the illness and keeps the input. */
    @Test
    fun anIllnessLoggedTodayIsRefusedByName() = runTest {
        val sam = person("Sam")
        illness(sam, "Eczema", metric("Itch", MetricType.Scale))
        val ibs = illness(sam, "IBS", metric("Stool", MetricType.Bristol))
        logged(sam, ibs, daysAgo = 0)
        val harness = open()
        send(harness, CheckInIntent.ToggleIllness(ibs.id), CheckInIntent.ChangeValue(id("Itch"), numberValue(5)))

        send(harness, CheckInIntent.Save)

        assertEquals(CheckInError.EntryTaken("IBS"), harness.state.error)
        assertEquals(mapOf(id("Itch") to numberValue(5)), harness.values)
        assertEquals(1, checkIns.checkIns.size)
    }

    /** S1123: somebody else made active beside the open pane gets nothing of it. */
    @Test
    fun itStaysWithThePersonItWasOpenedFor() = runTest {
        val sam = person("Sam")
        val mia = person("Mia")
        illness(sam, "Eczema", metric("Itch", MetricType.Scale))
        illness(mia, "Migraine", metric("Pain", MetricType.Scale))
        active.select(sam.id)
        val harness = open()

        active.select(mia.id)
        send(harness, CheckInIntent.Load)
        assertEquals(listOf("Eczema"), harness.state.illnesses.map { it.name })
        send(harness, CheckInIntent.Save)

        assertEquals(listOf(sam.id), checkIns.checkIns.map { it.personId })
    }

    /**
     * MVI-02's exception: deleting the person takes their illnesses too, which is not "No illnesses yet". The check-in
     * says so whatever it was doing, and Back closes it, as nothing is left to lose.
     */
    @Test
    fun aDeletedPersonsCheckInSaysSoInPlaceOfTheForm() = runTest {
        val sam = person("Sam")
        person("Mia")
        illness(sam, "Eczema", metric("Itch", MetricType.Scale))
        active.select(sam.id)
        val harness = open()
        send(harness, CheckInIntent.ChangeValue(id("Itch"), numberValue(5)))

        assertIs<Outcome.Success<*>>(people.delete(sam.id))
        advanceUntilIdle()

        assertEquals(gone(sam), harness.state)
        send(harness, CheckInIntent.Save, CheckInIntent.Load)
        assertEquals(gone(sam), harness.state)
        send(harness, CheckInIntent.Back())
        assertEquals(CLOSED, navigation.calls)
    }

    @Test
    fun aDeletedPersonWithNoIllnessesIsGoneTooAndNotEmpty() = runTest {
        val sam = person("Sam")
        person("Mia")
        active.select(sam.id)
        val harness = open()
        assertEquals(ScreenPhase.Empty, harness.state.phase)

        assertIs<Outcome.Success<*>>(people.delete(sam.id))
        advanceUntilIdle()

        assertEquals(gone(sam), harness.state)
    }

    /** Deleted while the save runs: the refused save does not bring the form back. */
    @Test
    fun aPersonDeletedWhileItSavesIsGone() = runTest {
        val sam = person("Sam")
        person("Mia")
        illness(sam, "Eczema", metric("Itch", MetricType.Scale))
        active.select(sam.id)
        val harness = open()
        val gate = CompletableDeferred<Unit>()
        writes.gate = gate
        send(harness, CheckInIntent.Save)

        assertIs<Outcome.Success<*>>(people.delete(sam.id))
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(gone(sam), harness.state)
        assertEquals(emptyList(), checkIns.checkIns)
    }

    /** The save can be the first to find it out. */
    @Test
    fun aSaveThatFindsThePersonGoneSaysSo() = runTest {
        val sam = person("Sam")
        illness(sam, "Eczema", metric("Itch", MetricType.Scale))
        val harness = open(
            object : CheckInSource by source {
                override suspend fun save(personId: String, entries: List<EntryDetails>): Outcome<CheckInSave> =
                    Outcome.Failure(AppError.NotFound)
            },
        )

        send(harness, CheckInIntent.Save)

        assertEquals(gone(sam), harness.state)
    }

    /** S1134: "Add illness" adds to the active person, so a check-in with nothing to enter goes over to them. */
    @Test
    fun withNoIllnessItGoesOverToThePersonMadeActive() = runTest {
        val sam = person("Sam")
        val mia = person("Mia", Relation.Me)
        active.select(sam.id)
        val harness = open()

        active.select(mia.id)
        advanceUntilIdle()
        assertEquals(CheckInState(ScreenPhase.Empty, CheckInPerson(mia.id, "Mia", isMe = true)), harness.state)
        illness(mia, "Migraine", metric("Pain", MetricType.Scale))
        advanceUntilIdle()
        assertEquals(listOf("Migraine"), harness.state.selected.map { it.name })

        active.select(sam.id)
        send(harness, CheckInIntent.Save)
        assertEquals(listOf(mia.id), checkIns.checkIns.map { it.personId }, "With an illness it stays")
    }

    /** S1134: the last illness archived beside it leaves nothing to enter either; what was entered goes with it. */
    @Test
    fun onceItsLastIllnessIsArchivedItGoesOverToTheActivePerson() = runTest {
        val sam = person("Sam")
        val mia = person("Mia")
        val eczema = illness(sam, "Eczema", metric("Itch", MetricType.Scale))
        illness(mia, "Migraine", metric("Pain", MetricType.Scale))
        active.select(sam.id)
        val harness = open()
        send(harness, CheckInIntent.ChangeValue(id("Itch"), numberValue(5)))
        active.select(mia.id)
        advanceUntilIdle()
        assertEquals("Sam", harness.state.person?.name)

        illnesses.archive(eczema.id)
        advanceUntilIdle()

        assertEquals("Mia", harness.state.person?.name)
        assertEquals(listOf("Migraine"), harness.state.selected.map { it.name })
        assertEquals(emptyMap(), harness.values)
    }

    /** The banner of illnesses that stopped loading: "Try again" follows them again, and the form keeps its values. */
    @Test
    fun loadingAgainWithTheFormShownFollowsTheIllnessesAgain() = runTest {
        val sam = person("Sam")
        val eczema = illness(sam, "Eczema", metric("Itch", MetricType.Scale))
        val harness = open()
        send(harness, CheckInIntent.ChangeValue(id("Itch"), numberValue(5)))
        metrics.failure = AppError.Storage
        illness(sam, "IBS", metric("Stool", MetricType.Bristol))
        advanceUntilIdle()
        assertEquals(CheckInError.RefreshFailed, harness.state.error)

        metrics.failure = null
        send(harness, CheckInIntent.Load)

        assertEquals(null, harness.state.error)
        assertEquals(listOf("Eczema", "IBS"), harness.state.illnesses.map { it.name })
        assertEquals(numberValue(5), harness.values[id("Itch")])
        illnesses.archive(eczema.id)
        advanceUntilIdle()
        assertEquals(listOf("IBS"), harness.state.illnesses.map { it.name })
    }

    /** S1123: the illnesses did not load, somebody else is active by the time of "Try again". */
    @Test
    fun tryAgainIsForThePersonItWasOpenedFor() = runTest {
        val sam = person("Sam")
        val mia = person("Mia")
        illness(sam, "Eczema", metric("Itch", MetricType.Scale))
        illness(mia, "Migraine", metric("Pain", MetricType.Scale))
        active.select(sam.id)
        illnesses.failure = AppError.Storage
        val harness = open()
        assertEquals(ScreenPhase.Error(CheckInFailure.DidNotLoad), harness.state.phase)

        illnesses.failure = null
        active.select(mia.id)
        send(harness, CheckInIntent.Load)

        assertEquals(listOf("Eczema"), harness.state.illnesses.map { it.name })
    }

    /** The sheet is stored: a fault while it leaves does not open the form for a second save. */
    @Test
    fun aFaultWhileLeavingAfterTheSaveKeepsItSaved() = runTest {
        illness(person("Sam"), "Eczema", metric("Itch", MetricType.Scale))
        val broken = object : CheckInNavigation {
            override fun addIllness() = Unit

            override fun closeCheckIn(opening: Int) = error("Broken")
        }
        val harness = open(navigation = broken)

        send(harness, CheckInIntent.Save)

        assertEquals(1, harness.failures.size)
        assertEquals(CheckInStep.Left, harness.state.step)
        assertEquals(null, harness.state.error)
        assertEquals(1, checkIns.checkIns.size)
    }

    private fun gone(person: Person) = CheckInState(
        phase = ScreenPhase.Error(CheckInFailure.PersonGone),
        person = CheckInPerson(person.id, person.name, isMe = person.relation == Relation.Me),
    )

    // Leaving

    @Test
    fun backLeavesAnUntouchedCheckIn() = runTest {
        illness(person("Sam"), "Eczema", metric("Itch", MetricType.Scale))
        val harness = open()

        send(harness, CheckInIntent.ConfirmDiscard)
        assertEquals(emptyList(), navigation.calls, "Nothing was asked")
        send(harness, CheckInIntent.Back())

        assertEquals(CLOSED, navigation.calls)
        assertEquals(emptyList(), checkIns.checkIns)
    }

    @Test
    fun backWithSomethingEnteredAsksAndOnlyDiscardLeaves() = runTest {
        illness(person("Sam"), "Eczema", metric("Itch", MetricType.Scale))
        val harness = open()
        send(harness, CheckInIntent.ChangeValue(id("Itch"), numberValue(5)))

        send(harness, CheckInIntent.Back())
        assertEquals(CheckInQuestion.Discard, harness.state.question)
        send(harness, CheckInIntent.DismissQuestion)
        assertEquals(null, harness.state.question)
        assertEquals(numberValue(5), harness.values[id("Itch")])
        assertEquals(emptyList(), navigation.calls)

        send(harness, CheckInIntent.Back())
        send(harness, CheckInIntent.ConfirmDiscard)
        assertEquals(CLOSED, navigation.calls)
        // Under another screen it waits to leave: nothing more is taken or saved.
        send(harness, CheckInIntent.ChangeValue(id("Itch"), numberValue(9)), CheckInIntent.Save)
        assertEquals(numberValue(5), harness.values[id("Itch")])
        assertEquals(emptyList(), checkIns.checkIns)
    }

    // A throw (MVI-07)

    @Test
    fun aThrowWhileLoadingOrSavingIsAnUnknownErrorAndTheCheckInGoesOn() = runTest {
        illness(person("Sam"), "Eczema", metric("Itch", MetricType.Scale))
        assertEquals(ScreenPhase.Error(ScreenError.Unexpected), open(BrokenSource(source, atLoad = true)).state.phase)

        val harness = open(BrokenSource(source, atLoad = false))
        send(harness, CheckInIntent.Save)
        assertEquals(CheckInError.SaveFailed, harness.state.error)
        assertEquals(CheckInStep.Editing, harness.state.step)
        assertEquals(1, harness.failures.size)
        send(harness, CheckInIntent.DismissError)
        assertEquals(null, harness.state.error)
    }
}

/** [checkIns], with every new sheet held until [gate] opens. */
private class HeldWrites(private val checkIns: CheckInRepository) : CheckInRepository by checkIns {
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun create(personId: String, details: CheckInDetails): Outcome<CheckInSave> {
        gate?.await()
        return checkIns.create(personId, details)
    }
}

/** [source], with a bug that throws when it reads the person or when it saves. */
private class BrokenSource(private val source: CheckInSource, private val atLoad: Boolean) : CheckInSource by source {
    override fun activePerson(): Flow<Outcome<CheckInPerson?>> = flow {
        check(!atLoad) { "Broken" }
        emitAll(source.activePerson())
    }

    override suspend fun save(personId: String, entries: List<EntryDetails>): Outcome<CheckInSave> = error("Broken")
}
