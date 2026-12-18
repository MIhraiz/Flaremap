package com.raddware.flaremap

import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the platform's answers and refusals mean for the app lock (S771, S772). */
class AndroidDeviceLockTest {
    @Test
    fun theLockAcceptsAStrongBiometricOrTheDeviceCredential() {
        assertEquals(Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL, UNLOCK_AUTHENTICATORS)
    }

    @Test
    fun aDeviceThatCanAskIsAvailable() {
        assertEquals(LockAvailability.Available, lockAvailabilityOf(BiometricManager.BIOMETRIC_SUCCESS))
    }

    @Test
    fun aDeviceWithNothingEnrolledHasNoCredential() {
        assertEquals(LockAvailability.NoCredential, lockAvailabilityOf(BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED))
    }

    @Test
    fun missingOrUnavailableHardwareIsNotAvailable() {
        val codes = listOf(
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE,
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED,
        )
        for (code in codes) assertEquals(LockAvailability.NotAvailable, lockAvailabilityOf(code), "code $code")
    }

    @Test
    fun aPromptEndedForWantOfACredentialHasNoCredential() {
        val codes = listOf(
            BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL,
            BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS,
        )
        for (code in codes) assertEquals(UnlockResult.NoCredential, unlockResultOf(code), "code $code")
    }

    @Test
    fun aPromptEndedByTheHardwareIsNotAvailable() {
        val codes = listOf(
            BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT,
            BiometricPrompt.BIOMETRIC_ERROR_NOT_ENABLED_FOR_APPS,
            BiometricPrompt.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED,
        )
        for (code in codes) assertEquals(UnlockResult.NotAvailable, unlockResultOf(code), "code $code")
    }

    /** ADR 0013, S783: a failed unlock, the reader busy included, is a cancel on every platform. */
    @Test
    fun aCancelATimeoutALockoutOrABusyReaderUnlocksNothing() {
        val codes = listOf(
            BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED,
            BiometricPrompt.BIOMETRIC_ERROR_CANCELED,
            BiometricPrompt.BIOMETRIC_ERROR_TIMEOUT,
            BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT,
            BiometricPrompt.BIOMETRIC_ERROR_LOCKOUT_PERMANENT,
            BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE,
        )
        for (code in codes) assertEquals(UnlockResult.Cancelled, unlockResultOf(code), "code $code")
    }

    /** Both `canAuthenticate` and `authenticate` need it (their reference pages: "Requires USE_BIOMETRIC"). */
    @Test
    fun theAppDeclaresTheBiometricPermission() {
        val manifest = File("../androidApp/src/main/AndroidManifest.xml").readText()

        assertTrue("""<uses-permission android:name="android.permission.USE_BIOMETRIC"/>""" in manifest)
    }

    @Test
    fun aRefusedAvailabilityIsNotAvailable() {
        val refused = askedAvailability { throw SecurityException("USE_BIOMETRIC") }

        assertEquals(LockAvailability.NotAvailable, refused)
        assertEquals(LockAvailability.Available, askedAvailability { BiometricManager.BIOMETRIC_SUCCESS })
    }

    @Test
    fun aPromptTheSystemRefusesEndsAsNotAvailableInsteadOfThrowing() {
        val refusals = listOf(SecurityException("USE_BIOMETRIC"), IllegalArgumentException("arguments"))
        for (refusal in refusals) {
            val ends = mutableListOf<UnlockResult>()

            startPrompt(end = { ends += it }) { throw refusal }

            assertEquals(listOf<UnlockResult>(UnlockResult.NotAvailable), ends, "$refusal")
        }
    }

    @Test
    fun aPromptShownEndsOnlyThroughItsCallback() {
        val ends = mutableListOf<UnlockResult>()
        var shown = false

        startPrompt(end = { ends += it }) { shown = true }

        assertTrue(shown)
        assertEquals(emptyList(), ends)
    }
}
