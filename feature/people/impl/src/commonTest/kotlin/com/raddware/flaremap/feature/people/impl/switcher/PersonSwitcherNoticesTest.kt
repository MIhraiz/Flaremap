package com.raddware.flaremap.feature.people.impl.switcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.people.impl.ArabicPeopleStrings
import com.raddware.flaremap.feature.people.impl.EnglishPeopleStrings
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation
import com.raddware.flaremap.feature.people.impl.NoticeEntry
import com.raddware.flaremap.feature.people.impl.RecordingToaster
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/**
 * The switcher's notices are Error toasts with "Try again" (S408), sent once and then dismissed by number (MVI-10), and
 * they end with the switcher's entry (NAV-05).
 */
class PersonSwitcherNoticesTest {
    /** Each notice's words in both languages, and what its "Try again" sends. */
    @Test
    fun eachNoticeIsAnErrorToastWithItsWordsAndItsTryAgain() {
        val expected = listOf(
            Triple(PersonSwitcherNotice.RefreshFailed, EnglishPeopleStrings.didNotUpdate, PersonSwitcherIntent.Retry),
            Triple(
                PersonSwitcherNotice.TodayDidNotLoad,
                EnglishPeopleStrings.todayDidNotLoad,
                PersonSwitcherIntent.Retry,
            ),
            Triple(
                PersonSwitcherNotice.SwitchFailed("p2"),
                EnglishPeopleStrings.switchFailed,
                PersonSwitcherIntent.Switch("p2"),
            ),
        )
        for ((notice, words, retry) in expected) {
            val intents = mutableListOf<PersonSwitcherIntent>()
            val toast = assertIs<Toast.Error>(notice.toast { intents += it })

            assertEquals(words, toast.message.resolve(AppLanguage.English), "$notice")
            val action = assertNotNull(toast.action)
            assertEquals(EnglishPeopleStrings.tryAgain, action.label.resolve(AppLanguage.English))
            assertEquals(ArabicPeopleStrings.tryAgain, action.label.resolve(AppLanguage.Arabic))
            assertEquals(ToastActionIcon.Retry, action.icon)
            action.onAction()
            assertEquals(listOf(retry), intents, "$notice")
        }
        val switchFailed = PersonSwitcherNotice.SwitchFailed("p2").toast {}
        assertEquals(ArabicPeopleStrings.switchFailed, switchFailed.message.resolve(AppLanguage.Arabic))
    }

    /** MVI-10: two notices in one frame are each sent once and each dismissed by its number; none is sent again. */
    @Test
    fun noticesAreEachSentOnceThenDismissedByNumber() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<PersonSwitcherIntent>()
        var notices by mutableStateOf<List<NoticeEntry<PersonSwitcherNotice>>>(emptyList())
        setContent { SendPersonSwitcherNotices(notices, PersonSwitcherToasts(toaster)) { intents += it } }
        waitForIdle()
        assertEquals(emptyList(), toaster.shown)

        notices = listOf(
            NoticeEntry(0, PersonSwitcherNotice.TodayDidNotLoad),
            NoticeEntry(1, PersonSwitcherNotice.SwitchFailed("p2")),
        )
        waitForIdle()
        assertEquals(2, toaster.shown.size)
        assertEquals(
            listOf<PersonSwitcherIntent>(PersonSwitcherIntent.DismissNotice(0), PersonSwitcherIntent.DismissNotice(1)),
            intents,
        )

        notices = listOf(NoticeEntry(1, PersonSwitcherNotice.SwitchFailed("p2")))
        waitForIdle()
        assertEquals(2, toaster.shown.size)
        assertEquals(2, intents.size)
    }

    /**
     * The entry sends the switcher's notices: a State with today's failure shows the toast "Today's entries did not
     * load" once and dismisses the notice by its number, with the people still shown.
     */
    @Test
    fun theEntrySendsTheSwitchersNoticesAsToasts() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<PersonSwitcherIntent>()
        val sam = SwitcherRow("p1", "Sam", Accent.Blue, IdentityShape.Square, true, TodayStatus.Unknown)
        val state = PersonSwitcherState(
            phase = ScreenPhase.Content(),
            people = listOf(sam),
            notices = listOf(NoticeEntry(0, PersonSwitcherNotice.TodayDidNotLoad)),
            noticeCount = 1,
        )
        setContent {
            AppTheme(darkTheme = false) {
                PersonSwitcherEntryContent(state, PersonSwitcherToasts(toaster)) { intents += it }
            }
        }
        waitForIdle()

        val toast = assertIs<Toast.Error>(toaster.shown.single())
        assertEquals(EnglishPeopleStrings.todayDidNotLoad, toast.message.resolve(AppLanguage.English))
        assertEquals(listOf<PersonSwitcherIntent>(PersonSwitcherIntent.DismissNotice(0)), intents)
        onNodeWithText("Sam").assertExists()
    }

    /** Leaving the switcher clears the ViewModel, which dismisses its toasts (NAV-05). */
    @Test
    fun leavingTheSwitcherDismissesItsToasts() = runTest {
        val toaster = RecordingToaster()
        val store = ViewModelStore()
        val people = FakePersonRepository()
        val source = object : SwitcherPeopleSource {
            override fun updates() = emptyFlow<SwitcherUpdate>()
        }
        val factory = viewModelFactory {
            initializer {
                PersonSwitcherViewModel(
                    source,
                    FakeActivePerson(people),
                    FakePeopleNavigation(),
                    StoreConfig(failFast = true) {},
                    TestAppDispatchers(testScheduler),
                    toaster,
                )
            }
        }
        val viewModel = ViewModelProvider.create(store, factory)[PersonSwitcherViewModel::class]
        val toast = PersonSwitcherNotice.SwitchFailed("p1").toast(viewModel::dispatch)

        viewModel.toasts.show(toast)
        assertEquals(listOf(toast), toaster.shown)
        assertEquals(emptyList(), toaster.dismissed)

        store.clear()

        assertEquals(listOf(toast), toaster.dismissed)
    }
}
