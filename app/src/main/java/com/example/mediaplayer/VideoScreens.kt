package com.example.mediaplayer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.effect.Contrast
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoGrid(
    videos: List<MediaEntry>,
    imageLoader: ImageLoader,
    onOpen: (MediaEntry) -> Unit,
    onInfo: (MediaEntry) -> Unit
) {
    if (videos.isEmpty()) {
        EmptyState("Tidak ada video ditemukan")
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(videos) { v ->
            Column(Modifier.combinedClickable(onClick = { onOpen(v) }, onLongClick = { onInfo(v) })) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Palette.Raised)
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
                            .padding(6.dp)
                            .background(Palette.Scrim, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(v.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                val meta = listOfNotNull(
                    if (v.height > 0) "${minOf(v.width, v.height)}p" else null,
                    formatSize(v.sizeBytes)
                ).joinToString(" · ")
                Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun VideoPlayerScreen(entry: MediaEntry, musicPlayer: ExoPlayer, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val player = remember {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(MediaItem.fromUri(entry.uri))
            prepare()
            playWhenReady = true
        }
    }

    var controls by remember { mutableStateOf(true) }
    var tick by remember { mutableIntStateOf(0) }
    var panel by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var showInfo by remember { mutableStateOf(false) }

    var playing by remember { mutableStateOf(true) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var seeking by remember { mutableStateOf(false) }

    var speed by remember { mutableFloatStateOf(1f) }
    var keepPitch by remember { mutableStateOf(true) }
    var fpsLimit by remember { mutableIntStateOf(0) }   // 0 = sesuai video
    var resLimit by remember { mutableIntStateOf(0) }   // sisi terpendek, 0 = sesuai video
    var srcFps by remember { mutableFloatStateOf(0f) }
    var srcW by remember { mutableIntStateOf(0) }
    var srcH by remember { mutableIntStateOf(0) }

    var enhance by remember { mutableStateOf(true) }
    var sharpen by remember { mutableFloatStateOf(0.4f) }    // 0 .. 1.5
    var contrast by remember { mutableFloatStateOf(0.08f) }  // -1 .. 1
    var saturation by remember { mutableFloatStateOf(0.1f) } // -1 .. 1

    // Baca info sumber (FPS & ukuran asli) dari format yang masuk ke decoder
    DisposableEffect(player) {
        fun readSource() {
            val f = player.videoFormat ?: return
            val rotated = f.rotationDegrees % 180 != 0
            val w = if (rotated) f.height else f.width
            val h = if (rotated) f.width else f.height
            if (w > 0 && h > 0) { srcW = w; srcH = h }
            if (f.frameRate > 0f) srcFps = f.frameRate
        }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onTracksChanged(tracks: Tracks) { readSource() }
            override fun onPlaybackStateChanged(playbackState: Int) {
                dur = player.duration.coerceAtLeast(0)
                readSource()
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // FPS & resolusi dulu, baru penjernih (supaya penjernih bekerja di ukuran yang sudah kecil)
    LaunchedEffect(fpsLimit, resLimit, srcW, srcH, enhance, sharpen, contrast, saturation) {
        val list = mutableListOf<Effect>()
        if (fpsLimit > 0) {
            list += FrameDropEffect.createDefaultFrameDropEffect(fpsLimit.toFloat())
        }
        if (resLimit > 0 && srcW > 0 && srcH > 0 && resLimit < minOf(srcW, srcH)) {
            val scale = resLimit.toFloat() / minOf(srcW, srcH)
            val w = ((srcW * scale).roundToInt() / 2) * 2
            val h = ((srcH * scale).roundToInt() / 2) * 2
            list += Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT)
        }
        if (enhance) {
            list += SharpenEffect(sharpen)
            list += Contrast(contrast)
            list += HslAdjustment.Builder().adjustSaturation(saturation * 100f).build()
        }
        player.setVideoEffects(list)
    }

    LaunchedEffect(speed, keepPitch) {
        player.setPlaybackParameters(PlaybackParameters(speed, if (keepPitch) 1f else speed))
    }

    LaunchedEffect(player) {
        while (true) {
            if (!seeking) {
                pos = player.currentPosition
                dur = player.duration.coerceAtLeast(0)
            }
            delay(250)
        }
    }

    // Sembunyikan kontrol otomatis saat sedang diputar
    LaunchedEffect(controls, playing, panel, seeking, tick) {
        if (controls && playing && !panel && !seeking) {
            delay(3500)
            controls = false
        }
    }

    LaunchedEffect(Unit) { musicPlayer.pause() }

    // Layar penuh: sembunyikan bar sistem selama video dibuka
    DisposableEffect(Unit) {
        val act = ctx.findActivity()
        val win = act?.window
        val ctl = win?.let { WindowCompat.getInsetsController(it, it.decorView) }
        ctl?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        ctl?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            ctl?.show(WindowInsetsCompat.Type.systemBars())
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            player.release()
        }
    }

    BackHandler {
        if (panel) panel = false else onClose()
    }

    fun seekBy(deltaMs: Long) {
        var t = (player.currentPosition + deltaMs).coerceAtLeast(0L)
        if (player.duration > 0) t = minOf(t, player.duration)
        player.seekTo(t)
        tick++
    }

    val shortEdge = if (srcW > 0 && srcH > 0) minOf(srcW, srcH) else 0
    val fpsOptions = listOf(60, 50, 45, 40, 30, 24, 20, 15).filter { srcFps <= 0f || it < srcFps - 0.5f }
    val resOptions = listOf(1080, 720, 540, 480, 360, 240).filter { shortEdge == 0 || it < shortEdge }
    val maxPos = maxOf(dur, 1L).toFloat()

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { c ->
                PlayerView(c).apply {
                    this.player = player
                    useController = false
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Lapisan gestur: ketuk = tampil/sembunyi kontrol, ketuk dua kali = maju/mundur 10 detik
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (panel) panel = false else { controls = !controls; tick++ }
                        },
                        onDoubleTap = { o ->
                            if (o.x < size.width / 2f) seekBy(-10_000) else seekBy(10_000)
                        }
                    )
                }
        )

        AnimatedVisibility(
            visible = controls,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Palette.Scrim)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                }
                Text(
                    entry.title,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showInfo = true }) {
                    Icon(Icons.Rounded.Info, contentDescription = "Info file", tint = Color.White)
                }
                IconButton(onClick = { panel = !panel; tick++ }) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Pengaturan", tint = Color.White)
                }
            }
        }

        AnimatedVisibility(
            visible = controls,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Palette.Scrim)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(formatTime(pos), color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = pos.toFloat().coerceIn(0f, maxPos),
                        onValueChange = { pos = it.toLong(); seeking = true; tick++ },
                        onValueChangeFinished = { player.seekTo(pos); seeking = false },
                        valueRange = 0f..maxPos,
                        colors = appSliderColors(),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    Text(formatTime(dur), color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        IconButton(onClick = {
                            ctx.findActivity()?.requestedOrientation =
                                if (landscape) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                else ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        }) {
                            Icon(Icons.Rounded.ScreenRotation, contentDescription = "Putar layar", tint = Color.White)
                        }
                    }
                    IconButton(onClick = { seekBy(-10_000) }) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Mundur 10 detik", tint = Color.White)
                    }
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable {
                                if (player.isPlaying) player.pause() else {
                                    if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
                                    player.play()
                                }
                                tick++
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "Jeda" else "Putar",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = { seekBy(10_000) }) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Maju 10 detik", tint = Color.White)
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        Pill(fmtSpeed(speed), selected = speed != 1f) { tab = 0; panel = true }
                    }
                }
            }
        }

        if (panel) {
            val panelModifier = if (landscape) {
                Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(340.dp)
            } else {
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = 420.dp)
            }
            Surface(
                modifier = panelModifier.pointerInput(Unit) { detectTapGestures { } },
                shape = if (landscape) RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                else RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Pill("Kecepatan", tab == 0) { tab = 0 }
                            Pill("Tampilan", tab == 1) { tab = 1 }
                            Pill("Penjernih", tab == 2) { tab = 2 }
                        }
                        IconButton(onClick = { panel = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                        }
                    }
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 8.dp)) {
                        when (tab) {
                            0 -> SpeedControl(
                                speed = speed,
                                keepPitch = keepPitch,
                                onSpeed = { speed = it },
                                onKeepPitch = { keepPitch = it }
                            )
                            1 -> {
                                SectionLabel("Batas FPS", if (srcFps > 0f) "video asli ${fmtFps(srcFps)}" else null)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Pill("Asli", fpsLimit == 0) { fpsLimit = 0 }
                                    fpsOptions.forEach { f -> Pill("$f", fpsLimit == f) { fpsLimit = f } }
                                }
                                SectionLabel("Resolusi tampilan", if (srcH > 0) "video asli ${shortEdge}p" else null)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Pill("Asli", resLimit == 0) { resLimit = 0 }
                                    resOptions.forEach { r -> Pill("${r}p", resLimit == r) { resLimit = r } }
                                }
                                Text(
                                    "Frame dibuang dan gambar diperkecil sebelum digambar, jadi beban GPU lebih ringan. Gambar tetap penuh di layar tapi lebih lembut.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 14.dp)
                                )
                            }
                            else -> {
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Penjernih aktif", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = enhance, onCheckedChange = { enhance = it })
                                }
                                LabeledSlider("Ketajaman", "%.2f".format(sharpen), sharpen, 0f..1.5f) { sharpen = it }
                                LabeledSlider("Kontras", "%.2f".format(contrast), contrast, -0.5f..0.5f) { contrast = it }
                                LabeledSlider("Warna", "%.2f".format(saturation), saturation, -0.5f..0.5f) { saturation = it }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInfo) FileInfoDialog(entry) { showInfo = false }
}
