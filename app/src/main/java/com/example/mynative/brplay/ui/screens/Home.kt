package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.AppData
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.ui.components.GlassSurface
import com.example.mynative.brplay.ui.components.MovieCard
import com.example.mynative.brplay.ui.components.SectionHeader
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
    var activeFilter by remember { mutableStateOf("home") }
    var activeCategory by remember { mutableStateOf("") }
    var categoriesOpen by remember { mutableStateOf(false) }

    var prevIndex by remember { mutableIntStateOf(0) }
    var prevOffset by remember { mutableIntStateOf(0) }
    val scrollKey by remember {
        derivedStateOf { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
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
                if (matched.isEmpty()) emptyList() else listOf(com.example.mynative.brplay.data.Carousel(activeCategory, matched))
            }
            else -> data.carousels.filter { it.movies.isNotEmpty() }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 120.dp),
            modifier = Modifier.fillMaxSize().background(Color.Black),
        ) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.72f))
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                modifier = Modifier.size(40.dp).clickable(onClick = onAdmin),
                                shape = CircleShape,
                                glassOpacity = glassOpacity,
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.AdminPanelSettings,
                                        contentDescription = "Admin",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            if (profile != null) {
                                AvatarTile(profile.avatar, profile.colorIndex, profile.name, size = 38)
                            }
                        }
                    }

                    // Filter chips (Séries / Filmes / Categorias)
                    Spacer(Modifier.height(14.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (activeFilter != "home") {
                            item {
                                GlassSurface(
                                    modifier = Modifier.size(38.dp).clickable {
                                        activeFilter = "home"
                                        activeCategory = ""
                                    },
                                    shape = CircleShape,
                                    glassOpacity = glassOpacity,
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Close, "Limpar", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        item {
                            FilterPill(
                                label = "Séries",
                                active = activeFilter == "series",
                                glassOpacity = glassOpacity,
                            ) { activeFilter = if (activeFilter == "series") "home" else "series" }
                        }
                        item {
                            FilterPill(
                                label = "Filmes",
                                active = activeFilter == "movies",
                                glassOpacity = glassOpacity,
                            ) { activeFilter = if (activeFilter == "movies") "home" else "movies" }
                        }
                        item {
                            FilterPill(
                                label = if (activeFilter == "category" && activeCategory.isNotBlank()) activeCategory else "Categorias",
                                active = activeFilter == "category",
                                showChevron = true,
                                glassOpacity = glassOpacity,
                            ) { categoriesOpen = true }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                BannerHero(data, glassOpacity, onOpen, onPlay, onAdmin)
            }

            items(displayedCarousels.size) { i ->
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

        // Full-screen Liquid Glass Categories overlay (dock hides cleanly behind it!)
        AnimatedVisibility(
            visible = categoriesOpen,
            enter = fadeIn() + slideInVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                initialOffsetY = { it / 12 },
            ),
            exit = fadeOut(),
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
                                glassOpacity = glassOpacity,
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(cat, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                }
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
                                .size(62.dp)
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
    onClick: () -> Unit,
) {
    if (active) {
        Box(
            Modifier
                .height(38.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, color = Color.Black, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                if (showChevron) Icon(Icons.Filled.KeyboardArrowDown, null, tint = Color.Black, modifier = Modifier.size(18.dp))
            }
        }
    } else {
        GlassSurface(
            modifier = Modifier.height(38.dp).clickable(onClick = onClick),
            shape = CircleShape,
            glassOpacity = glassOpacity,
        ) {
            Row(
                Modifier.padding(horizontal = 18.dp).fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(label, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                if (showChevron) Icon(Icons.Filled.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun BannerHero(
    data: AppData,
    glassOpacity: Int,
    onOpen: (Movie) -> Unit,
    onPlay: (Movie) -> Unit,
    onAdmin: () -> Unit,
) {
    val feature = data.carousels.firstOrNull { it.movies.isNotEmpty() }?.movies?.firstOrNull()
    val image = data.banner.imageUrl.ifBlank { feature?.imageUrl.orEmpty() }
    val title = data.banner.title.ifBlank { feature?.title.orEmpty() }
    val subtitle = data.banner.subtitle.ifBlank { feature?.description.orEmpty() }

    if (image.isBlank() && title.isBlank()) {
        // Compact Liquid Glass empty state (no giant black void!)
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(26.dp),
            glassOpacity = glassOpacity,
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
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(420.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp)),
    ) {
        if (image.isNotBlank()) {
            AsyncImage(image, "Banner", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(Color(0xFF1A1A20)))
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.25f),
                        Color.Black.copy(alpha = 0.94f),
                    )
                )
            )
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                title.ifBlank { "Em destaque" },
                color = TextHigh,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    color = Color(0xFFD1D1D6),
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    glassOpacity = glassOpacity,
                ) {
                    Row(
                        Modifier.fillMaxSize(),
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
