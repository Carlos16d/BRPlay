package com.example.mynative.brplay.player

import android.content.Context
import android.content.ContextWrapper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.LifecycleOwner
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

private tailrec fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
}

/**
 * Native hardware-accelerated YouTube player powered by android-youtube-player (12.1.1).
 * Renders directly at 100% opacity inside Compose AndroidView — never uses hidden alpha=0f
 * WebView layers that freeze video frames while audio keeps playing.
 */
@Composable
fun NativeYouTubePlayer(
    videoId: String,
    muted: Boolean,
    paused: Boolean,
    loop: Boolean = true,
    onError: () -> Unit = {},
    onPlayerReady: (YouTubePlayer) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var activePlayer by remember(videoId) { mutableStateOf<YouTubePlayer?>(null) }
    var lifecycleOwner by remember { mutableStateOf<LifecycleOwner?>(null) }

    val latestMuted by rememberUpdatedState(muted)
    val latestPaused by rememberUpdatedState(paused)
    val latestLoop by rememberUpdatedState(loop)
    val latestOnError by rememberUpdatedState(onError)
    val latestOnReady by rememberUpdatedState(onPlayerReady)

    LaunchedEffect(activePlayer, muted) {
        val p = activePlayer ?: return@LaunchedEffect
        if (muted) p.mute() else p.unMute()
    }

    LaunchedEffect(activePlayer, paused) {
        val p = activePlayer ?: return@LaunchedEffect
        if (paused) p.pause() else p.play()
    }

    key(videoId) {
        AndroidView(
        factory = { ctx ->
            val owner = ctx.findLifecycleOwner()
            lifecycleOwner = owner
            YouTubePlayerView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                enableAutomaticInitialization = false
                owner?.lifecycle?.addObserver(this)

                val options = IFramePlayerOptions.Builder()
                    .controls(0)
                    .rel(0)
                    .ivLoadPolicy(3)
                    .ccLoadPolicy(0)
                    .modestBranding(1)
                    .fullscreen(0)
                    .autoplay(1)
                    .mute(if (latestMuted) 1 else 0)
                    .origin("https://www.youtube.com")
                    .build()

                initialize(
                    object : AbstractYouTubePlayerListener() {
                        override fun onReady(youTubePlayer: YouTubePlayer) {
                            activePlayer = youTubePlayer
                            if (latestMuted) youTubePlayer.mute() else youTubePlayer.unMute()
                            if (latestPaused) {
                                youTubePlayer.cueVideo(videoId, 0f)
                            } else {
                                youTubePlayer.loadVideo(videoId, 0f)
                            }
                            latestOnReady(youTubePlayer)
                        }

                        override fun onStateChange(
                            youTubePlayer: YouTubePlayer,
                            state: PlayerConstants.PlayerState,
                        ) {
                            if (state == PlayerConstants.PlayerState.ENDED && latestLoop && !latestPaused) {
                                youTubePlayer.seekTo(0f)
                                youTubePlayer.play()
                            }
                        }

                        override fun onError(
                            youTubePlayer: YouTubePlayer,
                            error: PlayerConstants.PlayerError,
                        ) {
                            latestOnError()
                        }
                    },
                    true,
                    options,
                )
            }
        },
        modifier = modifier,
        onRelease = { v ->
            activePlayer = null
            lifecycleOwner?.lifecycle?.removeObserver(v)
            runCatching { v.release() }
        },
    )
    }
}
