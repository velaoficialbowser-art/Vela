package com.example.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ui.theme.VelaBrandIce
import com.example.ui.theme.VelaBrandMint
import com.example.ui.theme.VelaBrandNavy
import com.example.ui.theme.VelaBrandTeal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

object VelaMotionConfig {
    @Volatile
    var reduceAnimations: Boolean = false
}

val LocalReduceAnimations = staticCompositionLocalOf { false }

/**
 * Centralized high-refresh-rate motion tokens giving every entry, exit, and expansion
 * in Vela crisp 120Hz/144Hz fluidity without long lingering spring tails.
 */
object VelaMotion {
    val DampedSlideSpec = tween<IntOffset>(
        durationMillis = 180,
        easing = FastOutSlowInEasing
    )
    val DampedFloatSpec = tween<Float>(
        durationMillis = 170,
        easing = FastOutSlowInEasing
    )
    val DampedExpandSpec = tween<Float>(
        durationMillis = 200,
        easing = FastOutSlowInEasing
    )
    val DampedCollapseSpec = tween<Float>(
        durationMillis = 165,
        easing = FastOutSlowInEasing
    )
    val DampedBounceSpec = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 520f
    )
    val DampedSizeSpec = tween<IntSize>(
        durationMillis = 190,
        easing = FastOutSlowInEasing
    )
}

private const val VELA_ROUTE_SCRIM_MAX_ALPHA = 0.22f
private const val VELA_ROUTE_EDGE_SHADOW_MAX_ALPHA = 0.16f
private const val VELA_ROUTE_BG_MIN_SCALE = 0.95f

/**
 * Holds live window/root bounds for shared-bounds transitions between the tab counter square,
 * tab cards, and full-screen views without coupling screen signatures.
 */
class VelaTransitionAnchors {
    var tabButtonRect: Rect? = null
    var activeTabCardRect: Rect? = null
    var selectedTabCardRect: Rect? = null
}

val LocalVelaTransitionAnchors = staticCompositionLocalOf { VelaTransitionAnchors() }

/**
 * Shared frame-synced state driving the entire bottom navigation dock rising upward with
 * damped spring physics when the Vela menu opens.
 */
class VelaDockLiftState {
    var progress by mutableFloatStateOf(0f)
    var menuHeightPx by mutableIntStateOf(0)
    var dockHeightPx by mutableIntStateOf(0)
    var navBarInsetPx by mutableIntStateOf(0)
    var isBottomDockLifted by mutableStateOf(false)
    var isIncognitoDock by mutableStateOf(false)
    var isDragging by mutableStateOf(false)
    var pullPreviewOffsetPx by mutableFloatStateOf(0f)
    var elasticOvershootPx by mutableFloatStateOf(0f)
    var onOpenMenu: () -> Unit = {}
    var onDismissMenu: () -> Unit = {}

    val effectiveRisePx: Float
        get() = (menuHeightPx - navBarInsetPx).coerceAtLeast(0).toFloat()

    val dockTranslationY: Float
        get() = if (isBottomDockLifted) {
            val p = progress.coerceIn(0f, 1f)
            (-p * effectiveRisePx) + pullPreviewOffsetPx + elasticOvershootPx
        } else {
            0f
        }

    val scrimAlpha: Float
        get() = 0.52f * progress.coerceIn(0f, 1f)

    fun computeElasticOvershootPx(overPx: Float, maxElasticPx: Float): Float {
        if (overPx <= 0f || maxElasticPx <= 0f) return 0f
        return -(maxElasticPx * (overPx / (overPx + maxElasticPx * 1.45f)))
    }
}

val LocalVelaDockLift = staticCompositionLocalOf { VelaDockLiftState() }

/**
 * Global press/selection indication giving every clickable icon, button, and control
 * a lively damped grow effect framed inside a soft rounded highlight area.
 */
data class VelaRoundedPressIndication(
    private val highlightColor: Color
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        VelaRoundedPressNode(interactionSource, highlightColor)

    override fun hashCode(): Int = highlightColor.hashCode()

    override fun equals(other: Any?): Boolean =
        other is VelaRoundedPressIndication && other.highlightColor == highlightColor
}

