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
import com.example.mynative.brplay.ui.theme.SurfaceDark
import com.example.mynative.brplay.ui.theme.TextHigh
import com.example.mynative.brplay.ui.theme.TextMid
import kotlin.math.roundToInt

enum class DockTab(val label: String) {
    Home("Início"),
    News("Novidades"),
    Search("Buscar"),
    Profile("Perfil"),
}

private val AppleBlue = Color(0xFF0A84FF)
private val AppleSky = Color(0xFF5AC8FA)

/**
 * True iOS 26 Liquid Glass surface.
 * Uses live GPU backdrop blur + AGSL SDF lens refraction when [backdrop] is provided,
 * and gracefully falls back to crystal translucent layering otherwise.
 * Uses matchParentSize() for all decorative overlays so wrap-content pills hug cleanly!
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    cornerRadius: Dp = 32.dp,
    glassOpacity: Int = 38,
    blurDp: Dp = 20.dp,
    refractionDp: Dp = 14.dp,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val ratio = (glassOpacity.coerceIn(0, 100)) / 100f
    val hasLiveBackdrop = backdrop != null && backdrop.hasRecorded
    val tintAlpha = if (hasLiveBackdrop) {
        0.10f + ratio * 0.44f
    } else {
        0.22f + ratio * 0.42f
    }
    val rimTop = (0.58f - ratio * 0.16f).coerceIn(0.28f, 0.72f)
    val rimBottom = (0.30f - ratio * 0.08f).coerceIn(0.14f, 0.40f)

    Box(
        modifier = modifier
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.80f),
            )
            .clip(shape),
        contentAlignment = contentAlignment,
    ) {
        // 1) Real live GPU blurred + AGSL SDF refracted backdrop slice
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

        // 2) Tinted optical glass body + delicate curved specular sheen
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (hasLiveBackdrop) {
                            listOf(
                                Color.White.copy(alpha = 0.12f + (1f - ratio) * 0.06f),
                                Color(0xFF1C1E26).copy(alpha = tintAlpha * 0.78f),
                                Color(0xFF0C0D12).copy(alpha = tintAlpha * 0.92f),
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.17f),
                                Color(0xFF2B2E38).copy(alpha = tintAlpha * 0.70f),
                                Color(0xFF121318).copy(alpha = tintAlpha * 0.90f),
                            )
                        }
                    )
                )
                .border(
                    width = 0.85.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = rimTop),
                            Color.White.copy(alpha = 0.12f),
                            Color.White.copy(alpha = rimBottom),
                        )
                    ),
                    shape = shape,
                ),
        )

        // 3) Subtle upper blown-glass Fresnel sheen (matchParentSize keeps pills snug!)
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(1.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.20f),
                        0.38f to Color.White.copy(alpha = 0.04f),
                        0.55f to Color.Transparent,
                        1.0f to Color.Transparent,
                    )
                ),
        )

        // 4) Crisp foreground content centered by default
        content()
    }
}

/**
 * Separated iOS 26 Liquid Glass floating DockBar:
 * - Left frosted refractive capsule (Início, Novidades, Perfil) with sliding damped-spring lens
 * - Separate circular Search crystal orb on the right
 * - Scroll-minimize compact mode + smooth drag-to-scrub tab switching
 */
