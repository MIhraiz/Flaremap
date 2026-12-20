package com.raddware.flaremap.feature.illnesses.impl.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppListDetailPreview
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.feature.illnesses.impl.list.IllnessesPreviewProvider
import com.raddware.flaremap.feature.illnesses.impl.list.IllnessesScreen
import com.raddware.flaremap.feature.illnesses.impl.list.IllnessesState

/** What the two panes show: the list's State and the editor's beside it. */
internal data class IllnessPanesPreviewValue(val list: IllnessesState, val editor: IllnessEditorState)

/** The first illness of the list open in the editor, so its card is selected (S991, S997). */
internal class IllnessPanesPreviewProvider : ThemedPreviewParameterProvider<IllnessPanesPreviewValue>() {
    override fun parameters(language: AppLanguage): Set<IllnessPanesPreviewValue> {
        val list = IllnessesPreviewProvider().parameters(language).first()
        val editor = IllnessEditorPreviewProvider().parameters(language).first()
        return setOf(IllnessPanesPreviewValue(list.copy(openIllnessId = list.active.first().id), editor))
    }
}

@Preview(widthDp = 1000, heightDp = 800)
@Composable
private fun IllnessPanesPreview(
    @PreviewParameter(IllnessPanesPreviewProvider::class) preview: ThemedPreviewParameter<IllnessPanesPreviewValue>,
) {
    AppListDetailPreview(
        config = preview.config,
        list = { IllnessesScreen(state = preview.value.list, onIntent = {}) },
        detail = { IllnessEditorScreen(state = preview.value.editor, onIntent = {}) },
    )
}
