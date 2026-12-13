package com.raddware.flaremap.feature.settings.impl

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.testing.FakeHaptics
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.feature.settings.impl.appearance.AppearanceIntent
import com.raddware.flaremap.feature.settings.impl.appearance.AppearanceNotice
import com.raddware.flaremap.feature.settings.impl.appearance.AppearanceToasts
import com.raddware.flaremap.feature.settings.impl.appearance.AppearanceViewModel
import com.raddware.flaremap.feature.settings.impl.appearance.toast
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice
import com.raddware.flaremap.feature.settings.impl.list.SettingsListIntent
import com.raddware.flaremap.feature.settings.impl.list.SettingsListNotice
import com.raddware.flaremap.feature.settings.impl.list.SettingsListToasts
import com.raddware.flaremap.feature.settings.impl.list.SettingsListViewModel
import com.raddware.flaremap.feature.settings.impl.list.toast
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The screens' toasts end with their entry: leaving the back stack clears the ViewModel, which dismisses them. */
class SettingsViewModelsTest {
    private fun TestScope.appearance(
        toaster: RecordingToaster,
        store: ViewModelStore,
        settings: FakeSettingsStore = FakeSettingsStore(),
    ): AppearanceViewModel {
        val factory = viewModelFactory {
            initializer {
                AppearanceViewModel(
                    settings,
                    FakeSettingsNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    AppearanceToasts(toaster),
                )
            }
        }
        return ViewModelProvider.create(store, factory)[AppearanceViewModel::class]
    }

    private fun TestScope.list(
        toaster: RecordingToaster,
        store: ViewModelStore,
        haptics: FakeHaptics = FakeHaptics(),
        settings: FakeSettingsStore = FakeSettingsStore(),
    ): SettingsListViewModel {
        val factory = viewModelFactory {
            initializer {
                SettingsListViewModel(
                    settings,
                    haptics,
                    FakeSettingsNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    SettingsListToasts(toaster),
                )
            }
        }
        return ViewModelProvider.create(store, factory)[SettingsListViewModel::class]
    }

    @Test
    fun leavingAppearanceDismissesItsToastAndStayingKeepsIt() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val viewModel = appearance(toaster, store)
        val toast = AppearanceNotice.RefreshFailed.toast(viewModel::dispatch)

        viewModel.toasts.show(toast)
        assertEquals(listOf(toast), toaster.shown)
        assertEquals(emptyList(), toaster.dismissed)

        store.clear()

        assertEquals(listOf(toast), toaster.dismissed)
    }

    @Test
    fun leavingTheListDismissesItsToastAndStayingKeepsIt() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val viewModel = list(toaster, store)
        val toast = SettingsListNotice.RefreshFailed.toast(viewModel::dispatch)

        viewModel.toasts.show(toast)
        assertEquals(listOf(toast), toaster.shown)
        assertEquals(emptyList(), toaster.dismissed)

        store.clear()

        assertEquals(listOf(toast), toaster.dismissed)
    }

    /** The switch is hidden from the first frame on a device without haptics, never shown and then taken away. */
    @Test
    fun theListKnowsAtOnceWhetherTheDeviceHasHaptics() = runTest {
        val with = list(RecordingToaster(), ViewModelStore(), FakeHaptics(isAvailable = true))
        val without = list(RecordingToaster(), ViewModelStore(), FakeHaptics(isAvailable = false))

        assertEquals(true, with.state.value.hapticsAvailable)
        assertEquals(false, without.state.value.hapticsAvailable)
    }

    /** The wait for a failed save's toast runs on the Store's scope, so clearing the ViewModel ends it (MVI-10). */
    @Test
    fun clearingAppearanceEndsItsWaitForAToast() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val viewModel = appearance(toaster, store, FakeSettingsStore().also { it.writeFailure = AppError.Storage })
        viewModel.dispatch(AppearanceIntent.Choose(SettingChange.Theme(ThemeChoice.Dark)))
        advanceUntilIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(1, toaster.waiting)

        store.clear()
        advanceUntilIdle()

        assertEquals(0, toaster.waiting)
        assertEquals(toaster.shown, toaster.dismissed)
    }

    @Test
    fun clearingTheListEndsItsWaitForAToast() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val viewModel = list(toaster, store, settings = FakeSettingsStore().also { it.writeFailure = AppError.Storage })
        viewModel.dispatch(SettingsListIntent.SetHaptics(on = false))
        advanceUntilIdle()
        assertEquals(1, toaster.waiting)

        store.clear()
        advanceUntilIdle()

        assertEquals(0, toaster.waiting)
    }

    /** "Try again" on a failed save's toast reaches the ViewModel's Store (the toasts' `send` is its dispatch). */
    @Test
    fun theFailureToastsTryAgainSavesAgainThroughTheViewModel() = runTest {
        val toaster = RecordingToaster()
        val settings = FakeSettingsStore().also { it.writeFailure = AppError.Storage }
        val viewModel = appearance(toaster, ViewModelStore(), settings)
        viewModel.dispatch(AppearanceIntent.Choose(SettingChange.Theme(ThemeChoice.Dark)))
        advanceUntilIdle()

        settings.writeFailure = null
        toaster.end(ToastEnd.Acted)
        checkNotNull(toaster.action()).onAction()
        advanceUntilIdle()

        assertEquals(ThemeChoice.Dark, viewModel.state.value.theme)
    }
}
