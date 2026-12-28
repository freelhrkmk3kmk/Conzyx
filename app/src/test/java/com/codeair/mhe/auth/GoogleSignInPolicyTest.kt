package com.codeair.mhe.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class GoogleSignInPolicyTest {

    @Test
    fun cancellationIsSilentOnBothAttempts() {
        val error = GetCredentialCancellationException("user cancelled")
        assertEquals(
            GoogleSignInOutcome.CANCELLED,
            googleSignInOutcome(error, allowFallback = true),
        )
        assertEquals(
            GoogleSignInOutcome.CANCELLED,
            googleSignInOutcome(error, allowFallback = false),
        )
        assertEquals(
            GoogleSignInOutcome.CANCELLED,
            googleSignInOutcome(CancellationException(), allowFallback = true),
        )
    }

    @Test
    fun noCredentialFallsBackToAccountPicker() {
        assertEquals(
            GoogleSignInOutcome.FALLBACK,
            googleSignInOutcome(NoCredentialException(), allowFallback = true),
        )
        assertEquals(
            GoogleSignInOutcome.FALLBACK,
            googleSignInOutcome(
                RuntimeException("No credentials available"),
                allowFallback = true,
            ),
        )
        assertEquals(
            GoogleSignInOutcome.FALLBACK,
            googleSignInOutcome(
                RuntimeException("Cannot find a matching credential"),
                allowFallback = true,
            ),
        )
    }

    @Test
    fun noCredentialOnPickerAttemptIsPlainFailure() {
        assertEquals(
            GoogleSignInOutcome.FAILED,
            googleSignInOutcome(NoCredentialException(), allowFallback = false),
        )
    }

    @Test
    fun certificateHashErrorNeverFallsBack() {
        val error = RuntimeException(
            "There was an error while trying to get your package certificate hash.",
        )
        assertEquals(
            GoogleSignInOutcome.FAILED,
            googleSignInOutcome(error, allowFallback = true),
        )
    }

    @Test
    fun developerErrorNeverFallsBack() {
        assertEquals(
            GoogleSignInOutcome.FAILED,
            googleSignInOutcome(
                RuntimeException("DEVELOPER_ERROR: No credential configuration"),
                allowFallback = true,
            ),
        )
    }

    @Test
    fun unknownErrorIsPlainFailure() {
        assertEquals(
            GoogleSignInOutcome.FAILED,
            googleSignInOutcome(RuntimeException("16: network"), allowFallback = true),
        )
    }

    @Test
    fun userMessageIsCleanAndCarriesNoRawDetail() {
        assertEquals("Google sign in failed. Please try again.", GOOGLE_SIGN_IN_FAILED_MESSAGE)
        assertEquals(GOOGLE_SIGN_IN_FAILED_MESSAGE, GoogleSignInFailedException().message)
        assertFalse(GOOGLE_SIGN_IN_FAILED_MESSAGE.contains("certificate", ignoreCase = true))
        assertFalse(GOOGLE_SIGN_IN_FAILED_MESSAGE.contains("credential", ignoreCase = true))
        assertFalse(GOOGLE_SIGN_IN_FAILED_MESSAGE.contains("Firebase", ignoreCase = true))
    }
}
