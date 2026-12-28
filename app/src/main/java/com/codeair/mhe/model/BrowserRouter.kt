package com.codeair.mhe.model

import java.net.URI

enum class BrowserEngine { BLOOD, CHROMIX }

enum class BrowserReadFormat { MARKDOWN, TEXT, LINKS, TABLES, JSON, SCREENSHOT, INTERACTIVE }

data class BrowserTask(
    val url: String,
    val format: BrowserReadFormat = BrowserReadFormat.MARKDOWN,
    val needsLogin: Boolean = false,
    val liveTab: Boolean = false,
    val payment: Boolean = false,
    val video: Boolean = false,
    val heavyApp: Boolean = false,
)

data class SiteMemoryEntry(val bloodOk: Boolean, val recordedAtMs: Long)

const val SITE_MEMORY_TTL_MS = 7L * 24 * 60 * 60 * 1000

private val SENSITIVE_PATH = Regex(
    "(^|/)(login|signin|sign-in|signup|sign-up|checkout|payment|pay|billing|account|auth|oauth|password|reset-password)(/|$)",
)

fun browserHost(url: String): String =
    runCatching { URI(url).host?.lowercase().orEmpty() }.getOrDefault("")

fun isSensitiveBrowserUrl(url: String): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return true
    if (uri.scheme !in listOf("http", "https")) return true
    if (!uri.userInfo.isNullOrBlank()) return true
    return SENSITIVE_PATH.containsMatchIn(uri.path.orEmpty().lowercase())
}

/**
 * Smart browser router. Blood Browser is only for public page reading.
 * Login, live tab, payment, video and heavy apps always use Chromix.
 * A remembered Blood failure sends the site straight to Chromix until
 * the memory expires, so a site is never retried in a loop.
 */
fun decideBrowser(
    task: BrowserTask,
    memory: Map<String, SiteMemoryEntry> = emptyMap(),
    nowMs: Long = System.currentTimeMillis(),
): BrowserEngine {
    if (task.needsLogin || task.liveTab || task.payment || task.video || task.heavyApp) {
        return BrowserEngine.CHROMIX
    }
    if (task.format == BrowserReadFormat.INTERACTIVE) return BrowserEngine.CHROMIX
    if (isSensitiveBrowserUrl(task.url)) return BrowserEngine.CHROMIX
    val remembered = memory[browserHost(task.url)]
    if (remembered != null && !remembered.bloodOk && nowMs - remembered.recordedAtMs < SITE_MEMORY_TTL_MS) {
        return BrowserEngine.CHROMIX
    }
    return BrowserEngine.BLOOD
}

/** One fallback only: Blood failure goes to Chromix, never back to Blood. */
fun browserFallback(engine: BrowserEngine): BrowserEngine? =
    if (engine == BrowserEngine.BLOOD) BrowserEngine.CHROMIX else null

fun recordSiteResult(
    memory: Map<String, SiteMemoryEntry>,
    url: String,
    bloodOk: Boolean,
    nowMs: Long = System.currentTimeMillis(),
): Map<String, SiteMemoryEntry> {
    val host = browserHost(url)
    if (host.isBlank()) return memory
    return memory.filterValues { nowMs - it.recordedAtMs < SITE_MEMORY_TTL_MS } +
        (host to SiteMemoryEntry(bloodOk, nowMs))
}
