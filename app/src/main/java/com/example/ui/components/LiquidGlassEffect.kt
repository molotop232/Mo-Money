package com.example.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.IsDarkMode

/**
 * Pure optical Liquid Glass styles matching the reference bar:
 * - Zero foggy Gaussian blur (center stays crystal-clear & sharp).
 * - Curved rounded-edge lens refraction + RGB chromatic dispersion (API 33+ AGSL shader).
 * - Borderless optical edge (no white/silver/amber rim stroke).
 */
enum class GlassStyle {
    Regular,
    Clear,
    Obsidian
}

@Stable
class LiquidGlassBackdropState(
    val sourceLayer: GraphicsLayer
) {
    var rootPosition: Offset = Offset.Zero
    var scrollTickProvider: () -> Int = { 0 }
}

@Stable
private class CachedLensState {
    var rootPosition: Offset = Offset.Zero
    var lastW: Float = -1f
    var lastH: Float = -1f
    var cachedEffect: ComposeRenderEffect? = null
}

val LocalLiquidGlassBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }

@Composable
fun rememberLiquidGlassBackdropState(): LiquidGlassBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidGlassBackdropState(layer) }
}

@Composable
fun ProvideLiquidGlassBackdrop(
    backdropState: LiquidGlassBackdropState,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdropState, content = content)
}

/**
 * Captures the sharp, UNBLURRED underlying background + scrolling content once per frame
 * so floating Liquid Glass bars can bend & disperse light cleanly around their rounded rims.
 */
fun Modifier.liquidGlassBackdropSource(
    backdropState: LiquidGlassBackdropState
): Modifier = this
    .onGloballyPositioned { coords ->
        backdropState.rootPosition = coords.positionInRoot()
    }
    .drawWithContent {
        if (size.width > 0f && size.height > 0f) {
            backdropState.sourceLayer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(backdropState.sourceLayer)
        } else {
            drawContent()
        }
    }

// AGSL optical liquid-lens shader: ZERO blur, real curved edge refraction + RGB prism split
private const val LIQUID_LENS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uRadius;
uniform float uRimWidth;
uniform float uRefract;
uniform float uDispersion;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = uSize * 0.5;
    float r = min(uRadius, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - halfSize;
    float d = sdRoundedBox(p, halfSize, r);

    if (d >= 0.0) {
        return content.eval(fragCoord);
    }

    float edgeDist = -d;
    // Fast path: interior pixels need zero refraction math or RGB splitting (3x fewer texture fetches)
    if (edgeDist >= uRimWidth) {
        return content.eval(fragCoord);
    }
    float rim = 1.0 - smoothstep(0.0, max(uRimWidth, 1.0), edgeDist);
    float curve = rim * rim;

    float2 q = abs(p) - halfSize + float2(r);
    float2 n = (q.x > 0.0 || q.y > 0.0)
        ? normalize(max(q, float2(0.0)))
        : (q.x > q.y ? float2(1.0, 0.0) : float2(0.0, 1.0));
    n *= float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);

    // Bend pixels cleanly inward along capsule curvature (lens magnification effect)
    float2 baseDisp = -n * (curve * uRefract);
    float2 maxCoord = max(uSize - float2(1.0), float2(1.0));
    float2 uvR = clamp(fragCoord + baseDisp * (1.0 + uDispersion), float2(0.0), maxCoord);
    float2 uvG = clamp(fragCoord + baseDisp, float2(0.0), maxCoord);
    float2 uvB = clamp(fragCoord + baseDisp * (1.0 - uDispersion), float2(0.0), maxCoord);

    half4 colR = content.eval(uvR);
    half4 colG = content.eval(uvG);
    half4 colB = content.eval(uvB);

    half3 rgb = half3(colR.r, colG.g, colB.b);
    return half4(rgb, colG.a);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildOpticalLensEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    rimWidthPx: Float,
    refractStrengthPx: Float,
    dispersionFactor: Float
): AndroidRenderEffect {
    shader.setFloatUniform("uSize", widthPx, heightPx)
    shader.setFloatUniform("uRadius", cornerRadiusPx)
    shader.setFloatUniform("uRimWidth", rimWidthPx)
    shader.setFloatUniform("uRefract", refractStrengthPx)
    shader.setFloatUniform("uDispersion", dispersionFactor)
    return AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
}

/**
 * Pure optical Liquid Glass surface modifier inspired directly by the reference bar:
 * - Crystal-clear transparent interior (NO opaque wash, NO blur)
 * - Borderless curved edge with live AGSL optical refraction (no white/silver/amber rim stroke)
 */
