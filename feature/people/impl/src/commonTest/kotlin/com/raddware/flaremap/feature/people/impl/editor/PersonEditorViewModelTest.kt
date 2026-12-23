package com.raddware.flaremap.feature.people.impl.editor

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.impl.FakeEditorDrafts
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * The person editor is one of the app's editors: a navigation by the user that would drop its unsaved changes,
 * half-typed text included, asks "Discard changes?" first (owner, 2026-12-22: "Yes, ask there too").
 */
class PersonEditorViewModelTest {
    private val repository = FakePersonRepository()
    private val navigation = FakePeopleNavigation()
    private val drafts = FakeEditorDrafts()

    @Test
    fun itIsInTheAppsDraftsFromItsCreationUntilItIsCleared() = runTest {
        val sam = add("Sam")
        val store = ViewModelStore()
        editor(store, PersonEditorRoute(sam.id))
        advanceUntilIdle()

        assertEquals<NavKey?>(PersonEditorRoute(sam.id), drafts.route)
        assertEquals(EditorDraft.Unchanged, drafts.now())

        store.clear()
        assertNull(drafts.route)
    }

    @Test
    fun aChangeIsChangedUntilItIsSaved() = runTest {
        add("Sam")
        val viewModel = editor(ViewModelStore(), PersonEditorRoute())
        advanceUntilIdle()

        viewModel.send(PersonEditorIntent.NameChanged("Rami"))
        advanceUntilIdle()
        assertEquals(EditorDraft.Changed, drafts.now())

        viewModel.send(PersonEditorIntent.Save)
        advanceUntilIdle()
        assertEquals(true, viewModel.state.value.hasLeft)
        assertEquals(EditorDraft.Unchanged, drafts.now(), "Saved: nothing to lose")
    }

    /** Typing reported in the same event as a navigation: the draft has it at once, before any turn of the queue. */
    @Test
    fun typingIsInTheDraftAsSoonAsItIsReported() = runTest {
        val sam = add("Sam")
        val viewModel = editor(ViewModelStore(), PersonEditorRoute(sam.id))
        advanceUntilIdle()

        viewModel.send(PersonEditorIntent.InputPending(isPending = true))
        assertEquals(EditorDraft.Changed, drafts.now())
        advanceUntilIdle()

        viewModel.send(PersonEditorIntent.InputPending(isPending = false))
        assertEquals(EditorDraft.Changed, drafts.now(), "State still has the typing")
        advanceUntilIdle()
        assertEquals(EditorDraft.Unchanged, drafts.now())
    }

    private suspend fun add(name: String): Person {
        val created = repository.create(PersonDetails(name, Accent.Blue, IdentityShape.Arch, Relation.Me))
        assertIs<Outcome.Success<Person>>(created)
        return created.value
    }

    private fun TestScope.editor(store: ViewModelStore, route: PersonEditorRoute): PersonEditorViewModel {
        val factory = viewModelFactory {
            initializer {
                PersonEditorViewModel(
                    route,
                    repository,
                    navigation,
                    drafts,
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                )
            }
        }
        return ViewModelProvider.create(store, factory)[PersonEditorViewModel::class]
    }
}
