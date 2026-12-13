package com.raddware.flaremap.feature.settings.impl.appearance

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.choice.DisplaySizeChoice
import com.raddware.flaremap.feature.settings.impl.choice.LanguageChoice
import com.raddware.flaremap.feature.settings.impl.choice.MotionChoice
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase Appearance uses (MVI-06), with and without a notice and a kept choice. */
class AppearanceReducerTest {
    /** Two toasts of failed saves, told apart by identity. */
    private val toastOne = FakeToast()
    private val toastTwo = FakeToast()

    private val values = AppearanceValues(
        ThemeChoice.Dark,
        LanguageChoice.Arabic,
        DisplaySizeChoice.Compact,
        MotionChoice.Reduced,
    )
    private val loading = AppearanceState()
    private val error = AppearanceState(phase = ScreenPhase.Error(ScreenError.Unexpected))
    private val content = AppearanceState(
        phase = ScreenPhase.Content(),
        theme = ThemeChoice.Light,
        language = LanguageChoice.English,
        displaySize = DisplaySizeChoice.Default,
        motion = MotionChoice.Full,
    )
    private val nothingShown = listOf(loading, error)
    private val all = nothingShown + content
    private val notices =
        listOf(null, AppearanceNotice.RefreshFailed, AppearanceNotice.DidNotSave(SettingChange.Theme(ThemeChoice.Dark)))
    private val kinds = listOf(AppearanceFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)
    private val dark = SettingChange.Theme(ThemeChoice.Dark)
    private val reduced = SettingChange.Motion(MotionChoice.Reduced)

    @Test
    fun loadingWithNothingShownIsLoading() {
        for (notice in notices) {
            for (state in nothingShown) {
                assertEquals(
                    loading.with(notice),
                    AppearanceReducer.reduce(state.with(notice), AppearancePartial.Loading),
                )
            }
        }
    }

    /** The choices stay as they are while they load again. */
    @Test
    fun loadingWithTheChoicesShownChangesNothing() {
        for (notice in notices) {
            assertEquals(
                content.with(notice),
                AppearanceReducer.reduce(content.with(notice), AppearancePartial.Loading),
            )
        }
    }

    @Test
    fun loadedChoicesAreContentWhateverThePhaseAndTheNoticeStays() {
        for (notice in notices) {
            for (state in all) {
                val reduced = AppearanceReducer.reduce(state.with(notice), AppearancePartial.Loaded(values))

                assertEquals(
                    AppearanceState(
                        phase = ScreenPhase.Content(),
                        theme = ThemeChoice.Dark,
                        language = LanguageChoice.Arabic,
                        displaySize = DisplaySizeChoice.Compact,
                        motion = MotionChoice.Reduced,
                        notices = noticesOf(notice),
                        noticeCount = countOf(notice),
                    ),
                    reduced,
                )
            }
        }
    }

    /** A load that arrives while a failed choice is kept does not end the keeping (S520). */
    @Test
    fun loadedChoicesKeepAFailedChoiceAndTheSheet() {
        val state = content.copy(kept = keptOf(dark), languageSheetOpen = true)

        val reduced = AppearanceReducer.reduce(state, AppearancePartial.Loaded(values))

        assertEquals(keptOf(dark), reduced.kept)
        assertEquals(true, reduced.languageSheetOpen)
    }

