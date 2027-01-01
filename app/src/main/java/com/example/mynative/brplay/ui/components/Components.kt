package com.example.mynative.brplay.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mynative.brplay.data.Movie
import com.example.mynative.brplay.data.ThemeMode
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import kotlin.math.roundToInt

fun logoPositionAlignment(pos: String): Alignment = when (pos) {
    "top_left" -> Alignment.TopStart
    "top_center" -> Alignment.TopCenter
    "center" -> Alignment.Center
    "bottom_left" -> Alignment.BottomStart
    else -> Alignment.BottomCenter
}

enum class DockTab(val label: String) {
    Home("Início"),
    News("Novidades"),
    Search("Busca"),
    Profile("Perfil"),
}

/**
 * Crystal-clear Liquid Glass surface modeled directly after:
 * CNDY1390/liquid-glass-surfaces (glass.cndy.dev).
 * Uses ONE optical AGSL refraction pass with minimal surface tint so underlying
 * posters bend crisply through the glass instead of turning flat gray.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    cornerRadius: Dp = 31.5.dp,
    glassOpacity: Int = 26,
    blurDp: Dp = 3.5.dp,
    refractionDp: Dp = 26.dp,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val ratio = (glassOpacity.coerceIn(0, 100)) / 100f
    val hasLiveBackdrop = backdrop != null && backdrop.hasRecorded

    Box(
        modifier = modifier
            .shadow(
                elevation = if (palette.isLight) 16.dp else 22.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (palette.isLight) 0.18f else 0.62f),
                spotColor = Color.Black.copy(alpha = if (palette.isLight) 0.24f else 0.80f),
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
        } else {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        if (palette.isLight) Color.White.copy(alpha = 0.88f)
                        else Color(0xFF1C1C1E).copy(alpha = 0.82f + ratio * 0.14f)
                    )
            )
        }

        // Ultra-subtle optical surface gloss & crisp Fresnel rim (NO heavy muddy fill!)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (palette.isLight) 0.22f else 0.11f),
                        0.32f to Color.White.copy(alpha = if (palette.isLight) 0.06f else 0.02f),
                        1.0f to Color.Transparent,
                    )
                )
                .border(
                    width = 0.85.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (palette.isLight) 0.90f else 0.42f),
                            Color.White.copy(alpha = if (palette.isLight) 0.24f else 0.08f),
                            Color.White.copy(alpha = if (palette.isLight) 0.50f else 0.22f),
                        )
                    ),
                    shape = shape,
                ),
        )

        content()
    }
}

/**
 * Floating Liquid Glass Dock modeled directly after:
 * CNDY1390/liquid-glass-surfaces (glass.cndy.dev / Kyant0 AndroidLiquidGlass):
 * - Bar height: 64.dp (compact: 56.dp), inner capsule: 56.dp, barPadding: 4.dp
 * - Droplet lens swells vertically to 78/56 (1.39x) when pressed/dragged!
 * - Subtle magnetic bar shift (max 4.dp) + bar breath grow during drag
 * - Real-time optical refraction (blur 8.dp, refraction 24.dp, saturation 1.5)
 * - Exact spring tuning: position (1000, 1.0), scaleX (250, 0.6), scaleY (250, 0.7)
 * - Crisp iOS active blue rgb(0,145,255) / Netflix square avatar
 */
