package com.raddware.flaremap.feature.settings.impl

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.inventory.DataCounts
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.trackers.InputStyle
import com.raddware.flaremap.core.data.trackers.TrackerDefinition
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.platform.DataPlace
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakeDataInventory
import com.raddware.flaremap.core.testing.FakeDataLocation
import com.raddware.flaremap.core.testing.FakeDeviceLock
import com.raddware.flaremap.core.testing.FakeFileExport
import com.raddware.flaremap.core.testing.FakeHaptics
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeReportMail
import com.raddware.flaremap.core.testing.FakeScreenMasking
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.FakeShowEveryone
import com.raddware.flaremap.core.testing.FakeTrackerDefinitionRepository
import com.raddware.flaremap.core.testing.FakeTrackerRepository
import com.raddware.flaremap.core.testing.FakeUnlockGate
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.toast.Toast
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
import com.raddware.flaremap.feature.settings.impl.logs.FakeCrashReports
import com.raddware.flaremap.feature.settings.impl.logs.FakeLogArchive
import com.raddware.flaremap.feature.settings.impl.logs.LogsIntent
import com.raddware.flaremap.feature.settings.impl.logs.LogsState
import com.raddware.flaremap.feature.settings.impl.logs.LogsToasts
import com.raddware.flaremap.feature.settings.impl.logs.LogsViewModel
import com.raddware.flaremap.feature.settings.impl.logs.logRecords
import com.raddware.flaremap.feature.settings.impl.privacy.LockTimeout
import com.raddware.flaremap.feature.settings.impl.privacy.PrivacyChange
import com.raddware.flaremap.feature.settings.impl.privacy.PrivacyIntent
import com.raddware.flaremap.feature.settings.impl.privacy.PrivacyToasts
import com.raddware.flaremap.feature.settings.impl.privacy.PrivacyUnlock
import com.raddware.flaremap.feature.settings.impl.privacy.PrivacyViewModel
import com.raddware.flaremap.feature.settings.impl.privacy.StoredPrivacySettings
import com.raddware.flaremap.feature.settings.impl.stored.StoredIntent
import com.raddware.flaremap.feature.settings.impl.stored.StoredMessage
import com.raddware.flaremap.feature.settings.impl.stored.StoredRecords
import com.raddware.flaremap.feature.settings.impl.stored.StoredState
import com.raddware.flaremap.feature.settings.impl.stored.StoredToasts
import com.raddware.flaremap.feature.settings.impl.stored.StoredViewModel
import com.raddware.flaremap.feature.settings.impl.trackers.RepositoryTrackerSwitches
import com.raddware.flaremap.feature.settings.impl.trackers.TrackerChange
import com.raddware.flaremap.feature.settings.impl.trackers.TrackersIntent
import com.raddware.flaremap.feature.settings.impl.trackers.TrackersNotice
import com.raddware.flaremap.feature.settings.impl.trackers.TrackersToasts
import com.raddware.flaremap.feature.settings.impl.trackers.TrackersViewModel
import com.raddware.flaremap.feature.settings.impl.trackers.toast
import kotlinx.coroutines.flow.MutableStateFlow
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

    private class TrackersFixture(val people: FakePersonRepository = FakePersonRepository()) {
        val definitions = FakeTrackerDefinitionRepository(
            listOf(TrackerDefinition(TrackerKey.Stress, InputStyle.ShapeScale, null)),
        )
        val repository = FakeTrackerRepository(definitions, people = people)
        val active = FakeActivePerson(people)
    }

    private fun TestScope.trackers(
        fixture: TrackersFixture,
        toaster: RecordingToaster,
        store: ViewModelStore,
    ): TrackersViewModel {
        val factory = viewModelFactory {
            initializer {
                TrackersViewModel(
                    RepositoryTrackerSwitches(fixture.active, fixture.repository, fixture.definitions),
                    fixture.repository,
                    FakeSettingsNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    TrackersToasts(toaster),
                )
            }
        }
        return ViewModelProvider.create(store, factory)[TrackersViewModel::class]
    }

    private suspend fun TrackersFixture.person(): String {
        val made = people.create(PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me))
        return (made as com.raddware.flaremap.core.common.Outcome.Success).value.id
    }

    @Test
    fun leavingTrackersDismissesItsToastAndStayingKeepsIt() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val viewModel = trackers(TrackersFixture(), toaster, store)
        val toast = TrackersNotice.RefreshFailed.toast(viewModel::dispatch)

        viewModel.toasts.show(toast)
        assertEquals(listOf(toast), toaster.shown)
        assertEquals(emptyList(), toaster.dismissed)

        store.clear()

        assertEquals(listOf(toast), toaster.dismissed)
    }

    /** The wait for a failed save's toast runs on the Store's scope, so clearing the ViewModel ends it (MVI-10). */
    @Test
    fun clearingTrackersEndsItsWaitForAToast() = runTest {
        val fixture = TrackersFixture()
        val personId = fixture.person()
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val viewModel = trackers(fixture, toaster, store)
        advanceUntilIdle()
        fixture.repository.failure = AppError.Storage
        viewModel.dispatch(TrackersIntent.Switch(TrackerChange(personId, TrackerKey.Stress, on = true)))
        advanceUntilIdle()
        assertEquals(1, toaster.waiting)

        store.clear()
        advanceUntilIdle()

        assertEquals(0, toaster.waiting)
        assertEquals(toaster.shown, toaster.dismissed)
    }

    /** "Try again" on a failed save's toast reaches the ViewModel's Store (the toasts' `send` is its dispatch). */
    @Test
    fun theTrackersFailureToastsTryAgainSavesAgainThroughTheViewModel() = runTest {
        val fixture = TrackersFixture()
        val personId = fixture.person()
        val toaster = RecordingToaster()
        val viewModel = trackers(fixture, toaster, ViewModelStore())
        advanceUntilIdle()
        fixture.repository.failure = AppError.Storage
        viewModel.dispatch(TrackersIntent.Switch(TrackerChange(personId, TrackerKey.Stress, on = true)))
        advanceUntilIdle()

        fixture.repository.failure = null
        toaster.end(ToastEnd.Acted)
        checkNotNull(toaster.action()).onAction()
        advanceUntilIdle()

        assertEquals(setOf(TrackerKey.Stress), viewModel.state.value.enabled)
    }

    private fun TestScope.privacy(
        settings: FakeSettingsStore,
        toaster: RecordingToaster,
        store: ViewModelStore,
    ): PrivacyViewModel {
        val factory = viewModelFactory {
            initializer {
                val lock = FakeDeviceLock()
                val people = FakePersonRepository()
                val languages = object : LanguageSource {
                    override val language = MutableStateFlow(AppLanguage.English)
                }
                PrivacyViewModel(
                    StoredPrivacySettings(
                        settings,
                        people,
                        FakeShowEveryone(people, settings),
                        lock,
                        FakeScreenMasking(),
                    ),
                    PrivacyUnlock(lock, languages),
                    FakeSettingsNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    PrivacyToasts(toaster),
                )
            }
        }
        return ViewModelProvider.create(store, factory)[PrivacyViewModel::class]
    }

    /** Privacy's toasts end with its entry, and its wait for a failed save's toast ends with it too (MVI-10). */
    @Test
    fun clearingPrivacyDismissesItsToastsAndEndsItsWait() = runTest {
        val settings = FakeSettingsStore()
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val viewModel = privacy(settings, toaster, store)
        advanceUntilIdle()
        settings.writeFailure = AppError.Storage
        viewModel.dispatch(PrivacyIntent.Change(PrivacyChange.Mask(on = true)))
        advanceUntilIdle()
        assertEquals(1, toaster.waiting)

        store.clear()
        advanceUntilIdle()

        assertEquals(0, toaster.waiting)
        assertEquals(toaster.shown, toaster.dismissed)
    }

    /** "Try again" on a failed save's toast reaches the ViewModel's Store. */
    @Test
    fun thePrivacyFailureToastsTryAgainSavesAgainThroughTheViewModel() = runTest {
        val settings = FakeSettingsStore()
        val toaster = RecordingToaster()
        val viewModel = privacy(settings, toaster, ViewModelStore())
        advanceUntilIdle()
        settings.writeFailure = AppError.Storage
        viewModel.dispatch(PrivacyIntent.Change(PrivacyChange.Timeout(LockTimeout.AtOnce)))
        advanceUntilIdle()

        settings.writeFailure = null
        toaster.end(ToastEnd.Acted)
        checkNotNull(toaster.action()).onAction()
        advanceUntilIdle()

        assertEquals(LockTimeout.AtOnce, viewModel.state.value.timeout)
    }

    private fun TestScope.stored(
        inventory: FakeDataInventory,
        files: FakeFileExport,
        toaster: RecordingToaster,
        store: ViewModelStore,
    ): StoredViewModel {
        val languages = object : LanguageSource {
            override val language = MutableStateFlow(AppLanguage.English)
        }
        val location = FakeDataLocation(DataPlace.ComputerAndItsBackups)
        val factory = viewModelFactory {
            initializer {
                val navigation = FakeSettingsNavigation().apply { storedOpen.value = true }
                StoredViewModel(
                    StoredRecords(inventory, files, location, FakeUnlockGate(), navigation, languages),
                    navigation,
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    StoredToasts(toaster),
                )
            }
        }
        return ViewModelProvider.create(store, factory)[StoredViewModel::class]
    }

    /** Where the data is and whether files can be saved are right from the first frame, then the counts load. */
    @Test
    fun whatIsStoredKnowsThePlatformAtOnceAndLoadsTheCounts() = runTest {
        val counts = DataCounts(people = 1, illnesses = 2, checkIns = 3, meals = 4, sleep = 5, treatments = 6)
        val viewModel =
            stored(FakeDataInventory(counts), FakeFileExport(isAvailable = false), RecordingToaster(), ViewModelStore())
        val first = StoredState(DataPlace.ComputerAndItsBackups, canExport = false)
        assertEquals(first, viewModel.state.value)

        advanceUntilIdle()

        assertEquals(first.copy(phase = ScreenPhase.Content(), counts = counts), viewModel.state.value)
    }

    @Test
    fun clearingWhatIsStoredDismissesItsToasts() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val viewModel = stored(FakeDataInventory(), FakeFileExport(), toaster, store)
        viewModel.dispatch(StoredIntent.Export)
        advanceUntilIdle()
        assertEquals(listOf<Toast>(Toast.Info(StoredMessage.ExportSaved)), toaster.shown)

        store.clear()

        assertEquals(toaster.shown, toaster.dismissed)
    }

    private fun TestScope.logs(
        settings: FakeSettingsStore,
        toaster: RecordingToaster,
        store: ViewModelStore,
    ): LogsViewModel {
        val factory = viewModelFactory {
            initializer {
                LogsViewModel(
                    logRecords(FakeLogArchive(), FakeCrashReports(), FakeReportMail(false), RecordingToaster()),
                    settings,
                    FakeSettingsNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    LogsToasts(toaster),
                )
            }
        }
        return ViewModelProvider.create(store, factory)[LogsViewModel::class]
    }

    /** The platform is known from the first frame; the toasts and the wait for them end with the entry. */
    @Test
    fun logsKnowThePlatformAtOnceAndClearingDismissesTheirToasts() = runTest {
        val settings = FakeSettingsStore()
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val viewModel = logs(settings, toaster, store)
        assertEquals(LogsState(canShare = false), viewModel.state.value)
        advanceUntilIdle()
        settings.writeFailure = AppError.Storage
        viewModel.dispatch(LogsIntent.SetLogging(on = false))
        advanceUntilIdle()
        assertEquals(1, toaster.waiting)

        store.clear()
        advanceUntilIdle()

        assertEquals(0, toaster.waiting)
        assertEquals(toaster.shown, toaster.dismissed)
    }

    /** "Try again" on a failed save's toast reaches the ViewModel's Store. */
    @Test
    fun theLogsFailureToastsTryAgainSavesAgainThroughTheViewModel() = runTest {
        val settings = FakeSettingsStore()
        val toaster = RecordingToaster()
        val viewModel = logs(settings, toaster, ViewModelStore())
        advanceUntilIdle()
        settings.writeFailure = AppError.Storage
        viewModel.dispatch(LogsIntent.SetLogging(on = false))
        advanceUntilIdle()

        settings.writeFailure = null
        toaster.end(ToastEnd.Acted)
        checkNotNull(toaster.action()).onAction()
        advanceUntilIdle()

        assertEquals(false, viewModel.state.value.logOn)
    }
}