@Composable
fun DockBar(
    active: DockTab,
    onChange: (DockTab) -> Unit,
    icons: Map<DockTab, ImageVector>,
    glassOpacity: Int = 38,
    compact: Boolean = false,
    hidden: Boolean = false,
    avatar: String? = null,
    avatarColorIndex: Int = 0,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current,
    modifier: Modifier = Modifier,
) {
    val mainTabs = remember { listOf(DockTab.Home, DockTab.News, DockTab.Profile) }
    val isSearchActive = active == DockTab.Search
    val activeIdx = mainTabs.indexOf(active).coerceAtLeast(0)

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(activeIdx.toFloat()) }

    val targetFraction = if (dragging) dragFraction else activeIdx.toFloat()
    val animatedPos by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = if (dragging) 0.92f else 0.68f,
            stiffness = if (dragging) 950f else 380f,
        ),
        label = "dockPillPos",
    )
    val lift by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 440f),
        label = "dockPillLift",
    )

    val capsuleHeight: Dp by animateDpAsState(
        targetValue = if (compact) 46.dp else 62.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "capsuleHeight",
    )
    val searchSize: Dp by animateDpAsState(
        targetValue = if (compact) 46.dp else 62.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "searchSize",
    )
    val horizontalPad: Dp by animateDpAsState(
        targetValue = if (compact) 44.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f),
        label = "dockHPad",
    )
    val hiddenOffsetY: Dp by animateDpAsState(
        targetValue = if (hidden) 115.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f),
        label = "dockHideY",
    )
    val hiddenAlpha by animateFloatAsState(
        targetValue = if (hidden) 0f else 1f,
        animationSpec = tween(220),
        label = "dockHideAlpha",
    )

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
        // Left Liquid Glass main capsule
        GlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(capsuleHeight),
            shape = CircleShape,
            cornerRadius = capsuleHeight / 2,
            glassOpacity = glassOpacity,
            blurDp = 24.dp,
            refractionDp = 16.dp,
            backdrop = backdrop,
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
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
                    // Ambient optical caustic glow following the droplet pill
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val cx = size.width * ((animatedPos + 0.5f) / mainTabs.size)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            AppleSky.copy(alpha = 0.18f + lift * 0.22f),
                                            AppleBlue.copy(alpha = 0.08f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(cx, size.height * 0.5f),
                                        radius = size.height * 1.45f,
                                    ),
                                    center = Offset(cx, size.height * 0.5f),
                                    radius = size.height * 1.45f,
                                )
                            },
                    )

                    // Sliding Liquid Glass droplet lens behind icons
                    Box(
                        modifier = Modifier
                            .offset(x = cellWidth * animatedPos)
                            .width(cellWidth)
                            .fillMaxHeight()
                            .padding(1.dp)
                            .graphicsLayer {
                                scaleX = 1f + lift * 0.08f
                                scaleY = 1f + lift * 0.11f
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.28f + lift * 0.10f),
                                        Color.White.copy(alpha = 0.12f + lift * 0.06f),
                                        Color.White.copy(alpha = 0.16f),
                                    )
                                )
                            )
                            .border(
                                width = 0.85.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.72f),
                                        Color.White.copy(alpha = 0.22f),
                                        AppleSky.copy(alpha = 0.30f + lift * 0.35f),
                                    )
                                ),
                                shape = CircleShape,
                            ),
                    )
                }

                // Crisp foreground icons & labels
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hoveredIdx = animatedPos.roundToInt().coerceIn(0, mainTabs.lastIndex)
                    mainTabs.forEachIndexed { idx, tab ->
                        val focused = !isSearchActive && idx == hoveredIdx
                        val tint = if (focused) Color(0xFF4BA3FF) else Color.White.copy(alpha = 0.90f)
                        val iconScale by animateFloatAsState(
                            targetValue = if (focused) 1.08f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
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
                                    (avatar.startsWith("http") || avatar.startsWith("file:///android_asset/"))
                                ) {
                                    AsyncImage(
                                        model = avatar,
                                        contentDescription = tab.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (focused) 1.6.dp else 0.7.dp,
                                                color = if (focused) Color(0xFF4BA3FF) else Color.White.copy(alpha = 0.5f),
                                                shape = CircleShape,
                                            ),
                                    )
                                } else {
                                    Icon(
                                        imageVector = icons[tab] ?: Icons.Filled.Search,
                                        contentDescription = tab.label,
                                        tint = tint,
                                        modifier = Modifier.size(21.dp),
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
                                    fontSize = 11.sp,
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

        // Separate circular iOS 26 Liquid Glass Search sphere
        val searchInteraction = remember { MutableInteractionSource() }
        val searchPressed by searchInteraction.collectIsPressedAsState()
        val searchScale by animateFloatAsState(
            targetValue = if (searchPressed) 0.88f else if (isSearchActive) 1.05f else 1f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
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
            blurDp = 24.dp,
            refractionDp = 16.dp,
            backdrop = backdrop,
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        if (isSearchActive) {
                            Brush.radialGradient(
                                colors = listOf(
                                    AppleBlue.copy(alpha = 0.34f),
                                    Color.Transparent,
                                )
                            )
                        } else {
                            Brush.radialGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icons[DockTab.Search] ?: Icons.Filled.Search,
                    contentDescription = DockTab.Search.label,
                    tint = if (isSearchActive) Color(0xFF4BA3FF) else Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.size(if (compact) 20.dp else 24.dp),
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
                .background(SurfaceDark)
                .border(0.7.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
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
                    Text(movie.title.take(18), color = TextMid, fontSize = 12.sp)
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))
                        )
                    ),
            )
            Row(
                Modifier.align(Alignment.BottomStart).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (movie.resolution.isNotBlank()) Badge(movie.resolution.uppercase(), Color(0xFF1B81E6))
                if (movie.isDubbed) Badge("DUB", Color(0xFFE67E22))
                if (movie.isSubtitled) Badge("LEG", Color(0xFF8E44AD))
                if (movie.isNew) Badge("NOVO", Color(0xFFE50914))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            movie.title,
            color = TextHigh,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, onMore: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = TextHigh, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        if (onMore != null) {
            Text(
                "›",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 24.sp,
                modifier = Modifier.clickable(onClick = onMore),
            )
        }
    }
}