@Composable
fun DockBar(
    active: DockTab,
    searchOpen: Boolean = false,
    onChange: (DockTab) -> Unit,
    icons: Map<DockTab, ImageVector> = emptyMap(),
    glassOpacity: Int = 26,
    compact: Boolean = false,
    hidden: Boolean = false,
    avatar: String? = null,
    avatarColorIndex: Int = 0,
    hideProfileAvatar: Boolean = false,
    onProfileAvatarPositioned: (Offset, Float) -> Unit = { _, _ -> },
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
            dampingRatio = if (dragging) 0.96f else 0.84f,
            stiffness = if (dragging) 1000f else 560f,
        ),
        label = "cndyPillPos",
    )
    val lift by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(
            dampingRatio = if (dragging) 0.70f else 0.78f,
            stiffness = if (dragging) 380f else 320f,
        ),
        label = "cndyPillLift",
    )

    // Exact CNDY1390 glass.min.js specs: innerBarHeight 56dp, barPadding 4dp -> outer 64dp
    val barHeight: Dp by animateDpAsState(
        targetValue = if (compact) 54.dp else 64.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
        label = "cndyBarHeight",
    )
    val barMaxWidth: Dp by animateDpAsState(
        targetValue = if (compact) 292.dp else 356.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
        label = "cndyBarWidth",
    )
    val hiddenOffsetY: Dp by animateDpAsState(
        targetValue = if (hidden) 120.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 350f),
        label = "cndyDockHideY",
    )
    val hiddenAlpha by animateFloatAsState(
        targetValue = if (hidden) 0f else 1f,
        animationSpec = tween(220),
        label = "cndyDockHideAlpha",
    )

    val iconSize: Dp by animateDpAsState(
        targetValue = if (compact) 22.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 400f),
        label = "cndyIconSize",
    )

    val barBackdrop = rememberLiquidBackdropState()

    // Exact glass.cndy.dev transparency (ultra-clear so underlying posters shine vividly!)
    val glassBaseTint = when (palette.mode) {
        ThemeMode.MIDNIGHT -> Color(0xFF0E1420)
        ThemeMode.BLACK -> Color(0xFF121212)
        ThemeMode.LIGHT -> Color(0xFFFAFAFA)
    }
    val glassTintAlpha = if (palette.isLight) 0.16f else 0.14f
    val rimColorTop = Color.White.copy(alpha = if (palette.isLight) 0.85f else 0.62f)
    val rimColorMid = Color.White.copy(alpha = if (palette.isLight) 0.24f else 0.16f)
    val rimColorBottom = Color.White.copy(alpha = if (palette.isLight) 0.56f else 0.36f)

    val activeColor = when (palette.mode) {
        ThemeMode.MIDNIGHT -> Color(0xFFFFA056)
        ThemeMode.BLACK -> Color.White
        ThemeMode.LIGHT -> Color(0xFF141416)
    }
    val inactiveColor = when (palette.mode) {
        ThemeMode.MIDNIGHT -> Color.White.copy(alpha = 0.86f)
        ThemeMode.BLACK -> Color.White.copy(alpha = 0.72f)
        ThemeMode.LIGHT -> Color(0xFF141416).copy(alpha = 0.62f)
    }
    // Rest pill: raised translucent dome; fades crystal-clear when the droplet swells on drag
    val restPillAlpha = (if (palette.isLight) 0.10f else 0.13f) * (1f - lift)
    val selectedPillBg = if (palette.isLight) {
        Color.Black.copy(alpha = restPillAlpha)
    } else {
        Color.White.copy(alpha = restPillAlpha)
    }

    // Velocity-proportional droplet squash & stretch
    val delta = (animatedPos - targetFraction).coerceIn(-1f, 1f)
    val moveAbs = kotlin.math.abs(delta)
    val stretchX = (moveAbs * 0.20f).coerceIn(0f, 0.20f)
    val squashY = (moveAbs * 0.08f).coerceIn(0f, 0.08f)
    val normalizedPos = ((animatedPos / (allTabs.size - 1).coerceAtLeast(1)) - 0.5f) * 2f
    val barShiftX = (normalizedPos * 3.5f * lift).dp
    val barScaleBoost = 1f + lift * 0.015f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = hiddenOffsetY.toPx()
                alpha = hiddenAlpha
                clip = false
            },
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth(if (compact) 0.76f else 0.90f)
                .widthIn(max = barMaxWidth)
                .height(barHeight)
                .offset(x = barShiftX)
                .graphicsLayer {
                    scaleX = barScaleBoost
                    scaleY = barScaleBoost
                    clip = false
                }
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
            contentAlignment = Alignment.Center,
        ) {
            val innerTrackWidth = maxWidth - 8.dp
            val cellWidth = innerTrackWidth / allTabs.size
            // Dramatic glass.cndy.dev droplet expansion ABOVE & BELOW the bar edges on drag!
            val dropletScaleX = 1f + lift * 0.24f + stretchX
            val dropletScaleY = 1f + lift * 0.46f - squashY

            // LAYER A (recorded into barBackdrop so the droplet bends ACTUAL icons, labels & rim!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = if (palette.isLight) 14.dp else 22.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (palette.isLight) 0.12f else 0.36f),
                        spotColor = Color.Black.copy(alpha = if (palette.isLight) 0.18f else 0.52f),
                    )
                    .liquidBackdropSource(barBackdrop),
                contentAlignment = Alignment.Center,
            ) {
                // Ultra-clear refracting bar background glass
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                ) {
                    if (backdrop != null && backdrop.hasRecorded) {
                        LiquidBackdropSlice(
                            backdrop = backdrop,
                            shape = CircleShape,
                            cornerRadius = barHeight / 2,
                            glassOpacity = glassOpacity.coerceIn(8, 36),
                            blurDp = 3.8.dp,
                            refractionDp = 26.dp,
                            dispersionDp = 3.0.dp,
                            highlight = 0.62f,
                            tintOverride = glassBaseTint,
                            tintAlphaOverride = glassTintAlpha,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(glassBaseTint.copy(alpha = if (palette.isLight) 0.66f else 0.52f)),
                        )
                    }
                    // Subtle glossy 45° specular glass rim
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .border(
                                width = 0.75.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(rimColorTop, rimColorMid, rimColorBottom),
                                ),
                                shape = CircleShape,
                            ),
                    )
                }

                // Rest pill + Icons & Labels
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                ) {
                    // Subtle raised dome pill at rest (glass.cndy.dev 4104922)
                    Box(
                        modifier = Modifier
                            .offset(x = cellWidth * animatedPos)
                            .width(cellWidth)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(selectedPillBg)
                            .border(
                                width = 0.6.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = (if (palette.isLight) 0.55f else 0.32f) * (1f - lift)),
                                        Color.White.copy(alpha = 0.04f),
                                        Color.White.copy(alpha = (if (palette.isLight) 0.25f else 0.16f) * (1f - lift)),
                                    ),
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
                            val iconColor = if (focused) activeColor else inactiveColor
                            val interaction = remember { MutableInteractionSource() }
                            val pressed by interaction.collectIsPressedAsState()
                            val itemScale by animateFloatAsState(
                                targetValue = when {
                                    pressed -> 0.90f
                                    focused -> 1.05f + lift * 0.06f
                                    else -> 1f
                                },
                                animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
                                label = "cndyIconScale_$idx",
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                    ) { onChange(tab) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = itemScale
                                        scaleY = itemScale
                                    },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 3.dp, Alignment.CenterVertically),
                                ) {
                                    when (tab) {
                                        DockTab.Home -> HomeGlyph(
                                            active = focused,
                                            color = iconColor,
                                            modifier = Modifier.size(iconSize),
                                        )
                                        DockTab.News -> LibraryGlyph(
                                            active = focused,
                                            color = iconColor,
                                            modifier = Modifier.size(iconSize),
                                        )
                                        DockTab.Search -> SearchGlyph(
                                            active = focused,
                                            color = iconColor,
                                            modifier = Modifier.size(iconSize),
                                        )
                                        DockTab.Profile -> Box(
                                            modifier = Modifier
                                                .onGloballyPositioned { coords ->
                                                    val p = coords.positionInRoot()
                                                    val s = coords.size.width.toFloat().coerceAtLeast(1f)
                                                    onProfileAvatarPositioned(p, s)
                                                }
                                                .graphicsLayer {
                                                    alpha = if (hideProfileAvatar) 0f else 1f
                                                },
                                        ) {
                                            if (!avatar.isNullOrBlank()) {
                                                SquareAvatarIcon(
                                                    avatar = avatar,
                                                    active = focused,
                                                    borderColor = if (focused) activeColor else Color.White.copy(alpha = 0.42f),
                                                    size = if (compact) 23.dp else 25.dp,
                                                )
                                            } else {
                                                ProfileGlyph(
                                                    color = iconColor,
                                                    modifier = Modifier.size(iconSize),
                                                )
                                            }
                                        }
                                    }
                                    if (!compact) {
                                        Text(
                                            text = tab.label,
                                            color = iconColor,
                                            fontSize = 11.sp,
                                            fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
                                            letterSpacing = 0.1.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // LAYER B (SIBLING outside bar clip — zero recursion!):
            // Crystal-clear 3D water droplet magnifying & refracting the ACTUAL icons, labels & bar edges
            // with vivid rainbow RGB fringes exactly like glass.cndy.dev (screenshots 4104923 & 4104924)!
            if (lift > 0.02f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = 4.dp)
                        .offset(x = cellWidth * animatedPos)
                        .width(cellWidth)
                        .height(barHeight - 8.dp)
                        .graphicsLayer {
                            scaleX = dropletScaleX
                            scaleY = dropletScaleY
                            alpha = (lift * 1.15f).coerceIn(0f, 1f)
                            clip = false
                        }
                        .shadow(
                            elevation = 16.dp * lift,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.22f),
                            spotColor = Color.Black.copy(alpha = 0.34f),
                        )
                        .clip(CircleShape),
                ) {
                    if (barBackdrop.hasRecorded) {
                        LiquidBackdropSlice(
                            backdrop = barBackdrop,
                            shape = CircleShape,
                            cornerRadius = (barHeight - 8.dp) / 2,
                            glassOpacity = 4,
                            blurDp = 0.4.dp,
                            refractionDp = 28.dp,
                            dispersionDp = 8.5.dp,
                            highlight = 1.0f,
                            tintOverride = Color.White,
                            tintAlphaOverride = 0.02f,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    // Bright crisp glass meniscus rim (amber left / pure white top / cyan right)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .border(
                                width = 1.15.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFFD08A).copy(alpha = 0.72f),
                                        Color.White.copy(alpha = 0.88f),
                                        Color(0xFF8BE0FF).copy(alpha = 0.68f),
                                    ),
                                ),
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }
}

