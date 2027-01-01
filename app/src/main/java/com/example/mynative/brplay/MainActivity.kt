package com.example.mynative.brplay

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.mynative.brplay.data.AppData
import com.example.mynative.brplay.data.CatalogRepository
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.PlayRequest
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.data.ThemeMode
import com.example.mynative.brplay.data.firstPlayableUrl
import com.example.mynative.brplay.data.primaryLabel
import com.example.mynative.brplay.player.PlayerScreen
import com.example.mynative.brplay.ui.components.DockBar
import com.example.mynative.brplay.ui.components.DockTab
import com.example.mynative.brplay.ui.components.LocalLiquidBackdrop
import com.example.mynative.brplay.ui.components.StatusBarBlurStrip
import com.example.mynative.brplay.ui.components.liquidBackdropSource
import com.example.mynative.brplay.ui.components.rememberLiquidBackdropState
import com.example.mynative.brplay.ui.screens.AdminScreen
import com.example.mynative.brplay.ui.screens.AvatarTile
import com.example.mynative.brplay.ui.screens.DetailSheet
import com.example.mynative.brplay.ui.screens.HomeScreen
import com.example.mynative.brplay.ui.screens.LoginScreen
import com.example.mynative.brplay.ui.screens.NewsScreen
import com.example.mynative.brplay.ui.screens.ProfileScreen
import com.example.mynative.brplay.ui.screens.ProfilesScreen
import com.example.mynative.brplay.ui.screens.SearchOverlay
import com.example.mynative.brplay.ui.theme.BRPlayTheme
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import com.example.mynative.brplay.ui.theme.RedNetflix
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class ProfileLaunchFlight(
    val profile: Profile,
    val originCenter: Offset,
    val baseSizePx: Float,
)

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
        setContent { AppRoot() }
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
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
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
    val glassOpacity by repo.glassOpacity.collectAsState(initial = 26)
    val themeMode by repo.themeMode.collectAsState(initial = ThemeMode.BLACK)

    val view = LocalView.current
    LaunchedEffect(themeMode) {
        val window = (view.context as? ComponentActivity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = (themeMode == ThemeMode.LIGHT)
            isAppearanceLightNavigationBars = (themeMode == ThemeMode.LIGHT)
        }
    }

    BRPlayTheme(themeMode = themeMode) {
        val palette = LocalBrPlayPalette.current
        var route by remember { mutableStateOf<Route>(Route.Login) }
        var tab by remember { mutableStateOf(DockTab.Home) }
        var searchOpen by remember { mutableStateOf(false) }
        var dockCompact by remember { mutableStateOf(false) }
        var categoriesOpen by remember { mutableStateOf(false) }
        var detail by remember { mutableStateOf<Movie?>(null) }
        var player by remember { mutableStateOf<PlayRequest?>(null) }
        var query by remember { mutableStateOf("") }
        var tmdbResults by remember { mutableStateOf<List<Movie>>(emptyList()) }

        val activeProfile = profiles.firstOrNull { it.id == activeId } ?: profiles.firstOrNull()
        val allMovies = appData.carousels.flatMap { it.movies }.distinctBy { it.id ?: it.title }

        LaunchedEffect(Unit) { repo.ensureDefaults() }
        LaunchedEffect(tab) { dockCompact = false }
        LaunchedEffect(query) {
            delay(280)
            tmdbResults = if (query.trim().length >= 2) repo.searchTmdb(query.trim()) else emptyList()
        }

        val createProfile: (String, String) -> Unit = { name, uri ->
            scope.launch {
                val next = (profiles.maxOfOrNull { it.id } ?: 0L) + 1L
                val created = Profile(
                    id = next,
                    name = name.ifBlank { "Perfil $next" },
                    avatar = uri,
                    colorIndex = (next % 4).toInt(),
                )
                repo.upsertProfile(created)
                repo.setActiveProfile(next)
            }
        }
        val updateProfile: (Profile) -> Unit = { updated ->
            scope.launch { repo.upsertProfile(updated) }
        }
        val deleteProfile: (Long) -> Unit = { id ->
            scope.launch {
                if (profiles.size > 1) {
                    repo.deleteProfile(id)
                    if (activeId == id) {
                        val fallback = profiles.firstOrNull { it.id != id }?.id
                        repo.setActiveProfile(fallback)
                    }
                }
            }
        }

        val openMovie: (Movie) -> Unit = { detail = it }
        val playMovie: (Movie) -> Unit = { movie ->
            movie.firstPlayableUrl()?.let {
                player = PlayRequest(
                    url = it,
                    title = movie.primaryLabel(),
                    isTrailer = false,
                    externalAudioUrl = movie.externalAudioUrl,
                    audioOffsetMs = movie.audioOffsetMs,
                    subtitleUrls = movie.subtitleUrls,
                )
            }
        }

        // Shared-element seamless profile launch state (never blinks out & reappears!)
        val density = LocalDensity.current
        var flight by remember { mutableStateOf<ProfileLaunchFlight?>(null) }
        var flightPhase by remember { mutableIntStateOf(0) } // 0=idle, 1=zoomCenter, 2=swoopToDock
        var dockAvatarTopLeft by remember { mutableStateOf<Offset?>(null) }
        var dockAvatarSizePx by remember { mutableFloatStateOf(0f) }
        var hideDockAvatarDuringFlight by remember { mutableStateOf(false) }

        val flightX = remember { Animatable(0f) }
        val flightY = remember { Animatable(0f) }
        val flightScale = remember { Animatable(1f) }
        val flightAlpha = remember { Animatable(1f) }
        val flightDim = remember { Animatable(0f) }

        BoxWithConstraints(Modifier.fillMaxSize().background(palette.bg)) {
            val rootW = with(density) { maxWidth.toPx() }
            val rootH = with(density) { maxHeight.toPx() }

            val startSeamlessProfileLaunch: (Profile, Offset, Float) -> Unit = { profile, originCenter, baseSizePx ->
                if (flight == null) {
                    flight = ProfileLaunchFlight(profile, originCenter, baseSizePx)
                    flightPhase = 1
                    hideDockAvatarDuringFlight = true
                    scope.launch {
                        repo.setActiveProfile(profile.id)
                        tab = DockTab.Home
                        searchOpen = false
                        dockCompact = false

                        flightX.snapTo(originCenter.x)
                        flightY.snapTo(originCenter.y)
                        flightScale.snapTo(1f)
                        flightAlpha.snapTo(1f)
                        flightDim.snapTo(0f)

                        val centerX = rootW / 2f
                        val centerY = rootH / 2f - with(density) { 18.dp.toPx() }

                        // Phase 1: Authentic Netflix pop straight to exact center with glowing radial aura + spinner BELOW
                        launch { flightDim.animateTo(1f, tween(210)) }
                        launch { flightX.animateTo(centerX, spring(dampingRatio = 0.74f, stiffness = 310f)) }
                        launch { flightY.animateTo(centerY, spring(dampingRatio = 0.74f, stiffness = 310f)) }
                        flightScale.animateTo(1.52f, spring(dampingRatio = 0.68f, stiffness = 300f))

                        // Mount Home underneath while keeping the avatar centered with its Netflix spinner
                        route = Route.Main
                        delay(460)

                        // Phase 2: Smooth swoop straight into the exact measured DockBar Perfil slot!
                        flightPhase = 2
                        val fallbackDockW = (rootW * 0.88f).coerceAtMost(with(density) { 348.dp.toPx() })
                        val fallbackLeft = (rootW - fallbackDockW) / 2f
                        val targetSizePx = if (dockAvatarSizePx > 1f) dockAvatarSizePx else with(density) { 24.dp.toPx() }
                        val targetCenter = dockAvatarTopLeft?.let {
                            Offset(it.x + targetSizePx / 2f, it.y + targetSizePx / 2f)
                        } ?: Offset(
                            fallbackLeft + fallbackDockW * 0.875f,
                            rootH - with(density) { 50.dp.toPx() },
                        )
                        val targetScale = (targetSizePx / baseSizePx).coerceIn(0.18f, 0.34f)

                        launch { flightDim.animateTo(0f, tween(460, easing = FastOutSlowInEasing)) }
                        launch { flightX.animateTo(targetCenter.x, spring(dampingRatio = 0.86f, stiffness = 260f)) }
                        launch { flightY.animateTo(targetCenter.y, spring(dampingRatio = 0.86f, stiffness = 260f)) }
                        flightScale.animateTo(targetScale, spring(dampingRatio = 0.86f, stiffness = 260f))

                        // Seamless handoff to real DockBar avatar underneath
                        hideDockAvatarDuringFlight = false
                        flightAlpha.animateTo(0f, tween(110))
                        flightPhase = 0
                        flight = null
                    }
                }
            }

            AnimatedContent(
                targetState = route,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.98f, animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)))
                        .togetherWith(fadeOut(tween(160)) + scaleOut(targetScale = 1.02f, animationSpec = tween(160)))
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
                                searchOpen = false
                                dockCompact = false
                                route = Route.Main
                            }
                        },
                        onPickWithOrigin = startSeamlessProfileLaunch,
                        onNewProfile = createProfile,
                        onUpdateProfile = updateProfile,
                        onDeleteProfile = deleteProfile,
                    )
                    Route.Admin -> AdminScreen(
                        repo = repo,
                        banner = appData.banner,
                        pages = appData.pages,
                        profiles = profiles,
                        existing = allMovies,
                        onSaveBanner = { banner -> scope.launch { repo.setBanner(banner) } },
                        onSavePages = { list -> scope.launch { repo.setPages(list) } },
                        onSaveProfiles = { list -> scope.launch { repo.saveProfiles(list) } },
                        onUpdateProfile = updateProfile,
                        onDeleteProfile = deleteProfile,
                        onSave = { movie, section, pageName ->
                            scope.launch { repo.saveMovie(movie, section, pageName) }
                        },
                        onDelete = { id -> scope.launch { repo.deleteMovie(id) } },
                        onBack = { route = Route.Main },
                    )
                    Route.Main -> {
                        val mainBackdrop = rememberLiquidBackdropState()
                        Box(Modifier.fillMaxSize().background(palette.bg)) {
                            // 1) SINGLE GPU recording pass per frame -> buttery smooth 60-120fps!
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .liquidBackdropSource(mainBackdrop),
                            ) {
                                CompositionLocalProvider(LocalLiquidBackdrop provides null) {
                                    AnimatedContent(
                                        targetState = tab,
                                        transitionSpec = {
                                            (fadeIn(tween(210)) + slideInVertically(
                                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 400f),
                                                initialOffsetY = { it / 32 },
                                            )) togetherWith fadeOut(tween(140))
                                        },
                                        label = "tabAnim",
                                    ) { activeTab ->
                                        when (activeTab) {
                                            DockTab.Home, DockTab.Search -> HomeScreen(
                                                data = appData,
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
                                            DockTab.Profile -> ProfileScreen(
                                                profile = activeProfile,
                                                profiles = profiles,
                                                recent = allMovies.take(10),
                                                themeMode = themeMode,
                                                glassOpacity = glassOpacity,
                                                onChangeTheme = { mode -> scope.launch { repo.setThemeMode(mode) } },
                                                onChangeGlassOpacity = { value -> scope.launch { repo.setGlass(value) } },
                                                onSelectProfile = { p -> scope.launch { repo.setActiveProfile(p.id) } },
                                                onCreateProfile = createProfile,
                                                onUpdateProfile = updateProfile,
                                                onDeleteProfile = deleteProfile,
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

                            // 2) Progressive feathered top blur (intense at top, softly dissolves downward!)
                            StatusBarBlurStrip(
                                backdrop = mainBackdrop,
                                modifier = Modifier.align(Alignment.TopCenter),
                            )

                            // 3) Inline frosted Search Overlay (keeps current screen blurred + auto-opens keyboard!)
                            SearchOverlay(
                                visible = searchOpen,
                                query = query,
                                glassOpacity = glassOpacity,
                                backdrop = mainBackdrop,
                                localResults = allMovies.filter { it.title.contains(query, true) },
                                tmdbResults = tmdbResults,
                                onQuery = { query = it },
                                onOpen = { movie ->
                                    searchOpen = false
                                    openMovie(movie)
                                },
                                onDismiss = { searchOpen = false },
                            )

                            // 4) SINGLE unified CNDY1390 Liquid Glass Dock (Início, Novidades, Busca, Perfil)
                            DockBar(
                                active = tab,
                                searchOpen = searchOpen,
                                onChange = { next ->
                                    if (next == DockTab.Search) {
                                        searchOpen = !searchOpen
                                        dockCompact = false
                                    } else {
                                        searchOpen = false
                                        dockCompact = false
                                        tab = next
                                    }
                                },
                                glassOpacity = glassOpacity,
                                compact = dockCompact,
                                hidden = categoriesOpen || searchOpen || detail != null,
                                avatar = activeProfile?.avatar,
                                avatarColorIndex = activeProfile?.colorIndex ?: 0,
                                hideProfileAvatar = hideDockAvatarDuringFlight,
                                onProfileAvatarPositioned = { pos, sizePx ->
                                    dockAvatarTopLeft = pos
                                    dockAvatarSizePx = sizePx
                                },
                                backdrop = mainBackdrop,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 18.dp),
                            )

                            // 5) Centered floating Glass Detail Modal (beta0_13f2fa50.html exact style)
                            DetailSheet(
                                movie = detail,
                                relatedMovies = allMovies,
                                backdrop = mainBackdrop,
                                glassOpacity = glassOpacity,
                                onDismiss = { detail = null },
                                onSelectRelated = { selected -> detail = selected },
                                onPlay = { req -> player = req },
                            )
                        }
                    }
                }
            }

            // Root-level flying avatar overlay bridging Profiles -> Main straight into DockBar's Perfil slot!
            flight?.let { activeFlight ->
                val baseDp = with(density) { activeFlight.baseSizePx.toDp() }
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(palette.bg.copy(alpha = flightDim.value)),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = flightDim.value }
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        RedNetflix.copy(alpha = if (palette.isLight) 0.08f else 0.16f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(rootW / 2f, rootH / 2f - 40f),
                                    radius = rootW * 0.62f,
                                )
                            ),
                    )
                    Box(
                        Modifier
                            .offset {
                                IntOffset(
                                    (flightX.value - activeFlight.baseSizePx / 2f).roundToInt(),
                                    (flightY.value - activeFlight.baseSizePx / 2f).roundToInt(),
                                )
                            }
                            .size(baseDp)
                            .graphicsLayer {
                                scaleX = flightScale.value
                                scaleY = flightScale.value
                                alpha = flightAlpha.value
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AvatarTile(
                            avatar = activeFlight.profile.avatar,
                            colorIndex = activeFlight.profile.colorIndex,
                            name = activeFlight.profile.name,
                            size = baseDp.value.roundToInt(),
                            borderWhite = true,
                        )
                    }
                    // Spinner anchored directly BELOW the zoomed avatar (never floats separately!)
                    val spinnerSizePx = with(density) { 36.dp.toPx() }
                    val belowOffsetPx = activeFlight.baseSizePx * flightScale.value * 0.5f + with(density) { 26.dp.toPx() }
                    AnimatedVisibility(
                        visible = flightPhase == 1,
                        enter = fadeIn(tween(220, delayMillis = 120)) + scaleIn(initialScale = 0.7f),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.7f),
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (flightX.value - spinnerSizePx / 2f).roundToInt(),
                                    (flightY.value + belowOffsetPx).roundToInt(),
                                )
                            },
                    ) {
                        CircularProgressIndicator(
                            color = RedNetflix,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            strokeWidth = 3.4.dp,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }
        }

        player?.let { req ->
            PlayerScreen(
                url = req.url,
                title = req.title,
                isTrailer = req.isTrailer,
                externalAudioUrl = req.externalAudioUrl,
                audioOffsetMs = req.audioOffsetMs,
                subtitleUrls = req.subtitleUrls,
                onBack = { player = null },
            )
        }
    }
}
