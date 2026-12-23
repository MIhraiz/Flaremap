package com.raddware.flaremap.feature.checkin.impl.form

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckIn
import com.raddware.flaremap.core.data.checkin.CheckInSave
import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.checkin.impl.FakeCheckInNavigation
import com.raddware.flaremap.feature.checkin.impl.FakeEditorDrafts
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

private val ROUTE = CheckInRoute(opening = 3)

/** The check-in is one of the app's editors: what it tells the app before a navigation takes it away (S1129). */
class CheckInViewModelTest {
    private val source = SampleSource()
    private val navigation = FakeCheckInNavigation()
    private val drafts = FakeEditorDrafts()

    @Test
    fun itIsInTheAppsDraftsFromItsCreationUntilItIsCleared() = runTest {
        val store = ViewModelStore()
        checkIn(store)
        assertEquals<NavKey?>(ROUTE, drafts.route)
        assertEquals(EditorDraft.Unchanged, drafts.now(), "Still loading")
        advanceUntilIdle()
        assertEquals(EditorDraft.Unchanged, drafts.now(), "Filled from the last entry, nothing entered")

        store.clear()
        assertNull(drafts.route)
    }

    @Test
    fun aChangeIsChangedTheSaveIsSavingAndASavedOneHasNothingToLose() = runTest {
        val viewModel = checkIn()
        advanceUntilIdle()

        viewModel.send(CheckInIntent.ChangeValue("itch", numberValue(8)))
        advanceUntilIdle()
        assertEquals(EditorDraft.Changed, drafts.now())

        viewModel.send(CheckInIntent.Save)
        advanceUntilIdle()
        assertEquals(EditorDraft.Saving, drafts.now())

        source.saved.complete(Unit)
        advanceUntilIdle()
        assertEquals(CheckInStep.Left, viewModel.state.value.step)
        assertEquals(EditorDraft.Unchanged, drafts.now())
    }

    /** Typing reported in the same event as a navigation: the draft has it at once, before any turn of the queue. */
    @Test
    fun typingIsInTheDraftAsSoonAsItIsReported() = runTest {
        val viewModel = checkIn()
        advanceUntilIdle()

        viewModel.send(CheckInIntent.InputPending("notes", isPending = true))
        assertEquals(EditorDraft.Changed, drafts.now())
        advanceUntilIdle()

        viewModel.send(CheckInIntent.InputPending("notes", isPending = false))
        assertEquals(EditorDraft.Changed, drafts.now(), "State still has the typing")
        advanceUntilIdle()
        assertEquals(EditorDraft.Unchanged, drafts.now())
    }

    private fun TestScope.checkIn(store: ViewModelStore = ViewModelStore()): CheckInViewModel {
        val factory = viewModelFactory {
            initializer {
                CheckInViewModel(
                    ROUTE,
                    source,
                    navigation,
                    drafts,
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                )
            }
        }
        return ViewModelProvider.create(store, factory)[CheckInViewModel::class]
    }
}

/** Sam's Eczema, and a save that ends when [saved] does. */
private class SampleSource : CheckInSource {
    val saved = CompletableDeferred<Unit>()

    override suspend fun person(): Outcome<CheckInPerson?> = Outcome.Success(SAM)

    override fun illnesses(personId: String): Flow<Outcome<List<CheckInIllness>>> =
        flowOf(Outcome.Success(listOf(ECZEMA)))

    override suspend fun save(personId: String, entries: List<EntryDetails>): Outcome<CheckInSave> {
        saved.await()
        val time = Instant.fromEpochMilliseconds(0)
        val sheet = CheckIn(
            id = "c1",
            personId = personId,
            time = time,
            zoneId = "UTC",
            localDay = 0L,
            note = null,
            travel = false,
            stress = false,
            created = time,
            updated = time,
            entries = emptyList(),
        )
        return Outcome.Success(CheckInSave.Saved(sheet))
    }
}
