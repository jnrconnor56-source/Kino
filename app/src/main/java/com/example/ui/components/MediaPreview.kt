package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import kotlinx.coroutines.delay

fun buildKinoColorMatrix(
    filterName: String = "Original",
    brightness: Float = 0f,
    contrast: Float = 1f,
    saturation: Float = 1f,
): ColorMatrix {
    val sat = when (filterName) {
        "Noir" -> 0f
        "Vivid" -> saturation * 1.45f
        "Cinema" -> saturation * 0.85f
        "Warm" -> saturation * 1.15f
        "Cool" -> saturation * 1.10f
        else -> saturation
    }
    val matrix = ColorMatrix().apply { setToSaturation(sat) }
    val c = when (filterName) {
        "Noir" -> contrast * 1.25f
        "Cinema" -> contrast * 1.12f
        else -> contrast
    }
    val b = brightness * 65f + when (filterName) {
        "Noir" -> -12f
        else -> 0f
    }
    val rBoost = if (filterName == "Warm") 18f else if (filterName == "Cool") -8f else 0f
    val bBoost = if (filterName == "Cool") 22f else if (filterName == "Warm") -10f else 0f
    val adjust = ColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, b + rBoost,
            0f, c, 0f, 0f, b,
            0f, 0f, c, 0f, b + bBoost,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    matrix.timesAssign(adjust)
    return matrix
}

/**
 * Shared Media3 ExoPlayer surface used across the Home Feed, Full-Screen Profile Video Viewer,
 * and Video Editor preview.
 */
@OptIn(UnstableApi::class)
@Composable
fun KinoMediaSurface(
    mediaUrl: String,
    mediaType: String,
    isPlaying: Boolean,
    muted: Boolean,
    thumbnailUrl: String = "",
    filterName: String = "Original",
    brightness: Float = 0f,
    contrast: Float = 1f,
    saturation: Float = 1f,
    rotationDeg: Float = 0f,
    onProgressChanged: ((Float) -> Unit)? = null,
    onBufferingChanged: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colorMatrix = remember(filterName, brightness, contrast, saturation) {
        buildKinoColorMatrix(filterName, brightness, contrast, saturation)
    }
    val colorFilter = remember(colorMatrix) { ColorFilter.colorMatrix(colorMatrix) }
    val canPlayVideo = mediaType == "VIDEO" && mediaUrl.isNotBlank() &&
        (mediaUrl.startsWith("http") || mediaUrl.startsWith("content://") || mediaUrl.startsWith("file://"))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0A0B10), Color(0xFF151824), Color(0xFF0A0B10)),
                ),
            ),
    ) {
        when {
            canPlayVideo -> {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                var isBuffering by remember(mediaUrl) { mutableStateOf(true) }
                var hasFirstFrame by remember(mediaUrl) { mutableStateOf(false) }
                var playbackError by remember(mediaUrl) { mutableStateOf<String?>(null) }
                var retryToken by remember(mediaUrl) { mutableIntStateOf(0) }
                val isLocalUri = mediaUrl.startsWith("content://") || mediaUrl.startsWith("file://")

                val exoPlayer = remember(context) {
                    ExoPlayer.Builder(context).build().apply {
                        repeatMode = Player.REPEAT_MODE_ONE
                    }
                }

                LaunchedEffect(mediaUrl, retryToken) {
                    playbackError = null
                    hasFirstFrame = false
                    isBuffering = true
                    exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(mediaUrl)))
                    exoPlayer.prepare()
                }

                LaunchedEffect(isPlaying, muted) {
                    exoPlayer.volume = if (muted) 0f else 1f
                    exoPlayer.playWhenReady = isPlaying
                }

                LaunchedEffect(exoPlayer, isPlaying, playbackError, onProgressChanged) {
                    if (onProgressChanged == null || !isPlaying || playbackError != null) return@LaunchedEffect
                    while (true) {
                        val dur = exoPlayer.duration
                        val pos = exoPlayer.currentPosition
                        if (dur > 0L) {
                            onProgressChanged((pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
                        }
                        delay(160L)
                    }
                }

                DisposableEffect(exoPlayer, lifecycleOwner) {
                    val listener = object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            val buffering = playbackState == Player.STATE_BUFFERING
                            isBuffering = buffering
                            onBufferingChanged?.invoke(buffering)
                        }

                        override fun onRenderedFirstFrame() {
                            hasFirstFrame = true
                            isBuffering = false
                            onBufferingChanged?.invoke(false)
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            isBuffering = false
                            onBufferingChanged?.invoke(false)
                            playbackError = formatPlaybackError(error, isLocalUri)
                        }
                    }
                    val lifecycleObserver = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                            Lifecycle.Event.ON_RESUME -> if (isPlaying) exoPlayer.play()
                            else -> Unit
                        }
                    }
                    exoPlayer.addListener(listener)
                    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                        exoPlayer.removeListener(listener)
                        exoPlayer.release()
                    }
                }

                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = rotationDeg },
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            player = exoPlayer
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) {
                            view.player = exoPlayer
                        }
                    },
                )

                // Show thumbnail poster until the first video frame renders to avoid black flashes.
                if (!hasFirstFrame && thumbnailUrl.isNotBlank() && playbackError == null) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                    )
                }

                if (isBuffering && playbackError == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = KinoCoral,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }

                if (playbackError != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xCC0A0B10))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = KinoCoral,
                                modifier = Modifier.size(38.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = playbackError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                            if (!isLocalUri) {
                                Spacer(Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = { retryToken += 1 },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier.testTag("video_retry_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }
            }
            mediaUrl.isNotBlank() -> {
                AsyncImage(
                    model = mediaUrl,
                    contentDescription = "KINO post media",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = rotationDeg },
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = R.drawable.img_splash_bg),
                    contentDescription = "KINO visual backdrop",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    KinoCoral.copy(alpha = 0.22f),
                                    KinoCyan.copy(alpha = 0.08f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
            }
        }
    }
}

