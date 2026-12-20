package com.raddware.flaremap.feature.settings.impl.stored

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.feature.settings.impl.settingsStrings

/** The screen's own toast texts, resolved when drawn (L10N-05). */
internal enum class StoredMessage : LocalizedText {
    /** The export is in the place the user chose: "Export saved", without an "Open" (owner, S878). */
    ExportSaved,

    /** The counts stopped loading while they are shown: "The counts did not update". */
    DidNotUpdate,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        ExportSaved -> settingsStrings(language).stored.exportSaved
        DidNotUpdate -> settingsStrings(language).stored.didNotUpdate
    }
}