fun Modifier.liquidGlassSurface(
    shape: Shape = CircleShape,
    style: GlassStyle = GlassStyle.Regular,
    tintColor: Color? = null,
    isDark: Boolean = IsDarkMode,
    @Suppress("UNUSED_PARAMETER") borderWidth: Dp = 0.dp,
    pressed: Boolean = false,
    useBackdropTint: Boolean = false
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val w = size.width
        val h = size.height
        val cornerPx = (h * 0.5f).coerceAtLeast(1f)

        // 1. Ultra-clear translucent base (keeps refracted image & gradients razor-sharp)
        val bodyBrush = when (style) {
            GlassStyle.Obsidian -> {
                if (isDark) {
                    val base = tintColor ?: Color(0xFFF4F3F0)
                    Brush.verticalGradient(
                        listOf(
                            base.copy(alpha = 0.94f),
                            base.copy(alpha = 0.84f),
                            Color(0xFFE7E2D8).copy(alpha = 0.90f)
                        )
                    )
                } else {
                    val base = tintColor ?: Color(0xFF141518)
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF282A30).copy(alpha = 0.88f),
                            base.copy(alpha = 0.84f),
                            Color(0xFF0C0D10).copy(alpha = 0.90f)
                        )
                    )
                }
            }
            GlassStyle.Clear -> {
                if (isDark) {
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF14161B).copy(alpha = if (useBackdropTint) 0.16f else 0.34f),
                            Color(0xFF101216).copy(alpha = if (useBackdropTint) 0.08f else 0.20f),
                            Color(0xFF181B22).copy(alpha = if (useBackdropTint) 0.18f else 0.30f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (useBackdropTint) 0.18f else 0.48f),
                            Color.White.copy(alpha = if (useBackdropTint) 0.05f else 0.24f),
                            Color.White.copy(alpha = if (useBackdropTint) 0.14f else 0.36f)
                        )
                    )
                }
            }
            GlassStyle.Regular -> {
                if (isDark) {
                    val base = tintColor ?: Color(0xFF121419)
                    Brush.verticalGradient(
                        listOf(
                            base.copy(alpha = if (useBackdropTint) 0.18f else 0.42f),
                            base.copy(alpha = if (useBackdropTint) 0.08f else 0.26f),
                            Color(0xFF181A20).copy(alpha = if (useBackdropTint) 0.20f else 0.38f)
                        )
                    )
                } else {
                    val base = tintColor ?: Color.White
                    Brush.verticalGradient(
                        listOf(
                            base.copy(alpha = if (useBackdropTint) 0.22f else 0.56f),
                            base.copy(alpha = if (useBackdropTint) 0.06f else 0.30f),
                            base.copy(alpha = if (useBackdropTint) 0.16f else 0.44f)
                        )
                    )
                }
            }
        }

        // 2. Subtle transparent optical dispersion along bottom left curve (no white/silver/amber edge)
        val prismBandHeight = (h * 0.44f).coerceAtLeast(10f)
        val prismAlphaScale = when {
            style == GlassStyle.Obsidian && !isDark -> 0.36f
            style == GlassStyle.Obsidian && isDark -> 0.40f
            style == GlassStyle.Clear -> if (isDark) 0.42f else 0.52f
            else -> if (isDark) 0.48f else 0.64f
        }
        val prismHorizontalBrush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF8EA8FF).copy(alpha = 0.28f * prismAlphaScale), // Subtle periwinkle-blue hint
                0.22f to Color(0xFFB39DFF).copy(alpha = 0.16f * prismAlphaScale), // Soft lavender fade
                0.48f to Color.Transparent,
                1.00f to Color.Transparent
            ),
            startX = 0f,
            endX = w
        )
        // Soft vertical feather mask curving gently upward into clear glass
        val prismVerticalFade = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.56f to Color.Transparent,
                0.86f to (if (isDark) Color(0x14FFFFFF) else Color(0x1CFFFFFF)),
                1.00f to Color.Transparent
            ),
            startY = 0f,
            endY = h
        )

        // 3. Soft blue-violet left corner optical caustic (no white/silver right glow)
        val leftGlowR = (h * 0.90f).coerceAtLeast(18f)
        val leftGlowBrush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF8CA6FF).copy(alpha = 0.22f * prismAlphaScale),
                Color(0xFFB79CFF).copy(alpha = 0.10f * prismAlphaScale),
                Color.Transparent
            ),
            center = Offset(w * 0.10f, h * 0.96f),
            radius = leftGlowR
        )

        // 4. Very soft top catch-light without a hard white border
        val topMeniscusH = (h * 0.28f).coerceAtLeast(6f)
        val topMeniscus = Brush.verticalGradient(
            colors = if (style == GlassStyle.Obsidian && !isDark) {
                listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
            } else if (isDark && style != GlassStyle.Obsidian) {
                listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)
            } else {
                listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
            },
            startY = 0f,
            endY = topMeniscusH
        )

        val pressOverlay = if (isDark && style != GlassStyle.Obsidian) {
            Color.White.copy(alpha = 0.12f)
        } else if (style == GlassStyle.Obsidian && !isDark) {
            Color.White.copy(alpha = 0.14f)
        } else {
            Color.White.copy(alpha = 0.22f)
        }

        onDrawBehind {
            // Crystal body
            drawRect(brush = bodyBrush)

            // Soft feathered dispersion along lower left lens curvature
            drawRoundRect(
                brush = leftGlowBrush,
                topLeft = Offset(0f, 0f),
                size = Size(w, h),
                cornerRadius = CornerRadius(cornerPx, cornerPx)
            )
            drawRoundRect(
                brush = prismHorizontalBrush,
                topLeft = Offset(0f, (h - prismBandHeight * 0.44f).coerceAtLeast(0f)),
                size = Size(w.coerceAtLeast(1f), (prismBandHeight * 0.44f).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                alpha = 0.48f
            )
            drawRect(brush = prismVerticalFade)

            // Subtle upper specular sheen (no border line)
            drawRoundRect(
                brush = topMeniscus,
                topLeft = Offset.Zero,
                size = Size(w.coerceAtLeast(1f), topMeniscusH),
                cornerRadius = CornerRadius(cornerPx, cornerPx)
            )

            if (pressed) {
                drawRect(color = pressOverlay)
            }
        }
    }

