package com.codeair.mhe.runtime

import android.content.Context
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

internal fun sanitizeAntigravityEmail(email: String): String =
    email.lowercase().replace(Regex("[^a-z0-9._-]"), "_")

/**
 * A saved Antigravity session survives closing the app: on reopen it is
 * restored from the credential on disk instead of demanding a fresh
 * sign-in. Only a credential the provider actually rejected (marked
 * auth-expired when a run fails with an auth error) needs reconnecting.
 */
internal fun shouldRestoreAntigravitySession(credentialValid: Boolean, authExpired: Boolean): Boolean =
    credentialValid && !authExpired

/**
 * A sign-in attempt that never produces the browser URL (or never
 * finishes after the code is pasted) must fail loudly with a working
 * Reconnect, never sit alive forever swallowing reconnect taps.
 */
internal fun antigravityLoginTimedOut(
    startedAtMillis: Long,
    nowMillis: Long,
    status: AntigravityAuthStatus,
): Boolean = when (status) {
    AntigravityAuthStatus.STARTING -> nowMillis - startedAtMillis > 60_000
    AntigravityAuthStatus.COMPLETING -> nowMillis - startedAtMillis > 120_000
    else -> false
}

/**
 * Issue 12: whenever the user is not signed in, a fresh sign-in must
 * always be startable from the screen, including while an earlier
 * attempt is still starting or completing (that attempt is replaced).
 */
internal fun antigravityCanStartLogin(status: AntigravityAuthStatus): Boolean =
    status != AntigravityAuthStatus.SIGNED_IN

/**
 * Issue 12: if the agy process ends before the signed-in screen, the
 * attempt failed no matter which phase it was in. The old code only
 * failed out of STARTING, so a process that died while AWAITING_CODE
 * or COMPLETING left the screen on a bare progress bar forever, with
 * no sign-in button and no message.
 */
internal fun antigravityLoginEndedWithoutSignIn(status: AntigravityAuthStatus): Boolean =
    status == AntigravityAuthStatus.STARTING ||
        status == AntigravityAuthStatus.AWAITING_CODE ||
        status == AntigravityAuthStatus.COMPLETING

/** Clean signed-out state: no cached email, no stale URL, no accounts. */
internal fun antigravitySignedOutState(
    autoRoundRobin: Boolean,
    message: String? = "Signed out. Tap Sign in to connect again.",
): AntigravityAuthState = AntigravityAuthState(
    status = AntigravityAuthStatus.SIGNED_OUT,
    authorizationUrl = null,
    message = message,
    accountEmail = null,
    accounts = emptyList(),
    autoRoundRobin = autoRoundRobin,
)

/**
 * Issue 12: a failed sign-in always shows a short, clean English
 * message. Raw process errors, exit codes, paths and provider dumps
 * never reach the screen.
 */
internal fun antigravityLoginFailureMessage(raw: String?): String {
    val value = raw.orEmpty().lowercase()
    return when {
        "install antigravity" in value ->
            "Install Antigravity CLI first, then tap Sign in."
        "expired" in value || "401" in value || "unauthenticated" in value ||
            "invalid authentication" in value || "token" in value ->
            "Google session expired. Tap Sign in to connect again."
        "timed out" in value || "timeout" in value || "did not finish" in value ->
            "Sign-in timed out. Tap Sign in to try again."
        "invalid" in value && "code" in value ->
            "That code did not work. Tap Sign in and paste a fresh code."
        "authentication failed" in value || "failed to exchange" in value ->
            "Google sign-in failed. Tap Sign in to try again."
        "closed" in value || "exit" in value || "ended" in value ->
            "Sign-in closed early. Tap Sign in to try again."
        "network" in value || "connection" in value || "offline" in value ||
            "unreachable" in value || "unable to resolve" in value ->
            "No connection. Check internet, then tap Sign in again."
        else -> "Sign-in failed. Tap Sign in to try again."
    }
}

internal data class AntigravityAccountRemoval(
    val remaining: List<AntigravityAccount>,
    val removedWasActive: Boolean,
    val clearOfficialCredential: Boolean,
    val nextEmail: String?,
)

/**
 * Issue 12: deleting an account must clear the live credential when
 * the deleted account is the active one (or when no active account
 * remains to own it), otherwise the removed account's token stays
 * signed in behind a "Not signed in" screen. Deleting a non-active
 * account while another stays active leaves the live session alone.
 */
