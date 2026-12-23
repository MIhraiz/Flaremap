package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakeIllnessRepository
import com.raddware.flaremap.core.testing.FakeMetricRepository
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeTemplateRepository
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation.Call
import com.raddware.flaremap.feature.illnesses.impl.TestLanguageSource
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

private typealias Harness = StoreHarness<IllnessEditorState, IllnessEditorIntent, IllnessEditorPartial, Nothing>

private const val EDITOR = "editor-1"
private val ITCH = MetricDetails(MetricType.Scale, "Itch", required = true, MetricDirection.Lower, unit = null)
private val SLEEP = MetricDetails(MetricType.Duration, "Sleep", required = false, MetricDirection.Higher, unit = null)
private val PHOTO = MetricDetails(MetricType.Photo, "Photo", required = false, MetricDirection.None, unit = null)
private val ECZEMA = IllnessDetails("Eczema", Accent.Blue, IdentityShape.Arch)

/** The editor's Processor, Reducer and policy on a real Store, with the fake repositories, hand-back and navigation. */
class IllnessEditorProcessorTest {
    private val people = FakePersonRepository()
    private val illnesses = FakeIllnessRepository(ids = SequentialIdGenerator("illness-"), people = people)
    private val metrics = FakeMetricRepository(illnesses)
    private val templates = FakeTemplateRepository(
        offered = listOf(IllnessTemplate("eczema", "Eczema", draft = false, metrics = listOf(ITCH, SLEEP))),
        arabic = listOf(IllnessTemplate("eczema", "الإكزيما", draft = false, metrics = listOf(ITCH))),
    )
    private val language = TestLanguageSource()
    private val source =
        RepositoryIllnessEditorSource(illnesses, metrics, templates, FakeActivePerson(people), language)
    private val handBack = MetricHandBack(SequentialIdGenerator("request-"))
    private val navigation = FakeIllnessesNavigation()

    private fun TestScope.harness(route: IllnessEditorRoute): Harness = StoreHarness(
        this,
        IllnessEditorState(illnessId = route.illnessId),
        StoreLogic(
            IllnessEditorProcessor(route, EDITOR, source, handBack, navigation),
            IllnessEditorReducer,
            ::illnessEditorPolicy,
        ),
        startIntents = listOf(IllnessEditorIntent.Load, IllnessEditorIntent.WatchMetrics),
    )

    private suspend fun person(): String {
        val created = people.create(PersonDetails("Sam", Accent.Rose, IdentityShape.Pill, Relation.Me))
        assertIs<Outcome.Success<*>>(created)
        return people.people.single().id
    }

    /** Eczema stored with Itch, Sleep and Photo, in that order. */
    private suspend fun stored(): Illness {
        val created = illnesses.create(person(), ECZEMA, listOf(ITCH, SLEEP, PHOTO))
        assertIs<Outcome.Success<MetricSave<Illness>>>(created)
        return assertIs<MetricSave.Saved<Illness>>(created.value).value
    }

    /** The editor on [stored] Eczema, filled. */
    private suspend fun TestScope.editing(): Pair<Harness, Illness> {
        val illness = stored()
        val harness = harness(IllnessEditorRoute(illnessId = illness.id, opening = 3))
        advanceUntilIdle()
        return harness to illness
    }

    private fun Harness.keys() = state.form.metrics.map { it.key }

    private fun activeNames(illnessId: String) =
        illnesses.metrics.filter { it.illnessId == illnessId && !it.isRetired }.sortedBy { it.position }.map { it.name }

    // Loading

    @Test
    fun aStoredIllnessFillsTheFormWithItsMetricsInOrder() = runTest {
        val (harness, illness) = editing()
        val stored = illnesses.metrics.sortedBy { it.position }

        assertEquals(ScreenPhase.Content(), harness.state.phase)
        assertEquals(
            IllnessForm(
                "Eczema",
                Accent.Blue,
                IdentityShape.Arch,
                stored.map {
                    DraftMetric(it.id, it.id, MetricDetails(it.type, it.name, it.required, it.direction, it.unit))
                },
            ),
            harness.state.form,
        )
        assertEquals(harness.state.form, harness.state.loaded)
        assertEquals(illness.id, harness.state.illnessId)
        assertEquals(false, harness.state.archived)
    }