private class VelaRoundedPressNode(
    private val interactionSource: InteractionSource,
    private val highlightColor: Color
) : Modifier.Node(), DrawModifierNode {
    private var pressAnimJob: Job? = null
    private var progress = 0f
    private var isPressed = false
    private var isFocusedOrHovered = false
    private var pressStartTimeMs = 0L

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        isPressed = true
                        pressStartTimeMs = System.currentTimeMillis()
                        VelaHaptics.click()
                        animateTo(target = 1f, holdBeforeRelease = false)
                    }
                    is PressInteraction.Release,
                    is PressInteraction.Cancel -> {
                        isPressed = false
                        val elapsed = System.currentTimeMillis() - pressStartTimeMs
                        val waitMs = (24L - elapsed).coerceAtLeast(0L)
                        animateTo(
                            target = if (isFocusedOrHovered) 0.55f else 0f,
                            holdBeforeRelease = waitMs > 0L,
                            delayMs = waitMs
                        )
                    }
                    is FocusInteraction.Focus,
                    is HoverInteraction.Enter -> {
                        isFocusedOrHovered = true
                        if (!isPressed) animateTo(target = 0.55f, holdBeforeRelease = false)
                    }
                    is FocusInteraction.Unfocus,
                    is HoverInteraction.Exit -> {
                        isFocusedOrHovered = false
                        if (!isPressed) animateTo(target = 0f, holdBeforeRelease = false)
                    }
                }
            }
        }
    }

    private fun animateTo(target: Float, holdBeforeRelease: Boolean, delayMs: Long = 0L) {
        pressAnimJob?.cancel()
        if (VelaMotionConfig.reduceAnimations) {
            progress = target
            invalidateDraw()
            return
        }
        pressAnimJob = coroutineScope.launch {
            if (holdBeforeRelease && delayMs > 0L) {
                delay(delayMs)
            }
            val start = progress
            AnimationState(initialValue = start).animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = if (target > start) 90 else 120,
                    easing = FastOutSlowInEasing
                )
            ) {
                progress = value
                invalidateDraw()
            }
            progress = target
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        val p = progress.coerceIn(0f, 1.08f)
        if (p <= 0.002f) {
            drawContent()
            return
        }
        val clamped = p.coerceIn(0f, 1f)
        val fillColor = highlightColor.copy(alpha = 0.16f * clamped)
        val isSquare = abs(size.width - size.height) <= 12.dp.toPx()

        if (isSquare) {
            // Centered soft translucent circle strictly contained within the button bounds
            val maxRadius = size.minDimension * 0.48f
            val radiusScale = (0.72f + 0.28f * p).coerceIn(0f, 1f)
            drawCircle(
                color = fillColor,
                radius = maxRadius * radiusScale,
                center = Offset(size.width / 2f, size.height / 2f)
            )
        } else {
            // Soft pill or rounded translucent fill strictly contained inside bounds
            val isPill = size.height <= 68.dp.toPx()
            val corner = if (isPill) size.minDimension / 2f else minOf(size.minDimension * 0.35f, 22.dp.toPx())
            val insetRatio = (1f - clamped) * 0.04f
            val insetX = size.width * insetRatio
            val insetY = size.height * insetRatio
            val rectSize = Size(
                (size.width - insetX * 2f).coerceAtLeast(0f),
                (size.height - insetY * 2f).coerceAtLeast(0f)
            )
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(insetX, insetY),
                size = rectSize,
                cornerRadius = CornerRadius(corner, corner)
            )
        }
        drawContent()
    }
}

/**
 * Fluid damped horizontal push/pop screen transition.
 * Forward (isPop = false): new screen slides in from right to left on top while the previous glides slightly left.
 * Backward (isPop = true): current screen slides out from left to right on top while the previous glides back from left.
 * Darkening scrim and edge shadow are rendered cleanly inside [VelaRouteLayer].
 */
