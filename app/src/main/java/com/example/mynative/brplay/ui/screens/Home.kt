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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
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
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.ui.components.Badge
import com.example.mynative.brplay.ui.components.GlassSurface
import com.example.mynative.brplay.ui.components.LiquidBackdropState
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.components.SectionHeader
import com.example.mynative.brplay.ui.components.TopBlurHeader
import com.example.mynative.brplay.ui.components.liquidBackdropSource
import com.example.mynative.brplay.ui.components.rememberLiquidBackdropState
import com.example.mynative.brplay.ui.theme.RedNetflix
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid

private val DEFAULT_CATEGORIES = listOf(
    "Ação", "Comédia", "Drama", "Ficção Científica", "Terror",
    "Romance", "Documentário", "Animação", "Suspense", "Aventura",
    "Policial", "Musical",
)

@Composable
fun HomeScreen(
    data: AppData,
    profile: Profile?,
    glassOpacity: Int = 38,
    onOpen: (Movie) -> Unit,
    onPlay: (Movie) -> Unit,
    onAdmin: () -> Unit,
    onCompactChange: (Boolean) -> Unit = {},
    onCategoriesOpenChange: (Boolean) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val screenBackdrop = rememberLiquidBackdropState()
    var activeFilter by remember { mutableStateOf("home") }
    var activeCategory by remember { mutableStateOf("") }
    var categoriesOpen by remember { mutableStateOf(false) }

    var prevIndex by remember { mutableIntStateOf(0) }
    var prevOffset by remember { mutableIntStateOf(0) }
    val scrollKey by remember {
        derivedStateOf { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
    }
    val headerScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 18 }
    }
    val heroParallax by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) {
                listState.firstVisibleItemScrollOffset.toFloat()
            } else {
                500f
            }
        }
    }

    LaunchedEffect(scrollKey) {
        val (idx, off) = scrollKey
        val scrollingDown = idx > prevIndex || (idx == prevIndex && off > prevOffset + 12)
        val scrollingUp = idx < prevIndex || (idx == prevIndex && off < prevOffset - 12)
        if (idx == 0 && off < 60) {
            onCompactChange(false)
        } else if (scrollingDown) {
            onCompactChange(true)
        } else if (scrollingUp) {
            onCompactChange(false)
        }
        prevIndex = idx
        prevOffset = off
    }

    LaunchedEffect(categoriesOpen) {
        onCategoriesOpenChange(categoriesOpen)
    }

    val displayedCarousels = remember(data, activeFilter, activeCategory) {
        when (activeFilter) {
            "series" -> data.carousels.filter {
                it.movies.isNotEmpty() && (it.name.contains("Série", true) || it.movies.any { m -> m.episodes.isNotEmpty() })
            }
            "movies" -> data.carousels.filter {
                it.movies.isNotEmpty() && it.name.contains("Filme", true)
            }
            "category" -> {
                val matched = data.carousels.flatMap { it.movies }
                    .filter { it.genre.contains(activeCategory, true) || it.section.contains(activeCategory, true) }
                    .distinctBy { it.id ?: it.title }
                if (matched.isEmpty()) emptyList() else listOf(Carousel(activeCategory, matched))
            }
            else -> data.carousels.filter { it.movies.isNotEmpty() }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // 1) Scrolling content recorded into screenBackdrop so TopBlurHeader blurs it live!
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 128.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .liquidBackdropSource(screenBackdrop),
        ) {
            // Safe breathing room beneath pinned blurred header + status bar
            item {
                Box(Modifier.fillMaxWidth().statusBarsPadding().height(114.dp))
            }

            item {
                AnimatedContent(
                    targetState = activeFilter to activeCategory,
                    transitionSpec = {
                        (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)))
                            .togetherWith(fadeOut(tween(180)) + scaleOut(targetScale = 1.02f))
                    },
                    label = "heroFilterAnim",
                ) { (filterKey, _) ->
                    val filteredHeroData = remember(data, displayedCarousels, filterKey) {
                        if (filterKey == "home") {
                            data
                        } else {
                            AppData(banner = data.banner, carousels = displayedCarousels)
                        }
                    }
                    BannerHero(
                        data = filteredHeroData,
                        glassOpacity = glassOpacity,
                        parallaxOffset = heroParallax,
                        onOpen = onOpen,
                        onPlay = onPlay,
                        onAdmin = onAdmin,
                    )
                }
            }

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
                Spacer(Modifier.height(18.dp))
            }

            if (displayedCarousels.isEmpty()) {
                item {
                    Box(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (activeFilter == "home") "Catálogo vazio" else "Nenhum título encontrado",
                                color = TextHigh,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Adicione títulos no Painel Admin ou busque pelo TMDB.",
                                color = TextMid,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        // 2) Fixed pinned header with live blurred fade behind status bar & filter pills!
        TopBlurHeader(
            backdrop = screenBackdrop,
            glassOpacity = glassOpacity,
            scrolled = headerScrolled,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 14.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "BRPlay",
                        color = RedNetflix,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.8).sp,
                        modifier = Modifier.clickable {
                            activeFilter = "home"
                            activeCategory = ""
                        },
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassSurface(
                            modifier = Modifier.size(38.dp).clickable(onClick = onAdmin),
                            shape = CircleShape,
                            cornerRadius = 19.dp,
                            glassOpacity = glassOpacity,
                            backdrop = screenBackdrop,
                        ) {
                            Icon(
                                Icons.Filled.AdminPanelSettings,
                                contentDescription = "Admin",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        if (profile != null) {
                            AvatarTile(profile.avatar, profile.colorIndex, profile.name, size = 36)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Authentic Netflix filter chips morph animation
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    AnimatedVisibility(
                        visible = activeFilter != "home",
                        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.7f, animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f)) + expandHorizontally(),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.7f) + shrinkHorizontally(),
                    ) {
                        GlassSurface(
                            modifier = Modifier
                                .size(38.dp)
                                .clickable {
                                    activeFilter = "home"
                                    activeCategory = ""
                                },
                            shape = CircleShape,
                            cornerRadius = 19.dp,
                            glassOpacity = glassOpacity,
                            backdrop = screenBackdrop,
                        ) {
                            Icon(Icons.Filled.Close, "Limpar", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    AnimatedVisibility(
                        visible = activeFilter == "home" || activeFilter == "series",
                        enter = fadeIn(tween(220)) + expandHorizontally(),
                        exit = fadeOut(tween(160)) + shrinkHorizontally(),
                    ) {
                        FilterPill(
                            label = "Séries",
                            active = activeFilter == "series",
                            glassOpacity = glassOpacity,
                            backdrop = screenBackdrop,
                        ) { activeFilter = if (activeFilter == "series") "home" else "series" }
                    }

                    AnimatedVisibility(
                        visible = activeFilter == "home" || activeFilter == "movies",
                        enter = fadeIn(tween(220)) + expandHorizontally(),
                        exit = fadeOut(tween(160)) + shrinkHorizontally(),
                    ) {
                        FilterPill(
                            label = "Filmes",
                            active = activeFilter == "movies",
                            glassOpacity = glassOpacity,
                            backdrop = screenBackdrop,
                        ) { activeFilter = if (activeFilter == "movies") "home" else "movies" }
                    }

                    AnimatedVisibility(
                        visible = activeFilter == "home" || activeFilter == "category" || activeFilter == "series" || activeFilter == "movies",
                        enter = fadeIn(tween(220)) + expandHorizontally(),
                        exit = fadeOut(tween(160)) + shrinkHorizontally(),
                    ) {
                        FilterPill(
                            label = if (activeFilter == "category" && activeCategory.isNotBlank()) activeCategory else "Categorias",
                            active = activeFilter == "category",
                            showChevron = true,
                            glassOpacity = glassOpacity,
                            backdrop = screenBackdrop,
                        ) { categoriesOpen = true }
                    }
                }
            }
        }

        // 3) Full-screen Categories modal overlay
        AnimatedVisibility(
            visible = categoriesOpen,
            enter = fadeIn(tween(220)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                initialOffsetY = { it / 12 },
            ),
            exit = fadeOut(tween(180)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f)),
            ) {
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Categorias", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(DEFAULT_CATEGORIES) { cat ->
                            val isSelected = activeFilter == "category" && activeCategory == cat
                            GlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .clickable {
                                        activeCategory = cat
                                        activeFilter = "category"
                                        categoriesOpen = false
                                    },
                                shape = RoundedCornerShape(18.dp),
                                cornerRadius = 18.dp,
                                glassOpacity = if (isSelected) 72 else glassOpacity,
                                backdrop = null,
                            ) {
                                Text(
                                    cat,
                                    color = if (isSelected) Color(0xFF4BA3FF) else Color.White,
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
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { categoriesOpen = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, "Fechar", tint = Color.Black, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    active: Boolean,
    showChevron: Boolean = false,
    glassOpacity: Int = 38,
    backdrop: LiquidBackdropState? = null,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 460f),
        label = "pillScale",
    )

    if (active) {
        Box(
            Modifier
                .height(38.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(Color.White)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, color = Color.Black, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                if (showChevron) Icon(Icons.Filled.KeyboardArrowDown, null, tint = Color.Black, modifier = Modifier.size(18.dp))
            }
        }
    } else {
        GlassSurface(
            modifier = Modifier
                .height(38.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            shape = CircleShape,
            cornerRadius = 19.dp,
            glassOpacity = glassOpacity,
            blurDp = 18.dp,
            refractionDp = 10.dp,
            backdrop = backdrop,
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(label, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (showChevron) Icon(Icons.Filled.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun BannerHero(
    data: AppData,
    glassOpacity: Int,
    parallaxOffset: Float,
    onOpen: (Movie) -> Unit,
    onPlay: (Movie) -> Unit,
    onAdmin: () -> Unit,
) {
    val feature = data.carousels.firstOrNull { it.movies.isNotEmpty() }?.movies?.firstOrNull()
    val image = data.banner.imageUrl.ifBlank { feature?.imageUrl.orEmpty() }
    val title = data.banner.title.ifBlank { feature?.title.orEmpty() }
    val subtitle = data.banner.subtitle.ifBlank { feature?.description.orEmpty() }

    if (image.isBlank() && title.isBlank()) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(26.dp),
            cornerRadius = 26.dp,
            glassOpacity = glassOpacity,
            backdrop = null,
        ) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Movie, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Text("Nenhum banner em destaque", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Configure o destaque ou adicione filmes e séries no Painel Admin.",
                    color = TextMid,
                    fontSize = 14.sp,
                )
                Button(
                    onClick = onAdmin,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    modifier = Modifier.height(46.dp),
                ) {
                    Text("Abrir Painel Admin", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                }
            }
        }
        return
    }

    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(438.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(0.85.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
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
                        val shift = (parallaxOffset * 0.22f).coerceIn(0f, 110f)
                        translationY = shift
                        val s = 1f + (parallaxOffset / 2400f).coerceIn(0f, 0.08f)
                        scaleX = s
                        scaleY = s
                    },
            )
        } else {
            Box(Modifier.fillMaxSize().background(Color(0xFF1A1A20)))
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.42f to Color.Black.copy(alpha = 0.14f),
                    0.74f to Color.Black.copy(alpha = 0.72f),
                    1.0f to Color.Black.copy(alpha = 0.96f),
                )
            )
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (feature != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (feature.resolution.isNotBlank()) Badge(feature.resolution.uppercase(), Color(0xFF0A84FF))
                    if (feature.year.isNotBlank()) Badge(feature.year, Color.White.copy(alpha = 0.20f))
                    if (feature.isDubbed) Badge("DUB", Color(0xFFE67E22))
                    if (feature.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                }
            }
            Text(
                title.ifBlank { "Em destaque" },
                color = TextHigh,
                fontSize = 31.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    color = Color(0xFFD5D5DB),
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { if (feature != null) onPlay(feature) else onAdmin() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(22.dp))
                    Text("Assistir", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp))
                }
                GlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { if (feature != null) onOpen(feature) else onAdmin() },
                    shape = CircleShape,
                    cornerRadius = 24.dp,
                    glassOpacity = glassOpacity,
                    backdrop = null,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Info, null, tint = Color.White, modifier = Modifier.size(19.dp))
                        Text("Detalhes", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}
