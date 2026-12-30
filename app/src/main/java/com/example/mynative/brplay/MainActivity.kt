package com.example.mynative.brplay

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.mynative.brplay.data.AppData
import com.example.mynative.brplay.data.CatalogRepository
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.data.firstPlayableUrl
import com.example.mynative.brplay.data.primaryLabel
import com.example.mynative.brplay.player.PlayerScreen
import androidx.compose.runtime.CompositionLocalProvider
import com.example.mynative.brplay.ui.components.DockBar
import com.example.mynative.brplay.ui.components.DockTab
import com.example.mynative.brplay.ui.components.LocalLiquidBackdrop
import com.example.mynative.brplay.ui.components.liquidBackdropSource
import com.example.mynative.brplay.ui.components.rememberLiquidBackdropState
import com.example.mynative.brplay.ui.screens.AdminScreen
import com.example.mynative.brplay.ui.screens.DetailSheet
import com.example.mynative.brplay.ui.screens.HomeScreen
import com.example.mynative.brplay.ui.screens.LoginScreen
import com.example.mynative.brplay.ui.screens.NewsScreen
import com.example.mynative.brplay.ui.screens.ProfileScreen
import com.example.mynative.brplay.ui.screens.ProfilesScreen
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
        applyImmersiveEdgeToEdge()
        setContent { BRPlayTheme { AppRoot() } }
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveEdgeToEdge()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveEdgeToEdge()
    }

    @Suppress("DEPRECATION")
    private fun applyImmersiveEdgeToEdge() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }

        val decor = window.decorView
        decor.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )

        WindowCompat.getInsetsController(window, decor).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }

        decor.post {
            WindowCompat.getInsetsController(window, decor).apply {
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.navigationBars())
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val repo = remember { CatalogRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()

    val appData by repo.appData.collectAsState(initial = AppData())
    val profiles by repo.profiles.collectAsState(initial = emptyList())
    val activeId by repo.activeProfileId.collectAsState(initial = null)
    val glassOpacity by repo.glassOpacity.collectAsState(initial = 38)

    var route by remember { mutableStateOf<Route>(Route.Login) }
    var tab by remember { mutableStateOf(DockTab.Home) }
    var dockCompact by remember { mutableStateOf(false) }
    var categoriesOpen by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Movie?>(null) }
    var player by remember { mutableStateOf<Pair<String, String>?>(null) }
    var query by remember { mutableStateOf("") }
    var tmdbResults by remember { mutableStateOf<List<Movie>>(emptyList()) }

    val activeProfile = profiles.firstOrNull { it.id == activeId } ?: profiles.firstOrNull()
    val allMovies = appData.carousels.flatMap { it.movies }

    LaunchedEffect(Unit) { repo.ensureDefaults() }
    LaunchedEffect(tab) { dockCompact = false }
    LaunchedEffect(query) {
        delay(350)
        tmdbResults = if (query.trim().length >= 2) repo.searchTmdb(query.trim()) else emptyList()
    }

    val openMovie: (Movie) -> Unit = { detail = it }
    val playMovie: (Movie) -> Unit = { movie ->
        movie.firstPlayableUrl()?.let { player = it to movie.primaryLabel() }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AnimatedContent(
            targetState = route,
            transitionSpec = {
                (fadeIn(tween(300)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)))
                    .togetherWith(fadeOut(tween(220)) + scaleOut(targetScale = 1.03f, animationSpec = tween(220)))
            },
            label = "routeAnim",
        ) { currentRoute ->
            when (currentRoute) {
                Route.Login -> LoginScreen(onLogin = { route = Route.Profiles })
                Route.Profiles -> ProfilesScreen(
                    profiles = profiles,
                    glassOpacity = glassOpacity,
                    onPick = { profile ->
                        scope.launch {
                            repo.setActiveProfile(profile.id)
                            tab = DockTab.Home
                            dockCompact = false
                            route = Route.Main
                        }
                    },
                    onCreate = { },
                    onNewAvatar = { uri ->
                        scope.launch {
                            val next = (profiles.maxOfOrNull { it.id } ?: 0L) + 1L
                            val created = Profile(
                                id = next,
                                name = "Perfil $next",
                                avatar = uri,
                                colorIndex = (next % 4).toInt(),
                            )
                            repo.saveProfiles(profiles + created)
                            repo.setActiveProfile(next)
                            tab = DockTab.Home
                            route = Route.Main
                        }
                    },
                    onManage = { route = Route.Admin },
                )
                Route.Admin -> AdminScreen(
                    banner = appData.banner,
                    profiles = profiles,
                    existing = allMovies,
                    customSections = appData.carousels.map { it.name },
                    onSaveBanner = { banner -> scope.launch { repo.setBanner(banner) } },
                    onSaveProfiles = { list -> scope.launch { repo.saveProfiles(list) } },
                    onSave = { movie, section -> scope.launch { repo.saveMovie(movie, section) } },
                    onDelete = { id -> scope.launch { repo.deleteMovie(id) } },
                    onSearchTmdb = { q, section -> scope.launch { tmdbResults = repo.searchTmdb(q, section) } },
                    tmdbMatches = tmdbResults,
                    onPickTmdb = { movie -> scope.launch { repo.saveMovie(movie, movie.section) } },
                    onBack = { route = Route.Main },
                )
                Route.Main -> {
                    val mainBackdrop = rememberLiquidBackdropState()
                    Box(Modifier.fillMaxSize().background(Color.Black)) {
                        // 1) Recorded live content layer (never samples mainBackdrop recursively)
                        Box(
                            Modifier
                                .fillMaxSize()
                                .liquidBackdropSource(mainBackdrop),
                        ) {
                            CompositionLocalProvider(LocalLiquidBackdrop provides null) {
                                AnimatedContent(
                            targetState = tab,
                            transitionSpec = {
                                (fadeIn(tween(240)) + slideInVertically(
                                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                                    initialOffsetY = { it / 28 },
                                )) togetherWith fadeOut(tween(160))
                            },
                            label = "tabAnim",
                        ) { activeTab ->
                            when (activeTab) {
                                DockTab.Home -> HomeScreen(
                                    data = appData,
                                    profile = activeProfile,
                                    glassOpacity = glassOpacity,
                                    onOpen = openMovie,
                                    onPlay = playMovie,
                                    onAdmin = { route = Route.Admin },
                                    onCompactChange = { dockCompact = it },
                                    onCategoriesOpenChange = { categoriesOpen = it },
                                )
                                DockTab.News -> NewsScreen(
                                    movies = allMovies,
                                    glassOpacity = glassOpacity,
                                    onOpen = openMovie,
                                    onPlay = playMovie,
                                    onCompactChange = { dockCompact = it },
                                )
                                DockTab.Search -> SearchScreen(
                                    query = query,
                                    glassOpacity = glassOpacity,
                                    localResults = allMovies.filter { it.title.contains(query, true) },
                                    tmdbResults = tmdbResults,
                                    onQuery = { query = it },
                                    onOpen = openMovie,
                                )
                                DockTab.Profile -> ProfileScreen(
                                    profile = activeProfile,
                                    profiles = profiles,
                                    recent = allMovies.take(10),
                                    glassOpacity = glassOpacity,
                                    onChangeGlassOpacity = { value -> scope.launch { repo.setGlass(value) } },
                                    onSwitch = { route = Route.Profiles },
                                    onLogout = {
                                        scope.launch {
                                            repo.setActiveProfile(null)
                                            route = Route.Login
                                        }
                                    },
                                    onOpen = openMovie,
                                    onAdmin = { route = Route.Admin },
                                )
                                    }
                                }
                            }
                        }

                        // 2) Floating Liquid Glass Dock strictly OUTSIDE the recorded source
                        DockBar(
                            active = tab,
                            onChange = { next ->
                                dockCompact = false
                                tab = next
                            },
                            icons = mapOf(
                                DockTab.Home to Icons.Filled.Home,
                                DockTab.News to Icons.Filled.Whatshot,
                                DockTab.Search to Icons.Filled.Search,
                                DockTab.Profile to Icons.Filled.Person,
                            ),
                            glassOpacity = glassOpacity,
                            compact = dockCompact,
                            hidden = categoriesOpen,
                            avatar = activeProfile?.avatar,
                            avatarColorIndex = activeProfile?.colorIndex ?: 0,
                            backdrop = mainBackdrop,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp),
                        )
                    }
                }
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
