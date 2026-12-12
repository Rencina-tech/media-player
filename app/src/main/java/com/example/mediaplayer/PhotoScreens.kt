package com.example.mediaplayer

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.ImageLoader
import coil.compose.AsyncImage
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView

@Composable
fun PhotoGrid(photos: List<MediaEntry>, imageLoader: ImageLoader, onOpen: (Int) -> Unit) {
    if (photos.isEmpty()) {
        Text("Tidak ada foto ditemukan", modifier = Modifier.padding(16.dp))
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(110.dp),
        contentPadding = PaddingValues(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        itemsIndexed(photos) { i, p ->
            AsyncImage(
                model = p.uri,
                imageLoader = imageLoader,
                contentDescription = p.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .aspectRatio(1f)
                    .background(Color.DarkGray)
                    .clickable { onOpen(i) }
            )
        }
    }
}

private fun enhanceFilter(contrast: Float, saturation: Float): ColorMatrixColorFilter {
    val cm = ColorMatrix().apply { setSaturation(saturation) }
    val t = (-0.5f * contrast + 0.5f) * 255f
    cm.postConcat(
        ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, t,
                0f, contrast, 0f, 0f, t,
                0f, 0f, contrast, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    return ColorMatrixColorFilter(cm)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoViewer(items: List<MediaEntry>, startIndex: Int, onClose: () -> Unit) {
    val pager = rememberPagerState(initialPage = startIndex) { items.size }
    var enhance by remember { mutableStateOf(false) }
    var panelOpen by remember { mutableStateOf(false) }
    var contrast by remember { mutableFloatStateOf(1.1f) }
    var saturation by remember { mutableFloatStateOf(1.1f) }

    BackHandler(onBack = onClose)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            val item = items[page]
            AndroidView(
                factory = { ctx ->
                    SubsamplingScaleImageView(ctx).apply {
                        maxScale = 12f
                        setDoubleTapZoomScale(3f)
                        // Tampilkan resolusi asli tanpa dikecilkan; dimuat per tile saat di-zoom
                        setMinimumTileDpi(160)
                    }
                },
                update = { v ->
                    if (v.tag != item.uri) {
                        v.tag = item.uri
                        v.setImage(ImageSource.uri(item.uri))
                    }
                    if (enhance) {
                        v.setLayerType(
                            View.LAYER_TYPE_HARDWARE,
                            Paint().apply { colorFilter = enhanceFilter(contrast, saturation) }
                        )
                    } else {
                        v.setLayerType(View.LAYER_TYPE_NONE, null)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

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
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp)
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
                    Text("Kontras", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.8f..1.5f)
                    Text("Warna", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0.5f..1.8f)
                }
            }
        }
    }
}
