package com.raddware.flaremap.feature.illnesses.impl.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.designsystem.AppAvatar
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppIdentityChip
import com.raddware.flaremap.core.designsystem.AppIdentityShapeOption
import com.raddware.flaremap.core.designsystem.AppRadioGroup
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.ui.identityOf
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings

@Composable
internal fun ColourChoice(form: IllnessForm, onIntent: (IllnessEditorIntent) -> Unit, modifier: Modifier = Modifier) {
    val editor = currentIllnessesStrings().editor
    Column(modifier) {
        SectionHeading(editor.colourLabel)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
        ) {
            Accent.entries.forEach { accent ->
                AppIdentityChip(
                    identity = identityOf(editor.accentName(accent), accent, form.shape),
                    selected = accent == form.accent,
                    onClick = { onIntent(IllnessEditorIntent.AccentChosen(accent)) },
                )
            }
        }
    }
}

@Composable
internal fun ShapeChoice(form: IllnessForm, onIntent: (IllnessEditorIntent) -> Unit, modifier: Modifier = Modifier) {
    val editor = currentIllnessesStrings().editor
    Column(modifier) {
        SectionHeading(editor.shapeLabel)
        AppRadioGroup {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
            ) {
                IdentityShape.entries.forEach { shape ->
                    AppIdentityShapeOption(
                        identity = identityOf(form.name, form.accent, shape),
                        label = editor.shapeName(shape),
                        selected = shape == form.shape,
                        onClick = { onIntent(IllnessEditorIntent.ShapeChosen(shape)) },
                    )
                }
            }
        }
    }
}

/**
 * An archived illness, read-only (04-b4): its mark, name, colour and shape as words, then "Restore". No field is drawn,
 * because the fields have no disabled state; this is what shows instead.
 */
@Composable
internal fun ArchivedHeader(
    form: IllnessForm,
    onIntent: (IllnessEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editor = currentIllnessesStrings().editor
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppAvatar(identityOf(form.name, form.accent, form.shape))
            Column {
                AppText(text = form.name, style = AppTheme.typography.titleLarge)
                AppText(
                    text = editor.accentName(form.accent) + IDENTITY_SEPARATOR + editor.shapeName(form.shape),
                    style = AppTheme.typography.bodyMedium,
                    color = AppTheme.colors.onSurfaceVariant,
                )
            }
        }
        AppText(text = editor.archivedLine, style = AppTheme.typography.bodyMedium)
        PrimaryAppButton(
            text = editor.restore,
            onClick = { onIntent(IllnessEditorIntent.Restore) },
            leadingIcon = AppIcons.Restore,
        )
    }
}

private const val IDENTITY_SEPARATOR = " · "

@Composable
internal fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    AppText(
        text = text,
        modifier = modifier.padding(top = AppTheme.spacing.x4, bottom = AppTheme.spacing.x2),
        style = AppTheme.typography.titleSmall,
    )
}
