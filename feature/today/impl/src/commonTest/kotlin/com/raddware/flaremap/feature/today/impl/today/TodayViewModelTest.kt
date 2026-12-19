package com.raddware.flaremap.feature.today.impl.today

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.today.impl.FakeTodayNavigation
import com.raddware.flaremap.feature.today.impl.RecordingToaster
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Today's toast ends with its entry: leaving the back stack clears the ViewModel, which dismisses it (MVI-10). */
class TodayViewModelTest {
    @Test
    fun leavingTodayDismissesItsToastAndStayingKeepsIt() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val factory = viewModelFactory {
            initializer {
                TodayViewModel(
                    FakeActivePerson(FakePersonRepository()),
                    FakeTodayNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    toaster,
                )
            }
        }
        val viewModel = ViewModelProvider.create(store, factory)[TodayViewModel::class]
        val toast = TodayNotice.RefreshFailed.toast(viewModel::dispatch)

        viewModel.toasts.show(toast)
        assertEquals(listOf(toast), toaster.shown)
        assertEquals(emptyList(), toaster.dismissed)

        store.clear()

        assertEquals(listOf(toast), toaster.dismissed)
    }
}
