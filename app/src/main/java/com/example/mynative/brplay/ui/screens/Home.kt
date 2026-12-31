package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.AppData
import com.example.mynative.brplay.data.Carousel
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.isVisibleOnPage
import com.example.mynative.brplay.ui.components.Badge
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.components.SectionHeader
import com.example.mynative.brplay.ui.components.logoPositionAlignment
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
    val myListIds = remember { mutableStateListOf<String>() }

    var headerVisible by remember { mutableStateOf(true) }
    var prevIndex by remember { mutableIntStateOf(0) }
    var prevOffset by remember { mutableIntStateOf(0) }
    val scrollKey by remember {
        derivedStateOf { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
    }

    LaunchedEffect(scrollKey) {
        val (idx, off) = scrollKey
        val deltaDown = idx > prevIndex || (idx == prevIndex && off > prevOffset + 6)
        val deltaUp = idx < prevIndex || (idx == prevIndex && off < prevOffset - 10)
        if (idx == 0 && off <= 12) {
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

    // STRICT per-page visibility: Home contents do NOT leak into Séries / Filmes and vice-versa!
    val displayedCarousels = remember(data, allMovies, activeFilter, activeCategory) {
        when (activeFilter) {
            "series" -> {
                val list = allMovies.filter { it.isVisibleOnPage("Séries") }
                list.groupBy { it.section.ifBlank { "Séries" } }
                    .map { (name, items) -> Carousel(name, items) }
            }
            "movies" -> {
                val list = allMovies.filter { it.isVisibleOnPage("Filmes") }
                list.groupBy { it.section.ifBlank { "Filmes" } }
                    .map { (name, items) -> Carousel(name, items) }
            }
            "category" -> {
                val matched = allMovies.filter {
                    it.genre.contains(activeCategory, true) || it.section.contains(activeCategory, true)
                }
                if (matched.isEmpty()) emptyList() else listOf(Carousel(activeCategory, matched))
            }
            else -> {
                val list = allMovies.filter { it.isVisibleOnPage("Home") }
                val homeOrder = data.pages.firstOrNull { it.name.equals("Home", true) }?.carousels.orEmpty()
                val grouped = list.groupBy { it.section.ifBlank { "Em Alta" } }
                val ordered = homeOrder.mapNotNull { sec -> grouped[sec]?.let { Carousel(sec, it) } }
                val extras = grouped.filterKeys { k -> homeOrder.none { it.equals(k, true) } }
                    .map { (k, v) -> Carousel(k, v) }
                ordered + extras
            }
        }
    }

    val feature = remember(displayedCarousels, activeFilter) {
        displayedCarousels.firstOrNull { it.movies.isNotEmpty() }?.movies?.firstOrNull()
    }

    // Lightweight GPU-friendly filter switch animation (no laggy hero re-decoding!)
    var filterAnimTrigger by remember { mutableStateOf(activeFilter to activeCategory) }
    LaunchedEffect(activeFilter, activeCategory) {
        filterAnimTrigger = activeFilter to activeCategory
        listState.scrollToItem(0)
    }
    val contentAlpha by animateFloatAsState(
        targetValue = if (filterAnimTrigger == (activeFilter to activeCategory)) 1f else 0.72f,
        animationSpec = tween(220),
        label = "homeContentAlpha",
    )

    Box(Modifier.fillMaxSize().background(palette.bg)) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 128.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
                .graphicsLayer { alpha = contentAlpha },
        ) {
            // Space cleanly BELOW the themed BRPlay + Séries / Filmes / Categorias top bar!
            item {
                Box(Modifier.fillMaxWidth().statusBarsPadding().height(110.dp))
            }

            // Framed Netflix-style Hero Banner Card sitting right below the filter pills
            item {
                val showCustomBanner = activeFilter == "home" && (data.banner.imageUrl.isNotBlank() || data.banner.title.isNotBlank())
                if (showCustomBanner || feature != null) {
                    val bannerMatchesFeature = !showCustomBanner ||
                        (feature != null && data.banner.title.isNotBlank() &&
                            feature.title.equals(data.banner.title, ignoreCase = true))
                    val bannerFeature = if (bannerMatchesFeature) feature else null
                    val savedKey = bannerFeature?.id ?: bannerFeature?.title ?: feature?.id ?: data.banner.title
                    val inList = savedKey.isNotBlank() && myListIds.contains(savedKey)
                    val resolvedLogoPos = if (showCustomBanner && data.banner.logoUrl.isNotBlank()) {
                        data.banner.logoPosition
                    } else {
                        feature?.logoPosition ?: data.banner.logoPosition
                    }
                    FeaturedBannerCard(
                        bannerImage = if (showCustomBanner) data.banner.imageUrl.ifBlank { feature?.backdropUrl?.ifBlank { feature.imageUrl }.orEmpty() }
                        else feature?.backdropUrl?.ifBlank { feature.imageUrl }.orEmpty(),
                        posterFallback = feature?.imageUrl.orEmpty(),
                        logoUrl = if (showCustomBanner) data.banner.logoUrl.ifBlank { bannerFeature?.logoUrl.orEmpty() } else feature?.logoUrl.orEmpty(),
                        logoPosition = resolvedLogoPos,
                        title = if (showCustomBanner) data.banner.title.ifBlank { feature?.title.orEmpty() } else feature?.title.orEmpty(),
                        subtitle = if (showCustomBanner) data.banner.subtitle.ifBlank { bannerFeature?.genre.orEmpty() } else feature?.genre.orEmpty(),
                        feature = bannerFeature,
                        inMyList = inList,
                        onToggleList = {
                            if (savedKey.isNotBlank()) {
                                if (inList) myListIds.remove(savedKey) else myListIds.add(savedKey)
                            }
                        },
                        onPlay = { if (bannerFeature != null) onPlay(bannerFeature) else if (feature != null) onPlay(feature) else onAdmin() },
                        onOpen = { if (bannerFeature != null) onOpen(bannerFeature) else if (feature != null) onOpen(feature) else onAdmin() },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                } else if (activeFilter == "home") {
                    EmptyCatalogCard(
                        title = "Catálogo vazio",
                        message = "Configure o banner e adicione títulos em Perfil → Configurações → Painel Admin.",
                        cta = "Abrir Painel Admin",
                        onAction = onAdmin,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            item { Spacer(Modifier.height(10.dp)) }

            items(
                count = displayedCarousels.size,
                key = { i -> "${activeFilter}-${activeCategory}-${displayedCarousels[i].name}-$i" },
            ) { i ->
                val row = displayedCarousels[i]
                SectionHeader(row.name)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    items(row.movies, key = { "${row.name}-${it.id ?: it.title}" }) { movie ->
                        MovieCard(movie, onClick = { onOpen(movie) })
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            if (displayedCarousels.isEmpty() && activeFilter != "home") {
                item {
                    val label = when (activeFilter) {
                        "series" -> "Séries"
                        "movies" -> "Filmes"
                        else -> activeCategory.ifBlank { "esta categoria" }
                    }
                    EmptyCatalogCard(
                        title = "Nada em $label ainda",
                        message = "Os títulos só aparecem aqui quando você define \"$label\" como destino ou em \"Também mostrar em\" no Painel Admin.",
                        cta = "Abrir Painel Admin",
                        onAction = onAdmin,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                    )
                }
            }
        }

        // Seamless tall feathered gradient top header (NO hard straight line cutoff!)
        AnimatedVisibility(
            visible = headerVisible,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
                initialOffsetY = { -it / 2 },
            ),
            exit = fadeOut(tween(130)) + slideOutVertically(
                animationSpec = tween(160),
                targetOffsetY = { -it },
            ),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to palette.bg.copy(alpha = if (palette.isLight) 0.92f else 0.90f),
                            0.36f to palette.bg.copy(alpha = if (palette.isLight) 0.72f else 0.68f),
                            0.72f to palette.bg.copy(alpha = if (palette.isLight) 0.30f else 0.28f),
                            1.0f to Color.Transparent,
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 6.dp, bottom = 26.dp),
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
                Spacer(Modifier.height(10.dp))

                // Exact index_app_79cb709b.html sliding Séries / Filmes / Categorias choreography
                val isSeries = activeFilter == "series"
                val isMovies = activeFilter == "movies"
                val isFiltered = isSeries || isMovies

                val closeScale by animateFloatAsState(
                    targetValue = if (isFiltered) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    label = "closeScale",
                )
                val seriesOffsetX by animateDpAsState(
                    targetValue = if (isSeries) 38.dp else 0.dp,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                    label = "seriesOffset",
                )
                val moviesOffsetX by animateDpAsState(
                    targetValue = if (isMovies) 38.dp else 80.dp,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                    label = "moviesOffset",
                )
                val seriesAlpha by animateFloatAsState(
                    targetValue = if (isMovies) 0f else 1f,
                    animationSpec = tween(220),
                    label = "seriesAlpha",
                )
                val moviesAlpha by animateFloatAsState(
                    targetValue = if (isSeries) 0f else 1f,
                    animationSpec = tween(220),
                    label = "moviesAlpha",
                )
                val categoriesAlpha by animateFloatAsState(
                    targetValue = if (isFiltered) 0f else 1f,
                    animationSpec = tween(180),
                    label = "catsAlpha",
                )
                val allCatsScale by animateFloatAsState(
                    targetValue = if (isFiltered) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = 380f),
                    label = "allCatsScale",
                )
                val allCatsOffsetX by animateDpAsState(
                    targetValue = if (isFiltered) 122.dp else 138.dp,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                    label = "allCatsOffset",
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // Fixed left ✕ close button (scales in when Séries or Filmes is active)
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .graphicsLayer {
                                scaleX = closeScale
                                scaleY = closeScale
                                alpha = closeScale
                            }
                            .clip(CircleShape)
                            .background(palette.card.copy(alpha = 0.85f))
                            .border(0.8.dp, palette.divider, CircleShape)
                            .clickable(enabled = isFiltered) {
                                activeFilter = "home"
                                activeCategory = ""
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Close, "Fechar", tint = palette.textHigh, modifier = Modifier.size(16.dp))
                    }

                    // Séries pill (slides right to clear ✕ when selected)
                    Box(
                        modifier = Modifier
                            .offset(x = seriesOffsetX)
                            .graphicsLayer { alpha = seriesAlpha },
                    ) {
                        HomePill(
                            label = "Séries",
                            active = isSeries,
                            onClick = {
                                if (seriesAlpha > 0.2f) {
                                    activeFilter = if (isSeries) "home" else "series"
                                }
                            },
                        )
                    }

                    // Filmes pill (slides left to ✕ position when selected)
                    Box(
                        modifier = Modifier
                            .offset(x = moviesOffsetX)
                            .graphicsLayer { alpha = moviesAlpha },
                    ) {
                        HomePill(
                            label = "Filmes",
                            active = isMovies,
                            onClick = {
                                if (moviesAlpha > 0.2f) {
                                    activeFilter = if (isMovies) "home" else "movies"
                                }
                            },
                        )
                    }

                    // Default Categorias pill
                    Box(
                        modifier = Modifier
                            .offset(x = 160.dp)
                            .graphicsLayer {
                                alpha = categoriesAlpha
                                scaleX = 0.9f + 0.1f * categoriesAlpha
                                scaleY = 0.9f + 0.1f * categoriesAlpha
                            },
                    ) {
                        HomePill(
                            label = if (activeFilter == "category" && activeCategory.isNotBlank()) activeCategory else "Categorias",
                            active = activeFilter == "category",
                            showChevron = true,
                            onClick = { if (!isFiltered) categoriesOpen = true },
                        )
                    }

                    // "Todas as categorias ▾" pill revealed beside active Séries / Filmes pill
                    Box(
                        modifier = Modifier
                            .offset(x = allCatsOffsetX)
                            .graphicsLayer {
                                scaleX = allCatsScale
                                scaleY = allCatsScale
                                alpha = allCatsScale
                            },
                    ) {
                        HomePill(
                            label = if (activeCategory.isNotBlank()) activeCategory else "Todas as categorias",
                            active = false,
                            showChevron = true,
                            onClick = { if (isFiltered) categoriesOpen = true },
                        )
                    }
                }
            }
        }

        // Centered frosted glass Genres modal card matching index_app_79cb709b.html
        AnimatedVisibility(
            visible = categoriesOpen,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
        ) {
            var pendingCategory by remember(activeCategory, categoriesOpen) { mutableStateOf(activeCategory) }

            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (palette.isLight) 0.42f else 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { categoriesOpen = false },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val modalShape = RoundedCornerShape(20.dp)
                Column(
                    Modifier
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.84f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f),
                            ) + fadeIn(tween(200)),
                            exit = scaleOut(targetScale = 0.88f, animationSpec = tween(140)) + fadeOut(tween(140)),
                        )
                        .fillMaxWidth(0.90f)
                        .height(520.dp)
                        .shadow(24.dp, modalShape)
                        .clip(modalShape)
                        .background(
                            if (palette.isLight) Color.White.copy(alpha = 0.92f)
                            else Color(0xFF1E1E22).copy(alpha = 0.88f)
                        )
                        .border(
                            1.dp,
                            if (palette.isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.25f),
                            modalShape,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* absorb clicks */ },
                ) {
                        // Header: Gêneros + circular ✕
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Gêneros", color = palette.textHigh, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (palette.isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f))
                                    .clickable { categoriesOpen = false },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Close, "Fechar", tint = palette.textHigh, modifier = Modifier.size(17.dp))
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(0.8.dp).background(palette.divider))

                        // Scrollable list
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            items(DEFAULT_CATEGORIES) { cat ->
                                val isSelected = pendingCategory == cat
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) palette.textHigh.copy(alpha = 0.14f) else Color.Transparent)
                                        .clickable { pendingCategory = cat }
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                ) {
                                    Text(
                                        cat,
                                        color = if (isSelected) palette.textHigh else palette.textMid,
                                        fontSize = 15.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        // Footer: White pill "Aplicar"
                        Box(Modifier.fillMaxWidth().height(0.8.dp).background(palette.divider))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (pendingCategory.isNotBlank()) {
                                        activeCategory = pendingCategory
                                        activeFilter = "category"
                                    }
                                    categoriesOpen = false
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (palette.isLight) Color(0xFF111114) else Color.White,
                                ),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text(
                                    "Aplicar",
                                    color = if (palette.isLight) Color.White else Color.Black,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                )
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
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
        label = "homePillScale",
    )

    val bg = when {
        active -> palette.textHigh
        else -> palette.card
    }
    val fg = when {
        active -> palette.bg
        else -> palette.textHigh
    }

    Box(
        modifier = Modifier
            .height(38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.85.dp,
                color = if (active) palette.textHigh else palette.divider,
                shape = CircleShape,
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = fg, fontSize = 14.5.sp, fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold, maxLines = 1)
            if (showChevron) Icon(Icons.Filled.KeyboardArrowDown, null, tint = fg, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Framed Netflix mobile Hero Banner Card placed cleanly BELOW the BRPlay + filter pills bar.
 * Displays artwork (backdrop or poster), optional TMDB logo image, metadata pills, and
 * full-width action buttons (Assistir + Minha Lista / Detalhes).
 */
@Composable
private fun FeaturedBannerCard(
    bannerImage: String,
    posterFallback: String,
    logoUrl: String,
    logoPosition: String = "bottom_center",
    title: String,
    subtitle: String,
    feature: Movie?,
    inMyList: Boolean,
    onToggleList: () -> Unit,
    onPlay: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBrPlayPalette.current
    val resolvedImg = bannerImage.ifBlank { posterFallback }
    val logoIsTopOrCenter = logoPosition in listOf("top_left", "top_center", "center")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.76f)
            .shadow(
                elevation = if (palette.isLight) 14.dp else 18.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.50f),
            )
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card)
            .border(0.9.dp, palette.divider, RoundedCornerShape(24.dp))
            .clickable(onClick = onOpen),
    ) {
        if (resolvedImg.isNotBlank()) {
            AsyncImage(
                model = resolvedImg,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to if (logoPosition.startsWith("top")) Color.Black.copy(alpha = 0.52f) else Color.Transparent,
                        0.38f to Color.Black.copy(alpha = 0.14f),
                        0.68f to Color.Black.copy(alpha = 0.68f),
                        1.0f to Color.Black.copy(alpha = 0.94f),
                    )
                )
        )

        // When logo is positioned at top/center, place it independently inside the banner frame
        if (logoUrl.isNotBlank() && logoIsTopOrCenter) {
            AsyncImage(
                model = logoUrl,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(logoPositionAlignment(logoPosition))
                    .padding(horizontal = 20.dp, vertical = if (logoPosition == "center") 0.dp else 22.dp)
                    .height(68.dp)
                    .fillMaxWidth(if (logoPosition.endsWith("left")) 0.56f else 0.72f),
            )
        }

        val bottomAlign = if (logoPosition == "bottom_left") Alignment.Start else Alignment.CenterHorizontally

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = bottomAlign,
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (logoUrl.isNotBlank() && !logoIsTopOrCenter) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(70.dp)
                        .fillMaxWidth(if (logoPosition == "bottom_left") 0.64f else 0.78f),
                )
            } else if (logoUrl.isBlank()) {
                Text(
                    title.ifBlank { "Em destaque" },
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = if (logoPosition == "bottom_left") TextAlign.Start else TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = if (logoPosition == "bottom_left") TextAlign.Start else TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (feature != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (feature.resolution.isNotBlank()) Badge(feature.resolution.uppercase(), palette.accent)
                    if (feature.year.isNotBlank()) Badge(feature.year, Color.White.copy(alpha = 0.24f))
                    if (feature.isDubbed) Badge("PT-BR", Color(0xFF30D158))
                    if (feature.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(24.dp))
                    Text("Assistir", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, modifier = Modifier.padding(start = 4.dp))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.24f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleList),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(
                            if (inMyList) Icons.Filled.Check else Icons.Filled.Add,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                        Text(
                            if (inMyList) "Na lista" else "Minha lista",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpen),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Info, "Detalhes", tint = Color.White, modifier = Modifier.size(23.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyCatalogCard(
    title: String,
    message: String,
    cta: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBrPlayPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card)
            .border(0.8.dp, palette.divider, RoundedCornerShape(24.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Movie, null, tint = palette.accent, modifier = Modifier.size(26.dp))
        }
        Text(title, color = palette.textHigh, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Text(message, color = palette.textMid, fontSize = 13.5.sp, textAlign = TextAlign.Center)
        Button(
            onClick = onAction,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.height(44.dp),
        ) {
            Text(cta, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}
