package com.example.mediaplayer

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MediaType { AUDIO, VIDEO, IMAGE }

data class MediaEntry(
    val uri: Uri,
    val title: String,
    val fileName: String,
    val durationMs: Long,
    val type: MediaType,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val mime: String,
    val width: Int,
    val height: Int,
    val path: String
)

object MediaRepo {
    fun load(ctx: Context, type: MediaType): List<MediaEntry> {
        val collection: Uri = when (type) {
            MediaType.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            MediaType.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            MediaType.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val durationColumn = if (type == MediaType.AUDIO) MediaStore.Audio.Media.DURATION else MediaStore.Video.Media.DURATION

        val projection = mutableListOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DATA
        )
        if (type != MediaType.AUDIO) {
            projection += MediaStore.MediaColumns.WIDTH
            projection += MediaStore.MediaColumns.HEIGHT
        }
        if (type != MediaType.IMAGE) projection += durationColumn

        val selection = if (type == MediaType.AUDIO) "${MediaStore.Audio.Media.IS_MUSIC} != 0" else null
        val order = if (type == MediaType.AUDIO) {
            "${MediaStore.MediaColumns.DISPLAY_NAME} COLLATE NOCASE ASC"
        } else {
            "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        }

        val result = mutableListOf<MediaEntry>()
        ctx.contentResolver.query(collection, projection.toTypedArray(), selection, null, order)?.use { c ->
            fun idx(name: String) = c.getColumnIndex(name)
            fun long(name: String): Long { val i = idx(name); return if (i >= 0 && !c.isNull(i)) c.getLong(i) else 0L }
            fun str(name: String): String { val i = idx(name); return if (i >= 0) (c.getString(i) ?: "") else "" }

            while (c.moveToNext()) {
                val id = long(MediaStore.MediaColumns._ID)
                val fileName = str(MediaStore.MediaColumns.DISPLAY_NAME).ifBlank { "Tanpa judul" }
                result += MediaEntry(
                    uri = ContentUris.withAppendedId(collection, id),
                    title = fileName.substringBeforeLast('.'),
                    fileName = fileName,
                    durationMs = if (type == MediaType.IMAGE) 0L else long(durationColumn),
                    type = type,
                    sizeBytes = long(MediaStore.MediaColumns.SIZE),
                    dateAddedSec = long(MediaStore.MediaColumns.DATE_ADDED),
                    mime = str(MediaStore.MediaColumns.MIME_TYPE),
                    width = long(MediaStore.MediaColumns.WIDTH).toInt(),
                    height = long(MediaStore.MediaColumns.HEIGHT).toInt(),
                    path = str(MediaStore.MediaColumns.DATA)
                )
            }
        }
        return result
    }
}

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var v = bytes.toDouble()
    var i = -1
    do {
        v /= 1024.0
        i++
    } while (v >= 1024.0 && i < units.lastIndex)
    return String.format(Locale.US, "%.1f %s", v, units[i])
}

fun formatDate(sec: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")).format(Date(sec * 1000))
