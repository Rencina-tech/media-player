package com.example.mediaplayer

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

enum class MediaType { AUDIO, VIDEO, IMAGE }

data class MediaEntry(val uri: Uri, val title: String, val durationMs: Long)

object MediaRepo {
    fun load(ctx: Context, type: MediaType): List<MediaEntry> {
        val collection: Uri = when (type) {
            MediaType.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            MediaType.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            MediaType.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val projection = when (type) {
            MediaType.AUDIO -> arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.Audio.Media.DURATION
            )
            MediaType.VIDEO -> arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION
            )
            MediaType.IMAGE -> arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME
            )
        }
        val selection = if (type == MediaType.AUDIO) "${MediaStore.Audio.Media.IS_MUSIC} != 0" else null
        val order = if (type == MediaType.AUDIO) {
            "${MediaStore.MediaColumns.DISPLAY_NAME} COLLATE NOCASE ASC"
        } else {
            "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        }

        val result = mutableListOf<MediaEntry>()
        ctx.contentResolver.query(collection, projection, selection, null, order)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val durCol = if (type == MediaType.IMAGE) -1 else c.getColumnIndexOrThrow(projection[2])
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val name = (c.getString(nameCol) ?: "Tanpa judul").substringBeforeLast('.')
                val dur = if (durCol >= 0) c.getLong(durCol) else 0L
                result += MediaEntry(ContentUris.withAppendedId(collection, id), name, dur)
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
