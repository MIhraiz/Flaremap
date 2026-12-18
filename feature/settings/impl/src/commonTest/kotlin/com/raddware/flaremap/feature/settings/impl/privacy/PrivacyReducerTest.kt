package com.raddware.flaremap.feature.settings.impl.privacy

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Every partial in each phase Privacy uses (MVI-06), with and without a notice, a kept choice and the question. */
class PrivacyReducerTest {
    private val toastOne = FakeToast()
    private val toastTwo = FakeToast()

    private val sam = PrivacyPerson("sam", "Sam", Accent.Rose, IdentityShape.Arch, isMe = true, hidden = false)
    private val noor = PrivacyPerson("noor", "Noor", Accent.Olive, IdentityShape.Pill, isMe = false, hidden = true)
    private val values = PrivacyValues(
        lock = LockAvailability.Available,
        masking = MaskingCoverage.AppSwitcherAndScreenshots,
        lockOn = true,
        timeout = LockTimeout.FiveMinutes,
        masked = true,
        people = listOf(sam, noor),
    )

    private val loading = PrivacyState()
    private val error = PrivacyState(phase = ScreenPhase.Error(ScreenError.Unexpected))
    private val content = PrivacyState(
        phase = ScreenPhase.Content(),
        lock = LockAvailability.Available,
        masking = MaskingCoverage.AppSwitcher,
        lockOn = false,
        people = listOf(sam),
    )
    private val nothingShown = listOf(loading, error)
    private val phases = nothingShown + content
    private val notices = listOf(null, PrivacyNotice.RefreshFailed, PrivacyNotice.DidNotSave(PrivacyChange.Mask(true)))
    private val kinds = listOf(PrivacyFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)
    private val question = LockOffQuestion(listOf("Noor"))

    private val lockOn = PrivacyChange.Lock(on = true)
    private val mask = PrivacyChange.Mask(on = true)
    private val hideNoor = PrivacyChange.Hide("noor", "Noor", hidden = false)

    @Test
    fun loadingWithNothingShownIsLoading() {
        for (notice in notices) {
            for (state in nothingShown) {
                assertEquals(loading.with(notice), PrivacyReducer.reduce(state.with(notice), PrivacyPartial.Loading))
            }
        }
    }

    @Test
    fun loadingWithTheSettingsShownChangesNothing() {
        for (notice in notices) {
            assertEquals(content.with(notice), PrivacyReducer.reduce(content.with(notice), PrivacyPartial.Loading))
        }
    }

    @Test
    fun loadedSettingsAreContentWhateverThePhaseAndTheNoticeStays() {
        for (notice in notices) {
            for (state in phases) {
                assertEquals(
                    PrivacyState(
                        phase = ScreenPhase.Content(),
                        lock = LockAvailability.Available,
                        masking = MaskingCoverage.AppSwitcherAndScreenshots,
                        lockOn = true,
                        timeout = LockTimeout.FiveMinutes,
                        masked = true,
                        people = listOf(sam, noor),
                        notices = noticesOf(notice),
                        noticeCount = countOf(notice),
                    ),
                    PrivacyReducer.reduce(state.with(notice), PrivacyPartial.Loaded(values)),
                )
            }
        }
    }

    /** S796: the lock read again changes what it offers and nothing else, in every phase, kept choice and question. */
    @Test
    fun theLockReadAgainChangesOnlyWhatItOffers() {
        for (notice in notices) {
            for (state in phases + content.copy(kept = keptOf(lockOn), lockOffQuestion = question)) {
                val before = state.with(notice).copy(lock = LockAvailability.NoCredential)

                val reduced = PrivacyReducer.reduce(before, PrivacyPartial.LockRead(LockAvailability.Available))

                assertEquals(before.copy(lock = LockAvailability.Available), reduced)
            }
        }
    }

    /** A load that arrives while a choice is kept or the question is open changes neither (S520). */
    @Test
    fun loadedSettingsKeepAFailedChoiceAndTheQuestion() {
        val state = content.copy(kept = keptOf(mask), lockOffQuestion = question)

        val reduced = PrivacyReducer.reduce(state, PrivacyPartial.Loaded(values))

        assertEquals(state.kept, reduced.kept)
        assertEquals(question, reduced.lockOffQuestion)
    }

