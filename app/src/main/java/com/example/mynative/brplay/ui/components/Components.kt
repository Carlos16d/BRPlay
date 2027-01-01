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

    // Exact CNDY1390 ratio: 64dp outer bar, 56dp inner capsule, 4dp padding, 78dp pressed lens
    val barHeight: Dp by animateDpAsState(
        targetValue = if (compact) 56.dp else 64.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
        label = "cndyBarHeight",
    )
    val barMaxWidth: Dp by animateDpAsState(
        targetValue = if (compact) 292.dp else 348.dp,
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

    // CNDY1390 label colors: captureBlue rgb(0,136,255) light / rgb(0,145,255) dark
    val activeColor = if (palette.isLight) Color(0xFF0088FF) else Color(0xFF0091FF)
    val inactiveColor = if (palette.isLight) Color(0xFF111318) else Color.White.copy(alpha = 0.90f)

    // Velocity-proportional droplet squash & stretch (CNDY1390 squash: xGain 0.75, yGain 0.25, max 0.2)
    val delta = (animatedPos - targetFraction).coerceIn(-1f, 1f)
    val moveAbs = kotlin.math.abs(delta)
    val stretchX = (moveAbs * 0.20f).coerceIn(0f, 0.20f)
    val squashY = (moveAbs * 0.08f).coerceIn(0f, 0.08f)
    // Magnetic bar shift (max 4.dp) toward the active drag position
    val normalizedPos = ((animatedPos / (allTabs.size - 1).coerceAtLeast(1)) - 0.5f) * 2f
    val barShiftX = (normalizedPos * 4f * lift).dp
    val barScaleBoost = 1f + lift * 0.025f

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
                .widthIn(max = barMaxWidth)
                .fillMaxWidth(if (compact) 0.74f else 0.88f)
                .height(barHeight)
                .offset(x = barShiftX)
                .graphicsLayer {
                    scaleX = barScaleBoost
                    scaleY = barScaleBoost
                    clip = false
                },
            contentAlignment = Alignment.Center,
        ) {
            // Layer 1: Exact CNDY1390 / Kyant0 Liquid Glass capsule background (refraction 24dp, blur 8dp)
            GlassSurface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                cornerRadius = barHeight / 2,
                glassOpacity = glassOpacity.coerceIn(14, 48),
                blurDp = 7.dp,
                refractionDp = 24.dp,
                backdrop = backdrop,
                contentAlignment = Alignment.Center,
            ) {
                // Ultra-thin dark/light tint veil matching defaults.js tint
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            if (palette.isLight) Color(0xFFFAFAFA).copy(alpha = 0.24f)
                            else Color(0xFF121212).copy(alpha = 0.28f)
                        ),
                )
            }

            // Layer 2: Unclipped interactive track so the pressed droplet lens can swell taller than the bar!
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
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
                // CNDY1390 exact droplet swell: 78 / 56 = 1.39x height during press/drag!
                val lensScaleX = 1f + lift * 0.14f + stretchX
                val lensScaleY = 1f + lift * 0.39f - squashY

                // Optical magnifying droplet lens (rest pill -> glowing swollen glass lens on drag!)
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
                        .shadow(
                            elevation = if (dragging) 18.dp else 8.dp,
                            shape = CircleShape,
                            ambientColor = activeColor.copy(alpha = 0.22f * lift),
                            spotColor = Color.Black.copy(alpha = if (palette.isLight) 0.16f else 0.45f),
                        )
                        .clip(CircleShape)
                        .background(
                            if (palette.isLight) {
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.08f - lift * 0.04f),
                                        Color.White.copy(alpha = 0.45f + lift * 0.28f),
                                    )
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.14f + lift * 0.10f),
                                        Color.White.copy(alpha = 0.07f + lift * 0.03f),
                                        Color.White.copy(alpha = 0.12f + lift * 0.08f),
                                    )
                                )
                            }
                        )
                        .border(
                            width = (0.65f + lift * 0.45f).dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isLight) 0.85f else 0.56f + lift * 0.28f),
                                    Color.White.copy(alpha = 0.08f),
                                    Color.White.copy(alpha = if (palette.isLight) 0.55f else 0.34f + lift * 0.20f),
                                )
                            ),
                            shape = CircleShape,
                        ),
                ) {
                    // Subtle top meniscus highlight matching CNDY1390 specular rim
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(8.dp)
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = if (palette.isLight) 0.72f else 0.28f + lift * 0.14f),
                                        Color.Transparent,
                                    )
                                )
                            ),
                    )
                }

                // Tab icons & labels (zero bleed, crisp active glow!)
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
                                pressed -> 0.86f
                                focused -> 1.04f + lift * 0.10f
                                else -> 1f
                            },
                            animationSpec = spring(dampingRatio = 0.58f, stiffness = 460f),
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
                                verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 2.dp, Alignment.CenterVertically),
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
                                        fontSize = 10.5.sp,
                                        fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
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
 * Exact Home glyph from teste_interface_fa656085.html:
 * - Inactive: outline house (`M4.5 12.5 L12 5 L19.5 12.5 V21.5 H14 V14.5 H10 V21.5 H4.5 Z`)
 * - Active: filled house + parallel outer roof stroke (`M2 10.5 L12 0.5 L22 10.5`)
 */
