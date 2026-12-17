package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase Trackers uses (MVI-06), with and without a notice and a kept switch. */
class TrackersReducerTest {
    private val toastOne = FakeToast()
    private val toastTwo = FakeToast()

    private val sam = TrackersPerson("sam", "Sam")
    private val all = listOf(TrackerKey.Stress, TrackerKey.Exercise, TrackerKey.Water)
    private val values = TrackersValues(sam, all, setOf(TrackerKey.Water))

    private val loading = TrackersState()
    private val error = TrackersState(phase = ScreenPhase.Error(ScreenError.Unexpected))
    private val content = TrackersState(
        phase = ScreenPhase.Content(),
        person = sam,
        trackers = all,
        enabled = setOf(TrackerKey.Stress),
    )
    private val nothingShown = listOf(loading, error)
    private val phases = nothingShown + content
    private val notices = listOf(null, TrackersNotice.RefreshFailed, TrackersNotice.DidNotSave(on(TrackerKey.Water)))
    private val kinds = listOf(TrackersFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)

    private fun on(key: TrackerKey, person: String = "sam", on: Boolean = true) = TrackerChange(person, key, on)

    @Test
    fun loadingWithNothingShownIsLoading() {
        for (notice in notices) {
            for (state in nothingShown) {
                assertEquals(loading.with(notice), TrackersReducer.reduce(state.with(notice), TrackersPartial.Loading))
            }
        }
    }

    @Test
    fun loadingWithTheSwitchesShownChangesNothing() {
        for (notice in notices) {
            assertEquals(content.with(notice), TrackersReducer.reduce(content.with(notice), TrackersPartial.Loading))
        }
    }

    @Test
    fun loadedSwitchesAreContentWhateverThePhaseAndTheNoticeStays() {
        for (notice in notices) {
            for (state in phases) {
                assertEquals(
                    TrackersState(
                        phase = ScreenPhase.Content(),
                        person = sam,
                        trackers = all,
                        enabled = setOf(TrackerKey.Water),
                        notices = noticesOf(notice),
                        noticeCount = countOf(notice),
                    ),
                    TrackersReducer.reduce(state.with(notice), TrackersPartial.Loaded(values)),
                )
            }
        }
    }

    /** A load that arrives while a failed switch is kept does not end the keeping (S520). */
    @Test
    fun loadedSwitchesKeepAFailedSwitch() {
        val state = content.copy(kept = keptOf(on(TrackerKey.Water)))

        assertEquals(state.kept, TrackersReducer.reduce(state, TrackersPartial.Loaded(values)).kept)
    }

