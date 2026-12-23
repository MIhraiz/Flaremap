package com.raddware.flaremap.feature.settings.impl.list

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.feature.settings.api.SettingsSectionId
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase the Settings list uses (MVI-06), with and without a notice and a kept switch. */
class SettingsListReducerTest {
    /** Two toasts of failed saves, told apart by identity. */
    private val toastOne = FakeToast()
    private val toastTwo = FakeToast()

    private val loading = SettingsListState(hapticsAvailable = true)
    private val error = loading.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))
    private val content = loading.copy(phase = ScreenPhase.Content(), theme = ThemeChoice.Light, haptics = true)
    private val nothingShown = listOf(loading, error)
    private val all = nothingShown + content
    private val notices = listOf(
        null,
        SettingsListNotice.RefreshFailed,
        SettingsListNotice.DidNotSave(SettingChange.Haptics(on = true)),
    )
    private val kinds = listOf(SettingsListFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)

    @Test
    fun loadingWithNothingShownIsLoading() {
        for (notice in notices) {
            for (state in nothingShown) {
                assertEquals(
                    loading.with(notice),
                    SettingsListReducer.reduce(state.with(notice), SettingsListPartial.Loading),
                )
            }
        }
    }

    @Test
    fun loadingWithTheSettingsShownChangesNothing() {
        for (notice in notices) {
            assertEquals(
                content.with(notice),
                SettingsListReducer.reduce(content.with(notice), SettingsListPartial.Loading),
            )
        }
    }

    @Test
    fun loadedSettingsAreContentWhateverThePhaseAndTheNoticeStays() {
        for (notice in notices) {
            for (state in all) {
                assertEquals(
                    state.with(notice).copy(
                        phase = ScreenPhase.Content(),
                        theme = ThemeChoice.Dark,
                        haptics = false,
                        lockOn = true,
                        logOn = false,
                    ),
                    SettingsListReducer.reduce(
                        state.with(notice),
                        SettingsListPartial.Loaded(ThemeChoice.Dark, haptics = false, lockOn = true, logOn = false),
                    ),
                )
            }
        }
    }

    @Test
    fun eachFailureWithNothingShownIsItsOwnErrorAndKeepsTheNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                for (state in nothingShown) {
                    assertEquals(
                        loading.copy(
                            phase = ScreenPhase.Error(kind),
                            notices = noticesOf(notice),
                            noticeCount = countOf(notice),
                        ),
                        SettingsListReducer.reduce(state.with(notice), SettingsListPartial.Failed(kind)),
                    )
                }
            }
        }
    }

    /** MVI-02: the settings stay and the failure is the refresh notice. */
    @Test
    fun eachFailureWithTheSettingsShownKeepsThemAndIsTheRefreshNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                assertEquals(
                    content.with(notice).copy(
                        notices =
                        noticesOf(notice) +
                            NoticeEntry<SettingsListNotice>(countOf(notice), SettingsListNotice.RefreshFailed),
                        noticeCount = countOf(notice) + 1,
                    ),
                    SettingsListReducer.reduce(content.with(notice), SettingsListPartial.Failed(kind)),
                )
            }
        }
    }

    @Test
    fun theOpenSectionChangesWhateverTheOtherState() {
        for (state in all) {
            for (section in SettingsSectionId.entries + null) {
                assertEquals(
                    state.copy(openSection = section),
                    SettingsListReducer.reduce(state, SettingsListPartial.SectionChanged(section)),
                )
            }
        }
    }

    /** S520: the switch keeps the failed position, with its failure's number. */
    @Test
    fun aFailedHapticsSaveKeepsThePositionWithItsAttempt() {
        for (state in all) {
            for (on in listOf(true, false)) {
                assertEquals(
                    state.copy(keptHaptics = on, keptToast = toastOne),
                    SettingsListReducer.reduce(state, SettingsListPartial.HapticsSaveFailed(on, toastOne)),
                )
            }
        }
        val off = content.copy(haptics = true, keptHaptics = false)
        assertEquals(false, off.shownHaptics)
        assertEquals(true, content.shownHaptics)
    }

    /** S520: a save that threw keeps nothing and is the notice. */
    @Test
    fun aHapticsSaveThatThrewKeepsNothingAndIsTheNotice() {
        for (state in all) {
            assertEquals(
                state.copy(
                    keptHaptics = null,
                    keptToast = null,
                    notices = listOf(
                        NoticeEntry<SettingsListNotice>(
                            0,
                            SettingsListNotice.DidNotSave(SettingChange.Haptics(on = false)),
                        ),
                    ),
                    noticeCount = 1,
                ),
                SettingsListReducer.reduce(
                    state.copy(keptHaptics = false, keptToast = toastOne),
                    SettingsListPartial.HapticsSaveThrew(on = false),
                ),
            )
        }
    }

    @Test
    fun aSavedHapticsChoiceEndsTheKeeping() {
        for (notice in notices) {
            assertEquals(
                content.with(notice),
                SettingsListReducer.reduce(
                    content.copy(
                        keptHaptics = false,
                        keptToast = toastOne,
                        notices = noticesOf(notice),
                        noticeCount = countOf(notice),
                    ),
                    SettingsListPartial.HapticsSaved,
                ),
            )
            assertEquals(
                content.with(notice),
                SettingsListReducer.reduce(content.with(notice), SettingsListPartial.HapticsSaved),
            )
        }
    }

    @Test
    fun aClosedToastReleasesTheKeptPositionItBelongsTo() {
        val kept = content.copy(keptHaptics = false, keptToast = toastOne)

        assertEquals(
            content,
            SettingsListReducer.reduce(kept, SettingsListPartial.KeptReleased(on = false, toastOne)),
        )
        assertEquals(kept, SettingsListReducer.reduce(kept, SettingsListPartial.KeptReleased(on = true, toastOne)))
        assertEquals(
            content,
            SettingsListReducer.reduce(content, SettingsListPartial.KeptReleased(on = false, toastOne)),
        )
    }

    /** The same position failing twice: the first failure's toast closing must not release the second's. */
    @Test
    fun aClosedEarlierToastOfTheSamePositionDoesNotReleaseALaterFailure() {
        val kept = content.copy(keptHaptics = false, keptToast = toastTwo)

        assertEquals(kept, SettingsListReducer.reduce(kept, SettingsListPartial.KeptReleased(on = false, toastOne)))
    }

    /** MVI-10: clearing removes only the notice numbered, and changes nothing else. */
    @Test
    fun clearingANoticeRemovesOnlyTheOneNumberedAndChangesNothingElse() {
        for (state in all) {
            val shown = SettingsListReducer.reduce(
                SettingsListReducer.reduce(
                    state.copy(keptHaptics = true),
                    SettingsListPartial.HapticsSaveThrew(on = false),
                ),
                SettingsListPartial.HapticsSaveThrew(on = false),
            )
            val ids = shown.notices.map(NoticeEntry<SettingsListNotice>::id)

            assertEquals(listOf(0, 1), ids)
            assertEquals(
                shown.copy(notices = shown.notices.drop(1)),
                SettingsListReducer.reduce(shown, SettingsListPartial.NoticeCleared(0)),
            )
            assertEquals(
                shown.copy(notices = shown.notices.take(1)),
                SettingsListReducer.reduce(shown, SettingsListPartial.NoticeCleared(1)),
            )
        }
    }

    /** MVI-10: a removal and a new equal notice reduced together: the new one has a new number. */
    @Test
    fun aNoticeEqualToOneJustRemovedGetsANewNumber() {
        val first = SettingsListReducer.reduce(content, SettingsListPartial.HapticsSaveThrew(on = false))
        val removed = SettingsListReducer.reduce(first, SettingsListPartial.NoticeCleared(0))
        val again = SettingsListReducer.reduce(removed, SettingsListPartial.HapticsSaveThrew(on = false))

        assertEquals(
            listOf(NoticeEntry<SettingsListNotice>(1, thrown)),
            again.notices,
        )
        assertEquals(2, again.noticeCount)
    }

    /** MVI-10: notices that arise one after another are all kept, in order, each with the next number. */
    @Test
    fun noticesAreAppendedInTheOrderTheyArose() {
        val after = SettingsListReducer.reduce(
            SettingsListReducer.reduce(content, SettingsListPartial.HapticsSaveThrew(on = false)),
            SettingsListPartial.Failed(ScreenError.Unexpected),
        )

        assertEquals(
            listOf(
                NoticeEntry<SettingsListNotice>(0, SettingsListNotice.DidNotSave(SettingChange.Haptics(on = false))),
                NoticeEntry<SettingsListNotice>(1, SettingsListNotice.RefreshFailed),
            ),
            after.notices,
        )
    }

    /** Retrying the load makes the refresh notices stale and leaves the others. */
    @Test
    fun retryingTheLoadClearsOnlyTheRefreshNotices() {
        val shown = content.copy(
            notices = listOf(
                NoticeEntry<SettingsListNotice>(0, SettingsListNotice.RefreshFailed),
                NoticeEntry<SettingsListNotice>(1, SettingsListNotice.DidNotSave(SettingChange.Haptics(on = false))),
                NoticeEntry<SettingsListNotice>(2, SettingsListNotice.RefreshFailed),
            ),
            noticeCount = 3,
        )

        assertEquals(
            content.copy(
                notices = listOf(
                    NoticeEntry<SettingsListNotice>(1, thrown),
                ),
                noticeCount = 3,
            ),
            SettingsListReducer.reduce(shown, SettingsListPartial.RefreshNoticesCleared),
        )
    }

    private val thrown = SettingsListNotice.DidNotSave(SettingChange.Haptics(on = false))

    private fun SettingsListState.with(notice: SettingsListNotice?) =
        copy(notices = noticesOf(notice), noticeCount = countOf(notice))

    private fun noticesOf(notice: SettingsListNotice?) = listOfNotNull(notice).mapIndexed(::NoticeEntry)

    private fun countOf(notice: SettingsListNotice?) = if (notice == null) 0 else 1

    /** A toast handle told apart from another by identity. */
    private class FakeToast : ToastHandle {
        override val status: ToastStatus = ToastStatus.Showing

        override fun dismiss() = Unit

        override suspend fun awaitEnded(): ToastEnd = ToastEnd.Dismissed
    }
}
