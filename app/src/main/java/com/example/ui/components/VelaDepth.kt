package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Soft dynamic shadow tinted with the active theme/accent palette.
 * Adapts automatically between Light and Dark themes for physical depth without harsh borders.
 */
fun Modifier.velaBlockShadow(
    shape: Shape,
    elevation: Dp = 10.dp,
    intensity: Float = 1f,
    clip: Boolean = false
): Modifier = composed {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val primaryColor = MaterialTheme.colorScheme.primary
    val shadowColors = remember(surfaceColor, primaryColor, intensity) {
        val isDark = surfaceColor.luminance() < 0.5f
        val ambient = if (isDark) {
            Color.Black.copy(alpha = (0.72f * intensity).coerceIn(0f, 1f))
        } else {
            primaryColor.copy(alpha = (0.18f * intensity).coerceIn(0f, 1f))
        }
        val spot = if (isDark) {
            Color.Black.copy(alpha = (0.80f * intensity).coerceIn(0f, 1f))
        } else {
            primaryColor.copy(alpha = (0.26f * intensity).coerceIn(0f, 1f))
        }
        ambient to spot
    }
    this.shadow(
        elevation = elevation,
        shape = shape,
        clip = clip,
        ambientColor = shadowColors.first,
        spotColor = shadowColors.second
    )
}

/**
 * Press-reactive dynamic shadow that smoothly compresses when the user touches a button or card,
 * pairing naturally with Modifier.pressScale(...).
 */
fun Modifier.velaInteractiveShadow(
    interactionSource: MutableInteractionSource,
    shape: Shape,
    restElevation: Dp = 10.dp,
    pressedElevation: Dp = 2.dp,
    intensity: Float = 1f,
    clip: Boolean = false
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceAnimations = LocalReduceAnimations.current
    val targetElevation = if (isPressed) pressedElevation else restElevation
    val animatedElevation by if (reduceAnimations) {
        androidx.compose.runtime.rememberUpdatedState(targetElevation)
    } else {
        animateDpAsState(
            targetValue = targetElevation,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessHigh
            ),
            label = "dynamic_shadow_elevation"
        )
    }
    this.velaBlockShadow(
        shape = shape,
        elevation = animatedElevation,
        intensity = if (isPressed) intensity * 0.72f else intensity,
        clip = clip
    )
}

/**
 * Lightweight, zero-blur frosted glass styling activated strictly when the special
 * Preto e Cinza (OBSIDIAN) theme is active. Uses cached translucent gradients and
 * crisp specular silver rims so it runs at full display refresh rate.
 */
data class VelaGlassStyle(
    val isActive: Boolean,
    val fillBrush: androidx.compose.ui.graphics.Brush?,
    val borderStroke: androidx.compose.foundation.BorderStroke?,
    val containerColor: Color
)

@Composable
fun rememberVelaGlassStyle(
    fallbackColor: Color,
    isHighlighted: Boolean = false,
    strong: Boolean = false
): VelaGlassStyle {
    val isGlass = com.example.ui.theme.LocalIsGlassTheme.current
    val surface = MaterialTheme.colorScheme.surface
    return remember(isGlass, surface, fallbackColor, isHighlighted, strong) {
        if (!isGlass) {
            VelaGlassStyle(
                isActive = false,
                fillBrush = null,
                borderStroke = null,
                containerColor = fallbackColor
            )
        } else {
            val isDark = surface.luminance() < 0.5f
            val fill = if (isDark) {
                val topAlpha = when {
                    isHighlighted -> 0.24f
                    strong -> 0.20f
                    else -> 0.14f
                }
                val bottomAlpha = when {
                    isHighlighted -> 0.10f
                    strong -> 0.08f
                    else -> 0.05f
                }
                androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topAlpha),
                        Color(0xFF8A8A94).copy(alpha = bottomAlpha + 0.04f),
                        Color.White.copy(alpha = bottomAlpha)
                    )
                )
            } else {
                val topAlpha = if (isHighlighted) 0.88f else 0.76f
                val bottomAlpha = if (isHighlighted) 0.54f else 0.42f
                androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topAlpha),
                        Color(0xFFC8C8D0).copy(alpha = bottomAlpha),
                        Color.White.copy(alpha = 0.62f)
                    )
                )
            }
            val border = androidx.compose.foundation.BorderStroke(
                width = if (isHighlighted) 1.25.dp else 1.dp,
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = if (isHighlighted) 0.52f else 0.34f),
                            Color.White.copy(alpha = 0.10f),
                            Color(0xFFA8A8B2).copy(alpha = if (isHighlighted) 0.34f else 0.20f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.95f),
                            Color(0xFF52525B).copy(alpha = if (isHighlighted) 0.38f else 0.22f),
                            Color.White.copy(alpha = 0.70f)
                        )
                    }
                )
            )
            val tintBase = if (isDark) {
                Color.White.copy(alpha = if (isHighlighted) 0.16f else if (strong) 0.13f else 0.09f)
            } else {
                Color.White.copy(alpha = if (isHighlighted) 0.72f else if (strong) 0.64f else 0.54f)
            }
            VelaGlassStyle(
                isActive = true,
                fillBrush = fill,
                borderStroke = border,
                containerColor = tintBase
            )
        }
    }
}

fun Modifier.velaGlassButton(
    shape: Shape = androidx.compose.foundation.shape.CircleShape,
    isHighlighted: Boolean = false
): Modifier = composed {
    val isGlass = com.example.ui.theme.LocalIsGlassTheme.current
    if (!isGlass) return@composed this
    val glass = rememberVelaGlassStyle(
        fallbackColor = Color.Transparent,
        isHighlighted = isHighlighted,
        strong = true
    )
    this
        .clip(shape)
        .then(if (glass.fillBrush != null) Modifier.background(glass.fillBrush, shape) else Modifier)
        .then(if (glass.borderStroke != null) Modifier.border(glass.borderStroke, shape) else Modifier)
}

fun Modifier.velaGlassRimOnly(
    shape: Shape
): Modifier = composed {
    val isGlass = com.example.ui.theme.LocalIsGlassTheme.current
    if (!isGlass) return@composed this
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val borderBrush = remember(isDark) {
        androidx.compose.ui.graphics.Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.10f),
                    Color(0xFFA8A8B2).copy(alpha = 0.24f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.94f),
                    Color(0xFF52525B).copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.68f)
                )
            }
        )
    }
    this.border(width = 1.dp, brush = borderBrush, shape = shape)
}

