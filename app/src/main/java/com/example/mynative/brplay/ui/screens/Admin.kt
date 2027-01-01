@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.ui.viewinterop.AndroidView
import com.example.mynative.brplay.data.AvatarCatalog
import com.example.mynative.brplay.data.Banner
import com.example.mynative.brplay.data.CatalogRepository
import com.example.mynative.brplay.data.Episode
import com.example.mynative.brplay.data.LOGO_POSITIONS
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.PageDef
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.data.SearchLanguageFilter
import com.example.mynative.brplay.data.SubtitleResult
import com.example.mynative.brplay.data.SubtitleSearch
import com.example.mynative.brplay.data.Tmdb
import com.example.mynative.brplay.data.TmdbMediaImages
import com.example.mynative.brplay.data.TmdbPosterOption
import com.example.mynative.brplay.data.TmdbVideoOption
import com.example.mynative.brplay.data.TorrentResult
import com.example.mynative.brplay.data.TorrentSearch
import com.example.mynative.brplay.data.WebStreamExtractor
import com.example.mynative.brplay.data.defaultPages
import com.example.mynative.brplay.data.detectMediaSource
import com.example.mynative.brplay.data.isPortugueseTag
import com.example.mynative.brplay.ui.components.GlassSurface
import com.example.mynative.brplay.ui.components.logoPositionAlignment
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import com.example.mynative.brplay.ui.theme.RedNetflix
import kotlinx.coroutines.launch

private enum class AdminPage(val title: String) {
    Menu("Painel Admin"),
    Banner("Editar Banner"),
    Pages("Páginas e Carrosséis"),
    AddWizard("Adicionar Filmes/Séries"),
    EditContent("Editar Conteúdos"),
    Avatars("Perfis e Avatares"),
    MovieForm("Editor de Título"),
}

private enum class MediaTab(val label: String) {
    Poster("Capa"),
    Logo("Logo"),
    Backdrop("Fundo"),
}

@Composable
fun AdminScreen(
    repo: CatalogRepository,
    banner: Banner = Banner(),
    pages: List<PageDef> = defaultPages(),
    profiles: List<Profile> = emptyList(),
    existing: List<Movie>,
    onSaveBanner: (Banner) -> Unit = {},
    onSavePages: (List<PageDef>) -> Unit = {},
    onSaveProfiles: (List<Profile>) -> Unit = {},
    onUpdateProfile: (Profile) -> Unit = {},
    onDeleteProfile: (Long) -> Unit = {},
    onSave: (Movie, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var currentPage by remember { mutableStateOf(AdminPage.Menu) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    val safePages = pages.ifEmpty { defaultPages() }

    var editingMovie by remember { mutableStateOf<Movie?>(null) }
    var editingSeasons by remember { mutableStateOf<List<Int>>(emptyList()) }
    var returnFromForm by remember { mutableStateOf(AdminPage.AddWizard) }

    fun navigate(to: AdminPage) {
        currentPage = to
    }

    fun showToast(msg: String) {
        toastMessage = msg
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        // Native pinned top header
        Row(
            Modifier
                .fillMaxWidth()
                .background(palette.bg.copy(alpha = 0.96f))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassSurface(
                modifier = Modifier
                    .size(40.dp)
                    .clickable {
                        when (currentPage) {
                            AdminPage.Menu -> onBack()
                            AdminPage.MovieForm -> {
                                editingMovie = null
                                editingSeasons = emptyList()
                                navigate(returnFromForm)
                            }
                            else -> navigate(AdminPage.Menu)
                        }
                    },
                shape = CircleShape,
                cornerRadius = 20.dp,
                glassOpacity = 28,
                backdrop = null,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = palette.textHigh,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                currentPage.title,
                color = palette.textHigh,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        AnimatedVisibility(visible = toastMessage != null) {
            toastMessage?.let { msg ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accent.copy(alpha = 0.16f))
                        .border(0.8.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(msg, color = palette.textHigh, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Filled.Close,
                        "Fechar",
                        tint = palette.textMid,
                        modifier = Modifier.size(18.dp).clickable { toastMessage = null },
                    )
                }
            }
        }

        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                (fadeIn(tween(210)) + slideInHorizontally(
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
                    initialOffsetX = { if (forward) it / 8 else -it / 8 },
                )) togetherWith (fadeOut(tween(130)) + slideOutHorizontally(
                    targetOffsetX = { if (forward) -it / 10 else it / 10 },
                ))
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "adminPageAnim",
        ) { page ->
            when (page) {
                AdminPage.Menu -> AdminMenuView(
                    banner = banner,
                    movies = existing,
                    movieCount = existing.size,
                    profileCount = profiles.size,
                    pageCount = safePages.size,
                    carouselCount = safePages.sumOf { it.carousels.size },
                    onOpenBanner = { navigate(AdminPage.Banner) },
                    onOpenPages = { navigate(AdminPage.Pages) },
                    onOpenAddWizard = { navigate(AdminPage.AddWizard) },
                    onOpenEditContent = { navigate(AdminPage.EditContent) },
                    onOpenAvatars = { navigate(AdminPage.Avatars) },
                    onQuickEditMovie = { movie ->
                        editingMovie = movie
                        editingSeasons = emptyList()
                        returnFromForm = AdminPage.Menu
                        navigate(AdminPage.MovieForm)
                    },
                )

                AdminPage.Banner -> AdminBannerEditor(
                    repo = repo,
                    initial = banner,
                    onSaveBanner = { updated ->
                        onSaveBanner(updated)
                        showToast("Banner principal salvo!")
                        navigate(AdminPage.Menu)
                    },
                )

                AdminPage.Pages -> AdminPagesEditor(
                    pages = safePages,
                    existing = existing,
                    onSavePages = onSavePages,
                    onNotify = { showToast(it) },
                )

                AdminPage.AddWizard -> AdminAddWizardView(
                    repo = repo,
                    pages = safePages,
                    onSavePages = onSavePages,
                    onReadyForForm = { movie, seasonNumbers ->
                        editingMovie = movie
                        editingSeasons = seasonNumbers
                        returnFromForm = AdminPage.AddWizard
                        navigate(AdminPage.MovieForm)
                    },
                    onManual = { pageName, section ->
                        editingMovie = Movie(pageName = pageName, section = section)
                        editingSeasons = emptyList()
                        returnFromForm = AdminPage.AddWizard
                        navigate(AdminPage.MovieForm)
                    },
                    onNotify = { showToast(it) },
                )

                AdminPage.EditContent -> AdminEditContentView(
                    pages = safePages,
                    existing = existing,
                    onOpenBanner = { navigate(AdminPage.Banner) },
                    onEditMovie = { movie ->
                        editingMovie = movie
                        editingSeasons = emptyList()
                        returnFromForm = AdminPage.EditContent
                        navigate(AdminPage.MovieForm)
                    },
                    onDeleteMovie = { id, title ->
                        onDelete(id)
                        showToast("\"$title\" removido!")
                    },
                )

                AdminPage.Avatars -> AdminAvatarsView(
                    profiles = profiles,
                    onAddProfile = { name, avatarUri ->
                        val nextId = (profiles.maxOfOrNull { it.id } ?: 0L) + 1L
                        val created = Profile(
                            id = nextId,
                            name = name.ifBlank { "Perfil $nextId" },
                            avatar = avatarUri,
                            colorIndex = (nextId % 4).toInt(),
                        )
                        onSaveProfiles(profiles + created)
                        showToast("Perfil \"${created.name}\" criado!")
                    },
                    onUpdateProfile = { updated ->
                        onUpdateProfile(updated)
                        showToast("Perfil \"${updated.name}\" atualizado!")
                    },
                    onDeleteProfile = { id ->
                        onDeleteProfile(id)
                        showToast("Perfil excluído.")
                    },
                )

                AdminPage.MovieForm -> AdminMovieFormView(
                    repo = repo,
                    initial = editingMovie ?: Movie(),
                    initialSeasonNumbers = editingSeasons,
                    pages = safePages,
                    onSave = { movie, section, pageName ->
                        onSave(movie, section, pageName)
                        showToast("\"${movie.title}\" salvo em $pageName → $section!")
                        editingMovie = null
                        editingSeasons = emptyList()
                        navigate(AdminPage.Menu)
                    },
                    onNotify = { showToast(it) },
                )
            }
        }
    }
}

@Composable
private fun AdminSectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.card)
            .border(0.75.dp, palette.divider, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column {
            Text(title, color = palette.textHigh, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = palette.textMid, fontSize = 12.5.sp)
            }
        }
        content()
    }
}

