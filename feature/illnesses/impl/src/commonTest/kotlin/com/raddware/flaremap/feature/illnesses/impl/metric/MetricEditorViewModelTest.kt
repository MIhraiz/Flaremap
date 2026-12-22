package com.raddware.flaremap.feature.illnesses.impl.metric

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.impl.FakeEditorDrafts
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricHandBack
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricRequest
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A half-filled metric is a change the app asks about before a navigation drops it (owner, 2026-12-22, S994). */
class MetricEditorViewModelTest {
    private val handBack = MetricHandBack(SequentialIdGenerator("key-"))
    private val navigation = FakeIllnessesNavigation()
    private val drafts = FakeEditorDrafts()
    private val route = MetricEditorRoute(handBack.open(MetricRequest("editor", metricKey = null, details = null)))

    @Test
    fun itIsInTheAppsDraftsFromItsCreationUntilItIsCleared() = runTest {
        val store = ViewModelStore()
        editor(store)
        advanceUntilIdle()

        assertEquals<NavKey?>(route, drafts.route)
        assertEquals(EditorDraft.Unchanged, drafts.now())

        store.clear()
        assertNull(drafts.route)
    }

    @Test
    fun aHalfFilledMetricIsChangedUntilTheDraftTakesIt() = runTest {
        val viewModel = editor(ViewModelStore())
        advanceUntilIdle()

        viewModel.send(MetricEditorIntent.NameChanged("Itch"))
        advanceUntilIdle()
        assertEquals(EditorDraft.Changed, drafts.now())

        viewModel.send(MetricEditorIntent.Save)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.finished)
        assertEquals(EditorDraft.Unchanged, drafts.now(), "Answered: nothing to lose")
        assertEquals(listOf<FakeIllnessesNavigation.Call>(FakeIllnessesNavigation.Call.CloseMetric), navigation.calls)
    }

    /** Typing reported in the same event as a navigation: the draft has it at once, before any turn of the queue. */
    @Test
    fun typingIsInTheDraftAsSoonAsItIsReported() = runTest {
        val viewModel = editor(ViewModelStore())
        advanceUntilIdle()

        viewModel.send(MetricEditorIntent.InputPending(isPending = true))
        assertEquals(EditorDraft.Changed, drafts.now())
        advanceUntilIdle()

        viewModel.send(MetricEditorIntent.InputPending(isPending = false))
        assertEquals(EditorDraft.Changed, drafts.now(), "State still has the typing")
        advanceUntilIdle()
        assertEquals(EditorDraft.Unchanged, drafts.now())
    }

    private fun TestScope.editor(store: ViewModelStore): MetricEditorViewModel {
        val factory = viewModelFactory {
            initializer {
                MetricEditorViewModel(
                    route,
                    handBack,
                    navigation,
                    drafts,
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                )
            }
        }
        return ViewModelProvider.create(store, factory)[MetricEditorViewModel::class]
    }
}