    /** Each failure kind reaches State as itself (UI-16). */
    @Test
    fun eachFailureWithNothingShownIsItsOwnErrorAndKeepsTheNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                for (state in nothingShown) {
                    assertEquals(
                        AppearanceState(
                            phase = ScreenPhase.Error(kind),
                            notices = noticesOf(notice),
                            noticeCount = countOf(notice),
                        ),
                        AppearanceReducer.reduce(state.with(notice), AppearancePartial.Failed(kind)),
                    )
                }
            }
        }
    }

    /** MVI-02: the choices stay and the failure is the refresh notice. */
    @Test
    fun eachFailureWithTheChoicesShownKeepsThemAndIsTheRefreshNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                assertEquals(
                    content.with(notice).copy(
                        notices =
                        noticesOf(notice) +
                            NoticeEntry<AppearanceNotice>(countOf(notice), AppearanceNotice.RefreshFailed),
                        noticeCount = countOf(notice) + 1,
                    ),
                    AppearanceReducer.reduce(content.with(notice), AppearancePartial.Failed(kind)),
                )
            }
        }
    }

    /** S520: the control keeps the failed choice, with its failure's number; the notice is left as it is. */
    @Test
    fun aFailedSaveKeepsTheChoiceWithItsAttempt() {
        for (state in all) {
            val reduced = AppearanceReducer.reduce(state, AppearancePartial.SaveFailed(dark, toastOne))

            assertEquals(state.copy(kept = state.kept + keptOf(dark, toastOne)), reduced)
        }
        assertEquals(ThemeChoice.Dark, content.copy(kept = keptOf(dark)).shownTheme)
        assertEquals(ThemeChoice.Light, content.shownTheme)
    }

    /** S520: a save that threw clears its setting's kept choice, leaves the others and is the notice. */
    @Test
    fun aSaveThatThrewKeepsNothingForItsSettingAndIsTheNotice() {
        for (state in all) {
            val kept = state.copy(kept = keptOf(dark, toastOne) + keptOf(reduced, toastTwo))

            assertEquals(
                state.copy(
                    kept = keptOf(reduced, toastTwo),
                    notices = listOf(NoticeEntry<AppearanceNotice>(0, AppearanceNotice.DidNotSave(dark))),
                    noticeCount = 1,
                ),
                AppearanceReducer.reduce(kept, AppearancePartial.SaveThrew(dark)),
            )
        }
    }

    @Test
    fun theKeptChoiceIsShownOnlyByItsOwnControl() {
        val state = content.copy(kept = keptOf(reduced))

        assertEquals(MotionChoice.Reduced, state.shownMotion)
        assertEquals(ThemeChoice.Light, state.shownTheme)
        assertEquals(DisplaySizeChoice.Default, state.shownDisplaySize)
        assertEquals(LanguageChoice.English, state.shownLanguage)
        assertEquals(
            LanguageChoice.Arabic,
            content.copy(kept = keptOf(SettingChange.Language(LanguageChoice.Arabic))).shownLanguage,
        )
        val size = SettingChange.DisplaySize(DisplaySizeChoice.Compact)
        assertEquals(DisplaySizeChoice.Compact, content.copy(kept = keptOf(size)).shownDisplaySize)
    }

    /** A save of the same setting, with any value, ends the keeping; another setting's save does not. */
    @Test
    fun aSavedChoiceEndsTheKeepingOfItsOwnSettingOnly() {
        for (notice in notices) {
            val kept = content.copy(kept = keptOf(dark), notices = noticesOf(notice), noticeCount = countOf(notice))

            assertEquals(
                content.copy(notices = noticesOf(notice), noticeCount = countOf(notice)),
                AppearanceReducer.reduce(kept, AppearancePartial.Saved(SettingChange.Theme(ThemeChoice.Light))),
            )
            assertEquals(kept, AppearanceReducer.reduce(kept, AppearancePartial.Saved(reduced)))
            assertEquals(
                content.with(notice),
                AppearanceReducer.reduce(content.with(notice), AppearancePartial.Saved(dark)),
            )
        }
    }

    @Test
    fun aClosedToastReleasesTheKeptChoiceItBelongsTo() {
        val kept = content.copy(kept = keptOf(dark, toastOne))

        assertEquals(
            content,
            AppearanceReducer.reduce(kept, AppearancePartial.KeptReleased(dark, toastOne)),
        )
        // Nothing is kept for Motion, so its toast's closing changes nothing.
        assertEquals(kept, AppearanceReducer.reduce(kept, AppearancePartial.KeptReleased(reduced, toastOne)))
        assertEquals(content, AppearanceReducer.reduce(content, AppearancePartial.KeptReleased(dark, toastOne)))
    }

    /** S520 with two settings: each setting keeps its own failed choice, and each toast releases only its own. */
    @Test
    fun aFailureOfAnotherSettingDoesNotDropTheFirstKeptChoice() {
        val first = AppearanceReducer.reduce(content, AppearancePartial.SaveFailed(dark, toastOne))
        val both = AppearanceReducer.reduce(first, AppearancePartial.SaveFailed(reduced, toastTwo))

        assertEquals(keptOf(dark, toastOne) + keptOf(reduced, toastTwo), both.kept)
        assertEquals(ThemeChoice.Dark, both.shownTheme)
        assertEquals(MotionChoice.Reduced, both.shownMotion)

        val themeToastClosed = AppearanceReducer.reduce(both, AppearancePartial.KeptReleased(dark, toastOne))
        assertEquals(keptOf(reduced, toastTwo), themeToastClosed.kept)
        val motionToastClosed = AppearanceReducer.reduce(both, AppearancePartial.KeptReleased(reduced, toastTwo))
        assertEquals(keptOf(dark, toastOne), motionToastClosed.kept)
        // A save of one setting ends only its own keeping.
        val themeSaved = AppearanceReducer.reduce(both, AppearancePartial.Saved(dark))
        assertEquals(keptOf(reduced, toastTwo), themeSaved.kept)
    }

    /** The same choice failing twice: the first failure's toast closing must not release the second's. */
    @Test
    fun aClosedEarlierToastOfTheSameChoiceDoesNotReleaseALaterFailure() {
        val kept = content.copy(kept = keptOf(dark, toastTwo))

        assertEquals(kept, AppearanceReducer.reduce(kept, AppearancePartial.KeptReleased(dark, toastOne)))
    }

    @Test
    fun theLanguageSheetOpensAndClosesWhateverElseIsShown() {
        for (state in all) {
            assertEquals(
                state.copy(languageSheetOpen = true),
                AppearanceReducer.reduce(state, AppearancePartial.LanguageSheetOpened),
            )
            assertEquals(
                state,
                AppearanceReducer.reduce(state.copy(languageSheetOpen = true), AppearancePartial.LanguageSheetClosed),
            )
        }
    }

    /** MVI-10: clearing removes only the notice numbered, and changes nothing else. */
    @Test
    fun clearingANoticeRemovesOnlyTheOneNumberedAndChangesNothingElse() {
        for (state in all) {
            val shown = AppearanceReducer.reduce(
                AppearanceReducer.reduce(state.copy(kept = keptOf(dark)), AppearancePartial.SaveThrew(dark)),
                AppearancePartial.SaveThrew(dark),
            )
            val ids = shown.notices.map(NoticeEntry<AppearanceNotice>::id)

            assertEquals(listOf(0, 1), ids)
            assertEquals(
                shown.copy(notices = shown.notices.drop(1)),
                AppearanceReducer.reduce(shown, AppearancePartial.NoticeCleared(0)),
            )
            assertEquals(
                shown.copy(notices = shown.notices.take(1)),
                AppearanceReducer.reduce(shown, AppearancePartial.NoticeCleared(1)),
            )
        }
    }

    /** MVI-10: a removal and a new equal notice reduced together: the new one has a new number. */
    @Test
    fun aNoticeEqualToOneJustRemovedGetsANewNumber() {
        val first = AppearanceReducer.reduce(content, AppearancePartial.SaveThrew(dark))
        val removed = AppearanceReducer.reduce(first, AppearancePartial.NoticeCleared(0))
        val again = AppearanceReducer.reduce(removed, AppearancePartial.SaveThrew(dark))

        assertEquals(listOf(NoticeEntry<AppearanceNotice>(1, AppearanceNotice.DidNotSave(dark))), again.notices)
        assertEquals(2, again.noticeCount)
    }

    /** MVI-10: notices that arise one after another are all kept, in order, each with the next number. */
    @Test
    fun noticesAreAppendedInTheOrderTheyArose() {
        val after = AppearanceReducer.reduce(
            AppearanceReducer.reduce(content, AppearancePartial.SaveThrew(dark)),
            AppearancePartial.Failed(ScreenError.Unexpected),
        )

        assertEquals(
            listOf(
                NoticeEntry<AppearanceNotice>(0, AppearanceNotice.DidNotSave(dark)),
                NoticeEntry<AppearanceNotice>(1, AppearanceNotice.RefreshFailed),
            ),
            after.notices,
        )
    }

    /** Retrying the load makes the refresh notices stale and leaves the others. */
    @Test
    fun retryingTheLoadClearsOnlyTheRefreshNotices() {
        val shown = content.copy(
            notices = listOf(
                NoticeEntry<AppearanceNotice>(0, AppearanceNotice.RefreshFailed),
                NoticeEntry<AppearanceNotice>(1, AppearanceNotice.DidNotSave(dark)),
                NoticeEntry<AppearanceNotice>(2, AppearanceNotice.RefreshFailed),
            ),
            noticeCount = 3,
        )

        assertEquals(
            content.copy(
                notices = listOf(NoticeEntry<AppearanceNotice>(1, AppearanceNotice.DidNotSave(dark))),
                noticeCount = 3,
            ),
            AppearanceReducer.reduce(shown, AppearancePartial.RefreshNoticesCleared),
        )
    }

    private fun AppearanceState.with(notice: AppearanceNotice?) =
        copy(notices = noticesOf(notice), noticeCount = countOf(notice))

    private fun noticesOf(notice: AppearanceNotice?) = listOfNotNull(notice).mapIndexed(::NoticeEntry)

    private fun countOf(notice: AppearanceNotice?) = if (notice == null) 0 else 1

    /** A toast handle told apart from another by identity. */
    private class FakeToast : ToastHandle {
        override val status: ToastStatus = ToastStatus.Showing

        override fun dismiss() = Unit

        override suspend fun awaitEnded(): ToastEnd = ToastEnd.Dismissed
    }
}
