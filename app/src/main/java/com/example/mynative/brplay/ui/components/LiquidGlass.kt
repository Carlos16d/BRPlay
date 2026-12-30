package com.example.mynative.brplay.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.mynative.brplay.ui.theme.LocalBrPlayPalette
import kotlin.math.roundToInt

/**
 * Real-time GPU Liquid Glass engine modeled closely after:
 * - CNDY1390/liquid-glass-surfaces (glass.cndy.dev): G2-continuous squircle SDF,
 *   lensing refraction along the rim, crisp optical sheen, interactive droplet physics.
 */
class LiquidBackdropState(
    val layer: GraphicsLayer,
) {
    var rootOrigin by mutableStateOf(Offset.Zero)
    var hasRecorded by mutableStateOf(false)
}

val LocalLiquidBackdrop = compositionLocalOf<LiquidBackdropState?> { null }

@Composable
fun rememberLiquidBackdropState(): LiquidBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidBackdropState(layer) }
}

/**
 * Captures the subtree ONCE per frame into a GPU GraphicsLayer.
 * Never sample this same [state] from inside its own subtree to avoid recursion.
 */
fun Modifier.liquidBackdropSource(state: LiquidBackdropState): Modifier = this
    .onGloballyPositioned { coords ->
        state.rootOrigin = coords.positionInRoot()
    }
    .drawWithContent {
        state.layer.record {
            this@drawWithContent.drawContent()
        }
        state.hasRecorded = true
        drawLayer(state.layer)
    }

private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uCornerRadius;
uniform float uRefraction;
uniform float uDispersion;
uniform float uHighlight;
uniform float4 uTint;

