package com.example.mynative.brplay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.AppData
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.components.SectionHeader
import com.example.mynative.brplay.ui.theme.RedNetflix
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid

@Composable
fun HomeScreen(
    data: AppData,
    profile: Profile?,
    onOpen: (Movie) -> Unit,
    onPlay: (Movie) -> Unit,
    onAdmin: () -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("BRPlay", color = RedNetflix, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAdmin) {
                        Icon(Icons.Filled.AdminPanelSettings, "Admin", tint = Color.White.copy(alpha = 0.7f))
                    }
                    if (profile != null) AvatarTile(profile.avatar, profile.colorIndex, profile.name, size = 34)
                }
            }
        }
        item { BannerHero(data, onOpen, onPlay) }
        items(data.carousels.size) { i ->
            val row = data.carousels[i]
            if (row.movies.isNotEmpty()) {
                SectionHeader(row.name)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                ) {
                    items(row.movies, key = { it.id ?: it.title }) { movie ->
                        MovieCard(movie, onClick = { onOpen(movie) })
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
        if (data.carousels.all { it.movies.isEmpty() }) {
            item {
                Box(Modifier.fillMaxSize().padding(36.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Catálogo vazio", color = TextHigh, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Use o Painel Admin para cadastrar títulos ou buscar no TMDB.", color = TextMid, modifier = Modifier.padding(top = 8.dp))
                        Button(onClick = onAdmin, colors = ButtonDefaults.buttonColors(containerColor = RedNetflix)) {
                            Icon(Icons.Filled.AdminPanelSettings, null); Text("Painel Admin", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerHero(data: AppData, onOpen: (Movie) -> Unit, onPlay: (Movie) -> Unit) {
    val feature = data.carousels.firstOrNull { it.movies.isNotEmpty() }?.movies?.firstOrNull()
    Box(
        Modifier.fillMaxWidth().height(430.dp).padding(bottom = 18.dp),
    ) {
        val image = data.banner.imageUrl.ifBlank { feature?.imageUrl.orEmpty() }
        if (image.isNotBlank()) {
            AsyncImage(image, "Banner", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(Color(0xFF16161C)))
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f)))
            )
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                data.banner.title.ifBlank { feature?.title ?: "Em destaque" },
                color = TextHigh, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold,
            )
            Text(
                data.banner.subtitle.ifBlank { feature?.description ?: "" },
                color = TextMid, fontSize = 13.sp, maxLines = 2,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val target = feature
                Button(
                    onClick = { if (target != null) onPlay(target) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.Black)
                    Text("Assistir", color = Color.Black, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                }
                Button(
                    onClick = { if (target != null) onOpen(target) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.18f)),
                ) {
                    Icon(Icons.Filled.Info, null, tint = Color.White)
                    Text("Detalhes", color = Color.White, modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
    }
}