fun velaHorizontalRouteTransition(
    isPop: Boolean,
    reduceAnimations: Boolean = false,
    targetZIndex: Float? = null
): ContentTransform {
    val resolvedZ = targetZIndex ?: if (isPop) -1f else 1f
    if (reduceAnimations) {
        return ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = ExitTransition.None,
            targetContentZIndex = resolvedZ
        )
    }
    return if (isPop) {
        ContentTransform(
            targetContentEnter = slideInHorizontally(animationSpec = VelaMotion.DampedSlideSpec) { width -> -width / 4 },
            initialContentExit = slideOutHorizontally(animationSpec = VelaMotion.DampedSlideSpec) { width -> width },
            targetContentZIndex = resolvedZ
        )
    } else {
        ContentTransform(
            targetContentEnter = slideInHorizontally(animationSpec = VelaMotion.DampedSlideSpec) { width -> width },
            initialContentExit = slideOutHorizontally(animationSpec = VelaMotion.DampedSlideSpec) { width -> -width / 4 },
            targetContentZIndex = resolvedZ
        )
    }
}

/**
 * Wraps an AnimatedContent screen slot to progressively darken the background screen as the
 * foreground screen slides over it, and add a cached vertical edge shadow along the sliding page.
 * Avoids per-frame full-screen rounded clipping so transitions run on the hardware compositor at max Hz.
 */
@Composable
fun AnimatedVisibilityScope.VelaRouteLayer(
    isPop: Boolean,
    fromSplash: Boolean,
    content: @Composable () -> Unit
) {
    val reduceAnimations = LocalReduceAnimations.current
    if (reduceAnimations || fromSplash) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
        return
    }

    val density = LocalDensity.current
    val shadowWidthPx = remember(density) { with(density) { 18.dp.toPx() } }
    val edgeShadowBrush = remember(shadowWidthPx) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.Black.copy(alpha = VELA_ROUTE_EDGE_SHADOW_MAX_ALPHA)
            ),
            startX = -shadowWidthPx,
            endX = 0f
        )
    }

    val bgDepthState = transition.animateFloat(
        transitionSpec = { VelaMotion.DampedFloatSpec },
        label = "vela_route_bg_depth"
    ) { state ->
        when (state) {
            EnterExitState.PreEnter -> if (isPop) 1f else 0f
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit -> if (!isPop) 1f else 0f
        }
    }

    val edgeShadowState = transition.animateFloat(
        transitionSpec = { VelaMotion.DampedFloatSpec },
        label = "vela_route_edge_shadow"
    ) { state ->
        when (state) {
            EnterExitState.PreEnter -> if (!isPop) 1f else 0f
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit -> if (isPop) 1f else 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val depth = bgDepthState.value.coerceIn(0f, 1f)
                val scale = lerp(1f, VELA_ROUTE_BG_MIN_SCALE, depth)
                scaleX = scale
                scaleY = scale
            }
            .drawWithContent {
                drawContent()
                val clampedScrim = (bgDepthState.value * VELA_ROUTE_SCRIM_MAX_ALPHA)
                    .coerceIn(0f, VELA_ROUTE_SCRIM_MAX_ALPHA)
                if (clampedScrim > 0.002f) {
                    drawRect(color = Color.Black.copy(alpha = clampedScrim))
                }
                val clampedShadow = edgeShadowState.value.coerceIn(0f, 1f)
                if (clampedShadow > 0.002f) {
                    drawRect(
                        brush = edgeShadowBrush,
                        topLeft = Offset(-shadowWidthPx, 0f),
                        size = Size(shadowWidthPx, size.height),
                        alpha = clampedShadow
                    )
                }
            }
    ) {
        content()
    }
}

private class ExpandingBoundsShape(
    private val left: Float,
    private val top: Float,
    private val width: Float,
    private val height: Float,
    private val cornerRadiusPx: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val clampedW = width.coerceIn(1f, size.width.coerceAtLeast(1f))
        val clampedH = height.coerceIn(1f, size.height.coerceAtLeast(1f))
        val clampedL = left.coerceIn(0f, (size.width - clampedW).coerceAtLeast(0f))
        val clampedT = top.coerceIn(0f, (size.height - clampedH).coerceAtLeast(0f))
        val radius = cornerRadiusPx.coerceIn(0f, minOf(clampedW, clampedH) / 2f)
        return Outline.Rounded(
            RoundRect(
                left = clampedL,
                top = clampedT,
                right = clampedL + clampedW,
                bottom = clampedT + clampedH,
                cornerRadius = CornerRadius(radius, radius)
            )
        )
    }
}

