package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

internal const val BACK_ROOT = "root"
internal const val BACK_SCREEN = "screen"
internal const val BACK_FORM = "form"
internal const val BACK_FOOTER = "footer"
internal const val BACK_COMPACT_DP = 400
internal const val BACK_MEDIUM_DP = 700
internal const val BACK_EXPANDED_DP = 1000
private const val BACK_HEIGHT_DP = 700
private const val BACK_PREVIEW_MILLIS = 1_000

/**
 * A test host with [AppBackInterceptionHost] and its decorator over a plain list of keys, each key its own content key:
 * a [BACK_SCREEN] that can register an interceptor, and a [BACK_FORM] in [AppModalForm] with the form role that can
 * register one. Every pop is counted, and the stack never goes below one entry, so a pop too many shows in [pops].
 */
@OptIn(ExperimentalTestApi::class)
internal class BackInterceptionFixture {
    val stack = mutableStateListOf(BACK_SCREEN, BACK_FORM)

    /** The platform's back, as the window's back input sends it, for completed backs and gestures. */
    val back = DirectNavigationEventInput()

    var pops = 0
    var formAsked = 0
    var screenAsked = 0

    /** Whether the form composes its interceptor at all, and whether that one is enabled. */
    var formRegisters by mutableStateOf(true)
    var formEnabled by mutableStateOf(true)

    /** Whether [BACK_FORM] has the form role; without it, it is a plain screen on top of [BACK_SCREEN]. */
    var formIsModal = true

    /** Whether the screen composes an enabled interceptor; switched on after the form's, so it registers later. */
    var screenRegisters by mutableStateOf(false)

    /** The `onBack` the host handed to `NavDisplay`, to call it as `NavDisplay` would. */
    var hostOnBack: (() -> Unit)? = null

    /** Shows [keys] in a window [width] wide on [test]. */
    fun show(test: ComposeUiTest, width: Int, keys: List<String> = listOf(BACK_SCREEN, BACK_FORM)) = with(test) {
        stack.clear()
        stack.addAll(keys)
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            CompositionLocalProvider(LocalWindowInfo provides FixedWindow(width, density.density)) {
                Themed {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        Box(
                            Modifier
                                .wrapContentSize(Alignment.TopStart, unbounded = true)
                                .size(width.dp, BACK_HEIGHT_DP.dp),
                        ) { Host() }
                    }
                }
            }
        }
        waitForIdle()
    }

    @Composable
    private fun Host() {
        AppBackInterceptionHost<String>(
            topContentKey = { stack.last() },
            pop = {
                pops++
                if (stack.size > 1) stack.removeAt(stack.lastIndex)
            },
        ) { decorator, onBack ->
            hostOnBack = onBack
            NavDisplay(
                backStack = stack,
                onBack = onBack,
                entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), decorator),
                sceneStrategies = rememberAppSceneStrategies(),
                // A slide, so a previewed pop shows as movement.
                predictivePopTransitionSpec = { previewSlide() },
                entryProvider = { key ->
                    when (key) {
                        BACK_FORM -> {
                            val metadata = if (formIsModal) AppModalRole.form() else emptyMap()
                            NavEntry(key, contentKey = key, metadata = metadata) { Form() }
                        }

                        else -> NavEntry(key, contentKey = key) { Screen(key) }
                    }
                },
            )
        }
    }

    @Composable
    private fun Screen(key: String) {
        if (key == BACK_SCREEN && screenRegisters) AppBackInterceptor(enabled = true) { screenAsked++ }
        Box(Modifier.fillMaxSize().testTag(key))
    }

    @Composable
    private fun Form() {
        if (formRegisters) AppBackInterceptor(enabled = formEnabled) { formAsked++ }
        AppModalForm(
            title = "Form",
            close = AppModalClose("Close", onClick = {}),
            footer = { AppButton("Save", onClick = {}, modifier = Modifier.testTag(BACK_FOOTER)) },
            modifier = Modifier.testTag(BACK_FORM),
        ) {
            AppText("body")
        }
    }
}

private fun previewSlide(): ContentTransform = slideInHorizontally(tween(BACK_PREVIEW_MILLIS)) { -it } togetherWith
    slideOutHorizontally(tween(BACK_PREVIEW_MILLIS)) { it }
