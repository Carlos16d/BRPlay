package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.AvatarCatalog
import com.example.mynative.brplay.data.Banner
import com.example.mynative.brplay.data.Episode
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.ui.components.GlassSurface
import com.example.mynative.brplay.ui.theme.RedNetflix
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid

private val AdminBlue = Color(0xFF0A84FF)
private val AdminSky = Color(0xFF2997FF)
private val AdminCardBg = Color(0xFF16161B)
private val AdminInputBg = Color(0xFF1C1C22)

private enum class AdminPage(val title: String) {
    Menu("Painel Admin"),
    Banner("Editar Banner"),
    Pages("Páginas e Carrosséis"),
    AddMovie("Adicionar Filmes/Séries"),
    EditContent("Editar Conteúdos"),
    Avatars("Avatares"),
    MovieForm("Editor de Título"),
}

@Composable
fun AdminScreen(
    banner: Banner = Banner(),
    profiles: List<Profile> = emptyList(),
    existing: List<Movie>,
    customSections: List<String> = listOf("Em Alta", "Séries", "Filmes", "Novidades"),
    onSaveBanner: (Banner) -> Unit = {},
    onSaveProfiles: (List<Profile>) -> Unit = {},
    onSave: (Movie, String) -> Unit,
    onDelete: (String) -> Unit,
    onSearchTmdb: (String, String) -> Unit,
    tmdbMatches: List<Movie>,
    onPickTmdb: (Movie) -> Unit,
    onBack: () -> Unit,
) {
    var currentPage by remember { mutableStateOf(AdminPage.Menu) }
    var previousPage by remember { mutableStateOf(AdminPage.Menu) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    // Available sections/carousels (fixed + user-created during session/catalog)
    val sections = remember(customSections) {
        (listOf("Em Alta", "Séries", "Filmes", "Novidades") + customSections).distinct()
    }
    val extraSections = remember { mutableStateListOf<String>() }
    val allSections = (sections + extraSections).distinct()

    // Draft movie form state shared between AddMovie & EditContent
    var editingMovie by remember { mutableStateOf<Movie?>(null) }
    var returnFromForm by remember { mutableStateOf(AdminPage.AddMovie) }

    fun navigate(to: AdminPage) {
        previousPage = currentPage
        currentPage = to
    }

    fun showToast(msg: String) {
        toastMessage = msg
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Pinned OLED top bar with safe-area padding
        Box(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.96f), Color.Black.copy(alpha = 0.80f))
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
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
                                    navigate(returnFromForm)
                                }
                                else -> navigate(AdminPage.Menu)
                            }
                        },
                    shape = CircleShape,
                    cornerRadius = 20.dp,
                    glassOpacity = 42,
                    backdrop = null,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    currentPage.title,
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Inline subtle feedback pill when saving/deleting
        toastMessage?.let { msg ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AdminBlue.copy(alpha = 0.18f))
                    .border(0.8.dp, AdminBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(msg, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                Icon(
                    Icons.Filled.Close,
                    "Fechar",
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp).clickable { toastMessage = null },
                )
            }
        }

        // Animated page switcher restoring the original 5-card Painel Admin menu!
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                (fadeIn(tween(220)) + slideInHorizontally(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                    initialOffsetX = { if (forward) it / 8 else -it / 8 },
                )) togetherWith (fadeOut(tween(150)) + slideOutHorizontally(
                    targetOffsetX = { if (forward) -it / 10 else it / 10 },
                ))
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "adminPageAnim",
        ) { page ->
            when (page) {
                AdminPage.Menu -> AdminMenuView(
                    movieCount = existing.size,
                    profileCount = profiles.size,
                    sectionCount = allSections.size,
                    onOpenBanner = { navigate(AdminPage.Banner) },
                    onOpenPages = { navigate(AdminPage.Pages) },
                    onOpenAddMovie = { navigate(AdminPage.AddMovie) },
                    onOpenEditContent = { navigate(AdminPage.EditContent) },
                    onOpenAvatars = { navigate(AdminPage.Avatars) },
                )

                AdminPage.Banner -> AdminBannerEditor(
                    initial = banner,
                    tmdbMatches = tmdbMatches,
                    onSearchTmdb = { q -> onSearchTmdb(q, "Em Alta") },
                    onSaveBanner = { updated ->
                        onSaveBanner(updated)
                        showToast("Banner principal salvo!")
                        navigate(AdminPage.Menu)
                    },
                )

                AdminPage.Pages -> AdminPagesEditor(
                    sections = allSections,
                    existing = existing,
                    onAddSection = { name ->
                        val clean = name.trim()
                        if (clean.isNotBlank() && allSections.none { it.equals(clean, true) }) {
                            extraSections.add(clean)
                            showToast("Seção \"$clean\" criada!")
                        }
                    },
                )

                AdminPage.AddMovie -> AdminAddMovieView(
                    tmdbMatches = tmdbMatches,
                    onSearchTmdb = { q -> onSearchTmdb(q, "Em Alta") },
                    onPickTmdb = { match ->
                        editingMovie = match
                        returnFromForm = AdminPage.AddMovie
                        navigate(AdminPage.MovieForm)
                    },
                    onManual = {
                        editingMovie = Movie(section = allSections.firstOrNull() ?: "Em Alta")
                        returnFromForm = AdminPage.AddMovie
                        navigate(AdminPage.MovieForm)
                    },
                    onQuickAdd = { match ->
                        onPickTmdb(match)
                        showToast("\"${match.title}\" adicionado!")
                    },
                )

                AdminPage.EditContent -> AdminEditContentView(
                    existing = existing,
                    onOpenBanner = { navigate(AdminPage.Banner) },
                    onEditMovie = { movie ->
                        editingMovie = movie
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
                )

                AdminPage.MovieForm -> AdminMovieFormView(
                    initial = editingMovie ?: Movie(),
                    sections = allSections,
                    onSave = { movie, section ->
                        onSave(movie, section)
                        showToast("\"${movie.title}\" salvo em $section!")
                        editingMovie = null
                        navigate(AdminPage.Menu)
                    },
                )
            }
        }
    }
}