/**
 * Shared-bounds morph container that smoothly minimizes the active full-screen page down into
 * its matching tab card [originRect] (progress 1 -> 0), or expands a tapped tab card back into
 * the full-screen page (progress 0 -> 1) with spring damping.
 */
@Composable
fun VelaBoundsRevealLayer(
    progress: Float,
    originRect: Rect?,
    originCornerRadius: Dp,
    surfaceColor: Color,
    borderColor: Color = Color.Transparent,
    isActiveTransition: Boolean,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    if (!isActiveTransition) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val fullW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val fullH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val originCornerPx = with(density) { originCornerRadius.toPx() }
        val strokePx = with(density) { 1.8.dp.toPx() }

        val resolvedOrigin = originRect ?: Rect(
            left = fullW * 0.05f,
            top = fullH * 0.14f,
            right = fullW * 0.48f,
            bottom = fullH * 0.36f
        )

        val cp = progress.coerceIn(0f, 1f)
        val overshoot = (progress - 1f).coerceAtLeast(0f)

        val currentLeft = lerp(resolvedOrigin.left, 0f, cp)
        val currentTop = lerp(resolvedOrigin.top, 0f, cp)
        val currentWidth = lerp(resolvedOrigin.width, fullW, cp).coerceAtLeast(1f)
        val currentHeight = lerp(resolvedOrigin.height, fullH, cp).coerceAtLeast(1f)
        val currentCorner = lerp(originCornerPx, 0f, cp)

        val currentCenterX = currentLeft + currentWidth / 2f
        val currentCenterY = currentTop + currentHeight / 2f
        val fullCenterX = fullW / 2f
        val fullCenterY = fullH / 2f

        val containerAlpha = (cp / 0.14f).coerceIn(0f, 1f)
        val borderAlpha = if (borderColor != Color.Transparent) {
            (1f - cp / 0.65f).coerceIn(0f, 1f) * containerAlpha
        } else 0f
        val fillScale = maxOf(
            resolvedOrigin.width / fullW,
            resolvedOrigin.height / fullH
        ).coerceIn(0.28f, 0.96f)
        val baseScale = lerp(
            start = fillScale,
            stop = 1f,
            fraction = cp
        )
        val contentScale = baseScale + overshoot * 0.045f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    shape = ExpandingBoundsShape(
                        left = currentLeft,
                        top = currentTop,
                        width = currentWidth,
                        height = currentHeight,
                        cornerRadiusPx = currentCorner
                    )
                    clip = true
                    alpha = containerAlpha
                    shadowElevation = (1f - cp) * 20.dp.toPx()
                }
                .background(surfaceColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = contentScale
                        scaleY = contentScale
                        translationX = currentCenterX - fullCenterX
                        translationY = currentCenterY - fullCenterY
                    }
            ) {
                content()
            }

            if (borderAlpha > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = borderColor.copy(alpha = borderAlpha),
                        topLeft = Offset(currentLeft, currentTop),
                        size = Size(currentWidth, currentHeight),
                        cornerRadius = CornerRadius(currentCorner, currentCorner),
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }
    }
}

/**
 * Global elastic collision / rubber-band overscroll factory applied across scrollable lists,
 * pages, and horizontal pagers in Vela.
 */
data class VelaBounceOverscrollFactory(
    private val scope: CoroutineScope,
    private val maxPullPx: Float
) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect =
        VelaBounceOverscrollEffect(scope = scope, maxPullPx = maxPullPx)
}

