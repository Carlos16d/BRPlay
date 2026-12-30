package com.example.mynative.brplay.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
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
import com.example.mynative.brplay.ui.theme.BlueAccent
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

private val AppleBlue = Color(0xFF2997FF)

/**
 * Apple iOS 26 Liquid Glass surface using multi-layer translucent crystal fills,
 * curved Fresnel top specular sheen, and delicate optical edge rim highlights.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    glassOpacity: Int = 38,
    content: @Composable () -> Unit,
) {
    val ratio = (glassOpacity.coerceIn(0, 100)) / 100f
    val bodyAlpha = 0.08f + ratio * 0.62f
    val rimAlpha = 0.50f - ratio * 0.16f

    Box(
        modifier = modifier
            .shadow(
                elevation = 20.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.72f),
                spotColor = Color.Black.copy(alpha = 0.85f),
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f + ratio * 0.04f),
                        Color(0xFF5A6070).copy(alpha = bodyAlpha * 0.42f),
                        Color(0xFF16181E).copy(alpha = bodyAlpha * 0.76f),
                        Color(0xFF0A0B0F).copy(alpha = bodyAlpha * 0.88f),
                    )
                )
            )
            .border(
                width = 0.85.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = rimAlpha.coerceIn(0.25f, 0.72f)),
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.28f),
                    )
                ),
                shape = shape,
            ),
    ) {
        // Curved top specular highlight arc simulating blown crystal thickness
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.46f)
                .padding(horizontal = 2.dp, vertical = 1.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.05f),
                            Color.Transparent,
                        )
                    )
                )
        )
        content()
    }
}

/**
 * Separated iOS 26 Photos / App Store Liquid Glass Dock:
 * - Left frosted crystal capsule (Início, Novidades, Perfil) with sliding spring droplet pill
 * - Separate circular Search crystal orb on the right
 * - Smooth scroll-minimize compact state & drag-to-scrub tab switching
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
            dampingRatio = if (dragging) 0.9f else 0.66f,
            stiffness = if (dragging) 900f else 360f,
        ),
        label = "dockPillPos",
    )
    val lift by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "dockPillLift",
    )

    val capsuleHeight: Dp by animateDpAsState(
        targetValue = if (compact) 48.dp else 64.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "capsuleHeight",
    )
    val searchSize: Dp by animateDpAsState(
        targetValue = if (compact) 48.dp else 64.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "searchSize",
    )
    val horizontalPad: Dp by animateDpAsState(
        targetValue = if (compact) 42.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
        label = "dockHPad",
    )
    val hiddenOffsetY: Dp by animateDpAsState(
        targetValue = if (hidden) 110.dp else 0.dp,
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
            glassOpacity = glassOpacity,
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

                // Live optical radial refraction glow tracking the droplet lens
                if (!isSearchActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val cx = size.width * ((animatedPos + 0.5f) / mainTabs.size)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            AppleBlue.copy(alpha = 0.24f + lift * 0.22f),
                                            Color.White.copy(alpha = 0.06f),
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

                    // Sliding crystal droplet lens strictly BEHIND icons
                    Box(
                        modifier = Modifier
                            .offset(x = cellWidth * animatedPos)
                            .width(cellWidth)
                            .fillMaxHeight()
                            .padding(1.dp)
                            .graphicsLayer {
                                val sx = 1f + lift * 0.09f
                                val sy = 1f + lift * 0.12f
                                scaleX = sx
                                scaleY = sy
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.30f + lift * 0.12f),
                                        Color(0xFFB8DCFF).copy(alpha = 0.12f + lift * 0.08f),
                                        Color.White.copy(alpha = 0.14f),
                                    )
                                )
                            )
                            .border(
                                width = 0.8.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.72f),
                                        Color.White.copy(alpha = 0.18f),
                                        AppleBlue.copy(alpha = 0.32f + lift * 0.35f),
                                    )
                                ),
                                shape = CircleShape,
                            ),
                    )
                }

                // Crisp icons & labels strictly ABOVE the droplet lens
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hoveredIdx = animatedPos.roundToInt().coerceIn(0, mainTabs.lastIndex)
                    mainTabs.forEachIndexed { idx, tab ->
                        val focused = !isSearchActive && idx == hoveredIdx
                        val tint = if (focused) AppleBlue else Color.White.copy(alpha = 0.90f)
                        val iconScale by animateFloatAsState(
                            targetValue = if (focused) 1.09f else 1f,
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
                                            .size(23.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (focused) 1.6.dp else 0.7.dp,
                                                color = if (focused) AppleBlue else Color.White.copy(alpha = 0.5f),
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
            glassOpacity = glassOpacity,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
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
                    tint = if (isSearchActive) AppleBlue else Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.size(if (compact) 21.dp else 25.dp),
                )
            }
        }
    }
}

@Composable
fun Badge(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(5.dp))
            .background(color)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(text, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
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
            .width(138.dp)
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
                .border(0.6.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp)),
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
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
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
