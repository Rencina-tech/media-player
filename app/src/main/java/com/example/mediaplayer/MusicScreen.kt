package com.example.mediaplayer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MusicScreen(player: ExoPlayer, songs: List<MediaEntry>, onInfo: (MediaEntry) -> Unit) {
    var current by remember { mutableIntStateOf(player.currentMediaItemIndex) }
    var playing by remember { mutableStateOf(player.isPlaying) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var seeking by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(player.playbackParameters.speed) }
    var keepPitch by remember { mutableStateOf(player.playbackParameters.pitch == 1f) }
    var speedDialog by remember { mutableStateOf(false) }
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
        Box(Modifier.weight(1f)) {
            if (songs.isEmpty()) {
                EmptyState("Tidak ada lagu ditemukan")
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                    itemsIndexed(songs) { i, song ->
                        val active = started && i == current
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(
                                    onClick = {
                                        if (player.mediaItemCount != songs.size) {
                                            player.setMediaItems(songs.map { MediaItem.fromUri(it.uri) })
                                            player.prepare()
                                        }
                                        player.seekTo(i, 0)
                                        player.play()
                                        current = i
                                    },
                                    onLongClick = { onInfo(song) }
                                )
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) MaterialTheme.colorScheme.primary else Palette.Raised),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (active && playing) Icons.Rounded.PlayArrow else Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                song.title,
                                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                formatTime(song.durationMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp)) {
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
                    valueRange = 0f..maxOf(dur, 1L).toFloat(),
                    colors = appSliderColors()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(pos), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatTime(dur), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        Pill(fmtSpeed(speed), selected = speed != 1f) { speedDialog = true }
                    }
                    IconButton(onClick = { player.seekToPreviousMediaItem() }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Sebelumnya")
                    }
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable {
                                if (started) { if (playing) player.pause() else player.play() }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "Jeda" else "Putar",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    IconButton(onClick = { player.seekToNextMediaItem() }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Berikutnya")
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        IconButton(onClick = {
                            if (started && current in songs.indices) onInfo(songs[current])
                        }) {
                            Icon(Icons.Rounded.Info, contentDescription = "Info file")
                        }
                    }
                }
            }
        }
    }

    if (speedDialog) {
        SpeedDialog(
            speed = speed,
            keepPitch = keepPitch,
            onSpeed = {
                speed = it
                player.setPlaybackParameters(PlaybackParameters(it, if (keepPitch) 1f else it))
            },
            onKeepPitch = {
                keepPitch = it
                player.setPlaybackParameters(PlaybackParameters(speed, if (it) 1f else speed))
            },
            onDismiss = { speedDialog = false }
        )
    }
}
