package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.ui.components.Badge
import com.example.mynative.brplay.ui.components.GlassSurface
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.components.SectionHeader
import com.example.mynative.brplay.ui.components.TopBlurHeader
import com.example.mynative.brplay.ui.components.liquidBackdropSource
import com.example.mynative.brplay.ui.components.rememberLiquidBackdropState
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
    val newsBackdrop = rememberLiquidBackdropState()

    var prevIdx by remember { mutableIntStateOf(0) }
    var prevOff by remember { mutableIntStateOf(0) }
    val scrollKey by remember { derivedStateOf { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset } }
    val headerScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 16 }
    }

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

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // 1) Scrolling content recorded for real top blur header
        AnimatedContent(
            targetState = activeFilter,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInVertically(initialOffsetY = { it / 24 }, animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)))
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "newsTabContent",
        ) { tabFilter ->
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 128.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .liquidBackdropSource(newsBackdrop),
            ) {
                item {
                    Box(Modifier.fillMaxWidth().statusBarsPadding().height(114.dp))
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
                    itemsIndexed(filtered, key = { idx, m -> "$tabFilter-${m.id ?: m.title}-$idx" }) { idx, movie ->
                        val saved = reminders.contains(movie.title)
                        val bellRotation by animateFloatAsState(
                            targetValue = if (saved) 18f else 0f,
                            animationSpec = spring(dampingRatio = 0.22f, stiffness = 500f),
                            label = "bellShake",
                        )

                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF141418))
                                .border(0.75.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(24.dp))
                                .clickable { onOpen(movie) },
                        ) {
                            Box(Modifier.fillMaxWidth().height(236.dp).background(Color(0xFF1C1C22))) {
                                if (movie.imageUrl.isNotBlank()) {
                                    AsyncImage(movie.imageUrl, movie.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                }
                                Box(
                                    Modifier.fillMaxSize().background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.55f to Color.Black.copy(alpha = 0.12f),
                                            1.0f to Color(0xFF141418),
                                        )
                                    )
                                )
                                if (tabFilter.startsWith("Top 10")) {
                                    Text(
                                        String.format("%02d", idx + 1),
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 46.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
                                    )
                                }
                                // Crisp high-contrast play button circle
                                Box(
                                    Modifier
                                        .size(62.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.56f))
                                        .border(1.4.dp, Color.White.copy(alpha = 0.90f), CircleShape)
                                        .clickable { onPlay(movie) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.PlayArrow, "Assistir", tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                                Row(
                                    Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (movie.resolution.isNotBlank()) Badge(movie.resolution.uppercase(), Color(0xFF0A84FF))
                                    if (movie.year.isNotBlank()) Badge(movie.year, Color.White.copy(alpha = 0.20f))
                                    if (movie.isDubbed) Badge("DUB", Color(0xFFE67E22))
                                    if (movie.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                                }
                            }

                            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(movie.title, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (movie.description.isNotBlank()) {
                                    Text(movie.description, color = Color(0xFFD1D1D6), fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onPlay(movie) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                        modifier = Modifier.height(44.dp),
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(19.dp))
                                        Text("Assistir", color = Color.Black, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                                    }
                                    GlassSurface(
                                        modifier = Modifier
                                            .height(44.dp)
                                            .clickable {
                                                if (saved) reminders.remove(movie.title) else reminders.add(movie.title)
                                            },
                                        shape = CircleShape,
                                        cornerRadius = 22.dp,
                                        glassOpacity = if (saved) 75 else glassOpacity,
                                        backdrop = null,
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                if (saved) Icons.Filled.Check else Icons.Filled.Notifications,
                                                null,
                                                tint = if (saved) Color(0xFF30D158) else Color.White,
                                                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = bellRotation },
                                            )
                                            Text(
                                                if (saved) "Salvo" else "Avisar-me",
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2) Fixed pinned header with live blurred fade behind status bar & filter chips
        TopBlurHeader(
            backdrop = newsBackdrop,
            glassOpacity = glassOpacity,
            scrolled = headerScrolled,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 8.dp, bottom = 14.dp),
            ) {
                Text(
                    "Novidades",
                    color = TextHigh,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    items(NEWS_FILTERS) { label ->
                        val active = activeFilter == label
                        if (active) {
                            Box(
                                Modifier
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable { activeFilter = label }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    if (label == "Todo mundo assistindo") {
                                        Icon(Icons.Filled.Whatshot, null, tint = RedNetflix, modifier = Modifier.size(16.dp))
                                    }
                                    Text(label, color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        } else {
                            GlassSurface(
                                modifier = Modifier.height(38.dp).clickable { activeFilter = label },
                                shape = CircleShape,
                                cornerRadius = 19.dp,
                                glassOpacity = glassOpacity,
                                blurDp = 18.dp,
                                refractionDp = 10.dp,
                                backdrop = newsBackdrop,
                            ) {
                                Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                    Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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
        contentPadding = PaddingValues(bottom = 128.dp),
        modifier = Modifier.fillMaxSize().background(Color.Black).statusBarsPadding(),
    ) {
        item {
            Text(
                "Buscar",
                color = TextHigh,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 6.dp),
            )
        }
        item {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(52.dp),
                shape = CircleShape,
                cornerRadius = 26.dp,
                glassOpacity = glassOpacity,
                backdrop = null,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.Search, null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(21.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text("Séries, filmes ou gêneros...", color = TextMid, fontSize = 15.5.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQuery,
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.5.sp),
                            cursorBrush = SolidColor(Color(0xFF0A84FF)),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Filled.Close,
                            "Limpar",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(19.dp).clickable { onQuery("") },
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
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                )
            }
        }
    }
}