internal fun antigravityAccountRemoval(
    accounts: List<AntigravityAccount>,
    removedEmail: String,
    activeEmail: String?,
): AntigravityAccountRemoval {
    val removed = accounts.firstOrNull { it.email.equals(removedEmail, ignoreCase = true) }
    val removedWasActive = removed?.isActive == true ||
        activeEmail.equals(removedEmail, ignoreCase = true)
    val remaining = accounts.filter { !it.email.equals(removedEmail, ignoreCase = true) }
    val clearOfficial = removedWasActive || remaining.none { it.isActive }
    return AntigravityAccountRemoval(
        remaining = remaining,
        removedWasActive = removedWasActive,
        clearOfficialCredential = clearOfficial,
        nextEmail = if (clearOfficial) {
            remaining.firstOrNull { !it.isAuthExpired }?.email
        } else {
            null
        },
    )
}

/** Deletes every target; true only when nothing is left behind. */
internal fun deleteAntigravityFiles(targets: List<File>): Boolean =
    targets.all { target ->
        !target.exists() ||
            (if (target.isDirectory) target.deleteRecursively() else target.delete()) &&
            !target.exists()
    }

internal fun antigravityAccountFolderName(email: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(email.lowercase().toByteArray(Charsets.UTF_8))
    val suffix = digest.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }.take(16)
    return "${sanitizeAntigravityEmail(email)}_$suffix"
}

