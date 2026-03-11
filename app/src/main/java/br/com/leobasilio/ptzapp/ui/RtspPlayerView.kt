package br.com.leobasilio.ptzapp.ui

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import br.com.leobasilio.ptzapp.R

/**
 * Displays the live RTSP feed and translates drag gestures into PTZ velocity commands.
 *
 * The drag offset from the touch-down point is mapped linearly to a velocity in [-1, 1]:
 *   - Horizontal drag → pan (right = positive)
 *   - Vertical drag   → tilt (up = positive, i.e. screen-y is inverted)
 * A drag of [MAX_DRAG_DP] dp or more in any direction results in full speed (±1).
 */
@OptIn(UnstableApi::class)
@Composable
fun RtspPlayerView(
    rtspUrl: String?,
    onDrag: (pan: Float, tilt: Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }
    val maxDragPx = with(LocalDensity.current) { MAX_DRAG_DP.dp.toPx() }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    LaunchedEffect(rtspUrl) {
        player.stop()
        player.clearMediaItems()
        if (rtspUrl != null) {
            player.setMediaItem(MediaItem.fromUri(rtspUrl))
            player.prepare()
            player.play()
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(rtspUrl) {
                detectDragGestures(
                    onDragStart = { dragOffset = Offset.Zero },
                    onDrag = { change, amount ->
                        change.consume()
                        dragOffset += amount
                        val pan = (dragOffset.x / maxDragPx).coerceIn(-1f, 1f)
                        val tilt = (-dragOffset.y / maxDragPx).coerceIn(-1f, 1f)
                        onDrag(pan, tilt)
                    },
                    onDragEnd = {
                        dragOffset = Offset.Zero
                        onDragEnd()
                    },
                    onDragCancel = {
                        dragOffset = Offset.Zero
                        onDragEnd()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (rtspUrl != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                update = { view -> view.player = player },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = stringResource(R.string.hint_select_camera),
                color = Color.Gray,
            )
        }
    }
}

private const val MAX_DRAG_DP = 150f
