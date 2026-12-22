package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.AppSegmentedTabs
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.ui.DebouncedTextField
import com.raddware.flaremap.core.ui.InputSync

/** The order of the name step's choice: "Me" first, as in the person editor. */
private val Relations = listOf(Relation.Me, Relation.CaredFor)

/**
 * The name step under its title "Who is this for?": the person editor's "Me" / "Someone I care for" choice above the
 * name (S918). Both are off while the step stores ([enabled]).
 */
@Composable
internal fun NameStepContent(
    answer: NameAnswer,
    sync: InputSync,
    enabled: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentOnboardingStrings()
    Column(modifier.padding(top = AppTheme.spacing.x6)) {
        AppSegmentedTabs(
            labels = listOf(strings.me, strings.someoneICareFor),
            selectedIndex = Relations.indexOf(answer.relation),
            onSelect = { onIntent(OnboardingIntent.RelationChosen(Relations[it])) },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
        )
        DebouncedTextField(
            value = answer.name,
            onValueChange = if (enabled) { name -> onIntent(OnboardingIntent.NameChanged(name)) } else null,
            sync = sync,
            label = strings.nameLabel,
            modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
        )
    }
}