// Exact 24x24 evenodd SVG paths from liquid-glass-brplay-preview.html & BRPlay_LiquidGlass (3).html
private const val HOME_PATH_SVG =
    "M11.2 3.4a1.2 1.2 0 0 1 1.6 0l8.2 7.6a1 1 0 0 1-1.4 1.5l-.8-.7v7.1a1.8 1.8 0 0 1-1.8 1.8h-3.2v-5.1h-3.6v5.1H7a1.8 1.8 0 0 1-1.8-1.8v-7.1l-.8.7A1 1 0 1 1 3 11z"
private const val NEWS_GRID_PATH_SVG =
    "M3 5.5A2.5 2.5 0 0 1 5.5 3h3A2.5 2.5 0 0 1 11 5.5v3A2.5 2.5 0 0 1 8.5 11h-3A2.5 2.5 0 0 1 3 8.5zm10 0A2.5 2.5 0 0 1 15.5 3h3A2.5 2.5 0 0 1 21 5.5v3a2.5 2.5 0 0 1-2.5 2.5h-3A2.5 2.5 0 0 1 13 8.5zM3 15.5A2.5 2.5 0 0 1 5.5 13h3a2.5 2.5 0 0 1 2.5 2.5v3A2.5 2.5 0 0 1 8.5 21h-3A2.5 2.5 0 0 1 3 18.5zm10 0a2.5 2.5 0 0 1 2.5-2.5h3a2.5 2.5 0 0 1 2.5 2.5v3a2.5 2.5 0 0 1-2.5 2.5h-3a2.5 2.5 0 0 1-2.5-2.5z"
