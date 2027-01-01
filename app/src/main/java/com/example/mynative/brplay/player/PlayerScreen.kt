package com.example.mynative.brplay.player

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.mynative.brplay.data.ResolvedYouTubeStream
import com.example.mynative.brplay.data.WebStreamExtractor
import com.example.mynative.brplay.data.YouTubeStreamResolver
import com.example.mynative.brplay.data.detectMediaSource
import com.example.mynative.brplay.data.looksLikeTorrent
import kotlinx.coroutines.delay
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.util.VLCVideoLayout
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

fun extractYouTubeId(rawUrl: String): String? {
    val url = rawUrl.trim()
    if (url.isBlank()) return null
    val patterns = listOf(
        Regex("(?:youtube\\.com/watch\\?.*v=|youtube-nocookie\\.com/embed/|youtube\\.com/embed/|youtube\\.com/shorts/|youtu\\.be/)([A-Za-z0-9_-]{11})"),
    )
    for (p in patterns) {
        val id = p.find(url)?.groupValues?.getOrNull(1)
        if (!id.isNullOrBlank()) return id
    }
    return null
}

private fun formatMillis(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val EXTERNAL_AUDIO_TRACK_ID = -999

private data class TrackOption(val id: Int, val name: String)

private data class ExoTrackRef(
    val id: Int,
    val label: String,
    val group: Tracks.Group,
    val trackIndex: Int,
)

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private fun buildHeaderDataSourceFactory(
    rawUrl: String,
    userAgentOverride: String? = null,
    refererOverride: String? = null,
): DefaultHttpDataSource.Factory {
    val parsed = WebStreamExtractor.parseStreamWithHeaders(rawUrl)
    val ref = refererOverride?.takeIf { it.isNotBlank() } ?: parsed.referer
    val ua = userAgentOverride?.takeIf { it.isNotBlank() } ?: parsed.userAgent
    val headers = buildMap<String, String> {
        if (ref.isNotBlank()) put("Referer", ref)
        if (parsed.origin.isNotBlank()) put("Origin", parsed.origin)
        putAll(parsed.extraHeaders)
    }
    return DefaultHttpDataSource.Factory()
        .setUserAgent(ua)
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(12_000)
        .setReadTimeoutMs(18_000)
        .apply {
            if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
        }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun PlayerScreen(
    url: String,
    title: String,
    isTrailer: Boolean = false,
    externalAudioUrl: String = "",
    audioOffsetMs: Long = 0L,
    subtitleUrls: List<String> = emptyList(),
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val youtubeId = remember(url) { extractYouTubeId(url) }
    val isTorrent = remember(url) { looksLikeTorrent(url) }
    val sourceInfo = remember(url) { detectMediaSource(url) }
    val isWebSource = remember(url, youtubeId, isTorrent) {
        youtubeId == null && !isTorrent && sourceInfo.format == "WEB" && url.startsWith("http", true)
    }
    val cleanSubtitles = remember(subtitleUrls) {
        subtitleUrls.map { it.trim() }.filter { it.startsWith("http", ignoreCase = true) }.distinct()
    }

    // Main content (NOT trailers) locks automatically into immersive landscape fullscreen!
    DisposableEffect(isTrailer) {
        val activity = context.findActivity()
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val window = activity?.window
        val controller = if (window != null) WindowCompat.getInsetsController(window, window.decorView) else null
        if (!isTrailer) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (!isTrailer) {
                activity?.requestedOrientation = prevOrientation
                controller?.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    if (youtubeId != null) {
        YouTubeEmbedPlayer(videoId = youtubeId, title = title, onBack = onBack)
        return
    }

    if (isTorrent) {
        TorrentVlcPlayer(
            source = url,
            title = title,
            externalAudioUrl = externalAudioUrl.trim(),
            initialAudioOffsetMs = audioOffsetMs,
            subtitleUrls = cleanSubtitles,
            onBack = onBack,
        )
        return
    }

    var resolvedWebUrl by remember(url) { mutableStateOf<String?>(null) }
    val effectiveUrl = resolvedWebUrl ?: url

    if (isWebSource && resolvedWebUrl == null) {
        WebSourcePlayer(
            url = url,
            title = title,
            externalAudioUrl = externalAudioUrl.trim(),
            audioOffsetMs = audioOffsetMs,
            onStreamFound = { extracted -> resolvedWebUrl = extracted },
            onBack = onBack,
        )
        return
    }

    val hasExternalAudio = externalAudioUrl.isNotBlank()
    val parsedVideo = remember(effectiveUrl) { WebStreamExtractor.parseStreamWithHeaders(effectiveUrl) }
    var retryNonce by remember(effectiveUrl) { mutableIntStateOf(0) }
    var playbackError by remember(effectiveUrl, retryNonce) { mutableStateOf<String?>(null) }
    var useExternalAudio by remember(externalAudioUrl) { mutableStateOf(false) }

    var showAudioMenu by remember { mutableStateOf(false) }
    var showSubtitleMenu by remember { mutableStateOf(false) }
    var nativeAudioRefs by remember(effectiveUrl, retryNonce) { mutableStateOf<List<ExoTrackRef>>(emptyList()) }
    var nativeSubRefs by remember(effectiveUrl, retryNonce) { mutableStateOf<List<ExoTrackRef>>(emptyList()) }
    var selectedNativeAudioId by remember(effectiveUrl, retryNonce) { mutableIntStateOf(-1) }
    var selectedSubId by remember(effectiveUrl, retryNonce) { mutableIntStateOf(-1) }

    val exo = remember(effectiveUrl, cleanSubtitles, retryNonce) {
        if (parsedVideo.cleanUrl.isBlank()) null else {
            val dataFactory = buildHeaderDataSourceFactory(effectiveUrl)
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataFactory))
                .build()
                .apply {
                    val subConfigs = cleanSubtitles.mapIndexed { idx, subUrl ->
                        val lowSub = subUrl.lowercase(Locale.US)
                        val mime = when {
                            ".vtt" in lowSub -> MimeTypes.TEXT_VTT
                            ".ass" in lowSub || ".ssa" in lowSub -> MimeTypes.TEXT_SSA
                            else -> MimeTypes.APPLICATION_SUBRIP
                        }
                        MediaItem.SubtitleConfiguration.Builder(Uri.parse(subUrl))
                            .setMimeType(mime)
                            .setLanguage("pt-BR")
                            .setLabel(if (idx == 0) "PT-BR (Externa)" else "Legenda Externa ${idx + 1}")
                            .setSelectionFlags(if (idx == 0) C.SELECTION_FLAG_DEFAULT else 0)
                            .build()
                    }
                    val item = MediaItem.Builder()
                        .setUri(parsedVideo.cleanUrl)
                        .setSubtitleConfigurations(subConfigs)
                        .build()
                    setMediaItem(item)
                    repeatMode = Player.REPEAT_MODE_OFF
                    // NEVER mute native audio on open — external audio is an optional extra track!
                    volume = 1f
                    prepare()
                    playWhenReady = true
                }
        }
    }
    val audioExo = remember(externalAudioUrl) {
        if (externalAudioUrl.isBlank()) null else {
            val parsedAudio = WebStreamExtractor.parseStreamWithHeaders(externalAudioUrl)
            val audioFactory = buildHeaderDataSourceFactory(externalAudioUrl)
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(audioFactory))
                .build()
                .apply {
                    setMediaItem(MediaItem.fromUri(parsedAudio.cleanUrl))
                    repeatMode = Player.REPEAT_MODE_OFF
                    volume = 0f
                    prepare()
                    playWhenReady = false
                }
        }
    }

    DisposableEffect(exo, audioExo) {
        val activity = context.findActivity()
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val mainListener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val httpHint = if (error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                    error.message?.contains("403") == true
                ) {
                    "O servidor bloqueou o link (HTTP 403 / link expirado). Recapture no Admin ou use uma fonte torrent/MP4."
                } else {
                    "Não foi possível reproduzir este vídeo (${error.errorCodeName})."
                }
                playbackError = httpHint
            }

            override fun onTracksChanged(tracks: Tracks) {
                val audios = mutableListOf<ExoTrackRef>()
                val subs = mutableListOf<ExoTrackRef>()
                var aId = 0
                var sId = 0
                var activeAudio = -1
                var activeSub = -1
                tracks.groups.forEach { group ->
                    for (i in 0 until group.length) {
                        if (!group.isTrackSupported(i)) continue
                        val fmt = group.getTrackFormat(i)
                        val label = buildString {
                            if (!fmt.label.isNullOrBlank()) append(fmt.label)
                            else if (!fmt.language.isNullOrBlank()) append(fmt.language!!.uppercase(Locale.US))
                            else append(if (group.type == C.TRACK_TYPE_AUDIO) "Faixa ${aId + 1}" else "Legenda ${sId + 1}")
                        }
                        when (group.type) {
                            C.TRACK_TYPE_AUDIO -> {
                                val id = aId++
                                if (group.isTrackSelected(i)) activeAudio = id
                                audios += ExoTrackRef(id, label, group, i)
                            }
                            C.TRACK_TYPE_TEXT -> {
                                val id = sId++
                                if (group.isTrackSelected(i)) activeSub = id
                                subs += ExoTrackRef(id, label, group, i)
                            }
                        }
                    }
                }
                nativeAudioRefs = audios
                nativeSubRefs = subs
                if (activeAudio >= 0) selectedNativeAudioId = activeAudio
                selectedSubId = activeSub
            }
        }
        val extraAudioListener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (useExternalAudio) {
                    useExternalAudio = false
                    exo?.volume = 1f
                    Toast.makeText(
                        context,
                        "Áudio externo indisponível — voltando ao áudio original.",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
        exo?.addListener(mainListener)
        audioExo?.addListener(extraAudioListener)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            exo?.removeListener(mainListener)
            audioExo?.removeListener(extraAudioListener)
            exo?.release()
            audioExo?.release()
        }
    }

    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(1L) }
    var playing by remember { mutableStateOf(true) }
    var controlsVisible by remember { mutableStateOf(true) }
    var speedIndex by remember { mutableIntStateOf(0) }
    val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)

    var fillMode by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var offsetMs by remember(externalAudioUrl, audioOffsetMs) { mutableLongStateOf(audioOffsetMs) }

    LaunchedEffect(exo, audioExo, offsetMs, useExternalAudio) {
        while (exo != null) {
            position = exo.currentPosition.coerceAtLeast(0L)
            duration = exo.duration.coerceAtLeast(1L)
            playing = exo.isPlaying
            if (useExternalAudio && audioExo != null) {
                exo.volume = 0f
                audioExo.volume = 1f
                audioExo.playWhenReady = exo.playWhenReady && exo.isPlaying
                val targetAudio = (position + offsetMs).coerceAtLeast(0L)
                if (kotlin.math.abs(audioExo.currentPosition - targetAudio) > 420L) {
                    audioExo.seekTo(targetAudio)
                }
            } else {
                exo.volume = 1f
                if (audioExo != null) {
                    audioExo.volume = 0f
                    audioExo.playWhenReady = false
                }
            }
            delay(350)
        }
    }

    LaunchedEffect(controlsVisible, playing, showAudioMenu, showSubtitleMenu) {
        if (controlsVisible && playing && !showAudioMenu && !showSubtitleMenu) {
            delay(4000)
            controlsVisible = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(showAudioMenu, showSubtitleMenu) {
                detectTapGestures(
                    onTap = {
                        if (showAudioMenu || showSubtitleMenu) {
                            showAudioMenu = false
                            showSubtitleMenu = false
                        } else {
                            controlsVisible = !controlsVisible
                        }
                    },
                    onDoubleTap = {
                        fillMode = !fillMode
                        zoomScale = 1f
                        controlsVisible = true
                    },
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (zoom != 1f) {
                        zoomScale = (zoomScale * zoom).coerceIn(1f, 2.5f)
                        if (zoomScale > 1.05f) fillMode = false
                    }
                }
            },
    ) {
        if (exo != null && playbackError == null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exo
                        useController = false
                        resizeMode = if (fillMode) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
                update = { view ->
                    if (view.player !== exo) view.player = exo
                    view.resizeMode = if (fillMode) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                    },
            )
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.72f),
                                0.3f to Color.Transparent,
                                0.7f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.85f),
                            )
                        )
                        .statusBarsPadding()
                        .safeDrawingPadding(),
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.TopStart).fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(48.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            title,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                showAudioMenu = !showAudioMenu
                                showSubtitleMenu = false
                            },
                            modifier = Modifier.size(42.dp).background(
                                if (useExternalAudio) Color(0xFF30D158).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.16f),
                                CircleShape,
                            ),
                        ) {
                            Icon(
                                Icons.Filled.Audiotrack,
                                "Áudio",
                                tint = if (useExternalAudio) Color(0xFF5CE67E) else Color.White,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                showSubtitleMenu = !showSubtitleMenu
                                showAudioMenu = false
                            },
                            modifier = Modifier.size(42.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                        ) {
                            Icon(Icons.Filled.Subtitles, "Legendas", tint = Color.White, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        // Zoom / Fill toggle pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable {
                                    fillMode = !fillMode
                                    zoomScale = 1f
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Filled.FitScreen, "Ajustar tela", tint = Color.White, modifier = Modifier.size(18.dp))
                            Text(
                                when {
                                    zoomScale > 1.04f -> String.format(Locale.US, "%.1fx", zoomScale)
                                    fillMode -> "Preencher"
                                    else -> "Ajustar"
                                },
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                val nextPos = (exo.currentPosition - 10_000L).coerceAtLeast(0L)
                                exo.seekTo(nextPos)
                                if (useExternalAudio) {
                                    audioExo?.seekTo((nextPos + offsetMs).coerceAtLeast(0L))
                                }
                            },
                            modifier = Modifier.size(56.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                        ) {
                            Icon(Icons.Filled.Replay10, "Voltar 10s", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        IconButton(
                            onClick = {
                                val next = !playing
                                playing = next
                                exo.playWhenReady = next
                                if (useExternalAudio) audioExo?.playWhenReady = next
                            },
                            modifier = Modifier.size(72.dp).background(Color.White, CircleShape),
                        ) {
                            Icon(
                                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                "Play/Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(42.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextPos = (exo.currentPosition + 10_000L).coerceAtMost(duration)
                                exo.seekTo(nextPos)
                                if (useExternalAudio) {
                                    audioExo?.seekTo((nextPos + offsetMs).coerceAtLeast(0L))
                                }
                            },
                            modifier = Modifier.size(56.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                        ) {
                            Icon(Icons.Filled.Forward10, "Avançar 10s", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }

                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                        if (useExternalAudio && audioExo != null) {
                            ExternalAudioSyncBar(
                                offsetMs = offsetMs,
                                onAdjust = { delta ->
                                    offsetMs += delta
                                    audioExo.seekTo((exo.currentPosition + offsetMs).coerceAtLeast(0L))
                                },
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        Slider(
                            value = position.toFloat().coerceIn(0f, duration.toFloat()),
                            valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                            onValueChange = { v ->
                                val target = v.toLong()
                                exo.seekTo(target)
                                if (useExternalAudio) {
                                    audioExo?.seekTo((target + offsetMs).coerceAtLeast(0L))
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFFFA056),
                                activeTrackColor = Color(0xFFFFA056),
                                inactiveTrackColor = Color.White.copy(alpha = 0.30f),
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${formatMillis(position)} / ${formatMillis(duration)}",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .clickable {
                                        speedIndex = (speedIndex + 1) % speeds.size
                                        exo.setPlaybackSpeed(speeds[speedIndex])
                                        audioExo?.setPlaybackSpeed(speeds[speedIndex])
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Filled.Speed, "Velocidade", tint = Color.White, modifier = Modifier.size(18.dp))
                                Text("${speeds[speedIndex]}x", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (showAudioMenu) {
                val options = buildList {
                    if (nativeAudioRefs.isEmpty()) {
                        add(TrackOption(0, "Áudio Original (Padrão)"))
                    } else {
                        nativeAudioRefs.forEach { add(TrackOption(it.id, it.label)) }
                    }
                    if (hasExternalAudio) {
                        add(TrackOption(EXTERNAL_AUDIO_TRACK_ID, "🇧🇷 Áudio Extra (PT-BR Externo)"))
                    }
                }
                TrackPickerOverlay(
                    title = "Áudio",
                    tracks = options,
                    selectedId = if (useExternalAudio) EXTERNAL_AUDIO_TRACK_ID else selectedNativeAudioId.coerceAtLeast(0),
                    includeOff = false,
                    emptyText = "Nenhuma faixa de áudio adicional.",
                    onSelect = { id ->
                        if (id == EXTERNAL_AUDIO_TRACK_ID && audioExo != null) {
                            useExternalAudio = true
                            exo.volume = 0f
                            audioExo.volume = 1f
                            audioExo.seekTo((exo.currentPosition + offsetMs).coerceAtLeast(0L))
                            audioExo.playWhenReady = playing
                        } else {
                            useExternalAudio = false
                            exo.volume = 1f
                            audioExo?.volume = 0f
                            audioExo?.playWhenReady = false
                            val ref = nativeAudioRefs.firstOrNull { it.id == id }
                            if (ref != null) {
                                val params = exo.trackSelectionParameters.buildUpon()
                                    .setOverrideForType(TrackSelectionOverride(ref.group.mediaTrackGroup, ref.trackIndex))
                                    .build()
                                exo.trackSelectionParameters = params
                                selectedNativeAudioId = ref.id
                            }
                        }
                        showAudioMenu = false
                    },
                    onDismiss = { showAudioMenu = false },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            if (showSubtitleMenu) {
                TrackPickerOverlay(
                    title = "Legendas",
                    tracks = nativeSubRefs.map { TrackOption(it.id, it.label) },
                    selectedId = selectedSubId,
                    includeOff = true,
                    emptyText = "Nenhuma legenda disponível.",
                    onSelect = { id ->
                        if (id == -1) {
                            val params = exo.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                .build()
                            exo.trackSelectionParameters = params
                            selectedSubId = -1
                        } else {
                            val ref = nativeSubRefs.firstOrNull { it.id == id }
                            if (ref != null) {
                                val params = exo.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    .setOverrideForType(TrackSelectionOverride(ref.group.mediaTrackGroup, ref.trackIndex))
                                    .build()
                                exo.trackSelectionParameters = params
                                selectedSubId = ref.id
                            }
                        }
                        showSubtitleMenu = false
                    },
                    onDismiss = { showSubtitleMenu = false },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Text(
                    title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp),
                )
                Text(
                    playbackError ?: "Nenhum stream direto disponível para este item.",
                    color = Color.White.copy(alpha = 0.80f),
                    fontSize = 14.5.sp,
                    textAlign = TextAlign.Center,
                )
                if (playbackError != null && parsedVideo.cleanUrl.startsWith("http", ignoreCase = true)) {
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                playbackError = null
                                retryNonce++
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        ) {
                            Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tentar novamente", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(parsedVideo.cleanUrl))
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.OpenInNew, null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Abrir no navegador", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalAudioSyncBar(
    offsetMs: Long,
    onAdjust: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.58f))
            .border(0.9.dp, Color(0xFF30D158).copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Filled.GraphicEq, null, tint = Color(0xFF30D158), modifier = Modifier.size(16.dp))
        Text("Áudio Externo", color = Color(0xFF5CE67E), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .clickable { onAdjust(-250L) }
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text("-250ms", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            String.format(Locale.US, "%+dms", offsetMs),
            color = Color(0xFFFFA056),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .clickable { onAdjust(+250L) }
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text("+250ms", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebSourcePlayer(
    url: String,
    title: String,
    externalAudioUrl: String = "",
    audioOffsetMs: Long = 0L,
    onStreamFound: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var controlsVisible by remember { mutableStateOf(true) }
    var extracting by remember(url) { mutableStateOf(true) }
    var extractionAttempt by remember(url) { mutableIntStateOf(0) }
    var statusText by remember(url) { mutableStateOf("Buscando stream direto do vídeo...") }
    var showWebView by remember(url) { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val currentPageUrl = remember(url) { java.util.concurrent.atomic.AtomicReference(url) }
    val streamReported = remember(url, extractionAttempt) { java.util.concurrent.atomic.AtomicBoolean(false) }

    // Optional PT-BR extra audio playback if the site stays inside WebView fallback
    var extraAudioActive by remember(externalAudioUrl) { mutableStateOf(false) }
    val fallbackAudioExo = remember(externalAudioUrl) {
        if (externalAudioUrl.isBlank()) null else {
            val parsedAudio = WebStreamExtractor.parseStreamWithHeaders(externalAudioUrl)
            val audioFactory = buildHeaderDataSourceFactory(externalAudioUrl)
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(audioFactory))
                .build()
                .apply {
                    setMediaItem(MediaItem.fromUri(parsedAudio.cleanUrl))
                    repeatMode = Player.REPEAT_MODE_OFF
                    volume = 1f
                    prepare()
                    playWhenReady = false
                }
        }
    }
    DisposableEffect(fallbackAudioExo) {
        onDispose { fallbackAudioExo?.release() }
    }
    LaunchedEffect(extraAudioActive, fallbackAudioExo) {
        fallbackAudioExo?.let { p ->
            if (extraAudioActive) {
                p.volume = 1f
                p.seekTo(audioOffsetMs.coerceAtLeast(0L))
                p.playWhenReady = true
            } else {
                p.playWhenReady = false
            }
        }
    }

    fun reportStream(rawCandidate: String, referer: String) {
        val clean = rawCandidate.trim()
        if (clean.isBlank() || !clean.startsWith("http", true)) return
        if (!WebStreamExtractor.isDirectVideoUrl(clean)) return
        if (!streamReported.compareAndSet(false, true)) return
        val encoded = if (referer.startsWith("http", true) && !clean.contains("|referer=")) {
            "$clean|referer=$referer"
        } else {
            clean
        }
        mainHandler.post {
            fallbackAudioExo?.playWhenReady = false
            onStreamFound(encoded)
        }
    }

    // Step 1: fast static HTML/embed extraction so most sites open directly in native ExoPlayer
    LaunchedEffect(url, extractionAttempt) {
        extracting = true
        showWebView = false
        statusText = "Buscando stream direto do vídeo..."
        val found = runCatching { WebStreamExtractor.extractPlayableUrl(url) }.getOrNull()
        if (found != null && found.url.startsWith("http", true)) {
            val ref = found.referer.ifBlank { url }
            reportStream(found.url, ref)
        } else {
            extracting = false
            showWebView = true
            statusText = "Carregando player web (detectando vídeo automático)..."
        }
    }

    // Step 2: while WebView is visible, periodically scan DOM <video>/<source> elements for direct streams
    LaunchedEffect(showWebView, webViewRef, extractionAttempt) {
        val domProbeJs = """
            (function(){
                try {
                    var v = document.querySelector('video');
                    if (v) {
                        if (v.currentSrc && /^https?:/i.test(v.currentSrc)) return v.currentSrc;
                        if (v.src && /^https?:/i.test(v.src)) return v.src;
                        var s = v.querySelector('source');
                        if (s && s.src && /^https?:/i.test(s.src)) return s.src;
                    }
                    var sources = document.querySelectorAll('source[src]');
                    for (var i = 0; i < sources.length; i++) {
                        var u = sources[i].src || '';
                        if (/^https?:/i.test(u) && /\.(m3u8|mp4|mkv|webm)(\?|$)/i.test(u)) return u;
                    }
                } catch(e) {}
                return '';
            })();
        """.trimIndent()
        var ticks = 0
        while (showWebView && !streamReported.get() && ticks < 25) {
            delay(2000)
            ticks++
            val wv = webViewRef ?: continue
            wv.evaluateJavascript(domProbeJs) { result ->
                val clean = result?.trim()?.removeSurrounding("\"")?.replace("\\u0026", "&")?.replace("\\/", "/").orEmpty()
                if (clean.startsWith("http", true) && WebStreamExtractor.isDirectVideoUrl(clean)) {
                    reportStream(clean, currentPageUrl.get())
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (showWebView) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewRef = this
                        setBackgroundColor(android.graphics.Color.BLACK)
                        runCatching {
                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)
                        }
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            javaScriptCanOpenWindowsAutomatically = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            userAgentString = WebStreamExtractor.UA
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: android.graphics.Bitmap?) {
                                if (!pageUrl.isNullOrBlank()) currentPageUrl.set(pageUrl)
                            }

                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val nextUrl = request?.url?.toString().orEmpty()
                                val scheme = request?.url?.scheme.orEmpty().lowercase(Locale.US)
                                if (scheme != "http" && scheme != "https") return true
                                if (WebStreamExtractor.isDirectVideoUrl(nextUrl)) {
                                    reportStream(nextUrl, currentPageUrl.get())
                                    return true
                                }
                                return false
                            }

                            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                                val reqUrl = request?.url?.toString().orEmpty()
                                if (reqUrl.startsWith("http", true) && WebStreamExtractor.isDirectVideoUrl(reqUrl)) {
                                    val low = reqUrl.lowercase(Locale.US)
                                    val isAdOrPreview = "preview" in low || "doubleclick" in low || "googlesyndication" in low || "vast" in low
                                    if (!isAdOrPreview) {
                                        val ref = request?.requestHeaders?.get("Referer")
                                            ?: request?.requestHeaders?.get("referer")
                                            ?: currentPageUrl.get()
                                        reportStream(reqUrl, ref)
                                    }
                                }
                                return super.shouldInterceptRequest(view, request)
                            }
                        }
                        loadUrl(url)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (extracting) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(color = Color(0xFFFFA056), strokeWidth = 3.dp, modifier = Modifier.size(44.dp))
                Text(statusText, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text(
                    "Se encontrado, o vídeo abrirá no player nativo com áudio extra e legendas.",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Top control bar (always accessible above web video)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = if (controlsVisible || extracting) 0.80f else 0.35f),
                        1f to Color.Transparent,
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(40.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Column(
                modifier = Modifier.weight(1f).clickable { controlsVisible = !controlsVisible },
            ) {
                Text(
                    title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!extracting) {
                    Text(
                        if (extraAudioActive) "Web • Áudio Extra PT-BR ativo" else "Web • Toque no play do vídeo para extrair",
                        color = if (extraAudioActive) Color(0xFF66F29B) else Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (externalAudioUrl.isNotBlank() && fallbackAudioExo != null) {
                IconButton(
                    onClick = { extraAudioActive = !extraAudioActive },
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            if (extraAudioActive) Color(0xFF1F6E3D).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.16f),
                            CircleShape,
                        ),
                ) {
                    Icon(
                        Icons.Filled.Audiotrack,
                        if (extraAudioActive) "Desativar áudio PT-BR extra" else "Ativar áudio PT-BR extra",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(
                onClick = {
                    streamReported.set(false)
                    extractionAttempt++
                },
                modifier = Modifier.size(40.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
            ) {
                Icon(Icons.Filled.Refresh, "Extrair vídeo novamente", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = {
                    runCatching {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                },
                modifier = Modifier.size(40.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
            ) {
                Icon(Icons.Filled.OpenInNew, "Abrir no navegador", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/**
 * Native torrent streaming player powered by Carlos16d/TorrentPlay:
 * TorrentEngine (libtorrent4j adaptive bandwidth + startup gate + fast seek)
 * -> StreamServer (NanoHTTPD HTTP 206 Range on 127.0.0.1:8080)
 * -> LibVLC (HW decoding, low-latency prefetch, audio & subtitle track selection).
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun TorrentVlcPlayer(
    source: String,
    title: String,
    externalAudioUrl: String = "",
    initialAudioOffsetMs: Long = 0L,
    subtitleUrls: List<String> = emptyList(),
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val seekExecutor = remember { Executors.newSingleThreadExecutor() }
    val seekGeneration = remember { AtomicInteger(0) }
    val waitingFirstFrame = remember { AtomicBoolean(true) }
    val waitingSeekFrame = remember { AtomicBoolean(false) }

    var engineReady by remember(source) { mutableStateOf(false) }
    var statusLog by remember(source) { mutableStateOf("Iniciando motor libtorrent...") }
    var errorMessage by remember(source) { mutableStateOf<String?>(null) }
    var isBuffering by remember(source) { mutableStateOf(true) }
    var isPlaying by remember(source) { mutableStateOf(false) }
    var controlsVisible by remember(source) { mutableStateOf(true) }
    var statsText by remember(source) { mutableStateOf("Aguardando peers...") }
    var fileLabel by remember(source) { mutableStateOf("") }
    var positionMs by remember(source) { mutableLongStateOf(0L) }
    var durationMs by remember(source) { mutableLongStateOf(0L) }
    var isDraggingSlider by remember(source) { mutableStateOf(false) }
    var sliderDragMs by remember(source) { mutableFloatStateOf(0f) }
    var speedIndex by remember(source) { mutableIntStateOf(0) }
    val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)

    var showAudioMenu by remember { mutableStateOf(false) }
    var showSubtitleMenu by remember { mutableStateOf(false) }
    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var currentAudioTrack by remember { mutableIntStateOf(-1) }
    var subtitleTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var currentSubtitleTrack by remember { mutableIntStateOf(-1) }
    var retryNonce by remember { mutableIntStateOf(0) }

    // Pinch-to-zoom + double-tap fill/fit toggle
    var zoomScale by remember(source) { mutableFloatStateOf(1f) }
    var fillMode by remember(source) { mutableStateOf(false) }
    val hasExternalAudio = externalAudioUrl.isNotBlank()
    // ALWAYS keep native audio ON by default; user switches to extra PT-BR audio inside Audio menu!
    var useExternalAudio by remember(externalAudioUrl) { mutableStateOf(false) }
    var offsetMs by remember(externalAudioUrl, initialAudioOffsetMs) { mutableLongStateOf(initialAudioOffsetMs) }
    val audioExo = remember(externalAudioUrl) {
        if (externalAudioUrl.isBlank()) null else {
            val parsedAudio = WebStreamExtractor.parseStreamWithHeaders(externalAudioUrl)
            val audioFactory = buildHeaderDataSourceFactory(externalAudioUrl)
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(audioFactory))
                .build()
                .apply {
                    setMediaItem(MediaItem.fromUri(parsedAudio.cleanUrl))
                    repeatMode = Player.REPEAT_MODE_OFF
                    volume = 0f
                    prepare()
                    playWhenReady = false
                }
        }
    }
    DisposableEffect(audioExo) {
        onDispose { audioExo?.release() }
    }

    val holder = remember(source, retryNonce) {
        val options = arrayListOf(
            "--network-caching=400",
            "--file-caching=200",
            "--live-caching=300",
            "--prefetch-buffer-size=2048",
            "--prefetch-read-size=65536",
            "--drop-late-frames",
        )
        val libVLC = LibVLC(context.applicationContext, options)
        val vlcPlayer = MediaPlayer(libVLC)
        val saveDir = File(context.cacheDir, "brplay_torrent").apply { mkdirs() }
        object {
            val vlc: LibVLC = libVLC
            val player: MediaPlayer = vlcPlayer
            val dir: File = saveDir
            var engine: TorrentEngine? = null
            var server: StreamServer? = null
            var viewsAttached: Boolean = false
            var disposed: Boolean = false
            var lastStartMs: Long = 0L
            var pendingSeekTargetMs: Long = -1L
            var pendingSeekExpiresAt: Long = 0L
        }
    }

    DisposableEffect(audioExo, holder) {
        val extraAudioListener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (useExternalAudio) {
                    useExternalAudio = false
                    if (!holder.disposed) {
                        runCatching { holder.player.volume = 100 }
                    }
                    mainHandler.post {
                        Toast.makeText(
                            context,
                            "Áudio externo indisponível — voltando ao áudio original.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            }
        }
        audioExo?.addListener(extraAudioListener)
        onDispose { audioExo?.removeListener(extraAudioListener) }
    }

    fun playMediaFromMs(startMs: Long) {
        val server = holder.server ?: return
        if (holder.disposed) return
        runCatching {
            val media = Media(holder.vlc, Uri.parse(server.streamUrl))
            media.setHWDecoderEnabled(true, false)
            media.addOption(":network-caching=400")
            media.addOption(":file-caching=200")
            media.addOption(":prefetch-buffer-size=2048")
            media.addOption(":prefetch-read-size=65536")
            media.addOption(":drop-late-frames")
            if (startMs > 500L) {
                media.addOption(String.format(Locale.US, ":start-time=%.1f", startMs / 1000.0))
            }
            subtitleUrls.forEachIndexed { idx, subUrl ->
                runCatching {
                    media.addSlave(IMedia.Slave(IMedia.Slave.Type.Subtitle, if (idx == 0) 4 else 2, subUrl))
                }
            }
            holder.player.media = media
            media.release()
            holder.player.volume = if (useExternalAudio) 0 else 100
            holder.player.play()
        }.onFailure { err ->
            mainHandler.post {
                if (!holder.disposed) {
                    errorMessage = "Erro ao abrir player LibVLC: ${err.message}"
                    isBuffering = false
                }
            }
        }
    }

    fun seekToTimeMs(targetMs: Long) {
        val dur = durationMs
        if (dur <= 0L || holder.disposed) return
        val engine = holder.engine ?: return
        val clampedMs = targetMs.coerceIn(0L, dur)
        val currentMs = holder.player.time.coerceAtLeast(0L)
        val isFarSeek = kotlin.math.abs(clampedMs - currentMs) > 30_000L
        val gen = seekGeneration.incrementAndGet()

        holder.pendingSeekTargetMs = clampedMs
        holder.pendingSeekExpiresAt = System.currentTimeMillis() + 15_000L
        waitingFirstFrame.set(false)
        waitingSeekFrame.set(true)
        positionMs = clampedMs
        isBuffering = true

        if (!isFarSeek) {
            runCatching {
                holder.player.time = clampedMs
            }.onFailure {
                waitingSeekFrame.set(false)
                isBuffering = false
            }
            return
        }

        // Long seek (>30s): cancel old HTTP stream immediately and restart at exact keyframe
        engine.nextMainStreamId()
        seekExecutor.execute {
            if (gen != seekGeneration.get() || holder.disposed) return@execute
            engine.beginFastSeek()
            mainHandler.postAtFrontOfQueue {
                if (gen != seekGeneration.get() || holder.disposed) return@postAtFrontOfQueue
                statusLog = "Buscando ${formatMillis(clampedMs)}..."
                runCatching {
                    holder.player.stop()
                    playMediaFromMs(clampedMs)
                }.onFailure {
                    isBuffering = false
                    waitingSeekFrame.set(false)
                }
            }
        }
    }

    DisposableEffect(holder) {
        val activity = context.findActivity()
        holder.player.setEventListener { event ->
            when (event.type) {
                MediaPlayer.Event.Playing -> mainHandler.post {
                    if (holder.disposed) return@post
                    isPlaying = true
                    activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    if (!waitingFirstFrame.get() && !waitingSeekFrame.get()) {
                        isBuffering = false
                    }
                }
                MediaPlayer.Event.TimeChanged -> {
                    if (waitingFirstFrame.get()) {
                        waitingFirstFrame.set(false)
                        holder.engine?.onPlaybackStarted()
                        mainHandler.post {
                            if (!holder.disposed) {
                                isBuffering = false
                                isPlaying = true
                            }
                        }
                    } else if (waitingSeekFrame.get()) {
                        val t = event.timeChanged
                        val target = holder.pendingSeekTargetMs
                        if (target < 0L || kotlin.math.abs(t - target) < 8_000L || System.currentTimeMillis() > holder.pendingSeekExpiresAt) {
                            waitingSeekFrame.set(false)
                            holder.pendingSeekTargetMs = -1L
                            holder.engine?.onSeekCompleted()
                            mainHandler.post {
                                if (!holder.disposed) {
                                    isBuffering = false
                                }
                            }
                        }
                    }
                }
                MediaPlayer.Event.Buffering -> {
                    val pct = event.buffering
                    mainHandler.post {
                        if (holder.disposed) return@post
                        if (pct >= 100f && !waitingFirstFrame.get() && !waitingSeekFrame.get()) {
                            isBuffering = false
                        } else if (pct < 98f && engineReady) {
                            isBuffering = true
                        }
                    }
                }
                MediaPlayer.Event.LengthChanged -> {
                    val len = event.lengthChanged
                    if (len > 0L) {
                        mainHandler.post {
                            if (!holder.disposed) durationMs = len
                        }
                    }
                }
                MediaPlayer.Event.Paused,
                MediaPlayer.Event.Stopped,
                MediaPlayer.Event.EndReached -> mainHandler.post {
                    if (holder.disposed) return@post
                    isPlaying = false
                    activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                MediaPlayer.Event.EncounteredError -> mainHandler.post {
                    if (holder.disposed) return@post
                    isBuffering = false
                    errorMessage = "Erro de reprodução no LibVLC."
                }
            }
        }

        val listener = object : TorrentEngine.EngineListener {
            override fun onLog(message: String) {
                mainHandler.post {
                    if (!holder.disposed) statusLog = message
                }
            }

            override fun onReady(videoFile: File, fileSize: Long, numPieces: Int, fileName: String) {
                mainHandler.post {
                    if (holder.disposed) return@post
                    fileLabel = fileName
                    engineReady = true
                    waitingFirstFrame.set(true)
                    waitingSeekFrame.set(false)
                    errorMessage = null
                    statusLog = "Abrindo player..."
                    holder.server?.setVideoFile(videoFile)
                    playMediaFromMs(holder.lastStartMs)
                }
            }

            override fun onError(message: String) {
                mainHandler.post {
                    if (holder.disposed) return@post
                    errorMessage = message
                    isBuffering = false
                }
            }

            override fun onBufferState(buffering: Boolean) {
                mainHandler.post {
                    if (holder.disposed) return@post
                    if (buffering || waitingFirstFrame.get() || waitingSeekFrame.get()) {
                        isBuffering = true
                    } else if (engineReady && isPlaying) {
                        isBuffering = false
                    }
                }
            }
        }

        val engine = TorrentEngine(holder.dir, listener)
        holder.engine = engine
        val server = StreamServer(engine)
        holder.server = server

        seekExecutor.execute {
            try {
                engine.initAsync()
                var started = false
                var lastErr: IOException? = null
                for (attempt in 0..1) {
                    try {
                        server.start(65_000, false)
                        started = true
                        break
                    } catch (e: IOException) {
                        lastErr = e
                        try {
                            Thread.sleep(300)
                        } catch (_: InterruptedException) {
                            break
                        }
                    }
                }
                if (!started) {
                    mainHandler.post {
                        if (!holder.disposed) {
                            errorMessage = "Não foi possível iniciar o servidor HTTP local na porta 8080: ${lastErr?.message}"
                            isBuffering = false
                        }
                    }
                    return@execute
                }
                if (!holder.disposed) {
                    val target = TorrentHelpers.parseMagnetTarget(source)
                    engine.start(target.cleanSource, target.fileIdx, target.fileName)
                }
            } catch (t: Throwable) {
                mainHandler.post {
                    if (!holder.disposed) {
                        errorMessage = "Falha ao iniciar motor torrent: ${t.message}"
                        isBuffering = false
                    }
                }
            }
        }

        onDispose {
            holder.disposed = true
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            runCatching {
                holder.player.setEventListener(null)
                if (holder.viewsAttached) {
                    holder.player.detachViews()
                    holder.viewsAttached = false
                }
                holder.player.stop()
                holder.player.release()
            }
            runCatching { holder.vlc.release() }
            runCatching { holder.server?.stop() }
            val engToClose = holder.engine
            holder.engine = null
            if (engToClose != null) {
                Thread({
                    runCatching { engToClose.destroy() }
                }, "brplay-torrent-cleanup").apply {
                    isDaemon = true
                    start()
                }
            }
            runCatching { seekExecutor.shutdownNow() }
        }
    }

    // Poll playback position & real TorrentEngine stats HUD
    LaunchedEffect(holder) {
        while (!holder.disposed) {
            val engine = holder.engine
            if (engine != null && engine.isActive) {
                val s = engine.stats
                val mbPerSec = s.downloadRateBps / 1_048_576f
                val modeLabel = when (s.mode) {
                    TorrentEngine.BandwidthMode.TURBO -> "Turbo"
                    TorrentEngine.BandwidthMode.BOOST -> "Boost"
                    TorrentEngine.BandwidthMode.BUFFER_OK -> "Buffer OK"
                    else -> "Normal"
                }
                val bufLabel = when {
                    s.bufferAheadPieces > 0 -> {
                        val endPiece = (s.currentPiece + s.bufferAheadPieces - 1).coerceAtMost((s.numPieces - 1).coerceAtLeast(0))
                        "+${s.bufferAheadPieces}: ${s.currentPiece}..$endPiece"
                    }
                    s.windowReadyPieces > 0 -> "+0 | jan ${s.windowReadyPieces}/${s.windowTotalPieces}"
                    else -> "+0"
                }
                statsText = String.format(
                    Locale.getDefault(),
                    "%.2f MB/s · %s · %d peers (%d seeds) · Peça %d/%d (%s)",
                    mbPerSec,
                    modeLabel,
                    s.numPeers,
                    s.numSeeds,
                    s.currentPiece,
                    s.numPieces,
                    bufLabel,
                )
            }
            if (engineReady && !isDraggingSlider && !waitingSeekFrame.get()) {
                val t = holder.player.time
                val len = holder.player.length
                if (t >= 0L) positionMs = t
                if (len > 0L) durationMs = len
                isPlaying = holder.player.isPlaying
                if (useExternalAudio && audioExo != null) {
                    holder.player.volume = 0
                    audioExo.volume = 1f
                    val shouldPlayAudio = isPlaying && !isBuffering
                    audioExo.playWhenReady = shouldPlayAudio
                    if (t >= 0L) {
                        val targetAudio = (t + offsetMs).coerceAtLeast(0L)
                        if (kotlin.math.abs(audioExo.currentPosition - targetAudio) > 450L) {
                            audioExo.seekTo(targetAudio)
                        }
                    }
                } else {
                    holder.player.volume = 100
                    if (audioExo != null) {
                        audioExo.volume = 0f
                        audioExo.playWhenReady = false
                    }
                }
            }
            delay(400)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, showAudioMenu, showSubtitleMenu) {
        if (controlsVisible && isPlaying && !showAudioMenu && !showSubtitleMenu) {
            delay(4500)
            controlsVisible = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(showAudioMenu, showSubtitleMenu) {
                detectTapGestures(
                    onTap = {
                        if (showAudioMenu || showSubtitleMenu) {
                            showAudioMenu = false
                            showSubtitleMenu = false
                        } else {
                            controlsVisible = !controlsVisible
                        }
                    },
                    onDoubleTap = {
                        fillMode = !fillMode
                        zoomScale = 1f
                        controlsVisible = true
                    },
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (zoom != 1f) {
                        zoomScale = (zoomScale * zoom).coerceIn(1f, 2.5f)
                        if (zoomScale > 1.05f) fillMode = false
                    }
                }
            },
    ) {
        val effectiveScale = if (fillMode) 1.24f else zoomScale
        AndroidView(
            factory = { ctx ->
                VLCVideoLayout(ctx).apply {
                    if (!holder.viewsAttached) {
                        runCatching {
                            holder.player.attachViews(this, null, true, false)
                            holder.viewsAttached = true
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = effectiveScale
                    scaleY = effectiveScale
                },
            onRelease = {
                if (holder.viewsAttached) {
                    runCatching { holder.player.detachViews() }
                    holder.viewsAttached = false
                }
            },
        )

        // Startup / buffering overlay before first frame or during error
        if (!engineReady && errorMessage == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.86f))
                    .statusBarsPadding()
                    .safeDrawingPadding()
                    .padding(24.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.TopStart).size(48.dp).background(Color.White.copy(alpha = 0.14f), CircleShape),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Column(
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = Color(0xFFFFA056), strokeWidth = 3.dp, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        statusLog,
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            statsText,
                            color = Color(0xFFFFA056),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (!TorrentHelpers.openMagnetExternally(context, source)) {
                                    Toast.makeText(context, "Nenhum app externo compatível encontrado.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Filled.OpenInNew, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Externo", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Magnet", source))
                                Toast.makeText(context, "Link magnet copiado!", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Filled.ContentCopy, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copiar", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        } else if (errorMessage != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFF060608).copy(alpha = 0.94f))
                    .statusBarsPadding()
                    .safeDrawingPadding()
                    .padding(28.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.TopStart).size(48.dp).background(Color.White.copy(alpha = 0.14f), CircleShape),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Column(
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    Text(
                        errorMessage.orEmpty(),
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = {
                            errorMessage = null
                            engineReady = false
                            isBuffering = true
                            statusLog = "Reconectando..."
                            retryNonce++
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Text("Tentar novamente", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            if (!TorrentHelpers.openMagnetExternally(context, source)) {
                                Toast.makeText(context, "Nenhum app de torrent encontrado.", Toast.LENGTH_LONG).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Filled.OpenInNew, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Abrir em player externo", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            // In-playback buffering spinner
            if (isBuffering) {
                Box(Modifier.align(Alignment.Center)) {
                CircularProgressIndicator(color = Color(0xFFFFA056), strokeWidth = 3.dp, modifier = Modifier.size(44.dp))
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.78f),
                            0.28f to Color.Transparent,
                            0.70f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.88f),
                        )
                    )
                    .statusBarsPadding()
                    .safeDrawingPadding(),
            ) {
                // Top bar + live stats HUD
                Column(
                    modifier = Modifier.align(Alignment.TopStart).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(46.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                title,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (fileLabel.isNotBlank()) {
                                Text(
                                    fileLabel,
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val tracks = holder.player.audioTracks
                                currentAudioTrack = if (useExternalAudio) EXTERNAL_AUDIO_TRACK_ID else holder.player.audioTrack
                                val nativeList = tracks
                                    ?.filter { it.id >= 0 }
                                    ?.map { TrackOption(it.id, it.name ?: "Faixa ${it.id}") }
                                    .orEmpty()
                                audioTracks = if (hasExternalAudio) {
                                    nativeList + TrackOption(EXTERNAL_AUDIO_TRACK_ID, "🇧🇷 Áudio Extra (PT-BR Externo)")
                                } else {
                                    nativeList
                                }
                                showAudioMenu = !showAudioMenu
                                showSubtitleMenu = false
                            },
                            modifier = Modifier.size(44.dp).background(
                                if (useExternalAudio) Color(0xFF30D158).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
                                CircleShape,
                            ),
                        ) {
                            Icon(
                                Icons.Filled.Audiotrack,
                                "Áudio",
                                tint = if (useExternalAudio) Color(0xFF5CE67E) else Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val tracks = holder.player.spuTracks
                                currentSubtitleTrack = holder.player.spuTrack
                                subtitleTracks = tracks
                                    ?.filter { it.id >= 0 }
                                    ?.map { TrackOption(it.id, it.name ?: "Legenda ${it.id}") }
                                    .orEmpty()
                                showSubtitleMenu = !showSubtitleMenu
                                showAudioMenu = false
                            },
                            modifier = Modifier.size(44.dp).background(Color.White.copy(alpha = 0.14f), CircleShape),
                        ) {
                            Icon(Icons.Filled.Subtitles, "Legendas", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable {
                                    fillMode = !fillMode
                                    zoomScale = 1f
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.FitScreen, "Ajustar", tint = Color.White, modifier = Modifier.size(18.dp))
                            Text(
                                when {
                                    zoomScale > 1.04f -> String.format(Locale.US, "%.1fx", zoomScale)
                                    fillMode -> "Preencher"
                                    else -> "Ajustar"
                                },
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            statsText,
                            color = Color(0xFFFFA056),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Center play / -10 / +10
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { seekToTimeMs(positionMs - 10_000L) },
                        modifier = Modifier.size(54.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                    ) {
                        Icon(Icons.Filled.Replay10, "Voltar 10s", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    IconButton(
                        onClick = {
                            if (holder.player.isPlaying) {
                                holder.player.pause()
                                isPlaying = false
                            } else {
                                holder.player.play()
                                isPlaying = true
                            }
                        },
                        modifier = Modifier.size(70.dp).background(Color.White, CircleShape),
                    ) {
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            "Play/Pause",
                            tint = Color.Black,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    IconButton(
                        onClick = { seekToTimeMs(positionMs + 10_000L) },
                        modifier = Modifier.size(54.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                    ) {
                        Icon(Icons.Filled.Forward10, "Avançar 10s", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }

                // Bottom seekbar + time + speed + optional external audio sync
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    if (useExternalAudio && audioExo != null) {
                        ExternalAudioSyncBar(
                            offsetMs = offsetMs,
                            onAdjust = { delta ->
                                offsetMs += delta
                                val targetAudio = (positionMs + offsetMs).coerceAtLeast(0L)
                                audioExo.seekTo(targetAudio)
                            },
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
                    val displayMs = if (isDraggingSlider) sliderDragMs.toLong() else positionMs
                    Slider(
                        value = displayMs.toFloat().coerceIn(0f, safeDuration),
                        valueRange = 0f..safeDuration,
                        onValueChange = { v ->
                            isDraggingSlider = true
                            sliderDragMs = v
                        },
                        onValueChangeFinished = {
                            val target = sliderDragMs.toLong()
                            isDraggingSlider = false
                            seekToTimeMs(target)
                            audioExo?.seekTo((target + offsetMs).coerceAtLeast(0L))
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFFFA056),
                            activeTrackColor = Color(0xFFFFA056),
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${formatMillis(displayMs)} / ${formatMillis(durationMs)}",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable {
                                    speedIndex = (speedIndex + 1) % speeds.size
                                    runCatching { holder.player.setRate(speeds[speedIndex]) }
                                    audioExo?.setPlaybackSpeed(speeds[speedIndex])
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Filled.Speed, "Velocidade", tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("${speeds[speedIndex]}x", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Audio / Subtitle picker overlays
        if (showAudioMenu) {
            TrackPickerOverlay(
                title = "Áudio",
                tracks = audioTracks,
                selectedId = currentAudioTrack,
                includeOff = false,
                emptyText = "Nenhuma faixa de áudio adicional.",
                onSelect = { id ->
                    if (id == EXTERNAL_AUDIO_TRACK_ID && audioExo != null) {
                        useExternalAudio = true
                        holder.player.volume = 0
                        audioExo.volume = 1f
                        audioExo.seekTo((positionMs + offsetMs).coerceAtLeast(0L))
                        audioExo.playWhenReady = isPlaying && !isBuffering
                    } else {
                        useExternalAudio = false
                        holder.player.volume = 100
                        audioExo?.volume = 0f
                        audioExo?.playWhenReady = false
                        runCatching { holder.player.setAudioTrack(id) }
                    }
                    currentAudioTrack = id
                    showAudioMenu = false
                },
                onDismiss = { showAudioMenu = false },
                modifier = Modifier.align(Alignment.Center),
            )
        }
        if (showSubtitleMenu) {
            TrackPickerOverlay(
                title = "Legendas",
                tracks = subtitleTracks,
                selectedId = currentSubtitleTrack,
                includeOff = true,
                emptyText = "Nenhuma legenda embutida.",
                onSelect = { id ->
                    runCatching { holder.player.setSpuTrack(id) }
                    currentSubtitleTrack = id
                    showSubtitleMenu = false
                },
                onDismiss = { showSubtitleMenu = false },
                modifier = Modifier.align(Alignment.Center),
            )
        }
        }
    }
}

@Composable
private fun TrackPickerOverlay(
    title: String,
    tracks: List<TrackOption>,
    selectedId: Int,
    includeOff: Boolean,
    emptyText: String,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(horizontal = 28.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF14151B).copy(alpha = 0.96f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, "Fechar", tint = Color.White.copy(alpha = 0.8f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (includeOff) {
                TrackPickerRow(
                    label = "Desligado",
                    selected = selectedId == -1,
                    onClick = { onSelect(-1) },
                )
            }
            if (tracks.isEmpty()) {
                Text(
                    emptyText,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            } else {
                tracks.forEach { tr ->
                    TrackPickerRow(
                        label = tr.name,
                        selected = tr.id == selectedId,
                        onClick = { onSelect(tr.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackPickerRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0xFFFFA056).copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (selected) Color(0xFFFFA056) else Color.White,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(Icons.Filled.Check, null, tint = Color(0xFFFFA056), modifier = Modifier.size(18.dp))
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun YouTubeEmbedPlayer(videoId: String, title: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var paused by remember(videoId) { mutableStateOf(false) }
    var muted by remember(videoId) { mutableStateOf(false) }
    var isPlaying by remember(videoId) { mutableStateOf(false) }
    var controlsVisible by remember(videoId) { mutableStateOf(true) }
    var embedError by remember(videoId) { mutableStateOf<String?>(null) }

    // Resolve YouTube videoId to a DIRECT MP4/HLS stream so trailers run inside BRPlay's own ExoPlayer!
    var resolvedYt by remember(videoId) { mutableStateOf<ResolvedYouTubeStream?>(null) }
    var ytResolveDone by remember(videoId) { mutableStateOf(false) }
    var directYtFailed by remember(videoId) { mutableStateOf(false) }

    LaunchedEffect(videoId) {
        ytResolveDone = false
        directYtFailed = false
        resolvedYt = YouTubeStreamResolver.resolve(videoId)
        ytResolveDone = true
    }

    val useNativeExo = resolvedYt != null && !directYtFailed
    val useYtWebFallback = ytResolveDone && (resolvedYt == null || directYtFailed)

    val directExo = remember(resolvedYt, useNativeExo) {
        val stream = resolvedYt
        if (!useNativeExo || stream == null) null else {
            val factory = buildHeaderDataSourceFactory(
                rawUrl = stream.url,
                userAgentOverride = stream.userAgent,
                refererOverride = stream.referer,
            )
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(factory))
                .build()
                .apply {
                    setMediaItem(MediaItem.fromUri(stream.url))
                    repeatMode = Player.REPEAT_MODE_OFF
                    volume = if (muted) 0f else 1f
                    addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) {
                            isPlaying = playing
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            directYtFailed = true
                        }
                    })
                    prepare()
                    playWhenReady = !paused
                }
        }
    }
    DisposableEffect(directExo) {
        val activity = context.findActivity()
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            directExo?.release()
        }
    }
    LaunchedEffect(directExo, muted, paused) {
        directExo?.volume = if (muted) 0f else 1f
        directExo?.playWhenReady = !paused
    }

    var position by remember(videoId) { mutableLongStateOf(0L) }
    var duration by remember(videoId) { mutableLongStateOf(1L) }
    var speedIndex by remember(videoId) { mutableIntStateOf(0) }
    val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)
    var zoomScale by remember(videoId) { mutableFloatStateOf(1f) }

    LaunchedEffect(directExo) {
        while (directExo != null) {
            position = directExo.currentPosition.coerceAtLeast(0L)
            duration = directExo.duration.coerceAtLeast(1L)
            isPlaying = directExo.isPlaying
            delay(300)
        }
    }

    var showLiveYtVideo by remember(videoId, directYtFailed) { mutableStateOf(false) }
    LaunchedEffect(isPlaying, paused, embedError, useYtWebFallback) {
        if (useYtWebFallback && isPlaying && !paused && embedError == null) {
            delay(950)
            showLiveYtVideo = true
        } else {
            showLiveYtVideo = false
        }
    }

    LaunchedEffect(controlsVisible, paused) {
        if (controlsVisible && !paused) {
            delay(4000)
            controlsVisible = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { controlsVisible = !controlsVisible })
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (zoom != 1f) zoomScale = (zoomScale * zoom).coerceIn(1f, 2.5f)
                }
            },
    ) {
        if (useNativeExo && directExo != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = directExo
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
                update = { view ->
                    if (view.player !== directExo) view.player = directExo
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                    },
            )
        } else if (!ytResolveDone) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = Color(0xFFFFA056), strokeWidth = 3.dp, modifier = Modifier.size(44.dp))
                    Text("Extraindo vídeo direto do trailer...", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                }
            }
        } else if (embedError != null) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Este vídeo restringiu reprodução embutida ($embedError).",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = {
                        runCatching {
                            val intent = android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                Uri.parse("https://www.youtube.com/watch?v=$videoId"),
                            )
                            context.startActivity(intent)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF453A)),
                ) {
                    Text("Abrir no YouTube", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            // Fallback WebView only when direct stream extraction fails
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { clip = true },
            ) {
                NativeYouTubePlayer(
                    videoId = videoId,
                    muted = muted,
                    paused = paused,
                    loop = false,
                    onPlayingChange = { playing -> isPlaying = playing },
                    onError = { err -> embedError = err.name },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.56f
                            scaleY = 1.56f
                        },
                )
            }
            AnimatedVisibility(
                visible = !showLiveYtVideo || paused,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0A0B0F)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!paused) {
                        CircularProgressIndicator(
                            color = Color(0xFFFFA056),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible || paused,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.80f),
                            0.28f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.84f),
                        )
                    )
                    .statusBarsPadding()
                    .safeDrawingPadding(),
            ) {
                Row(
                    modifier = Modifier.align(Alignment.TopStart).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            title,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (useNativeExo) Color(0xFF30D158) else Color(0xFFFF453A))
                            )
                            Text(
                                text = if (useNativeExo) "Origem: ${resolvedYt!!.sourceLabel}" else "Origem: YouTube (Player BRPlay)",
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    IconButton(
                        onClick = { muted = !muted },
                        modifier = Modifier.size(46.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                    ) {
                        Icon(
                            if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            "Som",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (useNativeExo && directExo != null) {
                        IconButton(
                            onClick = { directExo.seekTo((directExo.currentPosition - 10_000L).coerceAtLeast(0L)) },
                            modifier = Modifier.size(54.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                        ) {
                            Icon(Icons.Filled.Replay10, "Voltar 10s", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                    IconButton(
                        onClick = { paused = !paused },
                        modifier = Modifier
                            .size(74.dp)
                            .background(Color.White.copy(alpha = 0.92f), CircleShape),
                    ) {
                        Icon(
                            if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            "Play/Pause",
                            tint = Color.Black,
                            modifier = Modifier.size(42.dp),
                        )
                    }
                    if (useNativeExo && directExo != null) {
                        IconButton(
                            onClick = { directExo.seekTo((directExo.currentPosition + 10_000L).coerceAtMost(duration)) },
                            modifier = Modifier.size(54.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                        ) {
                            Icon(Icons.Filled.Forward10, "Avançar 10s", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                }

                if (useNativeExo && directExo != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Slider(
                            value = position.toFloat().coerceIn(0f, duration.toFloat()),
                            valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                            onValueChange = { v -> directExo.seekTo(v.toLong()) },
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFFFA056),
                                activeTrackColor = Color(0xFFFFA056),
                                inactiveTrackColor = Color.White.copy(alpha = 0.30f),
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${formatMillis(position)} / ${formatMillis(duration)}",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .clickable {
                                        speedIndex = (speedIndex + 1) % speeds.size
                                        directExo.setPlaybackSpeed(speeds[speedIndex])
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Filled.Speed, "Velocidade", tint = Color.White, modifier = Modifier.size(18.dp))
                                Text("${speeds[speedIndex]}x", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