@Composable
private fun AdminMenuView(
    movieCount: Int,
    profileCount: Int,
    sectionCount: Int,
    onOpenBanner: () -> Unit,
    onOpenPages: () -> Unit,
    onOpenAddMovie: () -> Unit,
    onOpenEditContent: () -> Unit,
    onOpenAvatars: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(bottom = 10.dp)) {
                Text(
                    "Painel Admin",
                    color = Color.White,
                    fontSize = 31.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                )
                Text(
                    "Gerencie todo o conteúdo do app",
                    color = TextMid,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        item {
            AdminMenuCard(
                title = "Banner",
                desc = "Editar banner principal da Home",
                icon = Icons.Filled.Movie,
                onClick = onOpenBanner,
            )
        }
        item {
            AdminMenuCard(
                title = "Criar Página/Carrossel/Banner",
                desc = "$sectionCount seções · Criar e gerenciar carrosséis",
                icon = Icons.Filled.Folder,
                onClick = onOpenPages,
            )
        }
        item {
            AdminMenuCard(
                title = "Adicionar Filmes/Séries",
                desc = "Buscar no TMDB e adicionar novos conteúdos",
                icon = Icons.Filled.VideoLibrary,
                onClick = onOpenAddMovie,
            )
        }
        item {
            AdminMenuCard(
                title = "Editar Conteúdos",
                desc = "$movieCount títulos cadastrados · Editar ou remover",
                icon = Icons.Filled.Edit,
                onClick = onOpenEditContent,
            )
        }
        item {
            AdminMenuCard(
                title = "Avatares",
                desc = "$profileCount perfis · Adicionar e editar avatares",
                icon = Icons.Filled.Person,
                onClick = onOpenAvatars,
            )
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AdminMenuCard(
    title: String,
    desc: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AdminCardBg)
            .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(AdminBlue.copy(alpha = 0.16f))
                .border(0.8.dp, AdminBlue.copy(alpha = 0.28f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = AdminSky, modifier = Modifier.size(23.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = TextHigh,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                desc,
                color = TextMid,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Icon(Icons.Filled.ChevronRight, null, tint = Color(0xFF636366), modifier = Modifier.size(22.dp))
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
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 13.sp) },
        singleLine = singleLine,
        maxLines = maxLines,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AdminBlue,
            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
            focusedContainerColor = AdminInputBg,
            unfocusedContainerColor = AdminInputBg,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = AdminSky,
            unfocusedLabelColor = TextMid,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun AdminBannerEditor(
    initial: Banner,
    tmdbMatches: List<Movie>,
    onSearchTmdb: (String) -> Unit,
    onSaveBanner: (Banner) -> Unit,
) {
    var title by remember(initial) { mutableStateOf(initial.title) }
    var subtitle by remember(initial) { mutableStateOf(initial.subtitle) }
    var genre by remember(initial) { mutableStateOf(initial.genre) }
    var imageUrl by remember(initial) { mutableStateOf(initial.imageUrl) }
    var logoUrl by remember(initial) { mutableStateOf(initial.logoUrl) }
    var trailerUrl by remember(initial) { mutableStateOf(initial.trailerUrl) }
    var search by remember { mutableStateOf("") }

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
                        .height(190.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
                ) {
                    AsyncImage(imageUrl, "Preview", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))
                        )
                    )
                    Text(
                        title.ifBlank { "Prévia do Banner" },
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                    )
                }
            }
        }
        item { AdminField(title, { title = it }, "Título") }
        item { AdminField(subtitle, { subtitle = it }, "Subtítulo") }
        item { AdminField(genre, { genre = it }, "Gêneros") }
        item { AdminField(imageUrl, { imageUrl = it }, "URL da Capa") }

        item {
            Text("Buscar capa no TMDB", color = TextMid, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                AdminField(search, { search = it }, "Nome do filme/série", modifier = Modifier.weight(1f))
                Button(
                    onClick = { onSearchTmdb(search.trim()) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AdminBlue),
                    modifier = Modifier.height(54.dp),
                ) {
                    Icon(Icons.Filled.Search, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("Buscar", color = Color.White, modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
        if (tmdbMatches.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(tmdbMatches.take(10)) { m ->
                        Column(
                            Modifier
                                .width(92.dp)
                                .clickable {
                                    imageUrl = m.imageUrl
                                    title = m.title
                                    subtitle = listOf(m.year, m.rating).filter { it.isNotBlank() }.joinToString(" • ")
                                    genre = m.genre
                                },
                        ) {
                            AsyncImage(
                                m.imageUrl,
                                m.title,
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.667f)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop,
                            )
                            Text(m.title, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        item { AdminField(logoUrl, { logoUrl = it }, "URL do Logotipo (opcional)") }
        item { AdminField(trailerUrl, { trailerUrl = it }, "URL do Trailer ou Vídeo (.mp4 / magnet)") }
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
                            trailerUrl = trailerUrl.trim(),
                        )
                    )
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = RedNetflix),
                modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 4.dp),
            ) {
                Text("Salvar Banner", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
            }
        }
        item { Spacer(Modifier.height(26.dp)) }
    }
}

@Composable
private fun AdminPagesEditor(
    sections: List<String>,
    existing: List<Movie>,
    onAddSection: (String) -> Unit,
) {
    var newName by remember { mutableStateOf("") }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Páginas e Carrosséis ativos", color = TextMid, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
        items(sections) { sec ->
            val count = existing.count { it.section.equals(sec, true) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AdminCardBg)
                    .border(0.7.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(sec, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("$count título(s)", color = TextMid, fontSize = 12.5.sp)
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(AdminBlue.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("Ativo", color = AdminSky, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text("Criar novo carrossel / seção", color = TextMid, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            AdminField(newName, { newName = it }, "Ex.: Animes, Lançamentos 2026, Terror")
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onAddSection(newName)
                        newName = ""
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Filled.Add, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Text("Criar Carrossel", color = Color.Black, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
            }
        }
        item { Spacer(Modifier.height(26.dp)) }
    }
}

@Composable
private fun AdminAddMovieView(
    tmdbMatches: List<Movie>,
    onSearchTmdb: (String) -> Unit,
    onPickTmdb: (Movie) -> Unit,
    onManual: () -> Unit,
    onQuickAdd: (Movie) -> Unit,
) {
    var query by remember { mutableStateOf("") }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Buscar no TMDB", color = TextMid, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                AdminField(query, { query = it }, "Digite o nome do filme ou série", modifier = Modifier.weight(1f))
                Button(
                    onClick = { onSearchTmdb(query.trim()) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AdminBlue),
                    modifier = Modifier.height(54.dp),
                ) {
                    Icon(Icons.Filled.Search, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AdminCardBg)
                    .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onManual)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Filled.Add, null, tint = AdminSky, modifier = Modifier.size(20.dp))
                Text("Adicionar manualmente", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(start = 6.dp))
            }
        }
        itemsIndexed(tmdbMatches) { _, match ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AdminCardBg)
                    .border(0.7.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .clickable { onPickTmdb(match) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    match.imageUrl,
                    match.title,
                    Modifier.width(56.dp).height(82.dp).clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop,
                )
                Column(Modifier.weight(1f)) {
                    Text(match.title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(match.year, match.rating).filter { it.isNotBlank() }.joinToString(" · "),
                        color = TextMid,
                        fontSize = 12.5.sp,
                    )
                    Text("Toque para editar antes de salvar", color = AdminSky, fontSize = 11.5.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Button(
                    onClick = { onQuickAdd(match) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = AdminBlue),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("Add", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AdminEditContentView(
    existing: List<Movie>,
    onOpenBanner: () -> Unit,
    onEditMovie: (Movie) -> Unit,
    onDeleteMovie: (String, String) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            AdminMenuCard(
                title = "Editar Banner Principal",
                desc = "Alterar capa, título ou trailer da Home",
                icon = Icons.Filled.Movie,
                onClick = onOpenBanner,
            )
            Spacer(Modifier.height(8.dp))
            Text("Cadastrados (${existing.size})", color = TextMid, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
        items(existing, key = { it.id ?: it.title }) { m ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AdminCardBg)
                    .border(0.7.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .clickable { onEditMovie(m) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    m.imageUrl,
                    m.title,
                    Modifier.width(48.dp).height(70.dp).clip(RoundedCornerShape(9.dp)).background(AdminInputBg),
                    contentScale = ContentScale.Crop,
                )
                Column(Modifier.weight(1f)) {
                    Text(m.title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${m.section}${if (m.year.isNotBlank()) " · ${m.year}" else ""}", color = TextMid, fontSize = 12.5.sp)
                }
                IconButton(onClick = { m.id?.let { onDeleteMovie(it, m.title) } }) {
                    Icon(Icons.Filled.Delete, "Apagar", tint = Color(0xFFFF453A))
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
) {
    var name by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf(AvatarCatalog.avatars.firstOrNull()?.assetUri ?: "🍿") }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text("Perfis ativos (${profiles.size})", color = TextMid, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(profiles, key = { it.id }) { p ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AvatarTile(p.avatar, p.colorIndex, p.name, size = 62)
                    Text(p.name, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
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
            colors = ButtonDefaults.buttonColors(containerColor = AdminBlue),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text("Adicionar Perfil com Avatar", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("Escolha o avatar", color = TextMid, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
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
                    Text(avatar.name, color = if (selected) AdminSky else TextMid, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun AdminMovieFormView(
    initial: Movie,
    sections: List<String>,
    onSave: (Movie, String) -> Unit,
) {
    var title by remember(initial) { mutableStateOf(initial.title) }
    var imageUrl by remember(initial) { mutableStateOf(initial.imageUrl) }
    var section by remember(initial) { mutableStateOf(initial.section.ifBlank { sections.firstOrNull() ?: "Em Alta" }) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var year by remember(initial) { mutableStateOf(initial.year) }
    var genre by remember(initial) { mutableStateOf(initial.genre) }
    var rating by remember(initial) { mutableStateOf(initial.rating) }
    var resolution by remember(initial) { mutableStateOf(initial.resolution.ifBlank { "FHD" }) }
    var directUrls by remember(initial) { mutableStateOf(initial.videoUrls.joinToString("\n")) }
    var audioUrls by remember(initial) { mutableStateOf(initial.audioUrls.joinToString("\n")) }
    var subtitleUrls by remember(initial) { mutableStateOf(initial.subtitleUrls.joinToString("\n")) }
    var magnet by remember(initial) { mutableStateOf(initial.magnetUri.orEmpty()) }
    var torrent by remember(initial) { mutableStateOf(initial.torrentUrl.orEmpty()) }
    var dubbed by remember(initial) { mutableStateOf(initial.isDubbed) }
    var subtitled by remember(initial) { mutableStateOf(initial.isSubtitled) }
    var newBadge by remember(initial) { mutableStateOf(initial.isNew) }
    var episodes by remember(initial) { mutableStateOf(initial.episodes) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { AdminField(title, { title = it }, "Título") }
        item { AdminField(imageUrl, { imageUrl = it }, "URL do pôster (TMDB ou https)") }
        item {
            Text("Seção / Carrossel", color = TextMid, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections) { sec ->
                    val active = section.equals(sec, true)
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (active) AdminBlue else AdminCardBg)
                            .border(0.8.dp, if (active) AdminBlue else Color.White.copy(alpha = 0.14f), CircleShape)
                            .clickable { section = sec }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(sec, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminField(year, { year = it }, "Ano", modifier = Modifier.weight(1f))
                AdminField(rating, { rating = it }, "Nota", modifier = Modifier.weight(1f))
                AdminField(resolution, { resolution = it }, "Res.", modifier = Modifier.weight(1f))
            }
        }
        item { AdminField(genre, { genre = it }, "Gênero") }
        item { AdminField(description, { description = it }, "Sinopse", singleLine = false, maxLines = 4, modifier = Modifier.height(96.dp)) }
        item { AdminField(directUrls, { directUrls = it }, "URLs diretas (.mp4 / .m3u8, uma por linha)", singleLine = false, maxLines = 4, modifier = Modifier.height(88.dp)) }
        item { AdminField(audioUrls, { audioUrls = it }, "Áudios extras (.mp3/.m4a, uma por linha)", singleLine = false, maxLines = 3, modifier = Modifier.height(74.dp)) }
        item { AdminField(subtitleUrls, { subtitleUrls = it }, "Legendas extras (.srt/.vtt, uma por linha)", singleLine = false, maxLines = 3, modifier = Modifier.height(74.dp)) }
        item { AdminField(magnet, { magnet = it }, "Magnet link (opcional)") }
        item { AdminField(torrent, { torrent = it }, "URL .torrent (opcional)") }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val cbColors = CheckboxDefaults.colors(checkedColor = AdminBlue, checkmarkColor = Color.White, uncheckedColor = TextMid)
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(dubbed, { dubbed = it }, colors = cbColors); Text("Dublado", color = Color.White, fontSize = 13.sp) }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(subtitled, { subtitled = it }, colors = cbColors); Text("Legendado", color = Color.White, fontSize = 13.sp) }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(newBadge, { newBadge = it }, colors = cbColors); Text("NOVO", color = Color.White, fontSize = 13.sp) }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Episódios (${episodes.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                Button(
                    onClick = {
                        episodes = episodes + Episode(
                            season = episodes.lastOrNull()?.season ?: 1,
                            number = episodes.size + 1,
                        )
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = AdminBlue.copy(alpha = 0.22f)),
                ) {
                    Icon(Icons.Filled.Add, null, tint = AdminSky, modifier = Modifier.size(16.dp))
                    Text("Episódio", color = AdminSky, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
        itemsIndexed(episodes) { index, ep ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AdminCardBg)
                    .border(0.7.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("T${ep.season} · Ep ${ep.number}", color = AdminSky, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    IconButton(onClick = { episodes = episodes.toMutableList().also { it.removeAt(index) } }) {
                        Icon(Icons.Filled.Delete, "Remover", tint = Color(0xFFFF453A))
                    }
                }
                EpisodeEditor(ep) { copy -> episodes = episodes.toMutableList().also { it[index] = copy } }
            }
        }
        item {
            Button(
                onClick = {
                    val movie = initial.copy(
                        title = title.trim().ifBlank { "Sem título" },
                        imageUrl = imageUrl.trim(),
                        description = description.trim(),
                        year = year.trim(),
                        genre = genre.trim(),
                        rating = rating.trim(),
                        resolution = resolution.trim().ifBlank { "FHD" },
                        videoUrls = directUrls.lines().map { it.trim() }.filter { it.isNotBlank() },
                        audioUrls = audioUrls.lines().map { it.trim() }.filter { it.isNotBlank() },
                        subtitleUrls = subtitleUrls.lines().map { it.trim() }.filter { it.isNotBlank() },
                        magnetUri = magnet.trim().ifBlank { null },
                        torrentUrl = torrent.trim().ifBlank { null },
                        episodes = episodes,
                        isDubbed = dubbed,
                        isSubtitled = subtitled,
                        isNew = newBadge,
                        section = section.ifBlank { "Em Alta" },
                    )
                    onSave(movie, section.ifBlank { "Em Alta" })
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = RedNetflix),
                modifier = Modifier.fillMaxWidth().height(54.dp).padding(top = 6.dp),
            ) {
                Text("Salvar Título", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
        item { Spacer(Modifier.height(30.dp)) }
    }
}

@Composable
private fun EpisodeEditor(ep: Episode, onChange: (Episode) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminField(ep.season.toString(), { v -> onChange(ep.copy(season = v.toIntOrNull() ?: 1)) }, "Temp.", modifier = Modifier.weight(1f))
            AdminField(ep.number.toString(), { v -> onChange(ep.copy(number = v.toIntOrNull() ?: 1)) }, "Ep.", modifier = Modifier.weight(1f))
        }
        AdminField(ep.title, { onChange(ep.copy(title = it)) }, "Nome do episódio")
        AdminField(ep.description, { onChange(ep.copy(description = it)) }, "Sinopse", singleLine = false, maxLines = 3)
        AdminField(ep.videoUrls.joinToString("\n"), { v -> onChange(ep.copy(videoUrls = v.lines().filter { it.isNotBlank() })) }, "URLs diretas (uma por linha)", singleLine = false, maxLines = 3)
        AdminField(ep.magnetUri ?: "", { onChange(ep.copy(magnetUri = it.trim().ifBlank { null })) }, "Magnet")
        AdminField(ep.torrentUrl ?: "", { onChange(ep.copy(torrentUrl = it.trim().ifBlank { null })) }, ".torrent")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = ep.isDubbed, onCheckedChange = { onChange(ep.copy(isDubbed = it)) }); Text("DUB", color = Color.White, fontSize = 12.5.sp)
            Checkbox(checked = ep.isSubtitled, onCheckedChange = { onChange(ep.copy(isSubtitled = it)) }); Text("LEG", color = Color.White, fontSize = 12.5.sp)
        }
    }
}
