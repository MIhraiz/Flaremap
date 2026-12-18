package com.raddware.flaremap.feature.illnesses.impl.templates

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation
import com.raddware.flaremap.feature.illnesses.impl.RecordingToaster
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The screen's toasts end with its entry: leaving the back stack clears the ViewModel, which dismisses them. */
class TemplatesViewModelTest {
    private fun TestScope.viewModel(
        source: TemplatesSource,
        toaster: RecordingToaster = RecordingToaster(),
        store: ViewModelStore = ViewModelStore(),
    ): TemplatesViewModel {
        val factory = viewModelFactory {
            initializer {
                TemplatesViewModel(
                    source,
                    FakeIllnessesNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    toaster,
                )
            }
        }
        return ViewModelProvider.create(store, factory)[TemplatesViewModel::class]
    }

    /** The templates load when the screen opens, with no intent from the screen (MVI-13). */
    @Test
    fun theTemplatesLoadWhenTheScreenOpens() = runTest {
        val offered = listOf(TemplateOption("ibs", "IBS", listOf("Pain")))
        val viewModel = viewModel(templatesOf(offered))

        advanceUntilIdle()

        assertEquals(TemplatesState(ScreenPhase.Content(), offered), viewModel.state.value)
    }

    @Test
    fun leavingTheScreenDismissesItsToast() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val viewModel = viewModel(NoTemplates, toaster, store)
        val toast = TemplatesNotice.RefreshFailed.toast(viewModel::dispatch)

        viewModel.toasts.show(toast)
        assertEquals(listOf(toast), toaster.shown)
        assertEquals(emptyList(), toaster.dismissed)

        store.clear()

        assertEquals(listOf(toast), toaster.dismissed)
    }
}

private fun templatesOf(offered: List<TemplateOption>) = object : TemplatesSource {
    override fun templates(): Flow<Outcome<List<TemplateOption>>> = flowOf(Outcome.Success(offered))
}

/** A source that never gives templates. */
private object NoTemplates : TemplatesSource {
    override fun templates(): Flow<Outcome<List<TemplateOption>>> = emptyFlow()
}
