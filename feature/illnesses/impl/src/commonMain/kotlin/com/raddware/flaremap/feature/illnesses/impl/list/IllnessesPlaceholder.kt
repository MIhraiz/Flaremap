package com.raddware.flaremap.feature.illnesses.impl.list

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
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

/**
 * What the detail pane shows beside the list while no illness is open (brief 3.1, "show a placeholder pane here"): the
 * picture and "Pick an illness", as the proof slice's placeholder draws it (S455). Stateless, because it sits outside
 * the entry's decorators (`AppPaneRole.list`).
 */
@Composable
internal fun IllnessesPlaceholder(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(AppTheme.spacing.sectionPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sectionGap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppPicturePlaceholder()
        AppText(
            text = currentIllnessesStrings().pickAnIllness,
            style = AppTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            color = AppTheme.colors.onSurfaceVariant,
        )
    }
}