/** Drives only agy's official interactive OAuth flow; it never reads the resulting credentials. */
class AntigravityAuthController(
    private val context: Context,
    initiallySignedIn: Boolean,
    initialAccountEmail: String,
    private val onSignedInChanged: (Boolean, String?) -> Unit,
) {
    private val installer = RuntimeInstaller(context)
    private val mutableState = MutableStateFlow(
        AntigravityAuthState(
            status = if (initiallySignedIn) AntigravityAuthStatus.SIGNED_IN else AntigravityAuthStatus.SIGNED_OUT,
            message = initialAccountEmail.takeIf(String::isNotBlank)?.let { "Connected as $it" },
            accountEmail = initialAccountEmail.takeIf(String::isNotBlank),
        ),
    )
    val state: StateFlow<AntigravityAuthState> = mutableState.asStateFlow()
    private val authOutput = File(context.cacheDir, "antigravity-auth-output.log")
    private val logoutOutput = File(context.cacheDir, "antigravity-logout-output.log")
    @Volatile private var process: Process? = null
    @Volatile private var codeSubmitted = false
    @Volatile private var codeSubmittedAtMillis = 0L

    private val prefs = context.getSharedPreferences("antigravity_auth_store", Context.MODE_PRIVATE)

    private fun accountsDir() = File(
        installer.antigravityCredentialHostDir(),
        "accounts",
    ).apply { mkdirs() }

    private fun accountCredentialFile(email: String) = File(
        accountFolder(email),
        "antigravity-oauth-token",
    )

    private fun accountFolder(email: String): File {
        val dir = accountsDir()
        val migrated = File(dir, antigravityAccountFolderName(email))
        val legacy = File(dir, sanitizeAntigravityEmail(email))
        if (legacy.isDirectory && !migrated.exists()) {
            runCatching { legacy.renameTo(migrated) }
        }
        return if (migrated.exists() || !legacy.exists()) migrated else legacy
    }

    fun getSavedAccounts(): List<AntigravityAccount> {
        val raw = prefs.getString("accounts_json", "[]") ?: "[]"
        return runCatching {
            val array = org.json.JSONArray(raw)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                AntigravityAccount(
                    email = obj.getString("email"),
                    isActive = obj.optBoolean("isActive", false),
                    isQuotaExhausted = obj.optBoolean("isQuotaExhausted", false),
                    quotaExhaustedAt = obj.optLong("quotaExhaustedAt", 0L),
                    lastUsedAt = obj.optLong("lastUsedAt", 0L),
                    isAuthExpired = obj.optBoolean("isAuthExpired", false),
                    authExpiredAt = obj.optLong("authExpiredAt", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveAccounts(accounts: List<AntigravityAccount>) {
        val array = org.json.JSONArray()
        accounts.forEach { acc ->
            val obj = org.json.JSONObject()
                .put("email", acc.email)
                .put("isActive", acc.isActive)
                .put("isQuotaExhausted", acc.isQuotaExhausted)
                .put("quotaExhaustedAt", acc.quotaExhaustedAt)
                .put("lastUsedAt", acc.lastUsedAt)
                .put("isAuthExpired", acc.isAuthExpired)
                .put("authExpiredAt", acc.authExpiredAt)
            array.put(obj)
        }
        prefs.edit().putString("accounts_json", array.toString()).apply()
        mutableState.value = mutableState.value.copy(accounts = accounts)
    }

    fun isAutoRoundRobin(): Boolean = prefs.getBoolean("auto_round_robin", true)

    fun setAutoRoundRobin(enabled: Boolean) {
        prefs.edit().putBoolean("auto_round_robin", enabled).apply()
        mutableState.value = mutableState.value.copy(autoRoundRobin = enabled)
    }

    fun recordSignedInAccount(email: String) {
        val cred = officialCredentialFile()
        if (cred.isFile) {
            val target = accountCredentialFile(email).apply { parentFile?.mkdirs() }
            runCatching { cred.copyTo(target, overwrite = true) }
        }
        val currentAccounts = getSavedAccounts().toMutableList()
        val index = currentAccounts.indexOfFirst { it.email.equals(email, ignoreCase = true) }
        val updated = AntigravityAccount(
            email = email,
            isActive = true,
            isQuotaExhausted = false,
            lastUsedAt = System.currentTimeMillis(),
        )
        val newAccounts = currentAccounts.map { it.copy(isActive = false) }.toMutableList()
        if (index >= 0) {
            newAccounts[index] = updated
        } else {
            newAccounts.add(updated)
        }
        saveAccounts(newAccounts)
    }

    companion object {
        const val HOURLY_LIMIT_COOLDOWN_MS = 60 * 60 * 1000L // 60-minute limit cooldown window
    }

    fun isCredentialValid(file: File): Boolean {
        if (!file.isFile || file.length() <= 0L) return false
        return runCatching {
            val text = file.readText().trim()
            text.isNotBlank() && (text.startsWith("{") || text.length >= 10)
        }.getOrDefault(false)
    }

    fun activateAccount(email: String): Boolean {
        val cred = accountCredentialFile(email)
        if (!isCredentialValid(cred)) return false
        val active = officialCredentialFile().apply { parentFile?.mkdirs() }
        try {
            cred.copyTo(active, overwrite = true)
            if (!active.isFile || active.length() <= 0L) return false
        } catch (_: Throwable) {
            return false
        }
        val currentAccounts = getSavedAccounts()
        val updated = currentAccounts.map {
            it.copy(
                isActive = it.email.equals(email, ignoreCase = true),
                lastUsedAt = if (it.email.equals(email, ignoreCase = true)) System.currentTimeMillis() else it.lastUsedAt,
            )
        }
        saveAccounts(updated)
        onSignedInChanged(true, email)
        mutableState.value = mutableState.value.copy(
            status = AntigravityAuthStatus.SIGNED_IN,
            message = "Connected as $email",
            accountEmail = email,
            accounts = updated,
        )
        return true
    }

    fun switchToNextAccount(): String? {
        val accounts = getSavedAccounts()
        if (accounts.size <= 1) return null
        val activeIndex = accounts.indexOfFirst { it.isActive }
        val now = System.currentTimeMillis()

        val candidatesInOrder = (1 until accounts.size).map { offset ->
            val index = (if (activeIndex >= 0) activeIndex + offset else offset) % accounts.size
            accounts[index]
        }

        // 1. Prioritize account not marked exhausted or auth-expired with valid tested credentials
        for (candidate in candidatesInOrder) {
            val credFile = accountCredentialFile(candidate.email)
            if (!candidate.isQuotaExhausted && !candidate.isAuthExpired && isCredentialValid(credFile)) {
                if (activateAccount(candidate.email)) return candidate.email
            }
        }

        // 2. Prioritize account whose limit was hit >= 60 minutes ago (and not auth expired)
        for (candidate in candidatesInOrder) {
            val credFile = accountCredentialFile(candidate.email)
            if (!candidate.isAuthExpired && candidate.isQuotaExhausted && candidate.quotaExhaustedAt > 0 &&
                (now - candidate.quotaExhaustedAt >= HOURLY_LIMIT_COOLDOWN_MS) &&
                isCredentialValid(credFile)
            ) {
                if (activateAccount(candidate.email)) return candidate.email
            }
        }

        // 3. If all non-expired accounts hit quota, try candidate with oldest exhaustion time (not auth expired)
        val candidatesByCooldown = candidatesInOrder
            .filter { !it.isAuthExpired && isCredentialValid(accountCredentialFile(it.email)) }
            .sortedBy { it.quotaExhaustedAt }

        for (candidate in candidatesByCooldown) {
            if (activateAccount(candidate.email)) return candidate.email
        }

        return null
    }

    fun markCurrentAccountQuotaExhausted() {
        val current = mutableState.value.accountEmail ?: return
        val accounts = getSavedAccounts()
        val updated = accounts.map {
            if (it.email.equals(current, ignoreCase = true)) {
                it.copy(isQuotaExhausted = true, quotaExhaustedAt = System.currentTimeMillis())
            } else it
        }
        saveAccounts(updated)
    }

    fun markCurrentAccountAuthExpired() {
        val current = mutableState.value.accountEmail ?: return
        val accounts = getSavedAccounts()
        val updated = accounts.map {
            if (it.email.equals(current, ignoreCase = true)) {
                it.copy(isAuthExpired = true, authExpiredAt = System.currentTimeMillis())
            } else it
        }
        saveAccounts(updated)
    }

    suspend fun beginAddAccount() = withContext(Dispatchers.IO) {
        val currentEmail = mutableState.value.accountEmail
        if (!currentEmail.isNullOrBlank() && officialCredentialFile().isFile) {
            val target = accountCredentialFile(currentEmail).apply { parentFile?.mkdirs() }
            runCatching { officialCredentialFile().copyTo(target, overwrite = true) }
        }
        officialCredentialFile().delete()
        beginLogin()
    }

    /** Kills any in-flight sign-in so no stale process or code survives. */
    private fun stopAuthProcess() {
        process?.let { if (it.isAlive) it.destroy() }
        process = null
        codeSubmitted = false
        codeSubmittedAtMillis = 0L
    }

    private fun clearAuthScratchFiles() {
        authOutput.delete()
        logoutOutput.delete()
    }

    suspend fun removeAccount(email: String) = withContext(Dispatchers.IO) {
        val before = mutableState.value
        try {
            val removal = antigravityAccountRemoval(getSavedAccounts(), email, before.accountEmail)
            stopAuthProcess()
            clearAuthScratchFiles()
            val targets = mutableListOf(accountFolder(email))
            if (removal.clearOfficialCredential) targets.add(officialCredentialFile())
            check(deleteAntigravityFiles(targets)) {
                "Account could not be removed. Try again."
            }
            saveAccounts(removal.remaining)
            when {
                removal.remaining.isEmpty() -> {
                    onSignedInChanged(false, null)
                    mutableState.value = antigravitySignedOutState(
                        before.autoRoundRobin,
                        "Account removed. Tap Sign in to connect again.",
                    )
                }
                removal.clearOfficialCredential -> {
                    val activated = removal.remaining
                        .filter { !it.isAuthExpired }
                        .any { activateAccount(it.email) }
                    if (!activated) {
                        onSignedInChanged(false, null)
                        mutableState.value = AntigravityAuthState(
                            status = AntigravityAuthStatus.ERROR,
                            authorizationUrl = null,
                            message = "Account removed. Tap Sign in to connect again.",
                            accountEmail = null,
                            accounts = removal.remaining,
                            autoRoundRobin = before.autoRoundRobin,
                        )
                    }
                }
                else -> {
                    // Non-active account removed: the live session stays,
                    // but a sign-in attempt killed above must not leave
                    // the screen stuck on a progress bar.
                    val wasInProgress = antigravityLoginEndedWithoutSignIn(before.status)
                    mutableState.value = before.copy(
                        status = if (wasInProgress) AntigravityAuthStatus.ERROR else before.status,
                        authorizationUrl = if (wasInProgress) null else before.authorizationUrl,
                        message = if (wasInProgress) {
                            "Sign-in stopped. Tap Sign in to try again."
                        } else {
                            before.message
                        },
                        accounts = removal.remaining,
                    )
                }
            }
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            mutableState.value = before.copy(
                authorizationUrl = null,
                message = "Account could not be removed. Try again.",
                accounts = getSavedAccounts(),
            )
            throw IllegalStateException("Account could not be removed. Try again.")
        }
    }

    init {
        installer.ensureGuestCredentialsMigrated()
        // Remove output left by an app/process crash before starting a new OAuth flow.
        authOutput.delete()
        logoutOutput.delete()
        val existing = getSavedAccounts()
        val accounts = if (existing.isEmpty() && initialAccountEmail.isNotBlank() && officialCredentialFile().isFile) {
            val seeded = AntigravityAccount(
                email = initialAccountEmail,
                isActive = true,
                lastUsedAt = System.currentTimeMillis(),
            )
            runCatching {
                val target = accountCredentialFile(initialAccountEmail).apply { parentFile?.mkdirs() }
                officialCredentialFile().copyTo(target, overwrite = true)
            }
            listOf(seeded).also { saveAccounts(it) }
        } else existing
        mutableState.value = mutableState.value.copy(
            accounts = accounts,
            autoRoundRobin = isAutoRoundRobin(),
        )
        restoreSavedSession(accounts, initiallySignedIn)
    }

    /**
     * Closing and reopening the app must not expire the session. The
     * credential on disk is the session: if it is still valid and the
     * provider has not rejected it, come back signed in (repairing the
     * signed-in preference if it drifted). If the official credential
     * file is gone but the active account's saved copy is valid, put it
     * back. Only when no valid credential exists anywhere is the user
     * really signed out.
     */
    private fun restoreSavedSession(accounts: List<AntigravityAccount>, initiallySignedIn: Boolean) {
        val active = accounts.firstOrNull { it.isActive } ?: accounts.firstOrNull()
        if (active != null && shouldRestoreAntigravitySession(
                isCredentialValid(officialCredentialFile()),
                active.isAuthExpired,
            )
        ) {
            onSignedInChanged(true, active.email)
            mutableState.value = mutableState.value.copy(
                status = AntigravityAuthStatus.SIGNED_IN,
                message = "Connected as ${active.email}",
                accountEmail = active.email,
            )
            return
        }
        if (active != null && !active.isAuthExpired &&
            isCredentialValid(accountCredentialFile(active.email)) &&
            activateAccount(active.email)
        ) {
            return
        }
        val anyUsableCredential = isCredentialValid(officialCredentialFile()) ||
            accounts.any { !it.isAuthExpired && isCredentialValid(accountCredentialFile(it.email)) }
        if (initiallySignedIn && !anyUsableCredential) {
            onSignedInChanged(false, null)
            mutableState.value = mutableState.value.copy(
                status = AntigravityAuthStatus.SIGNED_OUT,
                message = null,
                accountEmail = null,
            )
        }
    }

    private fun officialCredentialFile() = File(
        installer.antigravityCredentialHostDir(),
        "antigravity-oauth-token",
    )

    fun hasOfficialCredential(): Boolean = officialCredentialFile().isFile

    /** Every sign-in failure lands here: clean message, retryable state. */
    private fun failLogin(raw: String?) {
        onSignedInChanged(false, null)
        mutableState.value = mutableState.value.copy(
            status = AntigravityAuthStatus.ERROR,
            authorizationUrl = null,
            accountEmail = null,
            message = antigravityLoginFailureMessage(raw),
        )
    }

    suspend fun beginLogin() = withContext(Dispatchers.IO) {
        // Reconnect works in place: an explicit sign-in always replaces
        // any earlier attempt. The old early-return left a stuck agy
        // process alive forever, so reconnect taps did nothing until
        // the whole app was closed and reopened.
        stopAuthProcess()
        clearAuthScratchFiles()
        if (!installer.isAgentInstalled(com.codeair.mhe.model.AgentKind.ANTIGRAVITY)) {
            onSignedInChanged(false, null)
            mutableState.value = mutableState.value.copy(
                status = AntigravityAuthStatus.ERROR,
                authorizationUrl = null,
                accountEmail = null,
                message = antigravityLoginFailureMessage("Install Antigravity CLI"),
            )
            return@withContext
        }
        mutableState.value = mutableState.value.copy(
            status = AntigravityAuthStatus.STARTING,
            authorizationUrl = null,
            accountEmail = null,
            message = "Starting Google sign-in…",
        )
        // Spawning can fail too; it must land in the same clean,
        // retryable error state instead of leaving STARTING stuck.
        val running = try {
            val runtime = installer.installedRuntime()
            val workspace = java.io.File(context.filesDir, "workspaces/antigravity-auth").apply { mkdirs() }
            installer.process(
                runtime.proot,
                runtime.rootfs,
                workspace,
                // SSH selects agy's official manual browser URL + one-time code flow.
                // NativeSpawn supplies a real PTY; PocketDev remains only the terminal.
                mapOf(
                    "SSH_CONNECTION" to "127.0.0.1 1 127.0.0.1 1",
                    "TERM" to "xterm-256color",
                    "NO_COLOR" to "1",
                ),
                listOf(RuntimeInstaller.AGY_GUEST_PATH),
                guestWorkspacePath = "/workspace/antigravity-auth",
                emulateHardLinks = false,
                outputFile = authOutput,
                pseudoTerminal = true,
                ptyRows = 40,
                ptyColumns = 120,
                extraBinds = installer.antigravityCredentialBinds(),
            )
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            failLogin(error.message)
            return@withContext
        }
        process = running
        val loginStartedAt = System.currentTimeMillis()
        val native = running as? NativeSpawnProcess
        if (native == null) {
            stopAuthProcess()
            failLogin(null)
            return@withContext
        }
        var offset = 0L
        val output = StringBuilder()
        var handshakeReplies = 0
        var lastHandshakeReplyLength = 0
        var loginMenuAdvanced = false
        var colorScreenCompleted = false
        var renderingScreenCompleted = false
        var privacyScreenCompleted = false
        var workspaceTrustCompleted = false
        try {
            while (running.isAlive || native.outputFile.length() > offset) {
                // A newer sign-in attempt replaced this one; stop
                // touching shared state.
                if (process !== running) break
                val phaseStartedAt = if (mutableState.value.status == AntigravityAuthStatus.COMPLETING) {
                    maxOf(loginStartedAt, codeSubmittedAtMillis)
                } else {
                    loginStartedAt
                }
                if (antigravityLoginTimedOut(phaseStartedAt, System.currentTimeMillis(), mutableState.value.status)) {
                    error("Google sign-in did not finish. Tap Reconnect to try again.")
                }
                val available = native.outputFile.length() - offset
                if (available <= 0) {
                    delay(80)
                    continue
                }
                val bytes = ByteArray(minOf(available, 16L * 1024).toInt())
                val count = RandomAccessFile(native.outputFile, "r").use { file ->
                    file.seek(offset)
                    file.read(bytes)
                }
                if (count <= 0) continue
                offset += count
                output.append(bytes.decodeToString(0, count))
                val clean = sanitizeTerminalOutput(output.toString()).takeLast(40_000)
                // Antigravity's renderer asks a real terminal for DEC mode and
                // Kitty keyboard-protocol status before it paints its UI, and it
                // may ask again on every new screen. NativeSpawn is pipe-backed,
                // so answer the standard queries ourselves; `script` forwards
                // this to agy's PTY unchanged.
                if (handshakeReplies < 5 &&
                    output.length - lastHandshakeReplyLength > 200 &&
                    output.substring(lastHandshakeReplyLength).contains("\u001B[?u")
                ) {
                    running.outputStream.write(TERMINAL_HANDSHAKE_REPLY.toByteArray())
                    running.outputStream.flush()
                    handshakeReplies++
                    lastHandshakeReplyLength = output.length
                }
                if (handshakeReplies > 0 &&
                    !loginMenuAdvanced &&
                    clean.contains("Select login method", true) &&
                    clean.contains("> 1. Google OAuth", true) &&
                    extractGoogleOAuthUrl(clean) == null
                ) {
                    // agy's TUI (Ink) runs the PTY in raw mode. In raw mode
                    // the kernel does not translate CR to LF, so we must send
                    // the byte Ink treats as the Enter key (0x0A) explicitly.
                    // A lone CR is mapped to the arrow-right key and only
                    // re-paints the menu, while a real terminal transmits
                    // CR LF on Enter, which Ink accepts even with raw input.
                    running.outputStream.write("\r\n".toByteArray())
                    running.outputStream.flush()
                    loginMenuAdvanced = true
                    if (mutableState.value.status == AntigravityAuthStatus.STARTING) {
                        mutableState.value = mutableState.value.copy(
                            message = "Google OAuth selected — waiting for the browser sign-in URL…",
                        )
                    }
                }
                val url = extractGoogleOAuthUrl(clean)
                if (url != null && mutableState.value.authorizationUrl == null) {
                    mutableState.value = mutableState.value.copy(
                        status = AntigravityAuthStatus.AWAITING_CODE,
                        authorizationUrl = url,
                        message = "Finish signing in with Google, then paste the one-time code.",
                    )
                }
                if (isSignedInScreen(clean)) {
                    val email = extractSignedInEmail(clean)
                    onSignedInChanged(true, email)
                    if (email != null) {
                        recordSignedInAccount(email)
                    }
                    mutableState.value = mutableState.value.copy(
                        status = AntigravityAuthStatus.SIGNED_IN,
                        message = email?.let { "Connected as $it" } ?: "Google account connected",
                        accountEmail = email,
                    )
                    // Leave the official CLI cleanly so it has a chance to flush
                    // its own credential/session state before PocketDev closes
                    // the temporary terminal. PocketDev never reads that state.
                    runCatching {
                        running.outputStream.write("/quit\r\n".toByteArray())
                        running.outputStream.flush()
                    }
                    repeat(20) {
                        if (!running.isAlive) return@repeat
                        delay(50)
                    }
                    if (running.isAlive) running.destroy()
                    break
                }
                if (!colorScreenCompleted && clean.contains("Choose your color scheme", true)) {
                    // Keep the official terminal color scheme selected by default.
                    running.outputStream.write("\r\n".toByteArray())
                    running.outputStream.flush()
                    colorScreenCompleted = true
                }
                if (!renderingScreenCompleted &&
                    clean.contains("no flickering (altscreen)", true) &&
                    clean.contains("Native Terminal experience (inline)", true)
                ) {
                    // Select inline rendering, which is the appropriate mode for
                    // PocketDev's captured PTY output.
                    running.outputStream.write("\u001B[B\r\n".toByteArray())
                    running.outputStream.flush()
                    renderingScreenCompleted = true
                }
                if (!privacyScreenCompleted &&
                    clean.contains("Terms of Service & Data Use", true) &&
                    clean.contains("help improve Antigravity CLI", true)
                ) {
                    // Optional interaction-data collection is selected by default.
                    // PocketDev uses the privacy-preserving choice: Space clears
                    // the checkbox, then two Tabs focus Done and Enter confirms.
                    val optOutAndFinish = if (clean.contains("[x] Yes", true)) {
                        " \t\t\r\n"
                    } else {
                        "\t\t\r\n"
                    }
                    running.outputStream.write(optOutAndFinish.toByteArray())
                    running.outputStream.flush()
                    privacyScreenCompleted = true
                    mutableState.value = mutableState.value.copy(
                        message = "Google connected — finishing private Antigravity setup…",
                    )
                }
                if (!workspaceTrustCompleted &&
                    clean.contains("Do you trust the contents of this project", true) &&
                    clean.contains("Yes, I trust this folder", true)
                ) {
                    // The authentication workspace is created and owned privately
                    // by PocketDev and contains no user project files.
                    running.outputStream.write("\r\n".toByteArray())
                    running.outputStream.flush()
                    workspaceTrustCompleted = true
                }
                if (clean.contains("authentication failed", true) || clean.contains("failed to exchange", true)) {
                    error("Google authentication failed. Start a new sign-in attempt.")
                }
            }
            // Issue 12: the process ending in ANY pre-sign-in phase is a
            // failure with a clean message, never a stuck progress bar.
            if (process === running &&
                antigravityLoginEndedWithoutSignIn(mutableState.value.status)
            ) {
                error("Sign-in closed early")
            }
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            if (process === running && mutableState.value.status != AntigravityAuthStatus.SIGNED_IN) {
                failLogin(error.message)
            }
        } finally {
            if (running.isAlive) running.destroy()
            runCatching { running.outputStream.close() }
            native.outputFile.delete() // OAuth terminal output is intentionally ephemeral.
            if (process === running) {
                process = null
                codeSubmitted = false
                codeSubmittedAtMillis = 0L
            }
        }
    }

    fun submitCode(code: String) {
        val value = code.trim()
        require(value.isNotBlank()) { "Paste the code from Google, then tap Submit." }
        val running = process ?: error("Tap Sign in to start again.")
        check(running.isAlive) { "Google session expired. Tap Sign in to connect again." }
        // agy's interactive editor runs the PTY in raw mode and treats CR+LF as
        // the Enter key. LF alone inserts/repaints a line without submitting it.
        running.outputStream.write((value + "\r\n").toByteArray())
        running.outputStream.flush()
        codeSubmitted = true
        codeSubmittedAtMillis = System.currentTimeMillis()
        mutableState.value = mutableState.value.copy(
            status = AntigravityAuthStatus.COMPLETING,
            message = "Completing Google sign-in…",
        )
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        val before = mutableState.value
        stopAuthProcess()
        clearAuthScratchFiles()
        // Keep accounts and email on screen while signing out; the old
        // fresh state emptied the account list mid-logout.
        mutableState.value = before.copy(
            status = AntigravityAuthStatus.STARTING,
            authorizationUrl = null,
            message = "Signing out…",
        )
        try {
            // Under Android PRoot agy deliberately uses this file instead of a
            // Linux Secret Service keyring. Deleting this exact app-private file
            // is the deterministic equivalent of agy's /logout; its contents are
            // never read, copied, or logged by PocketDev.
            //
            // "Sign out all" (the button's label) must delete EVERY stored
            // token, not just the active one (QA H25): the per-account token
            // copies + accounts_json used to survive, so activateAccount()
            // could sign any of them back in with zero auth after logout.
            // Any deletion failure aborts logout: a surviving token would
            // leave the user believing they are signed out when they are not.
            check(
                deleteAntigravityFiles(
                    antigravitySignOutAllTargets(officialCredentialFile(), accountsDir()),
                ),
            ) { "Sign-out failed. Tap Sign out to try again." }
            check(!hasOfficialCredential()) { "Sign-out failed. Tap Sign out to try again." }
            saveAccounts(emptyList())
            onSignedInChanged(false, null)
            mutableState.value = antigravitySignedOutState(before.autoRoundRobin)
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            mutableState.value = before.copy(
                status = if (before.accountEmail != null || hasOfficialCredential()) {
                    AntigravityAuthStatus.SIGNED_IN
                } else {
                    AntigravityAuthStatus.SIGNED_OUT
                },
                authorizationUrl = null,
                message = "Sign-out failed. Tap Sign out to try again.",
                accounts = getSavedAccounts(),
            )
            throw IllegalStateException("Sign-out failed. Tap Sign out to try again.")
        } finally {
            // Process was already stopped above; never kill a newer
            // sign-in the user may have started meanwhile.
            clearAuthScratchFiles()
        }
    }

    fun cancel() {
        stopAuthProcess()
        clearAuthScratchFiles()
        onSignedInChanged(false, null)
        mutableState.value = mutableState.value.copy(
            status = AntigravityAuthStatus.SIGNED_OUT,
            authorizationUrl = null,
            accountEmail = null,
            message = "Sign-in cancelled. Tap Sign in to try again.",
        )
    }

    fun invalidateSession(message: String) {
        // The provider rejected this credential: mark it so the
        // restore-on-reopen path does not resurrect a dead session.
        // Reconnect stays available in place from the error state.
        markCurrentAccountAuthExpired()
        onSignedInChanged(false, null)
        mutableState.value = mutableState.value.copy(
            status = AntigravityAuthStatus.ERROR,
            authorizationUrl = null,
            accountEmail = null,
            message = antigravityLoginFailureMessage(message),
        )
    }
}

internal fun extractGoogleOAuthUrl(output: String): String? {
    val compact = output.replace(Regex("[\\r\\n\\t ]+"), "")
    // agy's Ink renderer wraps the URL across terminal rows. Removing that
    // whitespace reconstructs it, but the next rendered labels may then become
    // adjacent to the URL. The PKCE `state` value is the final parameter emitted
    // by agy, so terminate at its base64url-safe value instead of consuming TUI
    // copy such as "Copy and paste the URL".
    GOOGLE_OAUTH_URL.find(compact)?.value
        ?.takeIf { "client_id=" in it && "code_challenge=" in it }
        ?.let { return it }
    // Fallback for post-menu screens that print the browser URL in a different
    // shape (wrapped lines, shortened query display). Only apply once the login
    // menu has left the screen so help text cannot produce a false positive.
    if (!output.contains("Select login method", true) &&
        (output.contains("browser", true) || output.contains("visit", true) ||
            output.contains("open", true) || output.contains("code", true) ||
            output.contains("paste", true))
    ) {
        val candidates = Regex("https://[^\\s\"']{20,}")
            .findAll(compact)
            .map { it.value.trimEnd { char -> char !in URL_CHARACTERS } }
            .filter { it.length >= 30 && "." in it }
            .toList()
        return candidates.firstOrNull { "google" in it } ?: candidates.firstOrNull()
    }
    return null
}

private fun isSignedInScreen(output: String): Boolean =
    output.contains("for shortcuts", true) ||
        (output.contains("Antigravity CLI", true) && output.contains("Google AI", true))

private fun extractSignedInEmail(output: String): String? =
    Regex("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", RegexOption.IGNORE_CASE)
        .findAll(output)
        .map { it.value }
        .firstOrNull { !it.endsWith(".apps.googleusercontent.com", ignoreCase = true) }

private val URL_CHARACTERS = ("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789" +
    "-._~:/?#[]@!$&'()*+,;=%").toSet()

private val GOOGLE_OAUTH_URL = Regex(
    "https://accounts\\.google\\.com/[^\\s\\\"'<>]*?[?&]state=[A-Za-z0-9._~-]+",
)

private const val TERMINAL_HANDSHAKE_REPLY = "\u001B[?2026;1\$y\u001B[?2027;1\$y\u001B[?1u\n"

private val AUTH_ANSI = Regex("\\u001B(?:\\][^\\u0007]*(?:\\u0007|\\u001B\\\\)|\\[[0-?]*[ -/]*[@-~]|[()][A-Z0-9])")
private fun sanitizeTerminalOutput(text: String): String = text
    .replace(AUTH_ANSI, "")
    .filter { it == '\n' || it == '\r' || it == '\t' || it.code >= 0x20 }

/**
 * QA H25: the full deletion set for "Sign out all" — the active official
 * credential file plus every per-account token folder under [accountsDir].
 * Only directories count as per-account entries (each holds one account's
 * `antigravity-oauth-token`); stray files in the dir are never deleted.
 * Extracted so the set is unit-tested once; [AntigravityAuthController]
 * needs Android Context and cannot run in a JVM unit test.
 */
internal fun antigravitySignOutAllTargets(officialCredential: File, accountsDir: File): List<File> {
    val targets = mutableListOf(officialCredential)
    accountsDir.listFiles()
        ?.filter { it.isDirectory }
        ?.sortedBy { it.name }
        ?.forEach { targets.add(it) }
    return targets
}
