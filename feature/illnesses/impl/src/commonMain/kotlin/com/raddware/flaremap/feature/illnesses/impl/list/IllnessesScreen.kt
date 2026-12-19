package com.raddware.flaremap.feature.illnesses.impl.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppDialog
import com.raddware.flaremap.core.designsystem.AppIcon
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppIllnessCard
import com.raddware.flaremap.core.designsystem.AppIllnessCardText
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppUpdatingPill
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.designsystem.isListBesideDetail
import com.raddware.flaremap.core.ui.EmptyState
import com.raddware.flaremap.core.ui.EmptyStateAction
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.identityOf
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.illnesses.impl.IllnessesStrings
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/**
 * The Illnesses list (illness profiles design, `HANDOFF.md` section 2; SPEC A2): the "Illnesses" top bar with no Back,
 * then the list's phase through `ScreenStateLayout` (UI-06). Content is one illness card per active illness, the tonal
 * "Add illness" (the quick-log button is the destination's one filled action, Q15; UI-10), then the archived ones
 * under their heading (04-b4). Its own failure is worded here (UI-16); a failure with no kind stays the default
 * slot's. The empty state's action is "Add illness"; the error's "Try again" sends `Retry`. The card of
 * [IllnessesState.openIllnessId] is selected only while the list sits beside a detail (ADR 0010, decision 1). While
 * [IllnessesState.dayChanged] is raised the day-changed dialog is open (owner, 2026-12-13). The notices are toasts the
 * entry sends, not drawn here (ADR 0010, decision 2). Alone in the window it starts beside the shell's rail (S120).
 */
@Composable
internal fun IllnessesScreen(
    state: IllnessesState,
    onIntent: (IllnessesIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val retry = { onIntent(IllnessesIntent.Retry) }
    val add = { onIntent(IllnessesIntent.Add) }
    val strings = currentIllnessesStrings()
    Column(modifier = modifier.fillMaxSize().padding(start = AppTheme.shellStartInset)) {
        AppTopBar(title = strings.title)
        ScreenStateLayout(
            phase = state.phase,
            onRetry = retry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(
                empty = {
                    EmptyState(
                        message = strings.empty,
                        action = EmptyStateAction(strings.addIllness, onClick = add, icon = AppIcons.Add),
                    )
                },
                error = specificErrorSlot<IllnessesFailure> { failure ->
                    when (failure) {
                        IllnessesFailure.DidNotLoad -> ErrorState(
                            message = strings.didNotLoad,
                            action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
                        )
                    }
                },
            ),
        ) { isRefreshing ->
            IllnessesContent(state, isRefreshing, onIntent)
        }
    }
    if (state.dayChanged) DayChangedDialog(onClose = { onIntent(IllnessesIntent.CloseDayChanged) })
}

/**
 * The list moved to a new day while it stayed (owner, 2026-12-13): the design system's dialog with a line and one
 * button; the button, Close, Back and a tap outside all close it (S462).
 */
@Composable
private fun DayChangedDialog(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val strings = currentIllnessesStrings()
    AppDialog(
        title = strings.dayChangedTitle,
        closeLabel = strings.close,
        onDismissRequest = onClose,
        modifier = modifier,
    ) {
        AppText(text = strings.dayChangedBody, style = AppTheme.typography.bodyMedium)
        AppButton(
            text = strings.dayChangedOk,
            onClick = onClose,
            modifier = Modifier.align(Alignment.End).padding(top = AppTheme.spacing.x4),
        )
    }
}

/**
 * The cards a card gap apart inside the screen margin (`DESIGN_SYSTEM.md` section 6), under the updating pill while a
 * refresh runs. The list keeps clear of the side system bars and scrolls above the bottom one, as the proof slice's
 * does.
 */
@Composable
private fun IllnessesContent(
    state: IllnessesState,
    isRefreshing: Boolean,
    onIntent: (IllnessesIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentIllnessesStrings()
    val spacing = AppTheme.spacing
    val margin = spacing.screenMargin.of(AppTheme.windowSize)
    val selectedId = if (isListBesideDetail()) state.openIllnessId else null
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)
    val bottomBar = WindowInsets.systemBars.only(WindowInsetsSides.Bottom).asPaddingValues()
    Column(modifier = modifier.fillMaxSize().windowInsetsPadding(sideBars)) {
        if (isRefreshing) {
            AppUpdatingPill(
                label = strings.updating,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = spacing.blockGap),
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(
                start = margin,
                end = margin,
                bottom = bottomBar.calculateBottomPadding() + margin,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.cardGap.of(AppTheme.windowSize)),
        ) {
            items(state.active, key = { it.id }) { row ->
                IllnessCard(row, selected = row.id == selectedId, onIntent = onIntent)
            }
            item(key = ADD_KEY) {
                AppButton(
                    text = strings.addIllness,
                    onClick = { onIntent(IllnessesIntent.Add) },
                    leadingIcon = AppIcons.Add,
                )
            }
            if (state.archived.isNotEmpty()) {
                item(key = ARCHIVED_KEY) { ArchivedHeading(strings) }
                items(state.archived, key = { it.id }) { row ->
                    IllnessCard(row, selected = row.id == selectedId, onIntent = onIntent)
                }
            }
        }
    }
}

/** One illness: its card with today's line and value, opening it on a tap. */
@Composable
private fun IllnessCard(
    row: IllnessRow,
    selected: Boolean,
    onIntent: (IllnessesIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppIllnessCard(
        identity = identityOf(row.name, row.accent, row.shape),
        text = row.today.cardText(currentIllnessesStrings()),
        onClick = { onIntent(IllnessesIntent.Open(row.id)) },
        modifier = modifier,
        selected = selected,
    )
}

/** "Archived" with `ic_archive`, read as a heading (04-b4); the icon only decorates. */
@Composable
private fun ArchivedHeading(strings: IllnessesStrings, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = AppTheme.spacing.sectionGap)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(AppIcons.Archive, contentDescription = null, tint = AppTheme.colors.onSurfaceVariant)
        AppText(
            text = strings.archived,
            style = AppTheme.typography.titleMedium,
            color = AppTheme.colors.onSurfaceVariant,
        )
    }
}

/** What a card says for today's value (owner, 2026-12-12, "Same as detail"). */
private fun TodayValue.cardText(strings: IllnessesStrings): AppIllnessCardText = when (this) {
    TodayValue.NoEntry -> AppIllnessCardText(strings.noEntryYet, strings.noValue, strings.noValueSpoken)

    TodayValue.NoValue -> AppIllnessCardText(strings.today, strings.noValue, strings.noValueSpoken)

    is TodayValue.Level -> AppIllnessCardText(strings.today, value.toString())

    is TodayValue.Band ->
        AppIllnessCardText(strings.today, strings.band(lower, upper), strings.bandSpoken(lower, upper))
}

private const val ADD_KEY = "add"
private const val ARCHIVED_KEY = "archived"

@Preview
@Composable
private fun IllnessesScreenPreview(
    @PreviewParameter(IllnessesPreviewProvider::class) preview: ThemedPreviewParameter<IllnessesState>,
) {
    AppPreview(preview.config) {
        IllnessesScreen(state = preview.value, onIntent = {})
    }
}
