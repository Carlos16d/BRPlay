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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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

    // Exact specs from liquid-glass-brplay-preview.html & BRPlay_LiquidGlass (3).html
    val barHeight: Dp by animateDpAsState(
        targetValue = if (compact) 58.dp else 72.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
        label = "cndyBarHeight",
    )
    val barMaxWidth: Dp by animateDpAsState(
        targetValue = if (compact) 300.dp else 360.dp,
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
        targetValue = if (compact) 22.dp else 25.dp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 400f),
        label = "cndyIconSize",
    )

    // Exact HTML theme palette:
    // - MIDNIGHT (blue): bar rgba(20,34,66,0.50), rim rgba(255,255,255,0.44), active #FFA056, pill rgba(255,255,255,0.18)
    // - BLACK: bar rgba(34,34,38,0.58), rim rgba(255,255,255,0.34), active #FFFFFF, pill rgba(255,255,255,0.20)
    // - LIGHT: bar rgba(255,255,255,0.62), rim rgba(255,255,255,0.85), active #15171C, pill rgba(25,30,40,0.12)
    val barTint = when (palette.mode) {
        ThemeMode.MIDNIGHT -> Color(0xFF142242).copy(alpha = 0.50f)
        ThemeMode.BLACK -> Color(0xFF222226).copy(alpha = 0.58f)
        ThemeMode.LIGHT -> Color.White.copy(alpha = 0.62f)
    }
    val rimTopColor = when (palette.mode) {
        ThemeMode.MIDNIGHT -> Color.White.copy(alpha = 0.52f)
        ThemeMode.BLACK -> Color.White.copy(alpha = 0.42f)
        ThemeMode.LIGHT -> Color.White.copy(alpha = 0.92f)
    }
    val rimBottomColor = when (palette.mode) {
        ThemeMode.MIDNIGHT -> Color.White.copy(alpha = 0.24f)
        ThemeMode.BLACK -> Color.White.copy(alpha = 0.18f)
        ThemeMode.LIGHT -> Color.Black.copy(alpha = 0.10f)
    }
    val activeColor = when (palette.mode) {
        ThemeMode.MIDNIGHT -> Color(0xFFFFA056)
        ThemeMode.BLACK -> Color.White
        ThemeMode.LIGHT -> Color(0xFF15171C)
    }
    val inactiveColor = when (palette.mode) {
        ThemeMode.MIDNIGHT -> Color.White.copy(alpha = 0.78f)
        ThemeMode.BLACK -> Color.White.copy(alpha = 0.68f)
        ThemeMode.LIGHT -> Color(0xFF15171C).copy(alpha = 0.58f)
    }
    val selectedPillBg = when (palette.mode) {
        ThemeMode.MIDNIGHT -> Color.White.copy(alpha = 0.18f + lift * 0.08f)
        ThemeMode.BLACK -> Color.White.copy(alpha = 0.20f + lift * 0.08f)
        ThemeMode.LIGHT -> Color(0xFF191E28).copy(alpha = 0.12f + lift * 0.05f)
    }

    // Velocity-proportional droplet squash & stretch
    val delta = (animatedPos - targetFraction).coerceIn(-1f, 1f)
    val moveAbs = kotlin.math.abs(delta)
    val stretchX = (moveAbs * 0.18f).coerceIn(0f, 0.18f)
    val squashY = (moveAbs * 0.07f).coerceIn(0f, 0.07f)
    val normalizedPos = ((animatedPos / (allTabs.size - 1).coerceAtLeast(1)) - 0.5f) * 2f
    val barShiftX = (normalizedPos * 4f * lift).dp
    val barScaleBoost = 1f + lift * 0.022f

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
        Box(
            modifier = Modifier
                .fillMaxWidth(if (compact) 0.78f else 0.92f)
                .widthIn(max = barMaxWidth)
                .height(barHeight)
                .offset(x = barShiftX)
                .graphicsLayer {
                    scaleX = barScaleBoost
                    scaleY = barScaleBoost
                    clip = false
                }
                .shadow(
                    elevation = if (palette.isLight) 16.dp else 28.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (palette.isLight) 0.16f else 0.42f),
                    spotColor = Color.Black.copy(alpha = if (palette.isLight) 0.22f else 0.65f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Layer 1: Optical frosted liquid-glass shell (blur 18dp, frost 0.66 feel)
            GlassSurface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                cornerRadius = barHeight / 2,
                glassOpacity = glassOpacity.coerceIn(18, 66),
                blurDp = 18.dp,
                refractionDp = 20.dp,
                backdrop = backdrop,
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(barTint)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = if (palette.isLight) 0.34f else 0.16f),
                                0.45f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = if (palette.isLight) 0.03f else 0.12f),
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(rimTopColor, rimBottomColor.copy(alpha = 0.22f), rimBottomColor)
                            ),
                            shape = CircleShape,
                        ),
                )
            }

            // Layer 2: Unclipped interactive track so the active pill glides & swells cleanly
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .graphicsLayer { clip = false }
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
                val lensScaleX = 1f + lift * 0.10f + stretchX
                val lensScaleY = 1f + lift * 0.22f - squashY

                // Translucent inner active pill matching BRPlay_LiquidGlass (3).html
                Box(
                    modifier = Modifier
                        .offset(x = cellWidth * animatedPos)
                        .width(cellWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = lensScaleX
                            scaleY = lensScaleY
                            clip = false
                        }
                        .clip(CircleShape)
                        .background(selectedPillBg)
                        .border(
                            width = (0.75f + lift * 0.35f).dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isLight) 0.72f else 0.42f + lift * 0.22f),
                                    Color.White.copy(alpha = 0.08f),
                                    Color.White.copy(alpha = if (palette.isLight) 0.32f else 0.18f),
                                )
                            ),
                            shape = CircleShape,
                        ),
                ) {
                    // Crisp top meniscus highlight
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(7.dp)
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = if (palette.isLight) 0.65f else 0.28f + lift * 0.14f),
                                        Color.Transparent,
                                    )
                                )
                            ),
                    )
                }

                // Tab icons & labels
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
                                pressed -> 0.88f
                                focused -> 1.04f + lift * 0.08f
                                else -> 1f
                            },
                            animationSpec = spring(dampingRatio = 0.60f, stiffness = 460f),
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
                                        SquareAvatarIcon(
                                            avatar = avatar,
                                            active = focused,
                                            borderColor = iconColor,
                                            size = iconSize,
                                        )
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
    }
}

