package com.codeair.mhe.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.runtime.downloadProgressInfo
import com.codeair.mhe.runtime.downloadProgressLine
import com.codeair.mhe.ui.theme.PocketOrange

/**
 * Real download progress for every download and install screen: a
 * determinate bar driven by actual bytes plus percent, downloaded
 * size, total size, speed and time left. A spinner alone is never
 * the progress. Before the first byte arrives the bar sits at the
 * real stage fraction with the stage message.
 */
@Composable
fun DownloadProgressCard(
    message: String,
    fraction: Float,
    downloadedBytes: Long?,
    totalBytes: Long?,
    bytesPerSecond: Long?,
    modifier: Modifier = Modifier,
) {
    val info = downloadedBytes?.let { downloadProgressInfo(it, totalBytes, bytesPerSecond) }
    // While bytes are flowing, the bar follows the download itself.
    val barFraction = info?.fraction ?: fraction.coerceIn(0f, 1f)
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                message,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${(barFraction * 100f).toInt().coerceIn(0, 100)}%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = PocketOrange,
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { barFraction },
            modifier = Modifier.fillMaxWidth().height(7.dp),
            color = PocketOrange,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        info?.let {
            Spacer(Modifier.height(6.dp))
            Text(
                downloadProgressLine(it),
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DownloadProgressCardPreview() {
    MaterialTheme {
        DownloadProgressCard(
            message = "Downloading GitHub CLI 2.100.0",
            fraction = 0.45f,
            downloadedBytes = 12_900_000L,
            totalBytes = 28_600_000L,
            bytesPerSecond = 1_450_000L,
        )
    }
}
