package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryInfo
import com.example.ui.theme.GlassBg
import com.example.ui.theme.GlassBgCompact
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.MeshBase
import com.example.ui.theme.MeshBlush
import com.example.ui.theme.MeshLavender
import com.example.ui.theme.MeshOrchid
import com.example.ui.theme.MeshPeach
import com.example.ui.theme.MeshPeriwinkle
import com.example.ui.theme.MeshSky
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TrackBg

@Composable
fun MeshGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = IsDarkMode
    val base = MeshBase
    val periwinkle = MeshPeriwinkle
    val lavender = MeshLavender
    val peach = MeshPeach
    val blush = MeshBlush
    val sky = MeshSky
    val orchid = MeshOrchid

    // Single lightweight transition smoothly drifting 5 GPU-cached atmospheric gradient pools
    val infinite = rememberInfiniteTransition(label = "editorialMeshDrift")
    val driftA by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "meshDriftA"
    )
    val driftB by infinite.animateFloat(
        initialValue = 1f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "meshDriftB"
    )

    Box(modifier = modifier.fillMaxSize()) {
        androidx.compose.runtime.key(isDark) {
            // Single lightweight GPU draw pass replacing 6 stacked full-screen Box layers
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val maxDim = maxOf(w, h)
                        val baseBrush = Brush.verticalGradient(
                            if (isDark) listOf(Color(0xFF141114), base, Color(0xFF0E0C13))
                            else listOf(base, Color(0xFFF3ECF6), Color(0xFFE6EEFA))
                        )
                        val c1 = if (isDark) Offset(w * 0.44f, h * 0.06f) else Offset(w * 0.14f, h * 0.10f)
                        val r1 = maxDim * (if (isDark) 0.58f else 0.56f)
                        val b1 = Brush.radialGradient(
                            listOf(periwinkle.copy(alpha = if (isDark) 0.92f else 0.95f), Color.Transparent),
                            c1, r1
                        )
                        val c2 = if (isDark) Offset(w * 0.16f, h * 0.24f) else Offset(w * 0.54f, h * 0.16f)
                        val r2 = maxDim * 0.54f
                        val b2 = Brush.radialGradient(
                            listOf(peach.copy(alpha = if (isDark) 0.85f else 0.96f), Color.Transparent),
                            c2, r2
                        )
                        val c3 = Offset(w * 0.82f, h * 0.50f)
                        val r3 = maxDim * 0.58f
                        val b3 = Brush.radialGradient(
                            listOf(blush.copy(alpha = if (isDark) 0.86f else 0.92f), Color.Transparent),
                            c3, r3
                        )
                        val c4 = Offset(w * 0.14f, h * 0.80f)
                        val r4 = maxDim * 0.60f
                        val b4 = Brush.radialGradient(
                            listOf(sky.copy(alpha = if (isDark) 0.90f else 0.92f), Color.Transparent),
                            c4, r4
                        )
                        val c5 = Offset(w * 0.78f, h * 0.88f)
                        val r5 = maxDim * 0.56f
                        val b5 = Brush.radialGradient(
                            listOf(
                                (if (isDark) lavender else orchid).copy(alpha = if (isDark) 0.88f else 0.90f),
                                Color.Transparent
                            ),
                            c5, r5
                        )
                        onDrawBehind {
                            val a = driftA
                            val b = driftB
                            drawRect(brush = baseBrush)
                            withTransform({
                                translate(left = w * (0.10f * a), top = h * (0.06f * b))
                                scale(1f + 0.06f * a, 1f + 0.06f * a, pivot = c1)
                            }) { drawCircle(brush = b1, center = c1, radius = r1) }
                            withTransform({
                                translate(left = w * (-0.11f * a), top = h * (0.07f * a))
                                scale(1f + 0.07f * b, 1f + 0.07f * b, pivot = c2)
                            }) { drawCircle(brush = b2, center = c2, radius = r2) }
                            withTransform({
                                translate(left = w * (0.12f * b), top = h * (-0.08f * a))
                            }) { drawCircle(brush = b3, center = c3, radius = r3) }
                            withTransform({
                                translate(left = w * (0.10f * a), top = h * (-0.06f * b))
                                scale(1f - 0.05f * a, 1f - 0.05f * a, pivot = c4)
                            }) { drawCircle(brush = b4, center = c4, radius = r4) }
                            withTransform({
                                translate(left = w * (-0.09f * b), top = h * (-0.07f * a))
                            }) { drawCircle(brush = b5, center = c5, radius = r5) }
                        }
                    }
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    backgroundColor: Color = GlassBg,
    borderColor: Color = GlassBorder,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    // Editorial frosted glass window style matching Light & Dark reference overview screenshots:
    // soft translucent wash revealing the atmospheric gradient beneath + crisp 1dp hairline rim.
    val isDark = IsDarkMode
    val cardModifier = modifier
        .clip(shape)
        .drawWithCache {
            val windowWash = Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(
                        backgroundColor.copy(alpha = (backgroundColor.alpha + 0.08f).coerceAtMost(0.92f)),
                        backgroundColor,
                        backgroundColor.copy(alpha = (backgroundColor.alpha - 0.06f).coerceAtLeast(0.42f))
                    )
                } else {
                    listOf(
                        backgroundColor.copy(alpha = (backgroundColor.alpha + 0.14f).coerceAtMost(0.84f)),
                        backgroundColor,
                        backgroundColor.copy(alpha = (backgroundColor.alpha - 0.08f).coerceAtLeast(0.34f))
                    )
                }
            )
            onDrawBehind {
                drawRect(brush = windowWash)
            }
        }
        .border(width = 1.dp, color = borderColor, shape = shape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
        .padding(contentPadding)

    Column(modifier = cardModifier, content = content)
}

