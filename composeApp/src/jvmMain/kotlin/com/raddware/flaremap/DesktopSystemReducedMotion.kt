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
import java.util.concurrent.ConcurrentHashMap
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
    UnreadableIllegalState,
    UnreadableWrongThread,

    /** A failure no read documents, caught by the last-resort branch of [orNoPreference]. */
    UnreadableUnknown,
    SettingFileUnwatched,

    /** A failure the file watch does not document, caught by the last-resort branch of [orUnwatched]. */
    SettingFileUnwatchedUnknown,
}

/** The event for a read that failed with [failure]: its type, never its message; any type not listed is unknown. */
internal fun unreadableEvent(failure: Exception): DesktopMotionEvent = when (failure) {
    is IllegalCallerException -> DesktopMotionEvent.UnreadableIllegalCaller
    is IllegalArgumentException -> DesktopMotionEvent.UnreadableIllegalArgument
    is UnsupportedOperationException -> DesktopMotionEvent.UnreadableUnsupportedOperation
    is WrongMethodTypeException -> DesktopMotionEvent.UnreadableWrongMethodType
    is ClassCastException -> DesktopMotionEvent.UnreadableClassCast
    is IOException -> DesktopMotionEvent.UnreadableIo
    is SecurityException -> DesktopMotionEvent.UnreadableSecurity
    is IllegalStateException -> DesktopMotionEvent.UnreadableIllegalState
    is WrongThreadException -> DesktopMotionEvent.UnreadableWrongThread
    else -> DesktopMotionEvent.UnreadableUnknown
}

/**
 * [read], or [onFailure]'s value when it fails with one of the exceptions a read is documented to throw (KT-08); any
 * other exception is passed on. The types, from the JDK documentation of the calls in `DesktopMotionReaders.kt`:
 * - `IllegalArgumentException`: a library not found by `SymbolLookup.libraryLookup`, a missing symbol (`symbol`), a
 *   layout `Linker.downcallHandle` or an `Arena` allocation rejects.
 * - `IllegalCallerException`: a restricted method (`libraryLookup`, `downcallHandle`, `reinterpret`) when native access
 *   is denied.
 * - `UnsupportedOperationException`: `Linker.nativeLinker` on a platform without a native linker.
 * - `WrongMethodTypeException`, `ClassCastException`: `MethodHandle.invokeWithArguments` with arguments or a result
 *   that do not fit the handle's type.
 * - `IOException`: `Files.readString` of `kdeglobals` (`MalformedInputException` included).
 * - `SecurityException`: a file read refused by a security manager.
 * - `IllegalStateException`: an arena or a memory segment used after it is closed.
 * - `WrongThreadException`: a confined arena or segment used from another thread.
 *
 * `MemorySegment.get` and `getString` outside the segment throw `IndexOutOfBoundsException`, which detekt's
 * `TooGenericExceptionCaught` forbids catching (KT-08): it reaches the last-resort branch of [orNoPreference].
 */
internal fun readOr(read: () -> Boolean, onFailure: (Exception) -> Boolean): Boolean = try {
    read()
} catch (cancelled: CancellationException) {
    // An `IllegalStateException` too, so it is passed on before that clause (KT-04).
    throw cancelled
} catch (failure: IllegalArgumentException) {
    onFailure(failure)
} catch (failure: IllegalCallerException) {
    onFailure(failure)
} catch (failure: UnsupportedOperationException) {
    onFailure(failure)
} catch (failure: WrongMethodTypeException) {
    onFailure(failure)
} catch (failure: ClassCastException) {
    onFailure(failure)
} catch (failure: IOException) {
    onFailure(failure)
} catch (failure: SecurityException) {
    onFailure(failure)
} catch (failure: IllegalStateException) {
    onFailure(failure)
} catch (failure: WrongThreadException) {
    onFailure(failure)
}

/**
 * Found by the common scan. The operating system's own setting, read through the JDK's foreign function API (owner,
 * 2026-11-30; ADR 0002): Windows' client-area animations, macOS's Reduce Motion, GNOME's and KDE's animation
 * settings on Linux (see [desktopMotionReader]). There is no notification to follow, so the setting is read again every
 * [REREAD_INTERVAL], whenever an app window becomes active, and on Linux whenever KDE's settings file changes. A
 * setting that cannot be read, with one of the exceptions [readOr] lists, is no preference, logged once by the
 * exception's type only (SEC-01); any other exception ends the reads at [orNoPreference]'s last-resort branch, which
 * logs it and gives no preference (KT-08). No native call is made before the value is collected. The reads run on the
 * io dispatcher.
 */
