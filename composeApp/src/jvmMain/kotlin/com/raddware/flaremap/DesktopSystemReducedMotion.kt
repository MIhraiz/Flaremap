package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.runInterruptible
import org.koin.core.annotation.Single
import java.awt.GraphicsEnvironment
import java.awt.KeyboardFocusManager
import java.beans.PropertyChangeListener
import java.io.IOException
import java.lang.invoke.WrongMethodTypeException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardWatchEventKinds
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How often the setting is read again while it is followed (owner, 2026-11-30: "every few seconds"). */
internal val REREAD_INTERVAL: Duration = 3.seconds

private const val ACTIVE_WINDOW = "activeWindow"

/**
 * Why the desktop's reduced-motion setting is not known, named after the exception's type. The exception itself is not
 * logged, because its message can hold a path under the user's home directory, which names the account (SEC-01).
 */
internal enum class DesktopMotionEvent : LogEvent {
    UnreadableIllegalArgument,
    UnreadableIllegalCaller,
    UnreadableUnsupportedOperation,
    UnreadableWrongMethodType,
    UnreadableClassCast,
    UnreadableIo,
    UnreadableSecurity,
    UnreadableOther,
    SettingFileUnwatched,
}

/** The event for a read that failed with [failure]: its type, never its message. */
internal fun unreadableEvent(failure: Exception): DesktopMotionEvent = when (failure) {
    is IllegalCallerException -> DesktopMotionEvent.UnreadableIllegalCaller
    is IllegalArgumentException -> DesktopMotionEvent.UnreadableIllegalArgument
    is UnsupportedOperationException -> DesktopMotionEvent.UnreadableUnsupportedOperation
    is WrongMethodTypeException -> DesktopMotionEvent.UnreadableWrongMethodType
    is ClassCastException -> DesktopMotionEvent.UnreadableClassCast
    is IOException -> DesktopMotionEvent.UnreadableIo
    is SecurityException -> DesktopMotionEvent.UnreadableSecurity
    else -> DesktopMotionEvent.UnreadableOther
}

/**
 * Found by the common scan. The operating system's own setting, read through the JDK's foreign function API (owner,
 * 2026-11-30; ADR 0002): Windows' client-area animations, macOS's Reduce Motion, GNOME's and KDE's animation
 * settings on Linux (see [desktopMotionReader]). There is no notification to follow, so the setting is read again every
 * [REREAD_INTERVAL], whenever an app window becomes active, and on Linux whenever KDE's settings file changes. A
 * setting that cannot be read is no preference, logged once by the exception's type only (SEC-01); nothing here
 * throws, and no native call is made before the value is collected. The reads run on the io dispatcher.
 */
@Single
internal class DesktopSystemReducedMotion(private val dispatchers: AppDispatchers, private val logger: AppLogger) :
    SystemReducedMotion {
    private val reader: DesktopMotionReader? = desktopMotionReader(System.getProperty("os.name").orEmpty())
    private val warned = AtomicBoolean(false)

    override fun observe(): Flow<Boolean> {
        val reader = reader ?: return flow { emit(false) }
        return reducedMotionReads(
            read = { readOrNoPreference(reader) },
            rereads = merge(windowActivations(), watchedChanges(reader.watchedFile())),
            interval = REREAD_INTERVAL,
        ).orNoPreference { failure -> unreadable(failure) }.flowOn(dispatchers.io)
    }

    private fun readOrNoPreference(reader: DesktopMotionReader): Boolean = try {
        reader.asksForReducedMotion()
    } catch (failure: IllegalArgumentException) {
        unreadable(failure)
    } catch (failure: IllegalCallerException) {
        unreadable(failure)
    } catch (failure: UnsupportedOperationException) {
        unreadable(failure)
    } catch (failure: WrongMethodTypeException) {
        unreadable(failure)
    } catch (failure: ClassCastException) {
        unreadable(failure)
    } catch (failure: IOException) {
        unreadable(failure)
    } catch (failure: SecurityException) {
        unreadable(failure)
    }

    /** No preference. Only the first failure is logged, because the same read is tried again every few seconds. */
    private fun unreadable(failure: Exception): Boolean {
        if (warned.compareAndSet(false, true)) logger.warn(LogTag.App, unreadableEvent(failure))
        return false
    }

    /** Each time an app window becomes the active window; none without a display. */
    private fun windowActivations(): Flow<Unit> = if (GraphicsEnvironment.isHeadless()) {
        emptyFlow()
    } else {
        callbackFlow {
            val focus = KeyboardFocusManager.getCurrentKeyboardFocusManager()
            val listener = PropertyChangeListener { event -> if (event.newValue != null) trySend(Unit) }
            focus.addPropertyChangeListener(ACTIVE_WINDOW, listener)
            awaitClose { focus.removePropertyChangeListener(ACTIVE_WINDOW, listener) }
        }
    }

    /**
     * Each change of [file], seen through a watch on its directory; none when there is no such file to watch, or when
     * the watch fails, which leaves the regular reads.
     */
    private fun watchedChanges(file: Path?): Flow<Unit> {
        val directory = file?.parent
        if (directory == null || !Files.isDirectory(directory)) return emptyFlow()
        return flow {
            directory.fileSystem.newWatchService().use { watch ->
                directory.register(
                    watch,
                    StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_MODIFY,
                    StandardWatchEventKinds.ENTRY_DELETE,
                )
                while (true) {
                    val key = runInterruptible { watch.take() }
                    val touched = key.pollEvents().any { event -> (event.context() as? Path) == file.fileName }
                    key.reset()
                    if (touched) emit(Unit)
                }
            }
        }.catch { failure ->
            if (failure !is IOException) throw failure
            logger.warn(LogTag.App, DesktopMotionEvent.SettingFileUnwatched)
        }
    }
}

/**
 * [read] at once, then every [interval] and on each of [rereads], giving each value that differs from the one before.
 * Kept apart from the platform calls so that its timing can be tested in virtual time (TEST-02).
 */
internal fun reducedMotionReads(read: () -> Boolean, rereads: Flow<Unit>, interval: Duration): Flow<Boolean> =
    merge(ticks(interval), rereads).map { read() }.distinctUntilChanged()

/**
 * These values, until one of their reads fails in a way the reader did not expect: then [onFailure] is told and no
 * preference, `false`, is the last value, so the root's collector never sees the exception. Cancellation and errors
 * of the virtual machine are passed on.
 */
internal fun Flow<Boolean>.orNoPreference(onFailure: (Exception) -> Unit): Flow<Boolean> = catch { failure ->
    if (failure is CancellationException || failure !is Exception) throw failure
    onFailure(failure)
    emit(false)
}

private fun ticks(interval: Duration): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(interval)
    }
}
