package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.ui.i18n.tr
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VelaBrandIce
import com.example.ui.theme.VelaBrandMint
import com.example.ui.theme.VelaBrandNavy
import com.example.ui.theme.VelaBrandTeal

/**
 * Crisp vector Vela sailboat mark matching the design system screenshots.
 */
@Composable
fun VelaSailboatIcon(
    modifier: Modifier = Modifier,
    showWave: Boolean = true,
    monochromeLight: Boolean = false,
    onLightBackground: Boolean = false
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accentSail = if (isDark) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.secondaryContainer
    val waveAccent = MaterialTheme.colorScheme.secondary
    val lightPrimary = MaterialTheme.colorScheme.primary
    val lightSecondary = MaterialTheme.colorScheme.secondary
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val leftSailColor = when {
            onLightBackground -> lightSecondary
            monochromeLight -> Color(0xFFBFECE6)
            else -> accentSail
        }
        val rightSailColor = if (onLightBackground) lightPrimary else Color.White
        val hullColor = when {
            onLightBackground -> lightPrimary.copy(alpha = 0.88f)
            monochromeLight -> Color.White
            else -> VelaBrandIce
        }
        val waveColor = waveAccent

        // Left smaller sail
        val leftSail = Path().apply {
            moveTo(w * 0.46f, h * 0.16f)
            lineTo(w * 0.46f, h * 0.62f)
            lineTo(w * 0.25f, h * 0.62f)
            quadraticTo(w * 0.30f, h * 0.36f, w * 0.46f, h * 0.16f)
            close()
        }
        drawPath(path = leftSail, color = leftSailColor)

        // Right taller sail
        val rightSail = Path().apply {
            moveTo(w * 0.51f, h * 0.10f)
            lineTo(w * 0.51f, h * 0.62f)
            lineTo(w * 0.76f, h * 0.62f)
            quadraticTo(w * 0.72f, h * 0.32f, w * 0.51f, h * 0.10f)
            close()
        }
        drawPath(path = rightSail, color = rightSailColor)

        // Hull
        val hull = Path().apply {
            moveTo(w * 0.18f, h * 0.68f)
            lineTo(w * 0.82f, h * 0.68f)
            quadraticTo(w * 0.72f, h * 0.82f, w * 0.50f, h * 0.82f)
            quadraticTo(w * 0.28f, h * 0.82f, w * 0.18f, h * 0.68f)
            close()
        }
        drawPath(path = hull, color = hullColor)

        // Gentle wave underneath
        if (showWave) {
            val wave = Path().apply {
                moveTo(w * 0.12f, h * 0.89f)
                cubicTo(
                    w * 0.30f, h * 0.81f,
                    w * 0.45f, h * 0.96f,
                    w * 0.64f, h * 0.90f
                )
                quadraticTo(w * 0.77f, h * 0.86f, w * 0.88f, h * 0.89f)
            }
            drawPath(
                path = wave,
                color = waveColor,
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun VelaBadge(
    size: Dp = 44.dp,
    showWave: Boolean = false,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer,
    cornerRadius: Dp = size / 2,
    borderColor: Color? = null,
    onLightBackground: Boolean = false
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(backgroundColor)
            .then(
                if (borderColor != null) Modifier.border(1.5.dp, borderColor, shape)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        VelaSailboatIcon(
            modifier = Modifier.size(size * 0.62f),
            showWave = showWave,
            onLightBackground = onLightBackground
        )
    }
}

/**
 * Gives any button, icon, or card a subtle damped grow effect whenever it is pressed or selected.
 * The soft round/pill translucent fill is drawn once, cleanly inside bounds, via LocalIndication.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.95f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceAnimations = LocalReduceAnimations.current
    if (reduceAnimations) {
        return@composed this
    }
    var pulseActive by remember(interactionSource) { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            pulseActive = true
        } else if (pulseActive) {
            delay(18L)
            pulseActive = false
        }
    }

    val active = isPressed || pulseActive
    val growTarget = when {
        pressedScale <= 0.93f -> 1.06f
        pressedScale <= 0.96f -> 1.03f
        else -> 1.015f
    }

    val scale by animateFloatAsState(
        targetValue = if (active) growTarget else 1f,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = if (active) 1200f else 900f
        ),
        label = "vela_grow_scale"
    )

    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun ThemeToggleButton(
    themeMode: ThemeMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = themeMode == ThemeMode.DARK
    val interactionSource = remember { MutableInteractionSource() }
    val glass = rememberVelaGlassStyle(
        fallbackColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White,
        isHighlighted = false,
        strong = true
    )
    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = glass.containerColor,
        border = glass.borderStroke ?: androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.65f)
        ),
        interactionSource = interactionSource,
        modifier = modifier
            .size(48.dp)
            .velaInteractiveShadow(
                interactionSource = interactionSource,
                shape = CircleShape,
                restElevation = 7.dp,
                pressedElevation = 2.dp
            )
            .pressScale(interactionSource, 0.91f)
            .testTag("theme_toggle_button")
    ) {
        Box(
            modifier = if (glass.fillBrush != null) Modifier.background(glass.fillBrush, CircleShape) else Modifier,
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = if (isDark) tr("Ativar tema claro", "Enable light theme") else tr("Ativar tema escuro", "Enable dark theme"),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun TabCounterButton(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    withCircleBackground: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val anchors = LocalVelaTransitionAnchors.current
    val label = if (count > 99) ":D" else count.toString()
    if (withCircleBackground) {
        val glass = rememberVelaGlassStyle(
            fallbackColor = containerColor.takeIf { it != Color.Transparent }
                ?: MaterialTheme.colorScheme.surfaceContainerLowest,
            isHighlighted = false,
            strong = true
        )
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = glass.containerColor,
            border = glass.borderStroke,
            interactionSource = interactionSource,
            modifier = modifier
                .size(48.dp)
                .velaInteractiveShadow(
                    interactionSource = interactionSource,
                    shape = CircleShape,
                    restElevation = 7.dp,
                    pressedElevation = 2.dp
                )
                .pressScale(interactionSource, 0.91f)
                .testTag("tabs_counter_button")
        ) {
            Box(
                modifier = if (glass.fillBrush != null) Modifier.background(glass.fillBrush, CircleShape) else Modifier,
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .onGloballyPositioned { coords ->
                            if (coords.isAttached) anchors.tabButtonRect = coords.boundsInRoot()
                        }
                        .border(1.8.dp, contentColor, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (label.length >= 2) 10.sp else 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = contentColor
                    )
                }
            }
        }
    } else {
        IconButton(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier
                .size(48.dp)
                .velaGlassButton(shape = CircleShape, isHighlighted = false)
                .pressScale(interactionSource, 0.90f)
                .testTag("tabs_counter_button")
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) anchors.tabButtonRect = coords.boundsInRoot()
                    }
                    .border(1.8.dp, contentColor, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (label.length >= 2) 10.sp else 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor
                )
            }
        }
    }
}
