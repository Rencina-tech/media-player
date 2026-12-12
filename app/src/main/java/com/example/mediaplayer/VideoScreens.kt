package com.example.mediaplayer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Effect
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage

@Composable
fun VideoGrid(videos: List<MediaEntry>, imageLoader: ImageLoader, onOpen: (MediaEntry) -> Unit) {
    if (videos.isEmpty()) {
        Text("Tidak ada video ditemukan", modifier = Modifier.padding(16.dp))
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(videos) { v ->
            Box(
                Modifier
                    .aspectRatio(16f / 9f)
                    .background(Color.DarkGray)
                    .clickable { onOpen(v) }
            ) {
                AsyncImage(
                    model = v.uri,
                    imageLoader = imageLoader,
                    contentDescription = v.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Text(
                    formatTime(v.durationMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(Color(0x99000000))
                        .padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
fun VideoPlayerScreen(entry: MediaEntry, musicPlayer: ExoPlayer, onClose: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val player = remember {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(MediaItem.fromUri(entry.uri))
            prepare()
            playWhenReady = true
        }
    }

    var enhance by remember { mutableStateOf(true) }
    var panelOpen by remember { mutableStateOf(false) }
    var sharpen by remember { mutableFloatStateOf(0.4f) }    // 0 .. 1.5
    var contrast by remember { mutableFloatStateOf(0.08f) }  // -1 .. 1
    var saturation by remember { mutableFloatStateOf(0.1f) } // -1 .. 1 (dikali 100 untuk HSL)

    // Terapkan efek tiap pengaturan berubah (frame rate asli video tetap dipertahankan)
    LaunchedEffect(enhance, sharpen, contrast, saturation) {
        val effects: List<Effect> = if (enhance) {
            listOf(
                SharpenEffect(sharpen),
                Contrast(contrast),
                HslAdjustment.Builder().adjustSaturation(saturation * 100f).build()
            )
        } else emptyList()
        player.setVideoEffects(effects)
    }

    LaunchedEffect(Unit) { musicPlayer.pause() }
    DisposableEffect(Unit) { onDispose { player.release() } }
    BackHandler(onBack = onClose)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { c ->
                PlayerView(c).apply {
                    this.player = player
                    useController = true
                    setShowNextButton(false)
                    setShowPreviousButton(false)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onClose) { Text("← Kembali", color = Color.White) }
            TextButton(onClick = { panelOpen = !panelOpen }) {
                Text(if (enhance) "✨ Penjernih" else "Penjernih", color = Color.White)
            }
        }

        if (panelOpen) {
            Surface(
                color = Color(0xCC000000),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 56.dp, end = 8.dp)
                    .width(260.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Aktif", color = Color.White)
                        Switch(checked = enhance, onCheckedChange = { enhance = it })
                    }
                    Text("Ketajaman", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(value = sharpen, onValueChange = { sharpen = it }, valueRange = 0f..1.5f)
                    Text("Kontras", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(value = contrast, onValueChange = { contrast = it }, valueRange = -0.5f..0.5f)
                    Text("Warna", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(value = saturation, onValueChange = { saturation = it }, valueRange = -0.5f..0.5f)
                    Text(
                        entry.title,
                        color = Color.LightGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