private class VelaBounceOverscrollEffect(
    private val scope: CoroutineScope,
    private val maxPullPx: Float
) : OverscrollEffect {
    private val offsetX = mutableFloatStateOf(0f)
    private val offsetY = mutableFloatStateOf(0f)
    private var rawPullX = 0f
    private var rawPullY = 0f
    private var settleJobX: Job? = null
    private var settleJobY: Job? = null

    override val isInProgress: Boolean
        get() = abs(offsetX.floatValue) > 0.5f || abs(offsetY.floatValue) > 0.5f ||
            settleJobX?.isActive == true || settleJobY?.isActive == true

    override val node: DelegatableNode = object : Modifier.Node(), LayoutModifierNode {
        override fun MeasureScope.measure(
            measurable: Measurable,
            constraints: Constraints
        ): MeasureResult {
            val placeable = measurable.measure(constraints)
            return layout(placeable.width, placeable.height) {
                placeable.placeRelativeWithLayer(0, 0) {
                    val ox = offsetX.floatValue
                    val oy = offsetY.floatValue
                    val safeMax = maxPullPx.coerceAtLeast(1f)
                    val ratioX = (abs(ox) / safeMax).coerceIn(0f, 1f)
                    val ratioY = (abs(oy) / safeMax).coerceIn(0f, 1f)

                    if (ratioX > 0.001f || ratioY > 0.001f) {
                        translationX = ox * 0.72f
                        translationY = oy * 0.72f
                        scaleX = 1f + ratioX * 0.024f
                        scaleY = 1f + ratioY * 0.024f
                        transformOrigin = TransformOrigin(
                            pivotFractionX = when {
                                ox > 0f -> 0f
                                ox < 0f -> 1f
                                else -> 0.5f
                            },
                            pivotFractionY = when {
                                oy > 0f -> 0f
                                oy < 0f -> 1f
                                else -> 0.5f
                            }
                        )
                    } else {
                        translationX = 0f
                        translationY = 0f
                        scaleX = 1f
                        scaleY = 1f
                    }
                }
            }
        }
    }

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset
    ): Offset {
        if (VelaMotionConfig.reduceAnimations) {
            return performScroll(delta)
        }
        // 1. Relax existing overscroll first when user reverses direction
        val preConsumedX = relaxPullX(delta.x)
        val preConsumedY = relaxPullY(delta.y)
        val available = Offset(delta.x - preConsumedX, delta.y - preConsumedY)

        // 2. Delegate remaining drag to the scrollable content
        val consumedByScroll = performScroll(available)
        val leftover = available - consumedByScroll

        // 3. Apply boundary collision / elastic rubber-band resistance synchronously for zero lag
        if (source == NestedScrollSource.UserInput) {
            if (leftover.x != 0f) {
                settleJobX?.cancel()
                rawPullX += leftover.x
                offsetX.floatValue = rubberBand(rawPullX, maxPullPx)
            }
            if (leftover.y != 0f) {
                settleJobY?.cancel()
                rawPullY += leftover.y
                offsetY.floatValue = rubberBand(rawPullY, maxPullPx)
            }
        }

        return Offset(
            x = preConsumedX + consumedByScroll.x,
            y = preConsumedY + consumedByScroll.y
        )
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity
    ) {
        val consumed = performFling(velocity)
        if (VelaMotionConfig.reduceAnimations) return
        val remaining = velocity - consumed

        if (abs(rawPullX) > 0.5f || abs(offsetX.floatValue) > 0.5f || abs(remaining.x) > 120f) {
            rawPullX = 0f
            settleJobX?.cancel()
            val startX = offsetX.floatValue
            val impactVx = (remaining.x * 0.45f).coerceIn(-2200f, 2200f)
            settleJobX = scope.launch {
                AnimationState(initialValue = startX, initialVelocity = impactVx).animateTo(
                    targetValue = 0f,
                    animationSpec = VelaMotion.DampedBounceSpec
                ) {
                    offsetX.floatValue = value
                }
                offsetX.floatValue = 0f
            }
        }

        if (abs(rawPullY) > 0.5f || abs(offsetY.floatValue) > 0.5f || abs(remaining.y) > 120f) {
            rawPullY = 0f
            settleJobY?.cancel()
            val startY = offsetY.floatValue
            val impactVy = (remaining.y * 0.45f).coerceIn(-2200f, 2200f)
            settleJobY = scope.launch {
                AnimationState(initialValue = startY, initialVelocity = impactVy).animateTo(
                    targetValue = 0f,
                    animationSpec = VelaMotion.DampedBounceSpec
                ) {
                    offsetY.floatValue = value
                }
                offsetY.floatValue = 0f
            }
        }
    }

    private fun relaxPullX(dx: Float): Float {
        if (rawPullX == 0f || dx == 0f || sign(rawPullX) == sign(dx)) return 0f
        settleJobX?.cancel()
        val prev = rawPullX
        val next = prev + dx
        return if (sign(next) != sign(prev)) {
            rawPullX = 0f
            offsetX.floatValue = 0f
            -prev
        } else {
            rawPullX = next
            offsetX.floatValue = rubberBand(next, maxPullPx)
            dx
        }
    }

    private fun relaxPullY(dy: Float): Float {
        if (rawPullY == 0f || dy == 0f || sign(rawPullY) == sign(dy)) return 0f
        settleJobY?.cancel()
        val prev = rawPullY
        val next = prev + dy
        return if (sign(next) != sign(prev)) {
            rawPullY = 0f
            offsetY.floatValue = 0f
            -prev
        } else {
            rawPullY = next
            offsetY.floatValue = rubberBand(next, maxPullPx)
            dy
        }
    }

    private fun rubberBand(raw: Float, maxOffsetPx: Float): Float {
        if (raw == 0f) return 0f
        val absRaw = abs(raw)
        val damped = maxOffsetPx * (absRaw / (absRaw + maxOffsetPx * 1.45f))
        return sign(raw) * damped
    }
}

