package com.raddware.flaremap.feature.demo.impl.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.raddware.flaremap.core.designsystem.AppPicturePlaceholder
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import flaremap.feature.demo.impl.generated.resources.Res
import flaremap.feature.demo.impl.generated.resources.demo_list_pick_an_item
import org.jetbrains.compose.resources.stringResource

/**
 * What the detail pane shows beside the list while no item is open (`HANDOFF.md` section 2.3; review a3): the picture
 * and "Pick an item" in `titleMedium` `onSurfaceVariant`, centred, with no action and no top bar. The list's entry
 * gives it to the scene; it is stateless, because it sits outside the entry's decorators (`AppPaneRole.list`). The 24dp
 * section padding (24dp) and section gap (16dp) are an implementation choice, the empty state's
 * (`DESIGN_SYSTEM.md` section 11).
 */
@Composable
internal fun DemoListPlaceholder(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(AppTheme.spacing.sectionPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sectionGap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppPicturePlaceholder()
        AppText(
            text = stringResource(Res.string.demo_list_pick_an_item),
            style = AppTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            color = AppTheme.colors.onSurfaceVariant,
        )
    }
}
