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
import flaremap.feature.demo.impl.generated.resources.demo_back
import flaremap.feature.demo.impl.generated.resources.demo_detail_title
import org.jetbrains.compose.resources.stringResource

/** Placeholder detail; removed with `openDetail` in C27. */
@Composable
internal fun DemoDetailScreen(itemId: String, onIntent: (DemoIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().safeDrawingPadding()) {
        BasicText(stringResource(Res.string.demo_detail_title, itemId))
        BasicText(
            stringResource(Res.string.demo_back),
            Modifier.clickable(role = Role.Button) { onIntent(DemoIntent.Back) },
        )
    }
}
