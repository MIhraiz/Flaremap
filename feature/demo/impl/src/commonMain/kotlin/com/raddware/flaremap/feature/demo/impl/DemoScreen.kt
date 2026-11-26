package com.raddware.flaremap.feature.demo.impl

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import flaremap.feature.demo.impl.generated.resources.Res
import flaremap.feature.demo.impl.generated.resources.demo_open_detail
import flaremap.feature.demo.impl.generated.resources.demo_title
import org.jetbrains.compose.resources.stringResource

/** Placeholder start of the demo, built from foundation only until the design system exists (plan, section 13). */
@Composable
internal fun DemoScreen(onIntent: (DemoIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().safeDrawingPadding()) {
        BasicText(stringResource(Res.string.demo_title))
        BasicText(
            stringResource(Res.string.demo_open_detail),
            Modifier.clickable(role = Role.Button) { onIntent(DemoIntent.OpenDetail(itemId = PLACEHOLDER_ITEM)) },
        )
    }
}

private const val PLACEHOLDER_ITEM = "1"
