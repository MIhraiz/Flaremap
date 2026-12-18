package com.raddware.flaremap.feature.settings.impl.privacy

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.MaskingCoverage

/**
 * Privacy's frames (UI-07): the lock off first (the primary state, `privacy-off`), then on with Noor hidden
 * (`privacy-on`), the question with one name and with a count, the iPhone's masking line, a device with no screen
 * lock, a device whose lock cannot be used and that cannot mask (`privacy-unavailable`, desktop), a switch kept after a
 * failed save, loading, its own failure and the unknown failure. The names are ones the user wrote, so [language]
 * changes nothing here.
 */
internal class PrivacyPreviewProvider : ThemedPreviewParameterProvider<PrivacyState>() {
    override fun parameters(language: AppLanguage): Set<PrivacyState> {
        val sam = PrivacyPerson("sam", "Sam", Accent.Rose, IdentityShape.Arch, isMe = true, hidden = false)
        val noor = PrivacyPerson("noor", "Noor", Accent.Olive, IdentityShape.Pill, isMe = false, hidden = true)
        val ann = PrivacyPerson("ann", "Ann", Accent.Blue, IdentityShape.Square, isMe = false, hidden = false)
        val off = PrivacyState(
            phase = ScreenPhase.Content(),
            lock = LockAvailability.Available,
            masking = MaskingCoverage.AppSwitcherAndScreenshots,
            people = listOf(sam, noor, ann),
        )
        val on = off.copy(lockOn = true, masked = true)
        return setOf(
            off,
            on,
            on.copy(lockOffQuestion = LockOffQuestion(listOf("Noor"))),
            on.copy(lockOffQuestion = LockOffQuestion(listOf("Noor", "Ann", "Lina"))),
            on.copy(masking = MaskingCoverage.AppSwitcher),
            off.copy(lock = LockAvailability.NoCredential),
            off.copy(lock = LockAvailability.NotAvailable, masking = MaskingCoverage.NotAvailable),
            on.copy(kept = keptOf(PrivacyChange.Timeout(LockTimeout.FifteenMinutes))),
            PrivacyState(phase = ScreenPhase.Loading),
            PrivacyState(phase = ScreenPhase.Error(PrivacyFailure.DidNotLoad)),
            PrivacyState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
        )
    }
}
