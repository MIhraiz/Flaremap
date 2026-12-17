package com.raddware.flaremap.feature.people.impl.switcher

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.NoticeEntry
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase the switcher uses (MVI-06), with and without notices. */
class PersonSwitcherReducerTest {
    private val sam = SwitcherRow("p1", "Sam", Accent.Blue, IdentityShape.Square, active = true, TodayStatus.Logged)
    private val noor = SwitcherRow("p2", "Noor", Accent.Olive, IdentityShape.Arch, active = false, TodayStatus.NotYet)
    private val one = listOf(sam)
    private val several = listOf(sam, noor)
    private val loading = PersonSwitcherState()
    private val empty = PersonSwitcherState(phase = ScreenPhase.Empty)
    private val error = PersonSwitcherState(phase = ScreenPhase.Error(ScreenError.Unexpected))
    private val content = PersonSwitcherState(phase = ScreenPhase.Content(), people = several)
    private val nothingShown = listOf(loading, empty, error)
    private val all = nothingShown + content
    private val kinds = listOf(PersonSwitcherFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)

    /** No notice, and one already numbered 4 with the count at 5. */
    private val noticeSets = listOf(
        emptyList<NoticeEntry<PersonSwitcherNotice>>() to 0,
        listOf(NoticeEntry<PersonSwitcherNotice>(4, PersonSwitcherNotice.TodayDidNotLoad)) to 5,
    )

    @Test
    fun loadingWithNothingShownIsLoadingAndKeepsTheNotices() {
        for ((notices, count) in noticeSets) {
            for (state in nothingShown) {
                assertEquals(
                    loading.withNotices(notices, count),
                    PersonSwitcherReducer.reduce(state.withNotices(notices, count), PersonSwitcherPartial.Loading),
                )
            }
        }
    }

    /** The people stay as they are while they load again, as the people list's do (S402). */
    @Test
    fun loadingWithPeopleShownChangesNothing() {
        for ((notices, count) in noticeSets) {
            val shown = content.withNotices(notices, count)
            assertEquals(shown, PersonSwitcherReducer.reduce(shown, PersonSwitcherPartial.Loading))
        }
    }

    /** One person and several are content; nobody is empty; the rows come as given; no notice is touched (MVI-02). */
    @Test
    fun loadedPeopleAreContentAndNobodyIsEmptyAndTheNoticesStay() {
        for ((notices, count) in noticeSets) {
            for (state in all) {
                val from = state.withNotices(notices, count)
                assertEquals(
                    PersonSwitcherState(ScreenPhase.Content(), one, notices, count),
                    PersonSwitcherReducer.reduce(from, PersonSwitcherPartial.Loaded(one)),
                )
                assertEquals(
                    PersonSwitcherState(ScreenPhase.Content(), several, notices, count),
                    PersonSwitcherReducer.reduce(from, PersonSwitcherPartial.Loaded(several)),
                )
                assertEquals(
                    PersonSwitcherState(ScreenPhase.Empty, emptyList(), notices, count),
                    PersonSwitcherReducer.reduce(from, PersonSwitcherPartial.Loaded(emptyList())),
                )
            }
        }
    }

    /** A switch elsewhere moves the mark, and a check-in today turns the dot, with nothing else changed. */
    @Test
    fun aLaterLoadReplacesTheRows() {
        val switched = listOf(sam.copy(active = false), noor.copy(active = true, today = TodayStatus.Logged))

        assertEquals(
            content.copy(people = switched),
            PersonSwitcherReducer.reduce(content, PersonSwitcherPartial.Loaded(switched)),
        )
    }

    /** Each failure kind reaches State as itself (UI-16). */
    @Test
    fun eachFailureWithNothingShownIsItsOwnErrorAndKeepsTheNotices() {
        for (kind in kinds) {
            for ((notices, count) in noticeSets) {
                for (state in nothingShown) {
                    assertEquals(
                        PersonSwitcherState(ScreenPhase.Error(kind), emptyList(), notices, count),
                        PersonSwitcherReducer.reduce(
                            state.withNotices(notices, count),
                            PersonSwitcherPartial.Failed(kind),
                        ),
                    )
                }
            }
        }
    }