// G2-continuous rounded box SDF approximation matching CNDY1390/liquid-glass-surfaces
float sdCapsuleG2(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    float2 mq = max(q, float2(0.0));
    float pNorm = 2.8;
    float cornerDist = pow(pow(mq.x + 0.0001, pNorm) + pow(mq.y + 0.0001, pNorm), 1.0 / pNorm);
    return cornerDist + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0));
    float maxR = min(halfSize.x, halfSize.y);
    float r = clamp(uCornerRadius, 1.0, maxR);
    float2 p = fragCoord - halfSize;

    float d = sdCapsuleG2(p, halfSize, r);

    // Outward normal from SDF gradient
    float eps = 1.5;
    float gx = sdCapsuleG2(p + float2(eps, 0.0), halfSize, r) - sdCapsuleG2(p - float2(eps, 0.0), halfSize, r);
    float gy = sdCapsuleG2(p + float2(0.0, eps), halfSize, r) - sdCapsuleG2(p - float2(0.0, eps), halfSize, r);
    float2 g = float2(gx, gy);
    float gLen = length(g);
    float2 n = gLen > 0.0001 ? (g / gLen) : float2(0.0, -1.0);

    // Convex curved meniscus refraction bending background clearly along the bezel
    float edgeWidth = clamp(min(uSize.x, uSize.y) * 0.48, 18.0, 52.0);
    float t = clamp((d + edgeWidth) / edgeWidth, 0.0, 1.0);
    float meniscus = t * t * (3.0 - 2.0 * t);
    float lensProfile = pow(meniscus, 1.55);

    // Subtle interior magnification near center so glass feels thick & curved
    float2 centerPull = -p * 0.018 * (1.0 - lensProfile);
    float2 refractOffset = -n * lensProfile * uRefraction + centerPull;
    float2 dispOffset = -n * lensProfile * uDispersion;

    float2 uvBase = clamp(fragCoord + refractOffset, float2(0.0), uSize);
    float2 uvR = clamp(fragCoord + refractOffset + dispOffset, float2(0.0), uSize);
    float2 uvB = clamp(fragCoord + refractOffset - dispOffset, float2(0.0), uSize);

    half4 cG = content.eval(uvBase);
    half cR = content.eval(uvR).r;
    half cB = content.eval(uvB).b;
    half3 rgb = half3(cR, cG.g, cB);

    // Apple vibrancy boost so colors glow richly through clear glass
    half luma = dot(rgb, half3(0.2126, 0.7152, 0.0722));
    rgb = mix(half3(luma), rgb, half(1.28));

    // Gentle theme glass tint (never muddy grey!)
    rgb = mix(rgb, half3(uTint.rgb), half(uTint.a));

    // Sharp Fresnel specular rim highlight along top-left & softer bounce on bottom-right
    float rim = smoothstep(-2.6, -0.35, d) * (1.0 - smoothstep(-0.35, 0.85, d));
    float topLeft = clamp(dot(n, normalize(float2(-0.45, -0.89))), 0.0, 1.0);
    float botRight = clamp(dot(n, normalize(float2(0.45, 0.89))), 0.0, 1.0);
    float spec = rim * (0.22 + 0.82 * topLeft + 0.44 * botRight) * uHighlight;

    // Subtle internal glass band reflection near top edge
    float band = smoothstep(-edgeWidth * 0.85, -edgeWidth * 0.15, d) * clamp(-n.y, 0.0, 1.0) * 0.085 * uHighlight;

    rgb += half3(spec + band);
    return half4(clamp(rgb, half3(0.0), half3(1.0)), half(1.0));
}
"""

@RequiresApi(Build.VERSION_CODES.S)
private fun createBlurOnlyEffect(blurPx: Float): RenderEffect {
    val safeBlur = blurPx.coerceAtLeast(1f)
    return AndroidRenderEffect
        .createBlurEffect(safeBlur, safeBlur, Shader.TileMode.CLAMP)
        .asComposeRenderEffect()
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidShaderEffect(
    shader: RuntimeShader,
    width: Float,
    height: Float,
    cornerRadiusPx: Float,
    blurPx: Float,
    refractionPx: Float,
    dispersionPx: Float,
    highlight: Float,
    tint: Color,
    tintAlpha: Float,
): RenderEffect {
    val safeBlur = blurPx.coerceAtLeast(1f)
    shader.setFloatUniform("uSize", width.coerceAtLeast(2f), height.coerceAtLeast(2f))
    shader.setFloatUniform("uCornerRadius", cornerRadiusPx.coerceAtLeast(1f))
    shader.setFloatUniform("uRefraction", refractionPx)
    shader.setFloatUniform("uDispersion", dispersionPx)
    shader.setFloatUniform("uHighlight", highlight)
    shader.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tintAlpha.coerceIn(0f, 0.85f))

    val blur = AndroidRenderEffect.createBlurEffect(safeBlur, safeBlur, Shader.TileMode.CLAMP)
    val lens = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
    return AndroidRenderEffect.createChainEffect(lens, blur).asComposeRenderEffect()
}

@Composable
fun LiquidBackdropSlice(
    backdrop: LiquidBackdropState?,
    shape: Shape,
    cornerRadius: Dp,
    glassOpacity: Int,
    blurDp: Dp = 6.dp,
    refractionDp: Dp = 24.dp,
    dispersionDp: Dp = 3.6.dp,
    highlight: Float = 0.84f,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBrPlayPalette.current
    val density = LocalDensity.current
    var myOrigin by remember { mutableStateOf(Offset.Zero) }
    var mySize by remember { mutableStateOf(IntSize.Zero) }

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    val ratio = (glassOpacity.coerceIn(0, 100)) / 100f
    val blurPx = with(density) { blurDp.toPx() } * (0.45f + ratio * 1.40f)
    val cornerPx = with(density) { cornerRadius.toPx() }
    val refractionPx = with(density) { refractionDp.toPx() } * (1.18f - ratio * 0.35f)
    val dispersionPx = with(density) { dispersionDp.toPx() } * (1.15f - ratio * 0.35f)
    val tintAlpha = if (palette.isLight) {
        0.38f + ratio * 0.34f
    } else {
        0.10f + ratio * 0.32f
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                myOrigin = coords.positionInRoot()
                mySize = coords.size
            }
            .graphicsLayer {
                this.shape = shape
                this.clip = true
                if (backdrop != null && backdrop.hasRecorded && mySize.width > 1 && mySize.height > 1) {
                    val w = mySize.width.toFloat()
                    val h = mySize.height.toFloat()
                    val effectiveCorner = cornerPx.coerceAtMost(minOf(w, h) * 0.5f)
                    this.renderEffect = when {
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null -> {
                            runCatching {
                                createLiquidShaderEffect(
                                    shader = shader,
                                    width = w,
                                    height = h,
                                    cornerRadiusPx = effectiveCorner,
                                    blurPx = blurPx,
                                    refractionPx = refractionPx,
                                    dispersionPx = dispersionPx,
                                    highlight = highlight,
                                    tint = palette.glassBaseTint,
                                    tintAlpha = tintAlpha,
                                )
                            }.getOrElse {
                                createBlurOnlyEffect(blurPx)
                            }
                        }
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                            createBlurOnlyEffect(blurPx)
                        }
                        else -> null
                    }
                } else {
                    this.renderEffect = null
                }
            }
            .drawBehind {
                if (backdrop != null && backdrop.hasRecorded) {
                    val dx = myOrigin.x - backdrop.rootOrigin.x
                    val dy = myOrigin.y - backdrop.rootOrigin.y
                    translate(left = -dx, top = -dy) {
                        drawLayer(backdrop.layer)
                    }
                }
            },
    )
}

/**
 * True progressive feathered blur strip behind the status bar.
 * Uses CompositingStrategy.Offscreen + BlendMode.DstIn so the blur is INTENSE at the top
 * and dissolves seamlessly to ZERO downward — NEVER a hard straight horizontal line!
 */
@Composable
fun StatusBarBlurStrip(
    backdrop: LiquidBackdropState?,
    extraHeight: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBrPlayPalette.current
    val density = LocalDensity.current
    var myOrigin by remember { mutableStateOf(Offset.Zero) }
    val blurPx = with(density) { 18.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Black,
                        0.36f to Color.Black.copy(alpha = 0.88f),
                        0.68f to Color.Black.copy(alpha = 0.36f),
                        1.0f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        if (backdrop != null && backdrop.hasRecorded) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .onGloballyPositioned { myOrigin = it.positionInRoot() }
                    .graphicsLayer {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            renderEffect = createBlurOnlyEffect(blurPx)
                        }
                    }
                    .drawBehind {
                        val dx = myOrigin.x - backdrop.rootOrigin.x
                        val dy = myOrigin.y - backdrop.rootOrigin.y
                        translate(left = -dx, top = -dy) {
                            drawLayer(backdrop.layer)
                        }
                    },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(extraHeight)
                .background(
                    Brush.verticalGradient(
                        0.0f to palette.bg.copy(alpha = if (palette.isLight) 0.78f else 0.70f),
                        0.55f to palette.bg.copy(alpha = if (palette.isLight) 0.34f else 0.28f),
                        1.0f to Color.Transparent,
                    )
                ),
        )
    }
}

/**
 * Full-screen soft blurred backdrop used for the inline Search keyboard overlay.
 */
@Composable
fun FrostedBackdropVeil(
    backdrop: LiquidBackdropState?,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBrPlayPalette.current
    val density = LocalDensity.current
    var myOrigin by remember { mutableStateOf(Offset.Zero) }
    val blurPx = with(density) { 18.dp.toPx() }

    Box(modifier = modifier.fillMaxSize()) {
        if (backdrop != null && backdrop.hasRecorded) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .onGloballyPositioned { myOrigin = it.positionInRoot() }
                    .graphicsLayer {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            renderEffect = createBlurOnlyEffect(blurPx)
                        }
                    }
                    .drawBehind {
                        val dx = myOrigin.x - backdrop.rootOrigin.x
                        val dy = myOrigin.y - backdrop.rootOrigin.y
                        translate(left = -dx, top = -dy) {
                            drawLayer(backdrop.layer)
                        }
                    },
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(palette.bg.copy(alpha = if (palette.isLight) 0.68f else 0.62f)),
        )
    }
}

/**
 * Sleek thin blurred header overlay (kept for compatibility).
 */
@Composable
fun TopBlurHeader(
    backdrop: LiquidBackdropState?,
    glassOpacity: Int = 26,
    scrolled: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalBrPlayPalette.current
    val density = LocalDensity.current
    var myOrigin by remember { mutableStateOf(Offset.Zero) }
    val blurPx = with(density) { (if (scrolled) 16.dp else 10.dp).toPx() }
    val ratio = (glassOpacity.coerceIn(0, 100)) / 100f

    Box(modifier = modifier.fillMaxWidth()) {
        if (backdrop != null && backdrop.hasRecorded) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Black,
                                0.65f to Color.Black.copy(alpha = 0.72f),
                                1.0f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                Box(
                    Modifier
                        .matchParentSize()
                        .onGloballyPositioned { myOrigin = it.positionInRoot() }
                        .graphicsLayer {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                renderEffect = createBlurOnlyEffect(blurPx)
                            }
                        }
                        .drawBehind {
                            val dx = myOrigin.x - backdrop.rootOrigin.x
                            val dy = myOrigin.y - backdrop.rootOrigin.y
                            translate(left = -dx, top = -dy) {
                                drawLayer(backdrop.layer)
                            }
                        },
                )
            }
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to palette.bg.copy(alpha = if (scrolled) 0.70f + ratio * 0.14f else 0.50f),
                        0.72f to palette.bg.copy(alpha = if (scrolled) 0.34f else 0.20f),
                        1.0f to Color.Transparent,
                    )
                ),
        )
        content()
    }
}

/**
 * Sleek iOS-style slider replacing Material3's thick vertical-bar thumb slider.
 */
@Composable
fun ApplePillSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBrPlayPalette.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    val activeFraction = if (dragging) dragFraction else fraction

    val thumbWidth = 34.dp
    val thumbHeight = 22.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        dragFraction = frac
                        onValueChange(valueRange.start + frac * span)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        dragFraction = frac
                        onValueChange(valueRange.start + frac * span)
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val thumbWidthPx = with(density) { thumbWidth.toPx() }
        val usablePx = (totalWidthPx - thumbWidthPx).coerceAtLeast(0f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(if (palette.isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(activeFraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(palette.accent, Color(0xFF5AC8FA))
                        )
                    ),
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset((usablePx * activeFraction).roundToInt(), 0) }
                .size(width = thumbWidth, height = thumbHeight)
                .graphicsLayer {
                    val s = if (dragging) 1.09f else 1f
                    scaleX = s
                    scaleY = s
                }
                .shadow(
                    elevation = if (dragging) 12.dp else 6.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.45f),
                )
                .clip(CircleShape)
                .background(Color.White)
                .border(0.6.dp, Color.Black.copy(alpha = 0.08f), CircleShape),
        )
    }
}