    @Test
    fun eachFailureWithNothingShownIsItsOwnErrorAndKeepsTheNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                for (state in nothingShown) {
                    assertEquals(
                        PrivacyState(
                            phase = ScreenPhase.Error(kind),
                            notices = noticesOf(notice),
                            noticeCount = countOf(notice),
                        ),
                        PrivacyReducer.reduce(state.with(notice), PrivacyPartial.Failed(kind)),
                    )
                }
            }
        }
    }

    /** MVI-02: a failure with the settings shown keeps them and is the refresh notice. */
    @Test
    fun aFailureWithTheSettingsShownKeepsThemAndIsTheRefreshNotice() {
        val kept = content.copy(kept = keptOf(mask))

        val reduced = PrivacyReducer.reduce(kept, PrivacyPartial.Failed(PrivacyFailure.DidNotLoad))

        assertEquals(kept.copy(notices = listOf(NoticeEntry(0, PrivacyNotice.RefreshFailed)), noticeCount = 1), reduced)
    }

    @Test
    fun aSavedChangeEndsItsOwnKeepingOnly() {
        for (state in phases) {
            val kept = state.copy(kept = keptOf(mask, toastOne) + keptOf(lockOn))

            val reduced = PrivacyReducer.reduce(kept, PrivacyPartial.Saved(PrivacyChange.Mask(on = false)))

            assertEquals(keptOf(lockOn), reduced.kept)
            assertEquals(kept.copy(kept = reduced.kept), reduced)
        }
    }

    @Test
    fun aFailedSaveKeepsTheChoiceWithItsToastAndChangesNothingElse() {
        for (state in phases) {
            for (change in listOf(lockOn, PrivacyChange.Timeout(LockTimeout.AtOnce), mask, hideNoor)) {
                val reduced = PrivacyReducer.reduce(state, PrivacyPartial.SaveFailed(change, toastOne))

                assertEquals(state.copy(kept = keptOf(change, toastOne)), reduced)
            }
        }
    }

    @Test
    fun aLaterFailureOfTheSameControlReplacesTheEarlierOne() {
        val first = PrivacyReducer.reduce(content, PrivacyPartial.SaveFailed(lockOn, toastOne))

        val second = PrivacyReducer.reduce(first, PrivacyPartial.SaveFailed(PrivacyChange.Lock(on = false), toastTwo))

        assertEquals(keptOf(PrivacyChange.Lock(on = false), toastTwo), second.kept)
    }

    @Test
    fun aSaveThatThrewKeepsNothingForItsControlAndIsTheNotice() {
        for (state in phases) {
            val kept = state.copy(kept = keptOf(mask) + keptOf(hideNoor))

            val reduced = PrivacyReducer.reduce(kept, PrivacyPartial.SaveThrew(mask))

            assertEquals(keptOf(hideNoor), reduced.kept)
            assertEquals(listOf(NoticeEntry<PrivacyNotice>(0, PrivacyNotice.DidNotSave(mask))), reduced.notices)
        }
    }

    @Test
    fun theEndOfTheToastReleasesItsOwnKeepingOnly() {
        for (state in phases) {
            val kept = state.copy(kept = keptOf(mask, toastOne) + keptOf(hideNoor))

            val reduced = PrivacyReducer.reduce(kept, PrivacyPartial.KeptReleased(mask, toastOne))

            assertEquals(keptOf(hideNoor), reduced.kept)
        }
    }

    /** S568: the late end of an earlier failure's toast does not release the later failure's choice. */
    @Test
    fun theEndOfAnEarlierToastKeepsALaterFailure() {
        val kept = content.copy(kept = keptOf(mask, toastTwo))

        assertEquals(kept, PrivacyReducer.reduce(kept, PrivacyPartial.KeptReleased(mask, toastOne)))
    }

    /** One person's kept switch is not another's: the slot names the person. */
    @Test
    fun aReleaseForAnotherPersonKeepsThisPersonsSwitch() {
        val kept = content.copy(kept = keptOf(hideNoor, toastOne))

        val released = PrivacyReducer.reduce(
            kept,
            PrivacyPartial.KeptReleased(PrivacyChange.Hide("sam", "Sam", hidden = false), toastOne),
        )

        assertEquals(kept, released)
    }

    @Test
    fun theQuestionOpensAndClosesOnItsOwnPartialsOnly() {
        for (state in phases) {
            val asked = PrivacyReducer.reduce(state, PrivacyPartial.LockOffAsked(question))
            assertEquals(state.copy(lockOffQuestion = question), asked)

            assertEquals(state, PrivacyReducer.reduce(asked, PrivacyPartial.LockOffClosed))
        }
    }

    @Test
    fun closingTheQuestionWhenNoneIsOpenChangesNothing() {
        assertNull(PrivacyReducer.reduce(content, PrivacyPartial.LockOffClosed).lockOffQuestion)
        assertEquals(content, PrivacyReducer.reduce(content, PrivacyPartial.LockOffClosed))
    }

    @Test
    fun clearingANoticeRemovesOnlyTheOneNumberedAndChangesNothingElse() {
        for (state in phases) {
            val shown = PrivacyReducer.reduce(
                PrivacyReducer.reduce(state, PrivacyPartial.SaveThrew(mask)),
                PrivacyPartial.SaveThrew(mask),
            )

            assertEquals(listOf(0, 1), shown.notices.map(NoticeEntry<PrivacyNotice>::id))
            assertEquals(shown.copy(notices = shown.notices.drop(1)), PrivacyReducer.reduce(shown, cleared(0)))
            assertEquals(shown.copy(notices = shown.notices.take(1)), PrivacyReducer.reduce(shown, cleared(1)))
        }
    }

    /** MVI-10: a removal and a new equal notice reduced together: the new one has a new number. */
    @Test
    fun aNoticeEqualToOneJustRemovedGetsANewNumber() {
        val first = PrivacyReducer.reduce(content, PrivacyPartial.SaveThrew(mask))
        val removed = PrivacyReducer.reduce(first, cleared(0))
        val again = PrivacyReducer.reduce(removed, PrivacyPartial.SaveThrew(mask))

        assertEquals(listOf(NoticeEntry<PrivacyNotice>(1, PrivacyNotice.DidNotSave(mask))), again.notices)
        assertEquals(2, again.noticeCount)
    }

    @Test
    fun noticesAreAppendedInTheOrderTheyArose() {
        val after = PrivacyReducer.reduce(
            PrivacyReducer.reduce(content, PrivacyPartial.SaveThrew(mask)),
            PrivacyPartial.Failed(ScreenError.Unexpected),
        )

        assertEquals(
            listOf(
                NoticeEntry<PrivacyNotice>(0, PrivacyNotice.DidNotSave(mask)),
                NoticeEntry<PrivacyNotice>(1, PrivacyNotice.RefreshFailed),
            ),
            after.notices,
        )
    }

    @Test
    fun retryingTheLoadClearsOnlyTheRefreshNotices() {
        val dropped = PrivacyNotice.DidNotSave(mask)
        val shown = content.copy(
            notices = listOf(
                NoticeEntry<PrivacyNotice>(0, PrivacyNotice.RefreshFailed),
                NoticeEntry<PrivacyNotice>(1, dropped),
                NoticeEntry<PrivacyNotice>(2, PrivacyNotice.RefreshFailed),
            ),
            noticeCount = 3,
        )

        assertEquals(
            content.copy(notices = listOf(NoticeEntry<PrivacyNotice>(1, dropped)), noticeCount = 3),
            PrivacyReducer.reduce(shown, PrivacyPartial.RefreshNoticesCleared),
        )
    }

    /** Each control shows its kept choice while one is kept, else the stored value. */
    @Test
    fun eachControlShowsItsKeptChoiceElseTheStoredOne() {
        val stored = content.copy(people = listOf(sam, noor), timeout = LockTimeout.OneMinute)
        val kept = stored.copy(
            kept = keptOf(lockOn) + keptOf(PrivacyChange.Timeout(LockTimeout.FifteenMinutes)) + keptOf(mask) +
                keptOf(hideNoor),
        )

        assertEquals(listOf(false, false), listOf(stored.shownLockOn, stored.shownMasked))
        assertEquals(LockTimeout.OneMinute, stored.shownTimeout)
        assertEquals(true, stored.isShownHidden(noor))
        assertEquals(listOf(true, true), listOf(kept.shownLockOn, kept.shownMasked))
        assertEquals(LockTimeout.FifteenMinutes, kept.shownTimeout)
        assertEquals(false, kept.isShownHidden(noor))
        assertEquals(false, kept.isShownHidden(sam))
        assertEquals(listOf(noor), stored.hiddenPeople)
    }

    private fun cleared(id: Int) = PrivacyPartial.NoticeCleared(id)

    private fun PrivacyState.with(notice: PrivacyNotice?) =
        copy(notices = noticesOf(notice), noticeCount = countOf(notice))

    private fun noticesOf(notice: PrivacyNotice?) = listOfNotNull(notice).mapIndexed(::NoticeEntry)

    private fun countOf(notice: PrivacyNotice?) = if (notice == null) 0 else 1

    /** A toast handle told apart from another by identity. */
    private class FakeToast : ToastHandle {
        override val status: ToastStatus = ToastStatus.Showing

        override fun dismiss() = Unit

        override suspend fun awaitEnded(): ToastEnd = ToastEnd.Dismissed
    }
}
