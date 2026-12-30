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
import androidx.compose.ui.draw.clipToBounds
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
import kotlin.math.roundToInt

/**
 * Shared real-time backdrop capture state inspired by QWEA0/Liquid-Glass-Android
 * and Mahmud0808/GlassLayer:
 * - Captures live scrolling screen content into a GPU GraphicsLayer
 * - Glass overlays strictly OUTSIDE the source sample a translated slice and apply
 *   real RenderEffect blur (API 31+) + AGSL SDF lens refraction & chromatic dispersion (API 33+)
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
 * Marks a container as the live GPU backdrop source.
 * IMPORTANT: Never place a GlassSurface reading this same [state] inside this modifier's subtree.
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

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0));
    float maxR = min(halfSize.x, halfSize.y);
    float r = clamp(uCornerRadius, 1.0, maxR);
    float2 p = fragCoord - halfSize;

    float d = sdRoundedBox(p, halfSize, r);

    float eps = 1.5;
    float gx = sdRoundedBox(p + float2(eps, 0.0), halfSize, r) - sdRoundedBox(p - float2(eps, 0.0), halfSize, r);
    float gy = sdRoundedBox(p + float2(0.0, eps), halfSize, r) - sdRoundedBox(p - float2(0.0, eps), halfSize, r);
    float2 g = float2(gx, gy);
    float gLen = length(g);
    float2 n = gLen > 0.0001 ? (g / gLen) : float2(0.0, -1.0);

    float edgeWidth = clamp(min(uSize.x, uSize.y) * 0.34, 10.0, 42.0);
    float edgeFactor = smoothstep(-edgeWidth, 0.0, d);
    float lensCurve = edgeFactor * edgeFactor;

    float2 refractOffset = -n * lensCurve * uRefraction;
    float2 dispOffset = -n * lensCurve * uDispersion;

    float2 uvBase = clamp(fragCoord + refractOffset, float2(0.0), uSize);
    float2 uvR = clamp(fragCoord + refractOffset + dispOffset, float2(0.0), uSize);
    float2 uvB = clamp(fragCoord + refractOffset - dispOffset, float2(0.0), uSize);

    half4 cG = content.eval(uvBase);
    half cR = content.eval(uvR).r;
    half cB = content.eval(uvB).b;
    half3 rgb = half3(cR, cG.g, cB);

    // Subtle vibrancy boost like iOS Liquid Glass
    half luma = dot(rgb, half3(0.2126, 0.7152, 0.0722));
    rgb = mix(half3(luma), rgb, half(1.32));

    // Specular Fresnel edge rim highlight
    float rimLine = smoothstep(-2.6, -0.2, d) * (1.0 - smoothstep(-0.2, 0.9, d));
    float topLeftLight = clamp(dot(n, normalize(float2(-0.45, -0.90))), 0.0, 1.0);
    float bottomRightBounce = clamp(dot(n, normalize(float2(0.45, 0.90))), 0.0, 1.0);
    float spec = rimLine * (0.26 + 0.68 * topLeftLight + 0.36 * bottomRightBounce) * uHighlight;

    float topSheen = (1.0 - smoothstep(0.0, 0.52, fragCoord.y / max(uSize.y, 1.0))) * 0.09 * uHighlight;
    rgb += half3(spec + topSheen);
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
): RenderEffect {
    val safeBlur = blurPx.coerceAtLeast(1f)
    shader.setFloatUniform("uSize", width.coerceAtLeast(2f), height.coerceAtLeast(2f))
    shader.setFloatUniform("uCornerRadius", cornerRadiusPx.coerceAtLeast(1f))
    shader.setFloatUniform("uRefraction", refractionPx)
    shader.setFloatUniform("uDispersion", dispersionPx)
    shader.setFloatUniform("uHighlight", highlight)

    val blur = AndroidRenderEffect.createBlurEffect(safeBlur, safeBlur, Shader.TileMode.CLAMP)
    val lens = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
    return AndroidRenderEffect.createChainEffect(lens, blur).asComposeRenderEffect()
}

/**
 * Draws the live blurred + AGSL-refracted backdrop slice inside the current Box.
 * Safely falls back to frosted blur (API 31-32) or translucent fill (API 24-30).
 */
@Composable
fun LiquidBackdropSlice(
    backdrop: LiquidBackdropState?,
    shape: Shape,
    cornerRadius: Dp,
    glassOpacity: Int,
    blurDp: Dp = 20.dp,
    refractionDp: Dp = 14.dp,
    dispersionDp: Dp = 2.4.dp,
    highlight: Float = 0.85f,
    modifier: Modifier = Modifier,
) {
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
    val blurPx = with(density) { blurDp.toPx() } * (0.65f + ratio * 0.70f)
    val cornerPx = with(density) { cornerRadius.toPx() }
    val refractionPx = with(density) { refractionDp.toPx() } * (1.0f - ratio * 0.35f)
    val dispersionPx = with(density) { dispersionDp.toPx() } * (1.0f - ratio * 0.4f)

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
 * Soft pinned top header overlay with real live backdrop blur & feathered bottom edge
 * so status bar icons and pinned headers NEVER collide with scrolling content underneath.
 */
@Composable
fun TopBlurHeader(
    backdrop: LiquidBackdropState?,
    glassOpacity: Int = 38,
    scrolled: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    var myOrigin by remember { mutableStateOf(Offset.Zero) }
    val blurPx = with(density) { (if (scrolled) 26.dp else 14.dp).toPx() }
    val ratio = (glassOpacity.coerceIn(0, 100)) / 100f

    Box(modifier = modifier.fillMaxWidth()) {
        // Real blurred backdrop slice underneath status bar + header controls
        if (backdrop != null && backdrop.hasRecorded) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clipToBounds()
                    .onGloballyPositioned { myOrigin = it.positionInRoot() }
                    .graphicsLayer {
                        alpha = if (scrolled) 1f else 0.72f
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

        // Smooth Apple-style translucent dark feather scrim fading cleanly into content
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = if (scrolled) 0.72f + ratio * 0.16f else 0.62f),
                        0.58f to Color.Black.copy(alpha = if (scrolled) 0.44f + ratio * 0.14f else 0.28f),
                        0.86f to Color.Black.copy(alpha = if (scrolled) 0.14f else 0.08f),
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

        // Thin rounded background track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(activeFraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0A84FF), Color(0xFF5AC8FA))
                        )
                    ),
            )
        }

        // Crisp iOS rounded white pill thumb with subtle tactile lift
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
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = Color.Black.copy(alpha = 0.65f),
                )
                .clip(CircleShape)
                .background(Color.White)
                .border(0.6.dp, Color.Black.copy(alpha = 0.08f), CircleShape),
        )
    }
}
