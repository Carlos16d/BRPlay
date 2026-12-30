package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.AppData
import com.example.mynative.brplay.data.Carousel
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.ui.components.Badge
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.components.SectionHeader
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import com.example.mynative.brplay.ui.theme.RedNetflix

private val DEFAULT_CATEGORIES = listOf(
    "Ação", "Animação", "Aventura", "Comédia", "Documentário", "Drama",
    "Ficção Científica", "Musical", "Policial", "Romance", "Suspense", "Terror",
)

@Composable
fun HomeScreen(
    data: AppData,
    glassOpacity: Int = 26,
    onOpen: (Movie) -> Unit,
    onPlay: (Movie) -> Unit,
    onAdmin: () -> Unit,
    onCompactChange: (Boolean) -> Unit = {},
    onCategoriesOpenChange: (Boolean) -> Unit = {},
) {
    val palette = LocalBrPlayPalette.current
    val listState = rememberLazyListState()
    var activeFilter by remember { mutableStateOf("home") }
    var activeCategory by remember { mutableStateOf("") }
    var categoriesOpen by remember { mutableStateOf(false) }

    var headerVisible by remember { mutableStateOf(true) }
    var prevIndex by remember { mutableIntStateOf(0) }
    var prevOffset by remember { mutableIntStateOf(0) }
    val scrollKey by remember {
        derivedStateOf { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
    }
    val heroParallax by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) {
                listState.firstVisibleItemScrollOffset.toFloat()
            } else {
                480f
            }
        }
    }

    // ANY slight scroll down IMMEDIATELY hides logo + filter chips & minimizes dock!
    LaunchedEffect(scrollKey) {
        val (idx, off) = scrollKey
        val deltaDown = idx > prevIndex || (idx == prevIndex && off > prevOffset + 6)
        val deltaUp = idx < prevIndex || (idx == prevIndex && off < prevOffset - 10)
        if (idx == 0 && off < 18) {
            headerVisible = true
            onCompactChange(false)
        } else if (deltaDown) {
            headerVisible = false
            onCompactChange(true)
        } else if (deltaUp) {
            headerVisible = true
            onCompactChange(false)
        }
        prevIndex = idx
        prevOffset = off
    }

    LaunchedEffect(categoriesOpen) {
        onCategoriesOpenChange(categoriesOpen)
    }

    val allMovies = remember(data) {
        data.carousels.flatMap { it.movies }.distinctBy { it.id ?: it.title }
    }

    val displayedCarousels = remember(data, allMovies, activeFilter, activeCategory) {
        when (activeFilter) {
            "series" -> {
                val grouped = allMovies
                    .filter { it.pageName.equals("Séries", true) || it.mediaType == "tv" || it.episodes.isNotEmpty() || it.section.contains("Série", true) }
                    .groupBy { it.section.ifBlank { "Séries" } }
                    .map { (name, items) -> Carousel(name, items) }
                grouped
            }
            "movies" -> {
                val grouped = allMovies
                    .filter { it.pageName.equals("Filmes", true) || (it.mediaType == "movie" && it.episodes.isEmpty()) || it.section.contains("Filme", true) }
                    .groupBy { it.section.ifBlank { "Filmes" } }
                    .map { (name, items) -> Carousel(name, items) }
                grouped
            }
            "category" -> {
                val matched = allMovies
                    .filter { it.genre.contains(activeCategory, true) || it.section.contains(activeCategory, true) }
                if (matched.isEmpty()) emptyList() else listOf(Carousel(activeCategory, matched))
            }
            else -> data.carousels.filter { it.movies.isNotEmpty() }
        }
    }

    Box(Modifier.fillMaxSize().background(palette.bg)) {
        // Pure single-pass scrolling content (NO nested liquidBackdropSource -> buttery 60-120fps!)
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 132.dp),
            modifier = Modifier.fillMaxSize().background(palette.bg),
        ) {
            item {
                AnimatedContent(
                    targetState = activeFilter to activeCategory,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.97f, animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)))
                            .togetherWith(fadeOut(tween(150)) + scaleOut(targetScale = 1.02f))
                    },
                    label = "heroFilterAnim",
                ) { (filterKey, _) ->
                    val filteredHeroData = remember(data, displayedCarousels, filterKey) {
                        if (filterKey == "home") data
                        else AppData(banner = data.banner, carousels = displayedCarousels)
                    }
                    FullBleedBannerHero(
                        data = filteredHeroData,
                        parallaxOffset = heroParallax,
                        onOpen = onOpen,
                        onPlay = onPlay,
                        onAdmin = onAdmin,
                    )
                }
            }

            item { Spacer(Modifier.height(10.dp)) }

            items(displayedCarousels.size, key = { i -> "${activeFilter}-${activeCategory}-${displayedCarousels[i].name}-$i" }) { i ->
                val row = displayedCarousels[i]
                SectionHeader(row.name)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    items(row.movies, key = { it.id ?: it.title }) { movie ->
                        MovieCard(movie, onClick = { onOpen(movie) })
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            if (displayedCarousels.isEmpty()) {
                item {
                    Box(
                        Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 34.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (activeFilter == "home") "Catálogo vazio" else "Nenhum título encontrado",
                                color = palette.textHigh,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Adicione títulos em Perfil → Configurações → Painel Admin.",
                                color = palette.textMid,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        // Ultra-clean Netflix floating header: NO grey slab, NO duplicate avatar, NO shield button!
        // Hides INSTANTLY on any slight downward scroll!
        AnimatedVisibility(
            visible = headerVisible,
            enter = fadeIn(tween(190)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
                initialOffsetY = { -it / 2 },
            ),
            exit = fadeOut(tween(140)) + slideOutVertically(
                animationSpec = tween(170),
                targetOffsetY = { -it },
            ),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to palette.bg.copy(alpha = if (palette.isLight) 0.72f else 0.62f),
                            0.72f to palette.bg.copy(alpha = if (palette.isLight) 0.28f else 0.22f),
                            1.0f to Color.Transparent,
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 6.dp, bottom = 14.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start,
                ) {
                    Text(
                        "BRPlay",
                        color = RedNetflix,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.8).sp,
                        modifier = Modifier.clickable {
                            activeFilter = "home"
                            activeCategory = ""
                        },
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Authentic Netflix filter chips morphing smoothly
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatedVisibility(
                        visible = activeFilter != "home",
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.72f) + expandHorizontally(),
                        exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.72f) + shrinkHorizontally(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.42f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                                .clickable {
                                    activeFilter = "home"
                                    activeCategory = ""
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, "Limpar", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    AnimatedVisibility(
                        visible = activeFilter == "home" || activeFilter == "series",
                        enter = fadeIn(tween(180)) + expandHorizontally(),
                        exit = fadeOut(tween(130)) + shrinkHorizontally(),
                    ) {
                        HomePill(
                            label = "Séries",
                            active = activeFilter == "series",
                        ) { activeFilter = if (activeFilter == "series") "home" else "series" }
                    }

                    AnimatedVisibility(
                        visible = activeFilter == "home" || activeFilter == "movies",
                        enter = fadeIn(tween(180)) + expandHorizontally(),
                        exit = fadeOut(tween(130)) + shrinkHorizontally(),
                    ) {
                        HomePill(
                            label = "Filmes",
                            active = activeFilter == "movies",
                        ) { activeFilter = if (activeFilter == "movies") "home" else "movies" }
                    }

                    HomePill(
                        label = if (activeFilter == "category" && activeCategory.isNotBlank()) activeCategory else "Categorias",
                        active = activeFilter == "category",
                        showChevron = true,
                    ) { categoriesOpen = true }
                }
            }
        }

        // Full-screen Categories modal overlay
        AnimatedVisibility(
            visible = categoriesOpen,
            enter = fadeIn(tween(210)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                initialOffsetY = { it / 14 },
            ),
            exit = fadeOut(tween(160)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(palette.bg.copy(alpha = 0.96f)),
            ) {
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Categorias", color = palette.textHigh, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(DEFAULT_CATEGORIES) { cat ->
                            val isSelected = activeFilter == "category" && activeCategory == cat
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) palette.accent.copy(alpha = 0.16f) else palette.card)
                                    .border(0.7.dp, if (isSelected) palette.accent else palette.divider, RoundedCornerShape(16.dp))
                                    .clickable {
                                        activeCategory = cat
                                        activeFilter = "category"
                                        categoriesOpen = false
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    cat,
                                    color = if (isSelected) palette.accent else palette.textHigh,
                                    fontSize = 17.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(vertical = 22.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(palette.textHigh)
                                .clickable { categoriesOpen = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, "Fechar", tint = palette.bg, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePill(
    label: String,
    active: Boolean,
    showChevron: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 460f),
        label = "homePillScale",
    )

    val bg = when {
        active -> Color.White
        palette.isLight -> Color.Black.copy(alpha = 0.36f)
        else -> Color.Black.copy(alpha = 0.38f)
    }
    val fg = if (active) Color.Black else Color.White

    Box(
        modifier = Modifier
            .height(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.8.dp,
                color = if (active) Color.White else Color.White.copy(alpha = 0.36f),
                shape = CircleShape,
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = fg, fontSize = 14.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1)
            if (showChevron) Icon(Icons.Filled.KeyboardArrowDown, null, tint = fg, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun FullBleedBannerHero(
    data: AppData,
    parallaxOffset: Float,
    onOpen: (Movie) -> Unit,
    onPlay: (Movie) -> Unit,
    onAdmin: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val feature = data.carousels.firstOrNull { it.movies.isNotEmpty() }?.movies?.firstOrNull()
    val image = data.banner.imageUrl.ifBlank { feature?.imageUrl.orEmpty() }
    val title = data.banner.title.ifBlank { feature?.title.orEmpty() }
    val subtitle = data.banner.subtitle.ifBlank { feature?.description.orEmpty() }

    if (image.isBlank() && title.isBlank()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 104.dp, start = 16.dp, end = 16.dp, bottom = 12.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(palette.card)
                .border(0.8.dp, palette.divider, RoundedCornerShape(26.dp))
                .padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Movie, null, tint = palette.accent, modifier = Modifier.size(28.dp))
                }
                Text("Nenhum banner configurado", color = palette.textHigh, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Adicione filmes e séries pelo Painel Admin dentro de Configurações.",
                    color = palette.textMid,
                    fontSize = 14.sp,
                )
                Button(
                    onClick = onAdmin,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.height(46.dp),
                ) {
                    Text("Abrir Painel Admin", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                }
            }
        }
        return
    }

    // Authentic Netflix full-bleed hero artwork flowing cleanly up under the status bar!
    Box(
        Modifier
            .fillMaxWidth()
            .height(540.dp)
            .clickable { if (feature != null) onOpen(feature) },
    ) {
        if (image.isNotBlank()) {
            AsyncImage(
                model = image,
                contentDescription = "Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = (parallaxOffset * 0.25f).coerceIn(0f, 120f)
                        val s = 1f + (parallaxOffset / 2400f).coerceIn(0f, 0.08f)
                        scaleX = s
                        scaleY = s
                    },
            )
        }
        // Smooth cinematic gradient melting seamlessly into the active theme background
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.28f),
                    0.46f to Color.Transparent,
                    0.74f to palette.bg.copy(alpha = 0.65f),
                    1.0f to palette.bg,
                )
            )
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (feature != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (feature.resolution.isNotBlank()) Badge(feature.resolution.uppercase(), palette.accent)
                    if (feature.year.isNotBlank()) Badge(feature.year, Color.White.copy(alpha = 0.24f))
                    if (feature.isDubbed) Badge("DUB", Color(0xFFE67E22))
                    if (feature.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                }
            }
            Text(
                title.ifBlank { "Em destaque" },
                color = palette.textHigh,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    color = palette.textMid,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { if (feature != null) onPlay(feature) else onAdmin() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (palette.isLight) Color(0xFF111216) else Color.White,
                    ),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        null,
                        tint = if (palette.isLight) Color.White else Color.Black,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        "Assistir",
                        color = if (palette.isLight) Color.White else Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(if (palette.isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.18f))
                        .border(0.8.dp, if (palette.isLight) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.30f), CircleShape)
                        .clickable { if (feature != null) onOpen(feature) else onAdmin() },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Info, null, tint = palette.textHigh, modifier = Modifier.size(19.dp))
                        Text("Detalhes", color = palette.textHigh, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}
