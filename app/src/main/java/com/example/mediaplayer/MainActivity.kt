package com.example.mediaplayer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.exoplayer.ExoPlayer
import coil.ImageLoader
import coil.decode.VideoFrameDecoder

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { App() }
            }
        }
    }
}

private fun requiredPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= 33) {
        arrayOf(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_IMAGES
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

private fun hasPermissions(ctx: Context) = requiredPermissions().all {
    ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED
}

sealed interface Overlay {
    data class Video(val entry: MediaEntry) : Overlay
    data class Photo(val items: List<MediaEntry>, val index: Int) : Overlay
}

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(hasPermissions(ctx)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted = hasPermissions(ctx) }

    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(requiredPermissions())
    }

    if (!granted) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Izin akses media diperlukan")
                Button(onClick = { launcher.launch(requiredPermissions()) }) { Text("Beri izin") }
            }
        }
        return
    }

    val musicPlayer = remember { ExoPlayer.Builder(ctx).build() }
    DisposableEffect(Unit) { onDispose { musicPlayer.release() } }

    // Thumbnail video + foto
    val imageLoader = remember {
        ImageLoader.Builder(ctx).components { add(VideoFrameDecoder.Factory()) }.build()
    }

    val songs = remember { MediaRepo.load(ctx, MediaType.AUDIO) }
    val videos = remember { MediaRepo.load(ctx, MediaType.VIDEO) }
    val photos = remember { MediaRepo.load(ctx, MediaType.IMAGE) }

    var tab by remember { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    var infoEntry by remember { mutableStateOf<MediaEntry?>(null) }

    when (val o = overlay) {
        is Overlay.Video -> VideoPlayerScreen(
            entry = o.entry,
            musicPlayer = musicPlayer,
            onClose = { overlay = null }
        )
        is Overlay.Photo -> PhotoViewer(
            items = o.items,
            startIndex = o.index,
            onClose = { overlay = null }
        )
        null -> Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    val items = listOf(
                        Triple(Icons.Rounded.MusicNote, "Musik", 0),
                        Triple(Icons.Rounded.Movie, "Video", 1),
                        Triple(Icons.Rounded.Image, "Foto", 2)
                    )
                    items.forEach { (icon, label, i) ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                when (tab) {
                    0 -> Header("Musik", "${songs.size} lagu")
                    1 -> Header("Video", "${videos.size} video")
                    else -> Header("Foto", "${photos.size} foto")
                }
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        0 -> MusicScreen(musicPlayer, songs) { infoEntry = it }
                        1 -> VideoGrid(
                            videos, imageLoader,
                            onOpen = { overlay = Overlay.Video(it) },
                            onInfo = { infoEntry = it }
                        )
                        else -> PhotoGrid(
                            photos, imageLoader,
                            onOpen = { i -> overlay = Overlay.Photo(photos, i) },
                            onInfo = { infoEntry = it }
                        )
                    }
                }
            }
        }
    }

    infoEntry?.let { FileInfoDialog(it) { infoEntry = null } }
}
