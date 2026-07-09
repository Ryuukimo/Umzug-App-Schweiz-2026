package com.ryuukimo.swipeclean.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.ryuukimo.swipeclean.data.MediaItem

private var sharedLoader: ImageLoader? = null

/** Ein ImageLoader für die ganze App, der auch Video-Vorschaubilder dekodieren kann. */
fun mediaImageLoader(context: Context): ImageLoader =
    sharedLoader ?: ImageLoader.Builder(context.applicationContext)
        .components { add(VideoFrameDecoder.Factory()) }
        .crossfade(true)
        .build()
        .also { sharedLoader = it }

@Composable
fun MediaImage(
    item: MediaItem,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val context = LocalContext.current
    val loader = remember { mediaImageLoader(context) }
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(item.uri)
            .build(),
        imageLoader = loader,
        contentDescription = item.displayName,
        contentScale = contentScale,
        modifier = modifier,
    )
}
