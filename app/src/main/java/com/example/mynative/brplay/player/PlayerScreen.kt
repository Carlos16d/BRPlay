package com.example.mynative.brplay.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.mynative.brplay.data.looksLikeTorrent
import kotlinx.coroutines.delay

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@androidx.compose.runtime.Composable
fun PlayerScreen(url: String, title: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val isTorrent = looksLikeTorrent(url)

    val exo = remember(url) {
        if (isTorrent) null else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = Player.REPEAT_MODE_OFF
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(exo) { onDispose { exo?.release() } }

    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(1L) }
    var playing by remember { mutableStateOf(true) }
    var speedIndex by remember { mutableStateOf(0) }
    val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)

    LaunchedEffect(exo?.isPlaying) {
        while (exo?.isPlaying == true) {
            position = exo.currentPosition
            duration = exo.duration.coerceAtLeast(1L)
            delay(500)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (exo != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exo
                        useController = false
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                Modifier.fillMaxSize().statusBarsPadding().safeDrawingPadding(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White)
                    }
                    Text(title, color = Color.White, fontSize = 15.sp, maxLines = 1, modifier = Modifier.padding(end = 12.dp))
                }
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Slider(
                        value = position.toFloat(),
                        valueRange = 0f..duration.toFloat(),
                        onValueChange = { exo.seekTo(it.toLong()) },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            playing = !playing
                            exo.playWhenReady = playing
                        }) {
                            Icon(
                                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                "Play/Pause", tint = Color.White,
                            )
                        }
                        IconButton(onClick = {
                            speedIndex = (speedIndex + 1) % speeds.size
                            exo.setPlaybackSpeed(speeds[speedIndex])
                        }) {
                            Icon(Icons.Filled.Speed, "Velocidade", tint = Color.White)
                            Text("${speeds[speedIndex]}x", color = Color.White, fontSize = 11.sp)
                        }
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White)
                }
                Text(title, color = Color.White, fontSize = 18.sp, modifier = Modifier.padding(12.dp))
                Text(
                    if (isTorrent) "Magnet/.torrent detectado. Conecte aqui o seu próprio motor de streaming torrent."
                    else "Nenhum stream direto disponível para este item.",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 14.sp,
                )
            }
        }
    }
}
