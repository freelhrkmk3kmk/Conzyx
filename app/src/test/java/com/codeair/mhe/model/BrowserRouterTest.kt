package com.codeair.mhe.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BrowserRouterTest {
    @Test fun loginGoesToChromix() {
        assertEquals(BrowserEngine.CHROMIX, decideBrowser(BrowserTask("https://example.com", needsLogin = true)))
        assertEquals(BrowserEngine.CHROMIX, decideBrowser(BrowserTask("https://example.com/login")))
        assertEquals(BrowserEngine.CHROMIX, decideBrowser(BrowserTask("https://example.com/checkout")))
        assertEquals(BrowserEngine.CHROMIX, decideBrowser(BrowserTask("https://example.com", liveTab = true)))
        assertEquals(BrowserEngine.CHROMIX, decideBrowser(BrowserTask("https://example.com", payment = true)))
        assertEquals(BrowserEngine.CHROMIX, decideBrowser(BrowserTask("https://example.com", video = true)))
    }

    @Test fun publicTextGoesToBlood() {
        assertEquals(BrowserEngine.BLOOD, decideBrowser(BrowserTask("https://example.com/docs")))
        assertEquals(
            BrowserEngine.BLOOD,
            decideBrowser(BrowserTask("https://example.com", format = BrowserReadFormat.LINKS)),
        )
        assertEquals(
            BrowserEngine.BLOOD,
            decideBrowser(BrowserTask("https://example.com", format = BrowserReadFormat.SCREENSHOT)),
        )
    }

    @Test fun bloodFailureFallsBackOnce() {
        assertEquals(BrowserEngine.CHROMIX, browserFallback(BrowserEngine.BLOOD))
        assertNull(browserFallback(BrowserEngine.CHROMIX))
    }

    @Test fun rememberedFailureGoesStraightToChromix() {
        val now = 1_000_000L
        val memory = recordSiteResult(emptyMap(), "https://example.com/page", bloodOk = false, nowMs = now)
        assertEquals(
            BrowserEngine.CHROMIX,
            decideBrowser(BrowserTask("https://example.com/other"), memory, nowMs = now + 1000),
        )
        // After expiry Blood gets one fresh chance.
        assertEquals(
            BrowserEngine.BLOOD,
            decideBrowser(BrowserTask("https://example.com/other"), memory, nowMs = now + SITE_MEMORY_TTL_MS + 1),
        )
    }
}