@Composable
fun GlassCompactTile(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isDark = IsDarkMode
    val fill = when {
        selected -> if (isDark) Color(0x36FFFFFF) else Color(0xCCFFFFFF)
        isPressed -> if (isDark) Color(0x28FFFFFF) else Color(0xAAFFFFFF)
        else -> GlassBgCompact
    }
    val rim = when {
        selected -> InkPrimary.copy(alpha = if (isDark) 0.45f else 0.30f)
        else -> GlassBorder.copy(alpha = if (isDark) 0.85f else 0.90f)
    }

    val tileMod = modifier
        .clip(shape)
        .background(fill)
        .border(width = if (selected) 1.2.dp else 1.dp, color = rim, shape = shape)
        .let { m ->
            if (onClick != null) {
                m.liquidGlassClickable(
                    interactionSource = interactionSource,
                    pressedScale = 0.97f,
                    onClick = onClick
                )
            } else m
        }
        .padding(contentPadding)

    Column(modifier = tileMod, content = content)
}

@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    leadingText: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val contentColor = if (selected) OnInk else InkPrimary

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .liquidGlassSurface(
                shape = CircleShape,
                style = if (selected) GlassStyle.Obsidian else GlassStyle.Clear,
                borderWidth = 1.dp,
                pressed = isPressed
            )
            .liquidGlassClickable(
                interactionSource = interactionSource,
                pressedScale = 0.95f,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingText != null) {
                Text(text = leadingText, fontSize = 11.5.sp, color = contentColor)
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassStyle = GlassStyle.Obsidian,
    shape: Shape = CircleShape,
    contentPadding: PaddingValues = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .liquidGlassSurface(
                shape = shape,
                style = style,
                borderWidth = 1.dp,
                pressed = isPressed
            )
            .liquidGlassClickable(
                interactionSource = interactionSource,
                pressedScale = 0.96f,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

fun categoryIconVector(iconName: String): ImageVector = when (iconName) {
    "home" -> Icons.Outlined.Home
    "utensils" -> Icons.Outlined.Restaurant
    "bag" -> Icons.Outlined.ShoppingBag
    "ticket" -> Icons.Outlined.ConfirmationNumber
    "bus" -> Icons.Outlined.DirectionsBus
    "fuel" -> Icons.Outlined.LocalGasStation
    "repeat" -> Icons.Outlined.Autorenew
    "piggy" -> Icons.Outlined.Savings
    "trend" -> Icons.Outlined.TrendingUp
    "wallet" -> Icons.Outlined.AccountBalanceWallet
    "briefcase" -> Icons.Outlined.WorkOutline
    "handshake" -> Icons.Outlined.AttachMoney
    "plane" -> Icons.Outlined.Flight
    "shield" -> Icons.Outlined.Shield
    "laptop" -> Icons.Outlined.LaptopMac
    "heart" -> Icons.Outlined.FavoriteBorder
    "cloud" -> Icons.Outlined.Cloud
    "dumbbell" -> Icons.Outlined.FitnessCenter
    "receipt" -> Icons.Outlined.ReceiptLong
    else -> Icons.Outlined.ShoppingBag
}

@Composable
fun CategoryIconBox(
    info: CategoryInfo,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    cornerRadius: Dp = 11.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(info.bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = categoryIconVector(info.iconName),
            contentDescription = info.label,
            tint = info.color,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) InkPrimary else TrackBg,
        animationSpec = spring(),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 17.dp else 2.dp,
        animationSpec = spring(),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onCheckedChange),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(23.dp)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(if (checked) OnInk else Color.White)
            )
        }
    }
}

@Composable
fun AnimatedToastBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        LiquidGlassBar(
            shape = CircleShape,
            style = GlassStyle.Obsidian,
            blurRadius = 18.dp,
            borderWidth = 1.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(PositiveEmerald)
                )
                Text(
                    text = message.orEmpty(),
                    color = OnInk,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
