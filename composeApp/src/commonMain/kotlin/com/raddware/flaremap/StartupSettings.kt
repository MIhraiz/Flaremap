package com.raddware.flaremap

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * The settings the first frame waits for (owner, 2026-12-12; ADR 0007): the stored language, theme and motion. Until
 * each has given its first read the app shows its logo ([StartupGate]), so the first frame is in the stored choices,
 * not in System. A failed read counts as read and leaves that setting on System, so a failing store never holds the
 * logo. There is no time limit (owner, 2026-12-12: "It should wait until the load happens"): a read that never answers
 * holds the logo.
 *
 * It also starts following the language at application start, before any screen, so text outside composition (SPEC
 * B10's notifications) follows the stored choice (S302). The theme and the motion are only read here: the theme
 * follows them while it is shown, starting from the values read here (S350). An error that is not a storage error is
 * not caught here: each platform's default handling records it (owner, 2026-12-12: "Keep platform default"; S351).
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
    private val followingLanguage = MutableStateFlow(false)

    /** Whether the three settings have been read; it turns true once and stays true for the process. */
    val isReady: StateFlow<Boolean> = ready.asStateFlow()

    /** Starts following the language and waits for the first reads on the application's scope; called once. */
    fun start() {
        followLanguageIfEnded()
        scope.launch { awaitFirstReads() }
    }

    /**
     * Called after each composition of the root: reads the device's language again (S303) and starts following the
     * stored language again if a failed read ended it, so the stored choice is followed again once it can be read.
     */
    fun onRootShown() {
        language.readDevice()
        followLanguageIfEnded()
    }

    /** Stops following, as when the application's graph is closed (in tests, before `stopKoin`). */
    fun stop() {
        scope.cancel()
    }

    /** Waits for the first read of the language, the theme and the motion, then marks the app [isReady]. */
    suspend fun awaitFirstReads() {
        try {
            coroutineScope {
                // Each waits for its setting's first read; a failed read ends the flow, which counts as read.
                launch { theme.modes().firstOrNull() }
                launch { motion.modes().firstOrNull() }
                launch { language.isRead.first { it } }
            }
        } finally {
            // Also when a read threw: the first frame is never held by an error.
            ready.value = true
        }
    }

    private fun followLanguageIfEnded() {
        // Atomic, so two callers on different threads never start two followers.
        if (followingLanguage.compareAndSet(expect = false, update = true)) {
            scope.launch {
                try {
                    language.follow()
                } finally {
                    followingLanguage.value = false
                }
            }
        }
    }
}
