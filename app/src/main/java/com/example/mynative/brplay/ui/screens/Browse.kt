package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import com.example.mynative.brplay.ui.theme.RedNetflix

private val NEWS_FILTERS = listOf("Em breve", "Todo mundo assistindo", "Top 10 Séries", "Top 10 Filmes")

@Composable
fun NewsScreen(
    movies: List<Movie>,
    glassOpacity: Int = 26,
    onOpen: (Movie) -> Unit,
    onPlay: (Movie) -> Unit = onOpen,
    onCompactChange: (Boolean) -> Unit = {},
) {
    val palette = LocalBrPlayPalette.current
    var activeFilter by remember { mutableStateOf(NEWS_FILTERS.first()) }
    val reminders = remember { mutableStateListOf<String>() }
    val listState = rememberLazyListState()

    var prevIdx by remember { mutableIntStateOf(0) }
    var prevOff by remember { mutableIntStateOf(0) }
    var headerVisible by remember { mutableStateOf(true) }

    val scrollKey by remember { derivedStateOf { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset } }

    LaunchedEffect(scrollKey) {
        val (idx, off) = scrollKey
        val atTop = idx == 0 && off <= 8
        val scrollingDown = idx > prevIdx || (idx == prevIdx && off > prevOff + 6)
        val scrollingUp = idx < prevIdx || (idx == prevIdx && off < prevOff - 10)

        when {
            atTop -> {
                headerVisible = true
                onCompactChange(false)
            }
            scrollingDown -> {
                headerVisible = false
                onCompactChange(true)
            }
            scrollingUp -> {
                headerVisible = true
                onCompactChange(false)
            }
        }
        prevIdx = idx
        prevOff = off
    }

    val filtered = remember(movies, activeFilter) {
        when (activeFilter) {
            "Em breve" -> movies.filter { it.isNew || it.hasNewEpisodes || it.pageName.equals("Novidades", true) }.ifEmpty { movies }
            "Top 10 Séries" -> movies.filter { it.episodes.isNotEmpty() || it.mediaType == "tv" || it.section.contains("Série", true) }.ifEmpty { movies }.take(10)
            "Top 10 Filmes" -> movies.filter { it.episodes.isEmpty() && it.mediaType != "tv" }.ifEmpty { movies }.take(10)
            else -> movies
        }
    }

    Box(Modifier.fillMaxSize().background(palette.bg)) {
        // Single-pass scrolling content (MainActivity records ONCE per frame — super fluid!)
        AnimatedContent(
            targetState = activeFilter,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(
                    initialOffsetY = { it / 28 },
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                )) togetherWith fadeOut(tween(140))
            },
            label = "newsTabContent",
        ) { tabFilter ->
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 128.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg),
            ) {
                item {
                    Box(Modifier.fillMaxWidth().statusBarsPadding().height(110.dp))
                }

                if (filtered.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "Nenhum título ainda. Adicione filmes e séries pelo Painel Admin.",
                                color = palette.textMid,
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
                                .background(palette.card)
                                .border(0.75.dp, palette.divider, RoundedCornerShape(24.dp))
                                .clickable { onOpen(movie) },
                        ) {
                            Box(Modifier.fillMaxWidth().height(236.dp).background(palette.inputBg)) {
                                if (movie.imageUrl.isNotBlank()) {
                                    AsyncImage(movie.imageUrl, movie.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                }
                                Box(
                                    Modifier.fillMaxSize().background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.56f to Color.Black.copy(alpha = 0.14f),
                                            1.0f to palette.card,
                                        )
                                    )
                                )
                                if (tabFilter.startsWith("Top 10")) {
                                    Text(
                                        String.format("%02d", idx + 1),
                                        color = Color.White.copy(alpha = 0.90f),
                                        fontSize = 46.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
                                    )
                                }
                                Box(
                                    Modifier
                                        .size(62.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.56f))
                                        .border(1.4.dp, Color.White.copy(alpha = 0.92f), CircleShape)
                                        .clickable { onPlay(movie) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.PlayArrow, "Assistir", tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                                Row(
                                    Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (movie.resolution.isNotBlank()) Badge(movie.resolution.uppercase(), palette.accent)
                                    if (movie.year.isNotBlank()) Badge(movie.year, Color.Black.copy(alpha = 0.48f))
                                    if (movie.isDubbed) Badge("DUB", Color(0xFFE67E22))
                                    if (movie.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                                }
                            }

                            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(movie.title, color = palette.textHigh, fontSize = 23.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (movie.description.isNotBlank()) {
                                    Text(movie.description, color = palette.textMid, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onPlay(movie) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (palette.isLight) palette.textHigh else Color.White,
                                        ),
                                        modifier = Modifier.height(44.dp),
                                    ) {
                                        val fg = if (palette.isLight) Color.White else Color.Black
                                        Icon(Icons.Filled.PlayArrow, null, tint = fg, modifier = Modifier.size(19.dp))
                                        Text("Assistir", color = fg, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                                    }
                                    GlassSurface(
                                        modifier = Modifier
                                            .height(44.dp)
                                            .clickable {
                                                if (saved) reminders.remove(movie.title) else reminders.add(movie.title)
                                            },
                                        shape = CircleShape,
                                        cornerRadius = 22.dp,
                                        glassOpacity = if (saved) 68 else glassOpacity,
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
                                                tint = if (saved) Color(0xFF30D158) else palette.textHigh,
                                                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = bellRotation },
                                            )
                                            Text(
                                                if (saved) "Salvo" else "Avisar-me",
                                                color = palette.textHigh,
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

        // Instant scroll-hide header (disappears smoothly on ANY tiny downward scroll!)
        AnimatedVisibility(
            visible = headerVisible,
            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { -it / 2 }, animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)),
            exit = fadeOut(tween(130)) + slideOutVertically(targetOffsetY = { -it / 2 }, animationSpec = tween(150)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to palette.bg.copy(alpha = 0.90f),
                            0.78f to palette.bg.copy(alpha = 0.56f),
                            1.0f to Color.Transparent,
                        )
                    )
                    .statusBarsPadding()
                    .padding(top = 8.dp, bottom = 14.dp),
            ) {
                Text(
                    "Novidades",
                    color = palette.textHigh,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(10.dp))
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
                                    .background(if (palette.isLight) palette.textHigh else Color.White)
                                    .clickable { activeFilter = label }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    if (label == "Todo mundo assistindo") {
                                        Icon(Icons.Filled.Whatshot, null, tint = RedNetflix, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        label,
                                        color = if (palette.isLight) Color.White else Color.Black,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        } else {
                            GlassSurface(
                                modifier = Modifier.height(38.dp).clickable { activeFilter = label },
                                shape = CircleShape,
                                cornerRadius = 19.dp,
                                glassOpacity = glassOpacity,
                                backdrop = null,
                            ) {
                                Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                    Text(label, color = palette.textHigh, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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
    glassOpacity: Int = 26,
    localResults: List<Movie>,
    tmdbResults: List<Movie>,
    onQuery: (String) -> Unit,
    onOpen: (Movie) -> Unit,
) {
    val palette = LocalBrPlayPalette.current

    LazyColumn(
        contentPadding = PaddingValues(bottom = 128.dp),
        modifier = Modifier.fillMaxSize().background(palette.bg).statusBarsPadding(),
    ) {
        item {
            Text(
                "Buscar",
                color = palette.textHigh,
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
                    Icon(Icons.Filled.Search, null, tint = palette.textMid, modifier = Modifier.size(21.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text("Séries, filmes ou gêneros...", color = palette.textMid, fontSize = 15.5.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQuery,
                            singleLine = true,
                            textStyle = TextStyle(color = palette.textHigh, fontSize = 15.5.sp),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Filled.Close,
                            "Limpar",
                            tint = palette.textMid,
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
                    color = palette.textMid,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }
        if (query.isBlank()) {
            item {
                Text(
                    "Digite o nome de um filme ou série para pesquisar.",
                    color = palette.textMid,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                )
            }
        }
    }
}
