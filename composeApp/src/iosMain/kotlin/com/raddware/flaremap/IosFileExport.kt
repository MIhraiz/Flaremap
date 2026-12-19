package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.FileExport
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.koin.core.annotation.Single
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import kotlin.coroutines.resume

/** The folder under the system's temporary one where an export waits for the user's choice. */
private const val WAITING_FOLDER = "export"

/**
 * Found by the common scan. Writes the file whole into a temporary folder of the app, then shows the Files app's "save
 * to" screen (`UIDocumentPickerViewController`), and the system copies it to the folder the user picks (P7, S941). The
 * temporary file, a plain copy of everything stored, is removed after the answer. One left by an app that was ended is
 * removed when the app starts, which is why this is made when Koin starts, and again before the next export.
 */
@Single(createdAtStart = true)
internal class IosFileExport(
    private val dispatchers: AppDispatchers,
    private val applicationScope: ApplicationScope,
    private val writer: ExportWriter,
) : FileExport {
    private val oneAtATime = Mutex()
    private val waiting = WaitingExport(Path(NSTemporaryDirectory(), WAITING_FOLDER), SystemFileSystem)

    /** UIKit keeps no hold of its delegate, so it is held here while the screen is open. */
    private var answers: PickerAnswers? = null

    override val isAvailable: Boolean = true

    init {
        // Off the main thread, and under the lock, so it never takes the file of a save that came first.
        writer.removeLater { oneAtATime.withLock { waiting.clear() } }
    }

    override suspend fun save(file: ExportFile): ExportResult = applicationScope.finish {
        oneAtATime.withLock {
            val path = waiting.pathOf(file.name)
            val written = writer.write(file, waiting.target(path))
            if (written == ExportResult.Saved) {
                try {
                    withContext(dispatchers.main) { ask(path) }
                } finally {
                    withContext(dispatchers.io) { writer.removeNow(waiting::clear) }
                }
            } else {
                written
            }
        }
    }

    private suspend fun ask(path: Path): ExportResult {
        val shown = topViewController() ?: return ExportResult.NotAvailable
        return suspendCancellableCoroutine { continuation ->
            val picker = UIDocumentPickerViewController(
                forExportingURLs = listOf(NSURL.fileURLWithPath(path.toString())),
                asCopy = true,
            )
            val delegate = PickerAnswers { answer ->
                answers = null
                if (continuation.isActive) continuation.resume(answer)
            }
            answers = delegate
            picker.delegate = delegate
            shown.presentViewController(picker, animated = true, completion = null)
            // UIKit refuses without an answer, and the save and every one after it would wait for good.
            if (picker.presentingViewController == null) delegate.refused()
        }
    }
}

/** The temporary [folder] with at most one export in it. Each call may fail with an [IOException]. */
internal class WaitingExport(private val folder: Path, private val files: FileSystem) {
    fun pathOf(name: String): Path = Path(folder, name)

    /** Writes to [path], making the folder and emptying it first. */
    fun target(path: Path): ExportTarget {
        val file = fileTarget(path, files)
        return ExportTarget(
            open = {
                prepare()
                file.open()
            },
            finish = file.finish,
            discard = file.discard,
        )
    }

    fun prepare() {
        clear()
        files.createDirectories(folder)
    }

    fun clear() {
        if (files.exists(folder)) files.list(folder).forEach { files.delete(it, mustExist = false) }
    }
}

/** The picker's ends, on the main thread; one of them is called, once. */
private class PickerAnswers(private val answer: (ExportResult) -> Unit) :
    NSObject(),
    UIDocumentPickerDelegateProtocol {
    /** The picker was never shown. */
    fun refused() = answer(ExportResult.NotAvailable)

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        answer(if (didPickDocumentsAtURLs.isEmpty()) ExportResult.Cancelled else ExportResult.Saved)
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        answer(ExportResult.Cancelled)
    }
}

/** The screen on top of the app's active window, which is the one that can show another. */
private fun topViewController(): UIViewController? {
    val windows = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
    val root = (windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull())?.rootViewController
    // One that is closing cannot show another, and the picker would never answer.
    return generateSequence(root) { it.presentedViewController }.takeWhile { !it.isBeingDismissed() }.lastOrNull()
}