    @Test
    fun anArchivedIllnessLoadsReadOnly() = runTest {
        val illness = stored()
        illnesses.archive(illness.id)
        val harness = harness(IllnessEditorRoute(illnessId = illness.id))
        advanceUntilIdle()

        assertEquals(true, harness.state.archived)
        assertEquals(false, harness.state.isEditable)
    }

    @Test
    fun anUnknownIllnessIsTheRemovedError() = runTest {
        val harness = harness(IllnessEditorRoute(illnessId = "nothing"))
        advanceUntilIdle()

        assertEquals(ScreenPhase.Error(IllnessEditorFailure.Removed), harness.state.phase)
    }

    @Test
    fun aTemplateFillsTheNameAndTheMetricsAsNewOnesWithTheFirstAccentAndShape() = runTest {
        val harness = harness(IllnessEditorRoute(templateKey = "eczema"))
        advanceUntilIdle()

        assertEquals(
            IllnessForm(
                "Eczema",
                Accent.entries.first(),
                IdentityShape.entries.first(),
                listOf(DraftMetric("template-0", null, ITCH), DraftMetric("template-1", null, SLEEP)),
            ),
            harness.state.form,
        )
        assertEquals(false, harness.state.isChanged)
    }

    @Test
    fun aTemplateIsNamedInTheAppLanguageOfTheMomentAndKeptWhenItChanges() = runTest {
        language.change(AppLanguage.Arabic)
        val harness = harness(IllnessEditorRoute(templateKey = "eczema"))
        advanceUntilIdle()

        language.change(AppLanguage.English)
        advanceUntilIdle()

        assertEquals("الإكزيما", harness.state.form.name)
        assertEquals(listOf(ITCH), harness.state.form.metrics.map { it.details })
    }

    @Test
    fun aTemplateNoLongerOfferedIsItsOwnFailure() = runTest {
        val harness = harness(IllnessEditorRoute(templateKey = "gone"))
        advanceUntilIdle()

        assertEquals(ScreenPhase.Error(IllnessEditorFailure.TemplateGone), harness.state.phase)
    }

    @Test
    fun blankIsAnEmptyForm() = runTest {
        val harness = harness(IllnessEditorRoute())
        advanceUntilIdle()

        assertEquals(IllnessEditorState(phase = ScreenPhase.Content()), harness.state)
    }

    /** UI-16: each error while loading is the editor's own, never the generic message. */
    @Test
    fun everyErrorWhileLoadingIsItsOwn() = runTest {
        val illness = stored()
        val expected = mapOf(
            AppError.NotFound to IllnessEditorFailure.Removed,
            AppError.Invalid to IllnessEditorFailure.DidNotLoad,
            AppError.Storage to IllnessEditorFailure.DidNotLoad,
            AppError.NotAvailable to IllnessEditorFailure.DidNotLoad,
            AppError.Unexpected to IllnessEditorFailure.DidNotLoad,
        )
        for ((error, failure) in expected) {
            illnesses.failure = error
            templates.failure = error
            val stored = harness(IllnessEditorRoute(illnessId = illness.id))
            val template = harness(IllnessEditorRoute(templateKey = "eczema"))
            advanceUntilIdle()

            assertEquals(ScreenPhase.Error(failure), stored.state.phase, "$error")
            assertEquals(ScreenPhase.Error(failure), template.state.phase, "$error")
        }
    }

