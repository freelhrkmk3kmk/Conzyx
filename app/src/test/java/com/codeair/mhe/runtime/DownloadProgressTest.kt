package com.codeair.mhe.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every download screen shows real progress: percent rises with the
 * actual bytes, sizes are exact, speed and time left come from the
 * transfer, and a failure shows a clean English retry message.
 */
class DownloadProgressTest {

    private val total = 28_600_000L

    @Test
    fun `percent rises with downloaded bytes`() {
        val percents = listOf(0L, total / 4, total / 2, total * 3 / 4, total)
            .map { downloadProgressInfo(it, total, 1_000_000L).percent!! }
        assertEquals(listOf(0, 25, 50, 75, 100), percents)
        assertTrue(percents.zipWithNext().all { (a, b) -> b > a })
    }

    @Test
    fun `fraction and eta come from real bytes and speed`() {
        val info = downloadProgressInfo(total / 2, total, 1_430_000L)
        assertEquals(0.5f, info.fraction!!, 0.001f)
        // Half of 28.6 MB left at 1.43 MB/s is 10 seconds.
        assertEquals(10L, info.etaSeconds)
        assertEquals(0L, downloadProgressInfo(total, total, 1_430_000L).etaSeconds)
    }

    @Test
    fun `sizes format exactly`() {
        assertEquals("512 B", formatDownloadSize(512L))
        assertEquals("1.5 KB", formatDownloadSize(1_536L))
        assertEquals("12.3 MB", formatDownloadSize(12_900_000L))
        assertEquals("27.3 MB", formatDownloadSize(total))
        assertEquals("1.50 GB", formatDownloadSize(1_610_612_736L))
        assertEquals("0 B", formatDownloadSize(-5L))
    }

    @Test
    fun `progress line shows percent size speed and time left`() {
        val line = downloadProgressLine(
            downloadProgressInfo(12_900_000L, total, 1_450_000L),
        )
        assertEquals("45% · 12.3 MB / 27.3 MB · 1.4 MB/s · 11s left", line)
    }

    @Test
    fun `unknown total invents no percent or eta`() {
        val info = downloadProgressInfo(5_000_000L, null, 1_000_000L)
        assertNull(info.percent)
        assertNull(info.fraction)
        assertNull(info.etaSeconds)
        assertEquals("4.8 MB · 976.6 KB/s", downloadProgressLine(info))
        // A zero or negative total is unknown, not a real size.
        assertNull(downloadProgressInfo(5L, 0L, null).percent)
        assertNull(downloadProgressInfo(5L, -1L, null).percent)
    }

    @Test
    fun `speed tracker measures real transfer and resets on restart`() {
        val tracker = DownloadSpeedTracker()
        assertNull(tracker.sample(0L, 1_000L))
        // 2 MB in one second.
        assertEquals(2_000_000L, tracker.sample(2_000_000L, 2_000L))
        // Bytes going backwards means a new file: no fake speed.
        assertNull(tracker.sample(100L, 3_000L))
        assertEquals(1_000_000L, tracker.sample(1_000_100L, 4_000L))
    }

    @Test
    fun `eta formats minutes and hours`() {
        assertEquals("45s", formatDownloadEta(45L))
        assertEquals("2m 5s", formatDownloadEta(125L))
        assertEquals("1h 2m", formatDownloadEta(3_720L))
    }

    @Test
    fun `failure message is clean english with retry`() {
        val raw = "java.net.UnknownHostException: Unable to resolve host " +
            "\"github.com\": No address associated with hostname"
        val message = downloadFailureMessage(raw, "Download")
        assertEquals("Download failed. Check internet, then tap Try again.", message)
        assertFalse(message.contains("UnknownHost"))
        assertFalse(message.contains("github.com"))

        assertEquals(
            "Download file was incomplete. Tap Try again to download it again.",
            downloadFailureMessage("Environment package SHA-256 verification failed"),
        )
        assertEquals(
            "Update stopped. Tap Try again to restart.",
            downloadFailureMessage("Job was cancelled", "Update"),
        )
        assertEquals(
            "Download failed. Tap Try again.",
            downloadFailureMessage(null),
        )
    }

    @Test
    fun `slow download shows the clean slow message never the raw timeout`() {
        val message = downloadFailureMessage("Timed out waiting for 60000 ms", "GitHub sign-in")
        assertEquals("Download is slow. Please wait or try again.", message)
        assertFalse(message.contains("60000"))
        assertFalse(message.contains("Timed out"))
    }

    @Test
    fun `interrupted download resumes from the partial byte`() {
        // 206 Partial Content honours the Range request: keep the prefix.
        assertEquals(12_000_000L, downloadResumeOffset(12_000_000L, 206))
        assertEquals(total, downloadTotalBytes(total - 12_000_000L, 12_000_000L))
        // A 200 reply ignores Range: restart that file from zero.
        assertEquals(0L, downloadResumeOffset(12_000_000L, 200))
        assertEquals(0L, downloadResumeOffset(0L, 206))
        assertEquals(-1L, downloadTotalBytes(-1L, 12_000_000L))
    }

    @Test
    fun `slow download keeps retrying while it makes progress`() {
        var failures = 0
        // Ten slow attempts, each bringing new bytes: never gives up
        // on a clock, the failure count keeps resetting.
        repeat(10) { attempt ->
            failures = downloadFailuresAfterAttempt(failures, madeProgress = true)
            assertEquals(0, failures)
            assertTrue(downloadShouldRetry(failures, attempt + 1))
        }
        // Only a dead connection (no new byte, again and again) stops.
        repeat(4) { failures = downloadFailuresAfterAttempt(failures, madeProgress = false) }
        assertTrue(downloadShouldRetry(failures, 14))
        failures = downloadFailuresAfterAttempt(failures, madeProgress = false)
        assertFalse(downloadShouldRetry(failures, 15))
    }

    @Test
    fun `issue 9 install failure message never shows raw gateway error`() {
        val raw = "Path rejected ABSOLUTE_ESCAPE: /storage/emulated/0/Android/data/" +
            "com.codeair.mhe/files/updates/mobile-harness-offline.apk is outside the workspace"
        val message = installFailureMessage(raw)
        assertFalse(message.contains("ABSOLUTE_ESCAPE"))
        assertFalse(message.contains("/storage"))
        assertFalse(message.contains("Path rejected"))
        assertTrue(message.contains("Install update"))
        assertFalse(installFailureMessage(null).contains("null"))
    }
}
