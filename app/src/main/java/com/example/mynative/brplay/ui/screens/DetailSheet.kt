package com.example.mynative.brplay.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.Episode
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.detectFormatFromText
import com.example.mynative.brplay.data.detectLanguagesFromText
import com.example.mynative.brplay.data.detectMediaSource
import com.example.mynative.brplay.data.detectedAudioLanguages
import com.example.mynative.brplay.data.detectedSubtitleLanguages
import com.example.mynative.brplay.data.firstPlayableUrl
import com.example.mynative.brplay.data.isPortugueseTag
import com.example.mynative.brplay.data.prioritizePortuguese
import com.example.mynative.brplay.player.extractYouTubeId
import com.example.mynative.brplay.ui.components.FrostedBackdropVeil
import com.example.mynative.brplay.ui.components.LiquidBackdropSlice
import com.example.mynative.brplay.ui.components.LiquidBackdropState
import com.example.mynative.brplay.ui.components.logoPositionAlignment
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class GlassModalTab(val label: String) {
    Episodes("Episódios"),
    About("Sinopse"),
    Related("Relacionados"),
}

/**
 * Premium Apple TV+ / Netflix inspired obsidian frosted glass detail modal:
 * - Auto-playing inline trailer preview inside BRPlay's custom player controls
 *   (ExoPlayer for direct MP4/MKV/M3U8, chromeless YouTube embed with custom controls)
 * - Transparent trailer origin badge ("YouTube", "MP4 Direto", "Stream HLS", etc.)
 * - Audio & Subtitle language badges with Portuguese (PT-BR) ALWAYS first
 * - Pro-grade Like / Dislike animations (haptic feedback, spring overshoot, tilt,
 *   double shockwave ring, 12-particle star + confetti burst, glowing pill label)
 * - Spacious Netflix-style landscape episode rows with full readable titles & badges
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
        exit = fadeOut(tween(170)),
    ) {
        val currentMovie = lastMovie ?: return@AnimatedVisibility

        val seasons = remember(currentMovie.episodes) {
            currentMovie.episodes.map { it.season.coerceAtLeast(1) }.distinct().sorted()
        }
        val isSeries = currentMovie.mediaType.equals("tv", true) || currentMovie.episodes.isNotEmpty()
        val availableTabs = remember(isSeries) {
            if (isSeries) listOf(GlassModalTab.Episodes, GlassModalTab.About, GlassModalTab.Related)
            else listOf(GlassModalTab.About, GlassModalTab.Related)
        }
        var activeTab by remember(currentMovie.id, currentMovie.title, isSeries) {
            mutableStateOf(if (isSeries) GlassModalTab.Episodes else GlassModalTab.About)
        }
        var inMyList by remember(currentMovie.id, currentMovie.title) { mutableStateOf(false) }
        var downloadedHint by remember(currentMovie.id, currentMovie.title) { mutableStateOf(false) }
        var reaction by remember(currentMovie.id, currentMovie.title) { mutableStateOf<String?>(null) }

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
                .take(10)
        }

        val audioLangs = remember(currentMovie) { currentMovie.detectedAudioLanguages() }
        val subtitleLangs = remember(currentMovie) { currentMovie.detectedSubtitleLanguages() }
        val trailerSource = remember(currentMovie.trailerUrl) { detectMediaSource(currentMovie.trailerUrl) }
        val mainPlayUrl = remember(currentMovie) { currentMovie.firstPlayableUrl() }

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
                scrimAlpha = if (palette.isLight) 0.44f else 0.72f,
                blurDp = 24.dp,
            )

            val cardShape = RoundedCornerShape(28.dp)
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = fadeIn(tween(240)) +
                            scaleIn(
                                initialScale = 0.86f,
                                animationSpec = spring(dampingRatio = 0.74f, stiffness = 320f),
                            ) +
                            slideInVertically(
                                initialOffsetY = { 64 },
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 310f),
                            ),
                        exit = fadeOut(tween(150)) +
                            scaleOut(targetScale = 0.90f, animationSpec = tween(150)) +
                            slideOutVertically(targetOffsetY = { 44 }, animationSpec = tween(150)),
                    )
                    .fillMaxWidth(0.95f)
                    .widthIn(max = 440.dp)
                    .fillMaxHeight(0.89f)
                    .shadow(
                        elevation = 36.dp,
                        shape = cardShape,
                        ambientColor = Color.Black.copy(alpha = 0.65f),
                        spotColor = Color.Black.copy(alpha = 0.85f),
                    )
                    .clip(cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { /* absorb clicks */ },
            ) {
                if (backdrop != null && backdrop.hasRecorded) {
                    LiquidBackdropSlice(
                        backdrop = backdrop,
                        shape = cardShape,
                        cornerRadius = 28.dp,
                        glassOpacity = (glassOpacity + 28).coerceAtMost(78),
                        blurDp = 22.dp,
                        refractionDp = 12.dp,
                        dispersionDp = 1.4.dp,
                        highlight = 0.52f,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                // Deep obsidian cinema frosted glass (replaces washed-out flat grey!)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                if (palette.isLight) {
                                    listOf(
                                        Color(0xFFFFFFFF).copy(alpha = 0.92f),
                                        Color(0xFFF3F5FA).copy(alpha = 0.96f),
                                    )
                                } else {
                                    listOf(
                                        Color(0xFF14161D).copy(alpha = 0.86f),
                                        Color(0xFF0A0B0F).copy(alpha = 0.94f),
                                    )
                                }
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                if (palette.isLight) {
                                    listOf(Color.White, Color.Black.copy(alpha = 0.10f))
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.34f),
                                        Color.White.copy(alpha = 0.08f),
                                        Color.White.copy(alpha = 0.16f),
                                    )
                                }
                            ),
                            shape = cardShape,
                        ),
                )

                val fgHigh = if (palette.isLight) Color(0xFF0F1117) else Color.White
                val fgMid = if (palette.isLight) Color(0xFF4C5260) else Color(0xFFC5C9D6)
                val chipBg = if (palette.isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.10f)
                val chipBorder = if (palette.isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.18f)

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Edge-to-edge Hero Preview with AUTO-PLAYING Inline Trailer!
                    InlineTrailerHero(
                        movie = currentMovie,
                        trailerUrl = currentMovie.trailerUrl,
                        fallbackArt = currentMovie.backdropUrl.ifBlank { currentMovie.imageUrl },
                        sourceLabel = trailerSource.label,
                        sourceDomain = trailerSource.domain,
                        onOpenFullscreen = { url, title -> onPlay(url, title) },
                        onOpenMain = { mainPlayUrl?.let { onPlay(it, currentMovie.title) } },
                        onDismiss = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(228.dp),
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Title
                        Text(
                            text = currentMovie.title,
                            color = fgHigh,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        // Metadata pills row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (currentMovie.rating.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFFA056).copy(alpha = 0.18f))
                                        .border(0.75.dp, Color(0xFFFFA056).copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        "★ ${currentMovie.rating}",
                                        color = if (palette.isLight) Color(0xFFB35300) else Color(0xFFFFBE82),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                            val meta = buildList {
                                if (currentMovie.year.isNotBlank()) add(currentMovie.year)
                                if (currentMovie.genre.isNotBlank()) add(currentMovie.genre.split(",").first().trim())
                                add(currentMovie.resolution.ifBlank { "HD" }.uppercase())
                            }.joinToString(" • ")
                            Text(meta, color = fgMid, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        }

                        // Audio & Subtitle language strip (honest — never lies PT-BR!)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(chipBg)
                                .border(0.75.dp, chipBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (audioLangs.isEmpty() && subtitleLangs.isEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Filled.GraphicEq, null, tint = fgMid, modifier = Modifier.size(14.dp))
                                    Text(
                                        "Idiomas não informados — confira as faixas no player",
                                        color = fgMid,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            } else {
                                if (audioLangs.isNotEmpty()) {
                                    val hasPtA = audioLangs.any(::isPortugueseTag)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.GraphicEq,
                                            null,
                                            tint = if (hasPtA) Color(0xFF30D158) else fgMid,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text("Áudio:", color = fgMid, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            audioLangs.joinToString(" • "),
                                            color = if (hasPtA) {
                                                if (palette.isLight) Color(0xFF147D33) else Color(0xFF5CE67E)
                                            } else fgHigh,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (subtitleLangs.isNotEmpty()) {
                                    val hasPtS = subtitleLangs.any(::isPortugueseTag)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.ClosedCaption,
                                            null,
                                            tint = if (hasPtS) Color(0xFF64D2FF) else fgMid,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text("Legendas:", color = fgMid, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            subtitleLangs.joinToString(" • "),
                                            color = if (hasPtS) {
                                                if (palette.isLight) Color(0xFF0A66C2) else Color(0xFF7FD9FF)
                                            } else fgHigh,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        // Primary CTA row: Assistir + Minha Lista
                        val context = LocalContext.current
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (palette.isLight) Color(0xFF0F1117) else Color.White)
                                    .clickable(enabled = mainPlayUrl != null) {
                                        mainPlayUrl?.let { onPlay(it, currentMovie.title) }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                val playFg = if (palette.isLight) Color.White else Color.Black
                                Icon(Icons.Filled.PlayArrow, null, tint = playFg, modifier = Modifier.size(23.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Assistir", color = playFg, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(chipBg)
                                    .border(0.9.dp, chipBorder, RoundedCornerShape(14.dp))
                                    .clickable { inMyList = !inMyList },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    if (inMyList) Icons.Filled.Check else Icons.Filled.Add,
                                    null,
                                    tint = if (inMyList) Color(0xFF30D158) else fgHigh,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (inMyList) "Na Lista" else "Minha Lista",
                                    color = fgHigh,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        // Secondary reaction bar: Clean balanced SINGLE row (ZERO ragged wrapping!)
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        ) {
                            AnimatedReactionButton(
                                filledIcon = Icons.Filled.ThumbUp,
                                outlinedIcon = Icons.Outlined.ThumbUp,
                                label = "Curtir",
                                activeLabel = "Curtido",
                                active = reaction == "like",
                                activeColor = Color(0xFF30D158),
                                secondaryBurstColor = Color(0xFFFFD60A),
                                tiltPeakDeg = -28f,
                                tiltRestDeg = -8f,
                                fgHigh = fgHigh,
                                chipBg = chipBg,
                                chipBorder = chipBorder,
                                onClick = { reaction = if (reaction == "like") null else "like" },
                            )

                            AnimatedReactionButton(
                                filledIcon = Icons.Filled.ThumbDown,
                                outlinedIcon = Icons.Outlined.ThumbDown,
                                label = "Não",
                                activeLabel = "Não",
                                active = reaction == "dislike",
                                activeColor = Color(0xFFFF453A),
                                secondaryBurstColor = Color(0xFFFF9F0A),
                                tiltPeakDeg = 28f,
                                tiltRestDeg = 8f,
                                fgHigh = fgHigh,
                                chipBg = chipBg,
                                chipBorder = chipBorder,
                                onClick = { reaction = if (reaction == "dislike") null else "dislike" },
                            )

                            if (currentMovie.trailerUrl.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(chipBg)
                                        .border(0.9.dp, chipBorder, CircleShape)
                                        .clickable { onPlay(currentMovie.trailerUrl, "${currentMovie.title} — Trailer (${trailerSource.label})") },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Videocam, "Trailer", tint = Color(0xFFFFA056), modifier = Modifier.size(20.dp))
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(chipBg)
                                    .border(0.9.dp, chipBorder, CircleShape)
                                    .clickable {
                                        val shareText = buildString {
                                            append("Assistindo no BRPlay: ${currentMovie.title}")
                                            if (currentMovie.year.isNotBlank()) append(" (${currentMovie.year})")
                                            if (currentMovie.description.isNotBlank()) {
                                                append("\n\n")
                                                append(currentMovie.description.take(180))
                                            }
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(intent, "Compartilhar")) }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Share, "Compartilhar", tint = fgHigh, modifier = Modifier.size(18.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (downloadedHint) Color(0xFF0A84FF).copy(alpha = 0.22f) else chipBg)
                                    .border(0.9.dp, if (downloadedHint) Color(0xFF0A84FF).copy(alpha = 0.6f) else chipBorder, CircleShape)
                                    .clickable { downloadedHint = !downloadedHint },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Download, "Baixar", tint = fgHigh, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Underlined tab selector (hides Episodes for movies!)
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                            availableTabs.forEach { tab ->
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
                                        color = if (selected) fgHigh else fgMid.copy(alpha = 0.60f),
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        maxLines = 1,
                                    )
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(2.5.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) Color(0xFFFFA056) else fgHigh.copy(alpha = 0.12f))
                                    )
                                }
                            }
                        }

                        // Tab Body
                        when (activeTab) {
                            GlassModalTab.Episodes -> {
                                if (seasons.size > 1) {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(vertical = 2.dp),
                                    ) {
                                        items(seasons) { s ->
                                            val sActive = s == selectedSeason
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (sActive) fgHigh else chipBg)
                                                    .border(0.9.dp, if (sActive) fgHigh else chipBorder, CircleShape)
                                                    .clickable { selectedSeason = s }
                                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                            ) {
                                                Text(
                                                    "Temporada $s",
                                                    color = if (sActive) (if (palette.isLight) Color.White else Color.Black) else fgHigh,
                                                    fontSize = 12.sp,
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
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(chipBg)
                                            .padding(16.dp),
                                    ) {
                                        Text(
                                            if (mainPlayUrl != null) {
                                                "Este título é um filme — toque em Assistir acima para reproduzir."
                                            } else {
                                                "Nenhum episódio ou link de vídeo cadastrado ainda."
                                            },
                                            color = fgMid,
                                            fontSize = 13.sp,
                                        )
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        seasonEpisodes.forEach { ep ->
                                            NetflixEpisodeRow(
                                                ep = ep,
                                                fallbackArt = currentMovie.backdropUrl.ifBlank { currentMovie.imageUrl },
                                                fgHigh = fgHigh,
                                                fgMid = fgMid,
                                                cardBg = chipBg,
                                                cardBorder = chipBorder,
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
                                    }
                                }
                            }

                            GlassModalTab.About -> {
                                if (currentMovie.description.isNotBlank()) {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(chipBg)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text("Sinopse", color = fgHigh, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(currentMovie.description, color = fgMid, fontSize = 13.5.sp, lineHeight = 20.sp)
                                    }
                                }
                                if (currentMovie.cast.isNotEmpty()) {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(chipBg)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("Elenco", color = fgHigh, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(currentMovie.cast.joinToString(", "), color = fgMid, fontSize = 13.sp, lineHeight = 19.sp)
                                    }
                                }
                                if (currentMovie.trailerUrl.isNotBlank()) {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(chipBg)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("Origem do Trailer", color = fgHigh, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(
                                            "${trailerSource.label}${if (trailerSource.domain.isNotBlank()) " (${trailerSource.domain})" else ""}",
                                            color = Color(0xFFFFA056),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }

                            GlassModalTab.Related -> {
                                if (related.isEmpty()) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(chipBg)
                                            .padding(16.dp),
                                    ) {
                                        Text("Adicione mais títulos no catálogo para ver relacionados.", color = fgMid, fontSize = 13.sp)
                                    }
                                } else {
                                    val rows = related.chunked(2)
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        rows.forEach { rowItems ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                rowItems.forEach { item ->
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .aspectRatio(16f / 9f)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(Color.Black.copy(alpha = 0.45f))
                                                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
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
                                                                        1.0f to Color.Black.copy(alpha = 0.84f),
                                                                    )
                                                                )
                                                        )
                                                        Text(
                                                            item.title,
                                                            color = Color.White,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier
                                                                .align(Alignment.BottomStart)
                                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                                        )
                                                    }
                                                }
                                                repeat(2 - rowItems.size) {
                                                    Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

/**
 * Edge-to-edge hero preview that AUTOMATICALLY plays the trailer on open!
 * - Direct MP4/MKV/M3U8/WEBM: plays natively in BRPlay's ExoPlayer.
 * - YouTube: plays chromeless with BRPlay's custom Mute / Pause / Fullscreen controls.
 * - Always displays a transparent source badge ("TRAILER • YouTube", "TRAILER • MP4 Direto", etc.).
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InlineTrailerHero(
    movie: Movie,
    trailerUrl: String,
    fallbackArt: String,
    sourceLabel: String,
    sourceDomain: String,
    onOpenFullscreen: (String, String) -> Unit,
    onOpenMain: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val youtubeId = remember(trailerUrl) { extractYouTubeId(trailerUrl) }
    val sourceInfo = remember(trailerUrl) { detectMediaSource(trailerUrl) }
    val canAutoPlayDirect = trailerUrl.isNotBlank() && sourceInfo.isDirectVideo
    val canAutoPlayYouTube = trailerUrl.isNotBlank() && youtubeId != null

    var muted by remember(trailerUrl) { mutableStateOf(true) }
    var paused by remember(trailerUrl) { mutableStateOf(false) }
    var ytPlaying by remember(trailerUrl) { mutableStateOf(false) }
    var ytFailed by remember(trailerUrl) { mutableStateOf(false) }
    var ytWebView by remember(trailerUrl) { mutableStateOf<WebView?>(null) }

    val effectiveArt = remember(fallbackArt, youtubeId) {
        fallbackArt.ifBlank {
            youtubeId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }.orEmpty()
        }
    }

    val ytAlpha by animateFloatAsState(
        targetValue = if (ytPlaying && !ytFailed) 1f else 0f,
        animationSpec = tween(350),
        label = "ytFadeIn",
    )

    val directExo = remember(trailerUrl, canAutoPlayDirect) {
        if (!canAutoPlayDirect) null else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(trailerUrl))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(directExo) {
        onDispose { directExo?.release() }
    }
    LaunchedEffect(directExo, muted, paused) {
        directExo?.volume = if (muted) 0f else 1f
        directExo?.playWhenReady = !paused
    }
    LaunchedEffect(ytWebView, muted, paused) {
        val wv = ytWebView ?: return@LaunchedEffect
        wv.evaluateJavascript("window.brSetHeroState && window.brSetHeroState($paused, $muted);", null)
    }

    Box(
        modifier = modifier
            .background(Color(0xFF0A0B0F))
            .clickable(enabled = trailerUrl.isBlank()) { onOpenMain() },
    ) {
        // Base artwork (ALWAYS visible until video actually starts playing — ZERO black screen!)
        if (effectiveArt.isNotBlank()) {
            AsyncImage(
                model = effectiveArt,
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (canAutoPlayDirect && directExo != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = directExo
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else if (canAutoPlayYouTube && youtubeId != null && !ytFailed) {
            val html = remember(youtubeId) {
                """
                <!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1">
                <style>html,body{margin:0;padding:0;width:100%;height:100%;overflow:hidden;background:transparent;}
                #player,iframe{position:absolute;inset:0;width:100%;height:100%;border:0;pointer-events:none;}</style>
                </head><body>
                <div id="player"></div>
                <script>
                var tag=document.createElement('script');tag.src='https://www.youtube.com/iframe_api';
                document.head.appendChild(tag);
                var player;
                function onYouTubeIframeAPIReady(){
                  player=new YT.Player('player',{
                    videoId:'$youtubeId',
                    host:'https://www.youtube-nocookie.com',
                    playerVars:{autoplay:1,mute:1,controls:0,modestbranding:1,rel:0,iv_load_policy:3,disablekb:1,fs:0,loop:1,playlist:'$youtubeId',playsinline:1,enablejsapi:1,origin:'https://www.youtube-nocookie.com'},
                    events:{
                      onReady:function(e){try{e.target.mute();e.target.playVideo();}catch(_){}},
                      onStateChange:function(e){
                        if(e.data===1&&window.BRPlayHero&&window.BRPlayHero.onPlaying){window.BRPlayHero.onPlaying();}
                      },
                      onError:function(e){
                        if(window.BRPlayHero&&window.BRPlayHero.onError){window.BRPlayHero.onError(String(e.data));}
                      }
                    }
                  });
                }
                window.brSetHeroState=function(p,m){
                  if(!player)return;
                  try{if(m)player.mute();else player.unMute();}catch(_){}
                  try{if(p)player.pauseVideo();else player.playVideo();}catch(_){}
                };
                </script></body></html>
                """.trimIndent()
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.userAgentString = settings.userAgentString + " Mobile"
                        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        addJavascriptInterface(
                            object {
                                @android.webkit.JavascriptInterface
                                fun onPlaying() {
                                    post { ytPlaying = true }
                                }
                                @android.webkit.JavascriptInterface
                                fun onError(code: String) {
                                    post { ytFailed = true }
                                }
                            },
                            "BRPlayHero",
                        )
                        webChromeClient = object : WebChromeClient() {
                            override fun getDefaultVideoPoster(): android.graphics.Bitmap? =
                                android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val u = request?.url?.toString().orEmpty()
                                return !u.contains("youtube") && !u.contains("googlevideo") && !u.contains("ytimg")
                            }
                        }
                        loadDataWithBaseURL("https://www.youtube-nocookie.com/", html, "text/html", "utf-8", null)
                        ytWebView = this
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = ytAlpha },
                onRelease = { webView ->
                    ytWebView = null
                    webView.stopLoading()
                    webView.destroy()
                },
            )
        }

        // Cinematic bottom vignette blending hero into modal body
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.42f),
                        0.32f to Color.Transparent,
                        0.72f to Color.Black.copy(alpha = 0.18f),
                        1.0f to Color(0xFF0A0B0F).copy(alpha = 0.92f),
                    )
                )
        )

        // Centered Play button when no inline video is playing yet or embed failed
        if ((!canAutoPlayDirect && !canAutoPlayYouTube) || (canAutoPlayYouTube && (!ytPlaying || ytFailed))) {
            if (!canAutoPlayDirect && !canAutoPlayYouTube && movie.logoUrl.isNotBlank()) {
                AsyncImage(
                    model = movie.logoUrl,
                    contentDescription = movie.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(logoPositionAlignment(movie.logoPosition))
                        .padding(16.dp)
                        .height(52.dp)
                        .fillMaxWidth(0.60f),
                )
            }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.92f), CircleShape)
                    .clickable {
                        if (canAutoPlayYouTube && trailerUrl.isNotBlank()) {
                            onOpenFullscreen(trailerUrl, "${movie.title} — Trailer ($sourceLabel)")
                        } else {
                            onOpenMain()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, "Assistir", tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }

        // Top-left transparent trailer source badge
        if (trailerUrl.isNotBlank()) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (paused) Color.Gray else Color(0xFFFF3B30))
                )
                Text(
                    text = "TRAILER • $sourceLabel",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp,
                )
            }
        }

        // Top-right close button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.58f))
                .border(0.9.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Close, "Fechar", tint = Color.White, modifier = Modifier.size(18.dp))
        }

        // Bottom-right custom BRPlay trailer controls (NO YouTube chrome!)
        if (canAutoPlayDirect || canAutoPlayYouTube) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable { paused = !paused },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        "Play/Pause trailer",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable { muted = !muted },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        "Som do trailer",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable { onOpenFullscreen(trailerUrl, "${movie.title} — Trailer ($sourceLabel)") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Fullscreen, "Tela cheia", tint = Color.White, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

/**
 * Spacious Netflix-style horizontal Episode Row:
 * Crisp 138x78dp 16:9 thumbnail + full readable title + synopsis + PT-BR/format badges.
 */
@Composable
private fun NetflixEpisodeRow(
    ep: Episode,
    fallbackArt: String,
    fgHigh: Color,
    fgMid: Color,
    cardBg: Color,
    cardBorder: Color,
    onClick: () -> Unit,
) {
    val rawHint = buildString {
        append(ep.videoUrls.joinToString(" ")).append(' ')
        ep.magnetUri?.let { append(it).append(' ') }
        ep.torrentUrl?.let { append(it).append(' ') }
        append(ep.title)
    }
    val formatBadge = remember(rawHint) {
        when {
            ep.videoUrls.any { it.isNotBlank() } -> detectFormatFromText(ep.videoUrls.first())
            !ep.magnetUri.isNullOrBlank() -> "MAGNET"
            !ep.torrentUrl.isNullOrBlank() -> "TORRENT"
            else -> ""
        }
    }
    val detectedAudio = remember(rawHint, ep.isDubbed) {
        val (aud, _) = detectLanguagesFromText(rawHint)
        val combined = buildList {
            if (ep.isDubbed) add("PT-BR")
            addAll(aud)
        }
        prioritizePortuguese(combined)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(0.75.dp, cardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(136.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.55f)),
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
                    .background(Color.Black.copy(alpha = 0.22f))
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .border(1.2.dp, Color.White.copy(alpha = 0.88f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, "Assistir", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            if (ep.duration.isNotBlank()) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(ep.duration, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "E${ep.number} • ${ep.title.ifBlank { "Episódio ${ep.number}" }}",
                color = fgHigh,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp,
            )
            if (ep.description.isNotBlank()) {
                Text(
                    text = ep.description,
                    color = fgMid,
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                if (detectedAudio.any(::isPortugueseTag)) {
                    MiniMetaPill("PT-BR", Color(0xFF30D158))
                } else if (ep.isSubtitled) {
                    MiniMetaPill("LEG PT", Color(0xFF64D2FF))
                }
                if (formatBadge.isNotBlank()) {
                    MiniMetaPill(formatBadge, Color(0xFFFFA056))
                }
                if (ep.resolution.isNotBlank()) {
                    MiniMetaPill(ep.resolution.uppercase(), Color.White.copy(alpha = 0.65f))
                }
            }
        }
    }
}

@Composable
private fun MiniMetaPill(label: String, tint: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(tint.copy(alpha = 0.16f))
            .border(0.6.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(label, color = tint, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/**
 * Pro-grade Netflix / YouTube inspired reaction button:
 * - Haptic tap pulse
 * - Dramatic spring overshoot bounce + directional thumb tilt
 * - Double expanding shockwave halo rings
 * - 12-particle confetti + 4-point star sparkle burst
 * - Smooth animated outlined -> filled icon morph + glowing pill label
 */
@Composable
private fun AnimatedReactionButton(
    filledIcon: ImageVector,
    outlinedIcon: ImageVector,
    label: String,
    activeLabel: String,
    active: Boolean,
    activeColor: Color,
    secondaryBurstColor: Color,
    tiltPeakDeg: Float,
    tiltRestDeg: Float,
    fgHigh: Color,
    chipBg: Color,
    chipBorder: Color,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val burstProgress = remember { Animatable(1f) }
    val scale = remember { Animatable(1f) }
    val rotation = remember { Animatable(0f) }
    val pillBg by animateColorAsState(
        targetValue = if (active) activeColor.copy(alpha = 0.22f) else chipBg,
        animationSpec = tween(240),
        label = "reactionBg",
    )
    val pillBorder by animateColorAsState(
        targetValue = if (active) activeColor.copy(alpha = 0.85f) else chipBorder,
        animationSpec = tween(240),
        label = "reactionBorder",
    )
    val contentTint by animateColorAsState(
        targetValue = if (active) activeColor else fgHigh,
        animationSpec = tween(220),
        label = "reactionTint",
    )

    LaunchedEffect(active) {
        if (active) {
            burstProgress.snapTo(0f)
            scale.snapTo(0.65f)
            rotation.snapTo(tiltPeakDeg)
            scale.animateTo(1.38f, spring(dampingRatio = 0.34f, stiffness = 560f))
            scale.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 360f))
        } else {
            scale.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 460f))
            rotation.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 420f))
        }
    }
    LaunchedEffect(active) {
        if (active) {
            rotation.animateTo(tiltRestDeg, spring(dampingRatio = 0.32f, stiffness = 280f))
        }
    }
    LaunchedEffect(active) {
        if (active) {
            burstProgress.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        }
    }

    Box(contentAlignment = Alignment.Center) {
        if (burstProgress.value < 0.99f && active) {
            Canvas(modifier = Modifier.size(96.dp)) {
                val p = burstProgress.value
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = size.minDimension * 0.48f
                val ringAlpha = (1f - p).coerceIn(0f, 1f)

                // Outer primary shockwave ring
                drawCircle(
                    color = activeColor.copy(alpha = ringAlpha * 0.65f),
                    radius = maxR * (0.34f + p * 0.66f),
                    center = Offset(cx, cy),
                    style = Stroke(width = (4f * (1f - p)).coerceAtLeast(0.6f)),
                )
                // Inner secondary shockwave ring
                if (p > 0.08f) {
                    val p2 = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
                    drawCircle(
                        color = secondaryBurstColor.copy(alpha = (1f - p2) * 0.55f),
                        radius = maxR * (0.28f + p2 * 0.52f),
                        center = Offset(cx, cy),
                        style = Stroke(width = (2.8f * (1f - p2)).coerceAtLeast(0.4f)),
                    )
                }

                // 12 radial confetti dots + 4-point star sparkles
                val count = 12
                for (i in 0 until count) {
                    val angle = (i * (360f / count) + (if (i % 2 == 0) 0f else 12f)) * (PI / 180.0)
                    val speedFactor = if (i % 2 == 0) 1.0f else 0.78f
                    val dist = maxR * (0.34f + p * 0.64f * speedFactor)
                    val px = cx + (cos(angle) * dist).toFloat()
                    val py = cy + (sin(angle) * dist).toFloat()
                    val col = if (i % 3 == 0) secondaryBurstColor else activeColor

                    if (i % 2 == 0) {
                        // Crisp 4-point sparkle star
                        val sr = (6.5f * (1f - p * 0.6f)).coerceAtLeast(1.4f)
                        val star = Path().apply {
                            moveTo(px, py - sr)
                            lineTo(px + sr * 0.34f, py - sr * 0.34f)
                            lineTo(px + sr, py)
                            lineTo(px + sr * 0.34f, py + sr * 0.34f)
                            lineTo(px, py + sr)
                            lineTo(px - sr * 0.34f, py + sr * 0.34f)
                            lineTo(px - sr, py)
                            lineTo(px - sr * 0.34f, py - sr * 0.34f)
                            close()
                        }
                        drawPath(path = star, color = col.copy(alpha = ringAlpha))
                    } else {
                        drawCircle(
                            color = col.copy(alpha = ringAlpha),
                            radius = (4.8f * (1f - p * 0.62f)).coerceAtLeast(1.1f),
                            center = Offset(px, py),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .height(42.dp)
                .clip(CircleShape)
                .background(pillBg)
                .border(1.dp, pillBorder, CircleShape)
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (active) filledIcon else outlinedIcon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        rotationZ = rotation.value
                    },
            )
            AnimatedContent(
                targetState = if (active) activeLabel else label,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.84f)) togetherWith
                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.88f))
                },
                label = "reactionText",
            ) { txt ->
                Text(
                    text = txt,
                    color = contentTint,
                    fontSize = 12.5.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}
