package com.example.mynative.brplay.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import kotlin.math.roundToInt

enum class DockTab(val label: String) {
    Home("Início"),
    News("Novidades"),
    Search("Buscar"),
    Profile("Perfil"),
}

/**
 * Crystal-clear Liquid Glass surface matching CNDY1390/liquid-glass-surfaces (glass.cndy.dev).
 * Low blur + strong G2 edge refraction + crisp specular Fresnel rim + delicate shadow depth.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    cornerRadius: Dp = 32.dp,
    glassOpacity: Int = 26,
    blurDp: Dp = 6.dp,
    refractionDp: Dp = 24.dp,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val ratio = (glassOpacity.coerceIn(0, 100)) / 100f
    val hasLiveBackdrop = backdrop != null && backdrop.hasRecorded

    val bodyTint = if (hasLiveBackdrop) {
        if (palette.isLight) Color.White.copy(alpha = 0.22f + ratio * 0.24f)
        else palette.glassBaseTint.copy(alpha = 0.12f + ratio * 0.24f)
    } else {
        if (palette.isLight) Color.White.copy(alpha = 0.86f)
        else palette.card.copy(alpha = 0.78f + ratio * 0.18f)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (palette.isLight) 16.dp else 20.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (palette.isLight) 0.18f else 0.58f),
                spotColor = Color.Black.copy(alpha = if (palette.isLight) 0.24f else 0.75f),
            )
            .clip(shape),
        contentAlignment = contentAlignment,
    ) {
        if (hasLiveBackdrop) {
            LiquidBackdropSlice(
                backdrop = backdrop,
                shape = shape,
                cornerRadius = cornerRadius,
                glassOpacity = glassOpacity,
                blurDp = blurDp,
                refractionDp = refractionDp,
                modifier = Modifier.matchParentSize(),
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (palette.isLight) 0.24f else 0.14f),
                        0.45f to bodyTint,
                        1.0f to bodyTint,
                    )
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.glassRimTop.copy(alpha = if (palette.isLight) 0.95f else 0.68f),
                            Color.White.copy(alpha = if (palette.isLight) 0.40f else 0.12f),
                            palette.glassRimBottom,
                        )
                    ),
                    shape = shape,
                ),
        )

        content()
    }
}

/**
 * SINGLE unified iOS 26 Liquid Glass Tab Bar matching CNDY1390/liquid-glass-surfaces (glass.cndy.dev):
 * - ONE clean capsule containing all 4 tabs close together: Início · Novidades · Buscar · Perfil
 * - NO separate floating search button!
 * - Interactive lift-on-press + spring-physics sliding glass lens with caustic glow
 * - Profile avatar face lives ONLY here!
 */
