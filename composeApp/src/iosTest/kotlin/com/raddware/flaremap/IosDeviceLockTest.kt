package com.raddware.flaremap

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import platform.LocalAuthentication.LAErrorAppCancel
import platform.LocalAuthentication.LAErrorAuthenticationFailed
import platform.LocalAuthentication.LAErrorBiometryLockout
import platform.LocalAuthentication.LAErrorNotInteractive
import platform.LocalAuthentication.LAErrorPasscodeNotSet
import platform.LocalAuthentication.LAErrorSystemCancel
import platform.LocalAuthentication.LAErrorUserCancel
import kotlin.test.Test
import kotlin.test.assertEquals

/** What LocalAuthentication's answers mean for the app lock (S773). */
class IosDeviceLockTest {
    @Test
    fun theCheckWithoutAPromptFindsNoPasscode() {
        assertEquals(LockAvailability.NoCredential, lockAvailabilityOf(LAErrorPasscodeNotSet))
    }

    @Test
    fun aCheckThatWouldNeedAPromptIsAvailable() {
        assertEquals(LockAvailability.Available, lockAvailabilityOf(LAErrorNotInteractive))
    }

    @Test
    fun noPasscodeSetIsNoCredential() {
        assertEquals(UnlockResult.NoCredential, unlockResultOf(LAErrorPasscodeNotSet))
    }

    @Test
    fun aCancelAFailureOrALockoutUnlocksNothing() {
        val codes = listOf(
            LAErrorUserCancel,
            LAErrorSystemCancel,
            LAErrorAppCancel,
            LAErrorAuthenticationFailed,
            LAErrorBiometryLockout,
            null,
        )
        for (code in codes) assertEquals(UnlockResult.Cancelled, unlockResultOf(code), "code $code")
    }
}
