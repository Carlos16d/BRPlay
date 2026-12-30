@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.mynative.brplay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.Episode
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.firstPlayableUrl
import com.example.mynative.brplay.data.looksLikeTorrent
import com.example.mynative.brplay.ui.components.Badge
import com.example.mynative.brplay.ui.theme.BlueAccent
import com.example.mynative.brplay.ui.theme.RedNetflix
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid

@Composable
fun DetailSheet(
    movie: Movie,
    onDismiss: () -> Unit,
    onPlay: (String, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color(0xFF15151B)) {
        LazyColumn(Modifier.padding(horizontal = 18.dp).padding(bottom = 28.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    AsyncImage(
                        movie.imageUrl, movie.title,
                        Modifier.width(110.dp).aspectRatio(0.667f).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(movie.title, color = TextHigh, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (movie.year.isNotBlank()) Badge(movie.year, BlueAccent)
                            if (movie.rating.isNotBlank()) Badge("★ ${movie.rating}", BlueAccent)
                            if (movie.isDubbed) Badge("DUBLADO", Color(0xFFE67E22))
                            if (movie.isSubtitled) Badge("LEGENDADO", Color(0xFF8E44AD))
                        }
                        Text(movie.genre, color = TextMid, fontSize = 13.sp)
                        val url = movie.firstPlayableUrl()
                        Button(
                            onClick = { if (url != null) onPlay(url, movie.title) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, tint = Color.Black)
                            Text("Assistir", color = Color.Black, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
            item {
                Text(movie.description, color = TextMid, fontSize = 14.sp, modifier = Modifier.padding(top = 14.dp))
            }
            if (movie.episodes.isNotEmpty()) {
                item {
                    Text("Episódios", color = TextHigh, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 12.dp))
                }
                items(movie.episodes) { ep -> EpisodeRow(ep) { label, uri -> onPlay(uri, label) } }
            }
            item {
                val missing = movie.firstPlayableUrl() == null
                if (missing) {
                    Spacer(Modifier.height(10.dp))
                    Text("Este título ainda não tem link de vídeo/magnet/torrent salvo.", color = Color(0xFFFFB3B3), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(ep: Episode, onPlay: (String, String) -> Unit) {
    val label = "${ep.title.ifBlank { "Episódio ${ep.number}" }} · T${ep.season} E${ep.number}"
    val playable = ep.videoUrls.firstOrNull { it.isNotBlank() } ?: ep.magnetUri ?: ep.torrentUrl
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, color = TextHigh, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (ep.description.isNotBlank()) Text(ep.description, color = TextMid, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 5.dp)) {
                    if (ep.isDubbed) Badge("DUB", Color(0xFFE67E22))
                    if (ep.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                    if (!ep.magnetUri.isNullOrBlank() || !ep.torrentUrl.isNullOrBlank()) Badge("TORRENT", RedNetflix)
                }
            }
            if (playable != null) {
                Button(onClick = { onPlay(playable, label) }, colors = ButtonDefaults.buttonColors(containerColor = BlueAccent)) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.Black)
                }
            }
        }
    }
}
