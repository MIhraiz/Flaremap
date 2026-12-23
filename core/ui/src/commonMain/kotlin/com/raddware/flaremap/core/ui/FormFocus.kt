package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged

/**
 * Keeps keyboard focus in a form that turns its controls off while it writes (S1252). A control that is turned off
 * loses the focus and nothing else gets it, so Escape would no longer reach the form's pane and Tab would start again
 * at the window's first control. Put [form] on the form's root and [field] on the field to go on from.
 */
public class FormFocus internal constructor() {
    private val formRequester = FocusRequester()
    private val fieldRequester = FocusRequester()

    /** Whether the form itself can have the focus: only while it stands in for a control that is off. */
    private var isHolding by mutableStateOf(false)

    /** Not State: it is read when the form turns off, and nothing is drawn from it. */
    internal var isInForm: Boolean = false
        private set
    private var isOnForm: Boolean = false

    public val form: Modifier = Modifier
        .focusRequester(formRequester)
        .onFocusChanged {
            isInForm = it.hasFocus
            isOnForm = it.isFocused
        }
        .focusProperties { canFocus = isHolding }
        .focusTarget()

    public val field: Modifier = Modifier.focusRequester(fieldRequester)

    /** The form takes the focus its control lost; a control elsewhere that was given it since keeps it. */
    internal suspend fun hold() {
        isHolding = true
        withFrameNanos {}
        if (!isInForm) formRequester.requestFocus()
    }

    /** The field gets the focus if the form itself still has it. A form that leaves has its field off and keeps it. */
    internal suspend fun giveBack() {
        if (!isHolding) return
        withFrameNanos {}
        if (!isOnForm || fieldRequester.requestFocus()) isHolding = false
    }
}

/**
 * The [FormFocus] of a form that is off while it [isBusy]. Focus that was in the form then stays in it, on the form
 * itself, and goes to the field when the form is on again.
 */
@Composable
public fun rememberFormFocus(isBusy: Boolean): FormFocus {
    val focus = remember { FormFocus() }
    // Read as the form turns off, before its controls are off and have lost the focus.
    val wasInForm = remember(isBusy) { focus.isInForm }
    LaunchedEffect(isBusy) {
        when {
            !isBusy -> focus.giveBack()
            wasInForm -> focus.hold()
        }
    }
    return focus
}
