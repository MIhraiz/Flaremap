package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.DataOpening
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * The settings the first frame waits for (owner, 2026-12-12; ADR 0007): the stored language, theme, motion and display
 * size. Until each has given its first read the app shows its logo ([StartupGate]), so the first frame is in the stored
 * choices, not in System. Before it reads any of them it opens the data ([DataOpening], ADR 0015): the first attempt of
 * the app's start is made here, and each setting waits for the data by itself, also when only a later attempt opens it.
 * A failed read counts as read and leaves that setting on System, so a failing store never holds the logo. There is no
 * time limit (owner, 2026-12-12: "It should wait until the load happens"): a read that never answers holds the logo.
 *
 * It also starts following the language at application start, before any screen, so text outside composition (SPEC
 * B10's notifications) follows the stored choice (S302). The theme and the motion are only read here: the theme
 * follows them while it is shown, starting from the values read here (S350). An error that is not a storage error is
 * not caught here: each platform's default handling records it (owner, 2026-12-12: "Keep platform default"; S351).
 *
 * @param scope lives as long as the application, on an injected dispatcher (KT-05).
 */
internal class StartupSettings(
    private val opening: DataOpening,
    private val language: LanguageSetting,
    private val theme: ThemeSetting,
    private val motion: MotionSetting,
    private val displaySize: DisplaySizeSetting,
    private val scope: CoroutineScope,
) {
    private val ready = MutableStateFlow(false)
    private val contentComposed = MutableStateFlow(false)

    // Each time the root is shown; conflated, so a showing during a follow is kept until that follow ends.
    private val rootShowings = Channel<Unit>(Channel.CONFLATED)

    /**
     * Whether the four settings have been read; it turns true once and stays true for the process. While the data
     * cannot be opened it is false: the start error does not wait for it.
     */
    val isReady: StateFlow<Boolean> = ready.asStateFlow()

    /**
     * Whether the root has composed the app's screens or the start error, not the logo ([StartFollower]): the frame to
     * draw is then the app's. Android holds its launch screen until this, not until [isReady], because the root
     * recomposes after it.
     */
    val isContentComposed: StateFlow<Boolean> = contentComposed.asStateFlow()

    /** Called by the root after each composition that holds the app's screens. */
    fun onContentComposed() {
        contentComposed.value = true
    }

    /** Opens the data, and with it follows the language and waits for the first reads; called once. */
    fun start() {
        scope.launch { opening.open() }
        scope.launch { followLanguage() }
        scope.launch { awaitFirstReads() }
    }

    /**
     * Called after each composition of the root: reads the device's language again (S303), and lets the follower start
     * again if a failed read ended it, so the stored choice is followed again once it can be read.
     */
    fun onRootShown() {
        language.readDevice()
        rootShowings.trySend(Unit)
    }

    /** Stops following, as when the application's graph is closed (in tests, before `stopKoin`). */
    fun stop() {
        scope.cancel()
    }

    /** Waits for the first read of the language, theme, motion and display size, then marks the app [isReady]. */
    suspend fun awaitFirstReads() {
        try {
            coroutineScope {
                // Each waits for its setting's first read; a failed read ends the flow, which counts as read.
                launch { theme.modes().firstOrNull() }
                launch { motion.modes().firstOrNull() }
                launch { displaySize.modes().firstOrNull() }
                launch { language.isRead.first { it } }
            }
        } finally {
            // Also when a read threw: the first frame is never held by an error.
            ready.value = true
        }
    }

    /**
     * The one follower of the language: it follows until a failed read ends the following, then waits for the root to
     * be shown, or takes a showing that came meanwhile, and follows again. One coroutine, so there is never a second
     * follower and no showing between the end of one following and the next is lost.
     */
    private suspend fun followLanguage() {
        while (currentCoroutineContext().isActive) {
            language.follow()
            rootShowings.receive()
        }
    }
}