/**
 * Lightweight thumbnail renderer for profile grids. Uses Coil cached images/posters only
 * so scrolling grids never stream full video files.
 */
@Composable
fun KinoVideoThumbnail(
    thumbnailUrl: String,
    mediaUrl: String,
    mediaType: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val displayUrl = when {
        thumbnailUrl.isNotBlank() -> thumbnailUrl
        mediaType == "IMAGE" && mediaUrl.isNotBlank() -> mediaUrl
        else -> ""
    }

    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF171B28), Color(0xFF231826), Color(0xFF10131C)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (displayUrl.isNotBlank()) {
            AsyncImage(
                model = displayUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = if (mediaType == "VIDEO") Icons.Rounded.PlayArrow else Icons.Rounded.Videocam,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@OptIn(UnstableApi::class)
private fun formatPlaybackError(error: PlaybackException, isLocalUri: Boolean): String {
    if (isLocalUri) {
        return "This older post used a temporary device video link that is no longer accessible. Delete it and re-upload using Cloudinary."
    }
    val httpCode = generateSequence<Throwable>(error) { it.cause }
        .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
        .firstOrNull()
        ?.responseCode
    return when {
        httpCode == 404 || httpCode == 410 ->
            "Cloud video file was not found (HTTP $httpCode). It may have been deleted or never finished uploading."
        httpCode == 401 || httpCode == 403 ->
            "Access to this video was denied (HTTP $httpCode). Check your Cloudinary delivery settings."
        httpCode != null ->
            "Server returned an error while loading this video (HTTP $httpCode). Tap Retry to try again."
        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
            "Couldn't stream video. Check your connection and tap Retry."
        error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ->
            "This video format isn't supported on this device."
        else ->
            "Video unavailable (${error.errorCodeName}). Tap Retry to try again."
    }
}