private const val SEARCH_PATH_SVG =
    "M10.4 3a7.4 7.4 0 1 0 4.7 13.1l4.2 4.2a1 1 0 0 0 1.4-1.4l-4.2-4.2A7.4 7.4 0 0 0 10.4 3m0 2a5.4 5.4 0 1 1 0 10.8 5.4 5.4 0 0 1 0-10.8"
private const val PROFILE_PATH_SVG =
    "M12 12a4.2 4.2 0 1 0 0-8.4 4.2 4.2 0 0 0 0 8.4m0 2c-4.5 0-8 2.3-8 5.1V21h16v-1.9c0-2.8-3.5-5.1-8-5.1"

@Composable
private fun SvgEvenOddGlyph(
    pathData: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val path = remember(pathData) {
        PathParser().parsePathString(pathData).toPath().apply {
            fillType = PathFillType.EvenOdd
        }
    }
    Canvas(modifier = modifier) {
        scale(
            scaleX = size.width / 24f,
            scaleY = size.height / 24f,
            pivot = Offset.Zero,
        ) {
            drawPath(path = path, color = color)
        }
    }
}

@Composable
private fun HomeGlyph(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    SvgEvenOddGlyph(pathData = HOME_PATH_SVG, color = color, modifier = modifier)
}

@Composable
private fun LibraryGlyph(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    SvgEvenOddGlyph(pathData = NEWS_GRID_PATH_SVG, color = color, modifier = modifier)
}

