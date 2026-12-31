package com.codeair.mhe.runtime

import java.util.Locale

/**
 * Real download progress, shared by every download and install screen
 * (GitHub CLI, setup, tools, agents, app update): percent, downloaded
 * size, total size, speed and time left, all from actual bytes. When
 * the total size is unknown, no percent or time left is invented.
 */
data class DownloadProgressInfo(
    val downloadedBytes: Long,
    val totalBytes: Long?,
    val bytesPerSecond: Long?,
    val fraction: Float?,
    val percent: Int?,
    val etaSeconds: Long?,
)

fun downloadProgressInfo(
    downloadedBytes: Long,
    totalBytes: Long?,
    bytesPerSecond: Long?,
): DownloadProgressInfo {
    val downloaded = downloadedBytes.coerceAtLeast(0L)
    val total = totalBytes?.takeIf { it > 0L }
    val speed = bytesPerSecond?.takeIf { it > 0L }
    val fraction = total?.let { (downloaded.toFloat() / it).coerceIn(0f, 1f) }
    val eta = if (total != null && speed != null && downloaded < total) {
        ((total - downloaded) + speed - 1L) / speed
    } else if (total != null && downloaded >= total) {
        0L
    } else {
        null
    }
    return DownloadProgressInfo(
        downloadedBytes = downloaded,
        totalBytes = total,
        bytesPerSecond = speed,
        fraction = fraction,
        percent = fraction?.let { (it * 100f).toInt().coerceIn(0, 100) },
        etaSeconds = eta,
    )
}

fun formatDownloadSize(bytes: Long): String {
    val value = bytes.coerceAtLeast(0L)
    return when {
        value >= 1_073_741_824L -> "%.2f GB".format(Locale.US, value / 1_073_741_824.0)
        value >= 1_048_576L -> "%.1f MB".format(Locale.US, value / 1_048_576.0)
        value >= 1_024L -> "%.1f KB".format(Locale.US, value / 1_024.0)
        else -> "$value B"
    }
}

fun formatDownloadEta(etaSeconds: Long): String {
    val seconds = etaSeconds.coerceAtLeast(0L)
    return when {
        seconds >= 3_600L -> "${seconds / 3_600L}h ${(seconds % 3_600L) / 60L}m"
        seconds >= 60L -> "${seconds / 60L}m ${seconds % 60L}s"
        else -> "${seconds}s"
    }
}

/** One compact line: "45% · 12.3 MB / 27.0 MB · 1.2 MB/s · 12s left". */
fun downloadProgressLine(info: DownloadProgressInfo): String = buildString {
    info.percent?.let { append("$it% · ") }
    append(formatDownloadSize(info.downloadedBytes))
    info.totalBytes?.let { append(" / ${formatDownloadSize(it)}") }
    info.bytesPerSecond?.let { append(" · ${formatDownloadSize(it)}/s") }
    info.etaSeconds?.takeIf { it > 0L }?.let { append(" · ${formatDownloadEta(it)} left") }
}

/**
 * Samples downloaded bytes over time into a real speed. A byte count
 * going backwards (a new file or a restarted download) resets the
 * sample instead of reporting a negative or fake speed.
 */
class DownloadSpeedTracker {
    private var sampleBytes = 0L
    private var sampleAtMillis = 0L
    private var speed: Long? = null

    fun sample(downloadedBytes: Long, nowMillis: Long): Long? {
        if (sampleAtMillis == 0L || downloadedBytes < sampleBytes) {
            sampleBytes = downloadedBytes
            sampleAtMillis = nowMillis
            speed = null
            return speed
        }
        val elapsed = nowMillis - sampleAtMillis
        if (elapsed >= 500L) {
            speed = ((downloadedBytes - sampleBytes).coerceAtLeast(0L) * 1_000L / elapsed)
                .takeIf { it > 0L }
            sampleBytes = downloadedBytes
            sampleAtMillis = nowMillis
        }
        return speed
    }

    fun reset() {
        sampleBytes = 0L
        sampleAtMillis = 0L
        speed = null
    }
}

/**
 * A stopped or failed download always shows a short, clean English
 * message with a retry. Raw errors, HTTP dumps and paths never reach
 * the screen.
 */
fun downloadFailureMessage(raw: String?, what: String = "Download"): String {
    val value = raw.orEmpty().lowercase()
    return when {
        "cancel" in value -> "Đã dừng tải. Nhấn Thử lại để bắt đầu lại."
        "timeout" in value || "timed out" in value ->
            "Tải xuống chậm (quá thời gian chờ). Vui lòng đợi hoặc nhấn Thử lại."
        "unknownhost" in value || "unable to resolve" in value || "network" in value ||
            "connection" in value || "offline" in value || "unreachable" in value ->
            "Lỗi mạng khi tải. Kiểm tra Wi-Fi/4G rồi nhấn Thử lại."
        "sha-256" in value || "checksum" in value || "verification" in value ||
            "incomplete" in value || "corrupt" in value ->
            "Tệp tải về bị thiếu hoặc hỏng (sai SHA-256). Nhấn Thử lại để tải lại."
        "no space" in value || "storage" in value ->
            "Không đủ dung lượng bộ nhớ. Giải phóng dung lượng rồi nhấn Thử lại."
        "http " in value ->
            "Tải thất bại (${raw?.trim()?.take(80)}). Nhấn Thử lại."
        else -> "Tải thất bại. Nhấn Thử lại."
    }
}

/**
 * A failed install start always shows one short, clean English message.
 * Raw gateway reasons (ABSOLUTE_ESCAPE, file paths, exception names)
 * stay in the audit log and never reach the screen (Issue 9).
 */
fun installFailureMessage(raw: String?): String {
    val value = raw.orEmpty().lowercase()
    return when {
        "no space" in value || "storage" in value ->
            "Install could not start. Free up storage, then tap Install update again."
        "permission" in value || "unknown apps" in value ->
            "Install could not start. Allow installs for Conzyx, then tap Install update again."
        else -> "Install could not start. Tap Install update to try again."
    }
}

/**
 * Resume offset for an interrupted download: only a 206 Partial
 * Content reply honours the Range request, so only then do the bytes
 * already on disk count. A 200 reply restarts the file from zero.
 */
fun downloadResumeOffset(partialBytes: Long, responseCode: Int): Long =
    if (responseCode == 206 && partialBytes > 0L) partialBytes else 0L

/** Total size including the resumed prefix; -1 when the server hides it. */
fun downloadTotalBytes(contentLength: Long, resumeOffset: Long): Long =
    if (contentLength >= 0L) contentLength + resumeOffset else -1L

/**
 * A slow download never dies on a fixed clock. It retries while it is
 * making progress, and only gives up after several attempts in a row
 * brought no new byte at all (a truly dead connection).
 */
fun downloadFailuresAfterAttempt(failuresWithoutProgress: Int, madeProgress: Boolean): Int =
    if (madeProgress) 0 else failuresWithoutProgress + 1

fun downloadShouldRetry(failuresWithoutProgress: Int, totalAttempts: Int): Boolean =
    failuresWithoutProgress < 5 && totalAttempts < 20