private data class ConfettiParticle(
    val startXRatio: Float,
    val startYRatio: Float,
    val vx: Float,
    val vy: Float,
    val rotationSpeed: Float,
    val color: Color,
    val width: Float,
    val height: Float,
    val isCircle: Boolean
)

/**
 * Celebratory confetti burst animation for the Donation thank-you state.
 */
@Composable
fun ConfettiCelebration(
    triggerKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey) {
        val palette = listOf(
            VelaBrandMint,
            VelaBrandTeal,
            VelaBrandNavy,
            VelaBrandIce,
            Color(0xFFFFC107),
            Color(0xFFFF8A65),
            Color(0xFF81C784)
        )
        val rng = Random(System.currentTimeMillis())
        List(64) {
            val angle = rng.nextFloat() * Math.PI.toFloat() * 2f
            val speed = 0.25f + rng.nextFloat() * 0.75f
            ConfettiParticle(
                startXRatio = 0.5f + (rng.nextFloat() - 0.5f) * 0.16f,
                startYRatio = 0.34f + (rng.nextFloat() - 0.5f) * 0.08f,
                vx = cos(angle) * speed * 0.65f,
                vy = sin(angle) * speed * 0.55f - 0.45f,
                rotationSpeed = (rng.nextFloat() - 0.5f) * 720f,
                color = palette[rng.nextInt(palette.size)],
                width = 10f + rng.nextFloat() * 14f,
                height = 6f + rng.nextFloat() * 10f,
                isCircle = rng.nextBoolean()
            )
        }
    }

    val reduceAnimations = LocalReduceAnimations.current
    if (reduceAnimations) return

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1900, easing = LinearEasing)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val alpha = (1f - (t - 0.65f).coerceAtLeast(0f) / 0.35f).coerceIn(0f, 1f)
        val gravity = 1.15f

        particles.forEach { p ->
            val x = (p.startXRatio + p.vx * t) * size.width
            val y = (p.startYRatio + p.vy * t + 0.5f * gravity * t * t) * size.height
            val color = p.color.copy(alpha = alpha)

            if (p.isCircle) {
                drawCircle(
                    color = color,
                    radius = p.width * 0.45f,
                    center = Offset(x, y)
                )
            } else {
                rotate(degrees = p.rotationSpeed * t, pivot = Offset(x, y)) {
                    drawRect(
                        color = color,
                        topLeft = Offset(x - p.width / 2f, y - p.height / 2f),
                        size = Size(p.width, p.height)
                    )
                }
            }
        }
    }
}
