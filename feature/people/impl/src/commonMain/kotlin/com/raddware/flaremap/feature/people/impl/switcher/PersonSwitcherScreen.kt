package com.raddware.flaremap.feature.people.impl.switcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppModalClose
import com.raddware.flaremap.core.designsystem.AppModalMenu
import com.raddware.flaremap.core.designsystem.AppPersonStatus
import com.raddware.flaremap.core.designsystem.AppPersonSwitchRow
import com.raddware.flaremap.core.designsystem.AppPersonToday
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.identityOf
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.people.impl.PeopleStrings
import com.raddware.flaremap.feature.people.impl.currentPeopleStrings

/**
 * The person switcher (SPEC A1, C3; app-shell hand-off; ADR 0004, the menu role): "People" with Close in the bottom
 * sheet at Compact, and the rows alone in the 320dp menu from Medium up, as the entry's role gives it. The phase is
 * drawn through `ScreenStateLayout` (UI-06) with the switcher's own failure in its error slot (UI-16). Content is a
 * row per person the user may see, each with today's status, the active one with the ring, the check and the tint
 * (S722), then the tonal "Add person" (S671). A tap on a person is the second of the two taps that switch (A1). Hidden
 * people are not in the State and nothing hints at them (03-b13). Every back reaches the host, which pops the entry; no
 * back interceptor is needed. [PersonSwitcherState.notices] are sent as toasts by the entry, not drawn here.
 */
@Composable
internal fun PersonSwitcherScreen(
    state: PersonSwitcherState,
    onIntent: (PersonSwitcherIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentPeopleStrings()
    AppModalMenu(
        title = strings.title,
        close = AppModalClose(strings.close) { onIntent(PersonSwitcherIntent.Close) },
        modifier = modifier,
    ) {
        ScreenStateLayout(
            phase = state.phase,
            onRetry = { onIntent(PersonSwitcherIntent.Retry) },
            modifier = Modifier.fillMaxWidth(),
            slots = ScreenStateSlots(error = personSwitcherErrorSlot(onIntent)),
        ) {
            PersonSwitcherRows(state.people, onIntent)
        }
    }
}

/**
 * The switcher's error slot (UI-16): its own failure with its own message and "Try again"; a failure with no kind goes
 * to the default slot. Moved here from the contract's commit with the screen, as the Settings screens did.
 */
private fun personSwitcherErrorSlot(
    onIntent: (PersonSwitcherIntent) -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = specificErrorSlot<PersonSwitcherFailure> { failure ->
    val strings = currentPeopleStrings()
    when (failure) {
        PersonSwitcherFailure.DidNotLoad -> ErrorState(
            message = strings.didNotLoad,
            action = ErrorStateAction(
                strings.tryAgain,
                onClick = { onIntent(PersonSwitcherIntent.Retry) },
                icon = AppIcons.Retry,
            ),
        )
    }
}

/** The rows a row gap apart, then "Add person" a block gap below them, 16dp from the start edge, as the list has. */
@Composable
private fun PersonSwitcherRows(people: List<SwitcherRow>, onIntent: (PersonSwitcherIntent) -> Unit) {
    val strings = currentPeopleStrings()
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.rowGap)) {
        people.forEach { person ->
            AppPersonSwitchRow(
                identity = identityOf(person.name, person.accent, person.shape),
                status = person.today.status(strings),
                active = person.active,
                onClick = { onIntent(PersonSwitcherIntent.Switch(person.id)) },
            )
        }
        AppButton(
            text = strings.addPerson,
            onClick = { onIntent(PersonSwitcherIntent.AddPerson) },
            modifier = Modifier.padding(horizontal = AppTheme.spacing.x4, vertical = AppTheme.spacing.x2),
            leadingIcon = AppIcons.Add,
        )
    }
}

/** The dot and its label; none while the person's check-ins did not load (owner, 2026-12-17, S673). */
private fun TodayStatus.status(strings: PeopleStrings): AppPersonStatus? = when (this) {
    TodayStatus.Logged -> AppPersonStatus(AppPersonToday.Logged, strings.loggedToday)
    TodayStatus.NotYet -> AppPersonStatus(AppPersonToday.NotYet, strings.notYetToday)
    TodayStatus.Unknown -> null
}

@Preview
@Composable
private fun PersonSwitcherScreenPreview(
    @PreviewParameter(PersonSwitcherPreviewProvider::class) preview: ThemedPreviewParameter<PersonSwitcherState>,
) {
    AppPreview(preview.config) {
        PersonSwitcherScreen(state = preview.value, onIntent = {})
    }
}