    @Test
    fun eachFailureWithNothingShownIsItsOwnErrorAndKeepsTheNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                for (state in nothingShown) {
                    assertEquals(
                        TrackersState(
                            phase = ScreenPhase.Error(kind),
                            notices = noticesOf(notice),
                            noticeCount = countOf(notice),
                        ),
                        TrackersReducer.reduce(state.with(notice), TrackersPartial.Failed(kind)),
                    )
                }
            }
        }
    }

    /** MVI-02: a failure with the switches shown keeps them and is the refresh notice. */
    @Test
    fun aFailureWithTheSwitchesShownKeepsThemAndIsTheRefreshNotice() {
        val kept = content.copy(kept = keptOf(on(TrackerKey.Water)))

        val reduced = TrackersReducer.reduce(kept, TrackersPartial.Failed(TrackersFailure.DidNotLoad))

        assertEquals(
            kept.copy(notices = listOf(NoticeEntry(0, TrackersNotice.RefreshFailed)), noticeCount = 1),
            reduced,
        )
    }

    @Test
    fun aSavedSwitchEndsItsOwnKeepingOnly() {
        for (state in phases) {
            val kept = state.copy(kept = keptOf(on(TrackerKey.Water), toastOne) + keptOf(on(TrackerKey.Stress)))

            val reduced = TrackersReducer.reduce(kept, TrackersPartial.Saved(on(TrackerKey.Water)))

            assertEquals(keptOf(on(TrackerKey.Stress)), reduced.kept)
            assertEquals(kept.copy(kept = reduced.kept), reduced)
        }
    }

    @Test
    fun aFailedSaveKeepsThePositionWithItsToastAndChangesNothingElse() {
        for (state in phases) {
            val reduced = TrackersReducer.reduce(state, TrackersPartial.SaveFailed(on(TrackerKey.Water), toastOne))

            assertEquals(state.copy(kept = keptOf(on(TrackerKey.Water), toastOne)), reduced)
        }
    }

    /** A second failure of the same switch replaces the first, with its own toast. */
    @Test
    fun aLaterFailureOfTheSameSwitchReplacesTheEarlierOne() {
        val first = TrackersReducer.reduce(content, TrackersPartial.SaveFailed(on(TrackerKey.Water), toastOne))

        val second = TrackersReducer.reduce(
            first,
            TrackersPartial.SaveFailed(on(TrackerKey.Water, on = false), toastTwo),
        )

        assertEquals(keptOf(on(TrackerKey.Water, on = false), toastTwo), second.kept)
    }

    @Test
    fun aSaveThatThrewKeepsNothingForItsSwitchAndIsTheNotice() {
        for (state in phases) {
            val kept = state.copy(kept = keptOf(on(TrackerKey.Water)) + keptOf(on(TrackerKey.Stress)))

            val reduced = TrackersReducer.reduce(kept, TrackersPartial.SaveThrew(on(TrackerKey.Water)))

            assertEquals(keptOf(on(TrackerKey.Stress)), reduced.kept)
            assertEquals(
                listOf(NoticeEntry<TrackersNotice>(0, TrackersNotice.DidNotSave(on(TrackerKey.Water)))),
                reduced.notices,
            )
        }
    }

    @Test
    fun theEndOfTheToastReleasesItsOwnKeepingOnly() {
        for (state in phases) {
            val kept = state.copy(kept = keptOf(on(TrackerKey.Water), toastOne) + keptOf(on(TrackerKey.Stress)))

            val reduced = TrackersReducer.reduce(kept, TrackersPartial.KeptReleased(on(TrackerKey.Water), toastOne))

            assertEquals(keptOf(on(TrackerKey.Stress)), reduced.kept)
        }
    }

    /** S568: the late end of an earlier failure's toast does not release the later failure's switch. */
    @Test
    fun theEndOfAnEarlierToastKeepsALaterFailure() {
        val kept = content.copy(kept = keptOf(on(TrackerKey.Water), toastTwo))

        assertEquals(kept, TrackersReducer.reduce(kept, TrackersPartial.KeptReleased(on(TrackerKey.Water), toastOne)))
    }

    /** A kept switch of one person is not the other person's: the slot has the person in it. */
    @Test
    fun aReleaseForAnotherPersonKeepsThisPersonsSwitch() {
        val kept = content.copy(kept = keptOf(on(TrackerKey.Water, person = "ann"), toastOne))
        val released = TrackersReducer.reduce(
            kept,
            TrackersPartial.KeptReleased(on(TrackerKey.Water, person = "sam"), toastOne),
        )

        assertEquals(kept, released)
    }

    @Test
    fun clearingANoticeRemovesOnlyTheOneNumberedAndChangesNothingElse() {
        for (state in phases) {
            val shown = TrackersReducer.reduce(
                TrackersReducer.reduce(state, TrackersPartial.SaveThrew(on(TrackerKey.Water))),
                TrackersPartial.SaveThrew(on(TrackerKey.Water)),
            )

            assertEquals(listOf(0, 1), shown.notices.map(NoticeEntry<TrackersNotice>::id))
            assertEquals(
                shown.copy(notices = shown.notices.drop(1)),
                TrackersReducer.reduce(shown, TrackersPartial.NoticeCleared(0)),
            )
            assertEquals(
                shown.copy(notices = shown.notices.take(1)),
                TrackersReducer.reduce(shown, TrackersPartial.NoticeCleared(1)),
            )
        }
    }

    /** MVI-10: a removal and a new equal notice reduced together: the new one has a new number. */
    @Test
    fun aNoticeEqualToOneJustRemovedGetsANewNumber() {
        val first = TrackersReducer.reduce(content, TrackersPartial.SaveThrew(on(TrackerKey.Water)))
        val removed = TrackersReducer.reduce(first, TrackersPartial.NoticeCleared(0))
        val again = TrackersReducer.reduce(removed, TrackersPartial.SaveThrew(on(TrackerKey.Water)))

        assertEquals(
            listOf(NoticeEntry<TrackersNotice>(1, TrackersNotice.DidNotSave(on(TrackerKey.Water)))),
            again.notices,
        )
        assertEquals(2, again.noticeCount)
    }

    @Test
    fun noticesAreAppendedInTheOrderTheyArose() {
        val after = TrackersReducer.reduce(
            TrackersReducer.reduce(content, TrackersPartial.SaveThrew(on(TrackerKey.Water))),
            TrackersPartial.Failed(ScreenError.Unexpected),
        )

        assertEquals(
            listOf(
                NoticeEntry<TrackersNotice>(0, TrackersNotice.DidNotSave(on(TrackerKey.Water))),
                NoticeEntry<TrackersNotice>(1, TrackersNotice.RefreshFailed),
            ),
            after.notices,
        )
    }

    @Test
    fun retryingTheLoadClearsOnlyTheRefreshNotices() {
        val dropped = TrackersNotice.DidNotSave(on(TrackerKey.Water))
        val shown = content.copy(
            notices = listOf(
                NoticeEntry<TrackersNotice>(0, TrackersNotice.RefreshFailed),
                NoticeEntry<TrackersNotice>(1, dropped),
                NoticeEntry<TrackersNotice>(2, TrackersNotice.RefreshFailed),
            ),
            noticeCount = 3,
        )

        assertEquals(
            content.copy(notices = listOf(NoticeEntry<TrackersNotice>(1, dropped)), noticeCount = 3),
            TrackersReducer.reduce(shown, TrackersPartial.RefreshNoticesCleared),
        )
    }

    /** The shown position is the kept one of the shown person's switch, else the stored one. */
    @Test
    fun aSwitchShowsTheKeptPositionOfTheShownPersonOnly() {
        val kept = content.copy(
            kept = keptOf(on(TrackerKey.Stress, on = false)) + keptOf(on(TrackerKey.Water, person = "ann")),
        )

        assertEquals(false, kept.isShownOn(TrackerKey.Stress))
        assertEquals(false, kept.isShownOn(TrackerKey.Water))
        assertEquals(true, content.isShownOn(TrackerKey.Stress))
    }

    private fun TrackersState.with(notice: TrackersNotice?) =
        copy(notices = noticesOf(notice), noticeCount = countOf(notice))

    private fun noticesOf(notice: TrackersNotice?) = listOfNotNull(notice).mapIndexed(::NoticeEntry)

    private fun countOf(notice: TrackersNotice?) = if (notice == null) 0 else 1

    /** A toast handle told apart from another by identity. */
    private class FakeToast : ToastHandle {
        override val status: ToastStatus = ToastStatus.Showing

        override fun dismiss() = Unit

        override suspend fun awaitEnded(): ToastEnd = ToastEnd.Dismissed
    }
}
