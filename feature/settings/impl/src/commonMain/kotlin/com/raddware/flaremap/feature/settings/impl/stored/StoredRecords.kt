package com.raddware.flaremap.feature.settings.impl.stored

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.inventory.DataCounts
import com.raddware.flaremap.core.data.inventory.DataInventory
import com.raddware.flaremap.core.data.inventory.ExportProgress
import com.raddware.flaremap.core.data.inventory.ExportedFile
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.platform.DataLocation
import com.raddware.flaremap.core.platform.DataPlace
import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.FileExport
import com.raddware.flaremap.core.platform.UnlockGate
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import com.raddware.flaremap.feature.settings.impl.settingsStrings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Single

/** How an export ended. */
internal enum class ExportEnd {
    Saved,

    /** The user closed the unlock or the save dialog, or went to another screen before the dialog. */
    GivenUp,

    /** App lock is on, and the device has no screen lock any more to unlock with. */
    NoScreenLock,

    /** App lock is on, and the device has no lock the app can use. */
    LockNotAvailable,

    NotSaved,
}

/**
 * What the app has stored and its export, as the screen needs them. The export is three steps: the device's own unlock,
 * only while App lock is on (S874), then reading everything, then the system's save dialog. It goes on after each of
 * the first two only while What is stored is still the screen on top, so no dialog opens over another screen, also
 * when the screen is only covered and not left (S950). From the dialog on it runs to its end (S944).
 */
@Single
internal class StoredRecords(
    private val inventory: DataInventory,
    private val files: FileExport,
    private val location: DataLocation,
    private val gate: UnlockGate,
    private val navigation: SettingsNavigation,
    private val languages: LanguageSource,
) {
    val place: DataPlace get() = location.place

    val canExport: Boolean get() = files.isAvailable

    fun counts(): Flow<Outcome<DataCounts>> = inventory.observeCounts()

    /** Exports everything. [onProgress] is told how far the reading is, from the thread that reads. */
    suspend fun export(onProgress: (ExportProgress) -> Unit): ExportEnd =
        when (gate.ask(settingsStrings(languages.language.value).stored.export)) {
            UnlockResult.Unlocked -> if (isOnTop()) readAndSave(onProgress) else ExportEnd.GivenUp

            UnlockResult.Cancelled -> ExportEnd.GivenUp

            UnlockResult.NoCredential -> ExportEnd.NoScreenLock

            UnlockResult.NotAvailable -> ExportEnd.LockNotAvailable

            // Whether the lock is on is not known, so nothing leaves the app.
            null -> ExportEnd.NotSaved
        }

    private suspend fun readAndSave(onProgress: (ExportProgress) -> Unit): ExportEnd =
        when (val read = inventory.export(languages.language.value, onProgress)) {
            is Outcome.Failure -> ExportEnd.NotSaved
            is Outcome.Success -> if (isOnTop()) save(read.value) else ExportEnd.GivenUp
        }

    private suspend fun save(file: ExportedFile): ExportEnd =
        when (files.save(ExportFile(file.name, isWanted = ::isOnTop, writeTo = file.writeTo))) {
            ExportResult.Saved -> ExportEnd.Saved
            ExportResult.Cancelled -> ExportEnd.GivenUp
            ExportResult.NotSaved, ExportResult.NotAvailable -> ExportEnd.NotSaved
        }

    private suspend fun isOnTop(): Boolean = navigation.storedIsOpen.first()
}
