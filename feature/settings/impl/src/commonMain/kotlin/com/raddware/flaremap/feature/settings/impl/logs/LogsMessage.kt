package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.feature.settings.impl.settingsStrings

/** The screen's own toast texts, resolved when drawn (L10N-05). */
internal enum class LogsMessage : LocalizedText {
    LogDeleted,
    LogNotDeleted,
    AddressCopied,
    CopyFailed,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        LogDeleted -> settingsStrings(language).logs.logDeleted
        LogNotDeleted -> settingsStrings(language).logs.logNotDeleted
        AddressCopied -> settingsStrings(language).logs.addressCopied
        CopyFailed -> settingsStrings(language).logs.copyFailed
    }
}
