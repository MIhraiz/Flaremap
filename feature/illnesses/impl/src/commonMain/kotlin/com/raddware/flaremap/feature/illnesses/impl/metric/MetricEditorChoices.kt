package com.raddware.flaremap.feature.illnesses.impl.metric

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.AppMetricTypeOption
import com.raddware.flaremap.core.designsystem.AppRadioGroup
import com.raddware.flaremap.core.designsystem.AppSegmentedTabs
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings
import com.raddware.flaremap.feature.illnesses.impl.editor.SectionHeading
import com.raddware.flaremap.feature.illnesses.impl.editor.icon

private const val TYPE_COLUMNS = 2

/** The directions in the order of their tabs. */
private val Directions = listOf(MetricDirection.Lower, MetricDirection.Higher)

/** The eight types as a radio group in two columns, the tiles of a row as tall as each other. */
@Composable
internal fun TypeChoice(chosen: MetricType, onIntent: (MetricEditorIntent) -> Unit, modifier: Modifier = Modifier) {
    val strings = currentIllnessesStrings()
    val gap = AppTheme.spacing.x2
    Column(modifier) {
        SectionHeading(strings.metricEditor.typeLabel)
        AppRadioGroup {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                for (row in MetricType.entries.chunked(TYPE_COLUMNS)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        for (type in row) {
                            AppMetricTypeOption(
                                icon = type.icon(),
                                // The type's own words, as the illness editor's metric rows say it (S810).
                                label = strings.editor.metricLine(type, MetricDirection.None, unit = null),
                                selected = type == chosen,
                                onClick = { onIntent(MetricEditorIntent.TypeChosen(type)) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** "In charts": which way is better, for a type that has a direction. */
@Composable
internal fun DirectionChoice(
    chosen: MetricDirection,
    onIntent: (MetricEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val metric = currentIllnessesStrings().metricEditor
    Column(modifier) {
        SectionHeading(metric.inChartsLabel)
        AppSegmentedTabs(
            labels = listOf(metric.lowerIsBetter, metric.higherIsBetter),
            selectedIndex = Directions.indexOf(chosen),
            onSelect = { onIntent(MetricEditorIntent.DirectionChosen(Directions[it])) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** What earlier entries keep, under the setting whose change they do not follow (S852). */
@Composable
internal fun EarlierEntriesLine(text: String, modifier: Modifier = Modifier) {
    AppText(
        text = text,
        modifier = modifier.padding(top = AppTheme.spacing.x2),
        style = AppTheme.typography.bodyMedium,
        color = AppTheme.colors.onSurfaceVariant,
    )
}
