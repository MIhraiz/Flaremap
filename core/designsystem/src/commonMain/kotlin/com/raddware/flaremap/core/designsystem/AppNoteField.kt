package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/** The lines a note field shows before any text, and the most it grows to before it scrolls (S1026). */
internal const val NOTE_MIN_LINES = 3
internal const val NOTE_MAX_LINES = 6

/**
 * The note metric input (`DESIGN_SYSTEM.md` section 11; illness profiles design, section 3): a text area three lines
 * high, [AppTextField]'s Material outlined field (UI-17) with the same border in `outline`, 2dp `primary` when focused,
 * and its floating [label] inside. It grows with its text to six lines, then scrolls, and with larger text (UI-15). Its
 * text is sentence-cased and Enter starts a new line.
 *
 * It holds no text of its own and keeps nothing: [text] is State's, and `DebouncedTextField` in `core:ui` is what keeps
 * the typed text and copies it on (UI-12). An empty [text] is no note. Not [enabled], it ignores input and Material
 * greys it. At least as high as the theme's touch target (A11Y-01).
 */
@Composable
public fun AppNoteField(
    text: String,
    onTextChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = modifier.heightIn(min = AppTheme.spacing.minTouchTarget),
        enabled = enabled,
        textStyle = AppTheme.typography.bodyLarge,
        // The field provides the label's style as it moves between resting and floating.
        label = { AppText(text = label, style = LocalTextStyle.current) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        singleLine = false,
        minLines = NOTE_MIN_LINES,
        maxLines = NOTE_MAX_LINES,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = AppTheme.colors.outline,
            focusedBorderColor = AppTheme.colors.primary,
        ),
    )
}

/** The text of a note that was not written. */
private const val NO_NOTE = ""

/** The field empty, with a short note, with text past its sixth line and disabled. */
@Preview
@Composable
private fun AppNoteFieldPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        Column(
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
        ) {
            AppNoteField(text = NO_NOTE, onTextChange = {}, label = strings.sampleNote)
            AppNoteField(text = strings.sampleValue, onTextChange = {}, label = strings.sampleNote)
            AppNoteField(text = strings.sampleCardText.repeat(2), onTextChange = {}, label = strings.sampleNote)
            AppNoteField(text = strings.sampleValue, onTextChange = {}, label = strings.sampleNote, enabled = false)
        }
    }
}
