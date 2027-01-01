package com.example.mynative.brplay.player

import android.annotation.SuppressLint
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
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

private fun View.findInnerWebView(): WebView? {
    if (this is WebView) return this
    if (this is ViewGroup) {
        for (i in 0 until childCount) {
            getChildAt(i)?.findInnerWebView()?.let { return it }
        }
    }
    return null
}

/**
 * Native YouTube player powered by android-youtube-player 12.1.2.
 *
 * Key fixes vs 12.1.1:
 * - Explicitly sets .origin("https://${ctx.packageName}") (exact YouTube July 2025 Referer fix from 13.0.0)
 *   while staying 100% compatible with AGP 8.5.2 / compileSdk 34 / Kotlin 2.0.20.
 * - Passes videoId directly into initialize(..., options, videoId) to eliminate load races.
 * - Enables DOM storage, mixed content, and gestureless autoplay on the underlying WebView.
 * - Reports exact playback state & error codes so the UI never displays a silent black box.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NativeYouTubePlayer(
    videoId: String,
    muted: Boolean,
    paused: Boolean,
    loop: Boolean = true,
    onPlayingChange: (Boolean) -> Unit = {},
    onTimeUpdate: (Float, Float) -> Unit = { _, _ -> },
    onError: (PlayerConstants.PlayerError) -> Unit = {},
    onPlayerReady: (YouTubePlayer) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var activePlayer by remember(videoId) { mutableStateOf<YouTubePlayer?>(null) }
    var lifecycleOwner by remember { mutableStateOf<LifecycleOwner?>(null) }
    var lastDurationSec by remember(videoId) { mutableStateOf(0f) }

    val latestMuted by rememberUpdatedState(muted)
    val latestPaused by rememberUpdatedState(paused)
    val latestLoop by rememberUpdatedState(loop)
    val latestOnPlaying by rememberUpdatedState(onPlayingChange)
    val latestOnTime by rememberUpdatedState(onTimeUpdate)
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

                    // Tune the inner Chromium WebView for reliable inline video compositing
                    // AND swallow direct WebView touches so YouTube's native chrome/title bar never pops up.
                    findInnerWebView()?.apply {
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        isClickable = false
                        isLongClickable = false
                        isFocusable = false
                        isFocusableInTouchMode = false
                        setOnTouchListener { _, _ -> true }
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            cacheMode = WebSettings.LOAD_DEFAULT
                        }
                    }

                    // 12.1.2 Builder() + explicit package-name origin reproduces 13.0.0's YouTube Referer/origin fix
                    // without pulling lifecycle-runtime-ktx 2.9.4 (which requires AGP 8.6+ / compileSdk 35)
                    val options = IFramePlayerOptions.Builder()
                        .origin("https://${ctx.packageName}")
                        .controls(0)
                        .rel(0)
                        .ivLoadPolicy(3)
                        .ccLoadPolicy(0)
                        .modestBranding(1)
                        .fullscreen(0)
                        .autoplay(if (latestPaused) 0 else 1)
                        .mute(if (latestMuted) 1 else 0)
                        .build()

                        val innerWebView = findInnerWebView()
                        val lockIframeChrome = {
                            innerWebView?.post {
                                runCatching {
                                    innerWebView.evaluateJavascript(
                                        """(function(){var f=document.querySelector('iframe');if(f){f.style.pointerEvents='none';f.setAttribute('tabindex','-1');}document.body.style.overflow='hidden';document.body.style.margin='0';document.body.style.background='#000';})();""",
                                        null,
                                    )
                                }
                            }
                        }

                    initialize(
                        object : AbstractYouTubePlayerListener() {
                            override fun onReady(youTubePlayer: YouTubePlayer) {
                                activePlayer = youTubePlayer
                                lockIframeChrome()
                                if (latestMuted) youTubePlayer.mute() else youTubePlayer.unMute()
                                if (latestPaused) {
                                    youTubePlayer.pause()
                                } else {
                                    youTubePlayer.play()
                                    // Secondary autoplay nudge in case Chromium buffered silently on first tick
                                    postDelayed({
                                        if (!latestPaused) {
                                            runCatching {
                                                if (latestMuted) youTubePlayer.mute() else youTubePlayer.unMute()
                                                youTubePlayer.play()
                                            }
                                        }
                                    }, 350L)
                                }
                                latestOnReady(youTubePlayer)
                            }

                            override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
                                latestOnTime(second, lastDurationSec)
                            }

                            override fun onVideoDuration(youTubePlayer: YouTubePlayer, duration: Float) {
                                lastDurationSec = duration
                                latestOnTime(0f, duration)
                            }

                            override fun onStateChange(
                                youTubePlayer: YouTubePlayer,
                                state: PlayerConstants.PlayerState,
                            ) {
                                lockIframeChrome()
                                when (state) {
                                    PlayerConstants.PlayerState.PLAYING -> latestOnPlaying(true)
                                    PlayerConstants.PlayerState.PAUSED -> latestOnPlaying(false)
                                    PlayerConstants.PlayerState.ENDED -> {
                                        if (latestLoop && !latestPaused) {
                                            youTubePlayer.seekTo(0f)
                                            youTubePlayer.play()
                                        } else {
                                            latestOnPlaying(false)
                                        }
                                    }
                                    else -> Unit
                                }
                            }

                            override fun onError(
                                youTubePlayer: YouTubePlayer,
                                error: PlayerConstants.PlayerError,
                            ) {
                                latestOnPlaying(false)
                                latestOnError(error)
                            }
                        },
                        true,
                        options,
                        videoId,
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
