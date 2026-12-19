package com.raddware.flaremap

import androidx.compose.ui.awt.ComposeWindow
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.platform.DeviceLock
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import org.koin.core.annotation.Single
import java.awt.KeyboardFocusManager
import java.awt.Window
import java.util.concurrent.Executors

/** The name of the lock thread, as thread dumps show it. */
internal const val LOCK_THREAD_NAME = "flaremap-lock"

/**
 * Found by the common scan. The one thread every desktop unlock call runs on (ADR 0013, "Threading"), never the AWT
 * event thread, so the window keeps painting while a prompt is open. It starts on the first call, not before, and is a
 * daemon, so an open prompt never keeps the app from quitting.
 */
@Single
internal class DesktopLockThread {
    val dispatcher: CoroutineDispatcher = Executors.newSingleThreadExecutor { task ->
        Thread(task, LOCK_THREAD_NAME).apply { isDaemon = true }
    }.asCoroutineDispatcher()
}

/**
 * Found by the common scan. The desktop's app lock through the operating system's own unlock (S527; ADR 0013): Windows
 * Hello or the Windows password prompt, `LAContext` on macOS, polkit on Linux, picked by `os.name`; any other system
 * has none and answers "not available". Every call runs on the [DesktopLockThread], one prompt at a time
 * ([DesktopLockGate]). The Windows password prompt's title is the app's name in the app language, and its parent the
 * app's window. Nothing native is loaded before the first call.
 */
@Single
internal class DesktopDeviceLock(lockThread: DesktopLockThread, logger: AppLogger, languages: LanguageSource) :
    DeviceLock {
    private val gate = DesktopLockGate(
        unlocker = desktopUnlocker(System.getProperty("os.name").orEmpty()) {
            appStrings(languages.language.value).shell.appName
        },
        dispatcher = lockThread.dispatcher,
        logger = logger,
        window = ::shownWindowHandle,
    )

    override suspend fun availability(): LockAvailability = gate.availability()

    override suspend fun unlock(reason: String): UnlockResult = gate.unlock(reason)
}

/**
 * The unlocker of the system named [osName] (the `os.name` property), the idiom of `desktopMotionReader`; none for a
 * system without one. [caption] is the Windows password prompt's title.
 */
internal fun desktopUnlocker(osName: String, caption: () -> String): DesktopUnlocker? = when {
    osName.startsWith("Windows", ignoreCase = true) -> WindowsUnlocker(WindowsLockNatives(), caption)
    osName.startsWith("Mac", ignoreCase = true) -> MacUnlocker(MacLockNatives())
    osName.startsWith("Linux", ignoreCase = true) -> LinuxUnlocker(LinuxPolkitCalls())
    else -> null
}

/**
 * The native handle of the app's window for a prompt's parent (`ComposeWindow.windowHandle`, an `HWND` on Windows); 0
 * when none shows.
 */
internal fun shownWindowHandle(): Long = shownWindow()?.windowHandle ?: 0L

/** The active window when it is the app's, otherwise the first app window showing, if any. */
internal fun shownWindow(): ComposeWindow? {
    val active = KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow as? ComposeWindow
    return active ?: Window.getWindows().filterIsInstance<ComposeWindow>().firstOrNull(Window::isShowing)
}