@Composable
private fun HomeGlyph(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeW = 1.65f * sx

        val house = Path().apply {
            moveTo(4.5f * sx, 12.5f * sy)
            lineTo(12f * sx, 5f * sy)
            lineTo(19.5f * sx, 12.5f * sy)
            lineTo(19.5f * sx, 21.5f * sy)
            lineTo(14f * sx, 21.5f * sy)
            lineTo(14f * sx, 14.5f * sy)
            lineTo(10f * sx, 14.5f * sy)
            lineTo(10f * sx, 21.5f * sy)
            lineTo(4.5f * sx, 21.5f * sy)
            close()
        }
        if (active) {
            drawPath(path = house, color = color)
            val roof = Path().apply {
                moveTo(2f * sx, 10.5f * sy)
                lineTo(12f * sx, 0.8f * sy)
                lineTo(22f * sx, 10.5f * sy)
            }
            drawPath(
                path = roof,
                color = color,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        drawPath(
            path = house,
            color = color,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Exact Library/Novidades glyph from teste_interface_fa656085.html:
 * - Two solid horizontal bars stacked on top
 * - Bottom rounded rectangle: outline when inactive -> solid filled when active
 */
@Composable
private fun LibraryGlyph(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeW = 1.65f * sx

        drawRoundRect(
            color = color,
            topLeft = Offset(7.5f * sx, 3f * sy),
            size = Size(9f * sx, 1.65f * sy),
            cornerRadius = CornerRadius(0.85f * sx, 0.85f * sy),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(5f * sx, 7.5f * sy),
            size = Size(14f * sx, 1.65f * sy),
            cornerRadius = CornerRadius(0.85f * sx, 0.85f * sy),
        )
        if (active) {
            drawRoundRect(
                color = color,
                topLeft = Offset(2f * sx, 12f * sy),
                size = Size(20f * sx, 9f * sy),
                cornerRadius = CornerRadius(2.5f * sx, 2.5f * sy),
            )
        }
        drawRoundRect(
            color = color,
            topLeft = Offset(2f * sx, 12f * sy),
            size = Size(20f * sx, 9f * sy),
            cornerRadius = CornerRadius(2.5f * sx, 2.5f * sy),
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Exact Search glyph from teste_interface_fa656085.html:
 * Clean crisp magnifying glass outline (slightly bolder stroke when active).
 */
@Composable
private fun SearchGlyph(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeW = (if (active) 2.2f else 1.65f) * sx

        drawCircle(
            color = color,
            radius = 7f * sx,
            center = Offset(11f * sx, 11f * sy),
            style = Stroke(width = strokeW),
        )
        drawLine(
            color = color,
            start = Offset(16.5f * sx, 16.5f * sy),
            end = Offset(21.5f * sx, 21.5f * sy),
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