/**
 * Interactive liquid glass spring-scale feedback.
 */
fun Modifier.liquidGlassClickable(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    onClick: () -> Unit
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassPressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Floating optical Liquid Glass bar matching the attached reference:
 * - ZERO foggy blur: center shows sharp unblurred background/content.
 * - On Android 13+ (API 33+) inside [ProvideLiquidGlassBackdrop], applies a real-time AGSL
 *   curved-rim lens refraction + RGB chromatic aberration shader directly to the scrolling content!
 * - Borderless translucent finish with a subtle optical lower-left glow.
 */
@Composable
fun LiquidGlassBar(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    style: GlassStyle = GlassStyle.Regular,
    @Suppress("UNUSED_PARAMETER") blurRadius: Dp = 0.dp,
    borderWidth: Dp = 1.dp,
    tintColor: Color? = null,
    isInteractive: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val backdrop = LocalLiquidGlassBackdrop.current
    val isDark = IsDarkMode
    val lensCache = remember { CachedLensState() }
    val interactionSource = remember { MutableInteractionSource() }
    val isInteractiveBar = isInteractive || onClick != null
    val isPressed = if (isInteractiveBar) {
        val p by interactionSource.collectIsPressedAsState()
        p
    } else false
    val pressScale = if (isInteractive) {
        val s by animateFloatAsState(
            targetValue = if (isPressed) 0.96f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "glassBarScale"
        )
        s
    } else 1f

    val lensShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_LENS_AGSL) }.getOrNull()
        } else null
    }
    val useRealRefraction = backdrop != null && lensShader != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        style != GlassStyle.Obsidian

    val outerMod = modifier
        .then(
            if (isInteractive) {
                Modifier.graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            } else Modifier
        )
        .onGloballyPositioned { coords ->
            lensCache.rootPosition = coords.positionInRoot()
        }
        .clip(shape)
        .let { m ->
            if (onClick != null) {
                m.clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onClick
                )
            } else m
        }

    Box(modifier = outerMod, contentAlignment = contentAlignment) {
        // 1. Live unblurred optical lens refraction + RGB chromatic edge dispersion (API 33+)
        if (useRealRefraction && backdrop != null && lensShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val w = size.width
                        val h = size.height
                        if (w > 1f && h > 1f) {
                            if (w != lensCache.lastW || h != lensCache.lastH || lensCache.cachedEffect == null) {
                                val cornerPx = (h * 0.5f).coerceAtLeast(1f)
                                val rimWidthPx = (h * 0.30f).coerceAtLeast(14f)
                                val refractPx = 15.dp.toPx()
                                lensCache.lastW = w
                                lensCache.lastH = h
                                lensCache.cachedEffect = buildOpticalLensEffect(
                                    shader = lensShader,
                                    widthPx = w,
                                    heightPx = h,
                                    cornerRadiusPx = cornerPx,
                                    rimWidthPx = rimWidthPx,
                                    refractStrengthPx = refractPx,
                                    dispersionFactor = 0.42f
                                ).asComposeRenderEffect()
                            }
                            renderEffect = lensCache.cachedEffect
                        }
                    }
                    .drawWithCache {
                        onDrawBehind {
                            // Reading scroll tick triggers live refraction on every scroll frame
                            backdrop.scrollTickProvider()
                            val layerSize = backdrop.sourceLayer.size
                            if (layerSize.width > 0 && layerSize.height > 0) {
                                val dx = backdrop.rootPosition.x - lensCache.rootPosition.x
                                val dy = backdrop.rootPosition.y - lensCache.rootPosition.y
                                translate(left = dx, top = dy) {
                                    drawLayer(backdrop.sourceLayer)
                                }
                            }
                        }
                    }
            )
        }

        // 2. Borderless crystal-clear body with subtle optical sheen
        Box(
            modifier = Modifier
                .matchParentSize()
                .liquidGlassSurface(
                    shape = shape,
                    style = style,
                    tintColor = tintColor,
                    isDark = isDark,
                    borderWidth = borderWidth,
                    pressed = isInteractive && isPressed,
                    useBackdropTint = useRealRefraction
                )
        )

        // 3. Razor-sharp foreground icons and labels
        content()
    }
}

/**
 * Borderless stroke helper kept for API compatibility with zero visible rim.
 */
@Composable
fun liquidGlassBorderStroke(
    @Suppress("UNUSED_PARAMETER") width: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") style: GlassStyle = GlassStyle.Regular
): BorderStroke = BorderStroke(
    width = 0.dp,
    color = Color.Transparent
)
