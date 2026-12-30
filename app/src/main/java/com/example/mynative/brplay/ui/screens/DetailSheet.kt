package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.Episode
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.firstPlayableUrl
import com.example.mynative.brplay.ui.components.FrostedBackdropVeil
import com.example.mynative.brplay.ui.components.LiquidBackdropSlice
import com.example.mynative.brplay.ui.components.LiquidBackdropState
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette

private enum class GlassModalTab(val label: String) {
    Episodes("Episódios"),
    Comments("Comentários"),
    Related("Relacionados"),
}

/**
 * Centered floating Glass Detail Modal modeled directly after `beta0_13f2fa50.html`:
 * - Blurred dark scrim overlay (tap outside to dismiss)
 * - Floating frosted glass card (92% width, 82% height, 24dp radius, 1dp luminous border)
 * - Rounded mini trailer/banner preview frame with 2dp glass border
 * - Centered uppercase title, meta rating badge, wrapping pill action buttons + Like/Dislike
 * - Underlined 3-tab bar: Episódios (with season chips + 16:9 3-col grid), Comentários, Relacionados
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailSheet(
    movie: Movie?,
    relatedMovies: List<Movie> = emptyList(),
    backdrop: LiquidBackdropState? = null,
    glassOpacity: Int = 26,
    onDismiss: () -> Unit,
    onSelectRelated: (Movie) -> Unit = {},
    onPlay: (String, String) -> Unit,
) {
    val palette = LocalBrPlayPalette.current

    var lastMovie by remember { mutableStateOf<Movie?>(null) }
    if (movie != null) lastMovie = movie

    AnimatedVisibility(
        visible = movie != null,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180)),
    ) {
        val currentMovie = lastMovie ?: return@AnimatedVisibility

        var activeTab by remember(currentMovie.id, currentMovie.title) { mutableStateOf(GlassModalTab.Episodes) }
        var inMyList by remember(currentMovie.id, currentMovie.title) { mutableStateOf(false) }
        var downloadedHint by remember(currentMovie.id, currentMovie.title) { mutableStateOf(false) }
        var reaction by remember(currentMovie.id, currentMovie.title) { mutableStateOf<String?>(null) }

        val seasons = remember(currentMovie.episodes) {
            currentMovie.episodes.map { it.season.coerceAtLeast(1) }.distinct().sorted()
        }
        var selectedSeason by remember(currentMovie.id, seasons) {
            mutableIntStateOf(seasons.firstOrNull() ?: 1)
        }
        val seasonEpisodes = remember(currentMovie.episodes, selectedSeason) {
            currentMovie.episodes
                .filter { it.season.coerceAtLeast(1) == selectedSeason }
                .sortedBy { it.number }
        }
        val related = remember(relatedMovies, currentMovie) {
            relatedMovies
                .filter { (it.id ?: it.title) != (currentMovie.id ?: currentMovie.title) }
                .take(9)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            FrostedBackdropVeil(
                backdrop = backdrop,
                scrimAlpha = if (palette.isLight) 0.48f else 0.62f,
                blurDp = 20.dp,
            )

            val cardShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = fadeIn(tween(240)) +
                            scaleIn(
                                initialScale = 0.82f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
                            ) +
                            slideInVertically(
                                initialOffsetY = { 54 },
                                animationSpec = spring(dampingRatio = 0.80f, stiffness = 320f),
                            ),
                        exit = fadeOut(tween(160)) +
                            scaleOut(targetScale = 0.86f, animationSpec = tween(160)) +
                            slideOutVertically(targetOffsetY = { 40 }, animationSpec = tween(160)),
                    )
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 396.dp)
                    .fillMaxHeight(0.82f)
                    .shadow(
                        elevation = 28.dp,
                        shape = cardShape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.70f),
                    )
                    .clip(cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { /* absorb clicks */ },
            ) {
                    // Frosted translucent glass background inside the card (beta0 aesthetic)
                    if (backdrop != null && backdrop.hasRecorded) {
                        LiquidBackdropSlice(
                            backdrop = backdrop,
                            shape = cardShape,
                            cornerRadius = 24.dp,
                            glassOpacity = (glassOpacity + 24).coerceAtMost(72),
                            blurDp = 18.dp,
                            refractionDp = 14.dp,
                            dispersionDp = 1.8.dp,
                            highlight = 0.72f,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                if (palette.isLight) Color.White.copy(alpha = 0.78f)
                                else Color(0xFF505050).copy(alpha = 0.38f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (palette.isLight) Color.White.copy(alpha = 0.90f)
                                else Color.White.copy(alpha = 0.30f),
                                shape = cardShape,
                            ),
                    )

                    val fgHigh = if (palette.isLight) Color(0xFF111114) else Color.White
                    val fgMid = if (palette.isLight) Color(0xFF45454E) else Color(0xFFDDDDDD)
                    val chipBg = if (palette.isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.14f)
                    val chipBorder = if (palette.isLight) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.28f)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Mini rounded trailer/backdrop preview frame (beta0: 180dp, 14dp radius, 2dp glass border)
                        val previewArt = currentMovie.backdropUrl.ifBlank { currentMovie.imageUrl }
                        val mainPlayUrl = currentMovie.firstPlayableUrl()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .border(
                                    width = 2.dp,
                                    color = if (palette.isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.30f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable(enabled = mainPlayUrl != null) {
                                    mainPlayUrl?.let { onPlay(it, currentMovie.title) }
                                },
                        ) {
                            if (previewArt.isNotBlank()) {
                                AsyncImage(
                                    model = previewArt,
                                    contentDescription = currentMovie.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Black.copy(alpha = 0.10f),
                                            1.0f to Color.Black.copy(alpha = 0.50f),
                                        )
                                    )
                            )
                            if (currentMovie.logoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = currentMovie.logoUrl,
                                    contentDescription = currentMovie.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(12.dp)
                                        .height(42.dp)
                                        .fillMaxWidth(0.58f),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.50f))
                                    .border(1.4.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.PlayArrow, "Assistir", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }

                        // Centered uppercase title
                        Text(
                            text = currentMovie.title.uppercase(),
                            color = fgHigh,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        // Centered meta row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val badgeText = currentMovie.rating.ifBlank { "A14" }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (palette.isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(badgeText, color = fgHigh, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            val meta = buildList {
                                if (currentMovie.year.isNotBlank()) add(currentMovie.year)
                                if (currentMovie.genre.isNotBlank()) add(currentMovie.genre.split(",").first().trim())
                                add(currentMovie.resolution.ifBlank { "HD" }.uppercase())
                            }.joinToString(" • ")
                            Text(meta, color = fgMid, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        // Centered wrapping pill action row (beta0 exact style)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            // Assistir
                            Row(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .background(if (palette.isLight) Color(0xFF111114) else Color.White)
                                    .clickable(enabled = mainPlayUrl != null) {
                                        mainPlayUrl?.let { onPlay(it, currentMovie.title) }
                                    }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                val playFg = if (palette.isLight) Color.White else Color.Black
                                Icon(Icons.Filled.PlayArrow, null, tint = playFg, modifier = Modifier.size(18.dp))
                                Text("Assistir", color = playFg, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }

                            // + Minha Lista
                            Row(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .background(chipBg)
                                    .border(1.dp, chipBorder, CircleShape)
                                    .clickable { inMyList = !inMyList }
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    if (inMyList) Icons.Filled.Check else Icons.Filled.Add,
                                    null,
                                    tint = fgHigh,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    if (inMyList) "Na Lista" else "Minha Lista",
                                    color = fgHigh,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            // Baixar
                            Row(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .background(if (palette.isLight) Color.Black.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, if (palette.isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.22f), CircleShape)
                                    .clickable { downloadedHint = !downloadedHint }
                                    .padding(horizontal = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.Download, null, tint = fgHigh, modifier = Modifier.size(15.dp))
                                Text(
                                    if (downloadedHint) "Indisponível" else "Baixar",
                                    color = fgHigh,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            // Like circle
                            val liked = reaction == "like"
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (liked) Color(0xFF4CAF50).copy(alpha = 0.45f) else chipBg)
                                    .border(1.dp, if (liked) Color(0xFF4CAF50) else chipBorder, CircleShape)
                                    .clickable { reaction = if (liked) null else "like" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.ThumbUp, "Curtir", tint = fgHigh, modifier = Modifier.size(17.dp))
                            }

                            // Dislike circle
                            val disliked = reaction == "dislike"
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (disliked) Color(0xFFF44336).copy(alpha = 0.45f) else chipBg)
                                    .border(1.dp, if (disliked) Color(0xFFF44336) else chipBorder, CircleShape)
                                    .clickable { reaction = if (disliked) null else "dislike" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.ThumbDown, "Não curtir", tint = fgHigh, modifier = Modifier.size(17.dp))
                            }
                        }

                        // Underlined 3-tab selector (beta0 exact style)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                        ) {
                            GlassModalTab.entries.forEach { tab ->
                                val selected = tab == activeTab
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) { activeTab = tab },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = tab.label,
                                        color = if (selected) fgHigh else fgMid.copy(alpha = 0.65f),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        maxLines = 1,
                                    )
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(2.dp)
                                            .background(
                                                if (selected) fgHigh else fgHigh.copy(alpha = 0.16f)
                                            )
                                    )
                                }
                            }
                        }

                        // Scrollable tab body
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            when (activeTab) {
                                GlassModalTab.Episodes -> {
                                    if (seasons.size > 1) {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            contentPadding = PaddingValues(vertical = 2.dp),
                                        ) {
                                            items(seasons) { s ->
                                                val sActive = s == selectedSeason
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (sActive) fgHigh else chipBg)
                                                        .border(1.dp, if (sActive) fgHigh else chipBorder, CircleShape)
                                                        .clickable { selectedSeason = s }
                                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                                ) {
                                                    Text(
                                                        "T$s",
                                                        color = if (sActive) (if (palette.isLight) Color.White else Color.Black) else fgHigh,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (seasonEpisodes.isEmpty()) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(chipBg)
                                                .padding(14.dp),
                                        ) {
                                            Text(
                                                if (mainPlayUrl != null) {
                                                    "Este título é um filme — toque em Assistir acima para reproduzir."
                                                } else {
                                                    "Nenhum episódio ou link de vídeo cadastrado ainda."
                                                },
                                                color = fgMid,
                                                fontSize = 12.5.sp,
                                            )
                                        }
                                    } else {
                                        val rows = seasonEpisodes.chunked(3)
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            rows.forEach { rowItems ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                ) {
                                                    rowItems.forEach { ep ->
                                                        GlassEpisodeCard(
                                                            ep = ep,
                                                            fallbackArt = currentMovie.backdropUrl.ifBlank { currentMovie.imageUrl },
                                                            modifier = Modifier.weight(1f),
                                                            onClick = {
                                                                val url = ep.videoUrls.firstOrNull { it.isNotBlank() }
                                                                    ?: ep.magnetUri
                                                                    ?: ep.torrentUrl
                                                                    ?: mainPlayUrl
                                                                if (url != null) {
                                                                    onPlay(url, "T${ep.season} E${ep.number} — ${ep.title.ifBlank { "Ep ${ep.number}" }}")
                                                                }
                                                            },
                                                        )
                                                    }
                                                    repeat(3 - rowItems.size) {
                                                        Spacer(Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                GlassModalTab.Comments -> {
                                    if (currentMovie.description.isNotBlank()) {
                                        Column(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(chipBg)
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text("Sinopse", color = fgHigh, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                            Text(currentMovie.description, color = fgMid, fontSize = 12.sp, lineHeight = 17.sp)
                                        }
                                    }
                                    if (currentMovie.cast.isNotEmpty()) {
                                        Column(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(chipBg)
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text("Elenco", color = fgHigh, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                            Text(currentMovie.cast.joinToString(", "), color = fgMid, fontSize = 12.sp)
                                        }
                                    }
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(chipBg)
                                            .padding(10.dp),
                                    ) {
                                        Text(
                                            "Seja o primeiro a comentar este título.",
                                            color = fgMid,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }

                                GlassModalTab.Related -> {
                                    if (related.isEmpty()) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(chipBg)
                                                .padding(14.dp),
                                        ) {
                                            Text("Adicione mais títulos no catálogo para ver relacionados.", color = fgMid, fontSize = 12.5.sp)
                                        }
                                    } else {
                                        val rows = related.chunked(3)
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            rows.forEach { rowItems ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                ) {
                                                    rowItems.forEach { item ->
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .aspectRatio(16f / 9f)
                                                                .clip(RoundedCornerShape(7.dp))
                                                                .background(Color.Black.copy(alpha = 0.4f))
                                                                .clickable { onSelectRelated(item) },
                                                        ) {
                                                            val art = item.backdropUrl.ifBlank { item.imageUrl }
                                                            if (art.isNotBlank()) {
                                                                AsyncImage(
                                                                    model = art,
                                                                    contentDescription = item.title,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize(),
                                                                )
                                                            }
                                                            Box(
                                                                Modifier
                                                                    .fillMaxSize()
                                                                    .background(
                                                                        Brush.verticalGradient(
                                                                            0.0f to Color.Transparent,
                                                                            1.0f to Color.Black.copy(alpha = 0.80f),
                                                                        )
                                                                    )
                                                            )
                                                            Text(
                                                                item.title,
                                                                color = Color.White,
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomStart)
                                                                    .padding(horizontal = 5.dp, vertical = 4.dp),
                                                            )
                                                        }
                                                    }
                                                    repeat(3 - rowItems.size) {
                                                        Spacer(Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating top-right glass close button (beta0 exact style)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.42f))
                            .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Close, "Fechar", tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                }
        }
    }
}

@Composable
private fun GlassEpisodeCard(
    ep: Episode,
    fallbackArt: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(7.dp))
            .background(Color.Black.copy(alpha = 0.45f))
            .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick),
    ) {
        val art = ep.coverUrl.ifBlank { fallbackArt }
        if (art.isNotBlank()) {
            AsyncImage(
                model = art,
                contentDescription = ep.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to Color.Black.copy(alpha = 0.20f),
                        1.0f to Color.Black.copy(alpha = 0.85f),
                    )
                )
        )
        Text(
            text = ep.title.ifBlank { "Ep ${ep.number}" },
            color = Color.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 5.dp, vertical = 4.dp),
        )
    }
}
