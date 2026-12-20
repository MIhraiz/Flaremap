package com.raddware.flaremap.feature.illnesses.impl.editor

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.EditedMetric
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.navigation.EditorDrafts
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.impl.FakeEditorDrafts
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The editor's requests in the hand-back end with its ViewModel, and the Processor uses the key the ViewModel ends. */
class IllnessEditorViewModelTest {
    @Test
    fun clearingTheViewModelEndsTheRequestsOfItsOwnEditorOnly() = runTest {
        val handBack = MetricHandBack(SequentialIdGenerator("key-"))
        val store = ViewModelStore()
        val factory = viewModelFactory {
            initializer {
                IllnessEditorViewModel(
                    IllnessEditorRoute(),
                    NoSource,
                    EditorLinks(handBack, FakeIllnessesNavigation(), FakeEditorDrafts()),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                )
            }
        }
        ViewModelProvider.create(store, factory)[IllnessEditorViewModel::class]
        // The ViewModel took the first editor key; the request of another editor is not its to end.
        val own = handBack.open(MetricRequest("key-1", metricKey = null, details = null))
        val other = handBack.open(MetricRequest("other", metricKey = null, details = null))
        assertNotNull(handBack.request(own))

        store.clear()

        assertNull(handBack.request(own))
        assertEquals("other", handBack.request(other)?.editorKey)
    }

    /** ADR 0004, amendment of 2026-12-20: the app can ask it from its creation until it is cleared. */
    @Test
    fun itIsInTheAppsDraftsFromItsCreationUntilItIsCleared() = runTest {
        val drafts = FakeEditorDrafts()
        val store = ViewModelStore()
        editor(store, drafts)

        assertEquals<NavKey?>(IllnessEditorRoute(), drafts.route)
        assertEquals(EditorDraft.Unchanged, drafts.now())

        store.clear()
        assertNull(drafts.route)
    }

    /**
     * A colour picked, or a letter typed, and then a navigation in the same moment, with nothing run between them: the
     * navigation is judged two turns of the main queue later (the Store that takes the tap, then the navigator), and
     * the change is in State by then.
     */
    @Test
    fun aChangeIsInTheDraftBeforeANavigationAskedForRightAfterIt() = runTest {
        for (changes in listOf(
            listOf(IllnessEditorIntent.AccentChosen(Accent.Olive)),
            listOf(IllnessEditorIntent.InputPending(isPending = true)),
            listOf(
                IllnessEditorIntent.ShapeChosen(IdentityShape.Arch),
                IllnessEditorIntent.ShapeChosen(IllnessForm().shape),
                IllnessEditorIntent.AccentChosen(Accent.Olive),
            ),
        )) {
            val drafts = FakeEditorDrafts()
            val viewModel = editor(ViewModelStore(), drafts)
            advanceUntilIdle()
            val main = TestAppDispatchers(testScheduler).main
            var judged: EditorDraft? = null

            changes.forEach(viewModel::dispatch)
            CoroutineScope(main).launch { launch { judged = drafts.now() } }
            advanceUntilIdle()

            assertEquals(EditorDraft.Changed, judged, "After $changes")
        }
    }

    /** Typing reported in the same event as a Back or Escape: the draft has it at once, before a turn of the queue. */
    @Test
    fun typingIsInTheDraftAsSoonAsItIsReported() = runTest {
        val drafts = FakeEditorDrafts()
        val viewModel = editor(ViewModelStore(), drafts)
        advanceUntilIdle()

        viewModel.send(IllnessEditorIntent.InputPending(isPending = true))
        assertEquals(EditorDraft.Changed, drafts.now())
        advanceUntilIdle()

        viewModel.send(IllnessEditorIntent.InputPending(isPending = false))
        assertEquals(EditorDraft.Changed, drafts.now(), "State still has the typing")
        advanceUntilIdle()
        assertEquals(EditorDraft.Unchanged, drafts.now())
    }

    private fun TestScope.editor(store: ViewModelStore, drafts: EditorDrafts): IllnessEditorViewModel {
        val factory = viewModelFactory {
            initializer {
                IllnessEditorViewModel(
                    IllnessEditorRoute(),
                    NoSource,
                    EditorLinks(MetricHandBack(SequentialIdGenerator("key-")), FakeIllnessesNavigation(), drafts),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                )
            }
        }
        return ViewModelProvider.create(store, factory)[IllnessEditorViewModel::class]
    }
}

/** A source that gives nothing; a blank editor reads none. */
private object NoSource : IllnessEditorSource {
    override fun illness(illnessId: String): Flow<Outcome<StoredIllness?>> = emptyFlow()

    override suspend fun template(key: String): Outcome<IllnessTemplate?> = Outcome.Success(null)

    override suspend fun create(
        details: IllnessDetails,
        metrics: List<MetricDetails>,
        templateKey: String?,
    ): Outcome<MetricSave<Unit>> = Outcome.Success(MetricSave.Saved(Unit))

    override suspend fun saveEdits(
        illnessId: String,
        details: IllnessDetails,
        metrics: List<EditedMetric>,
    ): Outcome<MetricSave<Unit>> = Outcome.Success(MetricSave.Saved(Unit))

    override suspend fun archive(illnessId: String): Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun restore(illnessId: String): Outcome<Unit> = Outcome.Success(Unit)
}