/**
 * Exact rounded House glyph from liquid-glass-brplay-preview.html / BRPlay_LiquidGlass (3).html.
 */
@Composable
private fun HomeGlyph(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeW = (if (active) 1.6f else 1.85f) * sx

        val house = Path().apply {
            moveTo(5.2f * sx, 11.4f * sy)
            lineTo(11.2f * sx, 4.0f * sy)
            quadraticTo(12f * sx, 3.0f * sy, 12.8f * sx, 4.0f * sy)
            lineTo(18.8f * sx, 11.4f * sy)
            lineTo(18.8f * sx, 18.8f * sy)
            quadraticTo(18.8f * sx, 20.6f * sy, 17.0f * sx, 20.6f * sy)
            lineTo(13.8f * sx, 20.6f * sy)
            lineTo(13.8f * sx, 15.6f * sy)
            lineTo(10.2f * sx, 15.6f * sy)
            lineTo(10.2f * sx, 20.6f * sy)
            lineTo(7.0f * sx, 20.6f * sy)
            quadraticTo(5.2f * sx, 20.6f * sy, 5.2f * sx, 18.8f * sy)
            close()
        }
        val roof = Path().apply {
            moveTo(3.0f * sx, 11.0f * sy)
            lineTo(11.2f * sx, 3.4f * sy)
            quadraticTo(12f * sx, 2.7f * sy, 12.8f * sx, 3.4f * sy)
            lineTo(21.0f * sx, 11.0f * sy)
        }
        if (active) {
            drawPath(path = house, color = color)
        }
        drawPath(
            path = house,
            color = color,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = roof,
            color = color,
            style = Stroke(width = 2.0f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Exact 2x2 rounded square grid glyph ("Novidades") from liquid-glass-brplay-preview.html.
 */
@Composable
private fun LibraryGlyph(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeW = 1.85f * sx
        val corner = CornerRadius(2.3f * sx, 2.3f * sy)
        val cell = Size(7.6f * sx, 7.6f * sy)
        val coords = listOf(
            Offset(3.2f * sx, 3.2f * sy),
            Offset(13.2f * sx, 3.2f * sy),
            Offset(3.2f * sx, 13.2f * sy),
            Offset(13.2f * sx, 13.2f * sy),
        )
        coords.forEach { topLeft ->
            if (active) {
                drawRoundRect(
                    color = color,
                    topLeft = topLeft,
                    size = cell,
                    cornerRadius = corner,
                )
            } else {
                drawRoundRect(
                    color = color,
                    topLeft = topLeft,
                    size = cell,
                    cornerRadius = corner,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

/**
 * Exact rounded magnifying glass glyph ("Busca") from liquid-glass-brplay-preview.html.
 */
@Composable
private fun SearchGlyph(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeW = (if (active) 2.5f else 2.0f) * sx

        drawCircle(
            color = color,
            radius = 6.8f * sx,
            center = Offset(10.8f * sx, 10.8f * sy),
            style = Stroke(width = strokeW),
        )
        drawLine(
            color = color,
            start = Offset(16.0f * sx, 16.0f * sy),
            end = Offset(20.8f * sx, 20.8f * sy),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
    }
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
