package com.raddware.flaremap.feature.people.impl.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppTopBarBack
import com.raddware.flaremap.core.designsystem.AvatarAppListRow
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.identityOf
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.people.impl.currentPeopleStrings

/**
 * The people list (SPEC A1; design 07, `people-one`, `-several`, `-loading`, `-error`): the "People" top bar with Back,
 * then the list's phase through `ScreenStateLayout` (UI-06). Content is a row per person, their avatar and name, each
 * opening their editor, then the tonal "Add person". Its own failure is worded here (UI-16); a failure with no kind
 * stays the default slot's, and nobody to show is the default empty slot (S401). [PeopleListState.notice] is sent as a
 * toast by the entry, not drawn here.
 */
@Composable
internal fun PeopleListScreen(
    state: PeopleListState,
    onIntent: (PeopleListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val retry = { onIntent(PeopleListIntent.Retry) }
    val strings = currentPeopleStrings()
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(title = strings.title, back = AppTopBarBack(strings.back) { onIntent(PeopleListIntent.Back) })
        ScreenStateLayout(
            phase = state.phase,
            onRetry = retry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(
                error = specificErrorSlot<PeopleListFailure> { failure ->
                    when (failure) {
                        PeopleListFailure.DidNotLoad -> ErrorState(
                            message = strings.didNotLoad,
                            action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
                        )
                    }
                },
            ),
        ) {
            PeopleListContent(state.people, onIntent)
        }
    }
}

/**
 * The rows a row gap apart, then "Add person" a block gap below them, 16dp from the start edge as drawn. The rows keep
 * clear of the side system bars and scroll above the bottom one.
 */
@Composable
private fun PeopleListContent(
    people: List<PersonRow>,
    onIntent: (PeopleListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)
    LazyColumn(
        modifier = modifier.fillMaxSize().windowInsetsPadding(sideBars),
        contentPadding = WindowInsets.systemBars.only(WindowInsetsSides.Bottom).asPaddingValues(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.rowGap),
    ) {
        items(people, key = { it.id }) { person ->
            AvatarAppListRow(
                identity = identityOf(person.name, person.accent, person.shape),
                onClick = { onIntent(PeopleListIntent.OpenPerson(person.id)) },
            )
        }
        item(key = ADD_PERSON_KEY) {
            AppButton(
                text = currentPeopleStrings().addPerson,
                onClick = { onIntent(PeopleListIntent.AddPerson) },
                modifier = Modifier.padding(horizontal = AppTheme.spacing.x4, vertical = AppTheme.spacing.x2),
                leadingIcon = AppIcons.Add,
            )
        }
    }
}

private const val ADD_PERSON_KEY = "addPerson"

@Preview
@Composable
private fun PeopleListScreenPreview(
    @PreviewParameter(PeopleListPreviewProvider::class) preview: ThemedPreviewParameter<PeopleListState>,
) {
    AppPreview(preview.config) {
        PeopleListScreen(state = preview.value, onIntent = {})
    }
}
