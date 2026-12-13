package com.raddware.flaremap.feature.illnesses.impl.list

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation
import com.raddware.flaremap.feature.illnesses.impl.RecordingToaster
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The list's toasts end with its entry: leaving the back stack clears the ViewModel, which dismisses them (MVI-10). */
class IllnessesViewModelTest {
    @Test
    fun leavingTheListDismissesItsToastAndStayingKeepsIt() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val factory = viewModelFactory {
            initializer {
                IllnessesViewModel(
                    NoRows,
                    FakeIllnessesNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    toaster,
                )
            }
        }
        val viewModel = ViewModelProvider.create(store, factory)[IllnessesViewModel::class]
        val toast = IllnessesNotice.RefreshFailed.toast(viewModel::dispatch)

        viewModel.toasts.show(toast)
        assertEquals(listOf(toast), toaster.shown)
        assertEquals(emptyList(), toaster.dismissed)

        store.clear()

        assertEquals(listOf(toast), toaster.dismissed)
    }
}

/** A source that never gives rows. */
private object NoRows : IllnessRowsSource {
    override fun rows(): Flow<Outcome<IllnessRows>> = emptyFlow()
}
