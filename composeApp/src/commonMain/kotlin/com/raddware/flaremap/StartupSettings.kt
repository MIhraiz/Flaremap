package com.raddware.flaremap

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

/**
 * The settings the first frame waits for (owner, 2026-12-12; ADR 0007): the stored language, theme and motion. Until
 * each has given its first read the app shows its logo ([StartupGate]), so the first frame is in the stored choices,
 * not in System. A failed read counts as read and leaves that setting on System, so a failing store never holds the
 * logo. There is no time limit (owner, 2026-12-12: "It should wait until the load happens"): a read that never answers
 * holds the logo.
 *
 * It also starts following the language at application start, before any screen, so text outside composition (SPEC
 * B10's notifications) follows the stored choice (S302). The theme and the motion are only read here: the theme
 * follows them while it is shown, starting from the values read here.
 *
 * @param scope lives as long as the application, on an injected dispatcher (KT-05).
 */
internal class StartupSettings(
    private val language: LanguageSetting,
    private val theme: ThemeSetting,
    private val motion: MotionSetting,
    private val scope: CoroutineScope,
) {
    private val ready = MutableStateFlow(false)

    /** Whether the three settings have been read; it turns true once and stays true for the process. */
    val isReady: StateFlow<Boolean> = ready.asStateFlow()

    /** Starts [follow] on the application's scope; called once, by the app's start. */
    fun start() {
        scope.launch { follow() }
    }

    /** Follows the language and reads the theme and the motion once, then marks the app [isReady]. */
    suspend fun follow(): Unit = supervisorScope {
        launch { language.follow() }
        try {
            coroutineScope {
                // Each waits for its setting's first read; a failed read ends the flow, which counts as read.
                launch { theme.modes().firstOrNull() }
                launch { motion.modes().firstOrNull() }
                launch { language.isRead.first { it } }
            }
        } finally {
            // Also when a read threw: the logo is never held by a failure.
            ready.value = true
        }
    }
}
