package com.raddware.flaremap.feature.illnesses.impl.metric

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.designsystem.AppDialog
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.feature.illnesses.impl.currentIllnessesStrings
import com.raddware.flaremap.feature.illnesses.impl.editor.DialogAnswers

/** The dialog the State asks for, if any (UI-11; S851, S857). */
@Composable
internal fun MetricEditorDialogs(question: MetricEditorQuestion?, onIntent: (MetricEditorIntent) -> Unit) {
    val strings = currentIllnessesStrings()
    val editor = strings.editor
    val metric = strings.metricEditor
    val dismiss = { onIntent(MetricEditorIntent.DismissQuestion) }
    when (question) {
        null -> Unit

        MetricEditorQuestion.Discard -> AppDialog(
            title = editor.discardTitle,
            closeLabel = strings.close,
            onDismissRequest = dismiss,
        ) {
            AppText(metric.discardBody)
            DialogAnswers(
                keep = editor.keepEditing to dismiss,
                go = editor.discard to { onIntent(MetricEditorIntent.Leave) },
            )
        }

        is MetricEditorQuestion.Remove -> AppDialog(
            title = metric.removeTitle(question.name),
            closeLabel = strings.close,
            onDismissRequest = dismiss,
        ) {
            if (question.saved) AppText(metric.removeBody)
            DialogAnswers(
                keep = editor.cancel to dismiss,
                go = metric.remove to { onIntent(MetricEditorIntent.ConfirmRemove) },
            )
        }

        MetricEditorQuestion.RequestLost -> RequestLostDialog(onIntent)
    }
}

/** The metric cannot be edited because its request is gone: OK, Close, Back and a tap outside all leave (S855). */
@Composable
internal fun RequestLostDialog(onIntent: (MetricEditorIntent) -> Unit, modifier: Modifier = Modifier) {
    val strings = currentIllnessesStrings()
    val leave = { onIntent(MetricEditorIntent.Leave) }
    AppDialog(
        title = strings.metricEditor.requestLostTitle,
        closeLabel = strings.close,
        onDismissRequest = leave,
        modifier = modifier,
    ) {
        AppText(strings.metricEditor.requestLostBody)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PrimaryAppButton(text = strings.metricEditor.ok, onClick = leave)
        }
    }
}
