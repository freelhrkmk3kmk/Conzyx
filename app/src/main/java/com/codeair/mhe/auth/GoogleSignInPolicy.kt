package com.codeair.mhe.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import kotlinx.coroutines.CancellationException

/** The only Google sign in failure text the user ever sees. */
const val GOOGLE_SIGN_IN_FAILED_MESSAGE = "Google sign in failed. Please try again."

class GoogleSignInFailedException : Exception(GOOGLE_SIGN_IN_FAILED_MESSAGE)

internal enum class GoogleSignInOutcome {
    CANCELLED,
    FALLBACK,
    FAILED,
}

/**
 * Decides what happens after a Credential Manager attempt fails.
 *
 * Cancellation is always silent. A missing credential on the first attempt
 * falls back to the explicit Sign in with Google account picker. Every other
 * failure, including configuration errors such as a missing package
 * certificate hash, is a plain failure: retrying with the picker cannot fix
 * it, and the raw provider message must never reach the user.
 */
internal fun googleSignInOutcome(
    throwable: Throwable,
    allowFallback: Boolean,
): GoogleSignInOutcome {
    if (throwable is GetCredentialCancellationException || throwable is CancellationException) {
        return GoogleSignInOutcome.CANCELLED
    }
    if (allowFallback && isNoCredentialFailure(throwable)) {
        return GoogleSignInOutcome.FALLBACK
    }
    return GoogleSignInOutcome.FAILED
}

private fun isNoCredentialFailure(throwable: Throwable): Boolean {
    if (throwable is NoCredentialException) return true
    val message = throwable.message.orEmpty()
    // Configuration errors can mention credentials too. Never treat them as
    // a missing account, because the picker would fail the same way.
    if (message.contains("certificate hash", ignoreCase = true) ||
        message.contains("developer error", ignoreCase = true) ||
        message.contains("DEVELOPER_ERROR", ignoreCase = true)
    ) {
        return false
    }
    return message.contains("No credentials available", ignoreCase = true) ||
        message.contains("Cannot find a matching credential", ignoreCase = true) ||
        message.contains("No credential", ignoreCase = true)
}
