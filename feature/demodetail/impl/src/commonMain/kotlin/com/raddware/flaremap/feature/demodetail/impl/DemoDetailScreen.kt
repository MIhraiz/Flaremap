package com.raddware.flaremap.feature.demodetail.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppCard
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppTopBarBack
import com.raddware.flaremap.core.designsystem.AppUpdatingPill
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.ui.EmptyState
import com.raddware.flaremap.core.ui.EmptyStateAction
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.specificErrorSlot
import flaremap.feature.demodetail.impl.generated.resources.Res
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_back
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_did_not_load
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_no_text
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_removed
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_try_again
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_updating
import org.jetbrains.compose.resources.stringResource

/**
 * The proof slice's detail (L9; `HANDOFF.md` section 2.2): a top bar with Back, and the item's name once it has loaded
 * (review b4; none for a removed item, n5), then the detail's phase through `ScreenStateLayout` (UI-06), under the bar
 * so Back stays reachable. Empty is an item with no text: "No text yet" with "Back" (L2). Its own failures are worded
 * here (UI-16): E2 with "Try again", E3 with `ic_info` and "Back" (`REVIEW-21.md` section 2, n1); a failure with no
 * kind stays the default slot's (E6). Nothing draws [DemoDetailState.notice] until the toast library exists (ADR
 * 0010, decision 2).
 */
@Composable
internal fun DemoDetailScreen(
    state: DemoDetailState,
    onIntent: (DemoDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val back = { onIntent(DemoDetailIntent.Back) }
    val retry = { onIntent(DemoDetailIntent.Retry) }
    val backLabel = stringResource(Res.string.demo_detail_back)
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(title = state.detail?.title, back = AppTopBarBack(backLabel, onClick = back))
        ScreenStateLayout(
            phase = state.phase,
            onRetry = retry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(
                empty = {
                    EmptyState(
                        message = stringResource(Res.string.demo_detail_no_text),
                        action = EmptyStateAction(backLabel, onClick = back),
                    )
                },
                error = specificErrorSlot<DemoDetailFailure> { failure ->
                    when (failure) {
                        DemoDetailFailure.DidNotLoad -> ErrorState(
                            message = stringResource(Res.string.demo_detail_did_not_load),
                            action = ErrorStateAction(
                                stringResource(Res.string.demo_detail_try_again),
                                onClick = retry,
                                icon = AppIcons.Retry,
                            ),
                        )

                        DemoDetailFailure.Removed -> ErrorState(
                            message = stringResource(Res.string.demo_detail_removed),
                            action = ErrorStateAction(backLabel, onClick = back),
                            icon = AppIcons.Info,
                        )
                    }
                },
            ),
        ) { isRefreshing ->
            DemoDetailContent(state.detail, isRefreshing)
        }
    }
}

/**
 * The item's name and text on a card inside the pane and under the top bar, at the spacing tokens' distances (the pane
 * inset, the content's top gap, the text gap and the block gap; `REVIEW.md` d39), under the updating pill while a
 * refresh runs. It scrolls, keeps clear of the side system bars, which the scene has already taken on two panes
 * (ADR 0004), and scrolls above the bottom one.
 */
@Composable
private fun DemoDetailContent(detail: DemoDetail?, isRefreshing: Boolean, modifier: Modifier = Modifier) {
    val spacing = AppTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .verticalScroll(rememberScrollState())
            .padding(
                start = spacing.paneInset,
                end = spacing.paneInset,
                top = spacing.contentTopGap,
                bottom = spacing.paneInset,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.blockGap),
    ) {
        if (isRefreshing) {
            AppUpdatingPill(
                label = stringResource(Res.string.demo_detail_updating),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        if (detail != null) {
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.textGap)) {
                    AppText(text = detail.title, style = AppTheme.typography.headlineSmall)
                    AppText(text = detail.note, style = AppTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Preview
@Composable
private fun DemoDetailScreenPreview(
    @PreviewParameter(DemoDetailPreviewProvider::class) preview: ThemedPreviewParameter<DemoDetailState>,
) {
    AppPreview(preview.config) {
        DemoDetailScreen(state = preview.value, onIntent = {})
    }
}
