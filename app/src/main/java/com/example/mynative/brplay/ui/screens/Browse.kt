package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.ui.components.GlassSurface
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.components.SectionHeader
import com.example.mynative.brplay.ui.theme.RedNetflix
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid

private val NEWS_FILTERS = listOf("Em breve", "Todo mundo assistindo", "Top 10 Séries", "Top 10 Filmes")

@Composable
fun NewsScreen(
    movies: List<Movie>,
    glassOpacity: Int = 38,
    onOpen: (Movie) -> Unit,
    onPlay: (Movie) -> Unit = onOpen,
    onCompactChange: (Boolean) -> Unit = {},
) {
    var activeFilter by remember { mutableStateOf(NEWS_FILTERS.first()) }
    val reminders = remember { mutableStateListOf<String>() }
    val listState = rememberLazyListState()

    var prevIdx by remember { mutableIntStateOf(0) }
    var prevOff by remember { mutableIntStateOf(0) }
    val scrollKey by remember { derivedStateOf { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset } }
    LaunchedEffect(scrollKey) {
        val (idx, off) = scrollKey
        if (idx == 0 && off < 60) onCompactChange(false)
        else if (idx > prevIdx || (idx == prevIdx && off > prevOff + 12)) onCompactChange(true)
        else if (idx < prevIdx || (idx == prevIdx && off < prevOff - 12)) onCompactChange(false)
        prevIdx = idx
        prevOff = off
    }

    val filtered = remember(movies, activeFilter) {
        when (activeFilter) {
            "Em breve" -> movies.filter { it.isNew || it.hasNewEpisodes }.ifEmpty { movies }
            "Top 10 Séries" -> movies.filter { it.episodes.isNotEmpty() || it.section.contains("Série", true) }.ifEmpty { movies }.take(10)
            "Top 10 Filmes" -> movies.filter { it.episodes.isEmpty() || it.section.contains("Filme", true) }.ifEmpty { movies }.take(10)
            else -> movies
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 120.dp),
        modifier = Modifier.fillMaxSize().background(Color.Black),
    ) {
        item {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp, bottom = 10.dp)) {
                Text(
                    "Novidades",
                    color = TextHigh,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(14.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    items(NEWS_FILTERS) { label ->
                        val active = activeFilter == label
                        if (active) {
                            Box(
                                Modifier
                                    .height(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable { activeFilter = label }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (label == "Todo mundo assistindo") {
                                        Icon(Icons.Filled.Whatshot, null, tint = RedNetflix, modifier = Modifier.size(16.dp))
                                    }
                                    Text(label, color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            GlassSurface(
                                modifier = Modifier.height(40.dp).clickable { activeFilter = label },
                                shape = CircleShape,
                                glassOpacity = glassOpacity,
                            ) {
                                Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                    Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "Nenhum título ainda. Adicione filmes e séries pelo Painel Admin.",
                        color = TextMid,
                        fontSize = 15.sp,
                    )
                }
            }
        } else {
            itemsIndexed(filtered, key = { idx, m -> "${activeFilter}-${m.id ?: m.title}-$idx" }) { idx, movie ->
                val saved = reminders.contains(movie.title)
                val bellRotation by animateFloatAsState(
                    targetValue = if (saved) 14f else 0f,
                    animationSpec = spring(dampingRatio = 0.25f, stiffness = 480f),
                    label = "bellShake",
                )

                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF141418))
                        .border(0.7.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(22.dp))
                        .clickable { onOpen(movie) },
                ) {
                    Box(Modifier.fillMaxWidth().height(230.dp).background(Color(0xFF1C1C22))) {
                        if (movie.imageUrl.isNotBlank()) {
                            AsyncImage(movie.imageUrl, movie.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                        if (activeFilter.startsWith("Top 10")) {
                            Text(
                                String.format("%02d", idx + 1),
                                color = Color.White.copy(alpha = 0.42f),
                                fontSize = 56.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                            )
                        }
                        GlassSurface(
                            modifier = Modifier
                                .size(58.dp)
                                .align(Alignment.Center)
                                .clickable { onPlay(movie) },
                            shape = CircleShape,
                            glassOpacity = glassOpacity,
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.PlayArrow, "Assistir", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                    }

                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(movie.title, color = RedNetflix, fontSize = 22.sp, fontWeight = FontWeight.Black)
                        if (movie.description.isNotBlank()) {
                            Text(movie.description, color = Color(0xFFD1D1D6), fontSize = 14.5.sp, maxLines = 3)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPlay(movie) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                modifier = Modifier.height(44.dp),
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                Text("Assistir", color = Color.Black, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                            }
                            GlassSurface(
                                modifier = Modifier
                                    .height(44.dp)
                                    .clickable {
                                        if (saved) reminders.remove(movie.title) else reminders.add(movie.title)
                                    },
                                shape = CircleShape,
                                glassOpacity = glassOpacity,
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 16.dp).fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        if (saved) Icons.Filled.Check else Icons.Filled.Notifications,
                                        null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = bellRotation },
                                    )
                                    Text(if (saved) "Salvo" else "Avisar-me", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    query: String,
    glassOpacity: Int = 38,
    localResults: List<Movie>,
    tmdbResults: List<Movie>,
    onQuery: (String) -> Unit,
    onOpen: (Movie) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 120.dp),
        modifier = Modifier.fillMaxSize().background(Color.Black).statusBarsPadding(),
    ) {
        item {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .height(54.dp),
                shape = CircleShape,
                glassOpacity = glassOpacity,
            ) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.Search, null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(22.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text("Buscar séries, filmes ou gêneros...", color = TextMid, fontSize = 15.5.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQuery,
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.5.sp),
                            cursorBrush = SolidColor(Color(0xFF2997FF)),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        if (localResults.isNotEmpty()) {
            item { SectionHeader("Meu catálogo") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                    items(localResults) { MovieCard(it, onClick = { onOpen(it) }) }
                }
            }
        }
        if (tmdbResults.isNotEmpty()) {
            item { Spacer(Modifier.height(14.dp)); SectionHeader("Resultados TMDB") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                    items(tmdbResults) { MovieCard(it, onClick = { onOpen(it) }) }
                }
            }
        }
        if (query.isNotBlank() && localResults.isEmpty() && tmdbResults.isEmpty()) {
            item {
                Text(
                    "Nenhum resultado encontrado.",
                    color = TextMid,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }
        if (query.isBlank()) {
            item {
                Text(
                    "Digite o nome de um filme ou série para pesquisar.",
                    color = TextMid,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                )
            }
        }
    }
}
