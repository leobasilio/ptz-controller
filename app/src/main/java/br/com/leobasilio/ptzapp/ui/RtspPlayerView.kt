package br.com.leobasilio.ptzapp.ui

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import br.com.leobasilio.ptzapp.R
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import kotlin.math.abs

/**
 * Displays the live RTSP feed and maps touch gestures to PTZ velocity commands:
 *
 *  - Single-finger drag → pan/tilt
 *      Offset from touch-down point maps linearly to velocity in [-1, 1].
 *      [MAX_DRAG_DP] dp from start = full speed.  Horizontal = pan, vertical = tilt.
 *
 *  - Two-finger pinch → zoom
 *      Scale change per event × [ZOOM_SENSITIVITY] = zoom velocity in [-1, 1].
 *      Spreading fingers = zoom in (+), pinching = zoom out (−).
 *
 *  Releasing all fingers sends a stop command.
 */
@Composable
fun RtspPlayerView(
    rtspUrl: String?,
    onPtzCommand: (pan: Float, tilt: Float, zoom: Float) -> Unit,
    onGestureEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val maxDragPx = with(LocalDensity.current) { MAX_DRAG_DP.dp.toPx() }

    val libVLC = remember {
        LibVLC(context, arrayListOf("--rtsp-tcp", "--network-caching=300"))
    }
    val mediaPlayer = remember { MediaPlayer(libVLC) }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer.stop()
            mediaPlayer.detachViews()
            mediaPlayer.release()
            libVLC.release()
        }
    }

    LaunchedEffect(rtspUrl) {
        mediaPlayer.stop()
        if (rtspUrl != null) {
            Log.d("RtspPlayerView", "Connecting to RTSP URL: $rtspUrl")
            val media = Media(libVLC, Uri.parse(rtspUrl))
            mediaPlayer.media = media
            media.release()
            mediaPlayer.play()
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(rtspUrl) {
                var dragOffset = Offset.Zero

                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    dragOffset = Offset.Zero

                    do {
                        val event = awaitPointerEvent()
                        val activePointers = event.changes.count { it.pressed }

                        when {
                            activePointers >= 2 -> {
                                // Pinch → zoom; reset accumulated drag so a
                                // subsequent single-finger move starts fresh.
                                val zoomFactor = event.calculateZoom()
                                val zoomVelocity = ((zoomFactor - 1f) * ZOOM_SENSITIVITY)
                                    .coerceIn(-1f, 1f)
                                if (abs(zoomVelocity) > 0.02f) {
                                    onPtzCommand(0f, 0f, zoomVelocity)
                                }
                                dragOffset = Offset.Zero
                            }

                            activePointers == 1 -> {
                                // Single finger → pan/tilt
                                dragOffset += event.calculatePan()
                                val pan = (dragOffset.x / maxDragPx).coerceIn(-1f, 1f)
                                val tilt = (-dragOffset.y / maxDragPx).coerceIn(-1f, 1f)
                                onPtzCommand(pan, tilt, 0f)
                            }
                        }

                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })

                    dragOffset = Offset.Zero
                    onGestureEnd()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (rtspUrl != null) {
            AndroidView(
                factory = { ctx ->
                    VLCVideoLayout(ctx).also { layout ->
                        mediaPlayer.attachViews(layout, null, false, false)
                    }
                },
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

// A drag of this many dp from the touch-down point = full pan/tilt speed (1.0)
private const val MAX_DRAG_DP = 150f

// Pinch scale-factor change × this = zoom velocity; 0.07 change → ~1.0 velocity
private const val ZOOM_SENSITIVITY = 15f