@Single
internal class DesktopSystemReducedMotion(private val dispatchers: AppDispatchers, private val logger: AppLogger) :
    SystemReducedMotion {
    private val reader: DesktopMotionReader? = desktopMotionReader(System.getProperty("os.name").orEmpty())
    private val warnings = MotionWarnings(logger)

    override fun observe(): Flow<Boolean> {
        val reader = reader ?: return flow { emit(false) }
        return reducedMotionReads(
            read = { readOrNoPreference(reader) },
            rereads = merge(windowActivations(), watchedChanges(reader.watchedFile())),
            interval = REREAD_INTERVAL,
        ).orNoPreference(onFailure = warnings::unreadable, onUnknown = { warnings.unknown() }).flowOn(dispatchers.io)
    }

    private fun readOrNoPreference(reader: DesktopMotionReader): Boolean =
        readOr(read = reader::asksForReducedMotion) { failure ->
            warnings.unreadable(failure)
            false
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
        }.orUnwatched { event -> logger.warn(LogTag.App, event) }
    }
}

/**
 * The warnings of the reduced-motion reads, each event logged once only, because the same read is tried again every few
 * seconds; a documented failure and an unknown one are both logged.
 */
internal class MotionWarnings(private val logger: AppLogger) {
    private val logged: MutableSet<DesktopMotionEvent> = ConcurrentHashMap.newKeySet()

    /** A failure a read is documented to throw, logged by its type only (SEC-01). */
    fun unreadable(failure: Exception) {
        warnOnce(unreadableEvent(failure))
    }

    /** A failure no read documents, from the last-resort branch of [orNoPreference]; its type is not named. */
    fun unknown() {
        warnOnce(DesktopMotionEvent.UnreadableUnknown)
    }

    private fun warnOnce(event: DesktopMotionEvent) {
        if (logged.add(event)) logger.warn(LogTag.App, event)
    }
}

/**
 * [read] at once, then every [interval] and on each of [rereads], giving each value that differs from the one before.
 * Kept apart from the platform calls so that its timing can be tested in virtual time (TEST-02).
 */
internal fun reducedMotionReads(read: () -> Boolean, rereads: Flow<Unit>, interval: Duration): Flow<Boolean> =
    merge(ticks(interval), rereads).map { read() }.distinctUntilChanged()

/**
 * These values, until one of their reads fails: then [onFailure] is told of a documented failure, or [onUnknown] of any
 * other, and no preference, `false`, is the last value, so the root's collector never sees it. One of the boundaries
 * of KT-08 (owner, 2026-12-03, "Last-resort boundary"): the types a read is documented to throw (see [readOr]) first,
 * then a last-resort branch for any other `Exception`, which goes to [onUnknown]. Cancellation and errors of the
 * virtual machine are passed on.
 */
internal fun Flow<Boolean>.orNoPreference(
    onFailure: (Exception) -> Unit,
    onUnknown: (Exception) -> Unit,
): Flow<Boolean> = catch { failure ->
    when (failure) {
        // A `CancellationException` is an `IllegalStateException`: pass it on before that branch.
        is CancellationException -> throw failure

        is IllegalArgumentException, is IllegalCallerException, is UnsupportedOperationException,
        is WrongMethodTypeException, is ClassCastException, is IOException, is SecurityException,
        is IllegalStateException, is WrongThreadException,
        -> {
            onFailure(failure)
            emit(false)
        }

        // Last resort: an exception no read documents.
        is Exception -> {
            onUnknown(failure)
            emit(false)
        }

        else -> throw failure
    }
}

/**
 * These changes of the watched file, until the watch fails: then [onFailure] is told and the changes end, which leaves
 * the regular reads. One of the boundaries of KT-08 (owner, 2026-12-03, "Last-resort boundary"): first what
 * `newWatchService`, `register` and `take` are documented to throw (`IllegalArgumentException` from `register` for an
 * unsupported event kind; `ClosedWatchServiceException` is an `IllegalStateException`), then a last-resort branch for
 * any other `Exception`. Cancellation and errors of the virtual machine are passed on.
 */
internal fun Flow<Unit>.orUnwatched(onFailure: (DesktopMotionEvent) -> Unit): Flow<Unit> = catch { failure ->
    when (failure) {
        // A `CancellationException` is an `IllegalStateException`: pass it on before that branch.
        is CancellationException -> throw failure

        is IOException, is UnsupportedOperationException, is IllegalArgumentException, is IllegalStateException,
        is SecurityException,
        -> onFailure(DesktopMotionEvent.SettingFileUnwatched)

        // Last resort: an exception the watch does not document.
        is Exception -> onFailure(DesktopMotionEvent.SettingFileUnwatchedUnknown)

        else -> throw failure
    }
}

private fun ticks(interval: Duration): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(interval)
    }
}
