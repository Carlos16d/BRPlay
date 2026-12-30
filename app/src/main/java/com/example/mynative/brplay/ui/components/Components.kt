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
 * Crystal-clear Liquid Glass surface matching glass.cndy.dev and liquidglass.shayxo.dev.
 * No muddy grey wash — low blur + real AGSL G2 bezel refraction + delicate Fresnel rim.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    cornerRadius: Dp = 34.dp,
    glassOpacity: Int = 26,
    blurDp: Dp = 5.5.dp,
    refractionDp: Dp = 20.dp,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val ratio = (glassOpacity.coerceIn(0, 100)) / 100f
    val hasLiveBackdrop = backdrop != null && backdrop.hasRecorded

    val bodyTint = if (hasLiveBackdrop) {
        if (palette.isLight) Color.White.copy(alpha = 0.14f + ratio * 0.24f)
        else palette.glassBaseTint.copy(alpha = 0.08f + ratio * 0.26f)
    } else {
        if (palette.isLight) Color.White.copy(alpha = 0.80f)
        else palette.card.copy(alpha = 0.72f + ratio * 0.20f)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (palette.isLight) 14.dp else 18.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (palette.isLight) 0.18f else 0.55f),
                spotColor = Color.Black.copy(alpha = if (palette.isLight) 0.22f else 0.72f),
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

        // Ultra-subtle crystal tint + G2 Fresnel rim highlight
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(bodyTint)
                .border(
                    width = 0.8.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.glassRimTop.copy(alpha = (0.55f - ratio * 0.12f).coerceIn(0.28f, 0.85f)),
                            Color.White.copy(alpha = if (palette.isLight) 0.35f else 0.10f),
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
 * Separated iOS 26 Liquid Glass Dock matching the exact generous proportions of glass.cndy.dev:
 * - Tall, crisp capsule (68dp normal, 52dp compact) with soft sliding droplet lens
 * - Separate circular Search crystal orb on the right
 * - Profile avatar face lives ONLY here (never duplicated on Home header!)
 */
@Composable
fun DockBar(
    active: DockTab,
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
    val mainTabs = remember { listOf(DockTab.Home, DockTab.News, DockTab.Profile) }
    val isSearchActive = active == DockTab.Search
    val activeIdx = mainTabs.indexOf(active).coerceAtLeast(0)

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(activeIdx.toFloat()) }

    val targetFraction = if (dragging) dragFraction else activeIdx.toFloat()
    val animatedPos by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = if (dragging) 0.90f else 0.66f,
            stiffness = if (dragging) 950f else 360f,
        ),
        label = "dockPillPos",
    )
    val lift by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 440f),
        label = "dockPillLift",
    )

    val capsuleHeight: Dp by animateDpAsState(
        targetValue = if (compact) 52.dp else 68.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "capsuleHeight",
    )
    val searchSize: Dp by animateDpAsState(
        targetValue = if (compact) 52.dp else 68.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "searchSize",
    )
    val horizontalPad: Dp by animateDpAsState(
        targetValue = if (compact) 46.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f),
        label = "dockHPad",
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
    val idleTint = if (palette.isLight) Color(0xFF1C1C22).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.92f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad)
            .graphicsLayer {
                translationY = hiddenOffsetY.toPx()
                alpha = hiddenAlpha
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(capsuleHeight),
            shape = CircleShape,
            cornerRadius = capsuleHeight / 2,
            glassOpacity = glassOpacity,
            blurDp = 5.5.dp,
            refractionDp = 22.dp,
            backdrop = backdrop,
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
                    .pointerInput(mainTabs) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                dragging = true
                                val frac = (offset.x / size.width.coerceAtLeast(1)) * mainTabs.size - 0.5f
                                dragFraction = frac.coerceIn(0f, (mainTabs.size - 1).toFloat())
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.coerceAtLeast(1)) * mainTabs.size - 0.5f
                                dragFraction = frac.coerceIn(0f, (mainTabs.size - 1).toFloat())
                            },
                            onDragEnd = {
                                val chosen = dragFraction.roundToInt().coerceIn(0, mainTabs.lastIndex)
                                dragging = false
                                onChange(mainTabs[chosen])
                            },
                            onDragCancel = { dragging = false },
                        )
                    },
            ) {
                val cellWidth = maxWidth / mainTabs.size

                if (!isSearchActive) {
                    // Subtle optical caustic glow under active lens
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val cx = size.width * ((animatedPos + 0.5f) / mainTabs.size)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            activeTint.copy(alpha = (if (palette.isLight) 0.14f else 0.18f) + lift * 0.18f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(cx, size.height * 0.5f),
                                        radius = size.height * 1.25f,
                                    ),
                                    center = Offset(cx, size.height * 0.5f),
                                    radius = size.height * 1.25f,
                                )
                            },
                    )

                    // Soft crystal droplet pill matching glass.cndy.dev (no ugly chunky rim!)
                    Box(
                        modifier = Modifier
                            .offset(x = cellWidth * animatedPos)
                            .width(cellWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = 1f + lift * 0.08f
                                scaleY = 1f + lift * 0.12f
                            }
                            .clip(CircleShape)
                            .background(
                                if (palette.isLight) {
                                    Color.Black.copy(alpha = 0.08f + lift * 0.05f)
                                } else {
                                    Color.White.copy(alpha = 0.17f + lift * 0.09f)
                                }
                            )
                            .border(
                                width = 0.65.dp,
                                color = if (palette.isLight) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.28f),
                                shape = CircleShape,
                            ),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hoveredIdx = animatedPos.roundToInt().coerceIn(0, mainTabs.lastIndex)
                    mainTabs.forEachIndexed { idx, tab ->
                        val focused = !isSearchActive && idx == hoveredIdx
                        val tint = if (focused) activeTint else idleTint
                        val iconScale by animateFloatAsState(
                            targetValue = if (focused) 1.09f else 1f,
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
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (focused) 2.dp else 1.dp,
                                                color = if (focused) activeTint else idleTint.copy(alpha = 0.45f),
                                                shape = CircleShape,
                                            ),
                                    )
                                } else {
                                    Icon(
                                        imageVector = icons[tab] ?: Icons.Filled.Search,
                                        contentDescription = tab.label,
                                        tint = tint,
                                        modifier = Modifier.size(24.dp),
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
                                    fontSize = 11.5.sp,
                                    fontWeight = if (focused) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Separate circular Search crystal orb matching glass.cndy.dev proportions
        val searchInteraction = remember { MutableInteractionSource() }
        val searchPressed by searchInteraction.collectIsPressedAsState()
        val searchScale by animateFloatAsState(
            targetValue = if (searchPressed) 0.88f else if (isSearchActive) 1.06f else 1f,
            animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f),
            label = "searchOrbScale",
        )

        GlassSurface(
            modifier = Modifier
                .size(searchSize)
                .graphicsLayer {
                    scaleX = searchScale
                    scaleY = searchScale
                }
                .clickable(
                    interactionSource = searchInteraction,
                    indication = null,
                ) { onChange(DockTab.Search) },
            shape = CircleShape,
            cornerRadius = searchSize / 2,
            glassOpacity = glassOpacity,
            blurDp = 5.5.dp,
            refractionDp = 22.dp,
            backdrop = backdrop,
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        if (isSearchActive) activeTint.copy(alpha = 0.18f) else Color.Transparent
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icons[DockTab.Search] ?: Icons.Filled.Search,
                    contentDescription = DockTab.Search.label,
                    tint = if (isSearchActive) activeTint else idleTint,
                    modifier = Modifier.size(if (compact) 22.dp else 26.dp),
                )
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
            .width(136.dp)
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
                    .height(54.dp)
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
