package com.raddware.flaremap.feature.demo.impl.list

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppUpdatingPill
import com.raddware.flaremap.core.designsystem.LetterAppListRow
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.designsystem.isListBesideDetail
import com.raddware.flaremap.core.ui.EmptyState
import com.raddware.flaremap.core.ui.EmptyStateAction
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.specificErrorSlot
import flaremap.feature.demo.impl.generated.resources.Res
import flaremap.feature.demo.impl.generated.resources.demo_list_did_not_load
import flaremap.feature.demo.impl.generated.resources.demo_list_empty
import flaremap.feature.demo.impl.generated.resources.demo_list_reload
import flaremap.feature.demo.impl.generated.resources.demo_list_title
import flaremap.feature.demo.impl.generated.resources.demo_list_try_again
import flaremap.feature.demo.impl.generated.resources.demo_list_updating
import org.jetbrains.compose.resources.stringResource

/**
 * The proof slice's list (L9; `HANDOFF.md` section 2.1): the "Sample items" top bar with no Back, then the list's
 * phase through `ScreenStateLayout` (UI-06). Its empty state's "Reload" and its error's "Try again" send `Retry` (L3).
 * Its own failure is worded here (UI-16); a failure with no kind stays the default slot's (E6). The row of
 * [DemoListState.openItemId] is selected only while the list sits beside a detail (ADR 0010, decision 1). Nothing
 * draws [DemoListState.notice] until the toast library exists (ADR 0010, decision 2).
 */
@Composable
internal fun DemoListScreen(state: DemoListState, onIntent: (DemoListIntent) -> Unit, modifier: Modifier = Modifier) {
    val retry = { onIntent(DemoListIntent.Retry) }
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(title = stringResource(Res.string.demo_list_title))
        ScreenStateLayout(
            phase = state.phase,
            onRetry = retry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(
                empty = {
                    EmptyState(
                        message = stringResource(Res.string.demo_list_empty),
                        action = EmptyStateAction(stringResource(Res.string.demo_list_reload), onClick = retry),
                    )
                },
                error = specificErrorSlot<DemoListFailure> { failure ->
                    when (failure) {
                        DemoListFailure.DidNotLoad -> ErrorState(
                            message = stringResource(Res.string.demo_list_did_not_load),
                            action = ErrorStateAction(
                                stringResource(Res.string.demo_list_try_again),
                                onClick = retry,
                                icon = AppIcons.Retry,
                            ),
                        )
                    }
                },
            ),
        ) { isRefreshing ->
            DemoListContent(state, isRefreshing, onIntent)
        }
    }
}

/**
 * The rows, 4dp apart, under the updating pill while a refresh runs, 8dp above the rows (`HANDOFF.md` section 2.1;
 * the 8dp is an implementation choice on the spacing token). The rows keep clear of the side system bars, which the
 * list-detail scene has already taken on two panes (ADR 0004), and scroll above the bottom one.
 */
@Composable
private fun DemoListContent(
    state: DemoListState,
    isRefreshing: Boolean,
    onIntent: (DemoListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedId = if (isListBesideDetail()) state.openItemId else null
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)
    Column(modifier = modifier.fillMaxSize().windowInsetsPadding(sideBars)) {
        if (isRefreshing) {
            AppUpdatingPill(
                label = stringResource(Res.string.demo_list_updating),
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = AppTheme.spacing.x2),
            )
        }
        LazyColumn(
            contentPadding = WindowInsets.systemBars.only(WindowInsetsSides.Bottom).asPaddingValues(),
            // Step 35 (Compact density): a semantic row-gap token takes the place of `x1` here.
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
        ) {
            items(state.items, key = { it.id }) { item ->
                LetterAppListRow(
                    title = item.title,
                    onClick = { onIntent(DemoListIntent.Open(item.id)) },
                    line = item.line,
                    selected = item.id == selectedId,
                )
            }
        }
    }
}

@Preview
@Composable
private fun DemoListScreenPreview(
    @PreviewParameter(DemoListPreviewProvider::class) preview: ThemedPreviewParameter<DemoListState>,
) {
    AppPreview(preview.config) {
        DemoListScreen(state = preview.value, onIntent = {})
    }
}