    /** With people shown a failure keeps them in Content and adds the refresh notice after the others (MVI-02). */
    @Test
    fun aFailureWithPeopleShownKeepsThemAndAddsTheRefreshNotice() {
        for (kind in kinds) {
            for ((notices, count) in noticeSets) {
                assertEquals(
                    content.withNotices(
                        notices + NoticeEntry(count, PersonSwitcherNotice.RefreshFailed),
                        count + 1,
                    ),
                    PersonSwitcherReducer.reduce(
                        content.withNotices(notices, count),
                        PersonSwitcherPartial.Failed(kind),
                    ),
                )
            }
        }
    }

    /** Today's failure is a notice in every phase; the people and the phase stay (owner, 2026-12-17). */
    @Test
    fun todaysFailureAddsItsNoticeAndChangesNothingElse() {
        for ((notices, count) in noticeSets) {
            for (state in all) {
                val from = state.withNotices(notices, count)
                assertEquals(
                    from.withNotices(notices + NoticeEntry(count, PersonSwitcherNotice.TodayDidNotLoad), count + 1),
                    PersonSwitcherReducer.reduce(from, PersonSwitcherPartial.TodayFailed),
                )
            }
        }
    }

    /** A failed switch is a notice naming the person; the switcher stays as it was. */
    @Test
    fun aFailedSwitchAddsItsNoticeAndChangesNothingElse() {
        for ((notices, count) in noticeSets) {
            for (state in all) {
                val from = state.withNotices(notices, count)
                assertEquals(
                    from.withNotices(notices + NoticeEntry(count, PersonSwitcherNotice.SwitchFailed("p2")), count + 1),
                    PersonSwitcherReducer.reduce(from, PersonSwitcherPartial.SwitchFailed("p2")),
                )
            }
        }
    }

    /** Two notices in one frame are both kept, in the order they came, with their own numbers (MVI-10). */
    @Test
    fun twoNoticesInOneFrameAreBothKeptInOrder() {
        val after = PersonSwitcherReducer.reduce(
            PersonSwitcherReducer.reduce(content, PersonSwitcherPartial.TodayFailed),
            PersonSwitcherPartial.SwitchFailed("p2"),
        )

        assertEquals(
            listOf(
                NoticeEntry<PersonSwitcherNotice>(0, PersonSwitcherNotice.TodayDidNotLoad),
                NoticeEntry(1, PersonSwitcherNotice.SwitchFailed("p2")),
            ),
            after.notices,
        )
    }

    /** A notice equal to one just removed gets a new number, so the screen sends it again (MVI-10). */
    @Test
    fun aNoticeEqualToOneJustRemovedGetsANewNumber() {
        val first = PersonSwitcherReducer.reduce(content, PersonSwitcherPartial.TodayFailed)
        val cleared = PersonSwitcherReducer.reduce(first, PersonSwitcherPartial.NoticeCleared(0))
        val again = PersonSwitcherReducer.reduce(cleared, PersonSwitcherPartial.TodayFailed)

        assertEquals(listOf(NoticeEntry<PersonSwitcherNotice>(1, PersonSwitcherNotice.TodayDidNotLoad)), again.notices)
    }

    /** Clearing removes only the notice with that number, in every phase; an unknown number changes nothing. */
    @Test
    fun clearingANoticeRemovesOnlyTheOneNumbered() {
        val two = listOf<NoticeEntry<PersonSwitcherNotice>>(
            NoticeEntry(4, PersonSwitcherNotice.TodayDidNotLoad),
            NoticeEntry(5, PersonSwitcherNotice.RefreshFailed),
        )
        for (state in all) {
            val from = state.withNotices(two, 6)
            assertEquals(
                from.withNotices(two.drop(1), 6),
                PersonSwitcherReducer.reduce(from, PersonSwitcherPartial.NoticeCleared(4)),
            )
            assertEquals(from, PersonSwitcherReducer.reduce(from, PersonSwitcherPartial.NoticeCleared(9)))
        }
    }

    private fun PersonSwitcherState.withNotices(
        notices: List<NoticeEntry<PersonSwitcherNotice>>,
        count: Int,
    ): PersonSwitcherState = copy(notices = notices, noticeCount = count)
}
