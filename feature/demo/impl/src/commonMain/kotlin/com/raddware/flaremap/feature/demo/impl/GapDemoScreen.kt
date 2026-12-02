package com.raddware.flaremap.feature.demo.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.core.designsystem.AppSwitch
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.OnCardAppButton
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.feature.demo.impl.gap.GapCase
import com.raddware.flaremap.feature.demo.impl.gap.GapMode
import flaremap.feature.demo.impl.generated.resources.Res
import flaremap.feature.demo.impl.generated.resources.gap_acknowledge
import flaremap.feature.demo.impl.generated.resources.gap_candidate
import flaremap.feature.demo.impl.generated.resources.gap_candidate_hint
import flaremap.feature.demo.impl.generated.resources.gap_case_processor_throws
import flaremap.feature.demo.impl.generated.resources.gap_case_reducer_throws
import flaremap.feature.demo.impl.generated.resources.gap_case_same_twice
import flaremap.feature.demo.impl.generated.resources.gap_case_save_form
import flaremap.feature.demo.impl.generated.resources.gap_case_save_then_leave
import flaremap.feature.demo.impl.generated.resources.gap_case_undo_offer
import flaremap.feature.demo.impl.generated.resources.gap_fail_fast
import flaremap.feature.demo.impl.generated.resources.gap_leave
import flaremap.feature.demo.impl.generated.resources.gap_send_tick
import flaremap.feature.demo.impl.generated.resources.gap_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Store-gap demo (plan, section 13; design: brief 18, "gap demo"). A developer screen: two switches and one card
 * per case, each with its buttons, a status line and a counter that are read out when they change.
 */
@Composable
internal fun GapDemoScreen(state: GapDemoState, onIntent: (GapDemoIntent) -> Unit, modifier: Modifier = Modifier) {
    AppScaffold(modifier = modifier, topBar = { GapDemoTitle() }) { padding ->
        ScreenStateLayout(
            phase = state.phase,
            onRetry = { onIntent(GapDemoIntent.Restart) },
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppTheme.screenMargin, vertical = AppTheme.spacing.x4),
                verticalArrangement = Arrangement.spacedBy(AppTheme.cardGap),
            ) {
                GapSwitches(state, onIntent)
                state.cards.forEach { card -> GapCaseCard(card, onIntent) }
            }
        }
    }
}

@Composable
private fun GapDemoTitle(modifier: Modifier = Modifier) {
    AppText(
        text = stringResource(Res.string.gap_title),
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = AppTheme.screenMargin, vertical = AppTheme.spacing.x4)
            .semantics { heading() },
        style = AppTheme.typography.titleLarge,
    )
}

@Composable
private fun GapSwitches(state: GapDemoState, onIntent: (GapDemoIntent) -> Unit, modifier: Modifier = Modifier) {
    // Always enabled: switching is the way back from a stopped Store.
    Column(modifier) {
        AppSwitch(
            checked = state.setup.mode == GapMode.Candidate,
            onCheckedChange = { onIntent(GapDemoIntent.SetCandidate(it)) },
            label = stringResource(Res.string.gap_candidate),
            modifier = Modifier.fillMaxWidth(),
        )
        AppText(
            text = stringResource(Res.string.gap_candidate_hint),
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.onSurfaceVariant,
        )
        AppSwitch(
            checked = state.setup.failFast,
            onCheckedChange = { onIntent(GapDemoIntent.SetFailFast(it)) },
            label = stringResource(Res.string.gap_fail_fast),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun GapCaseCard(card: GapCard, onIntent: (GapDemoIntent) -> Unit, modifier: Modifier = Modifier) {
    val stoppedHere = card.status is CaseStatus.StoreStopped || card.status is CaseStatus.StoppedUpdating
    val container = if (stoppedHere) AppTheme.colors.errorContainer else AppTheme.colors.surfaceContainer
    val content = if (stoppedHere) AppTheme.colors.onErrorContainer else AppTheme.colors.onSurface
    val statusColor = if (card.status == CaseStatus.StoppedOnPurpose) AppTheme.colors.error else content
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(container, AppTheme.shapes.extraLarge)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
    ) {
        OnCardAppButton(
            text = stringResource(card.case.label()),
            onClick = { onIntent(GapDemoIntent.Run(card.case)) },
            enabled = card.enabled,
        )
        if (card.case == GapCase.SaveThenLeave || card.case == GapCase.UndoOffer) GapCaseExtraButtons(card, onIntent)
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            AppText(text = caseStatusText(card.status), style = AppTheme.typography.bodyMedium, color = statusColor)
            AppText(text = card.runs.toString(), style = AppTheme.typography.titleMedium, color = content)
        }
    }
}

/** Case 4's "Leave" and case 6's "Send tick" and "Acknowledge", which the other cases do not have. */
@Composable
private fun GapCaseExtraButtons(card: GapCard, onIntent: (GapDemoIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
        when (card.case) {
            GapCase.SaveThenLeave -> OnCardAppButton(
                text = stringResource(Res.string.gap_leave),
                onClick = { onIntent(GapDemoIntent.Leave) },
                enabled = card.enabled,
                leadingIcon = AppIcons.Back,
            )

            GapCase.UndoOffer -> {
                OnCardAppButton(
                    text = stringResource(Res.string.gap_send_tick),
                    onClick = { onIntent(GapDemoIntent.SendTick) },
                    enabled = card.enabled,
                )
                OnCardAppButton(
                    text = stringResource(Res.string.gap_acknowledge),
                    onClick = { onIntent(GapDemoIntent.AcknowledgeUndo) },
                    enabled = card.enabled && card.status is CaseStatus.UndoHeld,
                )
            }

            GapCase.ProcessorThrows, GapCase.ReducerThrows, GapCase.SaveForm, GapCase.SameTwice -> Unit
        }
    }
}

private fun GapCase.label(): StringResource = when (this) {
    GapCase.ProcessorThrows -> Res.string.gap_case_processor_throws
    GapCase.ReducerThrows -> Res.string.gap_case_reducer_throws
    GapCase.SaveForm -> Res.string.gap_case_save_form
    GapCase.SaveThenLeave -> Res.string.gap_case_save_then_leave
    GapCase.SameTwice -> Res.string.gap_case_same_twice
    GapCase.UndoOffer -> Res.string.gap_case_undo_offer
}

@Preview
@Composable
private fun GapDemoScreenPreview(
    @PreviewParameter(GapDemoPreviewProvider::class) preview: ThemedPreviewParameter<GapDemoState>,
) {
    AppPreview(preview.config) {
        GapDemoScreen(state = preview.value, onIntent = {})
    }
}