@Composable
private fun SearchGlyph(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    SvgEvenOddGlyph(pathData = SEARCH_PATH_SVG, color = color, modifier = modifier)
}

@Composable
private fun ProfileGlyph(color: Color, modifier: Modifier = Modifier) {
    SvgEvenOddGlyph(pathData = PROFILE_PATH_SVG, color = color, modifier = modifier)
}

/**
 * Exact Square-Rounded Avatar from teste_interface_fa656085.html:
 * `border-radius: 8px`, `2px` border matching active/inactive color, subtle white glow when active.
 */
@Composable
private fun SquareAvatarIcon(
    avatar: String?,
    active: Boolean,
    borderColor: Color,
    size: Dp,
) {
    val outerShape = RoundedCornerShape(8.dp)
    val innerShape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .size(size)
            .then(
                if (active) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = outerShape,
                        ambientColor = Color.White.copy(alpha = 0.55f),
                        spotColor = Color.White.copy(alpha = 0.65f),
                    )
                } else {
                    Modifier
                }
            )
            .border(width = 2.dp, color = borderColor, shape = outerShape)
            .padding(2.dp)
            .clip(innerShape)
            .background(Color(0xFF2C2C2E)),
        contentAlignment = Alignment.Center,
    ) {
        if (!avatar.isNullOrBlank() &&
            (avatar.startsWith("http") || avatar.startsWith("file:///android_asset/") || avatar.endsWith(".webp") || avatar.endsWith(".png") || avatar.endsWith(".jpg"))
        ) {
            AsyncImage(
                model = avatar,
                contentDescription = "Perfil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(avatar?.takeIf { it.isNotBlank() } ?: "👤", fontSize = 16.sp)
        }
    }
}

@Composable
fun Badge(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.56f))
            .border(0.75.dp, color.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (color == Color.White || color.alpha < 0.5f) Color.White else color.copy(alpha = 1f).let {
                Color(
                    red = (it.red * 0.45f + 0.55f).coerceAtMost(1f),
                    green = (it.green * 0.45f + 0.55f).coerceAtMost(1f),
                    blue = (it.blue * 0.45f + 0.55f).coerceAtMost(1f),
                    alpha = 1f,
                )
            },
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.35.sp,
        )
    }
}

@Composable
fun MovieCard(movie: Movie, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalBrPlayPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 460f),
        label = "cardScale",
    )

    Box(
        modifier
            .width(142.dp)
            .aspectRatio(0.667f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (palette.isLight) 8.dp else 12.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color.Black.copy(alpha = 0.28f),
                spotColor = Color.Black.copy(alpha = 0.52f),
            )
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (palette.isLight) 0.55f else 0.22f),
                        Color.White.copy(alpha = if (palette.isLight) 0.12f else 0.05f),
                    )
                ),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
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
                Text(movie.title.take(22), color = palette.textMid, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(62.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f))
                    )
                ),
        )
        if (movie.isNew) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFE50914))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text("NOVO", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.4.sp)
            }
        }
        Row(
            Modifier.align(Alignment.BottomStart).padding(7.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (movie.resolution.isNotBlank()) Badge(movie.resolution.uppercase(), Color(0xFF64D2FF))
            if (movie.isDubbed) {
                Badge("PT-BR", Color(0xFF30D158))
            } else if (movie.isSubtitled) {
                Badge("LEG", Color(0xFFBF5AF2))
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, onMore: (() -> Unit)? = null) {
    val palette = LocalBrPlayPalette.current
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = palette.textHigh, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        if (onMore != null) {
            Text(
                "›",
                color = palette.textLow,
                fontSize = 26.sp,
                modifier = Modifier.clickable(onClick = onMore),
            )
        }
    }
}
