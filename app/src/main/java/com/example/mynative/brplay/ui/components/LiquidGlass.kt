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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * Real-time GPU Liquid Glass engine ported closely from:
 * - CNDY1390/liquid-glass-surfaces (glass.cndy.dev):
 *   G2-continuous superellipse SDF, curved dome Snell refraction,
 *   chromatic RGB dispersion at the curved rim, crisp Fresnel specular highlights,
 *   and crystal-clear transparency (minimal flat frosting so posters refract vividly).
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

/**
 * CNDY1390 / glass.cndy.dev inspired AGSL refraction shader:
 * - True G2-continuous squircle SDF
 * - Curved dome bezel height profile using Snell-like radial displacement
 * - Edge-only chromatic dispersion (R/G/B bend at slightly different angles)
 * - Crisp top-left specular Fresnel glint + subtle bottom bounce reflection
 * - Clear vibrancy boost without muddy gray overlay
 */
private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uCornerRadius;
uniform float uRefraction;
uniform float uDispersion;
uniform float uHighlight;
uniform float4 uTint;

float sdSquircle(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    float2 mq = max(q, float2(0.0));
    float pNorm = 2.6;
    float cornerDist = pow(pow(mq.x + 0.0001, pNorm) + pow(mq.y + 0.0001, pNorm), 1.0 / pNorm);
    return cornerDist + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0));
    float maxR = min(halfSize.x, halfSize.y);
    float r = clamp(uCornerRadius, 1.0, maxR);
    float2 p = fragCoord - halfSize;

    float d = sdSquircle(p, halfSize, r);

    // Outward SDF gradient normal
    float eps = 1.25;
    float gx = sdSquircle(p + float2(eps, 0.0), halfSize, r) - sdSquircle(p - float2(eps, 0.0), halfSize, r);
    float gy = sdSquircle(p + float2(0.0, eps), halfSize, r) - sdSquircle(p - float2(0.0, eps), halfSize, r);
    float2 g = float2(gx, gy);
    float gLen = length(g);
    float2 n = gLen > 0.0001 ? (g / gLen) : float2(0.0, -1.0);

    // Curved meniscus dome thickness profile (scales proportionally across 2x-4x screens)
    float bezel = clamp(min(uSize.x, uSize.y) * 0.42, 18.0, 96.0);
    float t = clamp((d + bezel) / bezel, 0.0, 1.0);
    float dome = 1.0 - sqrt(max(0.0, 1.0 - t * t));
    float slope = dome * dome * (3.0 - 2.0 * dome);

    // Interior convex magnification so underlying icons & art bend optically like real glass
    float2 lensMagnify = -p * 0.055 * (1.0 - slope * 0.65);
    float2 refractVec = -n * slope * uRefraction + lensMagnify;
    float2 dispVec = -n * slope * uDispersion;

    float2 uvG = clamp(fragCoord + refractVec, float2(0.0), uSize);
    float2 uvR = clamp(fragCoord + refractVec + dispVec * 1.15, float2(0.0), uSize);
    float2 uvB = clamp(fragCoord + refractVec - dispVec * 1.15, float2(0.0), uSize);

    half4 sG = content.eval(uvG);
    half sR = content.eval(uvR).r;
    half sB = content.eval(uvB).b;
    half3 rgb = half3(sR, sG.g, sB);

    // Optical vibrancy boost matching glass.cndy.dev (vivid glass refraction)
    half luma = dot(rgb, half3(0.2126, 0.7152, 0.0722));
    rgb = mix(half3(luma), rgb, half(1.62));

    // Translucent glass tint (keeps underlying posters & icons vivid)
    rgb = mix(rgb, half3(uTint.rgb), half(uTint.a));

    // Crisp 45° Fresnel specular rim + subtle rainbow edge dispersion (amber left / cyan right like glass.cndy.dev)
    float outerRim = smoothstep(-3.0, -0.35, d) * (1.0 - smoothstep(-0.35, 0.85, d));
    float topLight = clamp(dot(n, normalize(float2(-0.707, -0.707))), 0.0, 1.0);
    float botBounce = clamp(dot(n, normalize(float2(0.707, 0.707))), 0.0, 1.0);
    float spec = outerRim * (0.24 + 0.96 * topLight + 0.56 * botBounce) * uHighlight;

    float innerSheen = smoothstep(-bezel * 0.78, -bezel * 0.12, d) * clamp(-n.y, 0.0, 1.0) * 0.16 * uHighlight;
    float edgeDisp = clamp(uDispersion * 0.055, 0.0, 0.45) * slope * smoothstep(-bezel * 0.55, -0.6, d) * uHighlight;
    half3 caustic = mix(half3(1.0, 0.68, 0.25), half3(0.32, 0.78, 1.0), half(clamp(n.x * 0.5 + 0.5, 0.0, 1.0)));
    rgb += half3(spec + innerSheen) + caustic * half(edgeDisp);

    return half4(clamp(rgb, half3(0.0), half3(1.0)), half(1.0));
}
"""

/**
 * Progressive feathered top blur AGSL shader.
 * Outputs PREMULTIPLIED alpha fading smoothly from 1.0 at top to 0.0 at bottom
 * using a cubic smoothstep curve — ZERO DstIn bugs, ZERO straight horizontal line!
 */
private const val FEATHERED_TOP_BLUR_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float4 uFadeTint;

half4 main(float2 fragCoord) {
    float v = clamp(fragCoord.y / max(uSize.y, 1.0), 0.0, 1.0);
    // Smooth eased dissolve: dense near status bar, vanishing organically downward
    float inv = 1.0 - v;
    float mask = inv * inv * (3.0 - 2.0 * inv);
    mask = pow(mask, 1.65);

    half4 src = content.eval(clamp(fragCoord, float2(0.0), uSize));
    half3 blended = mix(src.rgb, half3(uFadeTint.rgb), half(uFadeTint.a * mask));
    return half4(blended * half(mask), half(mask));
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
    val safeBlur = blurPx.coerceAtLeast(0.5f)
    shader.setFloatUniform("uSize", width.coerceAtLeast(2f), height.coerceAtLeast(2f))
    shader.setFloatUniform("uCornerRadius", cornerRadiusPx.coerceAtLeast(1f))
    shader.setFloatUniform("uRefraction", refractionPx)
    shader.setFloatUniform("uDispersion", dispersionPx)
    shader.setFloatUniform("uHighlight", highlight)
    shader.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tintAlpha.coerceIn(0f, 0.72f))

    val blur = AndroidRenderEffect.createBlurEffect(safeBlur, safeBlur, Shader.TileMode.CLAMP)
    val lens = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
    return AndroidRenderEffect.createChainEffect(lens, blur).asComposeRenderEffect()
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createFeatheredTopEffect(
    shader: RuntimeShader,
    width: Float,
    height: Float,
    blurPx: Float,
    tint: Color,
    tintAlpha: Float,
): RenderEffect {
    val safeBlur = blurPx.coerceAtLeast(1f)
    shader.setFloatUniform("uSize", width.coerceAtLeast(2f), height.coerceAtLeast(2f))
    shader.setFloatUniform("uFadeTint", tint.red, tint.green, tint.blue, tintAlpha.coerceIn(0f, 1f))
    val blur = AndroidRenderEffect.createBlurEffect(safeBlur, safeBlur, Shader.TileMode.CLAMP)
    val fade = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
    return AndroidRenderEffect.createChainEffect(fade, blur).asComposeRenderEffect()
}

@Composable
fun LiquidBackdropSlice(
    backdrop: LiquidBackdropState?,
    shape: Shape,
    cornerRadius: Dp,
    glassOpacity: Int,
    blurDp: Dp = 3.5.dp,
    refractionDp: Dp = 26.dp,
    dispersionDp: Dp = 4.2.dp,
    highlight: Float = 0.90f,
    tintOverride: Color? = null,
    tintAlphaOverride: Float? = null,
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
    // Match CNDY1390 defaults.js (blur: 8u, saturation: 1.5, tintAlpha: 0.40 * frost)
    val blurPx = with(density) { blurDp.toPx() } * (0.65f + ratio * 1.15f)
    val cornerPx = with(density) { cornerRadius.toPx() }
    val refractionPx = with(density) { refractionDp.toPx() } * (1.15f - ratio * 0.25f)
    val dispersionPx = with(density) { dispersionDp.toPx() } * (1.10f - ratio * 0.25f)
    val tintAlpha = tintAlphaOverride ?: if (palette.isLight) {
        0.18f + ratio * 0.24f
    } else {
        0.08f + ratio * 0.24f
    }
    val effectiveTint = tintOverride ?: palette.glassBaseTint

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
                                    tint = effectiveTint,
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
 * Seamless feathered top gradient blur behind the status bar and header.
 * Uses an AGSL premultiplied alpha curve (NO BlendMode.DstIn artifacts, NO hard straight cut line!).
 * Dissolves organically from intense at the very top edge down to 0% invisible.
 */
@Composable
fun StatusBarBlurStrip(
    backdrop: LiquidBackdropState?,
    extraHeight: Dp = 74.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBrPlayPalette.current
    val density = LocalDensity.current
    var myOrigin by remember { mutableStateOf(Offset.Zero) }
    var mySize by remember { mutableStateOf(IntSize.Zero) }
    val blurPx = with(density) { 14.dp.toPx() }

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(FEATHERED_TOP_BLUR_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                myOrigin = coords.positionInRoot()
                mySize = coords.size
            },
    ) {
        if (backdrop != null && backdrop.hasRecorded && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        if (mySize.width > 1 && mySize.height > 1) {
                            renderEffect = runCatching {
                                createFeatheredTopEffect(
                                    shader = shader,
                                    width = mySize.width.toFloat(),
                                    height = mySize.height.toFloat(),
                                    blurPx = blurPx,
                                    tint = palette.bg,
                                    tintAlpha = if (palette.isLight) 0.56f else 0.44f,
                                )
                            }.getOrNull()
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
        // Smooth pure-alpha multi-stop vertical gradient ensuring zero hard edge on all Android API levels
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to palette.bg.copy(alpha = if (palette.isLight) 0.80f else 0.74f),
                        0.32f to palette.bg.copy(alpha = if (palette.isLight) 0.50f else 0.44f),
                        0.66f to palette.bg.copy(alpha = if (palette.isLight) 0.16f else 0.14f),
                        1.0f to Color.Transparent,
                    )
                )
                .statusBarsPadding()
                .height(extraHeight),
        )
    }
}

/**
 * Full-screen soft blurred backdrop used for inline Search & Glass Detail Modal.
 */
@Composable
fun FrostedBackdropVeil(
    backdrop: LiquidBackdropState?,
    scrimAlpha: Float = 0.60f,
    blurDp: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBrPlayPalette.current
    val density = LocalDensity.current
    var myOrigin by remember { mutableStateOf(Offset.Zero) }
    val blurPx = with(density) { blurDp.toPx() }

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
                .background(
                    if (palette.isLight) Color.White.copy(alpha = scrimAlpha)
                    else Color.Black.copy(alpha = scrimAlpha)
                ),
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
    val ratio = (glassOpacity.coerceIn(0, 100)) / 100f

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to palette.bg.copy(alpha = if (scrolled) 0.80f + ratio * 0.12f else 0.62f),
                        0.42f to palette.bg.copy(alpha = if (scrolled) 0.44f else 0.28f),
                        0.76f to palette.bg.copy(alpha = 0.12f),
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
