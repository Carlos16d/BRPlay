package com.example.mynative.brplay

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mynative.brplay.data.AppData
import com.example.mynative.brplay.data.CatalogRepository
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.data.firstPlayableUrl
import com.example.mynative.brplay.data.primaryLabel
import com.example.mynative.brplay.player.PlayerScreen
import com.example.mynative.brplay.ui.components.DockBar
import com.example.mynative.brplay.ui.components.DockTab
import com.example.mynative.brplay.ui.screens.AdminScreen
import com.example.mynative.brplay.ui.screens.DetailSheet
import com.example.mynative.brplay.ui.screens.HomeScreen
import com.example.mynative.brplay.ui.screens.LoginScreen
import com.example.mynative.brplay.ui.screens.NewsScreen
import com.example.mynative.brplay.ui.screens.ProfilesScreen
import com.example.mynative.brplay.ui.screens.ProfileScreen
import com.example.mynative.brplay.ui.screens.SearchScreen
import com.example.mynative.brplay.ui.theme.BRPlayTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed interface Route {
    data object Login : Route
    data object Profiles : Route
    data object Main : Route
    data object Admin : Route
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BRPlayTheme { AppRoot() } }
    }
}

@Composable
private fun AppRoot() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repo = remember { CatalogRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()

    val appData by repo.appData.collectAsStateWithLifecycle(AppData())
    val profiles by repo.profiles.collectAsStateWithLifecycle<List<Profile>>(emptyList())
    val activeId by repo.activeProfileId.collectAsStateWithLifecycle(null)

    var route by remember { mutableStateOf<Route>(Route.Login) }
    var tab by remember { mutableStateOf(DockTab.Home) }
    var detail by remember { mutableStateOf<Movie?>(null) }
    var player by remember { mutableStateOf<Pair<String, String>?>(null) }
    var query by remember { mutableStateOf("") }
    var tmdbResults by remember { mutableStateOf<List<Movie>>(emptyList()) }

    val activeProfile = profiles.firstOrNull { it.id == activeId }
    val allMovies = appData.carousels.flatMap { it.movies }

    LaunchedEffect(Unit) { repo.ensureDefaults() }
    LaunchedEffect(query) {
        delay(350)
        tmdbResults = if (query.trim().length >= 2) repo.searchTmdb(query.trim()) else emptyList()
    }

    val openMovie: (Movie) -> Unit = { detail = it }
    val playMovie: (Movie) -> Unit = { movie ->
        movie.firstPlayableUrl()?.let { player = it to movie.primaryLabel() }
    }

    Box(Modifier.fillMaxSize()) {
        when (route) {
            Route.Login -> LoginScreen(onLogin = { route = Route.Profiles })
            Route.Profiles -> ProfilesScreen(
                profiles = profiles,
                onPick = { profile ->
                    scope.launch {
                        repo.setActiveProfile(profile.id)
                        route = Route.Main
                    }
                },
                onCreate = { },
                onNewAvatar = { uri ->
                    scope.launch {
                        val next = (profiles.maxOfOrNull { it.id } ?: 0L) + 1L
                        val created = Profile(id = next, name = "Perfil $next", avatar = uri, colorIndex = (next % 4).toInt())
                        repo.saveProfiles(profiles + created)
                        repo.setActiveProfile(next)
                        route = Route.Main
                    }
                },
                onManage = { route = Route.Admin },
            )
            Route.Admin -> AdminScreen(
                existing = allMovies,
                onSave = { movie, section -> scope.launch { repo.saveMovie(movie, section) } },
                onDelete = { id -> scope.launch { repo.deleteMovie(id) } },
                onSearchTmdb = { q, section -> scope.launch { tmdbResults = repo.searchTmdb(q, section) } },
                tmdbMatches = tmdbResults,
                onPickTmdb = { movie -> scope.launch { repo.saveMovie(movie, movie.section) } },
                onBack = { route = Route.Main },
            )
            Route.Main -> {
                Box(Modifier.fillMaxSize().padding(bottom = 86.dp)) {
                    when (tab) {
                        DockTab.Home -> HomeScreen(appData, activeProfile, openMovie, playMovie, onAdmin = { route = Route.Admin })
                        DockTab.News -> NewsScreen(allMovies, openMovie)
                        DockTab.Search -> SearchScreen(
                            query = query,
                            localResults = allMovies.filter { it.title.contains(query, true) },
                            tmdbResults = tmdbResults,
                            onQuery = { query = it },
                            onOpen = openMovie,
                        )
                        DockTab.Profile -> ProfileScreen(
                            profile = activeProfile,
                            profiles = profiles,
                            recent = allMovies.take(10),
                            onSwitch = { route = Route.Profiles },
                            onLogout = { scope.launch { repo.setActiveProfile(null); route = Route.Profiles } },
                            onOpen = openMovie,
                            onAdmin = { route = Route.Admin },
                        )
                    }
                }
                DockBar(
                    active = tab,
                    onChange = { tab = it },
                    icons = mapOf(
                        DockTab.Home to Icons.Filled.Home,
                        DockTab.News to Icons.Filled.Whatshot,
                        DockTab.Search to Icons.Filled.Search,
                        DockTab.Profile to Icons.Filled.Person,
                    ),
                    modifier = Modifier.navigationBarsPadding().padding(bottom = 10.dp).align(androidx.compose.ui.Alignment.BottomCenter),
                )
            }
        }
    }

    detail?.let { movie ->
        DetailSheet(
            movie = movie,
            onDismiss = { detail = null },
            onPlay = { url, title -> player = url to title },
        )
    }

    player?.let { (url, title) ->
        PlayerScreen(url = url, title = title, onBack = { player = null })
    }
}
