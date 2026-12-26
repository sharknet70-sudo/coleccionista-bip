package cl.coleccionistabip.app.ui

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import cl.coleccionistabip.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val DISSOLVE_EASING = CubicBezierEasing(0.45f, 0.05f, 0.55f, 0.95f)

private fun applyCenterCrop(view: TextureView, videoWidth: Int, videoHeight: Int) {
    if (videoWidth <= 0 || videoHeight <= 0 || view.width <= 0 || view.height <= 0) return
    val viewW = view.width.toFloat()
    val viewH = view.height.toFloat()
    val scale = maxOf(viewW / videoWidth.toFloat(), viewH / videoHeight.toFloat())
    val scaledW = videoWidth * scale
    val scaledH = videoHeight * scale
    val dx = (viewW - scaledW) / 2f
    val dy = (viewH - scaledH) / 2f
    val matrix = Matrix()
    matrix.setScale(scaledW / viewW, scaledH / viewH)
    matrix.postTranslate(dx, dy)
    view.setTransform(matrix)
}

@Composable
fun SplashIntroOverlay(
    ready: Boolean,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val currentOnFinish by rememberUpdatedState(onFinish)

    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }
    var triggerExit by remember { mutableStateOf(false) }
    var videoPlaying by remember { mutableStateOf(false) }
    val playerHolder = remember { arrayOfNulls<MediaPlayer>(1) }
    val surfaceHolder = remember { arrayOfNulls<Surface>(1) }

    // Wait for playback to begin, then trigger smooth 2.2s dissolve over the tail of the 6.5s video
    LaunchedEffect(ready, videoPlaying) {
        if (!ready) return@LaunchedEffect
        if (videoPlaying) {
            delay(4650L)
            triggerExit = true
        } else {
            // Safety fallback if video decoder fails on an older device
            delay(2500L)
            if (!videoPlaying) triggerExit = true
        }
    }

    LaunchedEffect(triggerExit) {
        if (!triggerExit) return@LaunchedEffect
        launch {
            exitScale.animateTo(1.03f, animationSpec = tween(2200, easing = DISSOLVE_EASING))
        }
        exitAlpha.animateTo(0f, animationSpec = tween(2200, easing = DISSOLVE_EASING))
        currentOnFinish()
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                playerHolder[0]?.stop()
            } catch (_: Exception) {
            }
            try {
                playerHolder[0]?.release()
            } catch (_: Exception) {
            }
            playerHolder[0] = null
            try {
                surfaceHolder[0]?.release()
            } catch (_: Exception) {
            }
            surfaceHolder[0] = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(Color(0xFF0A1628))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = { currentOnFinish() }
            )
    ) {
        // TextureView (unlike SurfaceView/VideoView) supports silky Compose alpha fade-out
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        private var vW = 720
                        private var vH = 1280

                        override fun onSurfaceTextureAvailable(
                            st: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            try {
                                val surface = Surface(st)
                                surfaceHolder[0] = surface
                                val uri = Uri.parse("android.resource://${ctx.packageName}/${R.raw.intro_bip}")
                                val mp = MediaPlayer()
                                playerHolder[0] = mp
                                mp.setSurface(surface)
                                mp.setVolume(0f, 0f)
                                mp.setDataSource(ctx, uri)
                                mp.setOnVideoSizeChangedListener { _, w, h ->
                                    vW = w
                                    vH = h
                                    post { applyCenterCrop(this@apply, vW, vH) }
                                }
                                mp.setOnPreparedListener { player ->
                                    vW = player.videoWidth
                                    vH = player.videoHeight
                                    post { applyCenterCrop(this@apply, vW, vH) }
                                    player.start()
                                    videoPlaying = true
                                }
                                mp.setOnCompletionListener {
                                    triggerExit = true
                                }
                                mp.setOnErrorListener { _, _, _ ->
                                    triggerExit = true
                                    true
                                }
                                mp.prepareAsync()
                            } catch (_: Exception) {
                                triggerExit = true
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            st: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            applyCenterCrop(this@apply, vW, vH)
                        }

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            try {
                                playerHolder[0]?.release()
                            } catch (_: Exception) {
                            }
                            playerHolder[0] = null
                            try {
                                surfaceHolder[0]?.release()
                            } catch (_: Exception) {
                            }
                            surfaceHolder[0] = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            }
        )

        Text(
            text = "Toca para omitir",
            color = Color(0xB3FFFFFF),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
        )
    }
}
