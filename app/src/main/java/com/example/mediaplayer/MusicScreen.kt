package com.example.mediaplayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

@Composable
fun MusicScreen(player: ExoPlayer, songs: List<MediaEntry>) {
    var current by remember { mutableIntStateOf(player.currentMediaItemIndex) }
    var playing by remember { mutableStateOf(player.isPlaying) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var seeking by remember { mutableStateOf(false) }
    val started = player.mediaItemCount > 0

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                current = player.currentMediaItemIndex
                dur = player.duration.coerceAtLeast(0)
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                dur = player.duration.coerceAtLeast(0)
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player) {
        while (true) {
            if (!seeking) {
                pos = player.currentPosition
                dur = player.duration.coerceAtLeast(0)
            }
            delay(500)
        }
    }

    Column {
        if (songs.isEmpty()) {
            Text("Tidak ada lagu ditemukan", modifier = Modifier.padding(16.dp))
        }
        LazyColumn(modifier = Modifier.weight(1f)) {
            itemsIndexed(songs) { i, song ->
                val active = started && i == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (player.mediaItemCount != songs.size) {
                                player.setMediaItems(songs.map { MediaItem.fromUri(it.uri) })
                                player.prepare()
                            }
                            player.seekTo(i, 0)
                            player.play()
                            current = i
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        song.title,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Text(formatTime(song.durationMs), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    if (started && current in songs.indices) songs[current].title else "Pilih lagu",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = pos.toFloat().coerceIn(0f, maxOf(dur, 1L).toFloat()),
                    onValueChange = { pos = it.toLong(); seeking = true },
                    onValueChangeFinished = { player.seekTo(pos); seeking = false },
                    valueRange = 0f..maxOf(dur, 1L).toFloat()
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatTime(pos), style = MaterialTheme.typography.bodySmall)
                    Row {
                        TextButton(onClick = { player.seekToPreviousMediaItem() }) { Text("⏮") }
                        TextButton(onClick = {
                            if (!started) return@TextButton
                            if (playing) player.pause() else player.play()
                        }) { Text(if (playing) "⏸" else "▶") }
                        TextButton(onClick = { player.seekToNextMediaItem() }) { Text("⏭") }
                    }
                    Text(formatTime(dur), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
