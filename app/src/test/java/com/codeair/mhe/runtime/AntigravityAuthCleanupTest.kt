package com.codeair.mhe.runtime

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Issue 12: after logout or account delete the old auth state is gone
 * and sign-in can always start again; a failed sign-in shows a clean
 * English message, never silence and never a raw error dump.
 */
class AntigravityAuthCleanupTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `signed out state has no cached email url or accounts`() {
        val state = antigravitySignedOutState(autoRoundRobin = true)
        assertEquals(AntigravityAuthStatus.SIGNED_OUT, state.status)
        assertNull(state.accountEmail)
        assertNull(state.authorizationUrl)
        assertTrue(state.accounts.isEmpty())
        assertTrue(state.message!!.contains("Sign in"))
    }

    @Test
    fun `sign in can start again from every not signed in state`() {
        assertTrue(antigravityCanStartLogin(AntigravityAuthStatus.SIGNED_OUT))
        assertTrue(antigravityCanStartLogin(AntigravityAuthStatus.ERROR))
        assertTrue(antigravityCanStartLogin(AntigravityAuthStatus.STARTING))
        assertTrue(antigravityCanStartLogin(AntigravityAuthStatus.AWAITING_CODE))
        assertTrue(antigravityCanStartLogin(AntigravityAuthStatus.COMPLETING))
        assertFalse(antigravityCanStartLogin(AntigravityAuthStatus.SIGNED_IN))
        // The state logout and delete land in can sign in again.
        assertTrue(antigravityCanStartLogin(antigravitySignedOutState(true).status))
    }

    @Test
    fun `process ending in any pre sign in phase is a failure`() {
        assertTrue(antigravityLoginEndedWithoutSignIn(AntigravityAuthStatus.STARTING))
        assertTrue(antigravityLoginEndedWithoutSignIn(AntigravityAuthStatus.AWAITING_CODE))
        assertTrue(antigravityLoginEndedWithoutSignIn(AntigravityAuthStatus.COMPLETING))
        assertFalse(antigravityLoginEndedWithoutSignIn(AntigravityAuthStatus.SIGNED_IN))
        assertFalse(antigravityLoginEndedWithoutSignIn(AntigravityAuthStatus.SIGNED_OUT))
        assertFalse(antigravityLoginEndedWithoutSignIn(AntigravityAuthStatus.ERROR))
    }

    @Test
    fun `deleting the only account clears the live credential`() {
        val accounts = listOf(AntigravityAccount("a@example.com", isActive = true))
        val removal = antigravityAccountRemoval(accounts, "a@example.com", "a@example.com")
        assertTrue(removal.remaining.isEmpty())
        assertTrue(removal.removedWasActive)
        assertTrue(removal.clearOfficialCredential)
        assertNull(removal.nextEmail)
    }

    @Test
    fun `deleting active account clears credential and picks next`() {
        val accounts = listOf(
            AntigravityAccount("a@example.com", isActive = true),
            AntigravityAccount("b@example.com", isActive = false),
        )
        val removal = antigravityAccountRemoval(accounts, "A@Example.com", "a@example.com")
        assertEquals(listOf("b@example.com"), removal.remaining.map { it.email })
        assertTrue(removal.clearOfficialCredential)
        assertEquals("b@example.com", removal.nextEmail)
    }

    @Test
    fun `deleting non active account keeps the live session`() {
        val accounts = listOf(
            AntigravityAccount("a@example.com", isActive = true),
            AntigravityAccount("b@example.com", isActive = false),
        )
        val removal = antigravityAccountRemoval(accounts, "b@example.com", "a@example.com")
        assertEquals(listOf("a@example.com"), removal.remaining.map { it.email })
        assertFalse(removal.removedWasActive)
        assertFalse(removal.clearOfficialCredential)
        assertNull(removal.nextEmail)
    }

    @Test
    fun `deleting stale cached email clears the live credential`() {
        // Account list already empty but a cached email remained: the
        // old code skipped logout entirely in this state.
        val removal = antigravityAccountRemoval(emptyList(), "a@example.com", "a@example.com")
        assertTrue(removal.removedWasActive)
        assertTrue(removal.clearOfficialCredential)
        assertTrue(removal.remaining.isEmpty())
    }

    @Test
    fun `logout deletes official and per account token files`() {
        val official = tempFolder.newFile("antigravity-oauth-token").apply {
            writeText("official-token")
        }
        val accountsDir = tempFolder.newFolder("accounts")
        val folder = File(accountsDir, "a_example_com").apply { mkdirs() }
        File(folder, "antigravity-oauth-token").writeText("account-token")

        val deleted = deleteAntigravityFiles(
            antigravitySignOutAllTargets(official, accountsDir),
        )

        assertTrue(deleted)
        assertFalse(official.exists())
        assertFalse(folder.exists())
        // And sign-in can start again from the resulting state.
        assertTrue(antigravityCanStartLogin(antigravitySignedOutState(true).status))
    }

    @Test
    fun `failure messages are clean english with a retry`() {
        val raw = "Antigravity login closed before producing an authorization URL " +
            "(exit 1) at /data/user/0/com.codeair.mhe/files/rootfs/usr/local/bin/agy"
        val message = antigravityLoginFailureMessage(raw)
        assertEquals("Sign-in closed early. Tap Sign in to try again.", message)
        assertFalse(message.contains("exit 1"))
        assertFalse(message.contains("/data/"))

        assertEquals(
            "Google session expired. Tap Sign in to connect again.",
            antigravityLoginFailureMessage(
                "UNAUTHENTICATED (code 401): invalid authentication credentials, " +
                    "see https://developers.google.com/identity",
            ),
        )
        assertEquals(
            "Sign-in timed out. Tap Sign in to try again.",
            antigravityLoginFailureMessage("Google sign-in did not finish"),
        )
        assertEquals(
            "Install Antigravity CLI first, then tap Sign in.",
            antigravityLoginFailureMessage("Install Antigravity CLI before signing in."),
        )
        assertEquals(
            "Sign-in failed. Tap Sign in to try again.",
            antigravityLoginFailureMessage(null),
        )
        assertEquals(
            "Sign-in failed. Tap Sign in to try again.",
            antigravityLoginFailureMessage("java.io.IOException: Broken pipe at NativeSpawn"),
        )
    }
}