@Composable
fun DockBar(
    active: DockTab,
    searchOpen: Boolean = false,
    onChange: (DockTab) -> Unit,
    icons: Map<DockTab, ImageVector>,
    glassOpacity: Int = 26,
    compact: Boolean = false,
    hidden: Boolean = false,
    avatar: String? = null,
    avatarColorIndex: Int = 0,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBrPlayPalette.current
    val allTabs = remember { listOf(DockTab.Home, DockTab.News, DockTab.Search, DockTab.Profile) }
    val visualActive = if (searchOpen) DockTab.Search else active
    val activeIdx = allTabs.indexOf(visualActive).coerceAtLeast(0)

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(activeIdx.toFloat()) }

    val targetFraction = if (dragging) dragFraction else activeIdx.toFloat()
    val animatedPos by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = if (dragging) 0.92f else 0.64f,
            stiffness = if (dragging) 980f else 380f,
        ),
        label = "dockPillPos",
    )
    val lift by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 460f),
        label = "dockPillLift",
    )

    val capsuleHeight: Dp by animateDpAsState(
        targetValue = if (compact) 52.dp else 64.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "capsuleHeight",
    )
    val maxBarWidth: Dp by animateDpAsState(
        targetValue = if (compact) 254.dp else 318.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "capsuleMaxWidth",
    )
    val hiddenOffsetY: Dp by animateDpAsState(
        targetValue = if (hidden) 120.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f),
        label = "dockHideY",
    )
    val hiddenAlpha by animateFloatAsState(
        targetValue = if (hidden) 0f else 1f,
        animationSpec = tween(220),
        label = "dockHideAlpha",
    )

    val activeTint = palette.accent
    val idleTint = if (palette.isLight) Color(0xFF1C1C22).copy(alpha = 0.84f) else Color.White.copy(alpha = 0.92f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = hiddenOffsetY.toPx()
                alpha = hiddenAlpha
            },
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            modifier = Modifier
                .widthIn(max = maxBarWidth)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(capsuleHeight),
            shape = CircleShape,
            cornerRadius = capsuleHeight / 2,
            glassOpacity = glassOpacity,
            blurDp = 6.dp,
            refractionDp = 24.dp,
            backdrop = backdrop,
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .pointerInput(allTabs) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                dragging = true
                                val frac = (offset.x / size.width.coerceAtLeast(1)) * allTabs.size - 0.5f
                                dragFraction = frac.coerceIn(0f, (allTabs.size - 1).toFloat())
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.coerceAtLeast(1)) * allTabs.size - 0.5f
                                dragFraction = frac.coerceIn(0f, (allTabs.size - 1).toFloat())
                            },
                            onDragEnd = {
                                val chosen = dragFraction.roundToInt().coerceIn(0, allTabs.lastIndex)
                                dragging = false
                                onChange(allTabs[chosen])
                            },
                            onDragCancel = { dragging = false },
                        )
                    },
            ) {
                val cellWidth = maxWidth / allTabs.size

                // Subtle optical caustic glow beneath the sliding lens
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val cx = size.width * ((animatedPos + 0.5f) / allTabs.size)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        activeTint.copy(alpha = (if (palette.isLight) 0.14f else 0.20f) + lift * 0.20f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(cx, size.height * 0.5f),
                                    radius = size.height * 1.15f,
                                ),
                                center = Offset(cx, size.height * 0.5f),
                                radius = size.height * 1.15f,
                            )
                        },
                )

                // CNDY1390-style lift-on-press liquid lens droplet
                Box(
                    modifier = Modifier
                        .offset(x = cellWidth * animatedPos)
                        .width(cellWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = 1f + lift * 0.09f
                            scaleY = 1f + lift * 0.14f
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                if (palette.isLight) {
                                    listOf(
                                        Color.White.copy(alpha = 0.72f + lift * 0.18f),
                                        Color.Black.copy(alpha = 0.05f + lift * 0.05f),
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.26f + lift * 0.12f),
                                        Color.White.copy(alpha = 0.11f + lift * 0.06f),
                                    )
                                }
                            )
                        )
                        .border(
                            width = 0.75.dp,
                            brush = Brush.verticalGradient(
                                if (palette.isLight) {
                                    listOf(Color.White.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.08f))
                                } else {
                                    listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.12f))
                                }
                            ),
                            shape = CircleShape,
                        ),
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hoveredIdx = animatedPos.roundToInt().coerceIn(0, allTabs.lastIndex)
                    allTabs.forEachIndexed { idx, tab ->
                        val focused = idx == hoveredIdx
                        val tint = if (focused) activeTint else idleTint
                        val iconScale by animateFloatAsState(
                            targetValue = if (focused) 1.09f + lift * 0.08f else 1f,
                            animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f),
                            label = "iconScale_$idx",
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onChange(tab) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (tab == DockTab.Profile && !avatar.isNullOrBlank() &&
                                    (avatar.startsWith("http") || avatar.startsWith("file:///android_asset/") || avatar.endsWith(".webp"))
                                ) {
                                    AsyncImage(
                                        model = avatar,
                                        contentDescription = tab.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (focused) 2.dp else 1.dp,
                                                color = if (focused) activeTint else idleTint.copy(alpha = 0.48f),
                                                shape = CircleShape,
                                            ),
                                    )
                                } else {
                                    Icon(
                                        imageVector = icons[tab] ?: Icons.Filled.Search,
                                        contentDescription = tab.label,
                                        tint = tint,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            AnimatedVisibility(
                                visible = !compact,
                                enter = fadeIn(tween(180)) + expandVertically(),
                                exit = fadeOut(tween(120)) + shrinkVertically(),
                            ) {
                                Text(
                                    text = tab.label,
                                    color = tint,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (focused) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 1.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Badge(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MovieCard(movie: Movie, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalBrPlayPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 460f),
        label = "cardScale",
    )

    Column(
        modifier
            .width(134.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.667f)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.card)
                .border(0.7.dp, palette.divider, RoundedCornerShape(14.dp)),
        ) {
            if (movie.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = movie.imageUrl,
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(movie.title.take(18), color = palette.textMid, fontSize = 12.sp)
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                        )
                    ),
            )
            Row(
                Modifier.align(Alignment.BottomStart).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (movie.resolution.isNotBlank()) Badge(movie.resolution.uppercase(), palette.accent)
                if (movie.isDubbed) Badge("DUB", Color(0xFFE67E22))
                if (movie.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                if (movie.isNew) Badge("NOVO", Color(0xFFE50914))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            movie.title,
            color = palette.textHigh,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, onMore: (() -> Unit)? = null) {
    val palette = LocalBrPlayPalette.current
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = palette.textHigh, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        if (onMore != null) {
            Text(
                "›",
                color = palette.textLow,
                fontSize = 24.sp,
                modifier = Modifier.clickable(onClick = onMore),
            )
        }
    }
}
