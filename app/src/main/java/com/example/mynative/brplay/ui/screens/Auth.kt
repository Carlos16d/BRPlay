@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.mynative.brplay.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.AvatarCatalog
import com.example.mynative.brplay.data.Profile
import com.example.mynative.brplay.ui.components.GlassSurface
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import com.example.mynative.brplay.ui.theme.RedNetflix
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val avatarColors = listOf(
    Color(0xFF0A84FF),
    Color(0xFFE50914),
    Color(0xFF30D158),
    Color(0xFFFF9F0A),
)

@Composable
fun AvatarTile(
    avatar: String,
    colorIndex: Int,
    name: String,
    size: Int = 96,
    borderWhite: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val palette = LocalBrPlayPalette.current
    val bg = avatarColors[colorIndex.coerceAtLeast(0) % avatarColors.size]
    val shape = RoundedCornerShape((size * 0.24f).dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "avatarScale",
    )

    Box(
        Modifier
            .size(size.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .then(
                if (borderWhite) {
                    Modifier.border(
                        width = 2.4.dp,
                        color = if (palette.isLight) palette.accent else Color.White.copy(alpha = 0.95f),
                        shape = shape,
                    )
                } else {
                    Modifier.border(0.9.dp, palette.divider, shape)
                }
            )
            .clickable(
                enabled = onClick != null,
                interactionSource = interaction,
                indication = null,
                onClick = { onClick?.invoke() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (avatar.startsWith("http") ||
            avatar.startsWith("file:///android_asset/") ||
            avatar.endsWith(".webp") ||
            avatar.endsWith(".png") ||
            avatar.endsWith(".jpg")
        ) {
            AsyncImage(
                model = avatar,
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(avatar, fontSize = (size * 0.44f).sp)
        }
    }
}

@Composable
fun LoginScreen(onLogin: () -> Unit) {
    val palette = LocalBrPlayPalette.current
    var email by remember { mutableStateOf("user@brplay.com") }
    var pass by remember { mutableStateOf("123456") }

    Box(Modifier.fillMaxSize().background(palette.bg)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            RedNetflix.copy(alpha = if (palette.isLight) 0.10f else 0.20f),
                            Color.Transparent,
                        ),
                        radius = 780f,
                    )
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("N", color = RedNetflix, fontSize = 72.sp, fontWeight = FontWeight.Black)
            Text(
                "BRPlay",
                color = palette.textHigh,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
            )
            Text(
                "Entre para continuar assistindo",
                color = palette.textMid,
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(28.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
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
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = pass,
                onValueChange = { pass = it },
                label = { Text("Senha") },
                visualTransformation = PasswordVisualTransformation(),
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
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = { if (email.isNotBlank() && pass.length >= 4) onLogin() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RedNetflix),
            ) {
                Text("Entrar", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Criar Conta",
                color = palette.textHigh,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier.clickable(onClick = onLogin),
            )
        }
    }
}

/**
 * Authentic Netflix profile selection screen supporting all 3 BRPlay themes:
 * - Balanced grid with staggered spring entrance
 * - Snug, centered Liquid Glass action pills
 * - Signature Netflix launch animation: selected avatar glides straight from its real
 *   screen coordinates to dead center, expands with glowing arc + spinner, then glides
 *   smoothly downward into the floating dock's Profile tab.
 */
@Composable
fun ProfilesScreen(
    profiles: List<Profile>,
    glassOpacity: Int = 26,
    onPick: (Profile) -> Unit,
    onNewAvatar: (String) -> Unit,
    onManage: () -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var picker by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    val tileCenters = remember { mutableStateMapOf<Long, Offset>() }
    var launchingProfile by remember { mutableStateOf<Profile?>(null) }
    var launchPhase by remember { mutableIntStateOf(0) } // 0=idle, 1=glide+center, 2=drop+enter

    val animX = remember { Animatable(0f) }
    val animY = remember { Animatable(0f) }
    val animScale = remember { Animatable(1f) }
    val animAlpha = remember { Animatable(1f) }
    val backdropFade = remember { Animatable(0f) }

    val gridAlpha by animateFloatAsState(
        targetValue = if (launchingProfile != null) 0f else 1f,
        animationSpec = tween(250, easing = FastOutSlowInEasing),
        label = "gridFadeOut",
    )
    val gridScale by animateFloatAsState(
        targetValue = if (launchingProfile != null) 0.90f else 1f,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "gridScaleOut",
    )

    LaunchedEffect(Unit) { visible = true }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        val rootWidthPx = with(density) { maxWidth.toPx() }
        val rootHeightPx = with(density) { maxHeight.toPx() }
        val baseSizeDp = 122
        val baseSizePx = with(density) { baseSizeDp.dp.toPx() }

        fun triggerNetflixLaunch(profile: Profile) {
            if (launchingProfile != null) return
            val origin = tileCenters[profile.id] ?: Offset(rootWidthPx / 2f, rootHeightPx / 2f)
            launchingProfile = profile
            launchPhase = 1
            scope.launch {
                animX.snapTo(origin.x)
                animY.snapTo(origin.y)
                animScale.snapTo(1f)
                animAlpha.snapTo(1f)
                backdropFade.snapTo(0f)

                val centerX = rootWidthPx / 2f
                val centerY = rootHeightPx / 2f - with(density) { 28.dp.toPx() }
                val targetScale = (with(density) { 190.dp.toPx() } / baseSizePx).coerceIn(1.3f, 1.85f)

                // Phase 1: Smoothly glide & enlarge straight to dead center with ambient glow
                launch { backdropFade.animateTo(1f, tween(340)) }
                launch { animX.animateTo(centerX, spring(dampingRatio = 0.72f, stiffness = 205f)) }
                launch { animY.animateTo(centerY, spring(dampingRatio = 0.72f, stiffness = 205f)) }
                animScale.animateTo(targetScale, spring(dampingRatio = 0.65f, stiffness = 195f))

                // Authentic Netflix pause at center
                delay(580)

                // Phase 2: Shrink & glide smoothly downward toward the Profile tab in the dock
                launchPhase = 2
                launch { backdropFade.animateTo(0f, tween(320)) }
                launch { animX.animateTo(rootWidthPx - with(density) { 126.dp.toPx() }, tween(360, easing = FastOutSlowInEasing)) }
                launch { animY.animateTo(rootHeightPx - with(density) { 54.dp.toPx() }, tween(360, easing = FastOutSlowInEasing)) }
                launch { animScale.animateTo(0.20f, tween(360, easing = FastOutSlowInEasing)) }
                animAlpha.animateTo(0f, tween(320, easing = LinearEasing))

                onPick(profile)
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .graphicsLayer {
                    alpha = gridAlpha
                    scaleX = gridScale
                    scaleY = gridScale
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "BRPlay",
                color = RedNetflix,
                fontSize = 27.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.6).sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Quem está assistindo?",
                color = palette.textHigh,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(38.dp))

            val chunks = profiles.chunked(2)
            Column(
                verticalArrangement = Arrangement.spacedBy(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                chunks.forEachIndexed { rowIdx, rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        rowItems.forEachIndexed { colIdx, p ->
                            val idx = rowIdx * 2 + colIdx
                            AnimatedVisibility(
                                visible = visible,
                                enter = fadeIn(tween(340, delayMillis = idx * 75)) +
                                    scaleIn(
                                        initialScale = 0.78f,
                                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
                                    ),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.onGloballyPositioned { coords ->
                                        val pos = coords.positionInRoot()
                                        tileCenters[p.id] = Offset(
                                            pos.x + coords.size.width / 2f,
                                            pos.y + (baseSizePx / 2f),
                                        )
                                    },
                                ) {
                                    AvatarTile(
                                        avatar = p.avatar,
                                        colorIndex = p.colorIndex,
                                        name = p.name,
                                        size = baseSizeDp,
                                        onClick = { triggerNetflixLaunch(p) },
                                    )
                                    Text(
                                        p.name,
                                        color = palette.textHigh,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 10.dp),
                                    )
                                }
                            }
                        }

                        if (rowIdx == chunks.lastIndex && rowItems.size == 1 && profiles.size < 4) {
                            AddProfileTile(size = baseSizeDp, glassOpacity = glassOpacity) { picker = true }
                        }
                    }
                }
            }

            Spacer(Modifier.height(34.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (profiles.size < 4 && profiles.size % 2 == 0) {
                    GlassSurface(
                        modifier = Modifier
                            .height(46.dp)
                            .clickable { picker = true },
                        shape = CircleShape,
                        cornerRadius = 23.dp,
                        glassOpacity = glassOpacity,
                        backdrop = null,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Add, "Novo perfil", tint = palette.textHigh, modifier = Modifier.size(19.dp))
                            Text("Novo Perfil", color = palette.textHigh, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                GlassSurface(
                    modifier = Modifier
                        .height(46.dp)
                        .clickable(onClick = onManage),
                    shape = CircleShape,
                    cornerRadius = 23.dp,
                    glassOpacity = glassOpacity,
                    backdrop = null,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Settings, "Gerenciar", tint = palette.textHigh, modifier = Modifier.size(18.dp))
                        Text("Gerenciar Perfis", color = palette.textHigh, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Authentic Netflix Expand-to-Center Launch Overlay
        launchingProfile?.let { profile ->
            val infinite = rememberInfiniteTransition(label = "netflixLaunchFx")
            val pulseScale by infinite.animateFloat(
                initialValue = 1f,
                targetValue = 1.05f,
                animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
                label = "pulseVal",
            )
            val ringAngle by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
                label = "ringAngle",
            )

            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(palette.bg.copy(alpha = backdropFade.value * 0.96f)),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = backdropFade.value }
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    RedNetflix.copy(alpha = if (palette.isLight) 0.16f else 0.34f),
                                    Color.Transparent,
                                ),
                                center = Offset(rootWidthPx / 2f, rootHeightPx / 2f - 60f),
                                radius = rootWidthPx * 0.72f,
                            )
                        ),
                )

                Box(
                    Modifier
                        .offset {
                            IntOffset(
                                (animX.value - baseSizePx / 2f).roundToInt(),
                                (animY.value - baseSizePx / 2f).roundToInt(),
                            )
                        }
                        .size(baseSizeDp.dp)
                        .graphicsLayer {
                            val p = if (launchPhase == 1) pulseScale else 1f
                            scaleX = animScale.value * p
                            scaleY = animScale.value * p
                            alpha = animAlpha.value
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (launchPhase == 1) {
                        Canvas(Modifier.fillMaxSize().graphicsLayer { scaleX = 1.18f; scaleY = 1.18f }) {
                            drawArc(
                                color = RedNetflix.copy(alpha = 0.88f),
                                startAngle = ringAngle,
                                sweepAngle = 92f,
                                useCenter = false,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }
                    AvatarTile(
                        avatar = profile.avatar,
                        colorIndex = profile.colorIndex,
                        name = profile.name,
                        size = baseSizeDp,
                        borderWhite = launchPhase == 1,
                    )
                }

                AnimatedVisibility(
                    visible = launchPhase == 1,
                    enter = fadeIn(tween(260, delayMillis = 120)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 258.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            profile.name,
                            color = palette.textHigh,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(Modifier.height(14.dp))
                        CircularProgressIndicator(
                            color = RedNetflix,
                            trackColor = palette.divider,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
            }
        }
    }

    if (picker) {
        ModalBottomSheet(
            onDismissRequest = { picker = false },
            sheetState = rememberModalBottomSheetState(true),
            containerColor = palette.surface,
        ) {
            Text(
                "Escolha um avatar",
                color = palette.textHigh,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.height(500.dp).padding(horizontal = 18.dp),
            ) {
                items(AvatarCatalog.avatars, key = { it.order }) { avatar ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AvatarTile(avatar.assetUri, avatar.order % 4, avatar.name, size = 80) {
                            onNewAvatar(avatar.assetUri)
                            picker = false
                        }
                        Text(
                            avatar.name,
                            color = palette.textHigh,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddProfileTile(size: Int, glassOpacity: Int, onClick: () -> Unit) {
    val palette = LocalBrPlayPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GlassSurface(
            modifier = Modifier
                .size(size.dp)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape((size * 0.24f).dp),
            cornerRadius = (size * 0.24f).dp,
            glassOpacity = glassOpacity,
            backdrop = null,
        ) {
            Icon(Icons.Filled.Add, "Criar", tint = palette.textHigh, modifier = Modifier.size(42.dp))
        }
        Text(
            "Novo",
            color = palette.textMid,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}