    @Test
    fun aFailedLoadLoadsAgainWithTryAgain() = runTest {
        val illness = stored()
        illnesses.failure = AppError.Storage
        val harness = harness(IllnessEditorRoute(illnessId = illness.id))
        advanceUntilIdle()

        illnesses.failure = null
        harness.dispatch(IllnessEditorIntent.Load)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Content(), harness.state.phase)
        assertEquals("Eczema", harness.state.form.name)
    }

    /** UI-12: a change elsewhere never overwrites the draft, but an archive elsewhere shows. */
    @Test
    fun aChangeElsewhereKeepsTheDraftAndShowsAnArchive() = runTest {
        val (harness, illness) = editing()
        harness.dispatch(IllnessEditorIntent.NameChanged("Eczema, hands"))
        advanceUntilIdle()

        illnesses.update(illness.id, ECZEMA.copy(name = "Something else"))
        illnesses.archive(illness.id)
        advanceUntilIdle()

        assertEquals("Eczema, hands", harness.state.form.name)
        assertEquals(true, harness.state.archived)
    }

    // Saving

    @Test
    fun savingATemplateCreatesItWithItsMetricsForTheActivePersonAndLandsOnTheList() = runTest {
        val personId = person()
        val harness = harness(IllnessEditorRoute(templateKey = "eczema", opening = 7))
        advanceUntilIdle()
        harness.dispatch(IllnessEditorIntent.MoveMetric("template-1", MetricMove.Up))
        advanceUntilIdle()
        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()

        val created = illnesses.illnesses.single()
        assertEquals(personId, created.personId)
        assertEquals("eczema", created.templateKey)
        assertEquals(listOf("Sleep", "Itch"), activeNames(created.id))
        assertEquals(listOf<Call>(Call.CloseEditor(afterAdding = true)), navigation.calls)
        assertEquals(listOf(7), navigation.closedEditors, "its own number")
    }

    @Test
    fun savingAnEditSavesTheDetailsTheOrderTheRequiredFlagsAndTheHandedBackMetricsTogether() = runTest {
        val (harness, illness) = editing()
        val (itch, sleep, photo) = harness.state.form.metrics
        harness.dispatch(IllnessEditorIntent.NameChanged("Eczema, hands"))
        harness.dispatch(IllnessEditorIntent.MoveMetric(photo.key, MetricMove.Up))
        harness.dispatch(IllnessEditorIntent.RequiredChanged(sleep.key, required = true))
        advanceUntilIdle()
        harness.dispatch(IllnessEditorIntent.AddMetric)
        advanceUntilIdle()
        val request = (navigation.calls.last() as Call.OpenMetric).requestKey
        val rash = MetricDetails(MetricType.YesNo, "Rash", false, MetricDirection.None, null)
        handBack.handBack(request, MetricAnswer.Edited(rash))
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()

        assertEquals("Eczema, hands", illnesses.illnesses.single().name)
        assertEquals(listOf("Itch", "Photo", "Sleep", "Rash"), activeNames(illness.id))
        assertEquals(true, illnesses.metrics.single { it.id == sleep.metricId }.required)
        assertEquals(itch.metricId, illnesses.metrics.first { it.name == "Itch" }.id)
        assertEquals(Call.CloseEditor(afterAdding = false), navigation.calls.last())
    }

    /**
     * Saved, the editor is done even while the check-in pane covers it and it waits to leave: nothing to lose, no Save,
     * no question (ADR 0004, amendment of 2026-12-20); a failed save is not done.
     */
    @Test
    fun aSavedEditorHasNothingToLoseAndOffersNothingMore() = runTest {
        val (harness, _) = editing()
        harness.dispatch(IllnessEditorIntent.NameChanged("Eczema, hands"))
        advanceUntilIdle()
        illnesses.failure = AppError.Storage
        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()
        assertEquals(false, harness.state.hasLeft)
        assertEquals(EditorDraft.Changed, harness.state.draft)

        illnesses.failure = null
        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()
        assertEquals(true, harness.state.hasLeft)
        assertEquals(EditorDraft.Unchanged, harness.state.draft)
        assertEquals(false, harness.state.isEditable)

        harness.dispatch(IllnessEditorIntent.Save)
        harness.dispatch(IllnessEditorIntent.Back())
        advanceUntilIdle()
        assertEquals(1, illnesses.illnesses.size)
        assertEquals(null, harness.state.confirm)
    }

    @Test
    fun aSaveWithNoNameIsRefusedAndStoresNothing() = runTest {
        person()
        val harness = harness(IllnessEditorRoute())
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.NameChanged("  "))
        advanceUntilIdle()
        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(IllnessEditorError.NameMissing, harness.state.error)
        assertEquals(emptyList(), illnesses.illnesses)
        assertEquals(emptyList(), navigation.calls)
    }

    /** MVI-02, UI-12: a failed save keeps everything in the draft, and Save tries again. */
    @Test
    fun aFailedSaveKeepsTheDraftAndSaveTriesAgain() = runTest {
        val (harness, _) = editing()
        harness.dispatch(IllnessEditorIntent.NameChanged("Eczema, hands"))
        advanceUntilIdle()
        illnesses.failure = AppError.Storage

        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()
        assertEquals(IllnessEditorError.SaveFailed, harness.state.error)
        assertEquals(null, harness.state.work)
        assertEquals("Eczema, hands", harness.state.form.name)

        illnesses.failure = null
        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()
        assertEquals("Eczema, hands", illnesses.illnesses.single().name)
    }

    /** Hands a metric named [name] back to [harness]'s draft, then saves; gives the draft it saved. */
    private fun TestScope.saveWithMetricNamed(harness: Harness, name: String): IllnessForm {
        harness.dispatch(IllnessEditorIntent.AddMetric)
        advanceUntilIdle()
        val request = (navigation.calls.last() as Call.OpenMetric).requestKey
        handBack.handBack(request, MetricAnswer.Edited(PHOTO.copy(name = name)))
        advanceUntilIdle()
        val draft = harness.state.form
        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()
        return draft
    }

    /** Owner, 2026-12-19 (S856): the refusal names the metric, the draft stays and nothing is stored. */
    @Test
    fun anEditWithTwoMetricsOfOneNameIsRefusedByNameAndTheDraftStays() = runTest {
        val (harness, illness) = editing()

        val draft = saveWithMetricNamed(harness, "itch")

        assertEquals(IllnessEditorError.MetricNameTaken("itch"), harness.state.error)
        assertEquals(draft, harness.state.form)
        assertEquals(null, harness.state.work)
        assertEquals(listOf("Itch", "Sleep", "Photo"), activeNames(illness.id))
        assertEquals(true, navigation.calls.none { it is Call.CloseEditor })
    }

    @Test
    fun aNewIllnessWithTwoMetricsOfOneNameIsRefusedByNameAndTheDraftStays() = runTest {
        person()
        val harness = harness(IllnessEditorRoute(templateKey = "eczema"))
        advanceUntilIdle()

        val draft = saveWithMetricNamed(harness, "itch")

        assertEquals(IllnessEditorError.MetricNameTaken("itch"), harness.state.error)
        assertEquals(draft, harness.state.form)
        assertEquals(emptyList(), illnesses.illnesses)
        assertEquals(true, navigation.calls.none { it is Call.CloseEditor })
    }

    /** UI-16: each error of a save is the editor's own. */
    @Test
    fun everyErrorOfASaveIsItsOwn() = runTest {
        val expected = mapOf(
            AppError.Invalid to IllnessEditorError.SaveFailed,
            AppError.Storage to IllnessEditorError.SaveFailed,
            AppError.NotAvailable to IllnessEditorError.SaveFailed,
            AppError.Unexpected to IllnessEditorError.SaveFailed,
        )
        val (harness, _) = editing()
        for ((error, rejected) in expected) {
            illnesses.failure = error
            harness.dispatch(IllnessEditorIntent.Save)
            advanceUntilIdle()

            assertEquals(rejected, harness.state.error, "$error")
        }
        illnesses.failure = AppError.NotFound
        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(IllnessEditorFailure.Removed), harness.state.phase)
    }

    @Test
    fun aNewIllnessWithNobodyToHoldItIsAFailedSave() = runTest {
        val harness = harness(IllnessEditorRoute())
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.NameChanged("Hives"))
        advanceUntilIdle()
        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(IllnessEditorError.SaveFailed, harness.state.error)
        assertEquals(ScreenPhase.Content(), harness.state.phase)
    }

    @Test
    fun twoSavesSentTogetherCreateOneIllness() = runTest {
        person()
        val harness = harness(IllnessEditorRoute())
        advanceUntilIdle()
        harness.dispatch(IllnessEditorIntent.NameChanged("Hives"))
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.Save)
        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(1, illnesses.illnesses.size)
    }

    // Metrics

    @Test
    fun twoMovesOfOneMetricSentTogetherMoveItTwice() = runTest {
        val (harness, _) = editing()
        val first = harness.keys().first()

        harness.dispatch(IllnessEditorIntent.MoveMetric(first, MetricMove.Down))
        harness.dispatch(IllnessEditorIntent.MoveMetric(first, MetricMove.Down))
        advanceUntilIdle()

        assertEquals(first, harness.keys().last())
    }

    @Test
    fun addMetricAsksTheMetricEditorForANewMetricOfThisEditor() = runTest {
        val (harness, _) = editing()

        harness.dispatch(IllnessEditorIntent.AddMetric)
        advanceUntilIdle()

        val request = (navigation.calls.single() as Call.OpenMetric).requestKey
        assertEquals(
            MetricRequest(EDITOR, metricKey = null, details = null, otherNames = listOf("Itch", "Sleep", "Photo")),
            handBack.request(request),
        )
    }

    @Test
    fun aTapOnAMetricAsksTheMetricEditorToEditItsDraft() = runTest {
        val (harness, _) = editing()
        val sleep = harness.state.form.metrics[1]

        harness.dispatch(IllnessEditorIntent.OpenMetric(sleep.key))
        advanceUntilIdle()

        val request = (navigation.calls.single() as Call.OpenMetric).requestKey
        assertEquals(
            MetricRequest(EDITOR, sleep.key, sleep.details, stored = SLEEP, otherNames = listOf("Itch", "Photo")),
            handBack.request(request),
        )
    }

    /** S852: a metric opened again after a hand-back still compares with what is stored, not with its draft. */
    @Test
    fun aMetricChangedInTheDraftIsSentWithWhatIsStored() = runTest {
        val (harness, _) = editing()
        val sleep = harness.state.form.metrics[1]
        val changed = SLEEP.copy(type = MetricType.Scale)
        harness.dispatch(IllnessEditorIntent.OpenMetric(sleep.key))
        advanceUntilIdle()
        handBack.handBack((navigation.calls.last() as Call.OpenMetric).requestKey, MetricAnswer.Edited(changed))
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.OpenMetric(sleep.key))
        advanceUntilIdle()

        val request = handBack.request((navigation.calls.last() as Call.OpenMetric).requestKey)
        assertEquals(changed, request?.details)
        assertEquals(SLEEP, request?.stored)
    }

    /** A template's metric is in the draft but not stored, so there is nothing to compare it with. */
    @Test
    fun aTemplatesMetricIsSentWithNothingStored() = runTest {
        val harness = harness(IllnessEditorRoute(templateKey = "eczema"))
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.OpenMetric(harness.keys().first()))
        advanceUntilIdle()

        val request = handBack.request((navigation.calls.single() as Call.OpenMetric).requestKey)
        assertEquals(MetricRequest(EDITOR, harness.keys().first(), ITCH, otherNames = listOf("Sleep")), request)
    }

    /** Owner, 2026-12-19 (S851): the removal only changes the draft; Save then retires the stored metric. */
    @Test
    fun aRemovedMetricLeavesTheDraftAndSaveRetiresIt() = runTest {
        val (harness, illness) = editing()
        harness.dispatch(IllnessEditorIntent.OpenMetric(harness.keys()[1]))
        advanceUntilIdle()
        handBack.handBack((navigation.calls.last() as Call.OpenMetric).requestKey, MetricAnswer.Removed)
        advanceUntilIdle()

        assertEquals(listOf("Itch", "Photo"), harness.state.form.metrics.map { it.name() })
        assertEquals(listOf("Itch", "Sleep", "Photo"), activeNames(illness.id), "nothing is stored before Save")
        harness.dispatch(IllnessEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(listOf("Itch", "Photo"), activeNames(illness.id))
        assertEquals(true, illnesses.metrics.single { it.name == "Sleep" }.isRetired)
    }

    @Test
    fun aHandedBackMetricChangesTheDraftOnceAndIsTaken() = runTest {
        val (harness, _) = editing()
        val sleep = harness.state.form.metrics[1]
        harness.dispatch(IllnessEditorIntent.OpenMetric(sleep.key))
        advanceUntilIdle()
        val request = (navigation.calls.single() as Call.OpenMetric).requestKey

        handBack.handBack(request, MetricAnswer.Edited(SLEEP.copy(name = "Sleep hours")))
        advanceUntilIdle()

        assertEquals("Sleep hours", harness.state.form.metrics[1].name())
        assertEquals(3, harness.state.form.metrics.size)
        assertNull(handBack.request(request))
        assertEquals(true, harness.state.isChanged)
    }

    @Test
    fun aMetricHandedBackToAnotherEditorDoesNotChangeThisOne() = runTest {
        val (harness, _) = editing()
        val other = handBack.open(MetricRequest("another", metricKey = null, details = null))

        handBack.handBack(other, MetricAnswer.Edited(PHOTO))
        advanceUntilIdle()

        assertEquals(3, harness.state.form.metrics.size)
    }

    @Test
    fun noMetricIsOpenedOrAddedOnAnArchivedIllness() = runTest {
        val illness = stored()
        illnesses.archive(illness.id)
        val harness = harness(IllnessEditorRoute(illnessId = illness.id))
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.AddMetric)
        harness.dispatch(IllnessEditorIntent.OpenMetric(harness.keys().first()))
        harness.dispatch(IllnessEditorIntent.OpenThreshold)
        advanceUntilIdle()

        assertEquals(emptyList(), navigation.calls)
    }

    // Threshold

    @Test
    fun theThresholdOpensForASavedIllnessOnly() = runTest {
        val (harness, illness) = editing()
        val new = harness(IllnessEditorRoute())
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.OpenThreshold)
        new.dispatch(IllnessEditorIntent.OpenThreshold)
        advanceUntilIdle()

        assertEquals(listOf<Call>(Call.OpenThreshold(illness.id)), navigation.calls)
    }

    // Archive and restore

    @Test
    fun archiveAsksFirstThenArchivesAndTheEditorStaysReadOnly() = runTest {
        val (harness, illness) = editing()

        harness.dispatch(IllnessEditorIntent.AskArchive(pendingInput = false))
        advanceUntilIdle()
        assertEquals(IllnessEditorConfirm.Archive("Eczema"), harness.state.confirm)
        assertEquals(false, illnesses.illnesses.single().isArchived)

        harness.dispatch(IllnessEditorIntent.ConfirmArchive)
        advanceUntilIdle()

        assertEquals(true, illnesses.illnesses.single { it.id == illness.id }.isArchived)
        assertEquals(true, harness.state.archived)
        assertEquals(null, harness.state.confirm)
        assertEquals(emptyList(), navigation.calls)
    }

    @Test
    fun anArchiveWithNoQuestionAnsweredDoesNothing() = runTest {
        val (harness, _) = editing()

        harness.dispatch(IllnessEditorIntent.ConfirmArchive)
        advanceUntilIdle()

        assertEquals(false, illnesses.illnesses.single().isArchived)
    }

    @Test
    fun withChangesTheDiscardQuestionComesBeforeTheArchiveOne() = runTest {
        val (harness, _) = editing()
        val loaded = harness.state.loaded
        harness.dispatch(IllnessEditorIntent.NameChanged("Eczema, hands"))
        advanceUntilIdle()
        harness.dispatch(IllnessEditorIntent.AskArchive(pendingInput = false))
        advanceUntilIdle()
        assertEquals(IllnessEditorConfirm.Discard(thenArchive = true), harness.state.confirm)

        harness.dispatch(IllnessEditorIntent.ConfirmDiscard)
        advanceUntilIdle()

        assertEquals(loaded, harness.state.form)
        assertEquals(IllnessEditorConfirm.Archive("Eczema"), harness.state.confirm)
        assertEquals(emptyList(), navigation.calls)
    }

    @Test
    fun typingNotYetInStateAsksTheDiscardQuestionFirst() = runTest {
        val (harness, _) = editing()

        harness.dispatch(IllnessEditorIntent.AskArchive(pendingInput = true))
        advanceUntilIdle()

        assertEquals(IllnessEditorConfirm.Discard(thenArchive = true), harness.state.confirm)
    }

    /** A change that reaches the form under the archive question is asked about, not dropped, and nothing hangs. */
    @Test
    fun aChangeUnderTheArchiveQuestionAsksTheDiscardQuestionAgain() = runTest {
        val (harness, illness) = editing()
        harness.dispatch(IllnessEditorIntent.AskArchive(pendingInput = false))
        advanceUntilIdle()
        harness.dispatch(IllnessEditorIntent.NameChanged("Eczema, hands"))
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.ConfirmArchive)
        advanceUntilIdle()
        assertEquals(IllnessEditorConfirm.Discard(thenArchive = true), harness.state.confirm)
        assertEquals(false, illnesses.illnesses.single().isArchived)

        harness.dispatch(IllnessEditorIntent.ConfirmDiscard)
        advanceUntilIdle()
        harness.dispatch(IllnessEditorIntent.ConfirmArchive)
        advanceUntilIdle()
        assertEquals(true, illnesses.illnesses.single { it.id == illness.id }.isArchived)
        assertEquals(true, harness.state.archived)
    }

    @Test
    fun aFailedArchiveOrRestoreIsItsOwnError() = runTest {
        val (harness, illness) = editing()
        harness.dispatch(IllnessEditorIntent.AskArchive(pendingInput = false))
        advanceUntilIdle()
        illnesses.failure = AppError.Storage
        harness.dispatch(IllnessEditorIntent.ConfirmArchive)
        advanceUntilIdle()
        assertEquals(IllnessEditorError.ArchiveFailed, harness.state.error)
        assertEquals(false, harness.state.archived)

        illnesses.failure = null
        illnesses.archive(illness.id)
        advanceUntilIdle()
        illnesses.failure = AppError.Storage
        harness.dispatch(IllnessEditorIntent.Restore)
        advanceUntilIdle()
        assertEquals(IllnessEditorError.RestoreFailed, harness.state.error)
        assertEquals(true, harness.state.archived)
    }

    @Test
    fun restoreMakesTheFormEditableAgainInPlace() = runTest {
        val illness = stored()
        illnesses.archive(illness.id)
        val harness = harness(IllnessEditorRoute(illnessId = illness.id))
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.Restore)
        advanceUntilIdle()

        assertEquals(false, illnesses.illnesses.single().isArchived)
        assertEquals(false, harness.state.archived)
        assertEquals(true, harness.state.isEditable)
        assertEquals(emptyList(), navigation.calls)
    }

    // Leaving

    @Test
    fun backWithNothingChangedLeaves() = runTest {
        val (harness, _) = editing()

        harness.dispatch(IllnessEditorIntent.Back())
        advanceUntilIdle()

        assertEquals(listOf<Call>(Call.CloseEditor(afterAdding = false)), navigation.calls)
        assertEquals(listOf(3), navigation.closedEditors, "its own number")
        // Left under another screen it waits; nothing typed meanwhile is dropped unasked, because none is taken.
        assertEquals(false, harness.state.isEditable)
        harness.dispatch(IllnessEditorIntent.NameChanged("Hives", harness.state.revision))
        advanceUntilIdle()
        assertEquals(EditorDraft.Unchanged, harness.state.draft)
    }

    @Test
    fun backWithChangesOrTypingAsksAndDiscardLeaves() = runTest {
        val (harness, _) = editing()
        harness.dispatch(IllnessEditorIntent.Back(pendingInput = true))
        advanceUntilIdle()
        assertEquals(IllnessEditorConfirm.Discard(), harness.state.confirm)
        harness.dispatch(IllnessEditorIntent.DismissConfirm)
        harness.dispatch(IllnessEditorIntent.MoveMetric(harness.keys().first(), MetricMove.Down))
        advanceUntilIdle()
        harness.dispatch(IllnessEditorIntent.Back())
        advanceUntilIdle()
        assertEquals(IllnessEditorConfirm.Discard(), harness.state.confirm)
        assertEquals(emptyList(), navigation.calls)

        harness.dispatch(IllnessEditorIntent.ConfirmDiscard)
        advanceUntilIdle()

        assertEquals(listOf<Call>(Call.CloseEditor(afterAdding = false)), navigation.calls)
        assertEquals(EditorDraft.Unchanged, harness.state.draft)
        assertEquals(false, harness.state.isEditable)
    }

    @Test
    fun backOnAnArchivedIllnessLeavesWithoutAsking() = runTest {
        val illness = stored()
        illnesses.archive(illness.id)
        val harness = harness(IllnessEditorRoute(illnessId = illness.id))
        advanceUntilIdle()

        harness.dispatch(IllnessEditorIntent.Back(pendingInput = true))
        advanceUntilIdle()

        assertEquals(listOf<Call>(Call.CloseEditor(afterAdding = false)), navigation.calls)
    }
}

private fun DraftMetric.name() = details.name