@Composable
private fun AdminMenuView(
    banner: Banner,
    movies: List<Movie>,
    movieCount: Int,
    profileCount: Int,
    pageCount: Int,
    carouselCount: Int,
    onOpenBanner: () -> Unit,
    onOpenPages: () -> Unit,
    onOpenAddWizard: () -> Unit,
    onOpenEditContent: () -> Unit,
    onOpenAvatars: () -> Unit,
    onQuickEditMovie: (Movie) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val totalEpisodes = remember(movies) { movies.sumOf { it.episodes.size } }
    val missingLinksCount = remember(movies) {
        movies.count { m ->
            val hasMain = m.videoUrls.any { it.isNotBlank() } || !m.magnetUri.isNullOrBlank() || !m.torrentUrl.isNullOrBlank()
            val hasEp = m.episodes.any { e -> e.videoUrls.any { it.isNotBlank() } || !e.magnetUri.isNullOrBlank() || !e.torrentUrl.isNullOrBlank() }
            !hasMain && !hasEp
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Live Featured Banner Preview Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.card)
                    .border(0.85.dp, palette.divider, RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenBanner),
            ) {
                val previewArt = banner.imageUrl.ifBlank { movies.firstOrNull()?.backdropUrl.orEmpty() }
                if (previewArt.isNotBlank()) {
                    AsyncImage(
                        model = previewArt,
                        contentDescription = "Banner Principal",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.25f),
                                0.55f to Color.Black.copy(alpha = 0.45f),
                                1.0f to Color.Black.copy(alpha = 0.90f),
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.60f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        "BANNER DA HOME",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp,
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            banner.title.ifBlank { "Sem banner definido" },
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (banner.trailerUrl.isNotBlank()) "Trailer ativo • Toque para editar" else "Toque para definir capa, logo e trailer",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        Text("Editar", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Bento 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatChip("$movieCount", "Títulos no catálogo", Modifier.weight(1f), tint = palette.accent)
                    StatChip("$totalEpisodes", "Episódios", Modifier.weight(1f), tint = Color(0xFF64D2FF))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatChip("$pageCount / $carouselCount", "Páginas / Seções", Modifier.weight(1f), tint = Color(0xFFBF5AF2))
                    StatChip(
                        if (missingLinksCount > 0) "$missingLinksCount sem link" else "$profileCount perfis",
                        if (missingLinksCount > 0) "Pendências" else "Ativos",
                        Modifier.weight(1f),
                        tint = if (missingLinksCount > 0) Color(0xFFFFA056) else Color(0xFF30D158),
                    )
                }
            }
        }

        // Primary 2-column Studio Action Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminStudioTile(
                        title = "Adicionar",
                        subtitle = "TMDB + Trailer + Links",
                        icon = Icons.Filled.Add,
                        accent = palette.accent,
                        highlighted = true,
                        onClick = onOpenAddWizard,
                        modifier = Modifier.weight(1f),
                    )
                    AdminStudioTile(
                        title = "Catálogo",
                        subtitle = "Editar capas e episódios",
                        icon = Icons.Filled.Edit,
                        accent = Color(0xFF64D2FF),
                        onClick = onOpenEditContent,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminStudioTile(
                        title = "Páginas",
                        subtitle = "Seções e carrosséis",
                        icon = Icons.Filled.Folder,
                        accent = Color(0xFFBF5AF2),
                        onClick = onOpenPages,
                        modifier = Modifier.weight(1f),
                    )
                    AdminStudioTile(
                        title = "Perfis",
                        subtitle = "Avatares e nomes",
                        icon = Icons.Filled.Person,
                        accent = Color(0xFF30D158),
                        onClick = onOpenAvatars,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Quick 1-tap recent catalog strip
        if (movies.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Edição rápida", color = palette.textHigh, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Ver todos",
                            color = palette.accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable(onClick = onOpenEditContent),
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(movies.take(12), key = { it.id ?: it.title }) { m ->
                            val hasLink = m.videoUrls.any { it.isNotBlank() } ||
                                !m.magnetUri.isNullOrBlank() ||
                                m.episodes.any { e -> e.videoUrls.any { it.isNotBlank() } || !e.magnetUri.isNullOrBlank() }
                            Column(
                                modifier = Modifier
                                    .width(104.dp)
                                    .clickable { onQuickEditMovie(m) },
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.67f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.card)
                                        .border(0.75.dp, palette.divider, RoundedCornerShape(12.dp)),
                                ) {
                                    AsyncImage(
                                        model = m.imageUrl,
                                        contentDescription = m.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (!hasLink) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(5.dp)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFFA056)),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(5.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            if (m.episodes.isNotEmpty()) "${m.episodes.size} ep" else m.resolution.ifBlank { "HD" },
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                                Text(
                                    m.title,
                                    color = palette.textHigh,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AdminStudioTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBrPlayPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (highlighted) {
                    Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.78f)))
                } else {
                    Brush.linearGradient(listOf(palette.card, palette.card))
                }
            )
            .border(
                0.85.dp,
                if (highlighted) Color.White.copy(alpha = 0.25f) else palette.divider,
                RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (highlighted) Color.White.copy(alpha = 0.22f) else accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (highlighted) Color.White else accent, modifier = Modifier.size(21.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                color = if (highlighted) Color.White else palette.textHigh,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            Text(
                subtitle,
                color = if (highlighted) Color.White.copy(alpha = 0.86f) else palette.textMid,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatChip(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    val palette = LocalBrPlayPalette.current
    val resolvedTint = tint ?: palette.accent
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card)
            .border(0.75.dp, palette.divider, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(resolvedTint)
        )
        Column {
            Text(value, color = palette.textHigh, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 1)
            Text(label, color = palette.textMid, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AdminMenuCard(
    title: String,
    desc: String,
    icon: ImageVector,
    accentBg: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (accentBg) palette.accent.copy(alpha = 0.14f) else palette.card)
            .border(0.8.dp, if (accentBg) palette.accent.copy(alpha = 0.40f) else palette.divider, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (accentBg) palette.accent else palette.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (accentBg) Color.White else palette.accent, modifier = Modifier.size(23.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.textHigh, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(desc, color = palette.textMid, fontSize = 12.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
        Icon(Icons.Filled.ChevronRight, null, tint = palette.textLow, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun AdminField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    maxLines: Int = 1,
) {
    val palette = LocalBrPlayPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 13.sp) },
        singleLine = singleLine,
        maxLines = maxLines,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.divider,
            focusedContainerColor = palette.inputBg,
            unfocusedContainerColor = palette.inputBg,
            focusedTextColor = palette.textHigh,
            unfocusedTextColor = palette.textHigh,
            focusedLabelColor = palette.accent,
            unfocusedLabelColor = palette.textMid,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun TmdbMediaPickerSheet(
    repo: CatalogRepository,
    mediaType: String,
    tmdbId: Long,
    initialTab: MediaTab,
    title: String,
    onPickPoster: (String) -> Unit,
    onPickLogo: (String) -> Unit,
    onPickBackdrop: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var tab by remember { mutableStateOf(initialTab) }
    var langFilter by remember { mutableStateOf("all") }
    var images by remember { mutableStateOf(TmdbMediaImages()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(mediaType, tmdbId) {
        loading = true
        images = repo.fetchTmdbMediaImages(mediaType, tmdbId)
        loading = false
    }

    val currentItems: List<TmdbPosterOption> = when (tab) {
        MediaTab.Poster -> images.posters
        MediaTab.Logo -> images.logos
        MediaTab.Backdrop -> images.backdrops
    }
    val availableLangs = remember(currentItems) {
        listOf("all") + currentItems.map { it.lang }.distinct().sortedBy {
            when (it) { "pt" -> 0; "none" -> 1; "en" -> 2; "es" -> 3; else -> 9 }
        }
    }
    val filtered = remember(currentItems, langFilter) {
        if (langFilter == "all") currentItems else currentItems.filter { it.lang == langFilter }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Galeria TMDB · $title", color = palette.textHigh, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MediaTab.entries.forEach { t ->
                    val active = tab == t
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (active) palette.accent else palette.card)
                            .border(0.75.dp, if (active) palette.accent else palette.divider, CircleShape)
                            .clickable {
                                tab = t
                                langFilter = "all"
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(t.label, color = if (active) Color.White else palette.textHigh, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (availableLangs.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableLangs) { code ->
                        val active = langFilter == code
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(if (active) palette.textHigh else palette.card)
                                .border(0.7.dp, if (active) palette.textHigh else palette.divider, CircleShape)
                                .clickable { langFilter = code }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                Tmdb.languageLabel(code),
                                color = if (active) palette.bg else palette.textHigh,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            if (loading) {
                Box(Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent)
                }
            } else if (filtered.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    Text("Nenhuma imagem encontrada para este filtro.", color = palette.textMid, fontSize = 14.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (tab == MediaTab.Poster) 3 else 2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().height(420.dp),
                ) {
                    items(filtered, key = { "${tab.name}-${it.url}" }) { option ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(if (tab == MediaTab.Poster) 0.667f else 1.77f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (tab == MediaTab.Logo) Color(0xFF1A1A20) else palette.inputBg)
                                .border(0.8.dp, palette.divider, RoundedCornerShape(12.dp))
                                .clickable {
                                    when (tab) {
                                        MediaTab.Poster -> onPickPoster(option.url)
                                        MediaTab.Logo -> onPickLogo(option.url)
                                        MediaTab.Backdrop -> onPickBackdrop(option.url)
                                    }
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            AsyncImage(
                                model = option.url,
                                contentDescription = tab.label,
                                contentScale = if (tab == MediaTab.Logo) ContentScale.Fit else ContentScale.Crop,
                                modifier = if (tab == MediaTab.Logo) Modifier.fillMaxSize().padding(10.dp) else Modifier.fillMaxSize(),
                            )
                            Box(
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(Tmdb.languageLabel(option.lang), color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBannerEditor(
    repo: CatalogRepository,
    initial: Banner,
    onSaveBanner: (Banner) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val scope = rememberCoroutineScope()
    var title by remember(initial) { mutableStateOf(initial.title) }
    var subtitle by remember(initial) { mutableStateOf(initial.subtitle) }
    var genre by remember(initial) { mutableStateOf(initial.genre) }
    var imageUrl by remember(initial) { mutableStateOf(initial.imageUrl) }
    var logoUrl by remember(initial) { mutableStateOf(initial.logoUrl) }
    var logoPosition by remember(initial) { mutableStateOf(initial.logoPosition.ifBlank { "bottom_center" }) }
    var trailerUrl by remember(initial) { mutableStateOf(initial.trailerUrl) }
    var search by remember { mutableStateOf("") }
    var matches by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var pickerTarget by remember { mutableStateOf<Pair<Movie, MediaTab>?>(null) }
    var lastPickedMovie by remember { mutableStateOf<Movie?>(null) }
    var showTrailerPicker by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (imageUrl.isNotBlank()) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(0.9.dp, palette.divider, RoundedCornerShape(20.dp)),
                ) {
                    AsyncImage(imageUrl, "Preview", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to if (logoPosition.startsWith("top")) Color.Black.copy(alpha = 0.48f) else Color.Transparent,
                                0.5f to Color.Black.copy(alpha = 0.16f),
                                1f to Color.Black.copy(alpha = 0.88f),
                            )
                        )
                    )
                    if (logoUrl.isNotBlank()) {
                        AsyncImage(
                            logoUrl,
                            "Logo",
                            Modifier
                                .align(logoPositionAlignment(logoPosition))
                                .padding(horizontal = 16.dp, vertical = if (logoPosition == "center") 0.dp else 18.dp)
                                .height(48.dp)
                                .width(172.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Column(Modifier.align(logoPositionAlignment(logoPosition)).padding(16.dp)) {
                            Text(title.ifBlank { "Prévia do Banner" }, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                            if (subtitle.isNotBlank()) {
                                Text(subtitle, color = Color.White.copy(alpha = 0.86f), fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            AdminSectionCard("Buscar no TMDB", "Preencha capa, logo e texto automaticamente") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AdminField(search, { search = it }, "Ex.: Jujutsu Kaisen, Naruto", modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (search.trim().length >= 2) {
                                scope.launch {
                                    searching = true
                                    matches = repo.searchTmdb(search.trim())
                                    searching = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.height(54.dp),
                    ) {
                        if (searching) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        else Icon(Icons.Filled.Search, null, tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                }
                if (matches.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(matches.take(12)) { m ->
                            Column(
                                Modifier
                                    .width(90.dp)
                                    .clickable {
                                        imageUrl = m.backdropUrl.ifBlank { m.imageUrl }
                                        title = m.title
                                        subtitle = listOf(m.year, m.rating).filter { it.isNotBlank() }.joinToString(" • ")
                                        genre = m.genre
                                        lastPickedMovie = m
                                        if (m.tmdbId != null) pickerTarget = m to MediaTab.Logo
                                    },
                            ) {
                                AsyncImage(
                                    m.imageUrl,
                                    m.title,
                                    Modifier.fillMaxWidth().aspectRatio(0.667f).clip(RoundedCornerShape(10.dp)).background(palette.inputBg),
                                    contentScale = ContentScale.Crop,
                                )
                                Text(m.title, color = palette.textHigh, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        item {
            AdminSectionCard("Posição do Logo no Banner", "Escolha onde o logotipo aparece no banner principal") {
                LogoPositionSelector(
                    selected = logoPosition,
                    onSelect = { logoPosition = it },
                )
            }
        }

        item {
            AdminSectionCard("Dados do Banner") {
                AdminField(title, { title = it }, "Título")
                AdminField(subtitle, { subtitle = it }, "Subtítulo")
                AdminField(genre, { genre = it }, "Gêneros")
                AdminField(imageUrl, { imageUrl = it }, "URL da Capa / Fundo")
                AdminField(logoUrl, { logoUrl = it }, "URL do Logotipo (opcional)")
                AdminField(trailerUrl, { trailerUrl = it }, "URL do Trailer (YouTube / .mp4 / .m3u8)")
                TrailerSourceBadgeRow(trailerUrl)
                if (lastPickedMovie?.tmdbId != null) {
                    Button(
                        onClick = { showTrailerPicker = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Icon(Icons.Filled.Videocam, null, tint = palette.accent, modifier = Modifier.size(19.dp))
                        Text("Buscar Trailers (PT-BR / YouTube)", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSaveBanner(
                        Banner(
                            title = title.trim(),
                            subtitle = subtitle.trim(),
                            genre = genre.trim(),
                            imageUrl = imageUrl.trim(),
                            logoUrl = logoUrl.trim(),
                            logoPosition = logoPosition,
                            trailerUrl = trailerUrl.trim(),
                        )
                    )
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = RedNetflix),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Text("Salvar Banner", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
        item { Spacer(Modifier.height(26.dp)) }
    }

    pickerTarget?.let { (movie, tab) ->
        val tid = movie.tmdbId ?: return@let
        TmdbMediaPickerSheet(
            repo = repo,
            mediaType = movie.mediaType,
            tmdbId = tid,
            initialTab = tab,
            title = movie.title,
            onPickPoster = { imageUrl = it },
            onPickLogo = { logoUrl = it },
            onPickBackdrop = { imageUrl = it },
            onDismiss = { pickerTarget = null },
        )
    }

    val trailerTarget = lastPickedMovie
    val trailerTmdbId = trailerTarget?.tmdbId
    if (showTrailerPicker && trailerTarget != null && trailerTmdbId != null) {
        TmdbTrailerPickerSheet(
            repo = repo,
            mediaType = trailerTarget.mediaType,
            tmdbId = trailerTmdbId,
            title = trailerTarget.title,
            onPickTrailer = { url -> trailerUrl = url },
            onDismiss = { showTrailerPicker = false },
        )
    }
}

@Composable
private fun AdminPagesEditor(
    pages: List<PageDef>,
    existing: List<Movie>,
    onSavePages: (List<PageDef>) -> Unit,
    onNotify: (String) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var selectedPageName by remember { mutableStateOf(pages.firstOrNull()?.name ?: "Home") }
    var newPageName by remember { mutableStateOf("") }
    var newCarouselName by remember { mutableStateOf("") }

    val selectedPage = pages.firstOrNull { it.name == selectedPageName } ?: pages.first()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pages, key = { it.name }) { p ->
                    val active = p.name == selectedPage.name
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (active) palette.accent else palette.card)
                            .border(0.8.dp, if (active) palette.accent else palette.divider, CircleShape)
                            .clickable { selectedPageName = p.name }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        Text(p.name, color = if (active) Color.White else palette.textHigh, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            AdminSectionCard(
                title = "Carrosséis em \"${selectedPage.name}\"",
                subtitle = "Cada página exibe apenas conteúdos vinculados a ela",
            ) {
                selectedPage.carousels.forEach { car ->
                    val count = existing.count {
                        (it.pageName.equals(selectedPage.name, true) || it.visibleIn.any { v -> v.equals(selectedPage.name, true) }) &&
                            it.section.equals(car, true)
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.inputBg)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(car, color = palette.textHigh, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("$count título(s)", color = palette.textMid, fontSize = 12.sp)
                        }
                        IconButton(onClick = {
                            val updated = pages.map { p ->
                                if (p.name == selectedPage.name) p.copy(carousels = p.carousels.filterNot { it == car }) else p
                            }
                            onSavePages(updated)
                            onNotify("Carrossel \"$car\" removido.")
                        }) {
                            Icon(Icons.Filled.Delete, "Remover", tint = Color(0xFFFF453A), modifier = Modifier.size(19.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AdminField(newCarouselName, { newCarouselName = it }, "Novo carrossel (ex.: Animes)", modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            val clean = newCarouselName.trim()
                            if (clean.isNotBlank() && selectedPage.carousels.none { it.equals(clean, true) }) {
                                val updated = pages.map { p ->
                                    if (p.name == selectedPage.name) p.copy(carousels = p.carousels + clean) else p
                                }
                                onSavePages(updated)
                                newCarouselName = ""
                                onNotify("Carrossel \"$clean\" criado em ${selectedPage.name}!")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)),
                        modifier = Modifier.height(54.dp),
                    ) {
                        Icon(Icons.Filled.Add, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                    }
                }

                if (!selectedPage.isFixed) {
                    Text(
                        "Remover página \"${selectedPage.name}\"",
                        color = Color(0xFFFF453A),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            val updated = pages.filterNot { it.name == selectedPage.name }
                            onSavePages(updated)
                            selectedPageName = updated.firstOrNull()?.name ?: "Home"
                            onNotify("Página \"${selectedPage.name}\" removida.")
                        },
                    )
                }
            }
        }

        item {
            AdminSectionCard("Criar nova página", "Ex.: Animes, Infantil, Doramas") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AdminField(newPageName, { newPageName = it }, "Nome da nova página", modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            val clean = newPageName.trim()
                            if (clean.isNotBlank() && pages.none { it.name.equals(clean, true) }) {
                                val updated = pages + PageDef(clean, listOf("Destaques"), isFixed = false)
                                onSavePages(updated)
                                selectedPageName = clean
                                newPageName = ""
                                onNotify("Página \"$clean\" criada!")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.height(54.dp),
                    ) {
                        Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        item { Spacer(Modifier.height(26.dp)) }
    }
}

@Composable
private fun AdminAddWizardView(
    repo: CatalogRepository,
    pages: List<PageDef>,
    onSavePages: (List<PageDef>) -> Unit,
    onReadyForForm: (Movie, List<Int>) -> Unit,
    onManual: (String, String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(1) }
    var chosenPageName by remember { mutableStateOf(pages.firstOrNull()?.name ?: "Home") }
    val activePage = pages.firstOrNull { it.name == chosenPageName } ?: pages.first()
    var chosenSection by remember { mutableStateOf(activePage.carousels.firstOrNull() ?: "Em Alta") }
    var quickCarousel by remember { mutableStateOf("") }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    var pickedResult by remember { mutableStateOf<Movie?>(null) }
    var mediaImages by remember { mutableStateOf(TmdbMediaImages()) }
    var posterLangFilter by remember { mutableStateOf("all") }
    var loadingPosters by remember { mutableStateOf(false) }
    var loadingDetails by remember { mutableStateOf(false) }

    LaunchedEffect(chosenPageName, pages) {
        val page = pages.firstOrNull { it.name == chosenPageName } ?: pages.first()
        if (page.carousels.isNotEmpty() && page.carousels.none { it == chosenSection }) {
            chosenSection = page.carousels.first()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("1. Destino", "2. Buscar", "3. Capa").forEachIndexed { idx, label ->
                val s = idx + 1
                val active = step == s
                val done = step > s
                Box(
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(
                            when {
                                active -> palette.accent
                                done -> Color(0xFF30D158).copy(alpha = 0.20f)
                                else -> palette.card
                            }
                        )
                        .border(0.7.dp, if (active) palette.accent else palette.divider, CircleShape)
                        .clickable { if (s <= step || s == 2) step = s }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = when {
                            active -> Color.White
                            done -> Color(0xFF30D158)
                            else -> palette.textMid
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState >= initialState
                (fadeIn(tween(200)) + slideInHorizontally(initialOffsetX = { if (forward) it / 8 else -it / 8 }))
                    .togetherWith(fadeOut(tween(130)))
            },
            modifier = Modifier.weight(1f),
            label = "wizardStep",
        ) { currentStep ->
            when (currentStep) {
                1 -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        AdminSectionCard("Onde esse título vai aparecer?", "No próximo passo você pode marcar páginas extras também.") {
                            Text("Página principal", color = palette.textMid, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(pages, key = { it.name }) { p ->
                                    val active = p.name == chosenPageName
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .background(if (active) palette.accent else palette.inputBg)
                                            .border(0.8.dp, if (active) palette.accent else palette.divider, CircleShape)
                                            .clickable { chosenPageName = p.name }
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                    ) {
                                        Text(p.name, color = if (active) Color.White else palette.textHigh, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Carrossel em \"${activePage.name}\"", color = palette.textMid, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(activePage.carousels.ifEmpty { listOf("Em Alta") }) { car ->
                                    val active = car == chosenSection
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .background(if (active) palette.accent else palette.inputBg)
                                            .border(0.8.dp, if (active) palette.accent else palette.divider, CircleShape)
                                            .clickable { chosenSection = car }
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                    ) {
                                        Text(car, color = if (active) Color.White else palette.textHigh, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                AdminField(quickCarousel, { quickCarousel = it }, "Criar carrossel aqui (ex.: Animes)", modifier = Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        val clean = quickCarousel.trim()
                                        if (clean.isNotBlank() && activePage.carousels.none { it.equals(clean, true) }) {
                                            val updated = pages.map { p ->
                                                if (p.name == activePage.name) p.copy(carousels = p.carousels + clean) else p
                                            }
                                            onSavePages(updated)
                                            chosenSection = clean
                                            quickCarousel = ""
                                            onNotify("Carrossel \"$clean\" criado!")
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)),
                                    modifier = Modifier.height(54.dp),
                                ) {
                                    Icon(Icons.Filled.Add, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { step = 2 },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) {
                            Text("Continuar para Busca TMDB", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                        }
                    }
                }

                2 -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        AdminSectionCard("Destino: $chosenPageName → $chosenSection") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                AdminField(searchQuery, { searchQuery = it }, "Ex.: Jujutsu Kaisen, Ben 10", modifier = Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        if (searchQuery.trim().length >= 2) {
                                            scope.launch {
                                                searching = true
                                                searchResults = repo.searchTmdb(searchQuery.trim(), chosenSection, chosenPageName)
                                                searching = false
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    modifier = Modifier.height(54.dp),
                                ) {
                                    if (searching) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                    else Icon(Icons.Filled.Search, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.inputBg)
                                    .clickable { onManual(chosenPageName, chosenSection) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Filled.Add, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Text("Adicionar manualmente", color = palette.textHigh, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                    itemsIndexed(searchResults) { _, match ->
                        val isSeries = match.mediaType == "tv"
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.card)
                                .border(0.75.dp, palette.divider, RoundedCornerShape(16.dp))
                                .clickable {
                                    pickedResult = match
                                    posterLangFilter = "all"
                                    step = 3
                                    val tid = match.tmdbId
                                    if (tid != null) {
                                        scope.launch {
                                            loadingPosters = true
                                            mediaImages = repo.fetchTmdbMediaImages(match.mediaType, tid)
                                            loadingPosters = false
                                        }
                                    } else {
                                        mediaImages = TmdbMediaImages()
                                    }
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AsyncImage(
                                match.imageUrl,
                                match.title,
                                Modifier.width(56.dp).height(82.dp).clip(RoundedCornerShape(10.dp)).background(palette.inputBg),
                                contentScale = ContentScale.Crop,
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(match.title, color = palette.textHigh, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSeries) palette.accent.copy(alpha = 0.20f) else RedNetflix.copy(alpha = 0.20f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(if (isSeries) "SÉRIE" else "FILME", color = if (isSeries) palette.accent else RedNetflix, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (match.year.isNotBlank()) Text(match.year, color = palette.textMid, fontSize = 12.5.sp)
                                    if (match.rating.isNotBlank()) Text("★ ${match.rating}", color = palette.textMid, fontSize = 12.5.sp)
                                }
                                Text("Toque para escolher a capa", color = palette.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Icon(Icons.Filled.ChevronRight, null, tint = palette.textLow)
                        }
                    }
                }

                3 -> {
                    val item = pickedResult
                    val posters = mediaImages.posters
                    val defaultLogo = mediaImages.logos.firstOrNull { it.lang == "pt" }?.url
                        ?: mediaImages.logos.firstOrNull()?.url.orEmpty()
                    val availableLangs = remember(posters) {
                        listOf("all") + posters.map { it.lang }.distinct().sortedBy {
                            when (it) { "pt" -> 0; "none" -> 1; "en" -> 2; "es" -> 3; else -> 9 }
                        }
                    }
                    val filteredPosters = remember(posters, posterLangFilter) {
                        if (posterLangFilter == "all") posters else posters.filter { it.lang == posterLangFilter }
                    }

                    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                        Text(item?.title.orEmpty(), color = palette.textHigh, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                        Text("Escolha a capa desejada (você também pode trocar logo e fundo no editor)", color = palette.textMid, fontSize = 12.5.sp, modifier = Modifier.padding(bottom = 10.dp))

                        if (availableLangs.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                                items(availableLangs) { code ->
                                    val active = posterLangFilter == code
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .background(if (active) palette.accent else palette.card)
                                            .border(0.75.dp, if (active) palette.accent else palette.divider, CircleShape)
                                            .clickable { posterLangFilter = code }
                                            .padding(horizontal = 14.dp, vertical = 7.dp),
                                    ) {
                                        Text(Tmdb.languageLabel(code), color = if (active) Color.White else palette.textHigh, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (loadingPosters || loadingDetails) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(color = palette.accent)
                                    Text(if (loadingDetails) "Preenchendo todos os dados e temporadas..." else "Buscando capas no TMDB...", color = palette.textMid, fontSize = 13.5.sp)
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (item != null) {
                                        val tid = item.tmdbId
                                        if (tid != null) {
                                            scope.launch {
                                                loadingDetails = true
                                                val meta = repo.fetchTmdbDetails(item.mediaType, tid, item.imageUrl, chosenSection, chosenPageName)
                                                loadingDetails = false
                                                val m = (meta?.movie ?: item).let { if (it.logoUrl.isBlank()) it.copy(logoUrl = defaultLogo) else it }
                                                onReadyForForm(m, meta?.seasonNumbers.orEmpty())
                                            }
                                        } else {
                                            onReadyForForm(item, emptyList())
                                        }
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.card),
                                modifier = Modifier.fillMaxWidth().height(44.dp).padding(bottom = 10.dp),
                            ) {
                                Text("Usar capa padrão e auto-preencher", color = palette.textHigh, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            }

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(bottom = 24.dp),
                            ) {
                                items(filteredPosters, key = { it.url }) { option ->
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.667f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.inputBg)
                                            .border(0.8.dp, palette.divider, RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (item != null) {
                                                    val tid = item.tmdbId
                                                    if (tid != null) {
                                                        scope.launch {
                                                            loadingDetails = true
                                                            val meta = repo.fetchTmdbDetails(item.mediaType, tid, option.url, chosenSection, chosenPageName)
                                                            loadingDetails = false
                                                            val m = (meta?.movie ?: item.copy(imageUrl = option.url)).let {
                                                                if (it.logoUrl.isBlank()) it.copy(logoUrl = defaultLogo) else it
                                                            }
                                                            onReadyForForm(m, meta?.seasonNumbers.orEmpty())
                                                        }
                                                    } else {
                                                        onReadyForForm(item.copy(imageUrl = option.url), emptyList())
                                                    }
                                                }
                                            },
                                    ) {
                                        AsyncImage(option.url, "Capa", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                        Box(
                                            Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color.Black.copy(alpha = 0.68f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Text(Tmdb.languageLabel(option.lang), color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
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
private fun AdminEditContentView(
    pages: List<PageDef>,
    existing: List<Movie>,
    onOpenBanner: () -> Unit,
    onEditMovie: (Movie) -> Unit,
    onDeleteMovie: (String, String) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var filterPage by remember { mutableStateOf("Todas") }
    var search by remember { mutableStateOf("") }
    val pageFilters = remember(pages) { listOf("Todas") + pages.map { it.name } }
    val visibleList = remember(existing, filterPage, search) {
        existing.filter { m ->
            val matchPage = filterPage == "Todas" || m.pageName.equals(filterPage, true) || m.visibleIn.any { it.equals(filterPage, true) }
            val matchSearch = search.isBlank() || m.title.contains(search, true)
            matchPage && matchSearch
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            AdminMenuCard(
                title = "Editar Banner Principal",
                desc = "Alterar capa, logo, título ou trailer da Home",
                icon = Icons.Filled.Movie,
                onClick = onOpenBanner,
            )
            Spacer(Modifier.height(10.dp))
            AdminField(search, { search = it }, "Filtrar por nome...")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pageFilters) { name ->
                    val active = filterPage == name
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (active) palette.accent else palette.card)
                            .border(0.75.dp, if (active) palette.accent else palette.divider, CircleShape)
                            .clickable { filterPage = name }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(name, color = if (active) Color.White else palette.textHigh, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Cadastrados (${visibleList.size})", color = palette.textMid, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        items(visibleList, key = { it.id ?: it.title }) { m ->
            val seasonCount = m.episodes.map { it.season.coerceAtLeast(1) }.distinct().size
            val hasPlayable = m.videoUrls.any { it.isNotBlank() } ||
                !m.magnetUri.isNullOrBlank() ||
                !m.torrentUrl.isNullOrBlank() ||
                m.episodes.any { e -> e.videoUrls.any { it.isNotBlank() } || !e.magnetUri.isNullOrBlank() || !e.torrentUrl.isNullOrBlank() }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.card)
                    .border(0.75.dp, palette.divider, RoundedCornerShape(18.dp))
                    .clickable { onEditMovie(m) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    m.imageUrl,
                    m.title,
                    Modifier.width(56.dp).height(82.dp).clip(RoundedCornerShape(12.dp)).background(palette.inputBg),
                    contentScale = ContentScale.Crop,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(m.title, color = palette.textHigh, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val extraPages = if (m.visibleIn.isNotEmpty()) " + ${m.visibleIn.joinToString(", ")}" else ""
                    Text("${m.pageName}$extraPages → ${m.section}", color = palette.textMid, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (m.episodes.isNotEmpty()) {
                            Box(
                                Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFF64D2FF).copy(alpha = 0.16f)).padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text("${seasonCount}T · ${m.episodes.size}E", color = Color(0xFF64D2FF), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        } else if (m.resolution.isNotBlank()) {
                            Box(
                                Modifier.clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = 0.10f)).padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(m.resolution.uppercase(), color = palette.textHigh, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        if (m.isDubbed) {
                            Box(
                                Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFF30D158).copy(alpha = 0.18f)).padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text("PT-BR", color = Color(0xFF30D158), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        if (!hasPlayable) {
                            Box(
                                Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFFFFA056).copy(alpha = 0.20f)).padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text("SEM LINK", color = Color(0xFFFFA056), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
                IconButton(onClick = { onEditMovie(m) }) {
                    Icon(Icons.Filled.Edit, "Editar", tint = palette.accent, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { m.id?.let { onDeleteMovie(it, m.title) } }) {
                    Icon(Icons.Filled.Delete, "Apagar", tint = Color(0xFFFF453A), modifier = Modifier.size(20.dp))
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AdminAvatarsView(
    profiles: List<Profile>,
    onAddProfile: (String, String) -> Unit,
    onUpdateProfile: (Profile) -> Unit,
    onDeleteProfile: (Long) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var name by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf(AvatarCatalog.avatars.firstOrNull()?.assetUri ?: "🍿") }
    var editingProfile by remember { mutableStateOf<Profile?>(null) }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text("Perfis ativos (${profiles.size}) — toque para editar ou excluir", color = palette.textMid, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(profiles, key = { it.id }) { p ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        AvatarTile(p.avatar, p.colorIndex, p.name, size = 66, onClick = { editingProfile = p })
                        Box(
                            Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                                .border(1.5.dp, palette.bg, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Edit, null, tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                    }
                    Text(p.name, color = palette.textHigh, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        AdminField(name, { name = it }, "Nome do novo perfil")
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                onAddProfile(name.trim(), selectedUri)
                name = ""
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text("Criar Perfil com Avatar", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("Escolha o rosto do avatar", color = palette.textMid, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(AvatarCatalog.avatars, key = { it.order }) { avatar ->
                val selected = selectedUri == avatar.assetUri
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AvatarTile(
                        avatar = avatar.assetUri,
                        colorIndex = avatar.order % 4,
                        name = avatar.name,
                        size = 64,
                        borderWhite = selected,
                        onClick = { selectedUri = avatar.assetUri },
                    )
                    Text(avatar.name, color = if (selected) palette.accent else palette.textMid, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    editingProfile?.let { target ->
        ProfileEditorSheet(
            profile = target,
            canDelete = profiles.size > 1,
            onSave = onUpdateProfile,
            onDelete = onDeleteProfile,
            onDismiss = { editingProfile = null },
        )
    }
}

@Composable
private fun AdminMovieFormView(
    repo: CatalogRepository,
    initial: Movie,
    initialSeasonNumbers: List<Int>,
    pages: List<PageDef>,
    onSave: (Movie, String, String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val scope = rememberCoroutineScope()

    var title by remember(initial) { mutableStateOf(initial.title) }
    var imageUrl by remember(initial) { mutableStateOf(initial.imageUrl) }
    var logoUrl by remember(initial) { mutableStateOf(initial.logoUrl) }
    var backdropUrl by remember(initial) { mutableStateOf(initial.backdropUrl) }
    var pageName by remember(initial) { mutableStateOf(initial.pageName.ifBlank { pages.firstOrNull()?.name ?: "Home" }) }
    var extraVisiblePages by remember(initial) { mutableStateOf(initial.visibleIn.toSet()) }
    val activePage = pages.firstOrNull { it.name == pageName } ?: pages.first()
    var section by remember(initial) { mutableStateOf(initial.section.ifBlank { activePage.carousels.firstOrNull() ?: "Em Alta" }) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var year by remember(initial) { mutableStateOf(initial.year) }
    var genre by remember(initial) { mutableStateOf(initial.genre) }
    var country by remember(initial) { mutableStateOf(initial.country) }
    var rating by remember(initial) { mutableStateOf(initial.rating) }
    var resolution by remember(initial) { mutableStateOf(initial.resolution.ifBlank { "FHD" }) }
    var logoPosition by remember(initial) { mutableStateOf(initial.logoPosition.ifBlank { "bottom_center" }) }
    var imdbId by remember(initial) { mutableStateOf(initial.imdbId) }
    var trailerUrl by remember(initial) { mutableStateOf(initial.trailerUrl) }
    var videoUrlList by remember(initial) { mutableStateOf(initial.videoUrls.ifEmpty { listOf("") }) }
    var audioUrlList by remember(initial) { mutableStateOf(initial.audioUrls) }
    var subtitleUrlList by remember(initial) { mutableStateOf(initial.subtitleUrls) }
    var magnet by remember(initial) { mutableStateOf(initial.magnetUri.orEmpty()) }
    var torrent by remember(initial) { mutableStateOf(initial.torrentUrl.orEmpty()) }
    var externalAudioUrl by remember(initial) { mutableStateOf(initial.externalAudioUrl) }
    var audioOffsetMsText by remember(initial) { mutableStateOf(initial.audioOffsetMs.toString()) }
    var dubbed by remember(initial) { mutableStateOf(initial.isDubbed) }
    var subtitled by remember(initial) { mutableStateOf(initial.isSubtitled) }
    var newBadge by remember(initial) { mutableStateOf(initial.isNew) }
    var episodes by remember(initial) { mutableStateOf(initial.episodes) }

    var seasonNumbers by remember(initial, initialSeasonNumbers) { mutableStateOf(initialSeasonNumbers) }
    var selectedSeason by remember { mutableIntStateOf(initialSeasonNumbers.firstOrNull() ?: episodes.firstOrNull()?.season ?: 1) }
    var importingEpisodes by remember { mutableStateOf(false) }
    var mediaPickerTab by remember { mutableStateOf<MediaTab?>(null) }
    var showTrailerPicker by remember { mutableStateOf(false) }
    var showTorrentSearch by remember { mutableStateOf(false) }
    var torrentPickMode by remember { mutableStateOf("video") } // "video" or "audio"
    var torrentEpisodeTargetIndex by remember { mutableStateOf<Int?>(null) }
    var showSubtitleSearch by remember { mutableStateOf(false) }
    var subtitleEpisodeTargetIndex by remember { mutableStateOf<Int?>(null) }
    var snifferPageUrl by remember { mutableStateOf<String?>(null) }
    var snifferTitle by remember { mutableStateOf("") }
    var snifferDefaultMode by remember { mutableStateOf("video") }
    var snifferEpisodeTargetIndex by remember { mutableStateOf<Int?>(null) }
    var extractingStream by remember { mutableStateOf(false) }

    LaunchedEffect(initial.tmdbId, initial.mediaType) {
        val tid = initial.tmdbId
        if (tid != null && ((initial.mediaType == "tv" || episodes.isNotEmpty()) && seasonNumbers.isEmpty() || imdbId.isBlank())) {
            val meta = repo.fetchTmdbDetails(if (initial.mediaType == "tv") "tv" else "movie", tid, initial.imageUrl, section, pageName)
            if (meta != null) {
                if (imdbId.isBlank() && meta.movie.imdbId.isNotBlank()) imdbId = meta.movie.imdbId
                if (meta.seasonNumbers.isNotEmpty()) {
                    seasonNumbers = meta.seasonNumbers
                    if (selectedSeason !in meta.seasonNumbers) selectedSeason = meta.seasonNumbers.first()
                }
            }
        }
    }

    val existingSeasons = remember(episodes, seasonNumbers) {
        (seasonNumbers + episodes.map { it.season.coerceAtLeast(1) }).distinct().sorted()
    }
    val visibleEpisodes = remember(episodes, selectedSeason) {
        episodes.mapIndexedNotNull { idx, ep ->
            if (ep.season.coerceAtLeast(1) == selectedSeason) idx to ep else null
        }.sortedBy { it.second.number }
    }

    fun buildUpdatedMovie(): Movie = initial.copy(
        title = title.trim().ifBlank { "Sem título" },
        imageUrl = imageUrl.trim(),
        logoUrl = logoUrl.trim(),
        logoPosition = logoPosition,
        imdbId = imdbId.trim(),
        backdropUrl = backdropUrl.trim(),
        trailerUrl = trailerUrl.trim(),
        description = description.trim(),
        year = year.trim(),
        genre = genre.trim(),
        country = country.trim(),
        rating = rating.trim(),
        resolution = resolution.trim().ifBlank { "FHD" },
        videoUrls = videoUrlList.map { it.trim() }.filter { it.isNotBlank() },
        audioUrls = audioUrlList.map { it.trim() }.filter { it.isNotBlank() },
        subtitleUrls = subtitleUrlList.map { it.trim() }.filter { it.isNotBlank() },
        magnetUri = magnet.trim().ifBlank { null },
        torrentUrl = torrent.trim().ifBlank { null },
        externalAudioUrl = externalAudioUrl.trim(),
        audioOffsetMs = audioOffsetMsText.trim().toLongOrNull() ?: 0L,
        episodes = episodes,
        isDubbed = dubbed,
        isSubtitled = subtitled,
        isNew = newBadge,
        section = section.ifBlank { "Em Alta" },
        pageName = pageName.ifBlank { "Home" },
        visibleIn = extraVisiblePages.filterNot { it.equals(pageName, true) },
    )

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Visual Media Header Card (Cover + Logo + Backdrop edit triggers)
        item {
            AdminSectionCard("Visual do Título", "Troque capa, logo e imagem de fundo") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.inputBg),
                ) {
                    val bgImg = backdropUrl.ifBlank { imageUrl }
                    if (bgImg.isNotBlank()) {
                        AsyncImage(bgImg, title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)))
                    Row(
                        Modifier.align(Alignment.CenterStart).padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            imageUrl,
                            title,
                            Modifier.width(70.dp).height(104.dp).clip(RoundedCornerShape(10.dp)).background(palette.card),
                            contentScale = ContentScale.Crop,
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (logoUrl.isNotBlank()) {
                                AsyncImage(logoUrl, "Logo", Modifier.height(36.dp).width(140.dp), contentScale = ContentScale.Fit)
                            } else {
                                Text(title.ifBlank { "Sem título" }, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                            }
                            Text("$pageName → $section", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (initial.tmdbId != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MediaTab.entries.forEach { t ->
                            Row(
                                Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.14f))
                                    .border(0.75.dp, palette.accent.copy(alpha = 0.35f), CircleShape)
                                    .clickable { mediaPickerTab = t }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Image, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Text(t.label, color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("Posição do Logo no Banner", color = palette.textMid, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                LogoPositionSelector(
                    selected = logoPosition,
                    onSelect = { logoPosition = it },
                )
            }
        }

        // Quick save directly button
        item {
            Button(
                onClick = {
                    val m = buildUpdatedMovie()
                    onSave(m, m.section, m.pageName)
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(19.dp))
                Text("Salvar título", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(start = 6.dp))
            }
        }

        // Destination + Multi-page Visibility Card
        item {
            AdminSectionCard(
                "Onde este conteúdo aparece",
                "Evita misturar conteúdos da Home com Séries, Filmes ou Novidades",
            ) {
                Text("Página principal", color = palette.textMid, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pages, key = { it.name }) { p ->
                        val active = pageName.equals(p.name, true)
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(if (active) palette.accent else palette.inputBg)
                                .border(0.75.dp, if (active) palette.accent else palette.divider, CircleShape)
                                .clickable {
                                    pageName = p.name
                                    extraVisiblePages = extraVisiblePages - p.name
                                    if (p.carousels.isNotEmpty() && p.carousels.none { it == section }) {
                                        section = p.carousels.first()
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text(p.name, color = if (active) Color.White else palette.textHigh, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Text("Carrossel em \"$pageName\"", color = palette.textMid, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activePage.carousels.ifEmpty { listOf("Em Alta") }) { sec ->
                        val active = section.equals(sec, true)
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(if (active) palette.accent else palette.inputBg)
                                .border(0.75.dp, if (active) palette.accent else palette.divider, CircleShape)
                                .clickable { section = sec }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text(sec, color = if (active) Color.White else palette.textHigh, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text("Também mostrar em (opcional):", color = palette.textMid, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pages.filterNot { it.name.equals(pageName, true) }, key = { "extra-${it.name}" }) { p ->
                        val checked = extraVisiblePages.any { it.equals(p.name, true) }
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(if (checked) Color(0xFF30D158).copy(alpha = 0.20f) else palette.inputBg)
                                .border(0.8.dp, if (checked) Color(0xFF30D158) else palette.divider, CircleShape)
                                .clickable {
                                    extraVisiblePages = if (checked) {
                                        extraVisiblePages.filterNot { it.equals(p.name, true) }.toSet()
                                    } else {
                                        extraVisiblePages + p.name
                                    }
                                }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (checked) Icon(Icons.Filled.Check, null, tint = Color(0xFF30D158), modifier = Modifier.size(14.dp))
                            Text(p.name, color = if (checked) Color(0xFF30D158) else palette.textHigh, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Metadata + Multi-Link + Trailer & Torrent Picker Card
        item {
            AdminSectionCard("Informações, Links e Fontes") {
                AdminField(title, { title = it }, "Título")
                AdminField(imageUrl, { imageUrl = it }, "URL da Capa (poster)")
                AdminField(logoUrl, { logoUrl = it }, "URL do Logo (PNG transparente)")
                AdminField(backdropUrl, { backdropUrl = it }, "URL do Fundo (backdrop)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminField(year, { year = it }, "Ano", modifier = Modifier.weight(1f))
                    AdminField(rating, { rating = it }, "Nota", modifier = Modifier.weight(1f))
                    AdminField(resolution, { resolution = it }, "Res.", modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminField(genre, { genre = it }, "Gênero", modifier = Modifier.weight(1.4f))
                    AdminField(country, { country = it }, "País", modifier = Modifier.weight(1f))
                }
                AdminField(imdbId, { imdbId = it }, "IMDb ID (opcional, ex.: tt1234567 — usado no Torrentio)")
                AdminField(description, { description = it }, "Sinopse", singleLine = false, maxLines = 4, modifier = Modifier.height(96.dp))

                AdminField(trailerUrl, { trailerUrl = it }, "URL do Trailer (YouTube / .mp4 / .m3u8)")
                TrailerSourceBadgeRow(trailerUrl)
                if (initial.tmdbId != null) {
                    Button(
                        onClick = { showTrailerPicker = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Icon(Icons.Filled.Videocam, null, tint = palette.accent, modifier = Modifier.size(19.dp))
                        Text("Buscar Trailers (PT-BR / YouTube)", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
                    }
                }

                Spacer(Modifier.height(4.dp))
                MultiLinkEditor(
                    title = "Links de vídeo (.mp4 / .m3u8)",
                    placeholder = "Link do vídeo",
                    links = videoUrlList,
                    onChange = { videoUrlList = it },
                )
                MultiLinkEditor(
                    title = "Links de áudio (.mp3 / .m4a)",
                    placeholder = "Link do áudio",
                    links = audioUrlList,
                    onChange = { audioUrlList = it },
                )
                MultiLinkEditor(
                    title = "Links de legenda (.srt / .vtt)",
                    placeholder = "Link da legenda",
                    links = subtitleUrlList,
                    onChange = { subtitleUrlList = it },
                )
                Button(
                    onClick = {
                        subtitleEpisodeTargetIndex = null
                        showSubtitleSearch = true
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF5AF2).copy(alpha = 0.20f)),
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                ) {
                    Icon(Icons.Filled.Subtitles, null, tint = Color(0xFFD08BFF), modifier = Modifier.size(18.dp))
                    Text("Buscar Legenda PT-BR (OpenSubtitles / YTS-Subs)", color = Color(0xFFD08BFF), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                }

                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminField(magnet, { magnet = it }, "Magnet link", modifier = Modifier.weight(1f))
                    AdminField(torrent, { torrent = it }, ".torrent", modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminField(externalAudioUrl, { externalAudioUrl = it }, "Áudio externo PT-BR (opcional)", modifier = Modifier.weight(1.7f))
                    AdminField(audioOffsetMsText, { audioOffsetMsText = it }, "Offset ms", modifier = Modifier.weight(0.75f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            torrentEpisodeTargetIndex = null
                            torrentPickMode = "video"
                            showTorrentSearch = true
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA056).copy(alpha = 0.20f)),
                        modifier = Modifier.weight(1.3f).height(46.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Filled.CloudDownload, null, tint = Color(0xFFFFA056), modifier = Modifier.size(18.dp))
                        Text("Buscar Fontes", color = Color(0xFFFFA056), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(start = 5.dp))
                    }
                    Button(
                        onClick = {
                            torrentEpisodeTargetIndex = null
                            torrentPickMode = "audio"
                            showTorrentSearch = true
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158).copy(alpha = 0.20f)),
                        modifier = Modifier.weight(1f).height(46.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Filled.Audiotrack, null, tint = Color(0xFF5CE67E), modifier = Modifier.size(18.dp))
                        Text("Buscar Áudio", color = Color(0xFF5CE67E), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                }
                if (extractingStream) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        CircularProgressIndicator(color = Color(0xFFFFA056), strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Text("Extraindo link direto MP4/M3U8...", color = palette.textMid, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val cbColors = CheckboxDefaults.colors(checkedColor = palette.accent, checkmarkColor = Color.White, uncheckedColor = palette.textMid)
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(dubbed, { dubbed = it }, colors = cbColors); Text("Dublado", color = palette.textHigh, fontSize = 13.5.sp) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(subtitled, { subtitled = it }, colors = cbColors); Text("Legendado", color = palette.textHigh, fontSize = 13.5.sp) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(newBadge, { newBadge = it }, colors = cbColors); Text("NOVO", color = palette.textHigh, fontSize = 13.5.sp) }
                }
            }
        }

        // Season-Separated Episodes Manager + TMDB Importer
        item {
            AdminSectionCard(
                title = "Temporadas e Episódios (${episodes.size} total)",
                subtitle = "Cada temporada fica separada corretamente no app",
            ) {
                if (existingSeasons.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(existingSeasons) { s ->
                            val countInS = episodes.count { it.season.coerceAtLeast(1) == s }
                            val active = selectedSeason == s
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(if (active) palette.accent else palette.inputBg)
                                    .border(0.75.dp, if (active) palette.accent else palette.divider, CircleShape)
                                    .clickable { selectedSeason = s }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text("T$s ($countInS)", color = if (active) Color.White else palette.textHigh, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        item {
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(palette.inputBg)
                                    .border(0.75.dp, palette.divider, CircleShape)
                                    .clickable {
                                        val nextS = (existingSeasons.maxOrNull() ?: 0) + 1
                                        seasonNumbers = (seasonNumbers + nextS).distinct().sorted()
                                        selectedSeason = nextS
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text("+ Temp.", color = palette.accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (initial.tmdbId != null && (initial.mediaType == "tv" || seasonNumbers.isNotEmpty())) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            enabled = !importingEpisodes,
                            onClick = {
                                val tid = initial.tmdbId ?: return@Button
                                scope.launch {
                                    importingEpisodes = true
                                    val fetched = repo.fetchTmdbSeasonEpisodes(tid, selectedSeason)
                                    val others = episodes.filterNot { it.season.coerceAtLeast(1) == selectedSeason }
                                    episodes = (others + fetched).sortedWith(compareBy({ it.season }, { it.number }))
                                    importingEpisodes = false
                                    onNotify("${fetched.size} episódio(s) da Temporada $selectedSeason importados!")
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.weight(1f).height(44.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Icon(Icons.Filled.Download, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("Importar T$selectedSeason", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.padding(start = 4.dp))
                        }

                        Button(
                            enabled = !importingEpisodes && seasonNumbers.isNotEmpty(),
                            onClick = {
                                val tid = initial.tmdbId ?: return@Button
                                scope.launch {
                                    importingEpisodes = true
                                    val importedAll = mutableListOf<Episode>()
                                    seasonNumbers.forEach { s ->
                                        importedAll.addAll(repo.fetchTmdbSeasonEpisodes(tid, s))
                                    }
                                    episodes = importedAll.sortedWith(compareBy({ it.season }, { it.number }))
                                    importingEpisodes = false
                                    onNotify("${importedAll.size} episódios em ${seasonNumbers.size} temporada(s)!")
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)),
                            modifier = Modifier.weight(1f).height(44.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            if (importingEpisodes) CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            else Text("TODAS Temp.", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }

                Button(
                    onClick = {
                        val nextNum = (episodes.filter { it.season.coerceAtLeast(1) == selectedSeason }.maxOfOrNull { it.number } ?: 0) + 1
                        episodes = (episodes + Episode(season = selectedSeason, number = nextNum))
                            .sortedWith(compareBy({ it.season }, { it.number }))
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.inputBg),
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                ) {
                    Icon(Icons.Filled.Add, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Text("Adicionar episódio na Temporada $selectedSeason", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(start = 5.dp))
                }
            }
        }

        itemsIndexed(visibleEpisodes) { _, pair ->
            val index = pair.first
            val ep = pair.second
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.card)
                    .border(0.7.dp, palette.divider, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        if (ep.coverUrl.isNotBlank()) {
                            AsyncImage(
                                ep.coverUrl,
                                ep.title,
                                Modifier.width(58.dp).height(36.dp).clip(RoundedCornerShape(6.dp)).background(palette.inputBg),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Text(
                            "T${ep.season} · Ep ${ep.number}${if (ep.duration.isNotBlank()) " (${ep.duration})" else ""}",
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                    IconButton(onClick = {
                        if (index in episodes.indices) {
                            episodes = episodes.toMutableList().also { it.removeAt(index) }
                        }
                    }) {
                        Icon(Icons.Filled.Delete, "Remover", tint = Color(0xFFFF453A))
                    }
                }
                EpisodeEditor(
                    ep = ep,
                    onSearchTorrents = {
                        torrentEpisodeTargetIndex = index
                        torrentPickMode = "video"
                        showTorrentSearch = true
                    },
                    onSearchAudio = {
                        torrentEpisodeTargetIndex = index
                        torrentPickMode = "audio"
                        showTorrentSearch = true
                    },
                    onSearchSubtitles = {
                        subtitleEpisodeTargetIndex = index
                        showSubtitleSearch = true
                    },
                ) { copy ->
                    if (index in episodes.indices) {
                        episodes = episodes.toMutableList().also { it[index] = copy }
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    val m = buildUpdatedMovie()
                    onSave(m, m.section, m.pageName)
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = RedNetflix),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Text("Salvar Alterações", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
        item { Spacer(Modifier.height(30.dp)) }
    }

    val tid = initial.tmdbId
    if (mediaPickerTab != null && tid != null) {
        TmdbMediaPickerSheet(
            repo = repo,
            mediaType = if (initial.mediaType == "tv" || seasonNumbers.isNotEmpty()) "tv" else "movie",
            tmdbId = tid,
            initialTab = mediaPickerTab ?: MediaTab.Poster,
            title = title.ifBlank { initial.title },
            onPickPoster = { imageUrl = it },
            onPickLogo = { logoUrl = it },
            onPickBackdrop = { backdropUrl = it },
            onDismiss = { mediaPickerTab = null },
        )
    }

    if (showTrailerPicker && tid != null) {
        TmdbTrailerPickerSheet(
            repo = repo,
            mediaType = if (initial.mediaType == "tv" || seasonNumbers.isNotEmpty()) "tv" else "movie",
            tmdbId = tid,
            title = title.ifBlank { initial.title },
            onPickTrailer = { url -> trailerUrl = url },
            onDismiss = { showTrailerPicker = false },
        )
    }

    fun applyResolvedStream(
        streamUrl: String,
        targetIdx: Int?,
        mode: String,
        quality: String,
        hasPtAudio: Boolean,
        hasPtSub: Boolean,
        label: String,
    ) {
        val cleanUrl = streamUrl.trim()
        if (cleanUrl.isBlank()) return
        if (targetIdx != null && targetIdx in episodes.indices) {
            val cur = episodes[targetIdx]
            episodes = episodes.toMutableList().also { list ->
                list[targetIdx] = if (mode == "audio") {
                    cur.copy(
                        externalAudioUrl = cleanUrl,
                        isDubbed = true,
                    )
                } else {
                    cur.copy(
                        videoUrls = (listOf(cleanUrl) + cur.videoUrls).distinct(),
                        resolution = quality.ifBlank { cur.resolution },
                        isDubbed = hasPtAudio || cur.isDubbed,
                        isSubtitled = hasPtSub || cur.isSubtitled,
                    )
                }
            }
            onNotify(if (mode == "audio") "Áudio PT-BR vinculado ao T${cur.season} E${cur.number}!" else "$label salvo no T${cur.season} E${cur.number}!")
        } else {
            if (mode == "audio") {
                externalAudioUrl = cleanUrl
                dubbed = true
                onNotify("Áudio externo PT-BR salvo!")
            } else {
                videoUrlList = (listOf(cleanUrl) + videoUrlList.filter { it.isNotBlank() }).distinct()
                if (quality.isNotBlank()) resolution = quality
                if (hasPtAudio) dubbed = true
                if (hasPtSub) subtitled = true
                onNotify("$label salvo como vídeo direto!")
            }
        }
    }

    if (showTorrentSearch) {
        val epTarget = torrentEpisodeTargetIndex?.let { idx -> episodes.getOrNull(idx) }
        TorrentSearchSheet(
            query = title.ifBlank { initial.title },
            imdbId = imdbId,
            mediaType = if (initial.mediaType == "tv" || episodes.isNotEmpty()) "tv" else "movie",
            season = epTarget?.season,
            episode = epTarget?.number,
            initialLanguageFilter = if (torrentPickMode == "audio") SearchLanguageFilter.PT else SearchLanguageFilter.ALL,
            pickMode = torrentPickMode,
            onPickTorrent = { result ->
                val idx = torrentEpisodeTargetIndex
                val mode = torrentPickMode
                val hasPtAudio = result.hasExplicitAudioPt
                val hasPtSub = result.hasExplicitSubPt || result.hasMultiSubs

                when {
                    result.isWebSource -> {
                        // NEVER write a raw webpage URL into magnetUri!
                        // Try native OkHttp extraction first; if Cloudflare/JS blocks it, launch WebView StreamSnifferSheet!
                        scope.launch {
                            extractingStream = true
                            val extracted = WebStreamExtractor.extractPlayableUrl(result.magnetUri, maxDepth = 2)
                            extractingStream = false
                            if (extracted != null) {
                                applyResolvedStream(
                                    streamUrl = extracted.url,
                                    targetIdx = idx,
                                    mode = mode,
                                    quality = result.quality,
                                    hasPtAudio = hasPtAudio,
                                    hasPtSub = hasPtSub,
                                    label = "${extracted.format} (${result.source})",
                                )
                            } else {
                                snifferEpisodeTargetIndex = idx
                                snifferDefaultMode = mode
                                snifferTitle = result.title
                                snifferPageUrl = result.magnetUri
                                onNotify("Dê play no vídeo dentro da janela para capturar o link real!")
                            }
                        }
                    }
                    mode == "audio" -> {
                        if (result.isDirectVideo || result.magnetUri.startsWith("http", true)) {
                            applyResolvedStream(
                                streamUrl = result.magnetUri,
                                targetIdx = idx,
                                mode = "audio",
                                quality = result.quality,
                                hasPtAudio = true,
                                hasPtSub = hasPtSub,
                                label = result.format,
                            )
                        } else {
                            onNotify("Para Áudio externo, escolha um link MP4/M3U8 ou um Site Dublado (extraímos o áudio automaticamente).")
                        }
                    }
                    result.isDirectVideo -> {
                        applyResolvedStream(
                            streamUrl = result.magnetUri,
                            targetIdx = idx,
                            mode = "video",
                            quality = result.quality,
                            hasPtAudio = hasPtAudio,
                            hasPtSub = hasPtSub,
                            label = result.format,
                        )
                    }
                    else -> {
                        if (idx != null && idx in episodes.indices) {
                            val cur = episodes[idx]
                            episodes = episodes.toMutableList().also { list ->
                                list[idx] = cur.copy(
                                    magnetUri = result.magnetUri,
                                    resolution = result.quality,
                                    isDubbed = hasPtAudio,
                                    isSubtitled = hasPtSub,
                                )
                            }
                            onNotify("${result.format} preenchido no T${cur.season} E${cur.number} (${result.quality})!")
                        } else {
                            magnet = result.magnetUri
                            resolution = result.quality
                            dubbed = hasPtAudio
                            subtitled = hasPtSub
                            onNotify("${result.format} preenchido (${result.quality} · ${result.indexer.ifBlank { result.source }})!")
                        }
                    }
                }
            },
            onDismiss = { showTorrentSearch = false },
        )
    }

    val activeSnifferUrl = snifferPageUrl
    if (activeSnifferUrl != null) {
        StreamSnifferSheet(
            pageUrl = activeSnifferUrl,
            title = snifferTitle,
            defaultMode = snifferDefaultMode,
            onPickStream = { streamUrl, chosenMode ->
                applyResolvedStream(
                    streamUrl = streamUrl,
                    targetIdx = snifferEpisodeTargetIndex,
                    mode = chosenMode,
                    quality = "HD",
                    hasPtAudio = chosenMode == "audio",
                    hasPtSub = false,
                    label = WebStreamExtractor.detectFormat(streamUrl),
                )
                snifferPageUrl = null
            },
            onDismiss = { snifferPageUrl = null },
        )
    }

    if (showSubtitleSearch) {
        val epTarget = subtitleEpisodeTargetIndex?.let { idx -> episodes.getOrNull(idx) }
        SubtitleSearchSheet(
            query = title.ifBlank { initial.title },
            imdbId = imdbId,
            mediaType = if (initial.mediaType == "tv" || episodes.isNotEmpty()) "tv" else "movie",
            season = epTarget?.season,
            episode = epTarget?.number,
            onPickSubtitle = { sub ->
                val idx = subtitleEpisodeTargetIndex
                if (idx != null && idx in episodes.indices) {
                    val cur = episodes[idx]
                    episodes = episodes.toMutableList().also { list ->
                        list[idx] = cur.copy(
                            subtitleUrls = (listOf(sub.url) + cur.subtitleUrls).distinct(),
                            isSubtitled = true,
                        )
                    }
                    onNotify("Legenda ${sub.langLabel} adicionada ao T${cur.season} E${cur.number}!")
                } else {
                    subtitleUrlList = (listOf(sub.url) + subtitleUrlList.filter { it.isNotBlank() }).distinct()
                    subtitled = true
                    onNotify("Legenda ${sub.langLabel} adicionada!")
                }
            },
            onDismiss = { showSubtitleSearch = false },
        )
    }
}

@Composable
private fun EpisodeEditor(
    ep: Episode,
    onSearchTorrents: () -> Unit = {},
    onSearchAudio: () -> Unit = {},
    onSearchSubtitles: () -> Unit = {},
    onChange: (Episode) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminField(ep.season.toString(), { v -> onChange(ep.copy(season = v.toIntOrNull()?.coerceAtLeast(1) ?: 1)) }, "Temp.", modifier = Modifier.weight(1f))
            AdminField(ep.number.toString(), { v -> onChange(ep.copy(number = v.toIntOrNull()?.coerceAtLeast(1) ?: 1)) }, "Ep.", modifier = Modifier.weight(1f))
            AdminField(ep.duration, { v -> onChange(ep.copy(duration = v)) }, "Dur.", modifier = Modifier.weight(1f))
        }
        AdminField(ep.title, { onChange(ep.copy(title = it)) }, "Título do episódio")
        AdminField(ep.description, { onChange(ep.copy(description = it)) }, "Sinopse", singleLine = false, maxLines = 3, modifier = Modifier.height(74.dp))
        AdminField(ep.coverUrl, { onChange(ep.copy(coverUrl = it)) }, "URL da capa do episódio")
        MultiLinkEditor(
            title = "Links de vídeo (.mp4 / .m3u8)",
            placeholder = "Link do vídeo",
            links = ep.videoUrls,
            onChange = { list -> onChange(ep.copy(videoUrls = list.filter { it.isNotBlank() })) },
        )
        MultiLinkEditor(
            title = "Links de áudio (.mp3 / .m4a)",
            placeholder = "Link do áudio",
            links = ep.audioUrls,
            onChange = { list -> onChange(ep.copy(audioUrls = list.filter { it.isNotBlank() })) },
        )
        MultiLinkEditor(
            title = "Links de legenda (.srt / .vtt)",
            placeholder = "Link da legenda",
            links = ep.subtitleUrls,
            onChange = { list -> onChange(ep.copy(subtitleUrls = list.filter { it.isNotBlank() })) },
        )
        Button(
            onClick = onSearchSubtitles,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF5AF2).copy(alpha = 0.20f)),
            modifier = Modifier.fillMaxWidth().height(40.dp),
        ) {
            Icon(Icons.Filled.Subtitles, null, tint = Color(0xFFD08BFF), modifier = Modifier.size(16.dp))
            Text("Buscar Legenda PT-BR (T${ep.season} E${ep.number})", color = Color(0xFFD08BFF), fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.padding(start = 6.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminField(ep.magnetUri.orEmpty(), { onChange(ep.copy(magnetUri = it.trim().ifBlank { null })) }, "Magnet", modifier = Modifier.weight(1f))
            AdminField(ep.torrentUrl.orEmpty(), { onChange(ep.copy(torrentUrl = it.trim().ifBlank { null })) }, ".torrent", modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminField(ep.externalAudioUrl, { onChange(ep.copy(externalAudioUrl = it.trim())) }, "Áudio externo PT-BR (opcional)", modifier = Modifier.weight(1.7f))
            AdminField(ep.audioOffsetMs.toString(), { onChange(ep.copy(audioOffsetMs = it.trim().toLongOrNull() ?: 0L)) }, "Offset ms", modifier = Modifier.weight(0.75f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onSearchTorrents,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA056).copy(alpha = 0.20f)),
                modifier = Modifier.weight(1.25f).height(44.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(Icons.Filled.CloudDownload, null, tint = Color(0xFFFFA056), modifier = Modifier.size(17.dp))
                Text("Buscar T${ep.season} E${ep.number}", color = Color(0xFFFFA056), fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.padding(start = 5.dp))
            }
            Button(
                onClick = onSearchAudio,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158).copy(alpha = 0.20f)),
                modifier = Modifier.weight(1f).height(44.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(Icons.Filled.Audiotrack, null, tint = Color(0xFF5CE67E), modifier = Modifier.size(17.dp))
                Text("Buscar Áudio", color = Color(0xFF5CE67E), fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}

@Composable
private fun LogoPositionSelector(
    selected: String,
    onSelect: (String) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(LOGO_POSITIONS, key = { it.id }) { opt ->
            val active = selected == opt.id
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (active) palette.accent else palette.inputBg)
                    .border(0.85.dp, if (active) palette.accent else palette.divider, CircleShape)
                    .clickable { onSelect(opt.id) }
                    .padding(horizontal = 15.dp, vertical = 9.dp),
            ) {
                Text(
                    opt.label,
                    color = if (active) Color.White else palette.textHigh,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun MultiLinkEditor(
    title: String,
    placeholder: String,
    links: List<String>,
    onChange: (List<String>) -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val rows = remember(links) { links }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.inputBg.copy(alpha = 0.5f))
            .border(0.7.dp, palette.divider, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Link, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                Text(title, color = palette.textHigh, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "+ Adicionar link",
                color = palette.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onChange(rows + "") }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        if (rows.isEmpty()) {
            Text("Nenhum link adicionado.", color = palette.textMid, fontSize = 12.5.sp)
        } else {
            rows.forEachIndexed { idx, value ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AdminField(
                        value = value,
                        onValueChange = { updated ->
                            val copy = rows.toMutableList()
                            copy[idx] = updated
                            onChange(copy)
                        },
                        label = "$placeholder #${idx + 1}",
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            val copy = rows.toMutableList()
                            if (idx in copy.indices) copy.removeAt(idx)
                            onChange(copy)
                        },
                    ) {
                        Icon(Icons.Filled.Delete, "Remover link", tint = Color(0xFFFF453A), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TrailerSourceBadgeRow(url: String) {
    val palette = LocalBrPlayPalette.current
    if (url.isBlank()) return
    val info = remember(url) { detectMediaSource(url) }
    val tint = when {
        info.isDirectVideo -> Color(0xFF30D158)
        info.isYouTube -> Color(0xFFFF453A)
        info.isTorrent -> Color(0xFFFFA056)
        else -> Color(0xFF64D2FF)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.12f))
            .border(0.75.dp, tint.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Origem: ${info.label}${if (info.domain.isNotBlank() && info.domain != info.label) " (${info.domain})" else ""}",
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (info.isDirectVideo) "Player Nativo" else info.format,
            color = palette.textHigh,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
private fun TmdbTrailerPickerSheet(
    repo: CatalogRepository,
    mediaType: String,
    tmdbId: Long,
    title: String,
    onPickTrailer: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var videos by remember { mutableStateOf<List<TmdbVideoOption>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(mediaType, tmdbId) {
        loading = true
        videos = repo.fetchTmdbTrailers(mediaType, tmdbId)
        loading = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Trailers · $title",
                color = palette.textHigh,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Português (PT-BR) aparece primeiro • Origem identificada em cada item",
                color = palette.textMid,
                fontSize = 12.5.sp,
            )
            if (loading) {
                Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent)
                }
            } else if (videos.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    Text("Nenhum trailer encontrado no TMDB.", color = palette.textMid, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(videos, key = { "${it.site}_${it.key}" }) { v ->
                        val srcInfo = remember(v.youtubeUrl) { detectMediaSource(v.youtubeUrl) }
                        val isPt = v.lang == "pt"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.card)
                                .border(
                                    0.85.dp,
                                    if (isPt) Color(0xFF30D158).copy(alpha = 0.50f) else palette.divider,
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    onPickTrailer(v.youtubeUrl)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(RedNetflix.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Videocam, null, tint = RedNetflix, modifier = Modifier.size(20.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(v.name, color = palette.textHigh, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFFFF453A).copy(alpha = 0.18f))
                                            .padding(horizontal = 6.dp, vertical = 1.5.dp),
                                    ) {
                                        Text(
                                            "Origem: ${v.sourceLabel}",
                                            color = Color(0xFFFF7D73),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                    Text(
                                        "${Tmdb.languageLabel(v.lang)} • ${v.type}${if (v.official) " • Oficial" else ""}",
                                        color = if (isPt) Color(0xFF30D158) else palette.textMid,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isPt) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (srcInfo.domain.isNotBlank()) {
                                    Text(
                                        srcInfo.domain,
                                        color = palette.textLow,
                                        fontSize = 10.5.sp,
                                    )
                                }
                            }
                            Icon(Icons.Filled.ChevronRight, null, tint = palette.textLow)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TorrentSearchSheet(
    query: String,
    imdbId: String,
    mediaType: String,
    season: Int?,
    episode: Int?,
    initialLanguageFilter: SearchLanguageFilter = SearchLanguageFilter.ALL,
    pickMode: String = "video",
    onPickTorrent: (TorrentResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val hasTargetEpisode = season != null && episode != null
    var searchTerm by remember(query) { mutableStateOf(query) }
    var formatFilter by remember { mutableStateOf("all") }
    var languageFilter by remember(initialLanguageFilter) { mutableStateOf(initialLanguageFilter) }
    var includeSeasonPacks by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<TorrentResult>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    suspend fun runSearch() {
        loading = true
        results = TorrentSearch.search(
            query = searchTerm.trim(),
            imdbId = imdbId.trim(),
            mediaType = mediaType,
            season = season,
            episode = episode,
            includeSeasonPacks = includeSeasonPacks,
            formatFilter = formatFilter,
            languageFilter = languageFilter,
        )
        loading = false
    }

    LaunchedEffect(formatFilter, languageFilter, includeSeasonPacks) { runSearch() }

    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                when {
                    pickMode == "audio" && hasTargetEpisode -> "Buscar Áudio PT-BR · T$season E$episode"
                    pickMode == "audio" -> "Buscar Áudio PT-BR (Extrair de Link/Site)"
                    hasTargetEpisode -> "Buscar Episódio · T$season E$episode"
                    else -> "Buscar Fontes (Multi-Servidor)"
                },
                color = palette.textHigh,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                when {
                    pickMode == "audio" ->
                        "Escolha um MP4/M3U8 ou Site Dublado (Aniture-PT, AnimesDigital, AnimeFire, GoAnimes, AnimesOnlineCC). Extraímos o link real para usar como áudio!"
                    hasTargetEpisode ->
                        "Mais seeds primeiro • Torrentio, Comet, SolidTorrents, Knaben, Nyaa.si, EZTV, AnimeTosho, TPB, Aniture-PT, AnimesDigital, AnimeFire, WCOFlix e VidSrc"
                    else ->
                        "Mais seeds primeiro • Magnet, Torrent, MP4, MKV, M3U8 e Sites BR/EN com extração automática"
                },
                color = palette.textMid,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AdminField(searchTerm, { searchTerm = it }, "Título ou IMDb ID", modifier = Modifier.weight(1f))
                Button(
                    onClick = { scope.launch { runSearch() } },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.height(54.dp),
                ) {
                    Icon(Icons.Filled.Search, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }

            // Format filter chips + season-pack toggle
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                val filters = listOf(
                    "all" to "Todos",
                    "torrent" to "Magnet / Torrent",
                    "direct" to "MP4 / MKV",
                    "web" to "Sites Dubl./EN",
                )
                items(filters, key = { it.first }) { (key, label) ->
                    val active = formatFilter == key
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) palette.accent else palette.card)
                            .border(0.8.dp, if (active) palette.accent else palette.divider, CircleShape)
                            .clickable { formatFilter = key }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            label,
                            color = if (active) Color.White else palette.textHigh,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (hasTargetEpisode) {
                    item {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (includeSeasonPacks) Color(0xFFFFA056).copy(alpha = 0.25f) else palette.card)
                                .border(0.8.dp, if (includeSeasonPacks) Color(0xFFFFA056) else palette.divider, CircleShape)
                                .clickable { includeSeasonPacks = !includeSeasonPacks }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                if (includeSeasonPacks) "Pacotes: SIM" else "Pacotes: NÃO",
                                color = if (includeSeasonPacks) Color(0xFFFFA056) else palette.textMid,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Language filter chips (Português BR, Inglês, Japonês, Coreano, Espanhol, Dual/Multi)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SearchLanguageFilter.entries, key = { it.id }) { langOpt ->
                    val active = languageFilter == langOpt
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) Color(0xFF30D158).copy(alpha = 0.22f) else palette.card)
                            .border(0.8.dp, if (active) Color(0xFF30D158) else palette.divider, CircleShape)
                            .clickable { languageFilter = langOpt }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                    ) {
                        Text(
                            langOpt.label,
                            color = if (active) Color(0xFF5CE67E) else palette.textMid,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (loading) {
                Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = palette.accent)
                        Text("Pesquisando em 10+ fontes...", color = palette.textMid, fontSize = 13.sp)
                    }
                }
            } else if (results.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (hasTargetEpisode) {
                            "Nenhum link exato para T$season E$episode encontrado com este filtro. Tente \"Todos\" ou ative \"Pacotes\"."
                        } else {
                            "Nenhuma fonte pública encontrada. Tente outro termo ou filtro."
                        },
                        color = palette.textMid,
                        fontSize = 13.5.sp,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(results, key = { r -> if (r.infoHash.isNotBlank()) "${r.infoHash}:${r.fileIdx ?: -1}" else r.magnetUri }) { r ->
                        val hasPt = r.hasPortuguese
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.card)
                                .border(
                                    0.9.dp,
                                    when {
                                        hasPt && r.isExactEpisodeMatch -> Color(0xFF30D158).copy(alpha = 0.72f)
                                        hasPt -> Color(0xFF30D158).copy(alpha = 0.45f)
                                        r.isExactEpisodeMatch -> Color(0xFFFFA056).copy(alpha = 0.40f)
                                        else -> palette.divider
                                    },
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    onPickTorrent(r)
                                    onDismiss()
                                }
                                .padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            // Header row: source + quality + exact episode status + indexer
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val fmtColor = when {
                                    r.isWebSource -> Color(0xFFBF5AF2)
                                    r.isDirectVideo -> Color(0xFF64D2FF)
                                    else -> Color(0xFFFFA056)
                                }
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(fmtColor.copy(alpha = 0.18f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(r.format, color = fmtColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                                Text(r.quality, color = palette.textHigh, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                if (r.isExactEpisodeMatch && hasTargetEpisode) {
                                    val epLabel = if (r.isSeasonPack && r.fileIdx != null) "T$season E$episode • Arq. Exato" else "T$season E$episode ✓"
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF30D158).copy(alpha = 0.20f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(epLabel, color = Color(0xFF30D158), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                } else if (r.isSeasonPack) {
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFFFF453A).copy(alpha = 0.18f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text("PACOTE TEMP.", color = Color(0xFFFF6961), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    if (r.indexer.isNotBlank()) "⚙ ${r.indexer}" else r.source,
                                    color = palette.accent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            // Release title (Stremio line 1)
                            Text(
                                r.title,
                                color = palette.textHigh,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 17.sp,
                            )

                            // Exact episode filename (Stremio line 2!)
                            if (r.fileName.isNotBlank() && r.fileName != r.title) {
                                Text(
                                    r.fileName,
                                    color = palette.textMid,
                                    fontSize = 11.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 15.sp,
                                )
                            }

                            // Stats row: seeds, size, Multi Audio / Multi Subs
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!r.isDirectVideo && !r.isWebSource) {
                                    Text("▲ ${r.seeders} seeds", color = Color(0xFF30D158), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                } else if (r.isWebSource) {
                                    Text("Stream Web", color = Color(0xFFBF5AF2), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                if (r.size.isNotBlank() && !r.isWebSource) {
                                    Text("💾 ${r.size}", color = palette.textMid, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                                if (r.hasMultiAudio) {
                                    Text("Multi Áudio", color = Color(0xFF64D2FF), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                                if (r.hasMultiSubs) {
                                    Text("Multi Leg.", color = Color(0xFFBF5AF2), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Real flags & languages (Stremio line 4 — ZERO false PT-BR!)
                            if (r.allLanguages.isNotEmpty()) {
                                val shown = r.allLanguages.take(6).joinToString("  •  ")
                                val extra = (r.allLanguages.size - 6).coerceAtLeast(0)
                                Text(
                                    text = if (extra > 0) "$shown  +$extra" else shown,
                                    color = if (hasPt) Color(0xFF5CE67E) else palette.textMid,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (hasPt) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 16.sp,
                                )
                                if (r.audioLanguages.isNotEmpty() || r.subtitleLanguages.isNotEmpty()) {
                                    val detailParts = buildList {
                                        if (r.audioLanguages.isNotEmpty()) add("Áudio: ${r.audioLanguages.take(3).joinToString(", ")}")
                                        if (r.subtitleLanguages.isNotEmpty()) add("Leg.: ${r.subtitleLanguages.take(3).joinToString(", ")}")
                                    }
                                    if (detailParts.isNotEmpty()) {
                                        Text(
                                            detailParts.joinToString("  |  "),
                                            color = palette.textLow,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    "Sem idiomas confirmados — verifique no player",
                                    color = Color(0xFFFFA056).copy(alpha = 0.85f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Built-in WebView Stream Sniffer for Cloudflare/JS-protected sites (Aniture-PT, AnimesDigital,
 * AnimeFire, AnimesOnlineCC, GoAnimes, WCOFlix, etc.).
 * Intercepts REAL .mp4 / .m3u8 / .mkv / .webm / .mp3 / .m4a network requests live as the video loads,
 * letting the admin pick any captured stream as Video OR as synced external PT-BR Audio!
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun StreamSnifferSheet(
    pageUrl: String,
    title: String,
    defaultMode: String = "video",
    onPickStream: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    var capturedUrls by remember(pageUrl) { mutableStateOf<List<String>>(emptyList()) }
    var currentUrl by remember(pageUrl) { mutableStateOf(pageUrl) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Capturar Link Real de Vídeo/Áudio",
                        color = palette.textHigh,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        title.ifBlank { currentUrl },
                        color = palette.textMid,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, "Fechar", tint = palette.textHigh)
                }
            }

            if (capturedUrls.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFA056).copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        "Navegue e dê play no episódio abaixo — capturamos o link direto (.mp4 / .m3u8) automaticamente!",
                        color = Color(0xFFFFA056),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF30D158).copy(alpha = 0.12f))
                        .border(0.8.dp, Color(0xFF30D158).copy(alpha = 0.50f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "${capturedUrls.size} link(s) de mídia capturado(s):",
                        color = Color(0xFF5CE67E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    capturedUrls.take(3).forEach { stream ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.card)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val displayUrl = stream.substringBefore("|referer=").substringBefore("|")
                            val isExpiring = WebStreamExtractor.isExpiringGoogleVideo(displayUrl)
                            Text(
                                "[${WebStreamExtractor.detectFormat(displayUrl)}] $displayUrl",
                                color = palette.textHigh,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isExpiring) {
                                Text(
                                    "Link temporário Google Video (pode expirar). Referer anexado automaticamente; torrents/MP4/M3U8 são mais duradouros.",
                                    color = Color(0xFFFFB340),
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onPickStream(stream, "video") },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (defaultMode == "video") palette.accent else palette.inputBg
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp),
                                ) {
                                    Text("Usar Vídeo", color = if (defaultMode == "video") Color.White else palette.textHigh, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { onPickStream(stream, "audio") },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (defaultMode == "audio") Color(0xFF30D158) else Color(0xFF30D158).copy(alpha = 0.22f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp),
                                ) {
                                    Text("Usar Áudio PT-BR", color = if (defaultMode == "audio") Color.Black else Color(0xFF5CE67E), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.8.dp, palette.divider, RoundedCornerShape(14.dp)),
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                useWideViewPort = true
                                loadWithOverviewMode = true
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): WebResourceResponse? {
                                    val reqUrl = request?.url?.toString().orEmpty()
                                    if (WebStreamExtractor.isDirectVideoUrl(reqUrl)) {
                                        val ref = request?.requestHeaders?.entries
                                            ?.firstOrNull { it.key.equals("referer", ignoreCase = true) }
                                            ?.value
                                            .orEmpty()
                                            .ifBlank { currentUrl }
                                        val encoded = if (ref.isNotBlank() && !reqUrl.contains("|referer=", ignoreCase = true)) {
                                            "$reqUrl|referer=$ref"
                                        } else {
                                            reqUrl
                                        }
                                        post {
                                            if (capturedUrls.none { it.substringBefore("|") == reqUrl }) {
                                                capturedUrls = (listOf(encoded) + capturedUrls).take(8)
                                            }
                                        }
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    val pageRef = url.orEmpty().ifBlank { currentUrl }
                                    // Also inspect DOM <video>/<source> elements directly
                                    view?.evaluateJavascript(
                                        """(function(){var out=[];document.querySelectorAll('video,source').forEach(function(el){if(el.src)out.push(el.src);});return JSON.stringify(out);})();"""
                                    ) { raw ->
                                        runCatching {
                                            val matches = Regex("""https?://[^"'\\\]]+""").findAll(raw.orEmpty())
                                            val found = matches.map { it.value }
                                                .filter { WebStreamExtractor.isDirectVideoUrl(it) }
                                                .map { rawSrc ->
                                                    if (pageRef.isNotBlank() && !rawSrc.contains("|referer=", ignoreCase = true)) {
                                                        "$rawSrc|referer=$pageRef"
                                                    } else {
                                                        rawSrc
                                                    }
                                                }
                                                .toList()
                                            if (found.isNotEmpty()) {
                                                post {
                                                    val merged = (found + capturedUrls).distinctBy { it.substringBefore("|") }.take(8)
                                                    capturedUrls = merged
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            loadUrl(pageUrl)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

/**
 * Free PT-BR subtitle search sheet powered by OpenSubtitles v3, OpenSubtitles REST, and YTS-Subs.
 */
@Composable
private fun SubtitleSearchSheet(
    query: String,
    imdbId: String,
    mediaType: String,
    season: Int?,
    episode: Int?,
    onPickSubtitle: (SubtitleResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val scope = rememberCoroutineScope()
    var searchTerm by remember(query) { mutableStateOf(query) }
    var onlyPt by remember { mutableStateOf(true) }
    var allResults by remember { mutableStateOf<List<SubtitleResult>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    suspend fun runSubSearch() {
        loading = true
        allResults = SubtitleSearch.search(
            query = searchTerm.trim(),
            imdbId = imdbId.trim(),
            mediaType = mediaType,
            season = season,
            episode = episode,
            onlyPortuguese = false,
        )
        loading = false
    }

    LaunchedEffect(Unit) { runSubSearch() }

    val ptResults = remember(allResults) { allResults.filter { it.isPortuguese } }
    val results = if (onlyPt) ptResults else allResults

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                if (season != null && episode != null) "Buscar Legenda PT-BR · T$season E$episode" else "Buscar Legenda PT-BR",
                color = palette.textHigh,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                "Fontes: SubtitleCat, OpenSubtitles.org, OpenSubtitles v3 e YTS-Subs (PT-BR sempre no topo)",
                color = palette.textMid,
                fontSize = 11.5.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AdminField(searchTerm, { searchTerm = it }, "Título ou IMDb ID", modifier = Modifier.weight(1f))
                Button(
                    onClick = { scope.launch { runSubSearch() } },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.height(54.dp),
                ) {
                    Icon(Icons.Filled.Search, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    true to "🇧🇷 Só Português (${ptResults.size})",
                    false to "Todos idiomas (${allResults.size})",
                ).forEach { (ptFlag, label) ->
                    val active = onlyPt == ptFlag
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) Color(0xFFBF5AF2).copy(alpha = 0.25f) else palette.card)
                            .border(0.8.dp, if (active) Color(0xFFD08BFF) else palette.divider, CircleShape)
                            .clickable { onlyPt = ptFlag }
                            .padding(horizontal = 13.dp, vertical = 6.dp),
                    ) {
                        Text(
                            label,
                            color = if (active) Color(0xFFE0B3FF) else palette.textMid,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            if (loading) {
                Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFD08BFF))
                }
            } else if (results.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        if (onlyPt && allResults.isNotEmpty()) {
                            "Nenhuma legenda PT-BR pronta encontrada, mas existem ${allResults.size} legenda(s) em outros idiomas."
                        } else {
                            "Nenhuma legenda encontrada. Tente outro nome (ex: título em inglês) ou informe o IMDb ID."
                        },
                        color = palette.textMid,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                    if (onlyPt && allResults.isNotEmpty()) {
                        Button(
                            onClick = { onlyPt = false },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF5AF2)),
                        ) {
                            Text("Ver todos idiomas (${allResults.size})", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(results, key = { it.id }) { sub ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.card)
                                .border(
                                    0.8.dp,
                                    if (sub.isPortugueseBr) Color(0xFF30D158).copy(alpha = 0.65f) else palette.divider,
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    onPickSubtitle(sub)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    sub.langLabel,
                                    color = if (sub.isPortuguese) Color(0xFF5CE67E) else palette.textHigh,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    "${sub.source} · ${sub.format}",
                                    color = palette.accent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                sub.label,
                                color = palette.textMid,
                                fontSize = 11.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
