package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DoctorCareTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Rich multi-layered gradient + ambient radial color mesh so frosted/liquid glass bars
 * stay visibly vibrant both at rest and as content scrolls underneath.
 */
@Composable
fun DoctorCareBackdrop(
    modifier: Modifier = Modifier,
    isAdminTheme: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = DoctorCareTheme.palette
    val topColor = if (isAdminTheme) palette.adminBgTop else palette.backgroundTop
    val midColor = if (isAdminTheme) palette.adminBgMid else palette.backgroundMid
    val bottomColor = if (isAdminTheme) palette.adminBgBottom else palette.backgroundBottom
    val orb1 = palette.orbPrimary
    val orb2 = palette.orbSecondary
    val orb3 = palette.orbAccent

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val verticalBg = Brush.verticalGradient(
                    colors = listOf(topColor, midColor, bottomColor)
                )
                val center1 = Offset(size.width * 0.88f, size.height * 0.14f)
                val radius1 = (size.minDimension * 0.72f).coerceAtLeast(1f)
                val brush1 = Brush.radialGradient(
                    colors = listOf(orb1, Color.Transparent),
                    center = center1,
                    radius = radius1
                )
                val center2 = Offset(size.width * 0.12f, size.height * 0.82f)
                val radius2 = (size.minDimension * 0.78f).coerceAtLeast(1f)
                val brush2 = Brush.radialGradient(
                    colors = listOf(orb2, Color.Transparent),
                    center = center2,
                    radius = radius2
                )
                val center3 = Offset(size.width * 0.55f, size.height * 0.48f)
                val radius3 = (size.minDimension * 0.65f).coerceAtLeast(1f)
                val brush3 = Brush.radialGradient(
                    colors = listOf(orb3, Color.Transparent),
                    center = center3,
                    radius = radius3
                )
                onDrawBehind {
                    drawRect(brush = verticalBg)
                    drawCircle(brush = brush1, center = center1, radius = radius1)
                    drawCircle(brush = brush2, center = center2, radius = radius2)
                    drawCircle(brush = brush3, center = center3, radius = radius3)
                }
            },
        content = content
    )
}

/**
 * Reusable frosted / liquid glass surface:
 * - Translucent tint (rgba(255,255,255,0.55) light / rgba(20,25,35,0.55) dark)
 * - 20.dp real-time backdrop blur via Haze
 * - Subtle light border + soft drop shadow + crisp inner top specular highlight
 */
@Composable
fun LiquidGlassSurface(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    cornerRadiusHint: Dp = 36.dp,
    shadowElevation: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = DoctorCareTheme.palette
    val hazeStyle = remember(
        palette.isDark,
        palette.glassBackdropBase,
        palette.glassTint,
        palette.glassFallbackTint
    ) {
        HazeStyle(
            backgroundColor = palette.glassBackdropBase,
            tints = listOf(HazeTint(color = palette.glassTint)),
            blurRadius = 20.dp,
            noiseFactor = 0f,
            fallbackTint = HazeTint(color = palette.glassFallbackTint)
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = palette.glassShadow,
                spotColor = palette.glassShadow
            )
            .clip(shape)
            .hazeEffect(state = hazeState, style = hazeStyle)
            .border(width = 1.dp, color = palette.glassBorder, shape = shape)
            .drawWithCache {
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        palette.glassSheenTop,
                        Color.Transparent,
                        Color.Transparent
                    )
                )
                val strokeWidthPx = 1.25.dp.toPx()
                val inset = strokeWidthPx * 0.85f
                val cornerPx = if (shape == CircleShape) {
                    size.height / 2f
                } else {
                    cornerRadiusHint.toPx().coerceAtMost(size.minDimension / 2f)
                }
                val highlightBrush = Brush.verticalGradient(
                    colors = listOf(
                        palette.glassTopHighlight,
                        palette.glassTopHighlight.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = (size.height * 0.42f).coerceAtLeast(8.dp.toPx())
                )
                val rectSize = Size(
                    width = (size.width - inset * 2f).coerceAtLeast(0f),
                    height = (size.height - inset * 2f).coerceAtLeast(0f)
                )
                val rectCorner = CornerRadius(
                    (cornerPx - inset).coerceAtLeast(0f),
                    (cornerPx - inset).coerceAtLeast(0f)
                )
                val highlightStroke = Stroke(width = strokeWidthPx)

                onDrawWithContent {
                    drawRect(brush = sheenBrush)
                    drawContent()
                    drawRoundRect(
                        brush = highlightBrush,
                        topLeft = Offset(inset, inset),
                        size = rectSize,
                        cornerRadius = rectCorner,
                        style = highlightStroke
                    )
                }
            },
        content = content
    )
}

data class GlassNavDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val selected: Boolean,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Floating pill liquid-glass bottom navigation bar with tinted active pill indicator
 * and >= 48dp interactive touch targets.
 */
@Composable
fun LiquidGlassBottomNavBar(
    hazeState: HazeState,
    destinations: List<GlassNavDestination>,
    modifier: Modifier = Modifier
) {
    val palette = DoctorCareTheme.palette

    LiquidGlassSurface(
        hazeState = hazeState,
        shape = CircleShape,
        modifier = modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { item ->
                val pillBg by animateColorAsState(
                    targetValue = if (item.selected) palette.glassActivePillBg else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "glassNavPillBg"
                )
                val pillBorder by animateColorAsState(
                    targetValue = if (item.selected) palette.glassActivePillBorder else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "glassNavPillBorder"
                )
                val contentTint by animateColorAsState(
                    targetValue = if (item.selected) palette.glassActiveContent else palette.glassInactiveContent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "glassNavTint"
                )
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 54.dp)
                        .clip(CircleShape)
                        .background(pillBg, CircleShape)
                        .border(1.dp, pillBorder, CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = palette.glassActiveContent),
                            onClick = item.onClick
                        )
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                        .testTag(item.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = contentTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating pill liquid-glass top header container.
 */
@Composable
fun LiquidGlassTopHeader(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassSurface(
        hazeState = hazeState,
        shape = CircleShape,
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            content = content
        )
    }
}
