package com.raddware.flaremap.feature.people.impl.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppIdentityChip
import com.raddware.flaremap.core.designsystem.AppIdentityShapeOption
import com.raddware.flaremap.core.designsystem.AppRadioGroup
import com.raddware.flaremap.core.designsystem.AppSegmentedTabs
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.ui.identityOf
import com.raddware.flaremap.feature.people.impl.currentPeopleStrings

@Composable
internal fun ColourChoice(
    form: PersonForm,
    enabled: Boolean,
    onIntent: (PersonEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentPeopleStrings()
    Column(modifier) {
        SectionHeading(strings.colourLabel)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
        ) {
            Accent.entries.forEach { accent ->
                AppIdentityChip(
                    identity = identityOf(strings.accentName(accent), accent, form.shape),
                    selected = accent == form.accent,
                    onClick = { onIntent(PersonEditorIntent.AccentChosen(accent)) },
                    enabled = enabled,
                )
            }
        }
    }
}

@Composable
internal fun ShapeChoice(
    form: PersonForm,
    enabled: Boolean,
    onIntent: (PersonEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentPeopleStrings()
    Column(modifier) {
        SectionHeading(strings.shapeLabel)
        AppRadioGroup {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
            ) {
                IdentityShape.entries.forEach { shape ->
                    AppIdentityShapeOption(
                        identity = identityOf(form.name, form.accent, shape),
                        label = strings.shapeName(shape),
                        selected = shape == form.shape,
                        onClick = if (enabled) ({ onIntent(PersonEditorIntent.ShapeChosen(shape)) }) else null,
                    )
                }
            }
        }
    }
}

/** "Who is this?": "Me" or "Someone I care for" (owner, 2026-12-13; design 07). */
@Composable
internal fun RelationChoice(
    form: PersonForm,
    enabled: Boolean,
    onIntent: (PersonEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentPeopleStrings()
    Column(modifier) {
        SectionHeading(strings.whoIsThisLabel)
        AppSegmentedTabs(
            labels = Relation.entries.map { strings.relationName(it) },
            selectedIndex = Relation.entries.indexOf(form.relation),
            onSelect = { onIntent(PersonEditorIntent.RelationChosen(Relation.entries[it])) },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
        )
    }
}

/** "Delete person", off with its reason beside it for the last person (07-b9). */
@Composable
internal fun DeleteAction(
    state: PersonEditorState,
    onIntent: (PersonEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentPeopleStrings()
    Column(modifier = modifier.padding(top = AppTheme.spacing.x4)) {
        AppButton(
            text = strings.deletePerson,
            onClick = { onIntent(PersonEditorIntent.AskDelete) },
            enabled = state.canDelete && state.isEditable,
            leadingIcon = AppIcons.Delete,
        )
        if (!state.canDelete) {
            AppText(
                text = strings.lastPersonReason,
                modifier = Modifier.padding(top = AppTheme.spacing.x1),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    AppText(
        text = text,
        modifier = modifier.padding(top = AppTheme.spacing.x4, bottom = AppTheme.spacing.x2),
        style = AppTheme.typography.titleSmall,
    )
}
