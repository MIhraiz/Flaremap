package com.raddware.flaremap.feature.people.impl.list

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation
import com.raddware.flaremap.feature.people.impl.RecordingToaster
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The list's toasts end with its entry: leaving the back stack clears the ViewModel, which dismisses them (MVI-10). */
class PeopleListViewModelTest {
    @Test
    fun leavingTheListDismissesItsToastAndStayingKeepsIt() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val factory = viewModelFactory {
            initializer {
                PeopleListViewModel(
                    FakePersonRepository(),
                    FakePeopleNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    toaster,
                )
            }
        }
        val viewModel = ViewModelProvider.create(store, factory)[PeopleListViewModel::class]
        val toast = PeopleListNotice.RefreshFailed.toast(viewModel::dispatch)

        viewModel.toasts.show(toast)
        assertEquals(listOf(toast), toaster.shown)
        assertEquals(emptyList(), toaster.dismissed)

        store.clear()

        assertEquals(listOf(toast), toaster.dismissed)
    }
}
