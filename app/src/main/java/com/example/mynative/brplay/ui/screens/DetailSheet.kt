@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.mynative.brplay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import com.example.mynative.brplay.ui.components.Badge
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
    ) {
        LazyColumn(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    AsyncImage(
                        model = movie.imageUrl,
                        contentDescription = movie.title,
                        modifier = Modifier
                            .width(114.dp)
                            .aspectRatio(0.667f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(movie.title, color = TextHigh, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (movie.year.isNotBlank()) Badge(movie.year, Color(0xFF0A84FF))
                            if (movie.rating.isNotBlank()) Badge("★ ${movie.rating}", Color(0xFF2C2C34))
                            if (movie.isDubbed) Badge("DUB", Color(0xFFE67E22))
                            if (movie.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                        }
                        if (movie.genre.isNotBlank()) {
                            Text(movie.genre, color = TextMid, fontSize = 13.5.sp)
                        }
                        val url = movie.firstPlayableUrl()
                        Button(
                            onClick = { if (url != null) onPlay(url, movie.title) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(46.dp).padding(top = 4.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                            Text("Assistir", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
            if (movie.description.isNotBlank()) {
                item {
                    Text(
                        movie.description,
                        color = Color(0xFFD5D5DB),
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
            if (movie.episodes.isNotEmpty()) {
                item {
                    Text("Episódios", color = TextHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                }
                items(movie.episodes) { ep -> EpisodeRow(ep) { label, uri -> onPlay(uri, label) } }
            }
            item {
                val missing = movie.firstPlayableUrl() == null
                if (missing) {
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RedNetflix.copy(alpha = 0.14f))
                            .border(0.7.dp, RedNetflix.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    ) {
                        Text(
                            "Este título ainda não tem link de vídeo, magnet ou torrent salvo.",
                            color = Color(0xFFFFB3B3),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(ep: Episode, onPlay: (String, String) -> Unit) {
    val label = "${ep.title.ifBlank { "Episódio ${ep.number}" }} · T${ep.season} E${ep.number}"
    val playable = ep.videoUrls.firstOrNull { it.isNotBlank() } ?: ep.magnetUri ?: ep.torrentUrl
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1C1C22))
            .border(0.7.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = TextHigh, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (ep.description.isNotBlank()) Text(ep.description, color = TextMid, fontSize = 12.5.sp, modifier = Modifier.padding(top = 2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 6.dp)) {
                if (ep.isDubbed) Badge("DUB", Color(0xFFE67E22))
                if (ep.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                if (!ep.magnetUri.isNullOrBlank() || !ep.torrentUrl.isNullOrBlank()) Badge("TORRENT", RedNetflix)
            }
        }
        if (playable != null) {
            Button(
                onClick = { onPlay(playable, label) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                modifier = Modifier.size(44.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(22.dp))
            }
        }
    }
}
