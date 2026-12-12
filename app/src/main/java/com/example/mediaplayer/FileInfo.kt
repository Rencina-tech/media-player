package com.example.mediaplayer

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private fun prettyCodec(mime: String): String = when (mime.substringAfter('/').lowercase()) {
    "avc" -> "H.264 (AVC)"
    "hevc" -> "H.265 (HEVC)"
    "av01" -> "AV1"
    "x-vnd.on2.vp9" -> "VP9"
    "x-vnd.on2.vp8" -> "VP8"
    "mp4a-latm" -> "AAC"
    "mpeg" -> "MP3"
    "opus" -> "Opus"
    "vorbis" -> "Vorbis"
    "flac" -> "FLAC"
    "ac3" -> "AC-3"
    "eac3" -> "E-AC-3"
    "raw" -> "PCM"
    else -> mime.substringAfter('/')
}

private fun MediaFormat.intOrNull(key: String): Int? =
    if (containsKey(key)) runCatching { getInteger(key) }.getOrNull() else null

private fun MediaFormat.floatOrNull(key: String): Float? {
    if (!containsKey(key)) return null
    return runCatching { getFloat(key) }.getOrNull()
        ?: runCatching { getInteger(key).toFloat() }.getOrNull()
}

private fun formatBitrate(bps: Long): String =
    if (bps >= 1_000_000) String.format(Locale.US, "%.2f Mbps", bps / 1_000_000.0)
    else String.format(Locale.US, "%d kbps", bps / 1000)

suspend fun loadInfo(ctx: Context, e: MediaEntry): List<Pair<String, String>> = withContext(Dispatchers.IO) {
    val rows = mutableListOf<Pair<String, String>>()
    rows += "Nama" to e.fileName
    if (e.path.contains('/')) rows += "Lokasi" to e.path.substringBeforeLast('/')
    rows += "Ukuran" to "${formatSize(e.sizeBytes)} (${e.sizeBytes} byte)"
    if (e.mime.isNotBlank()) rows += "Tipe" to e.mime
    if (e.dateAddedSec > 0) rows += "Ditambahkan" to formatDate(e.dateAddedSec)
    if (e.type != MediaType.IMAGE && e.durationMs > 0) rows += "Durasi" to formatTime(e.durationMs)
    if (e.width > 0 && e.height > 0) rows += "Resolusi" to "${e.width} × ${e.height}"
    if (e.type == MediaType.IMAGE && e.width > 0 && e.height > 0) {
        rows += "Megapiksel" to String.format(Locale.US, "%.1f MP", e.width.toLong() * e.height / 1_000_000.0)
    }

    if (e.type != MediaType.IMAGE) {
        if (e.durationMs > 0 && e.sizeBytes > 0) {
            rows += "Bitrate rata-rata" to formatBitrate(e.sizeBytes * 8 * 1000 / e.durationMs)
        }
        val ex = MediaExtractor()
        try {
            ex.setDataSource(ctx, e.uri, null)
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    rows += "Codec video" to prettyCodec(mime)
                    f.floatOrNull(MediaFormat.KEY_FRAME_RATE)?.let { rows += "FPS" to fmtFps(it) }
                    f.intOrNull(MediaFormat.KEY_BIT_RATE)?.let { rows += "Bitrate video" to formatBitrate(it.toLong()) }
                } else if (mime.startsWith("audio/")) {
                    rows += "Codec audio" to prettyCodec(mime)
                    f.intOrNull(MediaFormat.KEY_SAMPLE_RATE)?.let { rows += "Sample rate" to "$it Hz" }
                    f.intOrNull(MediaFormat.KEY_CHANNEL_COUNT)?.let {
                        rows += "Kanal" to when (it) { 1 -> "Mono"; 2 -> "Stereo"; else -> "$it kanal" }
                    }
                    f.intOrNull(MediaFormat.KEY_BIT_RATE)?.let { rows += "Bitrate audio" to formatBitrate(it.toLong()) }
                }
            }
        } catch (_: Exception) {
        } finally {
            ex.release()
        }
    }
    rows
}

@Composable
fun FileInfoDialog(entry: MediaEntry, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var rows by remember(entry) { mutableStateOf<List<Pair<String, String>>?>(null) }
    LaunchedEffect(entry) { rows = loadInfo(ctx, entry) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } },
        title = { Text("Info file", style = MaterialTheme.typography.titleMedium) },
        text = {
            val list = rows
            if (list == null) {
                Text("Membaca…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                SelectionContainer {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        list.forEachIndexed { i, (k, v) ->
                            if (i > 0) Spacer(Modifier.height(10.dp))
                            Text(k, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(v, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 1.dp))
                        }
                    }
                }
            }
        }
    )
}
